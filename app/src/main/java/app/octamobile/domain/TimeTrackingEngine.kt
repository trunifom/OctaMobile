package app.octamobile.domain

import app.octamobile.data.TimeTrackingStore
import app.octamobile.data.ExportSnapshot

class TimeTrackingEngine(
    private val store: TimeTrackingStore,
    private val clock: Clock,
) {
    @Volatile
    private var trustedActiveId: Long? = null

    fun createActivity(name: String, projectId: Long?): Long {
        TimeRules.validateName(name)?.let { throw InvalidInputException(it) }
        val project = projectId?.let(store::getProject)
        if (projectId != null && project == null) {
            throw InvalidInputException("Das gewählte Projekt existiert nicht.")
        }
        return store.insertActivity(Activity(name = name.trim(), projectId = projectId))
    }

    fun createProject(name: String): Long {
        TimeRules.validateName(name)?.let { throw InvalidInputException(it) }
        return store.insertProject(Project(name = name.trim()))
    }

    @Synchronized
    fun switchTo(activityId: Long): TimeEntry {
        val activity = store.getActivity(activityId)
            ?: throw InvalidInputException("Die gewählte Tätigkeit existiert nicht.")
        if (activity.archived) {
            throw InvalidInputException("Die gewählte Tätigkeit ist archiviert.")
        }

        val wallNow = clock.wallEpochMillis()
        val monoNow = clock.monotonicElapsedMillis()
        val result = store.switchActiveEntry(
            activityId = activityId,
            projectId = activity.projectId,
            wallNow = wallNow,
            monoNow = monoNow,
            trustedActiveId = trustedActiveId,
        )
        if (result.created) trustedActiveId = result.entry.id
        return result.entry
    }

    @Synchronized
    fun stop(): TimeEntry? {
        val wallNow = clock.wallEpochMillis()
        val monoNow = clock.monotonicElapsedMillis()
        val stopped = store.stopActiveEntry(wallNow, monoNow, trustedActiveId)
        trustedActiveId = null
        return stopped
    }

    fun activeEntry(): TimeEntry? = store.getActiveEntry()
    fun activities(): List<Activity> = store.listActivities()
    fun projects(): List<Project> = store.listProjects()
    fun entries(): List<TimeEntry> = store.listEntries()
    fun exportSnapshot(): ExportSnapshot {
        val snapshot = store.exportSnapshot()
        return snapshot.copy(entries = snapshot.entries.map { entry ->
            if (entry.endEpochMs == null && recoveryStatus(entry) is ActiveRecoveryStatus.RequiresReview) {
                entry.copy(uncertain = true)
            } else entry
        })
    }

    @Synchronized
    fun distrustActive(entryId: Long) {
        if (trustedActiveId == entryId) trustedActiveId = null
    }

    fun archiveActivity(id: Long) {
        val activity = store.getActivity(id)
            ?: throw InvalidInputException("Die Tätigkeit existiert nicht.")
        if (activity.archived) return
        if (store.getActiveEntry()?.activityId == id) {
            throw InvalidInputException(
                "Eine laufende Tätigkeit muss zuerst gestoppt werden.",
                "OM-TIME-INPUT-004",
            )
        }
        store.archiveActivity(id)
    }

    fun archiveProject(id: Long) {
        val project = store.getProject(id)
            ?: throw InvalidInputException("Das Projekt existiert nicht.")
        if (project.archived) return
        store.archiveProject(id)
    }

    fun createEntry(
        activityId: Long,
        projectId: Long?,
        startEpochMs: Long,
        endEpochMs: Long?,
        reason: String,
    ): TimeEntry {
        val activity = store.getActivity(activityId)
            ?: throw InvalidInputException("Die gewählte Tätigkeit existiert nicht.")
        val validation = TimeRules.validateInterval(
            startEpochMs,
            endEpochMs,
            clock.wallEpochMillis(),
        )
        validation?.let { throw InvalidInputException(it) }
        validateReason(reason)
        validateNoOverlap(startEpochMs, endEpochMs)
        val entry = store.insertEntry(
            TimeEntry(
                activityId = activityId,
                projectId = projectId ?: activity.projectId,
                startEpochMs = startEpochMs,
                endEpochMs = endEpochMs,
            ),
        )
        if (entry.id <= 0) {
            throw OctaTimeException(
                "OM-TIME-DB-008",
                "Der manuelle Eintrag konnte nicht gespeichert werden.",
            )
        }
        return entry
    }

    fun correctEntry(
        id: Long,
        activityId: Long,
        projectId: Long?,
        startEpochMs: Long,
        endEpochMs: Long?,
        reason: String,
    ): TimeEntry {
        val existing = store.listEntries().firstOrNull { it.id == id }
            ?: throw InvalidInputException("Der Eintrag existiert nicht.")
        if (existing.endEpochMs == null) {
            throw InvalidInputException("Ein laufender Eintrag kann so nicht korrigiert werden.")
        }
        if (endEpochMs == null) {
            throw InvalidInputException("Ein korrigierter Eintrag muss ein Ende haben.")
        }
        store.getActivity(activityId)
            ?: throw InvalidInputException("Die gewählte Tätigkeit existiert nicht.")
        val validation = TimeRules.validateInterval(
            startEpochMs,
            endEpochMs,
            clock.wallEpochMillis(),
        )
        validation?.let { throw InvalidInputException(it) }
        validateReason(reason)
        validateNoOverlap(startEpochMs, endEpochMs, id)
        return store.correctEntry(
            id,
            activityId,
            projectId,
            startEpochMs,
            endEpochMs,
            reason.trim(),
            clock.wallEpochMillis(),
        )
    }

    fun deleteEntry(id: Long, reason: String) {
        if (store.listEntries().none { it.id == id }) {
            throw InvalidInputException("Der Eintrag existiert nicht.")
        }
        validateReason(reason)
        val entry = store.listEntries().first { it.id == id }
        if (entry.endEpochMs == null) {
            throw InvalidInputException("Ein laufender Eintrag darf nicht gelöscht werden.")
        }
        store.deleteEntry(id, reason.trim(), clock.wallEpochMillis())
    }

    private fun validateReason(reason: String) {
        val trimmed = reason.trim()
        if (trimmed.length < 3) {
            throw InvalidInputException(
                "Für eine Korrektur ist ein Begründungstext nötig.",
                "OM-TIME-INPUT-002",
            )
        }
        if (trimmed.length > 500) {
            throw InvalidInputException(
                "Die Begründung darf höchstens 500 Zeichen lang sein.",
                "OM-TIME-INPUT-003",
            )
        }
    }

    private fun validateNoOverlap(
        startEpochMs: Long,
        endEpochMs: Long?,
        excludedId: Long? = null,
    ) {
        val overlap = store.listEntries().any { existing ->
            existing.id != excludedId &&
                TimeRules.intervalsOverlap(
                    startEpochMs,
                    endEpochMs,
                    existing.startEpochMs,
                    existing.endEpochMs,
                )
        }
        if (overlap) {
            throw InvalidInputException(
                "Der Eintrag überschneidet sich mit bestehender Erfassung.",
                "OM-TIME-OVERLAP-001",
            )
        }
    }
    fun recoveryStatus(active: TimeEntry? = store.getActiveEntry()): ActiveRecoveryStatus {
        active ?: return ActiveRecoveryStatus.None
        val trustworthy = active.id == trustedActiveId &&
            TimeRules.elapsedIfReliable(active, clock.wallEpochMillis(), clock.monotonicElapsedMillis()) != null
        if (!trustworthy) distrustActive(active.id)
        return if (trustworthy) ActiveRecoveryStatus.Recovered(active)
        else ActiveRecoveryStatus.RequiresReview(active)
    }
}

sealed interface ActiveRecoveryStatus {
    data object None : ActiveRecoveryStatus
    data class Recovered(val entry: TimeEntry) : ActiveRecoveryStatus
    data class RequiresReview(val entry: TimeEntry) : ActiveRecoveryStatus
}
