package app.octamobile.data

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OctaDatabaseSchemaTest {
    @Test
    fun testNewSchemaRejectsTwoActiveEntriesButAllowsClosedEntries() {
        val db = SQLiteDatabase.create(null)
        val helper = OctaDatabase(ApplicationProvider.getApplicationContext())
        try {
            helper.onCreate(db)
            insertEntry(db, null)
            insertEntry(db, 100L)
            try {
                insertEntry(db, null)
                fail("A second active entry must be rejected")
            } catch (_: SQLiteConstraintException) {
                assertEquals(2, countEntries(db))
            }
        } finally {
            db.close()
            helper.close()
        }
    }

    @Test
    fun testMigrationRetainsEntriesAndRejectsSecondActiveEntry() {
        val db = oldDatabase()
        val helper = OctaDatabase(ApplicationProvider.getApplicationContext())
        try {
            insertEntry(db, null)
            insertEntry(db, 100L)
            helper.onUpgrade(db, 1, 2)
            assertEquals(2, countEntries(db))
            try {
                insertEntry(db, null)
                fail("A second active entry must be rejected after migration")
            } catch (_: SQLiteConstraintException) {
                assertEquals(2, countEntries(db))
            }
        } finally {
            db.close()
            helper.close()
        }
    }

    @Test
    fun testMigrationWithMultipleActiveEntriesFailsWithoutDeletingData() {
        val db = oldDatabase()
        val helper = OctaDatabase(ApplicationProvider.getApplicationContext())
        try {
            insertEntry(db, null)
            insertEntry(db, null)
            try {
                helper.onUpgrade(db, 1, 2)
                fail("Ambiguous active entries must prevent migration")
            } catch (error: IllegalStateException) {
                assertTrue(error.message.orEmpty().contains("OM-TIME-DB-002"))
                assertEquals(2, countEntries(db))
            }
        } finally {
            db.close()
            helper.close()
        }
    }

    private fun oldDatabase(): SQLiteDatabase = SQLiteDatabase.create(null).apply {
        execSQL(
            "CREATE TABLE time_entries (id INTEGER PRIMARY KEY, activity_id INTEGER NOT NULL, " +
                "start_epoch_ms INTEGER NOT NULL, end_epoch_ms INTEGER, source TEXT NOT NULL)",
        )
        execSQL(
            "CREATE UNIQUE INDEX idx_time_entries_one_active ON time_entries(end_epoch_ms) WHERE end_epoch_ms IS NULL",
        )
    }

    private fun insertEntry(db: SQLiteDatabase, end: Long?) {
        db.execSQL(
            "INSERT INTO time_entries (activity_id, start_epoch_ms, end_epoch_ms, source) VALUES (1, 1, ?, 'MANUAL')",
            arrayOf(end),
        )
    }

    private fun countEntries(db: SQLiteDatabase): Int =
        db.rawQuery("SELECT COUNT(*) FROM time_entries", null).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
}
