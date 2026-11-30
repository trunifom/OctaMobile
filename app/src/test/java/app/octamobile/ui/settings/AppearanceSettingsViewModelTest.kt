package app.octamobile.ui.settings

import app.octamobile.data.AppearanceMode
import app.octamobile.data.AppearanceSettingsRepository
import app.octamobile.data.InvalidAppearanceSettingsException
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppearanceSettingsViewModelTest {
    @Test
    fun selection_is_not_applied_until_save_succeeds() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val store = FakeAppearanceSettings()
            val viewModel = AppearanceSettingsViewModel(store)
            assertTrue(viewModel.state.value.busy)
            advanceUntilIdle()
            assertEquals(AppearanceMode.SYSTEM, viewModel.state.value.mode)

            viewModel.select(AppearanceMode.DARK)
            assertTrue(viewModel.state.value.busy)
            assertEquals(AppearanceMode.SYSTEM, viewModel.state.value.mode)
            advanceUntilIdle()
            assertEquals(ApearanceMode.DARK, viewModel.state.value.mode)
            assertEquals(AppearanceMode.DARK, store.mode)
            assertFalse(viewModel.state.value.busy)
            assertNull(viewModel.state.value.error)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun write_failure_retains_previous_selection_and_can_be_retried() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val store = FakeAppearanceSettings()
            val viewModel = AppearanceSettingsViewModel(store)
            advanceUntilIdle()
            store.writeFailure = true
            viewModel.select(AppearanceMode.LIGHT)
            advanceUntilIdle()

            assertEquals(AppearanceMode.SYSTEM, viewModel.state.value.mode)
            assertEquals(AppearanceMode.SYSTEM, store.mode)
            assertTrue(viewModel.state.value.error.orEmpty().contains("OM-SETTINGS-003"))

            store.writeFailure = false
            viewModel.select(AppearanceMode.LIGHT)
            advanceUntilIdle()
            assertEquals(AppearanceMode.LIGHT, viewModel.state.value.mode)
            assertNull(viewModel.state.value.error)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun invalid_saved_value_is_visible_and_retry_does_not_invent_a_mode() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val store = FakeAppearanceSettings()
            store.invalid = true
            val viewModel = AppearanceSettingsViewModel(store)
            advanceUntilIdle()
            assertNull(viewModel.state.value.mode)
            assertTrue(viewModel.state.value.error.orEmpty().contains("OM-SETTINGS-002"))

            store.invalid = false
            store.mode = AppearanceMode.DARK
            viewModel.reload()
            advanceUntilIdle()
            assertEquals(AppearanceMode.DARK, viewModel.state.value.mode)
            assertNull(viewModel.state.value.error)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun read_failure_is_visible_without_leaking_details_and_can_be_retried() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val store = FakeAppearanceSettings()
            store.readFailure = true
            val viewModel = AppearanceSettingsViewModel(store)
            advanceUntilIdle()
            assertNull(viewModel.state.value.mode)
            assertEquals(
                "OM-SETTINGS-001: Einstellungen konnten nicht gelesen werden.",
                viewModel.state.value.error,
            )
            store.readFailure = false
            viewModel.reload()
            advanceUntilIdle()
            assertEquals(AppearanceMode.SYSTEM, viewModel.state.value.mode)
            assertNull(viewModel.state.value.error)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class FakeAppearanceSettings : AppearanceSettingsRepository {
        var mode = AppearanceMode.SYSTEM
        var invalid = false
        var readFailure = false
        var writeFailure = false

        override suspend fun read(): AppearanceMode {
            if (invalid) throw InvalidAppearanceSettingsException()
            if (readFailure) throw IOException("private failure")
            return mode
        }

        override suspend fun write(mode: AppearanceMode) {
            if (writeFailure) throw IOException("private failure")
            this.mode = mode
        }
    }
}
