package de.drehtuer.nexttimetracker.domain

import java.time.LocalDate

/** One day as it is shown. */
data class Day(val date: LocalDate, val range: MinuteRange, val entries: List<DayEntry>)

/** A stretch of a day, clipped to that day. */
sealed interface DayEntry {
    val start: Minute
    val end: Minute
    val minutes: Long get() = end - start

    data class Tracked(
        /** The whole record with its real start and end. */
        val record: TimeRecord,
        val activity: Activity,
        override val start: Minute,
        override val end: Minute,
        val continuesFromPreviousDay: Boolean,
        val continuesOnNextDay: Boolean,
        /** Still running, up to [end]. On an earlier day, a running record continues on the next day instead. */
        val running: Boolean,
    ) : DayEntry

    data class Untracked(override val start: Minute, override val end: Minute) : DayEntry
}
