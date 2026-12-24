package de.drehtuer.nexttimetracker.day

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.DayCalculator
import de.drehtuer.nexttimetracker.domain.RecordTarget
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.theme.tabular
import de.drehtuer.nexttimetracker.ui.ActivitySymbol
import de.drehtuer.nexttimetracker.ui.Below
import de.drehtuer.nexttimetracker.ui.DateDialog
import de.drehtuer.nexttimetracker.ui.EmptyScreen
import de.drehtuer.nexttimetracker.ui.FilledAction
import de.drehtuer.nexttimetracker.ui.NoActivitiesYet
import de.drehtuer.nexttimetracker.ui.ScreenFrame
import de.drehtuer.nexttimetracker.ui.ScreenServices
import de.drehtuer.nexttimetracker.ui.SideOrBelow
import de.drehtuer.nexttimetracker.ui.SymbolButton
import de.drehtuer.nexttimetracker.ui.TextAction
import de.drehtuer.nexttimetracker.ui.UntrackedSymbol
import de.drehtuer.nexttimetracker.ui.undoBarFor
import kotlinx.coroutines.flow.map

/** The home screen: what a day looked like, and what is running now. */
@Composable
fun DayScreen(services: ScreenServices, screen: Screen.Day, send: (NavigationEvent) -> Unit) {
    // The model comes with what it was made from, so a new date is never shown with the records of the one before.
    val current by remember(services, screen.date) {
        services.observe { DayCalculator.rangeOf(shownDate(screen.date, it), it.zone) }
            .map { it to dayModel(it.snapshot, shownDate(screen.date, it.now), it.now) }
    }.collectAsStateWithLifecycle(null)
    val (shown, day) = current ?: return
    var showsTotals by rememberSaveable { mutableStateOf(false) }
    var choosesDate by rememberSaveable { mutableStateOf(false) }

    ScreenFrame(
        topBar = {
            Column {
                DayBar(day, onChooseDate = { choosesDate = true }, send)
                if (day.content != DayContent.NoActivities) {
                    ViewBar(day, showsTotals, { showsTotals = it }, send)
                }
            }
        },
        undo = undoBarFor(shown, services),
        bottomBar = day.running?.let { { RunningBar(it, onTrack = { send(NavigationEvent.OpenTrack) }) } },
    ) { DayBody(day, showsTotals, send) }

    if (choosesDate) {
        DateDialog(
            title = "Choose a day",
            confirm = "Show day",
            date = day.date,
            latest = day.today,
            onChoose = {
                choosesDate = false
                send(day.choose(it))
            },
            onCancel = { choosesDate = false },
            onToday = {
                choosesDate = false
                send(NavigationEvent.ChooseDate(null))
            },
        )
    }
}

@Composable
private fun DayBody(day: DayModel, showsTotals: Boolean, send: (NavigationEvent) -> Unit) {
    when (val content = day.content) {
        DayContent.NoActivities -> NoActivitiesYet { send(NavigationEvent.CreateActivity) }

        DayContent.NoRecords -> EmptyScreen(
            R.drawable.ic_clock,
            "Nothing tracked yet",
            "Start an activity, or add a record for something you did earlier.",
        )

        is DayContent.BeforeFirstRecord -> EmptyScreen(
            R.drawable.ic_calendar,
            "Before your first record",
            "You started tracking on ${content.firstDate}.",
        )

        is DayContent.Tracked ->
            if (showsTotals) TotalList(content.totals) else EntryList(day, content.entries, send)
    }
}

/** The day with the arrows around it, and the ways to the other screens. */
@Composable
private fun DayBar(day: DayModel, onChooseDate: () -> Unit, send: (NavigationEvent) -> Unit) {
    val hasActivities = day.content != DayContent.NoActivities
    SideOrBelow(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp),
        below = Below.END,
        gap = 0.dp,
        side = {
            Row {
                SymbolButton(R.drawable.ic_activities, "Activities", { send(NavigationEvent.OpenActivities) })
                SymbolButton(R.drawable.ic_settings, "Settings", { send(NavigationEvent.OpenSettings) })
            }
        },
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SymbolButton(
                R.drawable.ic_chevron_left,
                "Previous day",
                { send(day.choose(day.date.minusDays(1))) },
                enabled = hasActivities,
            )
            DateButton(day, onChooseDate, Modifier.weight(1f))
            SymbolButton(
                R.drawable.ic_chevron_right,
                "Next day",
                { send(day.choose(day.date.plusDays(1))) },
                enabled = !day.isToday,
            )
        }
    }
}

@Composable
private fun DateButton(day: DayModel, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier.heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.clearAndSetSemantics {
                contentDescription = "${day.name}, ${day.dateText}. Choose a date"
                heading()
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(day.name, style = MaterialTheme.typography.titleLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val colour = MaterialTheme.colorScheme.onSurfaceVariant
                Text(
                    day.dateText,
                    Modifier.weight(1f, fill = false),
                    color = colour,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Icon(painterResource(R.drawable.ic_expand), null, Modifier.size(20.dp), tint = colour)
            }
        }
    }
}

/** Switches between entries and totals, and adds a record. */
@Composable
private fun ViewBar(
    day: DayModel,
    showsTotals: Boolean,
    onShowTotals: (Boolean) -> Unit,
    send: (NavigationEvent) -> Unit,
) {
    SideOrBelow(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 12.dp),
        below = Below.END,
        side = {
            TextAction(
                "Add",
                { send(NavigationEvent.OpenRecord(RecordTarget.New, date = day.date)) },
                icon = R.drawable.ic_add,
                spoken = "Add a record",
            )
        },
    ) {
        SingleChoiceSegmentedButtonRow {
            listOf("Entries" to false, "Totals" to true).forEachIndexed { index, (name, totals) ->
                SegmentedButton(
                    selected = totals == showsTotals,
                    onClick = { onShowTotals(totals) },
                    shape = SegmentedButtonDefaults.itemShape(index, count = 2),
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                ) { Text(name, maxLines = 1) }
            }
        }
    }
}

/** At the bottom on every day. Its background goes on behind the navigation bar. */
@Composable
private fun RunningBar(running: RunningNow, onTrack: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        SideOrBelow(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            below = Below.FULL_WIDTH,
            gapBelow = 8.dp,
            side = { FilledAction(running.button, onTrack) },
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (running.activity == null) {
                    UntrackedSymbol()
                } else {
                    ActivitySymbol(running.activity.colour, running.activity.icon)
                }
                Column {
                    Text(running.text, style = MaterialTheme.typography.titleMedium)
                    running.since?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                        )
                    }
                }
            }
        }
    }
}
