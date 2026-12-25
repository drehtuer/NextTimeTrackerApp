package de.drehtuer.nexttimetracker.importing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.theme.tabular
import de.drehtuer.nexttimetracker.ui.ActivitySymbol
import de.drehtuer.nexttimetracker.ui.EmptyScreen
import de.drehtuer.nexttimetracker.ui.FilledAction
import de.drehtuer.nexttimetracker.ui.ScreenFrame
import de.drehtuer.nexttimetracker.ui.ScreenServices
import de.drehtuer.nexttimetracker.ui.SectionLabel
import de.drehtuer.nexttimetracker.ui.TitleBar
import de.drehtuer.nexttimetracker.ui.undoBarFor
import kotlinx.coroutines.delay

/** Shows what an import would do, carries it out when the user confirms, and says what it did. */
@Composable
fun ImportScreen(services: ScreenServices, screen: Screen.Import, send: (NavigationEvent) -> Unit) {
    val current by remember(services) { services.observe() }.collectAsStateWithLifecycle(null)
    val shown = current ?: return
    val model = rememberSaveable(saver = ImportModel.saver(services)) { ImportModel(services) }
    LaunchedEffect(model) { model.read(screen.address) }

    val back = { send(NavigationEvent.Back()) }
    val state = model.state
    ScreenFrame(
        topBar = { TitleBar("Import", back) },
        undo = undoBarFor(shown, services),
        bottomBar = when {
            state is ImportState.Preview && !state.plan.isEmpty -> {
                // Goes on if the user leaves the screen.
                { BottomAction("Import") { services.launch(model::confirm) } }
            }

            state is ImportState.Done -> {
                { BottomAction("Done", back) }
            }

            else -> null
        },
    ) {
        when (state) {
            ImportState.Reading -> Waiting("Reading the file")
            is ImportState.Preview -> if (state.plan.isEmpty) NothingToImport(state, back) else Preview(state)
            ImportState.Importing -> Waiting("Importing")
            is ImportState.Done -> Result(state)
            is ImportState.Failed -> Failure(state.reason, back)
        }
    }
}

@Composable
private fun BottomAction(text: String, onClick: () -> Unit) {
    FilledAction(
        text,
        onClick,
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/** Most files are read so fast that a progress indicator would only flicker. */
private const val PATIENCE_MILLIS = 500L

@Composable
private fun Waiting(text: String) {
    var takesLong by remember(text) { mutableStateOf(false) }
    LaunchedEffect(text) {
        delay(PATIENCE_MILLIS)
        takesLong = true
    }
    if (!takesLong) return
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Preview(preview: ImportState.Preview) {
    val plan = preview.plan
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (preview.hasChanged) ChangedInTheMeantime(Modifier.padding(bottom = 8.dp))
        Count(CountRow("Records to add", plan.records.size))
        periodText(plan, preview.data.file.zone)?.let { Explanation(it) }
        if (plan.newActivities.isNotEmpty()) {
            Section("New activities")
            plan.newActivities.forEach { NewActivity(it) }
        }
        NotImported(preview)
    }
}

@Composable
private fun NothingToImport(preview: ImportState.Preview, onBack: () -> Unit) {
    Column {
        if (preview.hasChanged) ChangedInTheMeantime(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        Box(Modifier.weight(1f)) {
            EmptyScreen(
                R.drawable.ic_info,
                "Nothing to import",
                "Everything in this file is already in the app, or cannot be imported.",
            ) {
                Column { NotImported(preview) }
                FilledAction("Back", onBack)
            }
        }
    }
}

@Composable
private fun ChangedInTheMeantime(modifier: Modifier) {
    Text(
        "Your records have changed in the meantime. Importing now does this:",
        modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyLarge,
    )
}

/** What the import changes or leaves out, and what it cannot know. */
@Composable
private fun NotImported(preview: ImportState.Preview) {
    val rows = notImportedRows(preview.plan)
    if (rows.isNotEmpty()) {
        Section("Not imported as they are")
        rows.forEach { Count(it) }
    }
    localTimesText(preview.data.file)?.let { Explanation(it, Modifier.padding(top = 16.dp)) }
    Explanation(NEVER_IMPORTED, Modifier.padding(top = 16.dp))
}

@Composable
private fun Result(done: ImportState.Done) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            "Import finished",
            Modifier.padding(bottom = 8.dp).semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            style = MaterialTheme.typography.headlineSmall,
        )
        Count(CountRow("Records added", done.records))
        Count(CountRow("Activities added", done.activities))
    }
}

@Composable
private fun Failure(reason: ImportFailure, onBack: () -> Unit) {
    val (title, text) = failureTexts(reason)
    EmptyScreen(R.drawable.ic_error, title, text) { FilledAction("Back", onBack) }
}

@Composable
private fun Section(text: String) = SectionLabel(text, Modifier.padding(top = 24.dp, bottom = 4.dp))

@Composable
private fun Count(row: CountRow) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(row.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text("${row.number}", style = MaterialTheme.typography.bodyLarge.tabular())
    }
}

@Composable
private fun NewActivity(activity: Activity) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActivitySymbol(activity.colour, activity.icon, 32.dp)
        Text(activity.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Explanation(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}
