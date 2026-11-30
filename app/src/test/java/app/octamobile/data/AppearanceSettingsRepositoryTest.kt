package app.octamobile.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppearanceSettingsRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun absent_value_defaults_to_system_and_written_value_survives_reopen() = runTest {
        val file = File(temporaryFolder.root, "appearance.preferences_pb")
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val store = PreferenceDataStoreFactory.create(scope = firstScope, produceFile = { file })
            val repository = DataStoreAppearanceSettingsRepository(store)
            assertEquals(AppearanceMode.SYSTEM, repository.read())
            repository.write(AppearanceMode.DARK)
            assertEquals(AppearanceMode.DARK, repository.read())
        } finally {
            firstScope.coroutineContext[Job]!!.cancelAndJoin()
        }

        val secondScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val reopened = PreferenceDataStoreFactory.create(scope = secondScope, produceFile = { file })
            assertEquals(AppearanceMode.DARK, DataStoreAppearanceSettingsRepository(reopened).read())
        } finally {
            secondScope.coroutineContext[Job]!!.cancelAndJoin()
        }
    }

    @Test
    fun unknown_persisted_value_is_rejected_without_exposing_it() = runTest {
        val file = File(temporaryFolder.root, "invalid.preferences_pb")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
            store.edit { it[stringPreferencesKey("appearance_mode")] = "invalid-private-value" }
            val repository = DataStoreAppearanceSettingsRepository(store)
            val error = try {
                repository.read()
                throw AssertionError("Invalid value must be rejected")
            } catch (error: InvalidAppearanceSettingsException) {
                error
            }
            assertEquals(
                "OM-SETTINGS-002: Die gespeicherte Darstellungseinstellung ist ungültig.",
                error.message,
            )
            repository.write(AppearanceMode.LIGHT)
            assertEquals(AppearanceMode.LIGHT, repository.read())
        } finally {
            scope.coroutineContext[Job]!!.cancelAndJoin()
        }
    }

    @Test
    fun persisted_value_with_wrong_type_is_rejected() = runTest {
        val file = File(temporaryFolder.root, "wrong-type.preferences_pb")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
            store.edit { it[intPreferencesKey("appearance_mode")] = 42 }
            val repository = DataStoreAppearanceSettingsRepository(store)
            try {
                repository.read()
                throw AssertionError("Wrong value type must be rejected")
            } catch (error: InvalidAppearanceSettingsException) {
                assertEquals(
                    "OM-SETTINGS-002: Die gespeicherte Darstellungseinstellung ist ungültig.",
                    error.message,
                )
            }
        } finally {
            scope.coroutineContext[Job]!!.cancelAndJoin()
        }
    }
}
