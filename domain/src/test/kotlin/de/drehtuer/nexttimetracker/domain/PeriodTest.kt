package de.drehtuer.nexttimetracker.domain

import de.drehtuer.nexttimetracker.domain.PeriodLength.MONTH
import de.drehtuer.nexttimetracker.domain.PeriodLength.WEEK
import de.drehtuer.nexttimetracker.domain.PeriodLength.YEAR
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

/** The scenarios of the `statistics` spec about choosing a period. */
class PeriodTest {
    /** A Wednesday. */
    private val today = date("2027-03-17")

    private fun date(text: String) = LocalDate.parse(text)

    private fun days(first: String, last: String) = DateRange(date(first), date(last))

    private fun range(first: String, last: String) = PeriodChoice.Range(days(first, last))

    private fun current(length: PeriodLength) = PeriodChoice.Calendar(length)

    private fun past(length: PeriodLength, date: String) = PeriodChoice.Calendar(length, date(date))

    @Test
    fun `a range of dates contains both ends and nothing else`() {
        val range = days("2027-03-01", "2027-03-03")

        assertTrue(date("2027-03-01") in range)
        assertTrue(date("2027-03-03") in range)
        assertFalse(date("2027-02-28") in range)
        assertFalse(date("2027-03-04") in range)
    }

    @Test
    fun `a range of dates cannot end before it begins`() {
        assertFailsWith<IllegalArgumentException> { days("2027-03-02", "2027-03-01") }
    }

    @Test
    fun `a unit of the calendar is found from its first, a middle and its last day`() {
        val units = mapOf(
            CalendarUnit.DAY to days("2027-03-17", "2027-03-17"),
            CalendarUnit.WEEK to days("2027-03-15", "2027-03-21"),
            CalendarUnit.MONTH to days("2027-03-01", "2027-03-31"),
            CalendarUnit.YEAR to days("2027-01-01", "2027-12-31"),
        )

        for ((unit, expected) in units) {
            for (date in listOf(expected.first, today, expected.last)) assertEquals(expected, unit.around(date))
        }
    }

    @Test
    fun `February of a leap year has 29 days`() {
        assertEquals(days("2028-02-01", "2028-02-29"), CalendarUnit.MONTH.around(date("2028-02-10")))
        assertEquals(days("2027-02-01", "2027-02-28"), CalendarUnit.MONTH.around(date("2027-02-10")))
    }

    @Test
    fun `Open the statistics`() {
        assertEquals(days("2027-03-01", "2027-03-07"), current(WEEK).days(date("2027-03-03")))
    }

    @Test
    fun `Range of dates`() {
        assertEquals(days("2027-02-10", "2027-03-03"), range("2027-02-10", "2027-03-03").days(today))
    }

    @Test
    fun `a date that is in the future, because the clock was set back, counts as today`() {
        assertEquals(days("2027-03-15", "2027-03-21"), past(WEEK, "2027-05-01").days(today))
    }

    @Test
    fun `Range in the future`() {
        assertNull(rangeChoice(date("2027-03-01"), date("2027-03-18"), today))
        assertNull(rangeChoice(date("2027-03-18"), date("2027-03-18"), today))
        assertEquals(range("2027-03-01", "2027-03-17"), rangeChoice(date("2027-03-01"), today, today))
    }

    @Test
    fun `Last day before the first`() {
        assertNull(rangeChoice(date("2027-02-10"), date("2027-02-09"), today))
        val oneDay = rangeChoice(date("2027-02-10"), date("2027-02-10"), today)
        assertEquals(range("2027-02-10", "2027-02-10"), oneDay)
    }

    @Test
    fun `the previous period, from the current one and from a past one`() {
        val expected = mapOf(
            current(WEEK) to days("2027-03-08", "2027-03-14"),
            current(MONTH) to days("2027-02-01", "2027-02-28"),
            current(YEAR) to days("2026-01-01", "2026-12-31"),
            past(WEEK, "2027-01-05") to days("2026-12-28", "2027-01-03"),
            past(MONTH, "2027-01-31") to days("2026-12-01", "2026-12-31"),
            past(YEAR, "2025-06-15") to days("2024-01-01", "2024-12-31"),
        )

        for ((choice, days) in expected) {
            assertEquals(days, assertNotNull(choice.previous(today)).days(today), "$choice")
        }
    }

    @Test
    fun `the next period of a past one`() {
        val expected = mapOf(
            past(WEEK, "2026-12-31") to days("2027-01-04", "2027-01-10"),
            past(MONTH, "2026-12-31") to days("2027-01-01", "2027-01-31"),
            past(YEAR, "2024-02-29") to days("2025-01-01", "2025-12-31"),
        )

        for ((choice, days) in expected) {
            assertEquals(days, assertNotNull(choice.next(today)).days(today), "$choice")
        }
    }

    @Test
    fun `Current period - there is no next one`() {
        for (length in PeriodLength.entries) assertNull(current(length).next(today))
    }

    @Test
    fun `on its first day, a period can already be reached`() {
        val monday = date("2027-03-15")

        assertEquals(current(WEEK), past(WEEK, "2027-03-14").next(monday))
        assertNull(past(WEEK, "2027-03-14").next(monday.minusDays(1)))
    }

    @Test
    fun `going back and forth leads to the current period, which follows midnight again`() {
        for (length in PeriodLength.entries) {
            assertEquals(current(length), current(length).previous(today)?.next(today))
        }
    }

    @Test
    fun `a past period holds its first day, however it was reached`() {
        val expected = mapOf(WEEK to "2027-03-08", MONTH to "2027-02-01", YEAR to "2026-01-01")

        for ((length, first) in expected) {
            val period = past(length, first)
            assertEquals(period, current(length).previous(today))
            assertEquals(period, assertNotNull(period.previous(today)).next(today))
            for (day in listOf(period.days(today).first, period.days(today).last)) {
                assertEquals(period, PeriodChoice.Calendar(length, day).withLength(length, today))
            }
        }
    }

    @Test
    fun `a range has no previous and no next one`() {
        assertNull(range("2027-02-01", "2027-02-28").previous(today))
        assertNull(range("2027-02-01", "2027-02-28").next(today))
    }

    @Test
    fun `From the current period to every length`() {
        val shown = PeriodLength.entries.map(::current) + range("2027-03-10", "2027-03-17")

        for (choice in shown) {
            for (length in PeriodLength.entries) assertEquals(current(length), choice.withLength(length, today))
        }
    }

    @Test
    fun `From a past period to every length`() {
        val january = days("2027-01-01", "2027-01-31")
        val expected = mapOf(
            past(WEEK, "2027-01-20") to
                listOf(days("2027-01-18", "2027-01-24"), january, days("2027-01-01", "2027-12-31")),
            past(MONTH, "2027-01-20") to
                listOf(days("2026-12-28", "2027-01-03"), january, days("2027-01-01", "2027-12-31")),
            past(YEAR, "2026-06-15") to
                listOf(
                    days("2025-12-29", "2026-01-04"),
                    days("2026-01-01", "2026-01-31"),
                    days("2026-01-01", "2026-12-31"),
                ),
            range("2027-01-20", "2027-02-10") to
                listOf(days("2027-01-18", "2027-01-24"), january, days("2027-01-01", "2027-12-31")),
        )

        for ((choice, days) in expected) {
            val changed = PeriodLength.entries.map { choice.withLength(it, today).days(today) }
            assertEquals(days, changed, "$choice")
        }
    }

    @Test
    fun `a past period that begins in the current one becomes the current one`() {
        assertEquals(current(MONTH), range("2027-03-02", "2027-03-05").withLength(MONTH, today))
        assertEquals(current(YEAR), past(MONTH, "2027-01-20").withLength(YEAR, today))
    }

    @Test
    fun `A new week begins`() {
        val sunday = date("2027-03-07")

        assertEquals(days("2027-03-01", "2027-03-07"), current(WEEK).days(sunday))
        assertEquals(days("2027-03-08", "2027-03-14"), current(WEEK).days(sunday.plusDays(1)))
    }

    @Test
    fun `Past period - it stays when midnight passes`() {
        val february = assertNotNull(current(MONTH).previous(date("2027-03-31")))

        assertEquals(days("2027-02-01", "2027-02-28"), february.days(date("2027-04-01")))
    }
}
