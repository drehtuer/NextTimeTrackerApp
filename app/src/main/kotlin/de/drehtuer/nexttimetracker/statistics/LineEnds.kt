package de.drehtuer.nexttimetracker.statistics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.domain.Activity

/**
 * Moves symbols of [size] apart that would overlap if each stood at its [wanted] height. They stay as close to it as
 * they can, in the same order from top to bottom, and between 0 and [height]. All of them have to fit there.
 */
fun spread(wanted: List<Float>, size: Float, height: Float): List<Float> {
    val order = wanted.indices.sortedBy { wanted[it] }
    val centres = FloatArray(wanted.size)
    var free = size / 2
    for (index in order) {
        centres[index] = maxOf(wanted[index], free)
        free = centres[index] + size
    }
    free = height - size / 2
    for (index in order.reversed()) {
        centres[index] = minOf(centres[index], free)
        free = centres[index] - size
    }
    return centres.toList()
}

/** The symbol at the end of a line, and the thin line from the last point to it. */
data class LineEnd(val activity: Activity?, val from: Offset, val to: Offset, val centre: Offset)

private const val MANY_LINES = 10
private val EDGE = 8.dp
private val GAP = 2.dp

fun symbolSize(graph: GraphModel): Dp = if (graph.namedLines.size > MANY_LINES) 18.dp else 20.dp

/** The symbols are right after the last step that has a point, and may go a little beyond the top and the bottom. */
fun Density.lineEnds(graph: GraphModel, frame: GraphFrame): List<LineEnd> {
    val last = graph.steps.indexOfLast { it.minutes != null }
    val minutes = graph.steps[last].minutes.orEmpty()
    val size = symbolSize(graph).toPx()
    val edge = EDGE.toPx()
    val x = maxOf(frame.leftOf(last + 1), frame.centreOf(last) + edge) + GAP.toPx() + size / 2
    val lines = graph.namedLines
    val points = lines.map { frame.yOf(minutes[it]) }
    val places = spread(points.map { it - frame.top + edge }, size, frame.height + 2 * edge)
    return lines.indices.map { index ->
        val y = places[index] + frame.top - edge
        LineEnd(
            graph.series[lines[index]],
            from = Offset(frame.centreOf(last), points[index]),
            to = Offset(x - size / 2, y),
            centre = Offset(x, y),
        )
    }
}
