package de.drehtuer.nexttimetracker.widget

import de.drehtuer.nexttimetracker.track.TrackRow
import de.drehtuer.nexttimetracker.ui.UndoOffer

/** All that the widget "Activities" says. [undo] is what can be undone, such as "Switched to Lunch". */
data class ActivityWidget(val rows: List<TrackRow>, val undo: String?)

/**
 * The [chosen] activities out of the [rows] of the track screen, and below them every other one that is running. A
 * chosen activity that is archived or deleted has no row.
 */
fun activityWidget(rows: List<TrackRow>, chosen: Set<Long>, undo: UndoOffer?): ActivityWidget {
    val (offered, others) = rows.partition { it.activity.id in chosen }
    return ActivityWidget(offered + others.filter { it.since != null }, undo?.text)
}
