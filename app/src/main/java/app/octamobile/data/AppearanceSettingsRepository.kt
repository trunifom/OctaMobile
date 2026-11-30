package app.octamobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

enum class AppearanceMode {
    SYSTEM,
    LIGHT,
    DARK,
}

interface AppearanceSettingsRepository {
    suspend fun read(): AppearanceMode
    suspend fun write(mode: AppearanceMode)
}

class InvalidAppearanceSettingsException : IllegalStateException(
    "OM-SETTINGS-002: Die gespeicherte Darstellungseinstellung ist ungültig.",
)

class DataStoreAppearanceSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : AppearanceSettingsRepository {
    companion object {
        private val appearanceKey = stringPreferencesKey("appearance_mode")
    }

    override suspend fun read(): AppearanceMode {
        val preferences = dataStore.data.first()
        val saved = try {
            preferences[appearanceKey]
        } catch (_: ClassCastException) {
            throw InvalidAppearanceSettingsException()
        }
        if (saved == null) return AppearanceMode.SYSTEM
        return AppearanceMode.entries.firstOrNull { it.name == saved }
            ?: throw InvalidAppearanceSettingsException()
    }

    override suspend fun write(mode: AppearanceMode) {
        dataStore.edit { preferences -> preferences[appearanceKey] = mode.name }
    }
}

private val Context.appearanceDataStore by preferencesDataStore(name = "appearance_settings")

fun appearanceSettingsRepository(context: Context): AppearanceSettingsRepository =
    DataStoreAppearanceSettingsRepository(context.applicationContext.appearanceDataStore)
