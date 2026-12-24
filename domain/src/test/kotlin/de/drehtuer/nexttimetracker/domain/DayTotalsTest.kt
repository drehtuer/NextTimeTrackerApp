package de.drehtuer.nexttimetracker.domain

import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random
import kotlin.test.assertEquals
import org.junit.jupiter.api.Test

/** The scenarios of the `day-view` spec about totals. */
class DayTotalsTest {
    private val date = LocalDate.parse("2027-03-02")
    private val activities = listOf("Work", "lunch", "Travel", "Reading")
        .mapIndexed { index, name -> Activity(index + 1L, name, "blue", "star") }
    private var nextId = 1L

    private fun record(name: String, from: String, to: String? = null) = TimeRecord(
        id = nextId++,
        activityId = activities.single { it.name == name }.id,
        start = minute("${date}T$from"),
        end = to?.let { minute("${date}T$it") },
        zone = BERLIN,
    )

    private fun totals(now: String, vararg records: TimeRecord): DayTotals {
        val snapshot =
            Snapshot(
                activities,
                records.toList(),
                records.minOfOrNull {
                    it.start
                },
                Settings(severalActivities = true),
                null,
            )
        return DayCalculator.day(snapshot, date, ClockReading(minute("${date}T$now"), BERLIN)).totals()
    }

    private fun DayTotals.byName() = activities.map { it.activity.name to it.minutes }

    @Test
    fun `Activity tracked twice`() {
        val totals = totals("17:00", record("Work", "09:00", "12:00"), record("Work", "13:00", "17:00"))

        assertEquals(listOf("Work" to 420L), totals.byName())
        assertEquals(60, totals.untracked)
    }

    @Test
    fun `the longest total comes first, and equal ones are in the order of the names`() {
        val totals = totals(
            "15:00",
            record("Travel", "08:00", "09:00"),
            record("Work", "09:00", "12:00"),
            record("lunch", "12:00", "13:00"),
            record("Reading", "13:00"),
        )

        assertEquals(listOf("Work" to 180L, "Reading" to 120L, "lunch" to 60L, "Travel" to 60L), totals.byName())
        assertEquals(0, totals.untracked)
    }

    @Test
    fun `Reading on the train`() {
        val totals = totals("09:30", record("Travel", "08:00", "09:00"), record("Reading", "08:30", "09:30"))

        assertEquals(listOf("Reading" to 60L, "Travel" to 60L), totals.byName())
        assertEquals(0, totals.untracked)
    }

    @Test
    fun `an overlap of the same activity counts once`() {
        val totals = totals(
            "12:00",
            record("Work", "08:00", "10:00"),
            record("Work", "08:30", "09:00"),
            record("Work", "09:30", "11:00"),
        )

        assertEquals(listOf("Work" to 180L), totals.byName())
    }

    @Test
    fun `an empty day has no totals`() {
        assertEquals(DayTotals(emptyList(), 0), totals("12:00"))
    }

    @Test
    fun `One activity at a time - the totals add up to the length of the day`() {
        val random = Random(SEED)
        // Days with and without a clock change, in zones with whole and half hours.
        val dates = listOf("2027-03-28", "2027-10-31", "2027-06-15", "2027-04-04", "2027-10-03").map(LocalDate::parse)
        val zones = listOf("Europe/Berlin", "Australia/Lord_Howe", "Asia/Kolkata", "America/New_York").map(ZoneId::of)

        repeat(RUNS) {
            val date = dates.random(random)
            val zone = zones.random(random)
            val day = DayCalculator.rangeOf(date, zone)
            val snapshot = Snapshot(activities, randomRecords(random, day), Minute(0), Settings(), null)
            val now = ClockReading(Minute(day.end.value + random.nextLong(5_000)), zone)

            val totals = DayCalculator.day(snapshot, date, now).totals()

            assertEquals(day.end - day.start, totals.activities.sumOf { it.minutes } + totals.untracked, "run $it")
        }
    }

    /** Records without overlaps, some with gaps between them, from before the day until after it. */
    private fun randomRecords(random: Random, day: MinuteRange): List<TimeRecord> = buildList {
        var start = day.start.value - random.nextLong(600)
        while (start < day.end.value + 600) {
            val end = start + random.nextLong(1, 400)
            add(TimeRecord(size + 1L, activities.random(random).id, Minute(start), Minute(end), BERLIN))
            start = end + if (random.nextBoolean()) random.nextLong(200) else 0
        }
    }

    private companion object {
        const val SEED = 20_270_302
        const val RUNS = 2_000
    }
}
