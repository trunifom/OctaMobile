package app.octamobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.octamobile.domain.ActiveRecoveryStatus
import app.octamobile.domain.Activity
import app.octamobile.domain.Project
import app.octamobile.domain.TimeEntry
import app.octamobile.ui.theme.OctaMobileTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.max
import kotlin.math.min

@RunWith(AndroidJUnit4::class)
class TrackingOverviewTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun narrow_large_text_layout_keeps_actions_and_sections_reachable() {
        var startedId: Long? = null
        var settingsOpened = false
        val state = TimeTrackingUiState(
            activities = listOf(Activity(id = 1, name = "Entwicklung mit langem Namen")),
            projects = listOf(Project(id = 2, name = "Projekt Nord")),
            entries = (1..21).map {
                TimeEntry(id = it.toLong(), activityId = 1, projectId = 2, startEpochMs = 1000, endEpochMs = 2000)
            },
        )
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.5f)) {
                MaterialTheme {
                    Box(Modifier.size(width = 240.dp, height = 320.dp)) {
                        TrackingOverview(
                            state = state,
                            now = 3000,
                            monotonicNow = 3000,
                            onCreateActivity = {},
                            onCreateProject = {},
                            onRequestExport = {},
                            onOpenSettings = { settingsOpened = true },
                            settingsError = null,
                            onDismissExportStatus = {},
                            onStart = { startedId = it },
                            onStop = {},
                            onArchiveActivity = {},
                            onArchiveProject = {},
                        )
                    }
                }
            }
        }

        compose.onNodeWithTag("tracking-overview").performScrollToNode(hasText("CSV exportieren"))
        compose.onNodeWithText("CSV exportieren").assertIsDisplayed()
        compose.onNodeWithTag("tracking-overview").performScrollToNode(hasText("Einstellungen"))
        compose.onNodeWithText("Einstellungen").performClick()
        compose.runOnIdle { assertTrue(settingsOpened) }
        val start = "Tätigkeit Entwicklung mit langem Namen starten"
        compose.onNodeWithTag("tracking-overview").performScrollToNode(hasContentDescription(start))
        compose.onNodeWithContentDescription(start).assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1L, startedId) }
        compose.onNodeWithTag("tracking-overview").performScrollToNode(hasText("Letzte Zeiteinträge"))
        compose.onNodeWithText("Letzte Zeiteinträge").assertIsDisplayed()
        compose.onNodeWithTag("tracking-overview")
            .performScrollToNode(hasText("Es werden die letzten 20 Einträge angezeigt."))
        compose.onNodeWithText("Es werden die letzten 20 Einträge angezeigt.").assertIsDisplayed()
    }

    @Test
    fun missing_active_name_does_not_claim_that_tracking_stopped() {
        val entry = TimeEntry(id = 7, activityId = 99, projectId = null, startEpochMs = 1000)
        compose.setContent {
            MaterialTheme {
                TrackingOverview(
                    state = TimeTrackingUiState(
                        activeEntry = entry,
                        recoveryStatus = ActiveRecoveryStatus.RequiresReview(entry),
                    ),
                    now = 3000,
                    monotonicNow = 3000,
                    onCreateActivity = {},
                    onCreateProject = {},
                    onRequestExport = {},
                    onOpenSettings = {},
                    settingsError = null,
                    onDismissExportStatus = {},
                    onStart = {},
                    onStop = {},
                    onArchiveActivity = {},
                    onArchiveProject = {},
                )
            }
        }

        compose.onNodeWithText("Tätigkeit läuft; Name nicht verfügbar").assertIsDisplayed()
        compose.onNodeWithText("Keine Tätigkeit läuft").assertDoesNotExist()
        compose.onNodeWithText("Stoppen").assertIsDisplayed()
    }

    @Test
    fun project_selection_uses_id_even_when_list_order_changes() {
        var projects by mutableStateOf(listOf(Project(1, "Alpha"), Project(2, "Beta")))
        var selected: Long? = null
        var confirmed = false
        compose.setContent {
            MaterialTheme {
                ActivityDialog(
                    projects = projects,
                    onDismiss = {},
                    onConfirm = { _, id -> selected = id; confirmed = true },
                )
            }
        }
        compose.onNodeWithText("Tätigkeitsname").performTextInput("Entwicklung")
        compose.onNodeWithText("Beta").performClick()
        compose.runOnIdle { projects = projects.reversed() }
        compose.onNodeWithText("Speichern").performClick()
        compose.runOnIdle {
            assertTrue(confirmed)
            assertEquals(2L, selected)
        }
    }

    @Test
    fun removed_project_requires_explicit_new_selection() {
        var projects by mutableStateOf(listOf(Project(1, "Alpha")))
        var selected: Long? = 1
        var confirmed = false
        compose.setContent {
            MaterialTheme {
                ActivityDialog(
                    projects = projects,
                    onDismiss = {},
                    onConfirm = { _, id -> selected = id; confirmed = true },
                )
            }
        }
        compose.onNodeWithText("Tätigkeitsname").performTextInput("Entwicklung")
        compose.onNodeWithText("Alpha").performClick()
        compose.runOnIdle { projects = emptyList() }
        compose.onNodeWithText("Speichern").assertIsNotEnabled()
        compose.onNodeWithText("Ohne Projekt").performClick()
        compose.onNodeWithText("Speichern").performClick()
        compose.runOnIdle {
            assertTrue(confirmed)
            assertNull(selected)
        }
    }

    @Test
    fun fixed_light_and_dark_themes_have_readable_primary_text() {
        var dark by mutableStateOf(false)
        var primaryContrast = 0f
        var containerContrast = 0f
        compose.setContent {
            OctaMobileTheme(darkTheme = dark, dynamicColor = false) {
                val colors = MaterialTheme.colorScheme
                val primary = contrast(colors.primary, colors.onPrimary)
                val container = contrast(colors.primaryContainer, colors.onPrimaryContainer)
                SideEffect {
                    primaryContrast = primary
                    containerContrast = container
                }
            }
        }
        compose.runOnIdle {
            assertTrue(primaryContrast >= 4.5f)
            assertTrue(containerContrast >= 4.5f)
            dark = true
        }
        compose.runOnIdle {
            assertTrue(primaryContrast >= 4.5f)
            assertTrue(containerContrast >= 4.5f)
        }
    }

    private fun contrast(first: Color, second: Color): Float {
        val firstLuminance = first.luminance()
        val secondLuminance = second.luminance()
        return (max(firstLuminance, secondLuminance) + 0.05f) /
            (min(firstLuminance, secondLuminance) + 0.05f)
    }
}
