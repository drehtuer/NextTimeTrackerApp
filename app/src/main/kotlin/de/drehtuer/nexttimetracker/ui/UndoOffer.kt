package de.drehtuer.nexttimetracker.ui

import de.drehtuer.nexttimetracker.domain.PendingSelection
import de.drehtuer.nexttimetracker.domain.SelectionAction
import de.drehtuer.nexttimetracker.domain.Snapshot
import java.time.Duration
import java.time.Instant

/** What the user can undo, such as "Switched to Lunch". */
data class UndoOffer(val text: String, private val selection: PendingSelection) {
    /** How long undo is still offered. Never negative. */
    fun timeLeft(now: Instant): Duration = Duration.between(now, selection.expiresAt).coerceAtLeast(Duration.ZERO)

    /** [timeLeft] as a part of the whole undo time, from 1 down to 0. */
    fun partLeft(now: Instant): Float {
        val whole = Duration.between(selection.selectedAt, selection.expiresAt).toMillis()
        return (timeLeft(now).toMillis().toFloat() / whole).coerceAtMost(1f)
    }
}

/** For [stored], the snapshot as it comes from the store. Null if there is nothing to undo. */
fun undoOffer(stored: Snapshot): UndoOffer? {
    val pending = stored.pending ?: return null
    val name = stored.activities.find { it.id == pending.activityId }?.name ?: return null
    val replacesOther = !stored.settings.severalActivities &&
        stored.records.any { it.running && it.activityId != pending.activityId }
    val text = when (pending.action) {
        SelectionAction.STOP -> "Stopped $name"
        SelectionAction.START if replacesOther -> "Switched to $name"
        SelectionAction.START -> "Started $name"
    }
    return UndoOffer(text, pending)
}
