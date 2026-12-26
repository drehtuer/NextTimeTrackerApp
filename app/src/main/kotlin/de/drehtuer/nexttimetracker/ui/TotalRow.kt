package de.drehtuer.nexttimetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.durationText
import de.drehtuer.nexttimetracker.theme.ActivityColour
import de.drehtuer.nexttimetracker.theme.LocalDarkTheme
import de.drehtuer.nexttimetracker.theme.tabular

/**
 * How much time an [activity] took, or without one how much was untracked. The bar takes [part] of its line, and is
 * missing if that is null. [isMuted] takes away the colour.
 */
@Composable
fun TotalRow(
    activity: Activity?,
    minutes: Long,
    part: Float?,
    modifier: Modifier = Modifier,
    isMuted: Boolean = false,
) {
    val colours = MaterialTheme.colorScheme
    val quiet = colours.onSurfaceVariant
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (activity == null) {
            UntrackedSymbol(32.dp)
        } else {
            ActivitySymbol(activity.colour, activity.icon, 32.dp, isMuted)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SideOrBelow(
                Modifier.fillMaxWidth(),
                side = {
                    Text(
                        durationText(minutes),
                        color = if (isMuted) quiet else colours.onSurface,
                        style = MaterialTheme.typography.titleMedium.tabular(),
                    )
                },
            ) {
                Text(
                    activity?.name ?: "Untracked",
                    color = if (activity == null || isMuted) quiet else colours.onSurface,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            TotalBar(activity, part, isMuted)
        }
    }
}

@Composable
private fun TotalBar(activity: Activity?, part: Float?, isMuted: Boolean) {
    val colours = MaterialTheme.colorScheme
    val look = when {
        activity == null -> Modifier.dashedBorder(colours.outline, corner = 3.dp, width = 1.dp)
        isMuted -> Modifier.background(colours.outline, CircleShape)
        else -> Modifier.background(ActivityColour.of(activity.colour).shade(LocalDarkTheme.current), CircleShape)
    }
    Box(Modifier.fillMaxWidth().height(6.dp).background(colours.surfaceContainerHigh, CircleShape)) {
        if (part != null) Box(Modifier.fillMaxWidth(part).height(6.dp).then(look))
    }
}

private const val SHORTEST_BAR = 0.02f

/** Also a time of 0 minutes has a bar that can be seen. */
fun barPart(minutes: Long, longest: Long): Float =
    if (longest == 0L) SHORTEST_BAR else (minutes.toFloat() / longest).coerceAtLeast(SHORTEST_BAR)
