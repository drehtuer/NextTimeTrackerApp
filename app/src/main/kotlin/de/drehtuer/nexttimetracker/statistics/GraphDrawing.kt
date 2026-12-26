package de.drehtuer.nexttimetracker.statistics

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.theme.ActivityColour

private val WIDEST_BAR = 32.dp

/** Narrower bars show untracked time as a line, as dashed edges close to each other would only be noise. */
private val NARROW_BAR = 12.dp
private val GAP = 1.dp

/** Lower parts of a bar have no gap, as nothing would be left of them. */
private val LOWEST_WITH_GAP = 3.dp
private val POINT = 4.dp
private val SMALL_POINT = 3.dp
val MARK = 6.dp

/** The colours of the graph. */
class GraphColours(val scheme: ColorScheme, private val isDark: Boolean) {
    fun of(activity: Activity?): Color = activity?.let { ActivityColour.of(it.colour).shade(isDark) } ?: scheme.outline
}

fun DrawScope.drawScale(frame: GraphFrame, colours: GraphColours) {
    for (line in 0..frame.scale.lines) {
        val y = frame.yOf(frame.scale.interval * line)
        val colour = if (line == 0) colours.scheme.outline else colours.scheme.outlineVariant
        drawLine(colour, Offset(frame.left, y), Offset(frame.right, y), 1.dp.toPx())
    }
}

/** Behind the bars and lines. */
fun DrawScope.drawSelection(frame: GraphFrame, step: Int, colours: GraphColours) {
    val edge = 2.dp.toPx()
    val above = frame.top.coerceAtMost(MARK.toPx())
    val corner = Offset(frame.leftOf(step), frame.top - above)
    val size = Size(frame.stepWidth, frame.height + above)
    val radius = CornerRadius(4.dp.toPx())
    drawRoundRect(colours.scheme.surfaceContainerHigh, corner, size, radius)
    drawRoundRect(
        colours.scheme.primary,
        corner + Offset(edge / 2, edge / 2),
        Size(size.width - edge, size.height - edge),
        radius,
        Stroke(edge),
    )
}

fun DrawScope.drawBars(graph: GraphModel, frame: GraphFrame, colours: GraphColours) {
    val width = frame.barWidth(WIDEST_BAR.toPx())
    graph.steps.forEachIndexed { index, step ->
        val left = frame.centreOf(index) - width / 2
        var bottom = frame.bottom
        step.minutes?.forEachIndexed { series, minutes ->
            val height = frame.heightOf(minutes)
            bottom -= height
            val gap = if (height >= LOWEST_WITH_GAP.toPx()) GAP.toPx() else 0f
            val corner = Offset(left, bottom + gap)
            val size = Size(width, height - gap)
            val activity = graph.series[series]
            if (activity != null) {
                drawRect(colours.of(activity), corner, size)
            } else if (minutes > 0) {
                drawUntracked(corner, size, colours.of(null))
            }
        }
    }
}

private fun DrawScope.drawUntracked(corner: Offset, size: Size, colour: Color) {
    if (size.width < NARROW_BAR.toPx()) {
        val line = 1.5.dp.toPx()
        val centre = corner.x + size.width / 2
        val top = corner.y + line / 2
        drawLine(colour, Offset(corner.x, top), Offset(corner.x + size.width, top), line)
        drawLine(
            colour,
            Offset(centre, corner.y),
            Offset(centre, corner.y + size.height),
            line,
            pathEffect = dashes(3.dp.toPx(), 3.dp.toPx()),
        )
    } else {
        val line = GAP.toPx()
        drawRect(
            colour,
            corner + Offset(line / 2, line / 2),
            Size(size.width - line, (size.height - line).coerceAtLeast(0f)),
            style = Stroke(line, pathEffect = dashes(3.dp.toPx(), 2.dp.toPx())),
        )
    }
}

private fun dashes(on: Float, off: Float) = PathEffect.dashPathEffect(floatArrayOf(on, off))

/** From the last in the list to the first, so that the longest total is on top. */
fun DrawScope.drawLines(graph: GraphModel, frame: GraphFrame, colours: GraphColours) {
    for (series in graph.series.indices.reversed()) {
        val activity = graph.series[series]
        val path = Path()
        graph.steps.forEachIndexed { index, step ->
            step.minutes?.let {
                val x = frame.centreOf(index)
                val y = frame.yOf(it[series])
                if (path.isEmpty) path.moveTo(x, y) else path.lineTo(x, y)
            }
        }
        val dashes = if (activity == null) dashes(5.dp.toPx(), 4.dp.toPx()) else null
        drawPath(path, colours.of(activity), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round, pathEffect = dashes))
        graph.steps.forEachIndexed { index, step ->
            if (step.minutes != null && graph.hasPoint(step)) {
                val centre = Offset(frame.centreOf(index), frame.yOf(step.minutes[series]))
                drawPoint(
                    centre,
                    step.isIncomplete,
                    isSmall = step.isIncomplete && !graph.hasAllPoints,
                    colours,
                    activity,
                )
            }
        }
    }
}

private fun DrawScope.drawPoint(
    centre: Offset,
    isHollow: Boolean,
    isSmall: Boolean,
    colours: GraphColours,
    activity: Activity?,
) {
    val colour = colours.of(activity)
    val surface = colours.scheme.surface
    val radius = (if (isSmall) SMALL_POINT else POINT).toPx()
    drawCircle(if (isHollow) surface else colour, radius, centre)
    if (isHollow) {
        drawCircle(colour, radius, centre, style = Stroke(2.dp.toPx()))
    } else {
        drawCircle(surface, radius, centre, style = Stroke(1.dp.toPx()))
    }
}

/** The ring that marks an incomplete step, and explains the mark below the graph. */
fun DrawScope.drawMark(centre: Offset, colour: Color) {
    val edge = 1.5.dp.toPx()
    drawCircle(colour, (MARK.toPx() - edge) / 2, centre, style = Stroke(edge))
}
