package de.drehtuer.nexttimetracker.domain

import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

/**
 * Every combination of state, event and condition. The expected results are written down here by the rows of the
 * transition table in docs/architecture.adoc, "Selecting and undoing", and not taken from the code.
 */
class SelectionTransitionsTest {
    private enum class State { SETTLED, START_PENDING, STOP_PENDING }

    /** The activities by their role: A runs according to the records, B does too with several activities. */
    private enum class Target { SAME, OTHER_RUNNING, OTHER_NOT_RUNNING }

    private data class Case(
        val state: State,
        val event: SelectionEvent,
        val target: Target?,
        val several: Boolean,
        val undoOn: Boolean,
        val expired: Boolean,
    )

    private val now = Instant.parse("2027-03-01T09:00:04Z")
    private val at = Moment(now, BERLIN)
    private val undoTime = UndoTime.FIVE_SECONDS

    private fun selected(activity: Long, action: SelectionAction, seconds: Long = undoTime.seconds) =
        PendingSelection(activity, action, now, now.plusSeconds(seconds), BERLIN)

    private fun pendingIn(state: State, expired: Boolean): PendingSelection? {
        val selectedAt = now.minusSeconds(if (expired) 5 else 4)
        return when (state) {
            State.SETTLED -> null

            State.START_PENDING ->
                PendingSelection(PENDING_START, SelectionAction.START, selectedAt, selectedAt.plusSeconds(5), BERLIN)

            State.STOP_PENDING ->
                PendingSelection(A, SelectionAction.STOP, selectedAt, selectedAt.plusSeconds(5), BERLIN)
        }
    }

    /** All combinations that can occur. */
    private fun cases(): List<Case> = buildList {
        for (state in State.entries) {
            for (several in BOOLEANS) {
                for (undoOn in BOOLEANS) {
                    for (expired in BOOLEANS) {
                        if (state == State.SETTLED && expired) continue
                        for (event in listOf(SelectionEvent.Undo, SelectionEvent.Expire, SelectionEvent.Settle)) {
                            add(Case(state, event, null, several, undoOn, expired))
                        }
                        for (target in Target.entries) {
                            val activity = activityFor(state, target, several) ?: continue
                            add(Case(state, SelectionEvent.Select(activity), target, several, undoOn, expired))
                        }
                    }
                }
            }
        }
    }

    private fun activityFor(state: State, target: Target, several: Boolean): Long? = when (target) {
        Target.SAME -> when (state) {
            State.SETTLED -> null
            State.START_PENDING -> PENDING_START
            State.STOP_PENDING -> A
        }

        // With one activity at a time, the only running one is the one whose stop is pending.
        Target.OTHER_RUNNING -> when {
            state != State.STOP_PENDING -> A
            several -> B
            else -> null
        }

        Target.OTHER_NOT_RUNNING -> NOT_RUNNING
    }

    private fun runningIn(several: Boolean) = if (several) setOf(A, B) else setOf(A)

    /** The table: what is committed, and what is pending afterwards. */
    private fun expected(case: Case): SelectionTransition {
        val pending = pendingIn(case.state, case.expired)
        if (pending != null && case.expired) return expectedAfterExpiry(case, pending)
        return when (case.event) {
            is SelectionEvent.Select -> when (case.state) {
                State.SETTLED -> expectedFromSettled(case, emptyList())
                State.START_PENDING -> expectedFromStart(case, pending!!)
                State.STOP_PENDING -> expectedFromStop(case, pending!!)
            }

            // 7, 12
            SelectionEvent.Undo -> SelectionTransition(emptyList(), null)

            // Not expired, so nothing happens.
            SelectionEvent.Expire -> SelectionTransition(emptyList(), pending)

            // 8, 13
            SelectionEvent.Settle -> SelectionTransition(listOfNotNull(pending), null)
        }
    }

    /** 1, 2 and 3, after [committed] was committed. */
    private fun expectedFromSettled(case: Case, committed: List<PendingSelection>): SelectionTransition {
        val activity = (case.event as SelectionEvent.Select).activityId
        val action = if (case.target == Target.OTHER_RUNNING) SelectionAction.STOP else SelectionAction.START
        return if (case.undoOn) {
            SelectionTransition(committed, selected(activity, action))
        } else {
            SelectionTransition(committed + selected(activity, action, 0), null)
        }
    }

    private fun expectedFromStart(case: Case, pending: PendingSelection): SelectionTransition = when {
        case.target == Target.SAME -> SelectionTransition(emptyList(), pending)

        // 4, 5, 6
        case.several -> expectedFromSettled(case, listOf(pending))

        // 6
        case.target == Target.OTHER_RUNNING -> SelectionTransition(emptyList(), null)

        // 4, 6
        else -> expectedFromSettled(case, emptyList())
    }

    private fun expectedFromStop(case: Case, pending: PendingSelection): SelectionTransition = when {
        // 11
        case.target == Target.SAME -> SelectionTransition(emptyList(), null)

        // 9, 10, 11
        case.several -> expectedFromSettled(case, listOf(pending))

        // 10, 11
        else -> expectedFromSettled(case, emptyList())
    }

    /** 8 or 13, and then the event in Settled. */
    private fun expectedAfterExpiry(case: Case, pending: PendingSelection): SelectionTransition {
        if (case.event !is SelectionEvent.Select) return SelectionTransition(listOf(pending), null)
        val runs = when (case.target) {
            Target.SAME -> case.state == State.START_PENDING
            Target.OTHER_RUNNING -> case.several
            else -> false
        }
        val target = if (runs) Target.OTHER_RUNNING else Target.OTHER_NOT_RUNNING
        return expectedFromSettled(case.copy(target = target), listOf(pending))
    }

    @TestFactory
    fun `every combination of state, event and condition`(): List<DynamicTest> = cases().map { case ->
        dynamicTest(case.toString()) {
            val settings = Settings(case.several, if (case.undoOn) undoTime else UndoTime.OFF)
            val state = SelectionState(pendingIn(case.state, case.expired), runningIn(case.several), settings)

            assertEquals(expected(case), transition(state, case.event, at))
        }
    }

    @Test
    fun `every state can be reached and left`() {
        val moves = cases().map { case ->
            val settings = Settings(case.several, if (case.undoOn) undoTime else UndoTime.OFF)
            val state = SelectionState(pendingIn(case.state, case.expired), runningIn(case.several), settings)
            case.state to stateOf(transition(state, case.event, at).pending)
        }

        for (state in State.entries) {
            assertTrue(moves.any { (from, to) -> from != state && to == state }, "$state cannot be reached")
            assertTrue(moves.any { (from, to) -> from == state && to != state }, "$state cannot be left")
        }
    }

    @Test
    fun `a clock before the selection ends the undo time`() {
        val pending = selected(PENDING_START, SelectionAction.START)
        val state = SelectionState(pending, emptySet(), Settings())

        val transition = transition(state, SelectionEvent.Expire, Moment(now.minusSeconds(1), BERLIN))

        assertEquals(SelectionTransition(listOf(pending), null), transition)
    }

    private fun stateOf(pending: PendingSelection?) = when (pending?.action) {
        null -> State.SETTLED
        SelectionAction.START -> State.START_PENDING
        SelectionAction.STOP -> State.STOP_PENDING
    }

    private companion object {
        const val A = 1L
        const val B = 2L
        const val PENDING_START = 3L
        const val NOT_RUNNING = 4L
        val BOOLEANS = listOf(false, true)
    }
}
