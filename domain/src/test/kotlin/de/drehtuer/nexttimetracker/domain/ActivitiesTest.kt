package de.drehtuer.nexttimetracker.domain

import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/** The scenarios of the `activities` spec, and those of `time-tracking` about activities within the undo time. */
class ActivitiesTest {
    private val tracker = TestTracker()
    private val activities = Activities(tracker.store, tracker.clock)

    private fun input(name: String) = ActivityInput(name, "blue", "star")

    private suspend fun create(name: String): Long =
        assertIs<SaveActivityResult.Saved>(activities.create(input(name))).id

    private fun rejected(problem: NameProblem) = SaveActivityResult.Rejected(problem)

    private suspend fun workSinceNine(): Long {
        val work = create("Work")
        tracker.select("Work", "09:00:00")
        tracker.waitForUndo()
        return work
    }

    @Test
    fun `New activity`() = runTest {
        val id = create("  Work ")

        assertEquals(listOf(Activity(id, "Work", "blue", "star")), tracker.store.activities)
        tracker.select("Work", "09:00:00")
        assertEquals(listOf("Work 09:00-"), tracker.shown)
    }

    @Test
    fun `First start`() {
        assertEquals(emptyList(), tracker.store.activities)
    }

    @Test
    fun `Empty name`() = runTest {
        assertEquals(rejected(NameProblem.EMPTY), activities.create(input("   ")))
        assertEquals(rejected(NameProblem.EMPTY), activities.edit(create("Work"), input("")))
        assertEquals("Work", tracker.store.activities.single().name)
    }

    @Test
    fun `Name already used`() = runTest {
        create("Work")
        val sport = create("Sport")

        assertEquals(rejected(NameProblem.TAKEN), activities.create(input(" work")))
        assertEquals(rejected(NameProblem.TAKEN), activities.edit(sport, input("WORK")))
        assertEquals(listOf("Work", "Sport"), tracker.store.activities.map { it.name })
    }

    @Test
    fun `Name used by an archived activity`() = runTest {
        activities.archive(create("Work"))

        assertEquals(rejected(NameProblem.TAKEN_BY_ARCHIVED), activities.create(input("Work")))
    }

    @Test
    fun `Reserved name`() = runTest {
        assertEquals(rejected(NameProblem.RESERVED), activities.create(input("untracked")))
        assertEquals(rejected(NameProblem.RESERVED), activities.create(input(" Untracked ")))
    }

    @Test
    fun `an activity can keep its own name, also in another case`() = runTest {
        val id = create("work")

        assertEquals(SaveActivityResult.Saved(id), activities.edit(id, input("Work")))
        assertEquals("Work", tracker.store.activities.single().name)
    }

    @Test
    fun `Rename an activity with records`() = runTest {
        val id = workSinceNine()
        val records = tracker.store.records

        activities.edit(id, input("Running"))

        assertEquals(listOf("Running 09:00-"), tracker.stored)
        assertEquals(records, tracker.store.records)
    }

    @Test
    fun `Edit while running`() = runTest {
        val id = workSinceNine()

        activities.edit(id, ActivityInput("Work", "red", "case"))

        assertEquals(Activity(id, "Work", "red", "case"), tracker.store.activities.single())
        assertEquals(listOf("Work 09:00-"), tracker.stored)
    }

    @Test
    fun `editing leaves a pending selection alone, and an archived activity archived`() = runTest {
        val id = create("Work")
        activities.archive(create("Sport"))
        tracker.select("Work", "09:00:00")

        activities.edit(id, input("Job"))
        activities.edit(tracker.id("Sport"), input("Running"))

        assertNotNull(tracker.store.pending)
        assertEquals(listOf(false, true), tracker.store.activities.map { it.archived })
    }

    @Test
    fun `an activity that is gone cannot be edited`() = runTest {
        assertEquals(SaveActivityResult.Missing, activities.edit(999, input("Work")))
        assertEquals(emptyList(), tracker.store.activities)
    }

    @Test
    fun `Archive`() = runTest {
        val id = workSinceNine()
        tracker.select("Work", "10:00:00")
        tracker.waitForUndo()

        activities.archive(id)
        tracker.select("Work", "11:00:00")

        assertEquals(listOf("Work 09:00-10:00"), tracker.shown)
        assertNull(tracker.store.pending)
    }

    @Test
    fun `Archive the running activity`() = runTest {
        tracker.settings(Settings(severalActivities = true))
        val id = workSinceNine()
        create("Travel")
        tracker.select("Travel", "09:30:00")
        tracker.waitForUndo()

        tracker.at("10:00:30")
        activities.archive(id)

        assertEquals(listOf("Work 09:00-10:00", "Travel 09:30-"), tracker.stored)
        assertEquals(true, tracker.store.activities.single { it.id == id }.archived)
    }

    @Test
    fun `archiving makes an open selection count first`() = runTest {
        workSinceNine()
        val sport = create("Sport")
        tracker.select("Work", "10:00:00")

        activities.archive(sport)

        assertEquals(listOf("Work 09:00-10:00"), tracker.stored)
        assertNull(tracker.store.pending)
    }

    @Test
    fun `Restore`() = runTest {
        val id = create("Work")
        activities.archive(id)
        activities.restore(id)
        tracker.select("Work", "09:00:00")

        assertEquals(listOf("Work 09:00-"), tracker.shown)
    }

    @Test
    fun `archiving an activity that is gone does nothing`() = runTest {
        activities.archive(999)
        activities.restore(999)

        assertEquals(emptyList(), tracker.store.activities)
    }

    @Test
    fun `Unused activity`() = runTest {
        assertEquals(DeleteActivityResult.DELETED, activities.delete(create("Work")))
        assertEquals(emptyList(), tracker.store.activities)
        create("Work")
    }

    @Test
    fun `Activity with records`() = runTest {
        val id = workSinceNine()

        assertEquals(DeleteActivityResult.IN_USE, activities.delete(id))
        assertEquals(1, tracker.store.activities.size)
    }

    @Test
    fun `Activity deleted within the undo time`() = runTest {
        create("Work")
        val sport = create("Sport")
        tracker.select("Work", "09:00:00")

        assertEquals(DeleteActivityResult.DELETED, activities.delete(sport))

        assertEquals(listOf("Work 09:00-"), tracker.stored)
        assertNull(tracker.store.pending)
    }

    @Test
    fun `Selected activity deleted within the undo time`() = runTest {
        val sport = create("Sport")
        tracker.select("Sport", "09:00:00")

        assertEquals(DeleteActivityResult.IN_USE, activities.delete(sport))

        assertEquals(listOf("Sport 09:00-"), tracker.stored)
        assertNull(tracker.store.pending)
    }

    @Test
    fun `an activity is used once it runs, and recorded once it was stopped`() = runTest {
        val work = create("Work")
        assertEquals(ActivityUse.NONE, activities.useOf(work))

        tracker.select("Work", "09:00:00")
        assertEquals(ActivityUse.RUNNING, activities.useOf(work), "the start is pending")
        assertNotNull(tracker.store.pending)
        tracker.waitForUndo()
        assertEquals(ActivityUse.RUNNING, activities.useOf(work))

        tracker.select("Work", "10:00:00")
        assertEquals(ActivityUse.RECORDED, activities.useOf(work), "the stop is pending")
        tracker.waitForUndo()
        assertEquals(ActivityUse.RECORDED, activities.useOf(work))

        tracker.select("Work", "11:00:00")
        assertEquals(ActivityUse.RECORDED, activities.useOf(work), "running again")
    }

    @Test
    fun `an activity stopped within its first minute is not used`() = runTest {
        val work = create("Work")
        val lunch = create("Lunch")
        tracker.select("Work", "09:00:00")
        tracker.waitForUndo()
        tracker.select("Lunch", "09:00:30")
        assertEquals(ActivityUse.NONE, activities.useOf(work))
        assertEquals(ActivityUse.RUNNING, activities.useOf(lunch))
    }
}
