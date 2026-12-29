package de.drehtuer.nexttimetracker.widget

import de.drehtuer.nexttimetracker.day.DayContent
import de.drehtuer.nexttimetracker.day.EntryRow
import de.drehtuer.nexttimetracker.day.dayModel
import de.drehtuer.nexttimetracker.day.shownDate
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.DayTotals
import de.drehtuer.nexttimetracker.domain.Snapshot
import de.drehtuer.nexttimetracker.domain.durationText
import de.drehtuer.nexttimetracker.domain.timeText
import de.drehtuer.nexttimetracker.ui.barPart

/** The latest ones. Android takes only about 1 MB for all layouts together, and drops the whole widget otherwise. */
private const val MAX_ENTRIES = 100

/** What an overview shows of the day. */
enum class OverviewView { ENTRIES, TOTALS }

/** All that the widget "Day overview" says. */
data class OverviewWidget(val asOf: String, val content: OverviewContent)

sealed interface OverviewContent {
    /** There is nothing to show, and this is why. */
    data class Message(val text: String) : OverviewContent

    data class Entries(val rows: List<OverviewEntry>) : OverviewContent

    data class Totals(val rows: List<OverviewTotal>) : OverviewContent
}

/** Without an [activity] it is untracked time. */
data class OverviewEntry(
    val activity: Activity?,
    val times: String,
    val duration: String,
    val running: Boolean,
    val spoken: String,
)

/** Without an [activity] it is untracked time. [part] is the length of the bar, of 1. */
data class OverviewTotal(val activity: Activity?, val duration: String, val part: Float) {
    val spoken: String get() = "${nameOf(activity)}, $duration"
}

fun nameOf(activity: Activity?): String = activity?.name ?: "Untracked"

/** [shown] has the pending selection applied, and covers today. */
fun overviewWidget(shown: Snapshot, view: OverviewView, now: ClockReading): OverviewWidget {
    val content = when (val content = dayModel(shown, shownDate(null, now), now).content) {
        DayContent.NoActivities -> OverviewContent.Message("No activities yet")

        DayContent.NoRecords -> OverviewContent.Message("Nothing tracked yet")

        // Only possible if the clock was set back.
        is DayContent.BeforeFirstRecord -> OverviewContent.Message("Before your first record")

        is DayContent.Tracked -> when (view) {
            OverviewView.ENTRIES -> OverviewContent.Entries(content.entries.takeLast(MAX_ENTRIES).map(::entryOf))
            OverviewView.TOTALS -> OverviewContent.Totals(totalsOf(content.totals))
        }
    }
    return OverviewWidget("as of ${timeText(now.minute, now.zone)}", content)
}

private fun entryOf(row: EntryRow) = OverviewEntry(row.activity, row.times, row.duration, row.running, row.description)

private fun totalsOf(totals: DayTotals): List<OverviewTotal> {
    val all = totals.activities.map { it.activity to it.minutes } +
        listOfNotNull(totals.untracked.takeIf { it > 0 }?.let { null to it })
    val longest = all.maxOfOrNull { it.second } ?: 0
    return all.map { (activity, minutes) ->
        OverviewTotal(activity, durationText(minutes), barPart(minutes, longest))
    }
}
