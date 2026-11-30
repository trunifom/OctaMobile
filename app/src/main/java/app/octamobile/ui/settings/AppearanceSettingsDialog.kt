package app.octamobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.octamobile.data.AppearanceMode

@Composable
internal fun AppearanceSettingsDialog(
    state: AppearanceSettingsState,
    onSelect: (AppearanceMode) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Einstellungen") },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Schließen") } },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Darstellung", style = MaterialTheme.typography.titleSmall)
                Text("Die Einstellung wird lokal auf diesem Gerät gespeichert.")
                if (state.busy) Text("Einstellung wird verarbeitet …")
                if (state.mode == null && !state.busy) {
                    Text("Bis zum erfolgreichen Laden wird die Systemdarstellung verwendet.")
                }
                state.error?.let { error ->
                    Text(error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry, enabled = !state.busy) { Text("Erneut laden") }
                }
                Column(Modifier.selectableGroup()) {
                    listOf(
                        AppearanceMode.SYSTEM to "Wie Android",
                        AppearanceMode.LIGHT to "Hell",
                        AppearanceMode.DARK to "Dunkel",
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().selectable(
                                selected = state.mode == mode,
                                enabled = !state.busy,
                                role = Role.RadioButton,
                                onClick = { onSelect(mode) },
                            ).padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = state.mode == mode, onClick = null, enabled = !state.busy)
                            Text(label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        },
    )
}
