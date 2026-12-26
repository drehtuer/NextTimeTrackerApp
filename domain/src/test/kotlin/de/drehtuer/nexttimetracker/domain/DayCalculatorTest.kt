package de.drehtuer.nexttimetracker.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

/** The scenarios of the `day-view` spec. */
class DayCalculatorTest {
    private val date = LocalDate.parse("2027-03-02")
    private val yesterday = date.minusDays(1)
    private val activities = listOf("Work", "Lunch", "Sleep", "Travel", "Reading")
        .mapIndexed { index, name -> Activity(index + 1L, name, "blue", "star") }

    private var nextId = 1L

    private fun parse(time: String) = minute(if ('T' in time) time else "${date}T$time")

    /** [from] and [to] such as "09:00" on [date], or with a date. Without [to] it is running. */
    private fun record(name: String, from: String, to: String? = null) =
        TimeRecord(nextId++, activities.single { it.name == name }.id, parse(from), to?.let(::parse), BERLIN)

    private fun snapshot(vararg records: TimeRecord, firstStart: Minute? = records.minOfOrNull { it.start }) =
        Snapshot(activities, records.toList(), firstStart, Settings(), null)

    private fun day(snapshot: Snapshot, now: String, date: LocalDate = this.date) =
        DayCalculator.day(snapshot, date, ClockReading(parse(now), BERLIN))

    /** The entries, such as "Work 09:00-12:00 180". Arrows mark that they continue on another day. */
    private fun Day.lines(zone: ZoneId = BERLIN) = entries.map { entry ->
        val from = entry.start.toInstant().atZone(zone).toLocalTime()
        val to = entry.end.toInstant().atZone(zone).toLocalTime()
        val times = "$from-$to ${entry.minutes}"
        when (entry) {
            is DayEntry.Untracked -> "Untracked $times"

            is DayEntry.Tracked -> listOfNotNull(
                "<".takeIf { entry.continuesFromPreviousDay },
                "${entry.activity.name} $times",
                "running".takeIf { entry.running },
                ">".takeIf { entry.continuesOnNextDay },
            ).joinToString(" ")
        }
    }

    @Test
    fun `Past day`() {
        val snapshot = snapshot(record("Lunch", "12:00", "12:30"), record("Work", "09:00", "12:00"))

        val lines = day(snapshot, "2027-03-05T10:00").lines()

        assertEquals(listOf("Work 09:00-12:00 180", "Lunch 12:00-12:30 30", "Untracked 12:30-00:00 690"), lines)
    }

    @Test
    fun `Running activity`() {
        assertEquals(listOf("Work 09:00-10:15 75 running"), day(snapshot(record("Work", "09:00")), "10:15").lines())
    }

    @Test
    fun `Selection that can still be undone`() {
        val at = LocalDateTime.parse("${date}T12:00:01").atZone(BERLIN).toInstant()
        val lunch = activities.single { it.name == "Lunch" }.id
        val pending = PendingSelection(lunch, SelectionAction.START, at, at.plusSeconds(5), BERLIN)

        val lines = day(snapshot(record("Work", "09:00")).copy(pending = pending), "12:00").lines()

        assertEquals(listOf("Work 09:00-12:00 180", "Lunch 12:00-12:00 0 running"), lines)
    }

    @Test
    fun `Midnight passes`() {
        val snapshot = snapshot(record("Work", "2027-03-01T23:00"))

        val before = day(snapshot, "2027-03-01T23:59", yesterday)
        val after = day(snapshot, "00:00", yesterday)
        val today = day(snapshot, "00:00")

        assertEquals(listOf("Work 23:00-23:59 59 running"), before.lines())
        assertEquals(listOf("Work 23:00-00:00 60 >"), after.lines())
        assertEquals(listOf("< Work 00:00-00:00 0 running"), today.lines())
    }

    @Test
    fun `Record over midnight`() {
        val snapshot = snapshot(record("Sleep", "2027-03-01T23:00", "07:00"))

        val first = day(snapshot, "07:00", yesterday)
        val second = day(snapshot, "07:00")

        assertEquals(listOf("Sleep 23:00-00:00 60 >"), first.lines())
        assertEquals(listOf("< Sleep 00:00-07:00 420"), second.lines())
        assertEquals(480, (second.entries.single() as DayEntry.Tracked).record.durationAt(parse("07:00")))
    }

    @Test
    fun `a record that ends at midnight does not continue`() {
        val snapshot = snapshot(record("Work", "2027-03-01T23:00", "00:00"))

        assertEquals(listOf("Work 23:00-00:00 60"), day(snapshot, "00:00", yesterday).lines())
        assertEquals(emptyList(), day(snapshot, "00:00").lines())
    }

    @Test
    fun `a record can last several days`() {
        val snapshot = snapshot(record("Travel", "2027-03-01T12:00", "2027-03-03T12:00"))

        assertEquals(listOf("< Travel 00:00-00:00 1440 >"), day(snapshot, "2027-03-05T10:00").lines())
    }

    @Test
    fun `Day with a clock change`() {
        val snapshot = snapshot(record("Work", "2027-01-01T09:00", "2027-01-01T10:00"))

        val back = day(snapshot, "2027-12-01T00:00", LocalDate.parse("2027-10-31"))
        val forward = day(snapshot, "2027-12-01T00:00", LocalDate.parse("2027-03-28"))

        assertEquals(25 * 60L, back.entries.sumOf { it.minutes })
        assertEquals(23 * 60L, forward.entries.sumOf { it.minutes })
    }

    @Test
    fun `a day starts later where the clocks skip midnight`() {
        // In Beirut, 28 March 2027 starts at 01:00.
        val beirut = ZoneId.of("Asia/Beirut")
        val date = LocalDate.parse("2027-03-28")
        val snapshot = snapshot(record("Work", "2027-01-01T09:00", "2027-01-01T10:00"))
        val now = ClockReading(minute("2027-06-01T00:00", beirut), beirut)

        val day = DayCalculator.day(snapshot, date, now)
        val dayBefore = DayCalculator.day(snapshot, date.minusDays(1), now)

        assertEquals(listOf("Untracked 01:00-00:00 1380"), day.lines(beirut))
        assertEquals(day.range.start, dayBefore.range.end)
        assertEquals(24 * 60L, dayBefore.entries.single().minutes)
    }

    @Test
    fun `Gap between records`() {
        val snapshot = snapshot(record("Work", "09:00", "12:00"), record("Work", "13:00", "17:00"))

        val lines = day(snapshot, "17:00").lines()

        assertEquals(listOf("Work 09:00-12:00 180", "Untracked 12:00-13:00 60", "Work 13:00-17:00 240"), lines)
    }

    @Test
    fun `Day without records`() {
        val snapshot = snapshot(firstStart = minute("2027-01-01T09:00"))

        assertEquals(listOf("Untracked 00:00-00:00 1440"), day(snapshot, "2027-03-05T10:00").lines())
    }

    @Test
    fun `Nothing running now`() {
        val lines = day(snapshot(record("Work", "09:00", "17:00")), "18:00").lines()

        assertEquals(listOf("Work 09:00-17:00 480", "Untracked 17:00-18:00 60"), lines)
    }

    @Test
    fun `Day of the first record`() {
        val lines = day(snapshot(record("Work", "14:00", "15:00")), "15:00").lines()

        assertEquals(listOf("Work 14:00-15:00 60"), lines)
    }

    @Test
    fun `Day before the first record`() {
        assertEquals(emptyList(), day(snapshot(record("Work", "14:00", "15:00")), "15:00", yesterday).lines())
    }

    @Test
    fun `without any record a day is empty`() {
        assertEquals(emptyList(), day(snapshot(), "15:00").lines())
    }

    @Test
    fun `Reading on the train`() {
        val snapshot = snapshot(record("Travel", "08:00", "09:00"), record("Reading", "08:30", "09:30"))

        assertEquals(listOf("Travel 08:00-09:00 60", "Reading 08:30-09:30 60"), day(snapshot, "09:30").lines())
    }

    @Test
    fun `a record within a longer one leaves no gap after it`() {
        val snapshot = snapshot(record("Travel", "08:00", "10:00"), record("Reading", "08:30", "09:00"))

        val lines = day(snapshot, "11:00").lines()

        assertEquals(listOf("Travel 08:00-10:00 120", "Reading 08:30-09:00 30", "Untracked 10:00-11:00 60"), lines)
    }

    @Test
    fun `records that start together are in the order of their selection`() {
        val travel = record("Travel", "2027-03-01T23:00")
        val sleep = record("Sleep", "2027-03-01T22:00")
        val pending = record("Work", "00:00").copy(id = NOT_STORED)
        val reading = record("Reading", "00:00")

        val names = day(snapshot(pending, reading, travel, sleep), "01:00").entries
            .map { (it as DayEntry.Tracked).activity.name }

        assertEquals(listOf("Sleep", "Travel", "Reading", "Work"), names)
    }

    @Test
    fun `after the clock was set back, a running activity lasts 0 minutes`() {
        val snapshot = snapshot(record("Work", "08:00", "09:00"), record("Lunch", "10:00"))

        val lines = day(snapshot, "09:50").lines()

        assertEquals(
            listOf("Work 08:00-09:00 60", "Untracked 09:00-09:50 50", "Lunch 10:00-10:00 0 running"),
            lines,
        )
    }

    @Test
    fun `a day depends on the current time zone`() {
        val record = record("Work", "00:30", "01:30")
        val now = ClockReading(parse("12:00"), LONDON)

        val day = DayCalculator.day(snapshot(record), yesterday, now)

        assertEquals("Work 23:30-00:00 30 >", day.lines(LONDON).single())
        assertTrue(day.range.end > DayCalculator.rangeOf(yesterday, BERLIN).end)
    }

    @Test
    fun `several days in a row are one stretch, with a clock change in between`() {
        val snapshot = snapshot(
            record("Sleep", "2027-03-26T23:00", "2027-03-27T07:00"),
            record("Work", "2027-03-28T09:00", "2027-03-28T17:00"),
            record("Travel", "2027-03-29T23:00", "2027-03-30T01:00"),
        )
        val range = DayCalculator.rangeOf(
            DateRange(LocalDate.parse("2027-03-27"), LocalDate.parse("2027-03-29")),
            BERLIN,
        )

        val entries = DayCalculator.entriesIn(range, snapshot, minute("2027-04-05T10:00"))

        assertEquals(71 * 60L, range.end - range.start)
        val totals = entries.totals()
        assertEquals(
            listOf("Work" to 480L, "Sleep" to 420L, "Travel" to 60L),
            totals.activities.map {
                it.activity.name to
                    it.minutes
            },
        )
        assertEquals(71 * 60L - 960, totals.untracked)
    }

    @Test
    fun `a record without its activity is left out`() {
        val snapshot = snapshot(record("Work", "09:00", "10:00")).copy(activities = emptyList())

        assertFalse(day(snapshot, "10:00").entries.any { it is DayEntry.Tracked })
    }
}
