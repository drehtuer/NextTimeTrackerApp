package de.drehtuer.nexttimetracker.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Its parts share a line. If the text of all of them does not fit in one, each takes a line of its own. With
 * [mainIsLast], the last part is the main one: it gets all of the free width, and stands at the top of the lines.
 */
@Composable
fun SpreadOrStack(
    modifier: Modifier = Modifier,
    gap: Dp = 8.dp,
    gapBelow: Dp = 8.dp,
    mainIsLast: Boolean = false,
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { parts, constraints ->
        val width = constraints.maxWidth
        val needed = parts.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val free = width - needed.sum() - gap.roundToPx() * (parts.size - 1)
        if (free >= 0) {
            val placed = parts.mapIndexed { index, part ->
                val extra = if (!mainIsLast) {
                    free / parts.size
                } else if (index == parts.lastIndex) {
                    free
                } else {
                    0
                }
                part.measure(Constraints.fixedWidth(needed[index] + extra))
            }
            layout(width, placed.maxOf { it.height }) {
                var x = 0
                for (part in placed) {
                    part.placeRelative(x, 0)
                    x += part.width + gap.roundToPx()
                }
            }
        } else {
            val placed = parts.map { it.measure(Constraints.fixedWidth(width)) }
            layout(width, placed.sumOf { it.height } + gapBelow.roundToPx() * (parts.size - 1)) {
                var y = 0
                for (part in if (mainIsLast) placed.reversed() else placed) {
                    part.placeRelative(0, y)
                    y += part.height + gapBelow.roundToPx()
                }
            }
        }
    }
}
