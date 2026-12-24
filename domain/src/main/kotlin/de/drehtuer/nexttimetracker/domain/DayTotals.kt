package de.drehtuer.nexttimetracker.domain

/** How much time each activity took on a day, longest first, and how much of the day was untracked. */
data class DayTotals(val activities: List<ActivityTotal>, val untracked: Long)

data class ActivityTotal(val activity: Activity, val minutes: Long)

/** Activities that overlap each count in full. */
fun Day.totals(): DayTotals {
    val tracked = entries.filterIsInstance<DayEntry.Tracked>().groupBy { it.activity }
        .map { (activity, entries) -> ActivityTotal(activity, minutesCovered(entries)) }
        .sortedWith(compareByDescending<ActivityTotal> { it.minutes }.thenBy { nameKey(it.activity.name) })
    return DayTotals(tracked, entries.filterIsInstance<DayEntry.Untracked>().sumOf { it.minutes })
}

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
