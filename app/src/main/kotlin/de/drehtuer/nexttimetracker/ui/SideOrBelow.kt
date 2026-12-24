package de.drehtuer.nexttimetracker.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * [side] stands at the end of the line of [main], or below it if the text of both does not fit in one line. This
 * depends on the text and not on the font size, so it also helps with a long name.
 */
@Composable
fun SideOrBelow(
    modifier: Modifier = Modifier,
    below: Below = Below.START,
    gap: Dp = 12.dp,
    gapBelow: Dp = 0.dp,
    side: @Composable () -> Unit,
    main: @Composable () -> Unit,
) {
    Layout(content = {
        Box { main() }
        Box(propagateMinConstraints = true) { side() }
    }, modifier) { parts, constraints ->
        val (first, second) = parts
        val width = constraints.maxWidth
        val sideWidth = second.maxIntrinsicWidth(Constraints.Infinity)
        val fits = first.maxIntrinsicWidth(Constraints.Infinity) + gap.roundToPx() + sideWidth <= width
        val room = if (fits) width - sideWidth - gap.roundToPx() else width
        val top = first.measure(Constraints(maxWidth = room))
        val minWidth = if (!fits && below == Below.FULL_WIDTH) width else 0
        val other = second.measure(Constraints(minWidth = minWidth, maxWidth = width))
        if (fits) {
            val height = maxOf(top.height, other.height, constraints.minHeight)
            layout(width, height) {
                top.placeRelative(0, (height - top.height) / 2)
                other.placeRelative(width - other.width, (height - other.height) / 2)
            }
        } else {
            val offset = top.height + gapBelow.roundToPx()
            layout(width, maxOf(offset + other.height, constraints.minHeight)) {
                top.placeRelative(0, 0)
                other.placeRelative(if (below == Below.END) width - other.width else 0, offset)
            }
        }
    }
}
