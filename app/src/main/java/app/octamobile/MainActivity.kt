package app.octamobile

import android.os.Bundle
import android.os.SystemClock
import android.net.Uri
import android.content.ContentResolver
import android.content.ActivityNotFoundException
import android.database.sqlite.SQLiteException
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.octamobile.data.OctaDatabase
import app.octamobile.domain.Activity
import app.octamobile.domain.ActiveRecoveryStatus
import app.octamobile.domain.Clock
import app.octamobile.domain.Project
import app.octamobile.domain.TimeEntry
import app.octamobile.domain.TimeRules
import app.octamobile.domain.TimeTrackingEngine
import app.octamobile.domain.InvalidInputException
import app.octamobile.domain.OctaTimeException
import app.octamobile.ui.theme.OctaMobileTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.Duration
import java.time.DateTimeException
import java.io.IOException
import java.util.Locale

data class TimeTrackingUiState(
    val activities: List<Activity> = emptyList(),
    val projects: List<Project> = emptyList(),
    val entries: List<TimeEntry> = emptyList(),
    val activeEntry: TimeEntry? = null,
    val recoveryStatus: ActiveRecoveryStatus = ActiveRecoveryStatus.None,
    val error: String? = null,
    val exportStatus: String? = null,
    val exportInProgress: Boolean = false,
)

class AndroidClock : Clock {
    override fun wallEpochMillis(): Long = System.currentTimeMillis()
    override fun monotonicElapsedMillis(): Long = SystemClock.elapsedRealtime()
}

class TimeTrackingViewModel(
    private val engine: TimeTrackingEngine,
    private val clock: Clock,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _state = MutableStateFlow(TimeTrackingUiState())
    val state: StateFlow<TimeTrackingUiState> = _state.asStateFlow()
    private val operationMutex = Mutex()

    init {
        refresh()
    }

    fun refresh() = runOperation { }
    fun addProject(name: String) = runOperation { engine.createProject(name) }
    fun addActivity(name: String, projectId: Long?) = runOperation { engine.createActivity(name, projectId) }
    fun switchTo(activityId: Long) = runOperation { engine.switchTo(activityId) }
    fun stop() = runOperation { engine.stop() }
    fun archiveActivity(activityId: Long) = runOperation { engine.archiveActivity(activityId) }
    fun archiveProject(projectId: Long) = runOperation { engine.archiveProject(projectId) }

    private fun runOperation(operation: () -> Unit) {
        viewModelScope.launch {
            operationMutex.withLock {
                try {
                    val next = withContext(ioDispatcher) {
                        operation()
                        val snapshot = engine.trackingSnapshot()
                        val activeEntries = snapshot.entries.filter { it.endEpochMs == null }
                        if (activeEntries.size > 1) {
                            throw OctaTimeException("OM-TIME-DB-002", "Mehrere aktive Zeiteinträge gefunden.")
                        }
                        TimeTrackingUiState(
                            activities = snapshot.activities.filterNot { it.archived }.sortedBy { it.name },
                            projects = snapshot.projects.filterNot { it.archived }.sortedBy { it.name },
                            entries = snapshot.entries,
                            activeEntry = activeEntries.singleOrNull(),
                        )
                    }
                    _state.value = _state.value.copy(
                        activities = next.activities,
                        projects = next.projects,
                        entries = next.entries,
                        activeEntry = next.activeEntry,
                        recoveryStatus = engine.recoveryStatus(next.activeEntry),
                    )
                } catch (error: CancellationException) {
                    throw error
                } catch (error: SQLiteException) {
                    showError(error)
                } catch (error: IllegalStateException) {
                    showError(error)
                } catch (error: IllegalArgumentException) {
                    showError(error)
                }
            }
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    fun clearExportStatus() {
        _state.value = _state.value.copy(exportStatus = null)
    }

    fun exportCsv(resolver: ContentResolver, uri: Uri) {
        if (_state.value.exportInProgress) {
            _state.value = _state.value.copy(exportStatus = "Ein CSV-Export läuft bereits.")
            return
        }
        _state.value = _state.value.copy(exportInProgress = true, exportStatus = "CSV-Export läuft …")
        viewModelScope.launch(ioDispatcher) {
            try {
                val snapshot = engine.exportSnapshot()
                val csv = TimeRules.csvForEntries(
                    entries = snapshot.entries,
                    activities = snapshot.activities,
                    projects = snapshot.projects,
                    zoneId = ZoneId.systemDefault(),
                )
                val stream = resolver.openOutputStream(uri, "wt")
                    ?: throw IOException("Output stream unavailable")
                TimeRules.writeCsv(stream, csv)
                withContext(Dispatchers.Main) { finishExport("CSV-Datei erfolgreich gespeichert.") }
            } catch (error: OctaTimeException) {
                withContext(Dispatchers.Main) { finishExportDataError("${error.code}: ${error.message}") }
            } catch (error: SQLiteException) {
                withContext(Dispatchers.Main) { finishExportDataError("OM-TIME-EXPORT-002: Exportdaten konnten nicht gelesen werden.") }
            } catch (error: DateTimeException) {
                withContext(Dispatchers.Main) { finishExportDataError("OM-TIME-EXPORT-002: Exportdaten enthalten einen ungültigen Zeitpunkt.") }
            } catch (error: IllegalStateException) {
                withContext(Dispatchers.Main) { finishExportDataError("OM-TIME-EXPORT-002: Exportdaten konnten nicht verarbeitet werden.") }
            } catch (error: IOException) {
                withContext(Dispatchers.Main) { finishExportFileError() }
            } catch (error: SecurityException) {
                withContext(Dispatchers.Main) { finishExportFileError() }
            } catch (error: IllegalArgumentException) {
                withContext(Dispatchers.Main) { finishExportFileError() }
            }
        }
    }

    private fun finishExport(message: String) {
        _state.value = _state.value.copy(exportStatus = message, exportInProgress = false)
    }

    private fun finishExportFileError() {
        finishExport("OM-TIME-EXPORT-001: Die Datei konnte nicht gespeichert werden und kann unvollständig sein. Bitte prüfen oder löschen.")
    }

    private fun finishExportDataError(message: String) {
        finishExport("$message Eine möglicherweise angelegte Datei bitte prüfen oder löschen.")
    }

    fun cancelExport() {
        _state.value = _state.value.copy(exportStatus = "CSV-Export abgebrochen.")
    }

    fun exportPickerUnavailable() {
        _state.value = _state.value.copy(
            exportStatus = "OM-TIME-EXPORT-001: Keine Dateiauswahl verfügbar.",
        )
    }

    private fun showError(error: Exception) {
        val message = when (error) {
            is InvalidInputException ->
                "${error.code}: ${error.message.orEmpty()}"
            is OctaTimeException ->
                "${error.code}: ${error.message.orEmpty()}"
            else ->
                "OM-TIME-DB-006: Die lokale Datenbank konnte nicht verarbeitet werden."
        }.take(220)
        _state.value = _state.value.copy(error = message)
    }

    fun wallTime(): Long = clock.wallEpochMillis()
    fun monotonicTime(): Long = clock.monotonicElapsedMillis()

    fun checkActiveClock(wallNow: Long, monoNow: Long) {
        val current = _state.value
        val active = current.activeEntry ?: return
        if (current.recoveryStatus is ActiveRecoveryStatus.Recovered &&
            TimeRules.elapsedIfReliable(active, wallNow, monoNow) == null
        ) {
            engine.distrustActive(active.id)
            _state.value = current.copy(recoveryStatus = ActiveRecoveryStatus.RequiresReview(active))
        }
    }
}

class MainActivity : ComponentActivity() {
    private lateinit var createCsvDocument: androidx.activity.result.ActivityResultLauncher<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val viewModel = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val clock = AndroidClock()
                    return TimeTrackingViewModel(
                        TimeTrackingEngine(OctaDatabase(applicationContext), clock),
                        clock,
                    ) as T
                }
            },
        )[TimeTrackingViewModel::class.java]
        createCsvDocument = registerForActivityResult(
            ActivityResultContracts.CreateDocument("text/csv"),
        ) { uri ->
            if (uri == null) viewModel.cancelExport()
            else viewModel.exportCsv(applicationContext.contentResolver, uri)
        }
        setContent {
            OctaMobileTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    StartScreen(
                        viewModel = viewModel,
                        onRequestCsvExport = {
                            try {
                                createCsvDocument.launch("octamobile-${System.currentTimeMillis()}.csv")
                            } catch (error: ActivityNotFoundException) {
                                viewModel.exportPickerUnavailable()
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StartScreen(
    viewModel: TimeTrackingViewModel,
    onRequestCsvExport: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var showActivityDialog by remember { mutableStateOf(false) }
    var showProjectDialog by remember { mutableStateOf(false) }
    var showExportWarning by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(viewModel.wallTime()) }
    var monotonicNow by remember { mutableStateOf(viewModel.monotonicTime()) }

    LaunchedEffect(state.activeEntry?.id) {
        while (state.activeEntry != null) {
            now = viewModel.wallTime()
            monotonicNow = viewModel.monotonicTime()
            viewModel.checkActiveClock(now, monotonicNow)
            delay(1000)
        }
    }

    state.error?.let { error ->
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            confirmButton = { TextButton(onClick = viewModel::clearError) { Text("OK") } },
            title = { Text("Datenbank- oder Eingabefehler") },
            text = { Text(error) },
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("OctaMobile", style = MaterialTheme.typography.headlineMedium)
        Text("Lokale Zeiterfassung", style = MaterialTheme.typography.bodyMedium)

        ActiveEntryCard(
            state.activeEntry,
            state.activities,
            state.recoveryStatus,
            now,
            monotonicNow,
        ) { viewModel.stop() }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = { showActivityDialog = true }) {
                Text("Tätigkeit anlegen")
            }
            OutlinedButton(onClick = { showProjectDialog = true }) {
                Text("Projekt anlegen")
            }
            OutlinedButton(onClick = { showExportWarning = true }, enabled = !state.exportInProgress) {
                Text("CSV exportieren")
            }
        }

        state.exportStatus?.let { status ->
            Text(status)
            TextButton(onClick = viewModel::clearExportStatus) {
                Text("Meldung schließen")
            }
        }

        Text(
            "Tätigkeiten",
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        if (state.activities.isEmpty()) {
            Text("Noch keine Tätigkeiten angelegt.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(0.5f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(state.activities, key = { it.id }) { activity ->
                    ActivityRow(
                        activity = activity,
                        activeEntry = state.activeEntry,
                        onStart = { viewModel.switchTo(activity.id) },
                        onArchive = { viewModel.archiveActivity(activity.id) },
                    )
                }
            }
        }

        if (state.projects.isNotEmpty()) {
            Text(
                "Projekte",
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            LazyColumn(
                modifier = Modifier.weight(0.25f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(state.projects, key = { it.id }) { project ->
                    ProjectRow(project) {
                        viewModel.archiveProject(project.id)
                    }
                }
            }
        }

        Text(
            "Zeitjournal",
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        if (state.entries.isEmpty()) {
            Text("Noch keine Einträge vorhanden.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(0.5f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(state.entries.take(20), key = { it.id }) { entry ->
                    val name = state.activities.firstOrNull { it.id == entry.activityId }?.name
                        ?: "Archivierte Tätigkeit"
                    EntryRow(entry, name)
                }
            }
        }
    }

    if (showProjectDialog) {
        NameDialog(
            title = "Projekt",
            label = "Projektname",
            onDismiss = { showProjectDialog = false },
            onConfirm = {
                viewModel.addProject(it)
                showProjectDialog = false
            },
        )
    }
    if (showActivityDialog) {
        ActivityDialog(
            projects = state.projects,
            onDismiss = { showActivityDialog = false },
            onConfirm = { name, projectId ->
                viewModel.addActivity(name, projectId)
                showActivityDialog = false
            },
        )
    }
    if (showExportWarning) {
        AlertDialog(
            onDismissRequest = { showExportWarning = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExportWarning = false
                        onRequestCsvExport()
                    },
                ) { Text("Export bestätigen") }
            },
            dismissButton = {
                TextButton(onClick = { showExportWarning = false }) {
                    Text("Abbrechen")
                }
            },
            title = { Text("Arbeitszeitdaten exportieren") },
            text = {
                Text(
                    "Die CSV-Datei enthält Tätigkeiten, Projekte, Zeitpunkte und Unsicherheitsmarkierungen. " +
                        "Die Datei ist nicht automatisch verschlüsselt. Prüfen Sie das Ziel sorgfältig.",
                )
            },
        )
    }
}

@Composable
private fun ActiveEntryCard(
    entry: TimeEntry?,
    activities: List<Activity>,
    recoveryStatus: ActiveRecoveryStatus,
    now: Long,
    monotonicNow: Long,
    onStop: () -> Unit,
) {
    val activeName = entry?.let { active ->
        activities.firstOrNull { it.id == active.activityId }?.name
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
    ) {
        Text(
            text = if (activeName == null) "Keine Tätigkeit läuft" else "Läuft: $activeName",
            style = MaterialTheme.typography.titleMedium,
        )
        if (entry != null) {
            val duration = if (recoveryStatus is ActiveRecoveryStatus.Recovered &&
                recoveryStatus.entry.id == entry.id
            ) {
                TimeRules.elapsedIfReliable(entry, now, monotonicNow)
            } else null
            if (duration != null) {
                Text("Dauer: ${formatDuration(duration)}")
            } else {
                Text("Dauer nicht verlässlich verfügbar; Eintrag bitte prüfen.")
            }
            Text("Beginn: ${formatInstant(entry.startEpochMs)}")
            if (entry.uncertain) {
                Text("Uhrzeitänderung erkannt – Dauer bitte prüfen.")
            }
            if (recoveryStatus is ActiveRecoveryStatus.RequiresReview) {
                Text(
                    "Nach Neustart prüfen: Die Dauer ist nicht vollständig verlässlich.",
                )
            }
            OutlinedButton(onClick = onStop) { Text("Stoppen") }
        }
    }
}

@Composable
private fun ActivityRow(
    activity: Activity,
    activeEntry: TimeEntry?,
    onStart: () -> Unit,
    onArchive: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = activity.name,
            modifier = Modifier.weight(1f),
        )
        val active = activeEntry?.activityId == activity.id
        if (active) {
            OutlinedButton(onClick = onStart, enabled = false) { Text("Aktiv") }
        } else {
            Button(onClick = onStart) { Text("Starten") }
        }
        TextButton(onClick = onArchive) { Text("Archivieren") }
    }
}

@Composable
private fun ProjectRow(project: Project, onArchive: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(project.name, modifier = Modifier.weight(1f))
        TextButton(onClick = onArchive) { Text("Archivieren") }
    }
}

@Composable
private fun EntryRow(entry: TimeEntry, activityName: String) {
    val end = entry.endEpochMs
    val status = when {
        end == null -> "läuft"
        entry.uncertain -> "beendet, unsicher"
        else -> "beendet"
    }
    val duration = if (!entry.uncertain && end != null && end >= entry.startEpochMs) {
        end - entry.startEpochMs
    } else null
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("$activityName – $status")
        Text(
            "${formatInstant(entry.startEpochMs)}" +
                if (end != null) " bis ${formatInstant(end)}" else "",
            style = MaterialTheme.typography.bodySmall,
        )
        if (duration != null) {
            Text("Dauer: ${formatDuration(duration)}")
        }
    }
}

@Composable
private fun NameDialog(
    title: String,
    label: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    val validation = TimeRules.validateName(name)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name) },
                enabled = validation == null,
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(label) },
                isError = name.isNotBlank() && validation != null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (validation == null) onConfirm(name) }),
            )
        },
    )
}

@Composable
private fun ActivityDialog(
    projects: List<Project>,
    onDismiss: () -> Unit,
    onConfirm: (String, Long?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var projectIndex by remember { mutableStateOf(-1) }
    val validation = TimeRules.validateName(name)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        name,
                        if (projectIndex >= 0) projects[projectIndex].id else null,
                    )
                },
                enabled = validation == null,
            ) { Text("Speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
        title = { Text("Tätigkeit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tätigkeitsname") },
                    isError = name.isNotBlank() && validation != null,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                )
                if (projects.isNotEmpty()) {
                    Text("Projekt:")
                    projects.forEachIndexed { index, project ->
                        OutlinedButton(
                            onClick = { projectIndex = if (projectIndex == index) -1 else index },
                            enabled = true,
                        ) {
                            Text(
                                if (projectIndex == index) "Ausgewählt: ${project.name}"
                                else project.name,
                            )
                        }
                    }
                }
            }
        },
    )
}

private fun formatDuration(durationMs: Long): String {
    val duration = Duration.ofMillis(durationMs)
    val hours = duration.toHours()
    val minutes = duration.minus(Duration.ofHours(hours)).toMinutes()
    val seconds = duration.seconds % 60
    return String.format(Locale.GERMANY, "%02d:%02d:%02d", hours, minutes, seconds)
}

private fun formatInstant(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"))
