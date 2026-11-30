package app.octamobile.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.octamobile.data.AppearanceMode
import app.octamobile.data.AppearanceSettingsRepository
import app.octamobile.data.InvalidAppearanceSettingsException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AppearanceSettingsState(
    val mode: AppearanceMode? = null,
    val busy: Boolean = false,
    val error: String? = null,
)

class AppearanceSettingsViewModel(
    private val repository: AppearanceSettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AppearanceSettingsState())
    val state: StateFlow<AppearanceSettingsState> = _state.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val mode = repository.read()
                _state.value = AppearanceSettingsState(mode = mode)
            } catch (_: InvalidAppearanceSettingsException) {
                finishWithError("OM-SETTINGS-002: Die gespeicherte Darstellungseinstellung ist ungültig.")
            } catch (_: IOException) {
                finishWithError("OM-SETTINGS-001: Einstellungen konnten nicht gelesen werden.")
            } catch (_: SecurityException) {
                finishWithError("OM-SETTINGS-001: Einstellungen konnten nicht gelesen werden.")
            } catch (error: CancellationException) {
                throw error
            } catch (_: IllegalStateException) {
                finishWithError("OM-SETTINGS-001: Einstellungen konnten nicht gelesen werden.")
            }
        }
    }

    fun select(mode: AppearanceMode) {
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                repository.write(mode)
                _state.value = AppearanceSettingsState(mode = mode)
            } catch (_: IOException) {
                finishWithError("OM-SETTINGS-003: Die Auswahl konnte nicht gespeichert werden.")
            } catch (_: SecurityException) {
                finishWithError("OM-SETTINGS-003: Die Auswahl konnte nicht gespeichert werden.")
            } catch (error: CancellationException) {
                throw error
            } catch (_: IllegalStateException) {
                finishWithError("OM-SETTINGS-003: Die Auswahl konnte nicht gespeichert werden.")
            }
        }
    }

    private fun finishWithError(message: String) {
        _state.value = _state.value.copy(busy = false, error = message)
    }
}
