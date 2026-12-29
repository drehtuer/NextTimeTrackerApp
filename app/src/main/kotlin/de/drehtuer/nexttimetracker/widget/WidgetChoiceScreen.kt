package de.drehtuer.nexttimetracker.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.inListOrder
import de.drehtuer.nexttimetracker.ui.ActivitySymbol
import de.drehtuer.nexttimetracker.ui.EmptyScreen
import de.drehtuer.nexttimetracker.ui.FilledAction
import de.drehtuer.nexttimetracker.ui.ScreenFrame
import de.drehtuer.nexttimetracker.ui.ScreenServices
import de.drehtuer.nexttimetracker.ui.TextAction
import de.drehtuer.nexttimetracker.ui.TitleBar

private val ID_SAVER = listSaver<Set<Long>, Long>(save = { it.toList() }, restore = { it.toSet() })

/** Chooses the activities of a widget. Those of the [stored] ones that are archived are not shown, but kept. */
@Composable
fun WidgetChoiceScreen(services: ScreenServices, stored: Set<Long>, end: WidgetChoiceEnd) {
    val current by remember(services) { services.observe() }.collectAsStateWithLifecycle(null)
    var chosen by rememberSaveable(stateSaver = ID_SAVER) { mutableStateOf(stored) }
    val shown = current ?: return
    val activities = shown.snapshot.activities.filter { !it.archived }.inListOrder()
    ScreenFrame(
        topBar = {
            TitleBar("Choose activities", end.back) {
                TextAction("Save", { end.save(chosen) }, enabled = activities.any { it.id in chosen })
            }
        },
    ) {
        if (activities.isEmpty()) {
            EmptyScreen(
                R.drawable.ic_activities,
                "No activities to choose",
                "Create one in the app first, then add the widget again.",
            ) { FilledAction("Open the app", end.openApp) }
        } else {
            LazyColumn {
                items(activities, key = { it.id }) { activity ->
                    ActivityChoice(activity, activity.id in chosen) { isChosen ->
                        chosen = if (isChosen) chosen + activity.id else chosen - activity.id
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityChoice(activity: Activity, isChosen: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(isChosen, role = Role.Checkbox, onValueChange = onChange)
            .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(isChosen, onCheckedChange = null)
        ActivitySymbol(activity.colour, activity.icon)
        Text(activity.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}
