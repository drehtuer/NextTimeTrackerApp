package de.drehtuer.nexttimetracker.day

import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.Day
import de.drehtuer.nexttimetracker.domain.DayCalculator
import de.drehtuer.nexttimetracker.domain.DayEntry
import de.drehtuer.nexttimetracker.domain.DayTotals
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.RecordTarget
import de.drehtuer.nexttimetracker.domain.Snapshot
import de.drehtuer.nexttimetracker.domain.dateText
import de.drehtuer.nexttimetracker.domain.dayDate
import de.drehtuer.nexttimetracker.domain.dayName
import de.drehtuer.nexttimetracker.domain.durationText
import de.drehtuer.nexttimetracker.domain.timeText
import de.drehtuer.nexttimetracker.domain.totals
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import java.time.LocalDate

/** All that the day view says. */
data class DayModel(val date: LocalDate, val today: LocalDate, val content: DayContent, val running: RunningNow?) {
    val name: String get() = dayName(date, today)
    val dateText: String get() = dayDate(date, today)
    val isToday: Boolean get() = date == today

    /** Today is chosen without its date, so that the day view follows midnight. */
    fun choose(date: LocalDate) = NavigationEvent.ChooseDate(date.takeIf { it < today })
}

sealed interface DayContent {
    data object NoActivities : DayContent

    data object NoRecords : DayContent

    data class BeforeFirstRecord(val firstDate: String) : DayContent

    data class Tracked(val entries: List<EntryRow>, val totals: DayTotals) : DayContent
}

/** An entry with its texts. Without an [activity] it is untracked time. */
data class EntryRow(
    val activity: Activity?,
    val start: String,
    val end: String,
    val duration: String,
    val running: Boolean,
    val beganBefore: Boolean,
    val continuesAfter: Boolean,
    val opens: NavigationEvent.OpenRecord,
) {
    val times: String get() = "$start – $end"

    /** Without what selecting the entry does. */
    val description: String
        get() = listOfNotNull(
            activity?.name ?: "Untracked",
            "$start to $end",
            duration,
            "running".takeIf { running },
            "began the day before".takeIf { beganBefore },
            "continues the next day".takeIf { continuesAfter },
        ).joinToString()

    val spoken: String get() = if (activity == null) "$description. Add a record" else description
}

/** What is running now, whichever day is shown. Without an [activity] nothing is. */
data class RunningNow(val activity: Activity?, val text: String, val since: String?, val button: String)

/** The day to show for [date]. Days in the future are not offered, so they count as today, and so does null. */
fun shownDate(date: LocalDate?, now: ClockReading): LocalDate {
    val today = now.date
    return if (date == null || date > today) today else date
}

/** [shown] has the pending selection applied, and covers the day of [date]. */
fun dayModel(shown: Snapshot, date: LocalDate, now: ClockReading): DayModel {
    val first = shown.firstStart
    val content = when {
        shown.activities.isEmpty() -> DayContent.NoActivities

        first == null -> DayContent.NoRecords

        DayCalculator.rangeOf(date, now.zone).end <= first ->
            DayContent.BeforeFirstRecord(dateText(first.toInstant().atZone(now.zone).toLocalDate(), now.date))

        else -> DayCalculator.day(shown, date, now).let { DayContent.Tracked(entryRows(it, now), it.totals()) }
    }
    return DayModel(date, now.date, content, runningNow(shown, now))
}

private fun entryRows(day: Day, now: ClockReading): List<EntryRow> = day.entries.map { entry ->
    val tracked = entry as? DayEntry.Tracked
    // Untracked time can also end now because an activity has just been started.
    val untilNow = entry == day.entries.last() && tracked == null && entry.end == now.minute
    EntryRow(
        activity = tracked?.activity,
        start = timeText(entry.start, now.zone),
        end = when {
            tracked?.running == true || untilNow -> "now"
            entry.end == day.range.end -> "24:00"
            else -> timeText(entry.end, now.zone)
        },
        duration = durationText(entry.minutes),
        running = tracked?.running == true,
        beganBefore = tracked?.continuesFromPreviousDay == true,
        continuesAfter = tracked?.continuesOnNextDay == true,
        opens = opens(entry),
    )
}

private fun opens(entry: DayEntry): NavigationEvent.OpenRecord = when (entry) {
    is DayEntry.Untracked -> NavigationEvent.OpenRecord(RecordTarget.New, MinuteRange(entry.start, entry.end))

    is DayEntry.Tracked -> NavigationEvent.OpenRecord(
        if (entry.record.id == NOT_STORED) {
            RecordTarget.RunningOf(entry.activity.id)
        } else {
            RecordTarget.Stored(entry.record.id)
        },
    )
}

private fun runningNow(shown: Snapshot, now: ClockReading): RunningNow? {
    if (shown.activities.isEmpty()) return null
    val running = shown.records.filter { it.running }
    // A record that is not stored yet was started last.
    val last = running.maxWithOrNull(compareBy({ it.start }, { if (it.id == NOT_STORED) Long.MAX_VALUE else it.id }))
        ?: return RunningNow(null, "Nothing is running", null, "Start")
    val activity = shown.activities.first { it.id == last.activityId }
    return RunningNow(
        activity,
        text = if (running.size == 1) activity.name else "${activity.name} and ${running.size - 1} more",
        since = "since ${timeText(last.start, now.zone)} · ${durationText(last.durationAt(now.minute))}",
        button = if (running.size == 1) "Switch" else "Track",
    )
}
