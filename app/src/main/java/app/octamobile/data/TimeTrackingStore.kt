package app.octamobile.data

import app.octamobile.domain.Activity
import app.octamobile.domain.EntryChange
import app.octamobile.domain.Project
import app.octamobile.domain.TimeEntry

data class ActiveSwitchResult(val entry: TimeEntry, val created: Boolean)
data class ExportSnapshot(
    val activities: List<Activity>,
    val projects: List<Project>,
    val entries: List<TimeEntry>,
)

interface TimeTrackingStore {
    fun insertActivity(activity: Activity): Long
    fun insertProject(project: Project): Long
    fun getActivity(id: Long): Activity?
    fun getProject(id: Long): Project?
    fun listActivities(): List<Activity>
    fun listProjects(): List<Project>
    fun getActiveEntry(): TimeEntry?
    fun listEntries(): List<TimeEntry>
    fun exportSnapshot(): ExportSnapshot
    fun switchActiveEntry(
        activityId: Long,
        projectId: Long?,
        wallNow: Long,
        monoNow: Long,
        trustedActiveId: Long?,
    ): ActiveSwitchResult
    fun stopActiveEntry(wallNow: Long, monoNow: Long, trustedActiveId: Long?): TimeEntry?
    fun archiveActivity(id: Long)
    fun archiveProject(id: Long)
    fun insertEntry(entry: TimeEntry, reason: String, changedAtEpochMs: Long): TimeEntry
    fun correctEntry(
        id: Long,
        activityId: Long,
        projectId: Long?,
        startEpochMs: Long,
        endEpochMs: Long?,
        reason: String,
        changedAtEpochMs: Long,
    ): TimeEntry
    fun deleteEntry(id: Long, reason: String, changedAtEpochMs: Long)
    fun listEntryChanges(entryId: Long): List<EntryChange>
    fun listEntryChangesPage(beforeChangeId: Long?, limit: Int): List<EntryChange>
}
