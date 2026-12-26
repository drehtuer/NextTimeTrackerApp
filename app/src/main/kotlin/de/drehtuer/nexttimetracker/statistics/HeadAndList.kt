package de.drehtuer.nexttimetracker.statistics

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

private val LEAST_FOR_LIST = 144.dp

/** The [head] stays while the [list] scrolls. If this would leave too little of the list, both scroll together. */
@Composable
fun HeadAndList(head: @Composable () -> Unit, list: @Composable () -> Unit) {
    BoxWithConstraints {
        val room = constraints.maxHeight
        Box(Modifier.verticalScroll(rememberScrollState())) {
            Layout(content = {
                Box { head() }
                Box(Modifier.verticalScroll(rememberScrollState())) { list() }
            }) { (first, second), constraints ->
                val width = constraints.maxWidth
                val top = first.measure(Constraints.fixedWidth(width))
                val left = room - top.height
                val height = if (left >= LEAST_FOR_LIST.roundToPx()) left else second.maxIntrinsicHeight(width)
                val bottom = second.measure(Constraints(minWidth = width, maxWidth = width, maxHeight = height))
                layout(width, top.height + bottom.height) {
                    top.placeRelative(0, 0)
                    bottom.placeRelative(0, top.height)
                }
            }
        }
    }
}
