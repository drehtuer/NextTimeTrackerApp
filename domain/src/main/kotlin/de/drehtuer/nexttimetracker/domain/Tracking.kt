package de.drehtuer.nexttimetracker.domain

/** Selects activities, undoes and commits selections, and changes the settings for them. */
class Tracking(private val store: TrackerStore, private val clock: Clock) {
    /** Starts the activity, or stops it if it is running. Ignored for an activity that cannot be tracked. */
    suspend fun select(activityId: Long) = store.transaction {
        if (activities().any { it.id == activityId && !it.archived }) {
            handle(SelectionEvent.Select(activityId), clock.moment())
        }
    }

    suspend fun undo() = store.transaction { handle(SelectionEvent.Undo, clock.moment()) }

    /** Commits the pending selection if its undo time is over. */
    suspend fun commitExpired() = store.transaction { handle(SelectionEvent.Expire, clock.moment()) }

    /** Turning it off keeps only the activity that was started last. */
    suspend fun setSeveralActivities(several: Boolean) = store.transaction {
        val settings = settings()
        if (settings.severalActivities != several) {
            val now = clock.moment()
            settle(now)
            if (!several) write(endAt(now.minute, runningRecords().allButLatest()))
            setSettings(settings.copy(severalActivities = several))
        }
    }

    /** Applies from the next selection on. A pending one keeps the undo time it started with. */
    suspend fun setUndoTime(undoTime: UndoTime) = store.transaction {
        setSettings(settings().copy(undoTime = undoTime))
    }
}

/** Commits the pending selection, for actions that need complete records. To be called first in their transaction. */
internal suspend fun TrackerTransaction.settle(at: Moment) = handle(SelectionEvent.Settle, at)

private suspend fun TrackerTransaction.handle(event: SelectionEvent, at: Moment) {
    val settings = settings()
    val before = pendingSelection()
    val state = SelectionState(before, runningRecords().map { it.activityId }.toSet(), settings)
    val transition = transition(state, event, at)
    transition.commit.forEach { write(changesOf(it, runningRecords(), settings.severalActivities)) }
    if (transition.pending != before) setPendingSelection(transition.pending)
}

/** The higher ID was selected later, if two started in the same minute. */
private fun List<TimeRecord>.allButLatest() = sortedWith(compareBy({ it.start }, { it.id })).dropLast(1)
