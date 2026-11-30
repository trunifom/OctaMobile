package app.octamobile.domain

import kotlin.math.abs
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class Activity(
    val id: Long = 0,
    val name: String,
    val projectId: Long? = null,
    val archived: Boolean = false,
)

data class Project(
    val id: Long = 0,
    val name: String,
    val archived: Boolean = false,
)

data class TimeEntry(
    val id: Long = 0,
    val activityId: Long,
    val projectId: Long?,
    val startEpochMs: Long,
    val startMonoMs: Long? = null,
    val endEpochMs: Long? = null,
    val source: EntrySource = EntrySource.MANUAL,
    val uncertain: Boolean = false,
)

data class EntryChange(
    val id: Long = 0,
    val entryId: Long,
    val changedAtEpochMs: Long,
    val changeType: String,
    val reason: String,
    val previousStartEpochMs: Long?,
    val previousEndEpochMs: Long?,
)

enum class EntrySource {
    MANUAL,
    CUBE,
}

interface Clock {
    fun wallEpochMillis(): Long
    fun monotonicElapsedMillis(): Long
}

object TimeRules {
    fun elapsedIfReliable(entry: TimeEntry, wallNow: Long, monoNow: Long): Long? {
        val startMono = entry.startMonoMs ?: return null
        if (entry.uncertain || entry.endEpochMs != null || monoNow < startMono || wallNow < entry.startEpochMs) {
            return null
        }
        val elapsed = monoNow - startMono
        return if (isClockJump(wallNow - entry.startEpochMs, elapsed)) null else elapsed
    }

    fun escapeCsvCell(value: String): String {
        val trimmed = value.trim()
        val safe = if (trimmed.isNotEmpty() &&
            trimmed.first() in charArrayOf('=', '+', '-', '@', '\t', '\r')
        ) "'$trimmed" else trimmed
        val quoted = safe.replace("\"", "\"\"")
        return "\"$quoted\""
    }

    fun csvForEntries(
        entries: List<TimeEntry>,
        activities: List<Activity>,
        projects: List<Project>,
        zoneId: ZoneId,
    ): String {
        val header = listOf(
            "id",
            "tatigkeit",
            "projekt",
            "start_utc",
            "start_lokal",
            "ende_utc",
            "ende_lokal",
            "quelle",
            "unsicher",
        ).joinToString(",") { escapeCsvCell(it) }
        val formatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME
        val rows = entries.sortedByDescending { it.startEpochMs }.map { entry ->
            val activityName = activities.firstOrNull { it.id == entry.activityId }?.name
                ?: "Unbekannte oder archivierte Tätigkeit"
            val projectName = entry.projectId?.let { projectId ->
                projects.firstOrNull { it.id == projectId }?.name
            } ?: ""
            val startInstant = Instant.ofEpochMilli(entry.startEpochMs)
            val endInstant = entry.endEpochMs?.let(Instant::ofEpochMilli)
            listOf(
                entry.id.toString(),
                activityName,
                projectName,
                startInstant.toString(),
                startInstant.atZone(zoneId).format(formatter),
                endInstant?.toString() ?: "",
                endInstant?.atZone(zoneId)?.format(formatter) ?: "",
                entry.source.name,
                if (entry.uncertain) "ja" else "nein",
            ).joinToString(",") { escapeCsvCell(it) }
        }
        return (listOf(header) + rows).joinToString("\n") + "\n"
    }

    fun validateName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Name darf nicht leer sein."
            trimmed.length > 80 -> "Name darf höchstens 80 Zeichen lang sein."
            else -> null
        }
    }

    fun isClockJump(
        wallElapsedMs: Long,
        monotonicElapsedMs: Long,
        toleranceMs: Long = 5_000,
    ): Boolean = abs(wallElapsedMs - monotonicElapsedMs) > toleranceMs

    fun validateInterval(
        startEpochMs: Long,
        endEpochMs: Long?,
        nowEpochMs: Long,
    ): String? {
        if (startEpochMs <= 0) return "Der Startzeitpunkt ist ungültig."
        if (endEpochMs != null && endEpochMs <= startEpochMs) {
            return "Das Ende muss nach dem Start liegen."
        }
        if (endEpochMs != null && endEpochMs > nowEpochMs + 60_000) {
            return "Das Ende liegt in der Zukunft."
        }
        return null
    }

    fun intervalsOverlap(
        startEpochMs: Long,
        endEpochMs: Long?,
        otherStartEpochMs: Long,
        otherEndEpochMs: Long?,
    ): Boolean {
        val thisEnd = endEpochMs ?: Long.MAX_VALUE
        val otherEnd = otherEndEpochMs ?: Long.MAX_VALUE
        return startEpochMs < otherEnd && otherStartEpochMs < thisEnd
    }
}

class OctaTimeException(
    val code: String,
    message: String,
    cause: Throwable? = null,
) : IllegalStateException(message, cause)

class InvalidInputException(
    message: String,
    val code: String = "OM-TIME-INPUT-001",
) : IllegalArgumentException(message)
