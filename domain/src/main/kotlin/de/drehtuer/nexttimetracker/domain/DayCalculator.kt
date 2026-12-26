package de.drehtuer.nexttimetracker.domain

import java.time.LocalDate
import java.time.ZoneId

/** Turns a snapshot into the days and longer stretches that are shown. Reads nothing itself, not even the time. */
object DayCalculator {
    /** From the start of [date] to the start of the next date. Covers clock changes and zones that skip midnight. */
    fun rangeOf(date: LocalDate, zone: ZoneId): MinuteRange = rangeOf(DateRange(date, date), zone)

    /** From the start of the first day to the end of the last one. */
    fun rangeOf(days: DateRange, zone: ZoneId): MinuteRange =
        MinuteRange(startOf(days.first, zone), startOf(days.last.plusDays(1), zone))

    /** [snapshot] has to cover [rangeOf] the same day. The pending selection is applied here. */
    fun day(snapshot: Snapshot, date: LocalDate, now: ClockReading): Day {
        val range = rangeOf(date, now.zone)
        return Day(date, range, entriesIn(range, snapshot.withPendingApplied(), now.minute))
    }

    /**
     * What happened in [range], in order of the start and clipped to it. [shown] has the pending selection applied and
     * has to cover [range].
     */
    fun entriesIn(range: MinuteRange, shown: Snapshot, now: Minute): List<DayEntry> {
        val activities = shown.activities.associateBy { it.id }
        val tracked = shown.records.mapNotNull { record ->
            activities[record.activityId]?.let { entryOf(record, it, range, now) }
        }
        val entries = tracked + untracked(tracked, range, shown.firstStart, now)
        return entries.sortedWith(ENTRY_ORDER)
    }

    private fun startOf(date: LocalDate, zone: ZoneId) = Minute.of(date.atStartOfDay(zone).toInstant())

    /** The part of [record] in [range], or null if there is none. */
    private fun entryOf(record: TimeRecord, activity: Activity, range: MinuteRange, now: Minute): DayEntry.Tracked? {
        // The clock may have been set to before the start.
        val end = record.end ?: maxOf(now, record.start)
        val clipped = MinuteRange(maxOf(record.start, range.start), minOf(end, range.end))
        val runningHere = record.running && end >= range.start && end < range.end
        // An activity that has just been started is shown, although it has not lasted a minute yet.
        if (clipped.end <= clipped.start && !runningHere) return null
        return DayEntry.Tracked(
            record = record,
            activity = activity,
            start = clipped.start,
            end = clipped.end,
            continuesFromPreviousDay = record.start < range.start,
            continuesOnNextDay = end > range.end || (record.running && !runningHere),
            running = runningHere,
        )
    }

    /** What nothing covers between the first record ever and now. */
    private fun untracked(
        tracked: List<DayEntry>,
        range: MinuteRange,
        firstStart: Minute?,
        now: Minute,
    ): List<DayEntry.Untracked> {
        if (firstStart == null) return emptyList()
        val until = minOf(range.end, now)
        var covered = maxOf(range.start, firstStart)
        val gaps = mutableListOf<DayEntry.Untracked>()
        for (entry in tracked.sortedBy { it.start }) {
            if (minOf(entry.start, until) > covered) gaps += DayEntry.Untracked(covered, minOf(entry.start, until))
            covered = maxOf(covered, entry.end)
        }
        if (until > covered) gaps += DayEntry.Untracked(covered, until)
        return gaps
    }

    /** By start. Among records that start together, those from an earlier day and those selected earlier come first. */
    private val ENTRY_ORDER = compareBy<DayEntry>(
        { it.start },
        { (it as? DayEntry.Tracked)?.record?.start ?: it.start },
        { entry -> (entry as? DayEntry.Tracked)?.record?.id?.takeIf { it != NOT_STORED } ?: Long.MAX_VALUE },
    )
}
