package de.drehtuer.nexttimetracker.domain

import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class OpenRecordTest {
    private val tracker = TestTracker()
    private val editing = RecordEditing(tracker.store, tracker.clock)

    private fun test(block: suspend TestTracker.() -> Unit) = runTest {
        tracker.addActivities("Work", "Lunch")
        tracker.block()
    }

    @Test
    fun `Record opened within the undo time`() = test {
        select("Work", "09:00:00")

        val record = editing.open(RecordTarget.RunningOf(id("Work")))

        assertEquals(store.records.single(), record)
        assertEquals(listOf("Work 09:00-"), stored)
        assertNull(store.pending)
    }

    @Test
    fun `an entry of a pending start is found even if the timer has committed it`() = test {
        select("Work", "09:00:00")
        waitForUndo()

        assertEquals(store.records.single(), editing.open(RecordTarget.RunningOf(id("Work"))))
        assertNull(editing.open(RecordTarget.RunningOf(id("Lunch"))))
    }

    @Test
    fun `a stored record is opened by its ID, as it is after the pending selection counts`() = test {
        select("Work", "09:00:00")
        waitForUndo()
        val id = store.records.single().id
        select("Lunch", "12:00:00")

        assertEquals(minute("2027-03-01T12:00"), editing.open(RecordTarget.Stored(id))?.end)
        assertNull(editing.open(RecordTarget.Stored(999)))
    }

    @Test
    fun `adding a record makes a pending selection count too`() = test {
        select("Work", "09:00:00")

        assertNull(editing.open(RecordTarget.New))

        assertEquals(listOf("Work 09:00-"), stored)
        assertNull(store.pending)
    }
}
