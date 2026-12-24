package de.drehtuer.nexttimetracker.domain

import java.time.Instant
import java.time.ZoneId

/** What a user can track. [colour] and [icon] are keys into a fixed set, so that each theme can use its own shade. */
data class Activity(
    val id: Long,
    val name: String,
    val colour: String,
    val icon: String,
    val archived: Boolean = false,
)

/** The [TimeRecord.id] of a record that has not been stored yet. */
const val NOT_STORED = 0L

/** One stretch of time in which an activity was tracked. It is running as long as it has no [end]. */
data class TimeRecord(
    val id: Long,
    val activityId: Long,
    val start: Minute,
    val end: Minute?,
    /** The time zone the record was started in. */
    val zone: ZoneId,
) {
    val running: Boolean get() = end == null

    /**
     * The minutes between start and end, or [now] while it is running. Never negative, also when the clock was set to
     * before the start.
     */
    fun durationAt(now: Minute): Long = ((end ?: now) - start).coerceAtLeast(0)

    /**
     * Whether some of the record's time is in [range]. A running record has no end yet, so it reaches any later time.
     */
    fun touches(range: MinuteRange): Boolean = start < range.end && (end == null || end > range.start)
}

enum class SelectionAction { START, STOP }

/** A selection that can still be undone. It is not in the records yet. */
data class PendingSelection(
    val activityId: Long,
    val action: SelectionAction,
    val selectedAt: Instant,
    val expiresAt: Instant,
    val zone: ZoneId,
) {
    /** Also true if the clock was set to before the selection, so that this cannot keep undo open. */
    fun isExpired(now: Instant): Boolean = now >= expiresAt || now < selectedAt
}

/** How long a selection can be undone. */
enum class UndoTime(val seconds: Long) {
    OFF(0),
    THREE_SECONDS(3),
    FIVE_SECONDS(5),
    TEN_SECONDS(10),
}

data class Settings(val severalActivities: Boolean = false, val undoTime: UndoTime = UndoTime.FIVE_SECONDS)
