package app.octamobile.domain

import kotlin.math.abs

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
