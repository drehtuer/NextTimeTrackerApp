package de.drehtuer.nexttimetracker.statistics

import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.DayTotals
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.Snapshot
import de.drehtuer.nexttimetracker.domain.Statistics
import de.drehtuer.nexttimetracker.domain.StatisticsStep
import de.drehtuer.nexttimetracker.domain.dateText
import de.drehtuer.nexttimetracker.domain.durationText
import de.drehtuer.nexttimetracker.domain.next
import de.drehtuer.nexttimetracker.domain.previous
import de.drehtuer.nexttimetracker.domain.statistics
import de.drehtuer.nexttimetracker.domain.step
import java.time.LocalDate

/** The numbers of a period, together with what they were calculated for. */
data class PeriodData(
    val choice: PeriodChoice,
    val today: LocalDate,
    val statistics: Statistics,
    /** The date of the first record ever, or null without any. */
    val firstDate: LocalDate?,
    /** The IDs of all that can be hidden, also of what has no time in this period. */
    val all: Set<Long>,
)

/** [shown] has the pending selection applied, and covers the period of [choice]. */
fun periodData(shown: Snapshot, choice: PeriodChoice, now: ClockReading) = PeriodData(
    choice,
    now.date,
    statistics(shown, choice, now),
    shown.firstStart?.toInstant()?.atZone(now.zone)?.toLocalDate(),
    shown.activities.map { it.id }.toSet() + UNTRACKED,
)

/** All that the statistics say. */
data class StatisticsModel(val period: PeriodHeader, val content: StatisticsContent)

data class PeriodHeader(
    val choice: PeriodChoice,
    val name: String,
    val explanation: String,
    val previous: PeriodChoice?,
    val next: PeriodChoice?,
)

sealed interface StatisticsContent {
    data object NothingTracked : StatisticsContent

    data class BeforeFirstRecord(val firstDate: String) : StatisticsContent

    data class Tracked(
        val graph: GraphModel,
        val heading: StepHeading,
        val rows: List<StatisticsRow>,
        /** Whether something is hidden, also if it has no time in this period. */
        val canShowAll: Boolean,
    ) : StatisticsContent
}

/** What the list shows: the whole period, or if [isStep] one step of it, with the ones beside it. */
data class StepHeading(
    val text: String,
    val isStep: Boolean,
    val previous: LocalDate? = null,
    val next: LocalDate? = null,
)

/** An activity in the list, or without an [activity] untracked time. */
data class StatisticsRow(val activity: Activity?, val minutes: Long, val isShown: Boolean, val isOnlyShown: Boolean) {
    val id: Long get() = activity?.id ?: UNTRACKED
    val name: String get() = activity?.name ?: "Untracked"
    val duration: String get() = durationText(minutes)
    val spoken: String get() = "$name, $duration, ${if (isShown) "shown" else "hidden"}"

    /** What selecting the row does. */
    val action: String get() = if (isOnlyShown) "Show all" else "Show only this"

    /** What the button of the row does. */
    val toggle: String get() = if (isShown) "Hide $name" else "Show $name"
}

/** The graph with everything that is shown in it. [series] are in the order of the list. */
data class GraphModel(
    val series: List<Activity?>,
    val steps: List<GraphStep>,
    val showsLines: Boolean,
    val scale: Scale,
    val labels: List<LabelChoice>,
) {
    /** Lines have points in every step only if there is room for them. */
    val hasAllPoints: Boolean get() = steps.size <= MOST_POINTS

    fun hasPoint(step: GraphStep): Boolean =
        hasAllPoints || step.isIncomplete || step.isSelected || steps.count { it.minutes != null } == 1

    /** The places in [series] of the lines that end in a symbol. If they are too many, the longest totals win. */
    val namedLines: List<Int>
        get() = series.indices.sortedByDescending { line ->
            steps.sumOf { it.minutes?.get(line) ?: 0 }
        }.take(MOST_SYMBOLS)

    private companion object {
        const val MOST_POINTS = 12
        const val MOST_SYMBOLS = 13
    }
}

/** [minutes] are those of each series. They are null if the step has nothing to count, and cannot be selected. */
data class GraphStep(
    val first: LocalDate,
    val minutes: List<Long>?,
    val isIncomplete: Boolean,
    val isSelected: Boolean,
    val spoken: String,
)

fun statisticsModel(data: PeriodData, view: StatisticsView): StatisticsModel {
    val (choice, today) = data
    val header = PeriodHeader(
        choice,
        choice.name(today),
        choice.explanation(today),
        choice.previous(today),
        choice.next(today),
    )
    val content = when {
        data.firstDate == null -> StatisticsContent.NothingTracked

        data.statistics.steps.all { it.totals == null } ->
            StatisticsContent.BeforeFirstRecord(dateText(data.firstDate, today))

        else -> tracked(data, view)
    }
    return StatisticsModel(header, content)
}

private fun tracked(data: PeriodData, view: StatisticsView): StatisticsContent.Tracked {
    val steps = data.statistics.steps.filter { it.totals != null }
    val selected = steps.indexOfFirst { it.days.first == view.selected }.takeIf { it >= 0 }
    val unit = data.choice.step
    val heading = if (selected == null) {
        StepHeading("Whole ${data.choice.word}", isStep = false)
    } else {
        StepHeading(
            nameOf(steps[selected].days, unit, data.today),
            isStep = true,
            previous = steps.getOrNull(selected - 1)?.days?.first,
            next = steps.getOrNull(selected + 1)?.days?.first,
        )
    }
    val rows = rows(data.statistics.totals, selected?.let { steps[it].totals }, view.hidden)
    return StatisticsContent.Tracked(graph(data, view, rows), heading, rows, canShowAll = view.hidden.isNotEmpty())
}

/** The order is always that of the [whole] period, whose times are shown unless a [step] is selected. */
private fun rows(whole: DayTotals, step: DayTotals?, hidden: Set<Long>): List<StatisticsRow> {
    val listed = whole.activities.map { it.activity } + if (whole.untracked > 0) listOf(null) else emptyList()
    val shown = listed.map(::idOf) - hidden
    return listed.map { activity ->
        val id = idOf(activity)
        StatisticsRow(activity, (step ?: whole).minutesOf(activity), id !in hidden, isOnlyShown = shown == listOf(id))
    }
}

private fun idOf(activity: Activity?) = activity?.id ?: UNTRACKED

private fun DayTotals.minutesOf(activity: Activity?): Long =
    if (activity == null) untracked else activities.find { it.activity.id == activity.id }?.minutes ?: 0

private fun graph(data: PeriodData, view: StatisticsView, rows: List<StatisticsRow>): GraphModel {
    val series = rows.filter { it.isShown }.map { it.activity }
    val steps = data.statistics.steps.map { graphStep(it, series, data, view) }
    val heights = steps.mapNotNull { it.minutes }.map { if (view.showsLines) it.maxOrNull() ?: 0 else it.sum() }
    return GraphModel(
        series = series,
        steps = steps,
        showsLines = view.showsLines,
        scale = scaleFor(heights.max()),
        labels = labelChoices(data.choice, data.statistics.steps.map { it.days }),
    )
}

private fun graphStep(
    step: StatisticsStep,
    series: List<Activity?>,
    data: PeriodData,
    view: StatisticsView,
): GraphStep {
    val minutes = step.totals?.let { totals -> series.map(totals::minutesOf) }
    val times = series.zip(minutes.orEmpty()) { activity, time ->
        "${activity?.name ?: "Untracked"} ${durationText(time)}"
    }
    val name = nameOf(step.days, data.choice.step, data.today)
    return GraphStep(
        first = step.days.first,
        minutes = minutes,
        isIncomplete = step.incomplete && minutes != null,
        isSelected = step.days.first == view.selected && minutes != null,
        spoken = name + (if (step.incomplete) ", not complete" else "") + ". " + times.joinToString(),
    )
}
