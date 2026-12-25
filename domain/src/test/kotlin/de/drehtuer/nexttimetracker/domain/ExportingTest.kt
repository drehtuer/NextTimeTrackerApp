package de.drehtuer.nexttimetracker.domain

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/** The scenarios of the `data-export` spec about which records are exported. */
class ExportingTest {
    private val header = "\uFEFFActivity,Start,End,Minutes\r\n"
    private val tracker = TestTracker()
    private val exporting = Exporting(tracker.store, tracker.clock)

    private fun test(block: suspend TestTracker.() -> Unit) = runTest {
        tracker.addActivities("Work", "Lunch")
        tracker.block()
    }

    @Test
    fun `Export right after stopping`() = test {
        select("Work", "09:00:00")
        waitForUndo()
        select("Work", "12:00:00")
        val pending = assertNotNull(store.pending)

        val export = exporting.export()

        assertEquals(RecordsExport("${header}Work,2027-03-01 09:00,2027-03-01 12:00,180\r\n", 1), export)
        assertEquals(pending, store.pending)
        tracking.undo()
        assertEquals(listOf("Work 09:00-"), stored)
    }

    @Test
    fun `running records are left out, and times are in the phone's current time zone`() = test {
        select("Work", "09:00:00")
        waitForUndo()
        select("Lunch", "12:00:00")
        waitForUndo()
        clock.travelTo(LONDON)

        val export = exporting.export()

        assertEquals(RecordsExport("${header}Work,2027-03-01 08:00,2027-03-01 11:00,180\r\n", 1), export)
    }

    @Test
    fun `it knows whether there is something to export`() = test {
        assertFalse(exporting.hasRecords())
        select("Work", "09:00:00")
        assertFalse(exporting.hasRecords())
        waitForUndo()
        assertFalse(exporting.hasRecords())

        select("Lunch", "12:00:00")
        assertTrue(exporting.hasRecords())
        tracking.undo()
        assertFalse(exporting.hasRecords())

        select("Lunch", "12:00:00")
        waitForUndo()
        assertTrue(exporting.hasRecords())
    }

    @Test
    fun `without finished records there is only the header`() = test {
        select("Work", "09:00:00")

        assertEquals(RecordsExport(header, 0), exporting.export())
    }
}
