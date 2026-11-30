package app.octamobile.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import app.octamobile.domain.Activity
import app.octamobile.domain.EntryChange
import app.octamobile.domain.EntrySource
import app.octamobile.domain.Project
import app.octamobile.domain.TimeEntry
import app.octamobile.domain.TimeRules
import app.octamobile.domain.InvalidInputException
import app.octamobile.domain.OctaTimeException

class OctaDatabase(context: Context, databaseName: String? = DATABASE_NAME) :
    SQLiteOpenHelper(
        context.applicationContext,
        databaseName,
        null,
        DATABASE_VERSION,
    ),
    TimeTrackingStore {

    companion object {
        const val DATABASE_VERSION = 3
        const val DATABASE_NAME = "octamobile.db"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE activities (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                project_id INTEGER,
                archived INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE projects (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                archived INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE time_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                activity_id INTEGER NOT NULL,
                project_id INTEGER,
                start_epoch_ms INTEGER NOT NULL,
                start_mono_ms INTEGER,
                end_epoch_ms INTEGER,
                source TEXT NOT NULL,
                uncertain INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_entries_active ON time_entries(end_epoch_ms)")
        db.execSQL(
            "CREATE UNIQUE INDEX idx_time_entries_one_active ON time_entries((1)) WHERE end_epoch_ms IS NULL",
        )
        db.execSQL("CREATE INDEX idx_entries_activity ON time_entries(activity_id)")
        db.execSQL(
            """
            CREATE TABLE entry_changes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                entry_id INTEGER NOT NULL,
                changed_at_epoch_ms INTEGER NOT NULL,
                change_type TEXT NOT NULL,
                reason TEXT NOT NULL,
                previous_start_epoch_ms INTEGER,
                previous_end_epoch_ms INTEGER
            )
            """.trimIndent(),
        )
        addJournalSnapshotColumns(db)
        db.execSQL("CREATE INDEX idx_entry_changes_entry ON entry_changes(entry_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 1 || oldVersion >= newVersion || newVersion > DATABASE_VERSION) {
            throw IllegalStateException(
                "OM-TIME-DB-001: Ungültige Datenbankmigration von $oldVersion zu $newVersion.",
            )
        }
        if (oldVersion == 1) {
            val activeCount = db.rawQuery(
                "SELECT COUNT(*) FROM time_entries WHERE end_epoch_ms IS NULL",
                null,
            ).use { cursor ->
                cursor.moveToFirst()
                cursor.getInt(0)
            }
            if (activeCount > 1) {
                throw IllegalStateException(
                    "OM-TIME-DB-002: Mehrere aktive Zeiteinträge gefunden; Migration abgebrochen.",
                )
            }
            db.execSQL("DROP INDEX IF EXISTS idx_time_entries_one_active")
            db.execSQL(
                "CREATE UNIQUE INDEX idx_time_entries_one_active ON time_entries((1)) WHERE end_epoch_ms IS NULL",
            )
        }
        if (oldVersion < 3 && newVersion >= 3) {
            addJournalSnapshotColumns(db)
        }
    }

    private fun addJournalSnapshotColumns(db: SQLiteDatabase) {
        val columns = listOf(
            "snapshot_version INTEGER NOT NULL DEFAULT 0",
            "before_activity_id INTEGER",
            "before_project_id INTEGER",
            "before_start_epoch_ms INTEGER",
            "before_start_mono_ms INTEGER",
            "before_end_epoch_ms INTEGER",
            "before_source TEXT",
            "before_uncertain INTEGER",
            "after_activity_id INTEGER",
            "after_project_id INTEGER",
            "after_start_epoch_ms INTEGER",
            "after_start_mono_ms INTEGER",
            "after_end_epoch_ms INTEGER",
            "after_source TEXT",
            "after_uncertain INTEGER",
        )
        columns.forEach { column -> db.execSQL("ALTER TABLE entry_changes ADD COLUMN $column") }
    }

    override fun insertActivity(activity: Activity): Long {
        val values = ContentValues().apply {
            put("name", activity.name)
            put("project_id", activity.projectId)
            put("archived", if (activity.archived) 1 else 0)
        }
        return writableDatabase.insertOrThrow("activities", null, values)
    }

    override fun insertProject(project: Project): Long {
        val values = ContentValues().apply {
            put("name", project.name)
            put("archived", if (project.archived) 1 else 0)
        }
        return writableDatabase.insertOrThrow("projects", null, values)
    }

    override fun getActivity(id: Long): Activity? =
        readableDatabase.rawQuery(
            "SELECT id,name,project_id,archived FROM activities WHERE id=?",
            arrayOf(id.toString()),
        ).use { cursor ->
            if (!cursor.moveToFirst()) null else readActivity(cursor)
        }

    override fun getProject(id: Long): Project? =
        readableDatabase.rawQuery(
            "SELECT id,name,archived FROM projects WHERE id=?",
            arrayOf(id.toString()),
        ).use { cursor ->
            if (!cursor.moveToFirst()) null else readProject(cursor)
        }

    override fun listActivities(): List<Activity> =
        readableDatabase.rawQuery(
            "SELECT id,name,project_id,archived FROM activities WHERE archived=0 ORDER BY name",
            null,
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(readActivity(cursor)) }
        }

    override fun listProjects(): List<Project> =
        readableDatabase.rawQuery(
            "SELECT id,name,archived FROM projects WHERE archived=0 ORDER BY name",
            null,
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(readProject(cursor)) }
        }

    override fun getActiveEntry(): TimeEntry? =
        readableDatabase.rawQuery(
            "SELECT id,activity_id,project_id,start_epoch_ms,start_mono_ms,end_epoch_ms,source,uncertain FROM time_entries WHERE end_epoch_ms IS NULL LIMIT 2",
            null,
        ).use { cursor ->
            if (!cursor.moveToFirst()) null
            else {
                if (cursor.count > 1) {
                    throw IllegalStateException(
                        "OM-TIME-DB-002: Mehrere aktive Zeiteinträge gefunden.",
                    )
                }
                readEntry(cursor)
            }
        }

    override fun listEntries(): List<TimeEntry> = readEntries(readableDatabase)

    private fun readEntries(db: SQLiteDatabase): List<TimeEntry> =
        db.rawQuery(
            "SELECT id,activity_id,project_id,start_epoch_ms,start_mono_ms,end_epoch_ms,source,uncertain FROM time_entries ORDER BY start_epoch_ms DESC",
            null,
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(readEntry(cursor)) }
        }

    override fun exportSnapshot(): ExportSnapshot = writableDatabase.runInTransaction {
        val activities = rawQuery(
            "SELECT id,name,project_id,archived FROM activities ORDER BY id",
            null,
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(readActivity(cursor)) }
        }
        val projects = rawQuery(
            "SELECT id,name,archived FROM projects ORDER BY id",
            null,
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(readProject(cursor)) }
        }
        ExportSnapshot(activities, projects, readEntries(this))
    }

    override fun switchActiveEntry(
        activityId: Long,
        projectId: Long?,
        wallNow: Long,
        monoNow: Long,
        trustedActiveId: Long?,
    ): ActiveSwitchResult = writableDatabase.runInTransaction {
        val active = getActiveEntry()
        val currentActivity = getActivity(activityId)
            ?: throw InvalidInputException("Die gewählte Tätigkeit existiert nicht.")
        if (currentActivity.archived || currentActivity.projectId != projectId) {
            throw InvalidInputException("Die Tätigkeit wurde geändert oder archiviert. Bitte erneut auswählen.")
        }
        if (active != null) {
            if (active.activityId == activityId && active.projectId == projectId) {
                return@runInTransaction ActiveSwitchResult(active, false)
            }
            requireValidEnd(active, wallNow)
            val startMono = active.startMonoMs
            val uncertain = active.uncertain || active.id != trustedActiveId || startMono == null ||
                monoNow < startMono ||
                app.octamobile.domain.TimeRules.isClockJump(
                    wallElapsedMs = wallNow - active.startEpochMs,
                    monotonicElapsedMs = monoNow - startMono,
                )
            val values = ContentValues().apply {
                put("end_epoch_ms", wallNow)
                put("uncertain", if (uncertain) 1 else 0)
            }
            val rows = update(
                "time_entries",
                values,
                "id=? AND end_epoch_ms IS NULL",
                arrayOf(active.id.toString()),
            )
            if (rows != 1) {
                throw IllegalStateException(
                    "OM-TIME-DB-007: Aktiven Eintrag konnte beim Wechsel nicht atomar schließen.",
                )
            }
        }

        rejectOverlap(wallNow, null, active?.id)
        val values = ContentValues().apply {
            put("activity_id", activityId)
            put("project_id", projectId)
            put("start_epoch_ms", wallNow)
            put("start_mono_ms", monoNow)
            put("source", EntrySource.MANUAL.name)
            put("uncertain", 0)
        }
        val id = insert("time_entries", null, values)
        if (id < 1) throw IllegalStateException("OM-TIME-DB-003: Zeiteintrag konnte nicht gespeichert werden.")
        ActiveSwitchResult(
            entry = TimeEntry(
                id = id,
                activityId = activityId,
                projectId = projectId,
                startEpochMs = wallNow,
                startMonoMs = monoNow,
            ),
            created = true,
        )
    }

    override fun stopActiveEntry(wallNow: Long, monoNow: Long, trustedActiveId: Long?): TimeEntry? =
        writableDatabase.runInTransaction {
            val active = getActiveEntry()
                ?: return@runInTransaction null
            requireValidEnd(active, wallNow)
            val startMono = active.startMonoMs
            val uncertain = active.uncertain || active.id != trustedActiveId || startMono == null ||
                monoNow < startMono ||
                TimeRules.isClockJump(wallNow - active.startEpochMs, monoNow - startMono)
            val values = ContentValues().apply {
                put("end_epoch_ms", wallNow)
                put("uncertain", if (uncertain) 1 else 0)
            }
            val rows = update(
                "time_entries",
                values,
                "id=? AND end_epoch_ms IS NULL",
                arrayOf(active.id.toString()),
            )
            if (rows != 1) throw IllegalStateException("OM-TIME-DB-005: Aktiven Eintrag konnte nicht atomar stoppen.")
            active.copy(endEpochMs = wallNow, uncertain = uncertain)
        }

    private fun requireValidEnd(active: TimeEntry, wallNow: Long) {
        if (wallNow <= active.startEpochMs) {
            throw InvalidInputException(
                "Der aktuelle Zeitpunkt liegt nicht nach dem Beginn. Uhrzeit prüfen und erneut versuchen.",
                "OM-TIME-INPUT-005",
            )
        }
    }

    override fun archiveActivity(id: Long) {
        writableDatabase.runInTransaction {
            if (getActiveEntry()?.activityId == id) {
                throw InvalidInputException(
                    "Eine laufende Tätigkeit muss zuerst gestoppt werden.",
                    "OM-TIME-INPUT-004",
                )
            }
            val rows = update(
                "activities",
                ContentValues().apply { put("archived", 1) },
                "id=?",
                arrayOf(id.toString()),
            )
            if (rows != 1) {
                throw IllegalStateException("OM-TIME-DB-009: Tätigkeit konnte nicht archiviert werden.")
            }
        }
    }

    override fun archiveProject(id: Long) {
        val rows = writableDatabase.update(
            "projects",
            ContentValues().apply { put("archived", 1) },
            "id=?",
            arrayOf(id.toString()),
        )
        if (rows != 1) {
            throw IllegalStateException("OM-TIME-DB-010: Projekt konnte nicht archiviert werden.")
        }
    }

    override fun insertEntry(entry: TimeEntry, reason: String, changedAtEpochMs: Long): TimeEntry =
        writableDatabase.runInTransaction {
            TimeRules.validateChangeReason(reason)
            validateManualEntry(entry.activityId, entry.projectId, entry.startEpochMs, entry.endEpochMs, changedAtEpochMs)
            rejectOverlap(entry.startEpochMs, entry.endEpochMs)
            val values = entryValues(entry)
            val id = insert("time_entries", null, values)
            if (id < 1) {
                throw IllegalStateException(
                    "OM-TIME-DB-012: Manueller Eintrag konnte nicht gespeichert werden.",
                )
            }
            val created = entry.copy(id = id)
            insertEntryChange(id, changedAtEpochMs, "CREATE", reason.trim(), null, created)
            created
        }

    override fun correctEntry(
        id: Long,
        activityId: Long,
        projectId: Long?,
        startEpochMs: Long,
        endEpochMs: Long?,
        reason: String,
        changedAtEpochMs: Long,
    ): TimeEntry = writableDatabase.runInTransaction {
        val existing = getEntryById(id)
            ?: throw IllegalStateException("OM-TIME-DB-013: Eintrag wurde nicht gefunden.")
        if (existing.endEpochMs == null || endEpochMs == null) {
            throw InvalidInputException("Laufende Einträge können nicht so korrigiert werden.")
        }
        TimeRules.validateChangeReason(reason)
        validateManualEntry(activityId, projectId, startEpochMs, endEpochMs, changedAtEpochMs)
        rejectOverlap(startEpochMs, endEpochMs, id)
        val corrected = existing.copy(
            activityId = activityId,
            projectId = projectId,
            startEpochMs = startEpochMs,
            endEpochMs = endEpochMs,
            uncertain = existing.uncertain,
        )
        val rows = update(
            "time_entries",
            entryValues(corrected).apply { remove("id") },
            "id=?",
            arrayOf(id.toString()),
        )
        if (rows != 1) {
            throw IllegalStateException(
                "OM-TIME-DB-015: Eintrag konnte nicht korrigiert werden.",
            )
        }
        insertEntryChange(
            entryId = id,
            changedAtEpochMs = changedAtEpochMs,
            changeType = "CORRECT",
            reason = reason.trim(),
            before = existing,
            after = corrected,
        )
        corrected
    }

    override fun deleteEntry(id: Long, reason: String, changedAtEpochMs: Long) {
        writableDatabase.runInTransaction {
            val existing = getEntryById(id)
                ?: throw IllegalStateException("OM-TIME-DB-016: Eintrag wurde nicht gefunden.")
            if (existing.endEpochMs == null) {
                throw IllegalStateException(
                    "OM-TIME-DB-017: Laufender Eintrag kann nicht gelöscht werden.",
                )
            }
            TimeRules.validateChangeReason(reason)
            insertEntryChange(
                entryId = id,
                changedAtEpochMs = changedAtEpochMs,
                changeType = "DELETE",
                reason = reason.trim(),
                before = existing,
                after = null,
            )
            val rows = delete("time_entries", "id=?", arrayOf(id.toString()))
            if (rows != 1) {
                throw IllegalStateException(
                    "OM-TIME-DB-018: Eintrag konnte nicht gelöscht werden.",
                )
            }
        }
    }

    override fun listEntryChanges(entryId: Long): List<EntryChange> = readEntryChanges(
        "SELECT * FROM entry_changes WHERE entry_id=? ORDER BY changed_at_epoch_ms DESC, id DESC",
        arrayOf(entryId.toString()),
    )

    override fun listEntryChangesPage(beforeChangeId: Long?, limit: Int): List<EntryChange> {
        if (limit !in 1..100 || (beforeChangeId != null && beforeChangeId <= 0)) {
            throw InvalidInputException("Ungültige Seitengröße oder Journalposition.")
        }
        return if (beforeChangeId == null) {
            readEntryChanges(
                "SELECT * FROM entry_changes ORDER BY id DESC LIMIT ?",
                arrayOf(limit.toString()),
            )
        } else {
            readEntryChanges(
                "SELECT * FROM entry_changes WHERE id<? ORDER BY id DESC LIMIT ?",
                arrayOf(beforeChangeId.toString(), limit.toString()),
            )
        }
    }

    private fun readEntryChanges(sql: String, args: Array<String>): List<EntryChange> =
        readableDatabase.rawQuery(sql, args).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val entryIdValue = cursor.getLong(cursor.getColumnIndexOrThrow("entry_id"))
                    val type = cursor.getString(cursor.getColumnIndexOrThrow("change_type"))
                    val version = cursor.getInt(cursor.getColumnIndexOrThrow("snapshot_version"))
                    if (version !in 0..1) throw invalidJournalSnapshot()
                    val before = if (version == 1) readJournalSnapshot(cursor, "before", entryIdValue) else null
                    val after = if (version == 1) readJournalSnapshot(cursor, "after", entryIdValue) else null
                    if (version == 1 && when (type) {
                            "CREATE" -> before != null || after == null
                            "CORRECT" -> before == null || after == null
                            "DELETE" -> before == null || after != null
                            else -> true
                        }
                    ) throw invalidJournalSnapshot()
                    add(
                        EntryChange(
                            id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                            entryId = entryIdValue,
                            changedAtEpochMs = cursor.getLong(cursor.getColumnIndexOrThrow("changed_at_epoch_ms")),
                            changeType = type,
                            reason = cursor.getString(cursor.getColumnIndexOrThrow("reason")),
                            previousStartEpochMs = cursor.getIfNotNull(cursor.getColumnIndexOrThrow("previous_start_epoch_ms")),
                            previousEndEpochMs = cursor.getIfNotNull(cursor.getColumnIndexOrThrow("previous_end_epoch_ms")),
                            snapshotVersion = version,
                            before = before,
                            after = after,
                        ),
                    )
                }
            }
        }

    private fun readActivity(cursor: android.database.Cursor) = Activity(
        id = cursor.getLong(0),
        name = cursor.getString(1),
        projectId = cursor.getIfNotNull(2),
        archived = cursor.getInt(3) == 1,
    )

    private fun readProject(cursor: android.database.Cursor) = Project(
        id = cursor.getLong(0),
        name = cursor.getString(1),
        archived = cursor.getInt(2) == 1,
    )

    private fun readEntry(cursor: android.database.Cursor) = TimeEntry(
        id = cursor.getLong(0),
        activityId = cursor.getLong(1),
        projectId = cursor.getIfNotNull(2),
        startEpochMs = cursor.getLong(3),
        startMonoMs = cursor.getIfNotNull(4),
        endEpochMs = cursor.getIfNotNull(5),
        source = EntrySource.valueOf(cursor.getString(6)),
        uncertain = cursor.getInt(7) == 1,
    )

    private fun android.database.Cursor.getIfNotNull(index: Int): Long? =
        if (isNull(index)) null else getLong(index)

    private fun invalidJournalSnapshot() =
        OctaTimeException("OM-TIME-DB-020", "Ein Änderungsnachweis ist unvollständig oder ungültig.")

    private fun readJournalSnapshot(cursor: android.database.Cursor, prefix: String, entryId: Long): TimeEntry? {
        fun index(field: String) = cursor.getColumnIndexOrThrow("${prefix}_$field")
        val activityIndex = index("activity_id")
        val fields = listOf("project_id", "start_epoch_ms", "start_mono_ms", "end_epoch_ms", "source", "uncertain")
        if (cursor.isNull(activityIndex)) {
            if (fields.any { !cursor.isNull(index(it)) }) throw invalidJournalSnapshot()
            return null
        }
        val start = cursor.getIfNotNull(index("start_epoch_ms")) ?: throw invalidJournalSnapshot()
        val sourceIndex = index("source")
        if (cursor.isNull(sourceIndex)) throw invalidJournalSnapshot()
        val source = EntrySource.entries.firstOrNull { it.name == cursor.getString(sourceIndex) }
            ?: throw invalidJournalSnapshot()
        val uncertain = cursor.getIfNotNull(index("uncertain")) ?: throw invalidJournalSnapshot()
        if (uncertain !in 0L..1L) throw invalidJournalSnapshot()
        return TimeEntry(
            id = entryId,
            activityId = cursor.getLong(activityIndex),
            projectId = cursor.getIfNotNull(index("project_id")),
            startEpochMs = start,
            startMonoMs = cursor.getIfNotNull(index("start_mono_ms")),
            endEpochMs = cursor.getIfNotNull(index("end_epoch_ms")),
            source = source,
            uncertain = uncertain == 1L,
        )
    }

    private fun validateManualEntry(
        activityId: Long,
        projectId: Long?,
        startEpochMs: Long,
        endEpochMs: Long?,
        nowEpochMs: Long,
    ) {
        if (getActivity(activityId) == null) {
            throw InvalidInputException("Die gewählte Tätigkeit existiert nicht.")
        }
        if (projectId != null && getProject(projectId) == null) {
            throw InvalidInputException("Das gewählte Projekt existiert nicht.")
        }
        TimeRules.validateInterval(startEpochMs, endEpochMs, nowEpochMs)?.let {
            throw InvalidInputException(it)
        }
    }

    private fun rejectOverlap(start: Long, end: Long?, excludedId: Long? = null) {
        if (listEntries().any {
                it.id != excludedId &&
                    TimeRules.intervalsOverlap(start, end, it.startEpochMs, it.endEpochMs)
            }
        ) {
            throw InvalidInputException(
                "Der Zeitraum überschneidet sich mit bestehender Erfassung.",
                "OM-TIME-OVERLAP-001",
            )
        }
    }

    private fun entryValues(entry: TimeEntry): ContentValues =
        ContentValues().apply {
            put("activity_id", entry.activityId)
            if (entry.projectId == null) putNull("project_id") else put("project_id", entry.projectId)
            put("start_epoch_ms", entry.startEpochMs)
            if (entry.startMonoMs == null) putNull("start_mono_ms") else put("start_mono_ms", entry.startMonoMs)
            if (entry.endEpochMs == null) putNull("end_epoch_ms") else put("end_epoch_ms", entry.endEpochMs)
            put("source", entry.source.name)
            put("uncertain", if (entry.uncertain) 1 else 0)
        }

    private fun getEntryById(id: Long): TimeEntry? =
        readableDatabase.rawQuery(
            "SELECT id,activity_id,project_id,start_epoch_ms,start_mono_ms,end_epoch_ms,source,uncertain FROM time_entries WHERE id=?",
            arrayOf(id.toString()),
        ).use { cursor ->
            if (!cursor.moveToFirst()) null else readEntry(cursor)
        }

    private fun insertEntryChange(
        entryId: Long,
        changedAtEpochMs: Long,
        changeType: String,
        reason: String,
        before: TimeEntry?,
        after: TimeEntry?,
    ) {
        val values = ContentValues().apply {
            put("entry_id", entryId)
            put("changed_at_epoch_ms", changedAtEpochMs)
            put("change_type", changeType)
            put("reason", reason)
            if (before == null) putNull("previous_start_epoch_ms") else put("previous_start_epoch_ms", before.startEpochMs)
            if (before?.endEpochMs == null) putNull("previous_end_epoch_ms") else put("previous_end_epoch_ms", before.endEpochMs)
            put("snapshot_version", 1)
            putJournalSnapshot("before", before)
            putJournalSnapshot("after", after)
        }
        val id = writableDatabase.insert("entry_changes", null, values)
        if (id < 1) {
            throw IllegalStateException(
                "OM-TIME-DB-019: Änderungsnachweis konnte nicht gespeichert werden.",
            )
        }
    }

    private fun ContentValues.putJournalSnapshot(prefix: String, entry: TimeEntry?) {
        if (entry == null) return
        put("${prefix}_activity_id", entry.activityId)
        if (entry.projectId == null) putNull("${prefix}_project_id") else put("${prefix}_project_id", entry.projectId)
        put("${prefix}_start_epoch_ms", entry.startEpochMs)
        if (entry.startMonoMs == null) putNull("${prefix}_start_mono_ms") else put("${prefix}_start_mono_ms", entry.startMonoMs)
        if (entry.endEpochMs == null) putNull("${prefix}_end_epoch_ms") else put("${prefix}_end_epoch_ms", entry.endEpochMs)
        put("${prefix}_source", entry.source.name)
        put("${prefix}_uncertain", if (entry.uncertain) 1 else 0)
    }

    private inline fun <T> SQLiteDatabase.runInTransaction(block: SQLiteDatabase.() -> T): T {
        beginTransaction()
        return try {
            val result = block()
            setTransactionSuccessful()
            result
        } finally {
            endTransaction()
        }
    }
}
