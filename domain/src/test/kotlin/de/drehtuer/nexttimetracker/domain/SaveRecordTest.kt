package de.drehtuer.nexttimetracker.domain

import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class SaveRecordTest {
    private val tracker = TestTracker("20:00:00")
    private val editing = RecordEditing(tracker.store, tracker.clock)

    private fun test(block: suspend TestTracker.() -> Unit) = runTest {
        tracker.addActivities("Work", "Lunch")
        tracker.block()
    }

    private suspend fun TestTracker.record(name: String, from: String, to: String?): Long = store.transaction {
        insertRecord(TimeRecord(NOT_STORED, id(name), time(from), to?.let(::time), BERLIN))
    }

    private fun time(time: String) = minute("${TestTracker.DATE}T$time")

    private fun edit(id: Long?, name: String, from: String, to: String?) = RecordEdit(
        recordId = id,
        activityId = tracker.id(name),
        start = EnteredTime.of(time(from), BERLIN),
        end = to?.let { EnteredTime.of(time(it), BERLIN) },
    )

    private suspend fun plan(edit: RecordEdit) = assertIs<PlanResult.Planned>(editing.plan(edit)).plan

    @Test
    fun `Confirm - what was shown is saved`() = test {
        record("Work", "09:00", "17:00")
        val lunch = edit(null, "Lunch", "12:00", "12:30")

        assertEquals(SaveRecordResult.Saved, editing.save(lunch, plan(lunch)))

        assertEquals(listOf("Work 09:00-12:00", "Lunch 12:00-12:30", "Work 12:30-17:00"), stored)
    }

    @Test
    fun `the plan for a running record is the same a minute later`() = test {
        record("Work", "09:00", null)
        val lunch = edit(null, "Lunch", "12:00", "12:30")
        val plan = plan(lunch)

        at("20:05:00")

        assertEquals(SaveRecordResult.Saved, editing.save(lunch, plan))
    }

    @Test
    fun `if the effects have changed, nothing is written and the new plan is returned`() = test {
        val work = record("Work", "09:00", "17:00")
        val lunch = edit(null, "Lunch", "12:00", "12:30")
        val shown = plan(lunch)
        store.transaction { updateRecord(record(work)!!.copy(end = time("12:15"))) }

        val result = editing.save(lunch, shown)

        assertEquals(SaveRecordResult.NotSaved(PlanResult.Planned(plan(lunch))), result)
        assertEquals(listOf("Work 09:00-12:15"), stored)
    }

    @Test
    fun `if the record itself has changed, nothing is written`() = test {
        val work = record("Work", "09:00", "17:00")
        val edit = edit(work, "Work", "09:00", "16:00")
        val shown = plan(edit)
        store.transaction { updateRecord(record(work)!!.copy(end = time("12:15"))) }

        assertIs<SaveRecordResult.NotSaved>(editing.save(edit, shown))

        assertEquals(listOf("Work 09:00-12:15"), stored)
    }

    @Test
    fun `a record that is gone or no longer valid is not saved`() = test {
        val work = record("Work", "09:00", "17:00")
        val edit = edit(work, "Work", "09:00", "16:00")
        val shown = plan(edit)

        at("15:00:00")
        val inFuture = PlanResult.Invalid(setOf(EditProblem.END_IN_FUTURE))
        assertEquals(SaveRecordResult.NotSaved(inFuture), editing.save(edit, shown))

        editing.delete(work)
        assertEquals(SaveRecordResult.NotSaved(PlanResult.Missing), editing.save(edit, shown))
    }

    @Test
    fun `a pending selection counts before saving`() = test {
        record("Work", "09:00", null)
        val lunch = edit(null, "Lunch", "12:00", "12:30")
        val shown = plan(lunch)
        select("Work", "20:00:00")

        // Work has ended now, so the plan is not the one that was shown.
        assertIs<SaveRecordResult.NotSaved>(editing.save(lunch, shown))

        assertNull(store.pending)
        assertEquals(listOf("Work 09:00-20:00"), stored)
    }
}
