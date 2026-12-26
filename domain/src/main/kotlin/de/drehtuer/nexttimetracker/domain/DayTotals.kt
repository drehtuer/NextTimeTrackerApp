package de.drehtuer.nexttimetracker.domain

/** How much time each activity took on a day or in a longer time, longest first, and how much was untracked. */
data class DayTotals(val activities: List<ActivityTotal>, val untracked: Long)

data class ActivityTotal(val activity: Activity, val minutes: Long)

/** Activities that overlap each count in full. */
fun Day.totals(): DayTotals = entries.totals()

/** Like [Day.totals], for the entries of any stretch of time, in order of their start. */
fun List<DayEntry>.totals(): DayTotals {
    val tracked = filterIsInstance<DayEntry.Tracked>().groupBy { it.activity }
        .map { (activity, entries) -> ActivityTotal(activity, minutesCovered(entries)) }
        .sortedWith(LONGEST_FIRST)
    return DayTotals(tracked, filterIsInstance<DayEntry.Untracked>().sumOf { it.minutes })
}

internal val LONGEST_FIRST: Comparator<ActivityTotal> =
    compareByDescending<ActivityTotal> { it.minutes }.thenBy { nameKey(it.activity.name) }

/**
 * Records of the same activity only overlap after the clock was set back. That time is counted once, as it only passed
 * once. [entries] are in order of their start.
 */
private fun minutesCovered(entries: List<DayEntry>): Long {
    var minutes = 0L
    var covered = entries.first().start
    for (entry in entries) {
        minutes += (entry.end - maxOf(entry.start, covered)).coerceAtLeast(0)
        covered = maxOf(covered, entry.end)
    }
    return minutes
}
