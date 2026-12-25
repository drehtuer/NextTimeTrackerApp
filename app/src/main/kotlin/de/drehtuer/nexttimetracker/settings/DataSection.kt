package de.drehtuer.nexttimetracker.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.ui.ErrorText
import de.drehtuer.nexttimetracker.ui.ScreenServices
import de.drehtuer.nexttimetracker.ui.Shown
import kotlinx.coroutines.launch

private const val DISABLED_ALPHA = 0.38f

/** Import and export. Android's file pickers give access to the chosen file, so the app needs no permission. */
@Composable
fun DataSection(shown: Shown, services: ScreenServices, send: (NavigationEvent) -> Unit) {
    // Backup files have no type of their own, so a filter would hide them.
    val importPicker = rememberLauncherForActivityResult(OpenDocument()) { chosen ->
        chosen?.let { send(NavigationEvent.OpenImport(it.toString())) }
    }
    DataRow("Import from SimpleTimeTracker", "Reads a backup or CSV file.") { importPicker.launch(arrayOf("*/*")) }
    Export(shown, services)
}

@Composable
private fun Export(shown: Shown, services: ScreenServices) {
    var hasRecords by remember(services) { mutableStateOf(false) }
    LaunchedEffect(shown.snapshot) { hasRecords = services.exporting.hasRecords() }

    var result by rememberSaveable { mutableStateOf<ExportResult?>(null) }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(CreateDocument("text/csv")) { chosen ->
        if (chosen != null) {
            result = null
            scope.launch { result = services.await { exportTo(chosen.toString(), services) } }
        }
    }
    DataRow(
        "Export as CSV",
        if (hasRecords) "All finished records, for a spreadsheet." else "There are no finished records yet.",
        enabled = hasRecords,
    ) { picker.launch(exportName(shown.now)) }
    result?.let { ExportMessage(it) }
}

@Composable
private fun ExportMessage(result: ExportResult) {
    Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
        if (result.records == null) {
            ErrorText("The file could not be written. It may be incomplete.")
        } else {
            Text(
                "Exported. Records: ${result.records}",
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun DataRow(name: String, text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp)
            .alpha(if (enabled) 1f else DISABLED_ALPHA),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(name, style = MaterialTheme.typography.bodyLarge)
        Explanation(text)
    }
}
