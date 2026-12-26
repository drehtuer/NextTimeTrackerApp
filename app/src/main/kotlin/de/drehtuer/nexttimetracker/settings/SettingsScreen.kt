package de.drehtuer.nexttimetracker.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.drehtuer.nexttimetracker.domain.UndoTime
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.ui.ScreenFrame
import de.drehtuer.nexttimetracker.ui.ScreenServices
import de.drehtuer.nexttimetracker.ui.SectionLabel
import de.drehtuer.nexttimetracker.ui.TitleBar
import de.drehtuer.nexttimetracker.ui.undoBarFor

/** Every change of a setting counts at once. */
@Composable
fun SettingsScreen(services: ScreenServices, send: (NavigationEvent) -> Unit) {
    val current by remember(services) { services.observe() }.collectAsStateWithLifecycle(null)
    val shown = current ?: return
    val settings = shown.snapshot.settings
    ScreenFrame(
        topBar = { TitleBar("Settings", onBack = { send(NavigationEvent.Back()) }) },
        undo = undoBarFor(shown, services),
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            SectionLabel("Tracking", Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            SeveralActivities(settings.severalActivities) { several ->
                services.launch { services.tracking.setSeveralActivities(several) }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            SectionLabel("Time to undo", Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            UndoTimes(settings.undoTime) { services.launch { services.tracking.setUndoTime(it) } }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            SectionLabel("Data", Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            DataSection(shown, services, send)
            HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            SectionLabel("About", Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            AboutSection()
        }
    }
}

@Composable
private fun SeveralActivities(isOn: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(isOn, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Several activities at a time", style = MaterialTheme.typography.bodyLarge)
            Explanation(severalActivitiesText(isOn))
        }
        Switch(isOn, onCheckedChange = null)
    }
}

@Composable
private fun UndoTimes(chosen: UndoTime, onChoose: (UndoTime) -> Unit) {
    Explanation(
        "How long you can undo after you start, switch or stop an activity.",
        Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
    )
    Column(Modifier.selectableGroup()) {
        for (time in UndoTime.entries) {
            Row(
                Modifier.fillMaxWidth().selectable(time == chosen, role = Role.RadioButton) { onChoose(time) }
                    .heightIn(min = 48.dp).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(time == chosen, onClick = null)
                Text(undoTimeText(time), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
internal fun Explanation(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

fun severalActivitiesText(isOn: Boolean): String = if (isOn) {
    "If you turn this off while several are running, only the one you started last keeps running."
} else {
    "Starting an activity stops the one that is running."
}

fun undoTimeText(time: UndoTime): String = if (time == UndoTime.OFF) "Off" else "${time.seconds} seconds"
