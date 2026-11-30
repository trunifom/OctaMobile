package app.octamobile.domain

import app.octamobile.data.TimeTrackingStore
import app.octamobile.data.ActiveSwitchResult
import app.octamobile.data.ExportSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeTrackingEngineTest {
    @Test
    fun switch_closes_and_opens_at_the_same_transition_in_one_store_operation() {
        val store = FakeStore()
        val clock = FakeClock(wall = 10_000, mono = 10_000)
        val engine = TimeTrackingEngine(store, clock)
        val first = engine.createActivity("Entwicklung", null)
        val second = engine.createActivity("Meeting", null)

        engine.switchTo(first)
        clock.wall = 15_000
        clock.mono = 15_000
        val switched = engine.switchTo(second)

        assertEquals(15_000L, switched.startEpochMs)
        assertEquals(1, store.closedEntries)
        assertEquals(15_000L, store.previousEnd)
        assertEquals(second, switched.activityId)
    }

    @Test
    fun repeated_same_activity_is_idempotent() {
        val store = FakeStore()
        val clock = FakeClock(wall = 20_000, mono = 20_000)
        val engine = TimeTrackingEngine(store, clock)
        val activity = engine.createActivity("Entwicklung", null)

        val first = engine.switchTo(activity)
        val second = engine.switchTo(activity)

        assertEquals(first.id, second.id)
        assertEquals(0, store.closedEntries)
        assertEquals(1, store.entriesCreated)
    }

    @Test
    fun stop_with_wall_clock_jump_marks_entry_uncertain() {
        val store = FakeStore()
        val clock = FakeClock(wall = 30_000, mono = 30_000)
        val engine = TimeTrackingEngine(store, clock)
        val activity = engine.createActivity("Entwicklung", null)
        engine.switchTo(activity)

        clock.wall = 90_000
        clock.mono = 31_000
        val stopped = engine.stop()

        assertTrue(stopped!!.uncertain)
        assertEquals(90_000L, stopped.endEpochMs)
        assertNull(store.getActiveEntry())
    }

    @Test
    fun monotonic_time_reset_marks_entry_uncertain() {
        val store = FakeStore()
        val clock = FakeClock(wall = 40_000, mono = 50_000)
        val engine = TimeTrackingEngine(store, clock)
        val activity = engine.createActivity("Entwicklung", null)
        engine.switchTo(activity)

        clock.wall = 41_000
        clock.mono = 10_000
        val stopped = engine.stop()

        assertTrue(stopped!!.uncertain)
    }

    @Test
    fun invalid_names_are_rejected() {
        val engine = TimeTrackingEngine(FakeStore(), FakeClock())

        val error = runCatching { engine.createActivity("  ", null) }
            .exceptionOrNull()

        assertTrue(error is InvalidInputException)
    }

    @Test
    fun stop_without_active_entry_is_a_noop() {
        val engine = TimeTrackingEngine(FakeStore(), FakeClock())

        assertNull(engine.stop())
    }

    @Test
    fun stop_twice_does_not_create_or_modify_another_entry() {
        val store = FakeStore()
        val clock = FakeClock(wall = 10_000, mono = 10_000)
        val engine = TimeTrackingEngine(store, clock)
        val activity = engine.createActivity("Entwicklung", null)
        engine.switchTo(activity)
        clock.wall = 11_000
        clock.mono = 11_000

        val stopped = engine.stop()
        assertNull(engine.stop())
        assertEquals(stopped, engine.entries().single())
    }

    @Test
    fun switching_at_or_before_start_does_not_close_active_entry() {
        val store = FakeStore()
        val clock = FakeClock(wall = 10_000, mono = 10_000)
        val engine = TimeTrackingEngine(store, clock)
        val first = engine.createActivity("Erste", null)
        val second = engine.createActivity("Zweite", null)
        val active = engine.switchTo(first)

        val error = runCatching { engine.switchTo(second) }.exceptionOrNull()

        assertTrue(error is InvalidInputException)
        assertEquals(active, engine.activeEntry())
        assertEquals(1, store.entriesCreated)
    }

    @Test
    fun archived_activity_cannot_be_started() {
        val store = FakeStore()
        val engine = TimeTrackingEngine(store, FakeClock())
        val activity = engine.createActivity("Alt", null)
        store.archiveActivity(activity)

        val error = runCatching { engine.switchTo(activity) }.exceptionOrNull()

        assertTrue(error is InvalidInputException)
        assertNull(store.getActiveEntry())
    }

    @Test
    fun unknown_project_is_rejected() {
        val engine = TimeTrackingEngine(FakeStore(), FakeClock())

        val error = runCatching {
            engine.createActivity("Entwicklung", 999)
        }.exceptionOrNull()

        assertTrue(error is InvalidInputException)
        assertEquals("OM-TIME-INPUT-001", (error as InvalidInputException).code)
    }

    @Test
    fun unknown_activity_is_rejected() {
        val engine = TimeTrackingEngine(FakeStore(), FakeClock())

        val error = runCatching { engine.switchTo(999) }.exceptionOrNull()

        assertTrue(error is InvalidInputException)
    }

    @Test
    fun correcting_entry_requires_reason_and_valid_interval() {
        val store = FakeStore()
        val clock = FakeClock(wall = 100_000, mono = 100_000)
        val engine = TimeTrackingEngine(store, clock)
        val activity = engine.createActivity("Entwicklung", null)
        val created = engine.createEntry(activity, null, 10_000, 20_000, "Fehleintrag")
        clock.wall = 100_000

        val invalidReason = runCatching {
            engine.correctEntry(created.id, activity, null, 10_000, 20_000, "")
        }.exceptionOrNull()
        val invalidInterval = runCatching {
            engine.correctEntry(created.id, activity, null, 20_000, 10_000, "Fehler korrigiert")
        }.exceptionOrNull()

        assertTrue(invalidReason is InvalidInputException)
        assertTrue(invalidInterval is InvalidInputException)
    }

    @Test
    fun correction_rejects_overlapping_entry() {
        val store = FakeStore()
        val clock = FakeClock(wall = 100_000, mono = 100_000)
        val engine = TimeTrackingEngine(store, clock)
        val activity = engine.createActivity("Entwicklung", null)
        val first = engine.createEntry(activity, null, 10_000, 20_000, "Erster Eintrag")
        engine.createEntry(activity, null, 30_000, 40_000, "Zweiter Eintrag")

        val error = runCatching {
            engine.correctEntry(first.id, activity, null, 25_000, 35_000, "Überschneidung beheben")
        }.exceptionOrNull()

        assertTrue(error is InvalidInputException)
        assertEquals("OM-TIME-OVERLAP-001", (error as InvalidInputException).code)
    }

    @Test
    fun delete_requires_reason_and_closed_entry() {
        val store = FakeStore()
        val engine = TimeTrackingEngine(store, FakeClock(wall = 100_000, mono = 100_000))
        val activity = engine.createActivity("Entwicklung", null)
        val entry = engine.createEntry(activity, null, 10_000, 20_000, "Eintrag")

        val error = runCatching { engine.deleteEntry(entry.id, "") }.exceptionOrNull()

        assertTrue(error is InvalidInputException)
        assertEquals(1, engine.entries().size)
    }

    @Test
    fun recovery_is_visible_and_does_not_create_new_entry() {
        val store = FakeStore()
        val clock = FakeClock(wall = 50_000, mono = 50_000)
        val engine = TimeTrackingEngine(store, clock)
        val activity = engine.createActivity("Entwicklung", null)
        engine.switchTo(activity)
        clock.mono = 10_000

        val status = engine.recoveryStatus()

        assertTrue(status is ActiveRecoveryStatus.RequiresReview)
        assertEquals(1, store.entriesCreated)
    }

    @Test
    fun active_entry_requires_review_after_engine_recreation() {
        val store = FakeStore()
        val clock = FakeClock(wall = 50_000, mono = 50_000)
        val engine = TimeTrackingEngine(store, clock)
        val activity = engine.createActivity("Entwicklung", null)
        engine.switchTo(activity)

        val restartedEngine = TimeTrackingEngine(store, clock)
        assertTrue(restartedEngine.recoveryStatus() is ActiveRecoveryStatus.RequiresReview)
        clock.wall += 1_000
        clock.mono += 1_000
        assertTrue(restartedEngine.stop()!!.uncertain)
    }

    @Test
    fun duplicate_start_after_recreation_does_not_make_entry_trustworthy() {
        val store = FakeStore()
        val clock = FakeClock(wall = 50_000, mono = 10_000)
        val original = TimeTrackingEngine(store, clock)
        val activity = original.createActivity("A", null)
        original.switchTo(activity)

        val restarted = TimeTrackingEngine(store, clock)
        restarted.switchTo(activity)
        assertTrue(restarted.recoveryStatus() is ActiveRecoveryStatus.RequiresReview)
        assertEquals(1, store.entriesCreated)
    }

    @Test
    fun newly_started_entry_has_reliable_status_until_wall_clock_changes() {
        val clock = FakeClock(wall = 50_000, mono = 10_000)
        val engine = TimeTrackingEngine(FakeStore(), clock)
        val activity = engine.createActivity("A", null)
        engine.switchTo(activity)
        assertTrue(engine.recoveryStatus() is ActiveRecoveryStatus.Recovered)

        clock.wall += 60_000
        clock.mono += 1_000
        assertTrue(engine.recoveryStatus() is ActiveRecoveryStatus.RequiresReview)
        clock.wall = 52_000
        clock.mono = 12_000
        assertTrue(engine.recoveryStatus() is ActiveRecoveryStatus.RequiresReview)
    }

    @Test
    fun export_marks_recovered_active_entry_uncertain_without_mutating_storage() {
        val store = FakeStore()
        val clock = FakeClock(wall = 50_000, mono = 10_000)
        val original = TimeTrackingEngine(store, clock)
        val activity = original.createActivity("A", null)
        original.switchTo(activity)

        assertEquals(false, original.exportSnapshot().entries.single().uncertain)
        val restarted = TimeTrackingEngine(store, clock)
        assertTrue(restarted.exportSnapshot().entries.single().uncertain)
        assertEquals(false, store.getActiveEntry()!!.uncertain)
    }

    @Test
    fun export_invalidates_trust_after_observed_clock_jump() {
        val store = FakeStore()
        val clock = FakeClock(wall = 50_000, mono = 10_000)
        val engine = TimeTrackingEngine(store, clock)
        val activity = engine.createActivity("A", null)
        engine.switchTo(activity)
        clock.wall += 60_000
        clock.mono += 1_000

        assertTrue(engine.exportSnapshot().entries.single().uncertain)
        clock.wall = 52_000
        clock.mono = 12_000
        assertTrue(engine.stop()!!.uncertain)
    }

    @Test
    fun create_project_and_archive_project_preserve_history() {
        val store = FakeStore()
        val engine = TimeTrackingEngine(store, FakeClock(wall = 50_000, mono = 50_000))
        val project = engine.createProject("Mobil")
        val activity = engine.createActivity("Entwicklung", project)

        engine.archiveProject(project)

        assertTrue(store.getProject(project)?.archived == true)
        assertEquals(project, store.getActivity(activity)?.projectId)
    }

    @Test
    fun active_activity_cannot_be_archived() {
        val store = FakeStore()
        val engine = TimeTrackingEngine(store, FakeClock(wall = 50_000, mono = 50_000))
        val activity = engine.createActivity("Entwicklung", null)
        engine.switchTo(activity)

        val error = runCatching { engine.archiveActivity(activity) }.exceptionOrNull()

        assertTrue(error is InvalidInputException)
        assertEquals("OM-TIME-INPUT-004", (error as InvalidInputException).code)
        assertTrue(store.getActivity(activity)?.archived == false)
    }

    @Test
    fun closed_entry_cannot_be_created_as_active_when_one_exists() {
        val store = FakeStore()
        val engine = TimeTrackingEngine(store, FakeClock(wall = 100_000, mono = 100_000))
        val activity = engine.createActivity("Entwicklung", null)
        engine.switchTo(activity)

        val error = runCatching {
            engine.createEntry(activity, null, 10_000, null, "Manuell")
        }.exceptionOrNull()

        assertTrue(error is InvalidInputException)
    }

    @Test
    fun successful_correction_updates_interval() {
        val store = FakeStore()
        val clock = FakeClock(wall = 100_000, mono = 100_000)
        val engine = TimeTrackingEngine(store, clock)
        val activity = engine.createActivity("Entwicklung", null)
        val entry = engine.createEntry(activity, null, 10_000, 20_000, "Erfassung")

        val corrected = engine.correctEntry(
            entry.id,
            activity,
            null,
            11_000,
            21_000,
            "Tatsächliche Uhrzeit korrigiert",
        )

        assertEquals(11_000L, corrected.startEpochMs)
        assertEquals(21_000L, corrected.endEpochMs)
    }

    @Test
    fun manual_creation_passes_trimmed_reason_and_one_clock_timestamp_to_store() {
        val store = FakeStore()
        val engine = TimeTrackingEngine(store, FakeClock(wall = 100_000, mono = 100_000))
        val activity = engine.createActivity("A", null)

        engine.createEntry(activity, null, 10_000, 20_000, "  Nachtrag  ")

        assertEquals("Nachtrag", store.createdReason)
        assertEquals(100_000L, store.createdAt)
    }

    @Test
    fun successful_delete_removes_entry_but_keeps_engine_consistent() {
        val store = FakeStore()
        val clock = FakeClock(wall = 100_000, mono = 100_000)
        val engine = TimeTrackingEngine(store, clock)
        val activity = engine.createActivity("Entwicklung", null)
        val entry = engine.createEntry(activity, null, 10_000, 20_000, "Erfassung")

        engine.deleteEntry(entry.id, "Doppelte Erfassung")

        assertEquals(0, engine.entries().size)
    }

    private class FakeClock(
        var wall: Long = 0,
        var mono: Long = 0,
    ) : Clock {
        override fun wallEpochMillis(): Long = wall
        override fun monotonicElapsedMillis(): Long = mono
    }

    private class FakeStore : TimeTrackingStore {
        private val activities = mutableListOf<Activity>()
        private val projects = mutableListOf<Project>()
        private val entries = mutableListOf<TimeEntry>()
        var closedEntries = 0
        var entriesCreated = 0
        var previousEnd: Long? = null
        var createdReason: String? = null
        var createdAt: Long? = null
        private var nextId = 1L

        override fun insertActivity(activity: Activity): Long {
            val stored = activity.copy(id = activities.size + 1L)
            activities.add(stored)
            return stored.id
        }

        override fun insertProject(project: Project): Long {
            val stored = project.copy(id = projects.size + 1L)
            projects.add(stored)
            return stored.id
        }

        override fun getActivity(id: Long): Activity? =
            activities.firstOrNull { it.id == id }

        override fun getProject(id: Long): Project? =
            projects.firstOrNull { it.id == id }

        override fun listActivities(): List<Activity> =
            activities.filterNot { it.archived }

        override fun listProjects(): List<Project> =
            projects.filterNot { it.archived }

        override fun getActiveEntry(): TimeEntry? =
            entries.firstOrNull { it.endEpochMs == null }

        override fun listEntries(): List<TimeEntry> = entries.toList()

        override fun exportSnapshot() = ExportSnapshot(
            activities.toList(),
            projects.toList(),
            entries.toList(),
        )

        override fun switchActiveEntry(
            activityId: Long,
            projectId: Long?,
            wallNow: Long,
            monoNow: Long,
            trustedActiveId: Long?,
        ): ActiveSwitchResult {
            val active = getActiveEntry()
            if (active != null) {
                if (active.activityId == activityId && active.projectId == projectId) {
                    return ActiveSwitchResult(active, false)
                }
                if (wallNow <= active.startEpochMs) throw InvalidInputException("Ungültiger Zeitpunkt")
                closedEntries++
                previousEnd = wallNow
                entries[entries.indexOf(active)] =
                    active.copy(endEpochMs = wallNow, uncertain = active.id != trustedActiveId)
            }
            val next = TimeEntry(
                id = nextId++,
                activityId = activityId,
                projectId = projectId,
                startEpochMs = wallNow,
                startMonoMs = monoNow,
            )
            entriesCreated++
            entries.add(next)
            return ActiveSwitchResult(next, true)
        }

        override fun stopActiveEntry(wallNow: Long, monoNow: Long, trustedActiveId: Long?): TimeEntry? {
            val active = getActiveEntry() ?: return null
            if (wallNow <= active.startEpochMs) throw InvalidInputException("Ungültiger Zeitpunkt")
            val startMono = active.startMonoMs
            val uncertain = active.uncertain || active.id != trustedActiveId || startMono == null || monoNow < startMono ||
                TimeRules.isClockJump(wallNow - active.startEpochMs, monoNow - startMono)
            val stopped = active.copy(endEpochMs = wallNow, uncertain = uncertain)
            entries[entries.indexOf(active)] = stopped
            return stopped
        }

        override fun archiveActivity(id: Long) {
            val index = activities.indexOfFirst { it.id == id }
            if (index >= 0) activities[index] = activities[index].copy(archived = true)
        }

        override fun archiveProject(id: Long) {
            val index = projects.indexOfFirst { it.id == id }
            if (index >= 0) projects[index] = projects[index].copy(archived = true)
        }

        override fun insertEntry(entry: TimeEntry, reason: String, changedAtEpochMs: Long): TimeEntry {
            if (entry.endEpochMs == null && getActiveEntry() != null) {
                throw OctaTimeException(
                    "OM-TIME-DB-011",
                    "Ein weiterer aktiver Eintrag wäre eine Überschneidung.",
                )
            }
            val stored = entry.copy(id = nextId++)
            entriesCreated++
            entries.add(stored)
            createdReason = reason
            createdAt = changedAtEpochMs
            return stored
        }

        override fun correctEntry(
            id: Long,
            activityId: Long,
            projectId: Long?,
            startEpochMs: Long,
            endEpochMs: Long?,
            reason: String,
            changedAtEpochMs: Long,
        ): TimeEntry {
            val index = entries.indexOfFirst { it.id == id }
            val corrected = entries[index].copy(
                activityId = activityId,
                projectId = projectId,
                startEpochMs = startEpochMs,
                endEpochMs = endEpochMs,
            )
            entries[index] = corrected
            return corrected
        }

        override fun deleteEntry(id: Long, reason: String, changedAtEpochMs: Long) {
            entries.removeAll { it.id == id }
        }

        override fun listEntryChanges(entryId: Long): List<EntryChange> = emptyList()
        override fun listEntryChangesPage(beforeChangeId: Long?, limit: Int): List<EntryChange> = emptyList()
    }
}
