package de.drehtuer.nexttimetracker.activities

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.inListOrder
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.ui.ActivitySymbol
import de.drehtuer.nexttimetracker.ui.NoActivitiesYet
import de.drehtuer.nexttimetracker.ui.ScreenFrame
import de.drehtuer.nexttimetracker.ui.ScreenServices
import de.drehtuer.nexttimetracker.ui.SectionLabel
import de.drehtuer.nexttimetracker.ui.TextAction
import de.drehtuer.nexttimetracker.ui.TitleBar
import de.drehtuer.nexttimetracker.ui.undoBarFor

/** All activities, the archived ones last. */
@Composable
fun ActivityListScreen(services: ScreenServices, send: (NavigationEvent) -> Unit) {
    val current by remember(services) { services.observe() }.collectAsStateWithLifecycle(null)
    val shown = current ?: return
    val (archived, active) = shown.snapshot.activities.inListOrder().partition { it.archived }
    val create = { send(NavigationEvent.CreateActivity) }
    ScreenFrame(
        topBar = {
            TitleBar("Activities", onBack = { send(NavigationEvent.Back()) }) {
                if (shown.snapshot.activities.isNotEmpty()) {
                    TextAction("New", create, icon = R.drawable.ic_add, spoken = "New activity")
                }
            }
        },
        undo = undoBarFor(shown, services),
    ) {
        if (shown.snapshot.activities.isEmpty()) {
            NoActivitiesYet(create)
        } else {
            LazyColumn {
                items(active, key = { it.id }) { ActivityItem(it, send) }
                if (archived.isNotEmpty()) {
                    item { SectionLabel("Archived", Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)) }
                }
                items(archived, key = { it.id }) { ActivityItem(it, send) }
            }
        }
    }
}

@Composable
private fun ActivityItem(activity: Activity, send: (NavigationEvent) -> Unit) {
    val colours = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { send(NavigationEvent.OpenActivity(activity.id)) }
            .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActivitySymbol(activity.colour, activity.icon)
        Text(
            activity.name,
            Modifier.weight(1f),
            color = if (activity.archived) colours.onSurfaceVariant else colours.onSurface,
            style = MaterialTheme.typography.bodyLarge,
        )
        Icon(painterResource(R.drawable.ic_chevron_right), null, tint = colours.onSurfaceVariant)
    }
}
