package de.drehtuer.nexttimetracker.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import de.drehtuer.nexttimetracker.domain.durationText
import de.drehtuer.nexttimetracker.theme.LocalDarkTheme
import de.drehtuer.nexttimetracker.theme.tabular
import de.drehtuer.nexttimetracker.ui.ActivitySymbol
import de.drehtuer.nexttimetracker.ui.UntrackedSymbol
import java.time.LocalDate

/** From this font size on, the graph is higher and the lengths of a period take two rows. */
const val LARGE_FONT = 1.5f

/**
 * The bars or lines of all that is shown. A touch selects the step at this place. If everything is hidden, a text says
 * so and takes the same room, so that nothing below moves.
 */
@Composable
fun StatisticsGraph(graph: GraphModel, onSelect: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val isEmpty = graph.series.isEmpty()
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium.tabular()
    val colours = GraphColours(MaterialTheme.colorScheme, LocalDarkTheme.current)
    val scaleTexts = (0..graph.scale.lines).map { if (it == 0) "0" else durationText(graph.scale.interval * it) }
    val density = LocalDensity.current
    Column(modifier.fillMaxWidth()) {
        BoxWithConstraints {
            val texts = scaleTexts.map { measurer.measure(it, style) }
            val lineHeight = texts.first().size.height
            val frame = with(density) {
                val left = texts.maxOf { it.size.width } + GAP_TO_TEXT.toPx()
                val right = if (graph.showsLines) ROOM_FOR_SYMBOLS.toPx() else 0f
                GraphFrame(
                    left,
                    top = maxOf(GAP_TO_TEXT.toPx(), lineHeight / 2f),
                    width = constraints.maxWidth - left - right,
                    height = plotHeight(fontScale).toPx(),
                    graph.steps.size,
                    graph.scale,
                )
            }
            val labels = remember(graph.labels, frame, style) {
                with(density) {
                    placeLabels(graph.labels, frame.width, GAP_TO_TEXT.toPx()) {
                        measurer.measure(it, style).size.width.toFloat()
                    }
                }
            }
            val height = with(density) { (frame.bottom + lineHeight).toDp() } + GAP_TO_TEXT + MARK * 2
            if (isEmpty) {
                EverythingHidden(height)
                return@BoxWithConstraints
            }
            Canvas(Modifier.fillMaxWidth().height(height)) {
                drawScale(frame, colours)
                graph.steps.indexOfFirst { it.isSelected }.takeIf { it >= 0 }?.let { drawSelection(frame, it, colours) }
                if (graph.showsLines) {
                    drawLines(graph, frame, colours)
                    for (end in lineEnds(graph, frame)) {
                        drawLine(colours.of(end.activity), end.from, end.to, 1.dp.toPx())
                    }
                } else {
                    drawBars(graph, frame, colours)
                }
                drawScaleTexts(texts, frame, colours.scheme.onSurfaceVariant)
                drawLabels(graph, frame, colours, labels) { measurer.measure(it, style) }
            }
            if (graph.showsLines) Symbols(with(density) { lineEnds(graph, frame) }, symbolSize(graph))
            Steps(graph, frame, height, onSelect)
        }
        if (graph.steps.any { it.isIncomplete }) MarkExplained(isVisible = !isEmpty)
    }
}

private val GAP_TO_TEXT = 8.dp
private val ROOM_FOR_SYMBOLS = 24.dp

private fun plotHeight(fontScale: Float): Dp = if (fontScale >= LARGE_FONT) 260.dp else 224.dp

private fun DrawScope.drawScaleTexts(texts: List<TextLayoutResult>, frame: GraphFrame, colour: Color) =
    texts.forEachIndexed { line, text ->
        val x = frame.left - GAP_TO_TEXT.toPx() - text.size.width
        drawText(text, colour, Offset(x, frame.yOf(frame.scale.interval * line) - text.size.height / 2f))
    }

private fun DrawScope.drawLabels(
    graph: GraphModel,
    frame: GraphFrame,
    colours: GraphColours,
    labels: List<PlacedLabel>,
    measure: (String) -> TextLayoutResult,
) {
    val quiet = colours.scheme.onSurfaceVariant
    for (label in labels) {
        val colour = if (graph.steps[label.step].isSelected) colours.scheme.primary else quiet
        drawText(measure(label.text), colour, Offset(frame.left + label.left, frame.bottom + GAP_TO_TEXT.toPx()))
    }
    val marks = size.height - MARK.toPx()
    graph.steps.forEachIndexed { index, step ->
        if (step.isIncomplete) drawMark(Offset(frame.centreOf(index), marks), quiet)
    }
}

/**
 * What can be touched and read aloud. The steps in the future are only empty room. For a screen reader, Compose would
 * widen narrow steps to the usual size of a touch target, which moves them away from what is drawn.
 */
@Composable
private fun Steps(graph: GraphModel, frame: GraphFrame, height: Dp, onSelect: (LocalDate) -> Unit) {
    val (left, width) = with(LocalDensity.current) { frame.left.toDp() to frame.width.toDp() }
    val exactly = object : ViewConfiguration by LocalViewConfiguration.current {
        override val minimumTouchTargetSize = DpSize.Zero
    }
    CompositionLocalProvider(LocalViewConfiguration provides exactly) {
        Row(Modifier.offset(left).size(width, height)) {
            for (step in graph.steps) {
                val target = if (step.minutes == null) {
                    Modifier
                } else {
                    Modifier.testTag(STEP_TAG)
                        .selectable(step.isSelected, interactionSource = null, indication = null) {
                            onSelect(step.first)
                        }
                        .semantics { contentDescription = step.spoken }
                }
                Box(Modifier.weight(1f).fillMaxHeight().then(target))
            }
        }
    }
}

/** Marks what may be narrower than other touch targets. */
const val STEP_TAG = "step"

@Composable
private fun Symbols(ends: List<LineEnd>, size: Dp) {
    val half = with(LocalDensity.current) { size.toPx() / 2 }
    for (end in ends) {
        val corner = end.centre - Offset(half, half)
        Box(Modifier.offset { corner.round() }) {
            val activity = end.activity
            if (activity == null) UntrackedSymbol(size) else ActivitySymbol(activity.colour, activity.icon, size)
        }
    }
}

@Composable
private fun EverythingHidden(height: Dp) =
    Box(Modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
        Text(
            "Everything is hidden",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
    }

@Composable
private fun MarkExplained(isVisible: Boolean) {
    val colour = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        if (isVisible) {
            Modifier.padding(
                bottom = 4.dp,
            )
        } else {
            Modifier.padding(bottom = 4.dp).alpha(0f).clearAndSetSemantics {
            }
        },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(MARK)) { drawMark(center, colour) }
        Text("Not complete", color = colour, style = MaterialTheme.typography.labelMedium)
    }
}
