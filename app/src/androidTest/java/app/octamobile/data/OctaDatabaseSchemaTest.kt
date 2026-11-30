package app.octamobile.data

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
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

    @Test
    fun testMigrationFromOneToThreeRetainsLegacyJournalAndActiveEntry() {
        val db = oldDatabase()
        val helper = OctaDatabase(ApplicationProvider.getApplicationContext())
        try {
            insertEntry(db, null)
            insertLegacyChange(db)
            helper.onUpgrade(db, 1, 3)
            assertEquals(1, countEntries(db))
            assertLegacyChangePreserved(db)
            try {
                insertEntry(db, null)
                fail("A second active entry must be rejected")
            } catch (_: SQLiteConstraintException) {
                assertEquals(1, countEntries(db))
            }
        } finally {
            db.close()
            helper.close()
        }
    }

    @Test
    fun testMigrationFromTwoToThreeRetainsLegacyJournal() {
        val db = oldDatabase()
        val helper = OctaDatabase(ApplicationProvider.getApplicationContext())
        try {
            helper.onUpgrade(db, 1, 2)
            insertLegacyChange(db)
            helper.onUpgrade(db, 2, 3)
            assertLegacyChangePreserved(db)
        } finally {
            db.close()
            helper.close()
        }
    }

    @Test
    fun testFailedUpgradeRollsBackSchemaChangesInTransaction() {
        val db = oldDatabase()
        val helper = OctaDatabase(ApplicationProvider.getApplicationContext())
        try {
            insertLegacyChange(db)
            db.execSQL("ALTER TABLE entry_changes ADD COLUMN before_activity_id INTEGER")
            db.beginTransaction()
            try {
                helper.onUpgrade(db, 1, 3)
                fail("Duplicate column must abort the migration")
            } catch (_: SQLiteException) {
                // SQLiteOpenHelper runs onUpgrade within a transaction.
            } finally {
                db.endTransaction()
            }
            assertEquals(1, db.rawQuery("SELECT COUNT(*) FROM entry_changes", null).use {
                it.moveToFirst()
                it.getInt(0)
            })
            assertTrue(db.rawQuery("PRAGMA table_info(entry_changes)", null).use { cursor ->
                val names = mutableListOf<String>()
                while (cursor.moveToNext()) names.add(cursor.getString(1))
                "snapshot_version" !in names
            })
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
        execSQL(
            "CREATE TABLE entry_changes (id INTEGER PRIMARY KEY, entry_id INTEGER NOT NULL, " +
                "changed_at_epoch_ms INTEGER NOT NULL, change_type TEXT NOT NULL, reason TEXT NOT NULL, " +
                "previous_start_epoch_ms INTEGER, previous_end_epoch_ms INTEGER)",
        )
    }

    private fun insertLegacyChange(db: SQLiteDatabase) {
        db.execSQL(
            "INSERT INTO entry_changes VALUES (1, 1, 3000, 'CORRECT', 'Grund', 1000, 2000)",
        )
    }

    private fun assertLegacyChangePreserved(db: SQLiteDatabase) {
        db.rawQuery(
            "SELECT reason,previous_start_epoch_ms,previous_end_epoch_ms,snapshot_version,before_activity_id,after_activity_id FROM entry_changes",
            null,
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Grund", cursor.getString(0))
            assertEquals(1000L, cursor.getLong(1))
            assertEquals(2000L, cursor.getLong(2))
            assertEquals(0, cursor.getInt(3))
            assertTrue(cursor.isNull(4))
            assertTrue(cursor.isNull(5))
        }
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
