package de.drehtuer.nexttimetracker.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

/** The scenarios of the `statistics` spec about the steps of the graph. */
class PeriodStepsTest {
    private val today = LocalDate.parse("2031-03-17")

    private fun range(first: String, last: String) =
        PeriodChoice.Range(DateRange(LocalDate.parse(first), LocalDate.parse(last)))

    private fun calendar(length: PeriodLength, date: String) = PeriodChoice.Calendar(length, LocalDate.parse(date))

    /** The number of steps, and the unit that a step from the middle has. */
    private fun PeriodChoice.division(): Pair<Int, CalendarUnit> {
        val steps = steps(today)
        val middle = steps[steps.size / 2].days
        return steps.size to CalendarUnit.entries.first { it.around(middle.first) == middle }
    }

    @Test
    fun `Week, month and year`() {
        assertEquals(7 to CalendarUnit.DAY, calendar(PeriodLength.WEEK, "2027-02-10").division())
        assertEquals(28 to CalendarUnit.DAY, calendar(PeriodLength.MONTH, "2027-02-10").division())
        assertEquals(29 to CalendarUnit.DAY, calendar(PeriodLength.MONTH, "2028-02-10").division())
        assertEquals(12 to CalendarUnit.MONTH, calendar(PeriodLength.YEAR, "2027-02-10").division())
    }

    @Test
    fun `what a period is divided into`() {
        assertEquals(CalendarUnit.DAY, calendar(PeriodLength.WEEK, "2027-03-03").step)
        assertEquals(CalendarUnit.DAY, calendar(PeriodLength.MONTH, "2027-03-03").step)
        assertEquals(CalendarUnit.MONTH, calendar(PeriodLength.YEAR, "2027-03-03").step)
        assertEquals(CalendarUnit.WEEK, range("2026-02-10", "2026-06-03").step)
    }

    @Test
    fun `Range of one day`() {
        assertEquals(1 to CalendarUnit.DAY, range("2027-02-10", "2027-02-10").division())
    }

    @Test
    fun `Range of 31 and 32 days`() {
        assertEquals(31 to CalendarUnit.DAY, range("2027-03-01", "2027-03-31").division())
        assertEquals(5 to CalendarUnit.WEEK, range("2027-03-01", "2027-04-01").division())
    }

    @Test
    fun `Range of 182 and 183 days`() {
        assertEquals(27 to CalendarUnit.WEEK, range("2027-01-01", "2027-07-01").division())
        assertEquals(7 to CalendarUnit.MONTH, range("2027-01-01", "2027-07-02").division())
    }

    @Test
    fun `Range of exactly 3 years, and of more`() {
        assertEquals(36 to CalendarUnit.MONTH, range("2027-01-01", "2029-12-31").division())
        assertEquals(4 to CalendarUnit.YEAR, range("2027-01-01", "2030-01-01").division())
    }

    @Test
    fun `Range begins in the middle of a week`() {
        val steps = range("2027-03-03", "2027-04-04").steps(today)

        val first = DateRange(LocalDate.parse("2027-03-03"), LocalDate.parse("2027-03-07"))
        assertEquals(PeriodStep(first, whole = false), steps.first())
        assertEquals(listOf(true, true, true, true), steps.drop(1).map { it.whole })
    }

    @Test
    fun `Range ends in the middle of a week`() {
        val steps = range("2027-03-01", "2027-04-02").steps(today)

        val last = DateRange(LocalDate.parse("2027-03-29"), LocalDate.parse("2027-04-02"))
        assertEquals(PeriodStep(last, whole = false), steps.last())
        assertTrue(steps.dropLast(1).all { it.whole })
    }

    @Test
    fun `Range within a single year of longer steps is cut at both ends`() {
        val steps = range("2027-06-15", "2030-06-15").steps(today)

        assertEquals(listOf(false, true, true, false), steps.map { it.whole })
        assertEquals(LocalDate.parse("2027-06-15"), steps.first().days.first)
        assertEquals(LocalDate.parse("2030-06-15"), steps.last().days.last)
    }

    @Test
    fun `the steps cover every day once, whatever the length of the range`() {
        val first = LocalDate.parse("2027-02-10")
        for (length in 0L..1_200L) {
            val days = DateRange(first, first.plusDays(length))

            val steps = PeriodChoice.Range(days).steps(today).map { it.days }

            assertEquals(days, DateRange(steps.first().first, steps.last().last))
            steps.zipWithNext { one, next -> assertEquals(1, ChronoUnit.DAYS.between(one.last, next.first)) }
            assertTrue(steps.size <= 37, "${steps.size} steps for $days")
        }
    }
}
