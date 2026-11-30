package app.octamobile.data

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.octamobile.domain.Activity
import app.octamobile.domain.InvalidInputException
import app.octamobile.domain.EntrySource
import app.octamobile.domain.OctaTimeException
import app.octamobile.domain.Project
import app.octamobile.domain.TimeEntry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class OctaDatabaseTransactionTest {
    private lateinit var store: OctaDatabase

    @Before
    fun setUp() {
        store = OctaDatabase(ApplicationProvider.getApplicationContext(), null)
    }

    @After
    fun tearDown() {
        store.close()
    }

    @Test
    fun parallelIdenticalStartsCreateOnlyOneEntry() {
        val activity = store.insertActivity(Activity(name = "A"))
        val ready = CountDownLatch(2)
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)
        try {
            val results = (1..2).map {
                executor.submit<Long> {
                    ready.countDown()
                    check(start.await(5, TimeUnit.SECONDS))
                    store.switchActiveEntry(activity, null, 1000, 1000, null).entry.id
                }
            }
            check(ready.await(5, TimeUnit.SECONDS))
            start.countDown()
            assertEquals(results[0].get(5, TimeUnit.SECONDS), results[1].get(5, TimeUnit.SECONDS))
            assertEquals(1, store.listEntries().size)
        } finally {
            start.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun failureInNewEntryInsertionRollsBackClosingPreviousEntry() {
        val first = store.insertActivity(Activity(name = "A"))
        val second = store.insertActivity(Activity(name = "B"))
        val active = store.switchActiveEntry(first, null, 1000, 1000, null).entry
        store.writableDatabase.execSQL(
            "CREATE TRIGGER reject_new BEFORE INSERT ON time_entries BEGIN SELECT RAISE(ABORT, 'test'); END",
        )

        assertThrows(IllegalStateException::class.java) {
            store.switchActiveEntry(second, null, 2000, 2000, active.id)
        }
        assertEquals(active.id, store.getActiveEntry()?.id)
        assertNull(store.getActiveEntry()?.endEpochMs)
        assertEquals(1, store.listEntries().size)
    }

    @Test
    fun overlappingManualEntryIsRejectedWithoutChangingExistingEntries() {
        val activity = store.insertActivity(Activity(name = "A"))
        store.insertEntry(TimeEntry(activityId = activity, projectId = null, startEpochMs = 1000, endEpochMs = 2000), "Nachtrag", 3000)

        assertThrows(InvalidInputException::class.java) {
            store.insertEntry(TimeEntry(activityId = activity, projectId = null, startEpochMs = 1500, endEpochMs = 3000), "Nachtrag", 4000)
        }
        assertEquals(1, store.listEntries().size)
    }

    @Test
    fun archivingActiveActivityIsRejectedInTransaction() {
        val activity = store.insertActivity(Activity(name = "A"))
        store.switchActiveEntry(activity, null, 1000, 1000, null)

        assertThrows(InvalidInputException::class.java) { store.archiveActivity(activity) }
        assertEquals(false, store.getActivity(activity)?.archived)
    }

    @Test
    fun exportSnapshotIncludesArchivedNamesAndHistoricalEntries() {
        val project = store.insertProject(Project(name = "Altprojekt"))
        val activity = store.insertActivity(Activity(name = "Alte Tätigkeit", projectId = project))
        store.insertEntry(TimeEntry(activityId = activity, projectId = project, startEpochMs = 1000, endEpochMs = 2000), "Nachtrag", 3000)
        store.archiveActivity(activity)
        store.archiveProject(project)

        val snapshot = store.exportSnapshot()

        assertEquals("Alte Tätigkeit", snapshot.activities.single().name)
        assertEquals(true, snapshot.activities.single().archived)
        assertEquals("Altprojekt", snapshot.projects.single().name)
        assertEquals(true, snapshot.projects.single().archived)
        assertEquals(activity, snapshot.entries.single().activityId)
        assertEquals(project, snapshot.entries.single().projectId)
    }

    @Test
    fun manualCreationPersistsReasonAndEntryTogether() {
        val activity = store.insertActivity(Activity(name = "A"))
        val entry = store.insertEntry(
            TimeEntry(activityId = activity, projectId = null, startEpochMs = 1000, endEpochMs = 2000),
            "  Nachtrag  ",
            3000,
        )
        val change = store.listEntryChanges(entry.id).single()
        assertEquals("CREATE", change.changeType)
        assertEquals("Nachtrag", change.reason)
        assertEquals(3000L, change.changedAtEpochMs)
        assertNull(change.previousStartEpochMs)
        assertEquals(1, change.snapshotVersion)
        assertNull(change.before)
        assertEquals(entry, change.after)
        assertEquals(entry, store.listEntries().single())
    }

    @Test
    fun correctionAndDeletionPreserveFullBeforeAndAfterSnapshots() {
        val project = store.insertProject(Project(name = "P"))
        val originalActivity = store.insertActivity(Activity(name = "A", projectId = project))
        val nextActivity = store.insertActivity(Activity(name = "B"))
        val entry = store.insertEntry(
            TimeEntry(
                activityId = originalActivity,
                projectId = project,
                startEpochMs = 1000,
                startMonoMs = 123,
                endEpochMs = 2000,
                source = EntrySource.CUBE,
                uncertain = true,
            ),
            "Nachtrag",
            3000,
        )
        val corrected = store.correctEntry(entry.id, nextActivity, null, 1100, 2100, "Korrektur", 4000)
        store.deleteEntry(entry.id, "Löschung", 4000)

        val changes = store.listEntryChanges(entry.id)
        assertEquals(listOf("DELETE", "CORRECT", "CREATE"), changes.map { it.changeType })
        assertEquals(corrected, changes[0].before)
        assertNull(changes[0].after)
        assertEquals(entry, changes[1].before)
        assertEquals(corrected, changes[1].after)
        assertEquals(1000L, changes[1].previousStartEpochMs)
        assertNull(changes[2].before)
        assertEquals(entry, changes[2].after)
        assertEquals(0, store.listEntries().size)
    }

    @Test
    fun corruptSnapshotIsReportedInsteadOfReconstructed() {
        val activity = store.insertActivity(Activity(name = "A"))
        val entry = store.insertEntry(
            TimeEntry(activityId = activity, projectId = null, startEpochMs = 1000, endEpochMs = 2000),
            "Nachtrag",
            3000,
        )
        store.writableDatabase.execSQL("UPDATE entry_changes SET after_source='UNKNOWN' WHERE entry_id=?", arrayOf(entry.id))
        val error = assertThrows(OctaTimeException::class.java) { store.listEntryChanges(entry.id) }
        assertEquals("OM-TIME-DB-020", error.code)
    }

    @Test
    fun legacyJournalDoesNotInventMissingSnapshots() {
        store.writableDatabase.execSQL(
            "INSERT INTO entry_changes(entry_id,changed_at_epoch_ms,change_type,reason,previous_start_epoch_ms,previous_end_epoch_ms) VALUES(7,3000,'CORRECT','Grund',1000,2000)",
        )
        val change = store.listEntryChanges(7).single()
        assertEquals(0, change.snapshotVersion)
        assertEquals(1000L, change.previousStartEpochMs)
        assertEquals(2000L, change.previousEndEpochMs)
        assertNull(change.before)
        assertNull(change.after)
    }

    @Test
    fun journalPagesIncludeDeletedEntriesAndDoNotRepeatWhenNewChangesArrive() {
        val activity = store.insertActivity(Activity(name = "A"))
        val entry = store.insertEntry(
            TimeEntry(activityId = activity, projectId = null, startEpochMs = 1000, endEpochMs = 2000),
            "Nachtrag",
            3000,
        )
        store.correctEntry(entry.id, activity, null, 1100, 2100, "Korrektur", 4000)
        store.deleteEntry(entry.id, "Löschung", 2500)

        val first = store.listEntryChangesPage(null, 2)
        assertEquals(listOf("DELETE", "CORRECT"), first.map { it.changeType })
        assertEquals(entry.id, first.first().entryId)
        assertEquals(0, store.listEntries().size)

        val newer = store.insertEntry(
            TimeEntry(activityId = activity, projectId = null, startEpochMs = 5000, endEpochMs = 6000),
            "Weiterer Eintrag",
            7000,
        )
        val second = store.listEntryChangesPage(first.last().id, 2)
        assertEquals(listOf("CREATE"), second.map { it.changeType })
        assertEquals(entry.id, second.single().entryId)
        assertEquals(0, store.listEntryChangesPage(second.last().id, 2).size)
        assertEquals(newer.id, store.listEntryChangesPage(null, 1).single().entryId)
    }

    @Test
    fun journalPagesRejectInvalidLimitsAndCursors() {
        assertThrows(InvalidInputException::class.java) { store.listEntryChangesPage(null, 0) }
        assertThrows(InvalidInputException::class.java) { store.listEntryChangesPage(null, 101) }
        assertThrows(InvalidInputException::class.java) { store.listEntryChangesPage(0, 1) }
        assertEquals(0, store.listEntryChangesPage(null, 100).size)
    }

    @Test
    fun missingReferencesAndInvalidManualDataAreRejectedAtStoreBoundary() {
        val activity = store.insertActivity(Activity(name = "A"))
        val entry = TimeEntry(activityId = activity, projectId = null, startEpochMs = 1000, endEpochMs = 2000)
        assertThrows(InvalidInputException::class.java) { store.insertEntry(entry.copy(activityId = 999), "Grund", 3000) }
        assertThrows(InvalidInputException::class.java) { store.insertEntry(entry.copy(projectId = 999), "Grund", 3000) }
        assertThrows(InvalidInputException::class.java) { store.insertEntry(entry.copy(endEpochMs = 500), "Grund", 3000) }
        assertThrows(InvalidInputException::class.java) { store.insertEntry(entry, "  ", 3000) }
        assertEquals(0, store.listEntries().size)
    }

    @Test
    fun journalFailureRollsBackManualCreationAndCorrection() {
        val activity = store.insertActivity(Activity(name = "A"))
        val entry = store.insertEntry(
            TimeEntry(activityId = activity, projectId = null, startEpochMs = 1000, endEpochMs = 2000),
            "Nachtrag",
            3000,
        )
        store.writableDatabase.execSQL(
            "CREATE TRIGGER reject_journal BEFORE INSERT ON entry_changes BEGIN SELECT RAISE(ABORT, 'test'); END",
        )

        assertThrows(IllegalStateException::class.java) {
            store.insertEntry(entry.copy(id = 0, startEpochMs = 4000, endEpochMs = 5000), "Nachtrag", 6000)
        }
        assertThrows(IllegalStateException::class.java) {
            store.correctEntry(entry.id, activity, null, 1100, 2100, "Korrektur", 3000)
        }
        assertThrows(IllegalStateException::class.java) {
            store.deleteEntry(entry.id, "Löschung", 3000)
        }
        assertEquals(listOf(entry), store.listEntries())
        assertEquals(1, store.listEntryChanges(entry.id).size)
    }

    @Test
    fun correctionValidatesReferencesAndIntervalInsideTransaction() {
        val activity = store.insertActivity(Activity(name = "A"))
        val entry = store.insertEntry(
            TimeEntry(activityId = activity, projectId = null, startEpochMs = 1000, endEpochMs = 2000),
            "Nachtrag",
            3000,
        )
        assertThrows(InvalidInputException::class.java) {
            store.correctEntry(entry.id, activity, 999, 1100, 2100, "Korrektur", 3000)
        }
        assertThrows(InvalidInputException::class.java) {
            store.correctEntry(entry.id, activity, null, 2100, 1100, "Korrektur", 3000)
        }
        assertEquals(entry, store.listEntries().single())
        assertEquals(1, store.listEntryChanges(entry.id).size)
    }
}
