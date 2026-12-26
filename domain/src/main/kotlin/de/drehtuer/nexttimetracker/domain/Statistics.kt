package de.drehtuer.nexttimetracker.domain

/** The time of each activity in a period, and how it is spread over the [steps] of the graph. */
data class Statistics(
    val days: DateRange,
    val steps: List<StatisticsStep>,
    /** Of the whole period. Activities without any time are left out. */
    val totals: DayTotals,
)

data class StatisticsStep(
    val days: DateRange,
    /** Not over yet, or only partly in the period. */
    val incomplete: Boolean,
    /** Null if there is nothing to count: the step is in the future, or it ends before the first record. */
    val totals: DayTotals?,
)

/**
 * Counts the time in the period of [choice] with the rules of the day view. [snapshot] has to cover all days of the
 * period. The pending selection is applied here.
 */
fun statistics(snapshot: Snapshot, choice: PeriodChoice, now: ClockReading): Statistics {
    val today = now.minute.toInstant().atZone(now.zone).toLocalDate()
    val shown = snapshot.withPendingApplied()
    val steps = choice.steps(today).map { statisticsStep(it, shown, now) }
    return Statistics(choice.days(today), steps, sumOf(steps.mapNotNull { it.totals }))
}

private fun statisticsStep(step: PeriodStep, shown: Snapshot, now: ClockReading): StatisticsStep {
    val range = DayCalculator.rangeOf(step.days, now.zone)
    val first = shown.firstStart
    val counts = range.start <= now.minute && first != null && first < range.end
    return StatisticsStep(
        days = step.days,
        incomplete = !step.whole || range.end > now.minute,
        totals = if (counts) DayCalculator.entriesIn(range, shown, now.minute).totals() else null,
    )
}

/** Steps do not overlap, so no time is counted twice. */
private fun sumOf(steps: List<DayTotals>): DayTotals {
    val activities = steps.flatMap { it.activities }.groupBy { it.activity }
        .map { (activity, totals) -> ActivityTotal(activity, totals.sumOf { it.minutes }) }
        .filter { it.minutes > 0 }
        .sortedWith(LONGEST_FIRST)
    return DayTotals(activities, steps.sumOf { it.untracked })
}
