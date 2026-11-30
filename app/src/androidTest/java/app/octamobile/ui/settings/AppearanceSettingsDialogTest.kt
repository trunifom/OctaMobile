package app.octamobile.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.octamobile.data.AppearanceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppearanceSettingsDialogTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun selecting_dark_updates_the_selected_option() {
        var state by mutableStateOf(AppearanceSettingsState(mode = AppearanceMode.SYSTEM))
        var requested: AppearanceMode? = null
        compose.setContent {
            MaterialTheme {
                AppearanceSettingsDialog(
                    state = state,
                    onSelect = { mode -> requested = mode; state = state.copy(mode = mode) },
                    onRetry = {},
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("Dunkel").performClick()
        compose.onNodeWithText("Dunkel").assertIsSelected()
        compose.runOnIdle { assertEquals(AppearanceMode.DARK, requested) }
    }

    @Test
    fun failed_load_explains_fallback_and_offers_retry() {
        var retried = false
        compose.setContent {
            MaterialTheme {
                AppearanceSettingsDialog(
                    state = AppearanceSettingsState(error = "OM-SETTINGS-001"),
                    onSelect = {},
                    onRetry = { retried = true },
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("OM-SETTINGS-001").assertIsDisplayed()
        compose.onNodeWithText("Bis zum erfolgreichen Laden wird die Systemdarstellung verwendet.")
            .assertIsDisplayed()
        compose.onNodeWithText("Erneut laden").performClick()
        compose.runOnIdle { assertTrue(retried) }
    }
}
