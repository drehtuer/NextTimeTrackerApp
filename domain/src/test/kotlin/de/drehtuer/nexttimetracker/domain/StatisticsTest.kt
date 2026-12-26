package de.drehtuer.nexttimetracker.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import org.junit.jupiter.api.Test

/** The scenarios of the `statistics` spec about times and totals. 1 March 2027 is a Monday. */
class StatisticsTest {
    private val activities = listOf("Work", "Sleep", "Travel", "Reading", "Sport")
        .mapIndexed { index, name -> Activity(index + 1L, name, "blue", "star") }
    private val week = PeriodChoice.Calendar(PeriodLength.WEEK, LocalDate.parse("2027-03-01"))
    private var nextId = 1L

    private fun id(name: String) = activities.single { it.name == name }.id

    private fun record(name: String, from: String, to: String? = null) =
        TimeRecord(nextId++, id(name), minute(from), to?.let(::minute), BERLIN)

    private fun snapshot(vararg records: TimeRecord, firstStart: Minute? = records.minOfOrNull { it.start }) =
        Snapshot(activities, records.toList(), firstStart, Settings(), null)

    private fun statistics(snapshot: Snapshot, now: String, choice: PeriodChoice = week) =
        statistics(snapshot, choice, ClockReading(minute(now), BERLIN))

    private fun range(first: String, last: String) =
        PeriodChoice.Range(DateRange(LocalDate.parse(first), LocalDate.parse(last)))

    private fun DayTotals.minutes() = activities.associate { it.activity.name to it.minutes }

    private fun Statistics.minutesOf(name: String) = steps.map { it.totals?.minutes()?.get(name) }

    @Test
    fun `Record over midnight`() {
        val snapshot = snapshot(record("Sleep", "2027-03-01T23:00", "2027-03-02T07:00"))

        val statistics = statistics(snapshot, "2027-03-20T10:00")

        assertEquals(listOf(60L, 420L, null, null, null, null, null), statistics.minutesOf("Sleep"))
        assertEquals(mapOf("Sleep" to 480L), statistics.totals.minutes())
    }

    @Test
    fun `Range begins in the middle of a week`() {
        val snapshot = snapshot(
            record("Work", "2027-03-02T09:00", "2027-03-02T10:00"),
            record("Work", "2027-03-03T09:00", "2027-03-03T12:00"),
        )

        val statistics = statistics(snapshot, "2027-06-01T10:00", range("2027-03-03", "2027-04-04"))

        assertEquals(180, statistics.steps.first().totals?.minutes()?.get("Work"))
        assertEquals(listOf(true, false, false, false, false), statistics.steps.map { it.incomplete })
        assertEquals(DateRange(LocalDate.parse("2027-03-03"), LocalDate.parse("2027-04-04")), statistics.days)
    }

    @Test
    fun `Today, and the rest of the week`() {
        val snapshot =
            snapshot(record("Work", "2027-03-01T09:00", "2027-03-01T10:00"), record("Work", "2027-03-03T08:00"))

        val statistics = statistics(snapshot, "2027-03-03T10:00", PeriodChoice.Calendar(PeriodLength.WEEK))

        assertEquals(120, statistics.steps[2].totals?.minutes()?.get("Work"))
        assertEquals(480, statistics.steps[2].totals?.untracked)
        assertEquals(listOf(false, false, true, true, true, true, true), statistics.steps.map { it.incomplete })
        assertEquals(listOf(true, true, true, false, false, false, false), statistics.steps.map { it.totals != null })
    }

    @Test
    fun `a day has its point from its first minute, and is complete with its last`() {
        val snapshot = snapshot(record("Work", "2027-03-01T09:00", "2027-03-01T10:00"))

        val before = statistics(snapshot, "2027-03-02T23:59").steps
        val after = statistics(snapshot, "2027-03-03T00:00").steps

        assertEquals(listOf(true, null), listOf(before[1].incomplete, before[2].totals))
        assertEquals(false, after[1].incomplete)
        assertEquals(DayTotals(emptyList(), 0), after[2].totals)
    }

    @Test
    fun `Week of the first record`() {
        val snapshot = snapshot(record("Work", "2027-03-03T14:00", "2027-03-03T15:00"))

        val statistics = statistics(snapshot, "2027-03-20T10:00")

        val untracked = statistics.steps.map { it.totals?.untracked }
        assertEquals(listOf(null, null, 540L, 1440L, 1440L, 1440L, 1440L), untracked)
        assertEquals(540L + 4 * 1440, statistics.totals.untracked)
    }

    @Test
    fun `a step that ends with the first record has no point`() {
        val snapshot = snapshot(record("Work", "2027-03-03T00:00", "2027-03-03T15:00"))

        val steps = statistics(snapshot, "2027-03-20T10:00").steps

        assertEquals(listOf(false, false, true), steps.take(3).map { it.totals != null })
    }

    @Test
    fun `Nothing tracked at all`() {
        val statistics = statistics(snapshot(), "2027-03-20T10:00")

        assertEquals(List(7) { null }, statistics.steps.map { it.totals })
        assertEquals(DayTotals(emptyList(), 0), statistics.totals)
    }

    @Test
    fun `Clock change`() {
        val snapshot = snapshot(record("Sleep", "2027-10-31T00:00", "2027-11-01T00:00"))

        val statistics = statistics(snapshot, "2027-12-01T10:00", range("2027-10-30", "2027-11-01"))

        assertEquals(listOf(null, 25 * 60L, null), statistics.minutesOf("Sleep"))
    }

    @Test
    fun `Overlapping activities each count in full`() {
        val snapshot = snapshot(
            record("Travel", "2027-03-01T08:00", "2027-03-01T09:00"),
            record("Reading", "2027-03-01T08:30", "2027-03-01T09:30"),
        )

        val monday = statistics(snapshot, "2027-03-01T09:30").steps.first().totals

        assertEquals(mapOf("Travel" to 60L, "Reading" to 60L), monday?.minutes())
        assertEquals(0, monday?.untracked)
    }

    @Test
    fun `Two weeks of work`() {
        val records = (listOf(1, 2, 3, 4, 5) + listOf(8, 9, 10, 11, 12)).map { "2027-03-%02d".format(it) }
            .map { record("Work", "${it}T09:00", "${it}T17:00") }

        val statistics =
            statistics(snapshot(*records.toTypedArray()), "2027-03-20T10:00", range("2027-03-01", "2027-03-14"))

        assertEquals(mapOf("Work" to 80 * 60L), statistics.totals.minutes())
    }

    @Test
    fun `the longest total of the period comes first, also if it is not the longest in a step`() {
        val snapshot = snapshot(
            record("Work", "2027-03-01T09:00", "2027-03-01T12:00"),
            record("Sport", "2027-03-01T12:00", "2027-03-01T14:00"),
            record("Sport", "2027-03-02T12:00", "2027-03-02T14:00"),
            record("Travel", "2027-03-02T15:00", "2027-03-02T18:00"),
        )

        val names = statistics(snapshot, "2027-03-20T10:00").totals.activities.map { it.activity.name }

        assertEquals(listOf("Sport", "Travel", "Work"), names)
    }

    @Test
    fun `Archived activity`() {
        val snapshot = snapshot(record("Work", "2027-03-01T09:00", "2027-03-01T12:00"))
        val archived = snapshot.copy(activities = activities.map { it.copy(archived = true) })

        assertEquals(mapOf("Work" to 180L), statistics(archived, "2027-03-20T10:00").totals.minutes())
    }

    @Test
    fun `Activity without time`() {
        val snapshot =
            snapshot(record("Work", "2027-03-01T09:00", "2027-03-01T10:00"), record("Sport", "2027-03-01T10:00"))

        assertEquals(mapOf("Work" to 60L), statistics(snapshot, "2027-03-01T10:00").totals.minutes())
        assertEquals(mapOf("Work" to 60L, "Sport" to 1L), statistics(snapshot, "2027-03-01T10:01").totals.minutes())
    }

    @Test
    fun `Undo - a selection counts as made until it is undone`() {
        val at = LocalDateTime.parse("2027-03-01T12:00:01").atZone(BERLIN).toInstant()
        val pending = PendingSelection(id("Reading"), SelectionAction.START, at, at.plusSeconds(5), BERLIN)
        val undone = snapshot(record("Work", "2027-03-01T09:00"))

        val made = statistics(undone.copy(pending = pending), "2027-03-01T12:01").totals.minutes()

        assertEquals(mapOf("Work" to 180L, "Reading" to 1L), made)
        assertEquals(mapOf("Work" to 181L), statistics(undone, "2027-03-01T12:01").totals.minutes())
    }

    @Test
    fun `Same times as the day view - every step is the sum of its days`() {
        val random = Random(SEED)
        // With a clock change in either direction, with none, and where midnight is skipped.
        val firsts = listOf("2027-03-22", "2027-10-25", "2027-06-10", "2027-03-20").map(LocalDate::parse)
        val zones = listOf("Europe/Berlin", "Australia/Lord_Howe", "Asia/Beirut", "America/New_York").map(ZoneId::of)

        repeat(RUNS) { run ->
            val zone = zones.random(random)
            val first = firsts.random(random)
            val days = DateRange(first, first.plusDays(random.nextLong(60)))
            val range = DayCalculator.rangeOf(days, zone)
            val records = randomRecords(random, range)
            val snapshot =
                Snapshot(activities, records, records.minOf { it.start }, Settings(severalActivities = true), null)
            // Sometimes the period is not over yet.
            val now = ClockReading(Minute(range.end.value + random.nextLong(-20_000, 5_000)), zone)
            val today = now.minute.toInstant().atZone(zone).toLocalDate()

            val statistics = statistics(snapshot, PeriodChoice.Range(days), now)

            for (step in statistics.steps.filter { it.totals != null }) {
                val inDays = generateSequence(step.days.first) { it.plusDays(1) }
                    .takeWhile { it <= step.days.last && it <= today }
                    .map { DayCalculator.day(snapshot, it, now).totals() }.toList()
                val totals = assertNotNull(step.totals)
                val sums = inDays.flatMap { it.activities }.groupBy({ it.activity.name }, { it.minutes })
                    .mapValues { it.value.sum() }.filterValues { it > 0 }
                assertEquals(sums, totals.minutes().filterValues { it > 0 }, "run $run, $step")
                assertEquals(inDays.sumOf { it.untracked }, totals.untracked, "run $run, $step")
            }
            assertEquals(
                statistics.steps.sumOf { step -> step.totals?.activities.orEmpty().sumOf { it.minutes } },
                statistics.totals.activities.sumOf { it.minutes },
            )
        }
    }

    /** Records with gaps and overlaps, also of the same activity, that end before [range] is over. */
    private fun randomRecords(random: Random, range: MinuteRange): List<TimeRecord> = buildList {
        var start = range.start.value - random.nextLong(2_000)
        do {
            val end = start + random.nextLong(1, 3_000)
            // Today has no records from the future, as the day view would show them and later days are not offered.
            add(TimeRecord(size + 1L, activities.random(random).id, Minute(start), Minute(end), BERLIN))
            start += random.nextLong(1, 4_000)
        } while (start < range.end.value - 24_000)
    }

    private companion object {
        const val SEED = 20_270_301
        const val RUNS = 500
    }
}
