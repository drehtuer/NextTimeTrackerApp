package de.drehtuer.nexttimetracker.domain

import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/** The scenarios of the `record-editing` spec about records that have ended. */
class RecordEditingTest {
    private val tracker = TestTracker("20:00:00")
    private val editing = RecordEditing(tracker.store, tracker.clock)

    private fun test(block: suspend TestTracker.() -> Unit) = runTest {
        tracker.addActivities("Work", "Lunch", "Sport", "Travel", "Reading")
        tracker.block()
    }

    private suspend fun TestTracker.record(name: String, from: String, to: String): Long = store.transaction {
        insertRecord(TimeRecord(NOT_STORED, id(name), minute("${DAY}T$from"), minute("${DAY}T$to"), LONDON))
    }

    private fun entered(time: String) = EnteredTime(LocalDateTime.parse("${DAY}T$time"))

    private fun edit(id: Long?, name: String, from: String, to: String) =
        RecordEdit(id, tracker.id(name), entered(from), entered(to))

    /** Plans [edit], writes the plan, and returns it. */
    private suspend fun apply(edit: RecordEdit): EditPlan {
        val plan = assertIs<PlanResult.Planned>(editing.plan(edit)).plan
        tracker.store.transaction { write(plan.changes) }
        return plan
    }

    @Test
    fun `Forgotten activity`() = test {
        val plan = apply(edit(null, "Sport", "18:00", "19:00"))

        assertEquals(listOf("Sport 18:00-19:00"), stored)
        assertEquals(emptyList(), plan.effects)
        assertEquals(BERLIN, plan.saved.zone)
    }

    @Test
    fun `Wrong activity`() = test {
        val id = record("Work", "12:00", "12:30")

        val plan = apply(edit(id, "Lunch", "12:00", "12:30"))

        assertEquals(listOf("Lunch 12:00-12:30"), stored)
        assertEquals(LONDON, plan.saved.zone)
    }

    @Test
    fun `Record of an archived activity`() = test {
        val sport = record("Sport", "18:00", "19:00")
        val work = record("Work", "09:00", "12:00")
        Activities(store, clock).archive(id("Sport"))

        apply(edit(sport, "Sport", "18:00", "18:30"))

        assertEquals(listOf("Work 09:00-12:00", "Sport 18:00-18:30"), stored)
        val invalid = PlanResult.Invalid(setOf(EditProblem.ACTIVITY_MISSING))
        assertEquals(invalid, editing.plan(edit(work, "Sport", "09:00", "12:00")))
        assertEquals(invalid, editing.plan(edit(null, "Sport", "13:00", "14:00")))
    }

    @Test
    fun `without an activity or with invalid times there is no plan`() = test {
        val noActivity = RecordEdit(null, null, entered("12:00"), entered("11:30"))
        val noEnd = edit(null, "Work", "12:00", "13:00").copy(end = null)

        assertEquals(
            PlanResult.Invalid(setOf(EditProblem.ACTIVITY_MISSING, EditProblem.END_NOT_AFTER_START)),
            editing.plan(noActivity),
        )
        assertEquals(PlanResult.Invalid(setOf(EditProblem.END_MISSING)), editing.plan(noEnd))
        val nothing = setOf(EditProblem.ACTIVITY_MISSING, EditProblem.START_MISSING, EditProblem.END_MISSING)
        assertEquals(PlanResult.Invalid(nothing), editing.plan(RecordEdit(null, null, null, null)))
        assertEquals(PlanResult.Missing, editing.plan(edit(999, "Work", "12:00", "13:00")))
    }

    @Test
    fun `Delete`() = test {
        val id = record("Sport", "18:00", "19:00")
        record("Work", "09:00", "12:00")

        editing.delete(id)
        editing.delete(id)

        assertEquals(listOf("Work 09:00-12:00"), stored)
    }

    @Test
    fun `deleting makes an open selection count first`() = test {
        val id = record("Sport", "18:00", "19:00")
        select("Work", "20:00:00")

        editing.delete(id)

        assertEquals(listOf("Work 20:00-"), stored)
        assertNull(store.pending)
    }

    @Test
    fun `Forgotten lunch break`() = test {
        record("Work", "09:00", "17:00")

        val plan = apply(edit(null, "Lunch", "12:00", "12:30"))

        assertEquals(listOf("Work 09:00-12:00", "Lunch 12:00-12:30", "Work 12:30-17:00"), stored)
        assertEquals(2, plan.effects.single().after.size)
    }

    @Test
    fun `Move the point of a switch`() = test {
        record("Work", "09:00", "12:15")
        val lunch = record("Lunch", "12:15", "13:00")

        apply(edit(lunch, "Lunch", "12:00", "13:00"))

        assertEquals(listOf("Work 09:00-12:00", "Lunch 12:00-13:00"), stored)
    }

    @Test
    fun `Record fully covered`() = test {
        record("Reading", "10:00", "10:20")

        apply(edit(null, "Work", "09:00", "12:00"))

        assertEquals(listOf("Work 09:00-12:00"), stored)
    }

    @Test
    fun `Shortening leaves a gap`() = test {
        val work = record("Work", "09:00", "12:00")
        record("Lunch", "12:00", "13:00")

        val plan = apply(edit(work, "Work", "09:00", "11:30"))

        assertEquals(listOf("Work 09:00-11:30", "Lunch 12:00-13:00"), stored)
        assertEquals(emptyList(), plan.effects)
    }

    @Test
    fun `Different activities`() = test {
        settings(Settings(severalActivities = true))
        record("Travel", "08:00", "09:00")

        val plan = apply(edit(null, "Reading", "08:30", "09:00"))

        assertEquals(listOf("Travel 08:00-09:00", "Reading 08:30-09:00"), stored)
        assertEquals(emptyList(), plan.effects)
    }

    @Test
    fun `planning writes nothing`() = test {
        record("Work", "09:00", "17:00")

        editing.plan(edit(null, "Lunch", "12:00", "12:30"))

        assertEquals(listOf("Work 09:00-17:00"), stored)
    }

    private companion object {
        const val DAY = TestTracker.DATE
    }
}
