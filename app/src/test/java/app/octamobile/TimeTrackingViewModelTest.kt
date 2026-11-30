package app.octamobile

import app.octamobile.data.ActiveSwitchResult
import app.octamobile.data.ExportSnapshot
import app.octamobile.data.TimeTrackingStore
import app.octamobile.domain.Activity
import app.octamobile.domain.Clock
import app.octamobile.domain.EntryChange
import app.octamobile.domain.Project
import app.octamobile.domain.TimeEntry
import app.octamobile.domain.TimeTrackingEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TimeTrackingViewModelTest {
    @Test
    fun queued_switches_keep_command_order_and_publish_one_consistent_snapshot() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val store = SnapshotStore()
            val clock = AdvancingClock()
            val viewModel = TimeTrackingViewModel(TimeTrackingEngine(store, clock), clock, dispatcher)
            viewModel.switchTo(1)
            viewModel.switchTo(2)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(listOf(1L, 2L), store.switches)
            assertEquals(2L, state.activeEntry?.activityId)
            assertEquals(state.activeEntry, state.entries.single { it.endEpochMs == null })
            assertEquals(listOf("Alpha", "Beta"), state.activities.map { it.name })
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun refresh_does_not_clear_pending_error_or_export_status() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val store = SnapshotStore()
            val clock = AdvancingClock()
            val viewModel = TimeTrackingViewModel(TimeTrackingEngine(store, clock), clock, dispatcher)
            viewModel.cancelExport()
            viewModel.addProject(" ")
            viewModel.refresh()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.error.orEmpty().contains("OM-TIME-INPUT-001"))
            assertEquals("CSV-Export abgebrochen.", viewModel.state.value.exportStatus)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun inconsistent_snapshot_with_two_active_entries_reports_error() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val store = SnapshotStore()
            val clock = AdvancingClock()
            val viewModel = TimeTrackingViewModel(TimeTrackingEngine(store, clock), clock, dispatcher)
            viewModel.switchTo(1)
            advanceUntilIdle()
            store.duplicateActive = true
            viewModel.refresh()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.error.orEmpty().contains("OM-TIME-DB-002"))
            assertEquals(1L, viewModel.state.value.activeEntry?.activityId)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class AdvancingClock : Clock {
        private var wall = 10_000L
        private var mono = 10_000L
        override fun wallEpochMillis(): Long = wall.also { wall += 1_000 }
        override fun monotonicElapsedMillis(): Long = mono.also { mono += 1_000 }
    }

    private class SnapshotStore : TimeTrackingStore {
        private val activities = listOf(
            Activity(id = 1, name = "Beta"),
            Activity(id = 2, name = "Alpha"),
            Activity(id = 3, name = "Alt", archived = true),
        )
        private val entries = mutableListOf<TimeEntry>()
        val switches = mutableListOf<Long>()
        var duplicateActive = false

        override fun getActivity(id: Long): Activity? = activities.firstOrNull { it.id == id }
        override fun getProject(id: Long): Project? = null
        override fun listActivities(): List<Activity> = activities.filterNot { it.archived }
        override fun listProjects(): List<Project> = emptyList()
        override fun getActiveEntry(): TimeEntry? = entries.firstOrNull { it.endEpochMs == null }
        override fun listEntries(): List<TimeEntry> = entries.toList()
        override fun exportSnapshot(): ExportSnapshot {
            val snapshotEntries = entries.toList()
            val active = snapshotEntries.firstOrNull { it.endEpochMs == null }
            return ExportSnapshot(
                activities,
                emptyList(),
                if (duplicateActive && active != null) snapshotEntries + active.copy(id = 999) else snapshotEntries,
            )
        }

        override fun switchActiveEntry(
            activityId: Long,
            projectId: Long?,
            wallNow: Long,
            monoNow: Long,
            trustedActiveId: Long?,
        ): ActiveSwitchResult {
            switches.add(activityId)
            val previous = getActiveEntry()
            if (previous != null) {
                entries[entries.indexOf(previous)] = previous.copy(endEpochMs = wallNow)
            }
            val next = TimeEntry(
                id = entries.size + 1L,
                activityId = activityId,
                projectId = projectId,
                startEpochMs = wallNow,
                startMonoMs = monoNow,
            )
            entries.add(next)
            return ActiveSwitchResult(next, true)
        }

        override fun insertActivity(activity: Activity): Long = error("Unexpected call")
        override fun insertProject(project: Project): Long = error("Unexpected call")
        override fun stopActiveEntry(wallNow: Long, monoNow: Long, trustedActiveId: Long?): TimeEntry? =
            error("Unexpected call")
        override fun archiveActivity(id: Long): Unit = error("Unexpected call")
        override fun archiveProject(id: Long): Unit = error("Unexpected call")
        override fun insertEntry(entry: TimeEntry, reason: String, changedAtEpochMs: Long): TimeEntry =
            error("Unexpected call")
        override fun correctEntry(
            id: Long,
            activityId: Long,
            projectId: Long?,
            startEpochMs: Long,
            endEpochMs: Long?,
            reason: String,
            changedAtEpochMs: Long,
        ): TimeEntry = error("Unexpected call")
        override fun deleteEntry(id: Long, reason: String, changedAtEpochMs: Long): Unit = error("Unexpected call")
        override fun listEntryChanges(entryId: Long): List<EntryChange> = error("Unexpected call")
        override fun listEntryChangesPage(beforeChangeId: Long?, limit: Int): List<EntryChange> =
            error("Unexpected call")
    }
}
