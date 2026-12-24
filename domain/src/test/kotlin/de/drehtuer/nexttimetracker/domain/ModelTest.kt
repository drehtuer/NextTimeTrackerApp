package de.drehtuer.nexttimetracker.domain

import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class ModelTest {
    private val ended = TimeRecord(1, 1, minute("2027-03-01T09:00"), minute("2027-03-01T12:00"), BERLIN)
    private val running = ended.copy(end = null)

    @Test
    fun `a record without an end is running`() {
        assertTrue(running.running)
        assertFalse(ended.running)
    }

    @Test
    fun `a running record lasts until now, an ended one until its end`() {
        val now = minute("2027-03-01T13:00")

        assertEquals(240, running.durationAt(now))
        assertEquals(180, ended.durationAt(now))
    }

    @Test
    fun `a record touches the ranges it shares time with`() {
        fun range(from: String, to: String) = MinuteRange(minute("2027-03-01T$from"), minute("2027-03-01T$to"))

        assertTrue(ended.touches(range("08:00", "09:01")))
        assertTrue(ended.touches(range("11:59", "13:00")))
        assertFalse(ended.touches(range("08:00", "09:00")))
        assertFalse(ended.touches(range("12:00", "13:00")))
        assertTrue(running.touches(range("22:00", "23:00")))
        assertFalse(running.touches(range("08:00", "09:00")))
    }

    @Test
    fun `a selection expires at the end of its undo time, or when the clock goes back before it`() {
        val at = Instant.parse("2027-03-01T09:00:00Z")
        val selection = PendingSelection(1, SelectionAction.START, at, at.plusSeconds(5), BERLIN)

        assertFalse(selection.isExpired(at))
        assertFalse(selection.isExpired(at.plusMillis(4999)))
        assertTrue(selection.isExpired(at.plusSeconds(5)))
        assertTrue(selection.isExpired(at.minusMillis(1)))
    }

    @Test
    fun `by default one activity is tracked at a time and undo takes 5 seconds`() {
        assertFalse(Settings().severalActivities)
        assertEquals(5, Settings().undoTime.seconds)
    }

    @Test
    fun `undo can be off or take 3, 5 or 10 seconds`() {
        assertEquals(listOf(0L, 3L, 5L, 10L), UndoTime.entries.map { it.seconds })
    }
}
