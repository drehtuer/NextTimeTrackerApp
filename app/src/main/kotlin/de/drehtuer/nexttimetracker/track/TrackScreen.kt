package de.drehtuer.nexttimetracker.track

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.theme.tabular
import de.drehtuer.nexttimetracker.ui.ActivitySymbol
import de.drehtuer.nexttimetracker.ui.EmptyScreen
import de.drehtuer.nexttimetracker.ui.FilledAction
import de.drehtuer.nexttimetracker.ui.NoActivitiesYet
import de.drehtuer.nexttimetracker.ui.ScreenFrame
import de.drehtuer.nexttimetracker.ui.ScreenServices
import de.drehtuer.nexttimetracker.ui.TextAction
import de.drehtuer.nexttimetracker.ui.TitleBar
import de.drehtuer.nexttimetracker.ui.UndoBar

/** Starts, switches and stops activities. */
@Composable
fun TrackScreen(services: ScreenServices, send: (NavigationEvent) -> Unit) {
    val current by remember(services) { services.observe() }.collectAsStateWithLifecycle(null)
    val shown = current ?: return
    val rows = trackRows(shown.snapshot, shown.now)
    val create = { send(NavigationEvent.CreateActivity) }
    ScreenFrame(
        topBar = {
            TitleBar("Track", onBack = { send(NavigationEvent.Back()) }) {
                if (rows.isNotEmpty()) TextAction("New", create, icon = R.drawable.ic_add, spoken = "New activity")
            }
        },
        undo = shown.undo?.let { offer ->
            { UndoBar(offer, services.clock, onUndo = { services.launch { services.tracking.undo() } }) }
        },
    ) {
        when {
            shown.snapshot.activities.isEmpty() -> NoActivitiesYet(create)

            rows.isEmpty() -> EmptyScreen(
                R.drawable.ic_archive,
                "All activities are archived",
                "Create a new one, or restore one under Activities.",
            ) { FilledAction("Create activity", create, icon = R.drawable.ic_add) }

            else -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(rows, key = { it.activity.id }) { row ->
                    TrackRowItem(row) { services.launch { services.tracking.select(row.activity.id) } }
                }
            }
        }
    }
}

@Composable
private fun TrackRowItem(row: TrackRow, onSelect: () -> Unit) {
    val colours = MaterialTheme.colorScheme
    Surface(
        color = if (row.since == null) colours.surfaceContainer else colours.primaryContainer,
        contentColor = if (row.since == null) colours.onSurface else colours.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        // Outside of the row, whose own texts are replaced by one that says what happens.
        Column(Modifier.clickable(role = Role.Button, onClick = onSelect)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 12.dp, end = 16.dp)
                    .padding(vertical = 8.dp).clearAndSetSemantics { contentDescription = row.spoken },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActivitySymbol(row.activity.colour, row.activity.icon)
                Column(Modifier.weight(1f)) {
                    Text(
                        row.activity.name,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (row.since != null) {
                        Text(
                            "Running since ${row.since} · ${row.duration}",
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                        )
                    }
                }
                if (row.since == null) {
                    Icon(painterResource(R.drawable.ic_play), null, tint = colours.onSurfaceVariant)
                } else {
                    Icon(painterResource(R.drawable.ic_stop), null)
                    Text("Stop", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
