package de.drehtuer.nexttimetracker.track

import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.Snapshot
import de.drehtuer.nexttimetracker.domain.durationText
import de.drehtuer.nexttimetracker.domain.inListOrder
import de.drehtuer.nexttimetracker.domain.timeText

/** An activity that can be started, or stopped if it is running [since] a time. */
data class TrackRow(val activity: Activity, val since: String?, val duration: String?) {
    /** What selecting the row does. */
    val spoken: String get() = if (since ==
        null
    ) {
        "Start ${activity.name}"
    } else {
        "Stop ${activity.name}, running since $since"
    }
}

/** One row for each activity that can be tracked. [shown] has the pending selection applied. */
fun trackRows(shown: Snapshot, now: ClockReading): List<TrackRow> {
    val running = shown.records.filter { it.running }.associateBy { it.activityId }
    return shown.activities.filter { !it.archived }.inListOrder().map { activity ->
        val record = running[activity.id]
        TrackRow(
            activity,
            since = record?.let { timeText(it.start, now.zone) },
            duration = record?.let { durationText(it.durationAt(now.minute)) },
        )
    }
}
