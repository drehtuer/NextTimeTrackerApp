package de.drehtuer.nexttimetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.theme.ActivityColour
import de.drehtuer.nexttimetracker.theme.ActivityIcon
import de.drehtuer.nexttimetracker.theme.LocalDarkTheme

/** The part of a symbol that its icon takes. */
const val ICON_PART = 0.6f

/** Stands where the symbol of an activity would be. */
@Composable
fun UntrackedSymbol(size: Dp = 40.dp) {
    Box(
        Modifier.size(size).dashedBorder(MaterialTheme.colorScheme.outline, size / 2),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_untracked),
            contentDescription = null,
            Modifier.size(size * ICON_PART),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** What is untracked has a dashed outline, so that it looks different from every activity. */
fun Modifier.dashedBorder(colour: Color, corner: Dp, width: Dp = 2.dp): Modifier = drawBehind {
    val line = width.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(2 * line, 2 * line))
    drawRoundRect(
        colour,
        topLeft = Offset(line / 2, line / 2),
        size = Size(size.width - line, size.height - line),
        cornerRadius = CornerRadius(corner.toPx() - line / 2),
        style = Stroke(line, pathEffect = dash),
    )
}

/**
 * The icon of an activity on its colour, or without its colour if [isMuted]. Always next to its name, so a screen
 * reader skips it.
 */
@Composable
fun ActivitySymbol(colour: String, icon: String, size: Dp = 40.dp, isMuted: Boolean = false) {
    val dark = LocalDarkTheme.current
    val colours = MaterialTheme.colorScheme
    Box(
        Modifier.size(size)
            .background(
                if (isMuted) colours.surfaceContainerHigh else ActivityColour.of(colour).shade(dark),
                CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(ActivityIcon.of(icon).drawable),
            contentDescription = null,
            Modifier.size(size * ICON_PART),
            tint = if (isMuted) colours.onSurfaceVariant else ActivityColour.content(dark),
        )
    }
}
