package de.drehtuer.nexttimetracker.domain

import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/** The scenarios of the `record-editing` spec about the running activity. */
class RunningRecordEditingTest {
    private val tracker = TestTracker("20:00:00")
    private val editing = RecordEditing(tracker.store, tracker.clock)

    private fun test(block: suspend TestTracker.() -> Unit) = runTest {
        tracker.addActivities("Work", "Lunch", "Travel")
        tracker.block()
    }

    private suspend fun TestTracker.record(name: String, from: String, to: String? = null): Long = store.transaction {
        insertRecord(TimeRecord(NOT_STORED, id(name), time(from), to?.let(::time), LONDON))
    }

    private fun time(time: String) = minute("${TestTracker.DATE}T$time")

    private fun edit(id: Long?, name: String, from: String, to: String? = null) = RecordEdit(
        recordId = id,
        activityId = tracker.id(name),
        start = EnteredTime.of(time(from), BERLIN),
        end = to?.let { EnteredTime.of(time(it), BERLIN) },
    )

    private suspend fun apply(edit: RecordEdit): EditPlan {
        val plan = assertIs<PlanResult.Planned>(editing.plan(edit)).plan
        tracker.store.transaction { write(plan.changes) }
        return plan
    }

    @Test
    fun `Started too late`() = test {
        val work = record("Work", "09:20")

        apply(edit(work, "Work", "09:00"))

        assertEquals(listOf("Work 09:00-"), stored)
    }

    @Test
    fun `an earlier start shortens the record before it`() = test {
        record("Lunch", "08:30", "09:20")
        record("Travel", "09:05", "09:10")
        val work = record("Work", "09:20")

        val plan = apply(edit(work, "Work", "09:00"))

        assertEquals(listOf("Lunch 08:30-09:00", "Work 09:00-"), stored)
        assertEquals(2, plan.effects.size)
    }

    @Test
    fun `the running record can get another activity`() = test {
        val work = record("Work", "09:00")

        apply(edit(work, "Lunch", "09:00"))

        assertEquals(listOf("Lunch 09:00-"), stored)
    }

    @Test
    fun `Forgot to stop`() = test {
        val work = record("Work", "13:00")

        apply(edit(work, "Work", "13:00", "17:00"))

        assertEquals(listOf("Work 13:00-17:00"), stored)
    }

    @Test
    fun `Lunch noticed in the afternoon`() = test {
        at("14:00:00")
        val work = record("Work", "09:00")

        val plan = apply(edit(null, "Lunch", "12:00", "12:30"))

        assertEquals(listOf("Work 09:00-12:00", "Lunch 12:00-12:30", "Work 12:30-"), stored)
        assertEquals(work, store.records.single { it.running }.id)
        assertEquals(LONDON, store.records.single { it.running }.zone)
        assertEquals(2, plan.effects.single().after.size)
    }

    @Test
    fun `a record up to now lets the activity run on from now`() = test {
        at("14:00:00")
        record("Work", "09:00")

        apply(edit(null, "Lunch", "13:30", "14:00"))

        assertEquals(listOf("Work 09:00-13:30", "Lunch 13:30-14:00", "Work 14:00-"), stored)
    }

    @Test
    fun `if its beginning is covered, the running activity starts later`() = test {
        record("Work", "12:15")

        apply(edit(null, "Lunch", "12:00", "12:30"))

        assertEquals(listOf("Lunch 12:00-12:30", "Work 12:30-"), stored)
    }

    @Test
    fun `Delete the running record`() = test {
        editing.delete(record("Work", "09:00"))

        assertEquals(emptyList(), stored)
    }

    @Test
    fun `with several activities a running one is not split by another`() = test {
        settings(Settings(severalActivities = true))
        record("Travel", "09:00")

        val plan = apply(edit(null, "Lunch", "12:00", "12:30"))

        assertEquals(emptyList(), plan.effects)
        assertEquals(listOf("Travel 09:00-", "Lunch 12:00-12:30"), stored)
    }

    @Test
    fun `an activity never runs twice, also when the activity of a running record is changed`() = test {
        settings(Settings(severalActivities = true))
        record("Lunch", "08:00")
        val travel = record("Travel", "09:00")
        apply(edit(travel, "Lunch", "09:00"))
        assertEquals(listOf("Lunch 08:00-09:00", "Lunch 09:00-"), stored)

        val earlier = store.records.single { it.running }.id
        val work = record("Work", "08:30")
        apply(edit(work, "Lunch", "08:30"))
        assertEquals(listOf("Lunch 08:00-08:30", "Lunch 08:30-"), stored)
        assertEquals(emptyList(), store.records.filter { it.id == earlier })
    }

    @Test
    fun `a running record that starts now covers nothing yet`() = test {
        at("14:00:00")
        val later = record("Lunch", "13:50", "14:10")
        val work = record("Work", "14:00")

        val plan = apply(edit(work, "Work", "14:00"))

        assertEquals(emptyList(), plan.effects)
        assertEquals(1, store.records.count { it.id == later })
    }

    @Test
    fun `the start of a running record cannot be in the future`() = test {
        at("14:00:00")
        val work = record("Work", "13:00")
        val edit = RecordEdit(work, id("Work"), EnteredTime(LocalDateTime.parse("${TestTracker.DATE}T14:01")), null)

        assertEquals(PlanResult.Invalid(setOf(EditProblem.START_IN_FUTURE)), editing.plan(edit))
    }
}
