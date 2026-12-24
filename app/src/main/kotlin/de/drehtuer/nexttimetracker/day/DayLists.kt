package de.drehtuer.nexttimetracker.day

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.DayTotals
import de.drehtuer.nexttimetracker.domain.durationText
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.theme.ActivityColour
import de.drehtuer.nexttimetracker.theme.LocalDarkTheme
import de.drehtuer.nexttimetracker.theme.tabular
import de.drehtuer.nexttimetracker.ui.ActivitySymbol
import de.drehtuer.nexttimetracker.ui.SideOrBelow
import de.drehtuer.nexttimetracker.ui.UntrackedSymbol
import de.drehtuer.nexttimetracker.ui.dashedBorder

/**
 * Every day opens at its start, but today at its end, and there again when an entry is added at the end. Otherwise it
 * stays where the user has scrolled to, also after the screen of an entry is closed.
 */
@Composable
fun EntryList(day: DayModel, entries: List<EntryRow>, send: (NavigationEvent) -> Unit) {
    val latest = entries.lastOrNull()?.start.takeIf { day.isToday }
    key(day.date, latest) {
        LazyColumn(
            state = rememberLazyListState(if (day.isToday) entries.lastIndex.coerceAtLeast(0) else 0),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(entries) { entry -> EntryItem(entry) { send(entry.opens) } }
        }
    }
}

@Composable
private fun EntryItem(entry: EntryRow, onOpen: () -> Unit) {
    val colours = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val look = when {
        entry.activity == null -> Modifier.dashedBorder(colours.outline, corner = 12.dp)
        entry.running -> Modifier.background(colours.surfaceContainer).border(2.dp, colours.primary, shape)
        else -> Modifier.background(colours.surfaceContainer)
    }
    Box(Modifier.clip(shape).then(look).clickable(role = Role.Button, onClick = onOpen)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 12.dp, vertical = 8.dp)
                .clearAndSetSemantics { contentDescription = entry.spoken },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Symbol(entry.activity)
            SideOrBelow(
                Modifier.weight(1f),
                side = { Text(entry.duration, style = MaterialTheme.typography.titleMedium.tabular()) },
            ) { EntryTexts(entry) }
            if (entry.activity == null) {
                Icon(painterResource(R.drawable.ic_add), null, Modifier.size(20.dp), tint = colours.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EntryTexts(entry: EntryRow) {
    val colours = MaterialTheme.colorScheme
    Column {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                entry.activity?.name ?: "Untracked",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = if (entry.activity == null) colours.onSurfaceVariant else colours.onSurface,
                style = MaterialTheme.typography.titleMedium,
            )
            if (entry.running) RunningMark()
        }
        Text(
            entry.times,
            color = colours.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium.tabular(),
        )
        if (entry.beganBefore) Note(R.drawable.ic_day_before, "Began the day before")
        if (entry.continuesAfter) Note(R.drawable.ic_day_after, "Continues the next day")
    }
}

@Composable
private fun RunningMark() {
    val colours = MaterialTheme.colorScheme
    Row(
        Modifier.background(
            colours.primaryContainer,
            MaterialTheme.shapes.small,
        ).padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_play), null, Modifier.size(14.dp), tint = colours.onPrimaryContainer)
        Text("Running", color = colours.onPrimaryContainer, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun Note(@DrawableRes icon: Int, text: String) {
    val colour = MaterialTheme.colorScheme.onSurfaceVariant
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, Modifier.size(16.dp), tint = colour)
        Text(text, color = colour, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Every bar is as long as its part of the longest time. */
@Composable
fun TotalList(totals: DayTotals) {
    val longest = maxOf(totals.untracked, totals.activities.maxOfOrNull { it.minutes } ?: 0)
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)) {
        items(totals.activities) { TotalItem(it.activity, it.minutes, longest) }
        if (totals.untracked > 0) item { TotalItem(null, totals.untracked, longest) }
    }
}

@Composable
private fun TotalItem(activity: Activity?, minutes: Long, longest: Long) {
    val colours = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 4.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Symbol(activity, small = true)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SideOrBelow(
                Modifier.fillMaxWidth(),
                side = { Text(durationText(minutes), style = MaterialTheme.typography.titleMedium.tabular()) },
            ) {
                Text(
                    activity?.name ?: "Untracked",
                    color = if (activity == null) colours.onSurfaceVariant else colours.onSurface,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Box(Modifier.fillMaxWidth().background(colours.surfaceContainerHigh, CircleShape)) {
                val look = if (activity == null) {
                    Modifier.dashedBorder(colours.outline, corner = 3.dp, width = 1.dp)
                } else {
                    Modifier.background(ActivityColour.of(activity.colour).shade(LocalDarkTheme.current), CircleShape)
                }
                Box(Modifier.fillMaxWidth(barPart(minutes, longest)).height(6.dp).then(look))
            }
        }
    }
}

private const val SHORTEST_BAR = 0.02f

/** Also a time of 0 minutes has a bar that can be seen. */
fun barPart(minutes: Long, longest: Long): Float =
    if (longest == 0L) SHORTEST_BAR else (minutes.toFloat() / longest).coerceAtLeast(SHORTEST_BAR)

@Composable
private fun Symbol(activity: Activity?, small: Boolean = false) {
    val size = if (small) 32.dp else 40.dp
    if (activity == null) UntrackedSymbol(size) else ActivitySymbol(activity.colour, activity.icon, size)
}
