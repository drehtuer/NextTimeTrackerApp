package de.drehtuer.nexttimetracker.domain

import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/** The scenarios of the `time-tracking` spec about selecting and undoing. */
class TrackingTest {
    private val tracker = TestTracker()

    private fun test(block: suspend TestTracker.() -> Unit) = runTest {
        tracker.addActivities("Work", "Lunch", "Sport", "Travel", "Reading")
        tracker.block()
    }

    private suspend fun TestTracker.workSinceNine() {
        select("Work", "09:00:00")
        waitForUndo()
    }

    @Test
    fun `Start`() = test {
        select("Work", "09:00:00")
        assertEquals(listOf("Work 09:00-"), shown)

        waitForUndo()
        assertEquals(listOf("Work 09:00-"), stored)
    }

    @Test
    fun `Stop`() = test {
        workSinceNine()

        select("Work", "12:00:00")
        assertEquals(listOf("Work 09:00-12:00"), shown)

        waitForUndo()
        assertEquals(listOf("Work 09:00-12:00"), stored)
    }

    @Test
    fun `Switch`() = test {
        workSinceNine()

        select("Lunch", "12:00:00")
        waitForUndo()

        assertEquals(listOf("Work 09:00-12:00", "Lunch 12:00-"), stored)
    }

    @Test
    fun `Second activity`() = test {
        settings(Settings(severalActivities = true))

        select("Travel", "09:00:00")
        waitForUndo()
        select("Reading", "09:30:00")
        waitForUndo()

        assertEquals(listOf("Travel 09:00-", "Reading 09:30-"), stored)
    }

    @Test
    fun `Misclick undone`() = test {
        workSinceNine()

        select("Sport", "10:00:00")
        at("10:00:04")
        tracking.undo()

        assertEquals(listOf("Work 09:00-"), stored)
        assertNull(store.pending)
    }

    @Test
    fun `Stop undone`() = test {
        workSinceNine()

        select("Work", "10:00:00")
        tracking.undo()

        assertEquals(listOf("Work 09:00-"), shown)
    }

    @Test
    fun `Undo time over`() = test {
        workSinceNine()

        select("Sport", "10:00:00")
        at("10:00:05")
        tracking.undo()

        assertEquals(listOf("Work 09:00-10:00", "Sport 10:00-"), stored)
    }

    @Test
    fun `the timer changes nothing before the undo time is over`() = test {
        select("Work", "09:00:00")
        at("09:00:04")
        tracking.commitExpired()

        assertNotNull(store.pending)
        assertEquals(emptyList(), stored)
    }

    @Test
    fun `Undo turned off`() = test {
        settings(Settings(undoTime = UndoTime.OFF))

        select("Work", "09:00:00")

        assertEquals(listOf("Work 09:00-"), stored)
        assertNull(store.pending)
    }

    @Test
    fun `Undo time crosses the minute`() = test {
        select("Work", "08:59:58")
        waitForUndo()

        assertEquals(listOf("Work 08:59-"), stored)
    }

    @Test
    fun `Misclick corrected directly`() = test {
        workSinceNine()

        select("Sport", "11:59:59")
        select("Lunch", "12:00:02")
        assertEquals(listOf("Work 09:00-12:00", "Lunch 12:00-"), shown)

        at("12:00:06")
        tracking.undo()
        assertEquals(listOf("Work 09:00-"), shown)
    }

    @Test
    fun `Misclick corrected directly, and then left to count`() = test {
        workSinceNine()

        select("Sport", "11:59:59")
        select("Lunch", "12:00:02")
        waitForUndo()

        assertEquals(listOf("Work 09:00-12:00", "Lunch 12:00-"), stored)
    }

    @Test
    fun `Back to the previous activity`() = test {
        workSinceNine()

        select("Sport", "10:00:00")
        select("Work", "10:00:03")
        waitForUndo()

        assertEquals(listOf("Work 09:00-"), stored)
    }

    @Test
    fun `Double tap on start`() = test {
        select("Work", "09:00:58")
        select("Work", "09:01:01")
        waitForUndo()

        assertEquals(listOf("Work 09:00-"), stored)
    }

    @Test
    fun `Selected again after a stop`() = test {
        workSinceNine()

        select("Work", "10:00:00")
        select("Work", "10:00:03")
        waitForUndo()

        assertEquals(listOf("Work 09:00-"), stored)
    }

    @Test
    fun `Two quick starts`() = test {
        settings(Settings(severalActivities = true))

        select("Travel", "09:00:00")
        select("Reading", "09:00:02")
        assertEquals(listOf("Travel 09:00-", "Reading 09:00-"), shown)

        tracking.undo()
        assertEquals(listOf("Travel 09:00-"), shown)
        assertEquals(listOf("Travel 09:00-"), stored)
    }

    @Test
    fun `Seconds are cut off`() = test {
        select("Work", "09:00:40")
        waitForUndo()
        select("Work", "09:30:10")
        waitForUndo()

        assertEquals(listOf("Work 09:00-09:30"), stored)
    }

    @Test
    fun `Shorter than a minute`() = test {
        select("Sport", "10:00:05")
        waitForUndo()
        select("Work", "10:00:50")
        waitForUndo()

        assertEquals(listOf("Work 10:00-"), stored)
    }

    @Test
    fun `an expired selection is committed before the next one, even if no timer ran`() = test {
        select("Work", "09:00:00")
        select("Lunch", "12:00:00")

        assertEquals(listOf("Work 09:00-"), stored)
        assertEquals(listOf("Work 09:00-12:00", "Lunch 12:00-"), shown)
    }

    @Test
    fun `setting the clock back does not keep undo open`() = test {
        select("Work", "09:00:00")
        at("08:00:00")
        tracking.undo()

        assertEquals(listOf("Work 09:00-"), stored)
    }

    @Test
    fun `archived and unknown activities cannot be selected`() = test {
        store.transaction { updateActivity(activities().single { it.name == "Sport" }.copy(archived = true)) }

        select("Sport", "09:00:00")
        tracking.select(999)

        assertNull(store.pending)
    }
}
