package de.drehtuer.nexttimetracker.domain

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/** The scenarios of the `data-import` and `time-tracking` specs about carrying out an import. */
class ImportingTest {
    private val tracker = TestTracker("20:00:00")
    private val importing = Importing(tracker.store, tracker.clock)

    /** Has "Work" from 09:00 to 17:00, and "Garden" from 18:00 to 19:00, which the app does not have. */
    private val data = ImportData(
        ImportFile(
            activities = listOf(ImportedActivity(1, "work", null), ImportedActivity(2, "Garden", null)),
            records = listOf(record(1, "09:00", "17:00"), record(2, "18:00", "19:00")),
            counts = ImportCounts(),
            zone = LONDON,
            hasLocalTimes = false,
        ),
        listOf(Activity(1, "work", "red", "case"), Activity(2, "Garden", "green", "tree")),
    )

    private fun test(block: suspend TestTracker.() -> Unit) = runTest {
        tracker.addActivities("Work", "Lunch")
        tracker.block()
    }

    private fun record(activityId: Long, from: String, to: String) =
        ImportedRecord(activityId, timeOf(from), timeOf(to))

    /** From 12:00 to 12:30, in the app. */
    private suspend fun TestTracker.recordLunch() = store.transaction {
        insertRecord(TimeRecord(NOT_STORED, id("Lunch"), timeOf("12:00"), timeOf("12:30"), BERLIN))
    }

    private fun timeOf(time: String) = minute("${TestTracker.DATE}T$time")

    @Test
    fun `Import succeeds`() = test {
        recordLunch()

        val plan = importing.plan(data)
        assertEquals(listOf("Lunch 12:00-12:30"), stored)
        assertEquals(ImportResult.Imported, importing.run(data, plan))

        assertEquals(
            listOf("Work 09:00-12:00", "Lunch 12:00-12:30", "Work 12:30-17:00", "Garden 18:00-19:00"),
            stored,
        )
        assertEquals(Activity(id("Garden"), "Garden", "green", "tree"), store.activities.last())
        assertTrue(store.activities.all { it.id > 0 })
        assertEquals(listOf(BERLIN, LONDON, LONDON, LONDON), store.records.map { it.zone })
    }

    @Test
    fun `Import the same file again`() = test {
        importing.run(data, importing.plan(data))
        val before = store.activities to store.records

        val plan = importing.plan(data)

        assertTrue(plan.isEmpty)
        assertEquals(ImportResult.Imported, importing.run(data, plan))
        assertEquals(before, store.activities to store.records)
    }

    @Test
    fun `Import again after deleting a record`() = test {
        val lunch = recordLunch()
        importing.run(data, importing.plan(data))
        RecordEditing(store, clock).delete(lunch)

        val plan = importing.plan(data)
        assertEquals(listOf(timeOf("12:00") to timeOf("12:30")), plan.records.map { it.start to it.end })
        assertEquals(emptyList(), plan.newActivities)
        assertEquals(ImportResult.Imported, importing.run(data, plan))

        assertEquals(
            listOf("Work 09:00-12:00", "Work 12:00-12:30", "Work 12:30-17:00", "Garden 18:00-19:00"),
            stored,
        )
    }

    @Test
    fun `Import confirmed within the undo time`() = test {
        select("Work", "20:00:00")

        val plan = importing.plan(data)
        assertNotNull(store.pending)
        assertEquals(ImportResult.Imported, importing.run(data, plan))

        assertNull(store.pending)
        assertEquals(listOf("Work 09:00-17:00", "Garden 18:00-19:00", "Work 20:00-"), stored)
    }

    @Test
    fun `a pending stop does not lead to another plan`() = test {
        select("Lunch", "16:00:00")
        waitForUndo()
        select("Lunch", "18:30:00")
        at("19:00:00")

        val plan = importing.plan(data)
        assertEquals(ImportResult.Imported, importing.run(data, plan))

        assertEquals(listOf("Work 09:00-16:00", "Lunch 16:00-18:30", "Garden 18:30-19:00"), stored)
    }

    @Test
    fun `Selection undone after the preview`() = test {
        select("Lunch", "16:00:00")
        // No undo time is that long, but the file needs time after the selection that undoing it sets free.
        store.transaction { setPendingSelection(pendingSelection()!!.copy(expiresAt = timeOf("23:00").toInstant())) }
        at("20:00:00")
        val plan = importing.plan(data)
        tracking.undo()

        val result = importing.run(data, plan)

        assertEquals(ImportResult.PlanChanged(importing.plan(data)), result)
        assertEquals(emptyList(), stored)
        assertEquals(listOf("Work", "Lunch"), store.activities.map { it.name })
    }

    @Test
    fun `a plan that is out of date is refused, but the selection counts`() = test {
        val plan = importing.plan(data)
        recordLunch()
        select("Work", "20:00:00")

        val result = importing.run(data, plan)

        assertEquals(ImportResult.PlanChanged(importing.plan(data)), result)
        assertNull(store.pending)
        assertEquals(listOf("Lunch 12:00-12:30", "Work 20:00-"), stored)
        assertEquals(listOf("Work", "Lunch"), store.activities.map { it.name })
    }

    @Test
    fun `a failure while writing reaches the caller and changes nothing`() = test {
        select("Work", "20:00:00")
        val failing = Importing(FailingStore(store), clock)
        val before = Triple(store.activities, store.records, store.pending)

        assertFailsWith<IllegalStateException> { failing.run(data, failing.plan(data)) }

        assertEquals(before, Triple(store.activities, store.records, store.pending))
    }

    /** Cannot insert many records. */
    private class FailingStore(private val store: TrackerStore) : TrackerStore by store {
        override suspend fun <T> transaction(block: suspend TrackerTransaction.() -> T): T = store.transaction {
            val failing = object : TrackerTransaction by this {
                override suspend fun insertRecords(records: List<TimeRecord>) = error("no space left")
            }
            failing.block()
        }
    }
}
