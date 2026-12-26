package de.drehtuer.nexttimetracker.statistics

import de.drehtuer.nexttimetracker.domain.CalendarUnit
import de.drehtuer.nexttimetracker.domain.DateRange
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.PeriodLength
import java.time.LocalDate
import kotlin.test.assertEquals
import org.junit.Test

/** The names in the `statistics` spec. Today is Wednesday, 3 March 2027. */
class PeriodTextsTest {
    private val today = LocalDate.parse("2027-03-03")

    private fun assertTexts(name: String, explanation: String, choice: PeriodChoice, today: LocalDate = this.today) =
        assertEquals(name to explanation, choice.name(today) to choice.explanation(today))

    private fun of(length: PeriodLength, date: String? = null) =
        PeriodChoice.Calendar(length, date?.let(LocalDate::parse))

    private fun days(first: String, last: String) = DateRange(LocalDate.parse(first), LocalDate.parse(last))

    private fun range(first: String, last: String) = PeriodChoice.Range(days(first, last))

    @Test
    fun `Names of weeks`() {
        assertTexts("1 – 7 March", "This week", of(PeriodLength.WEEK))
        assertTexts("22 – 28 February", "Last week", of(PeriodLength.WEEK, "2027-02-24"))
        assertTexts("5 – 11 January 2026", "Week 2", of(PeriodLength.WEEK, "2026-01-05"))
        assertTexts("28 Dec 2026 – 3 Jan 2027", "Week 53", of(PeriodLength.WEEK, "2027-01-01"))
        val later = LocalDate.parse("2027-06-01")
        assertTexts("29 Mar – 4 Apr", "Week 13", of(PeriodLength.WEEK, "2027-03-29"), later)
    }

    @Test
    fun `Names of months and years`() {
        assertTexts("March", "This month", of(PeriodLength.MONTH))
        assertTexts("February", "Last month", of(PeriodLength.MONTH, "2027-02-01"))
        assertTexts("December 2026", "31 days", of(PeriodLength.MONTH, "2026-12-01"))
        assertTexts("2027", "This year", of(PeriodLength.YEAR))
        assertTexts("2026", "Last year", of(PeriodLength.YEAR, "2026-12-01"))
        assertTexts("2024", "366 days", of(PeriodLength.YEAR, "2024-01-01"))
    }

    @Test
    fun `Names of ranges`() {
        assertTexts("1 – 3 March", "3 days", range("2027-03-01", "2027-03-03"))
        assertTexts("10 Feb – 3 Jun 2026", "114 days", range("2026-02-10", "2026-06-03"))
        assertTexts("20 Dec 2026 – 10 Jan 2027", "22 days", range("2026-12-20", "2027-01-10"))
        assertTexts("Thu, 14 January", "1 day", range("2027-01-14", "2027-01-14"))
        assertTexts("1 Jan 2020 – 31 Dec 2026", "2,557 days", range("2020-01-01", "2026-12-31"))
    }

    @Test
    fun `a range is not called like a month, even if it is one`() {
        assertTexts("1 – 28 February", "28 days", range("2027-02-01", "2027-02-28"))
    }

    @Test
    fun `Names of steps`() {
        fun assertStep(name: String, unit: CalendarUnit, first: String, last: String) =
            assertEquals(name, nameOf(days(first, last), unit, today))
        assertStep("Sat, 16 January", CalendarUnit.DAY, "2027-01-16", "2027-01-16")
        assertStep("8 – 14 February", CalendarUnit.WEEK, "2027-02-08", "2027-02-14")
        assertStep("10 – 15 February 2026", CalendarUnit.WEEK, "2026-02-10", "2026-02-15")
        assertStep("Sun, 7 February", CalendarUnit.WEEK, "2027-02-07", "2027-02-07")
        assertStep("January", CalendarUnit.MONTH, "2027-01-01", "2027-01-31")
        assertStep("10 – 28 February 2026", CalendarUnit.MONTH, "2026-02-10", "2026-02-28")
        assertStep("2026", CalendarUnit.YEAR, "2026-01-01", "2026-12-31")
        assertStep("10 Feb – 31 Dec 2026", CalendarUnit.YEAR, "2026-02-10", "2026-12-31")
    }

    @Test
    fun `words for spoken labels`() {
        assertEquals(listOf("week", "month", "year"), PeriodLength.entries.map { it.word })
        assertEquals(listOf("day", "week", "month", "year"), CalendarUnit.entries.map { it.word })
        assertEquals("month", of(PeriodLength.MONTH).word)
        assertEquals("range", range("2027-01-14", "2027-01-14").word)
    }
}
