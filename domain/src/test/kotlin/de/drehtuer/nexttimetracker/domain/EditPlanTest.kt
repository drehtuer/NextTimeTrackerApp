package de.drehtuer.nexttimetracker.domain

import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class EditPlanTest {
    private fun record(id: Long, activity: Long, from: Long, to: Long?) =
        TimeRecord(id, activity, Minute(from), to?.let(::Minute), LONDON)

    private fun plan(saved: TimeRecord, vararg others: TimeRecord, several: Boolean = false) =
        planSave(null, saved, others.toList(), several, NOW)

    @Test
    fun `records that only touch the saved one are left alone`() {
        val plan = plan(record(NOT_STORED, LUNCH, 100, 200), record(1, WORK, 0, 100), record(2, WORK, 200, 300))

        assertEquals(emptyList(), plan.effects)
        assertEquals(RecordChanges(insert = listOf(plan.saved)), plan.changes)
    }

    @Test
    fun `a record is shortened at its end or at its start`() {
        val before = record(1, WORK, 0, 150)
        val after = record(2, WORK, 150, 300)

        val plan = plan(record(NOT_STORED, LUNCH, 100, 200), after, before)

        assertEquals(
            listOf(
                RecordEffect(before, listOf(before.copy(end = Minute(100)))),
                RecordEffect(after, listOf(after.copy(start = Minute(200)))),
            ),
            plan.effects,
        )
        assertEquals(plan.effects.flatMap { it.after }, plan.changes.update)
    }

    @Test
    fun `a record is split, and its parts keep its time zone`() {
        val work = record(1, WORK, 0, 300)

        val plan = plan(record(NOT_STORED, LUNCH, 100, 200).copy(zone = BERLIN), work)

        val parts = listOf(record(NOT_STORED, WORK, 0, 100), record(1, WORK, 200, 300))
        assertEquals(listOf(RecordEffect(work, parts)), plan.effects)
        assertEquals(RecordChanges(insert = listOf(parts[0], plan.saved), update = listOf(parts[1])), plan.changes)
    }

    @Test
    fun `a covered record is removed`() {
        val same = record(1, WORK, 100, 200)
        val inside = record(2, WORK, 120, 130)

        val plan = plan(record(NOT_STORED, LUNCH, 100, 200), same, inside)

        assertEquals(listOf(same, inside), plan.changes.delete)
        assertTrue(plan.effects.all { it.after.isEmpty() })
    }

    @Test
    fun `a changed record does not affect itself`() {
        val before = record(1, WORK, 0, 100)
        val saved = before.copy(end = Minute(50))

        val plan = planSave(before, saved, listOf(before), severalActivities = false, NOW)

        assertEquals(EditPlan(before, saved, emptyList()), plan)
        assertEquals(RecordChanges(update = listOf(saved)), plan.changes)
    }

    @Test
    fun `with several activities only records of the same activity are replaced`() {
        val work = record(1, WORK, 0, 300)
        val lunch = record(2, LUNCH, 150, 250)

        val plan = plan(record(NOT_STORED, LUNCH, 100, 200), work, lunch, several = true)

        assertEquals(listOf(RecordEffect(lunch, listOf(lunch.copy(start = Minute(200))))), plan.effects)
    }

    @Test
    fun `with one activity at a time, records never overlap after saving`() {
        val random = Random(SEED)
        repeat(RUNS) { run ->
            val records = randomRecords(random)
            val before = records.randomOrNull(random).takeIf { random.nextBoolean() }
            val from = random.nextLong(900)
            val saved = record(before?.id ?: NOT_STORED, LUNCH, from, from + random.nextLong(1, 400))

            val plan = planSave(before, saved, records, severalActivities = false, NOW)
            val result = applied(records, plan)

            for ((earlier, later) in result.sortedBy { it.start }.zipWithNext()) {
                assertTrue(earlier.end!! <= later.start, "run $run: $earlier overlaps $later")
            }
            assertTrue(result.all { it.end!! > it.start }, "run $run has an empty record")
            assertTrue(result.any { it.start == saved.start && it.end == saved.end }, "run $run lost the saved record")
            // Outside of the saved record, only the time that the changed record had before is given up.
            for (minute in 0L..1_400L step 7) {
                val at = MinuteRange(Minute(minute), Minute(minute + 1))
                if (saved.touches(at) || before?.touches(at) == true) continue
                assertEquals(
                    records.find { it.touches(at) }?.activityId,
                    result.find { it.touches(at) }?.activityId,
                    "run $run changed minute $minute",
                )
            }
        }
    }

    private fun randomRecords(random: Random): List<TimeRecord> = buildList {
        var start = random.nextLong(100)
        repeat(random.nextInt(8)) {
            val end = start + random.nextLong(1, 200)
            add(record(it + 1L, WORK, start, end))
            start = end + if (random.nextBoolean()) random.nextLong(100) else 0
        }
    }

    /** What the store does with the changes of a plan. */
    private fun applied(records: List<TimeRecord>, plan: EditPlan): List<TimeRecord> {
        val updated = plan.changes.update.associateBy { it.id }
        return (records - plan.changes.delete.toSet()).map { updated[it.id] ?: it } + plan.changes.insert
    }

    private companion object {
        const val WORK = 1L
        const val LUNCH = 2L
        const val SEED = 42
        const val RUNS = 2_000
        val NOW = Minute(10_000)
    }
}
