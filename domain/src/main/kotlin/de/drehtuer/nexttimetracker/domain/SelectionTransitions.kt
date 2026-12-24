package de.drehtuer.nexttimetracker.domain

/** The events of the state machine in docs/architecture.adoc, "Selecting and undoing". */
sealed interface SelectionEvent {
    data class Select(val activityId: Long) : SelectionEvent

    data object Undo : SelectionEvent

    /** The undo time may be over. Ignored if it is not. */
    data object Expire : SelectionEvent

    /** Something needs complete records. */
    data object Settle : SelectionEvent
}

/** What the decision depends on. [running] is what runs according to the records, without the pending selection. */
data class SelectionState(val pending: PendingSelection?, val running: Set<Long>, val settings: Settings)

/**
 * What to do: write the selections in [commit] to the records, in this order, and keep [pending] as the pending one.
 */
data class SelectionTransition(val commit: List<PendingSelection>, val pending: PendingSelection?)

/** The whole state machine. The numbers are those of the transition table in docs/architecture.adoc. */
fun transition(state: SelectionState, event: SelectionEvent, at: Moment): SelectionTransition {
    val pending = state.pending
    return when {
        pending == null -> settled(state, event, at)

        // 8, 13: an expired selection counts, and the event is then handled in Settled.
        pending.isExpired(at.instant) -> commitFirst(state, pending, event, at)

        else -> when (event) {
            is SelectionEvent.Select -> selectAgain(state, pending, event, at)

            // 7, 12
            SelectionEvent.Undo -> SelectionTransition(emptyList(), null)

            SelectionEvent.Expire -> SelectionTransition(emptyList(), pending)

            // 8, 13
            SelectionEvent.Settle -> SelectionTransition(listOf(pending), null)
        }
    }
}

/** 1, 2, 3. Only a selection does something in Settled. */
private fun settled(state: SelectionState, event: SelectionEvent, at: Moment): SelectionTransition {
    if (event !is SelectionEvent.Select) return SelectionTransition(emptyList(), null)
    val undoTime = state.settings.undoTime
    val selection = PendingSelection(
        activityId = event.activityId,
        action = if (event.activityId in state.running) SelectionAction.STOP else SelectionAction.START,
        selectedAt = at.instant,
        expiresAt = at.instant.plusSeconds(undoTime.seconds),
        zone = at.zone,
    )
    return when (undoTime) {
        UndoTime.OFF -> SelectionTransition(listOf(selection), null)
        else -> SelectionTransition(emptyList(), selection)
    }
}

private fun selectAgain(
    state: SelectionState,
    pending: PendingSelection,
    event: SelectionEvent.Select,
    at: Moment,
): SelectionTransition = when {
    event.activityId == pending.activityId -> when (pending.action) {
        // A double tap.
        SelectionAction.START -> SelectionTransition(emptyList(), pending)

        // 11
        SelectionAction.STOP -> SelectionTransition(emptyList(), null)
    }

    // 4, 5, 6, 9, 10, 11 with several activities
    state.settings.severalActivities -> commitFirst(state, pending, event, at)

    // 6: back to the activity that was running before
    event.activityId in state.running -> SelectionTransition(emptyList(), null)

    // 4, 6, 10, 11: the new selection is made as if the pending one had never been
    else -> settled(state.copy(pending = null), event, at)
}

private fun commitFirst(
    state: SelectionState,
    pending: PendingSelection,
    event: SelectionEvent,
    at: Moment,
): SelectionTransition {
    val running = when (pending.action) {
        SelectionAction.STOP -> state.running - pending.activityId
        SelectionAction.START if state.settings.severalActivities -> state.running + pending.activityId
        SelectionAction.START -> setOf(pending.activityId)
    }
    val next = settled(state.copy(pending = null, running = running), event, at)
    return next.copy(commit = listOf(pending) + next.commit)
}
