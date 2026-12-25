package de.drehtuer.nexttimetracker.domain

import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

/** The scenarios of the `data-import` spec about what is added, changed and left out. */
class ImportPlanTest {
    private val now = at("20:00")

    private fun at(time: String) = minute("2027-03-01T$time")

    private fun activity(id: Long, name: String, colour: String = "blue", archived: Boolean = false) =
        Activity(id, name, colour, "star", archived)

    private fun tracked(activityId: Long, from: String, to: String?) =
        TimeRecord(100, activityId, at(from), to?.let(::at), BERLIN)

    private fun imported(activityId: Long, from: String, to: String, twice: Boolean = false) =
        ImportedRecord(activityId, at(from), at(to), twice)

    private fun data(
        activities: List<Activity>,
        records: List<ImportedRecord> = emptyList(),
        counts: ImportCounts = ImportCounts(),
    ) = ImportData(
        ImportFile(activities.map { ImportedActivity(it.id, it.name, null) }, records, counts, LONDON, false),
        activities,
    )

    /** Imports [records] of the file's activities 1 "Work" and 2 "Reading", which the app has as 11 and 12. */
    private fun plan(tracked: List<TimeRecord>, vararg records: ImportedRecord) = planImport(
        data(listOf(activity(1, "Work"), activity(2, "Reading")), records.toList()),
        listOf(activity(11, "Work"), activity(12, "Reading")),
        tracked,
        now,
    )

    private fun added(activityId: Long, from: String, to: String) =
        TimeRecord(NOT_STORED, activityId, at(from), at(to), LONDON)

    @Test
    fun `Activity exists`() {
        val plan = planImport(
            data(listOf(activity(1, " work", "red")), listOf(imported(1, "09:00", "12:00"))),
            listOf(activity(11, "Work", "green", archived = true)),
            emptyList(),
            now,
        )

        assertEquals(emptyList(), plan.newActivities)
        assertEquals(listOf(added(11, "09:00", "12:00")), plan.records)
        assertFalse(plan.isEmpty)
    }

    @Test
    fun `Activity without records`() {
        val plan = planImport(data(listOf(activity(1, " Garden "))), emptyList(), emptyList(), now)

        assertEquals(listOf(activity(-1, "Garden")), plan.newActivities)
        assertFalse(plan.isEmpty)
    }

    @Test
    fun `Archived activity`() {
        val file = data(listOf(activity(1, "Sport", archived = true)), listOf(imported(1, "09:00", "10:00")))

        val plan = planImport(file, emptyList(), emptyList(), now)

        assertEquals(listOf(activity(-1, "Sport", archived = true)), plan.newActivities)
        assertEquals(listOf(added(-1, "09:00", "10:00")), plan.records)
    }

    @Test
    fun `Same name twice in the file`() {
        val file = data(
            listOf(activity(1, "Sport", "green", archived = true), activity(2, "Garden"), activity(3, "sport")),
            listOf(imported(1, "09:00", "10:00"), imported(3, "11:00", "12:00"), imported(2, "10:00", "11:00")),
        )

        val plan = planImport(file, emptyList(), emptyList(), now)

        assertEquals(listOf(activity(-1, "Sport", "green"), activity(-2, "Garden")), plan.newActivities)
        assertEquals(listOf(-1L, -2L, -1L), plan.records.map { it.activityId })
    }

    @Test
    fun `Reserved name`() {
        val file = data(listOf(activity(1, " untracked ")), listOf(imported(1, "09:00", "10:00")))

        val plan = planImport(file, emptyList(), emptyList(), now)
        val again = planImport(file, listOf(activity(11, "Untracked (imported)")), emptyList(), now)

        assertEquals(listOf("Untracked (imported)"), plan.newActivities.map { it.name })
        assertEquals(emptyList(), again.newActivities)
        assertEquals(listOf(added(11, "09:00", "10:00")), again.records)
    }

    @Test
    fun `Partly tracked`() {
        val plan = plan(listOf(tracked(12, "12:00", "12:30")), imported(1, "09:00", "17:00"))

        assertEquals(listOf(added(11, "09:00", "12:00"), added(11, "12:30", "17:00")), plan.records)
        assertEquals(PlanCounts(shortened = 1), plan.counts)
    }

    @Test
    fun `start and end are cut off`() {
        val plan = plan(
            listOf(tracked(12, "16:00", "18:00"), tracked(11, "08:00", "10:00")),
            imported(1, "09:00", "17:00"),
        )

        assertEquals(listOf(added(11, "10:00", "16:00")), plan.records)
        assertEquals(PlanCounts(shortened = 1), plan.counts)
    }

    @Test
    fun `Completely tracked`() {
        val plan = plan(listOf(tracked(11, "09:00", "12:00")), imported(2, "10:00", "11:00"))

        assertTrue(plan.isEmpty)
        assertEquals(PlanCounts(covered = 1), plan.counts)
    }

    @Test
    fun `records next to tracked time stay as they are`() {
        val plan = plan(
            listOf(tracked(11, "08:00", "09:00"), tracked(11, "10:00", "11:00")),
            imported(1, "09:00", "10:00"),
        )

        assertEquals(listOf(added(11, "09:00", "10:00")), plan.records)
        assertEquals(PlanCounts(), plan.counts)
    }

    @Test
    fun `tracked records that overlap or follow each other leave no time between them`() {
        val plan = plan(
            listOf(tracked(11, "09:00", "12:00"), tracked(12, "10:00", "11:00"), tracked(12, "12:00", "13:00")),
            imported(1, "11:30", "14:00"),
        )

        assertEquals(listOf(added(11, "13:00", "14:00")), plan.records)
    }

    @Test
    fun `a tracked record without any time takes none`() {
        val plan = plan(listOf(tracked(11, "10:00", "09:30")), imported(1, "09:00", "11:00"))

        assertEquals(listOf(added(11, "09:00", "11:00")), plan.records)
        assertEquals(PlanCounts(), plan.counts)
    }

    @Test
    fun `a running activity counts as tracked from its start on`() {
        val plan = plan(
            listOf(tracked(11, "12:00", null)),
            imported(2, "11:00", "13:00"),
            imported(2, "14:00", "15:00"),
        )

        assertEquals(listOf(added(12, "11:00", "12:00")), plan.records)
        assertEquals(PlanCounts(shortened = 1, covered = 1), plan.counts)
    }

    @Test
    fun `Different activities`() {
        val plan = plan(emptyList(), imported(2, "08:30", "09:00"), imported(1, "08:00", "09:00"))

        assertEquals(listOf(added(11, "08:00", "09:00"), added(12, "08:30", "09:00")), plan.records)
        assertEquals(PlanCounts(), plan.counts)
    }

    @Test
    fun `different activities that overlap are cut by the same tracked time`() {
        val plan = plan(
            listOf(tracked(11, "10:00", "11:00")),
            imported(1, "08:00", "12:00"),
            imported(2, "09:00", "10:30"),
        )

        val expected = listOf(added(11, "08:00", "10:00"), added(11, "11:00", "12:00"), added(12, "09:00", "10:00"))
        assertEquals(expected, plan.records)
        assertEquals(PlanCounts(shortened = 2), plan.counts)
    }

    @Test
    fun `Same activity`() {
        val plan = plan(
            emptyList(),
            imported(1, "10:00", "12:00"),
            imported(1, "09:00", "11:00"),
            imported(1, "09:30", "10:00"),
        )

        assertEquals(listOf(added(11, "09:00", "12:00")), plan.records)
        assertEquals(PlanCounts(merged = 2), plan.counts)
    }

    @Test
    fun `One after the other`() {
        val plan = plan(emptyList(), imported(1, "09:00", "10:00"), imported(1, "10:00", "11:00"))

        assertEquals(listOf(added(11, "09:00", "10:00"), added(11, "10:00", "11:00")), plan.records)
        assertEquals(PlanCounts(), plan.counts)
    }

    @Test
    fun `End in the future`() {
        val plan = plan(emptyList(), imported(1, "19:00", "20:00"), imported(2, "19:00", "20:01"))

        assertEquals(listOf(added(11, "19:00", "20:00")), plan.records)
        assertEquals(PlanCounts(inFuture = 1), plan.counts)
    }

    @Test
    fun `times that occur twice and the counts of the file are taken over`() {
        val counts = ImportCounts(unreadable = 1, tooShort = 2, withComment = 3, withTags = 4)
        val file = data(listOf(activity(1, "Work")), listOf(imported(1, "09:00", "10:00", twice = true)), counts)

        val plan = planImport(file, emptyList(), emptyList(), now)

        assertEquals(PlanCounts(timeOccursTwice = 1), plan.counts)
        assertEquals(counts, plan.fileCounts)
    }

    /** Compares plans for random records with the minutes they have to take, counted one by one. */
    @Test
    fun `imported records take exactly the free time`() {
        val random = Random(SEED)
        repeat(ROUNDS) { round ->
            val before = List(random.nextInt(RECORDS)) { index ->
                val (start, end) = random.times()
                TimeRecord(1L + index, random.nextLong(1, 4), start, end.takeIf { random.nextInt(10) > 0 }, BERLIN)
            }
            val records = List(random.nextInt(RECORDS)) {
                val (start, end) = random.times()
                ImportedRecord(random.nextLong(1, 4), start, end)
            }
            // "A" and "B" exist, "C" is new.
            val file = data(listOf(activity(1, "A"), activity(2, "B"), activity(3, "C")), records)
            val existing = listOf(activity(1, "A"), activity(2, "B"), activity(3, "D"))
            val time = Minute(SPAN - 10)

            val plan = planImport(file, existing, before, time)

            val expected = records.filter { it.end <= time }.flatMap { record ->
                val target = if (record.activityId == 3L) -1L else record.activityId
                minutes(record.start, record.end)
                    .filter { minute -> before.none { minute >= it.start.value && it.isBefore(minute).not() } }
                    .map { target to it }
            }
            val actual = plan.records.flatMap { record ->
                minutes(record.start, record.end!!).map { record.activityId to it }
            }
            // As lists, a minute that two records of an activity share would be in there twice.
            val order = compareBy<Pair<Long, Long>>({ it.first }, { it.second })
            assertEquals(expected.distinct().sortedWith(order), actual.sortedWith(order), "round $round")

            assertTrue(plan.records.all { it.id == NOT_STORED }, "round $round")

            val again = planImport(file, existing + plan.newActivities, before + plan.records, time)
            assertTrue(again.isEmpty, "round $round")
        }
    }

    private fun TimeRecord.isBefore(minute: Long) = end.let { it != null && it.value <= minute }

    private fun minutes(start: Minute, end: Minute) = (start.value until end.value).toList()

    private fun Random.times(): Pair<Minute, Minute> {
        val start = nextLong(SPAN)
        return Minute(start) to Minute(start + nextLong(1, 20))
    }

    private companion object {
        const val SEED = 20270301
        const val ROUNDS = 1000
        const val RECORDS = 12
        const val SPAN = 100L
    }
}
