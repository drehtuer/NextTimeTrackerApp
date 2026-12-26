package de.drehtuer.nexttimetracker.statistics

import de.drehtuer.nexttimetracker.domain.DateRange
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.PeriodLength
import de.drehtuer.nexttimetracker.domain.steps
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class StepLabelsTest {
    private val today = LocalDate.parse("2030-06-01")

    private fun of(length: PeriodLength, date: String) = PeriodChoice.Calendar(length, LocalDate.parse(date))

    private fun range(first: String, last: String) =
        PeriodChoice.Range(DateRange(LocalDate.parse(first), LocalDate.parse(last)))

    private fun choices(choice: PeriodChoice) = labelChoices(choice, choice.steps(today).map { it.days })

    /** With letters that are 6 wide, about as many dp as in the app. */
    private fun labels(choice: PeriodChoice, width: Float = 340f, letter: Float = 6f): List<String> =
        placeLabels(choices(choice), width, 8f) { it.length * letter }.map { it.text }

    @Test
    fun `a week has all its days, with one letter if there is no room for more`() {
        val week = of(PeriodLength.WEEK, "2027-03-01")
        assertEquals(listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"), labels(week))
        assertEquals(listOf("M", "T", "W", "T", "F", "S", "S"), labels(week, letter = 14f))
    }

    @Test
    fun `Month`() {
        val month = of(PeriodLength.MONTH, "2027-01-01")
        assertEquals(listOf("1", "8", "15", "22", "29"), labels(month))
        assertEquals(listOf("1", "15", "29"), labels(month, letter = 35f))
        assertEquals(31, labels(month, width = 2000f).size)
    }

    @Test
    fun `a year has all its months, or every third one`() {
        val year = of(PeriodLength.YEAR, "2026-01-01")
        assertEquals(12, labels(year).size)
        assertEquals(listOf("Jan", "Apr", "Jul", "Oct"), labels(year, letter = 12f))
        assertEquals(listOf("Jan", "Jul"), labels(year, letter = 30f))
    }

    @Test
    fun `First week of a range - its label is the first day in the range`() {
        assertEquals("3 Mar", labels(range("2027-03-03", "2027-05-31")).first())
        assertEquals(
            listOf("10 Feb", "9 Mar", "6 Apr", "4 May", "1 Jun"),
            labels(range("2026-02-10", "2026-06-03")),
        )
    }

    @Test
    fun `days, months and years of a range`() {
        assertEquals(listOf("14 Jan"), labels(range("2027-01-14", "2027-01-14")))
        assertEquals(listOf("14 Jan", "15 Jan", "16 Jan"), labels(range("2027-01-14", "2027-01-16")))
        assertEquals(listOf("1 Jan", "8 Jan", "15 Jan", "22 Jan", "29 Jan"), labels(range("2027-01-01", "2027-01-31")))
        assertEquals("Jan 27", labels(range("2027-01-15", "2029-01-14")).first())
        assertEquals(listOf("2024", "2025", "2026", "2027", "2028"), labels(range("2024-05-01", "2028-05-01")))
    }

    @Test
    fun `if nothing fits, only the first step has a label`() {
        for (choice in listOf(of(PeriodLength.WEEK, "2027-03-01"), of(PeriodLength.YEAR, "2026-01-01"))) {
            assertEquals(1, labels(choice, letter = 200f).size)
        }
    }

    @Test
    fun `labels are centred below their steps, but never beyond the edges, and never too close`() {
        val lengths = listOf(
            of(PeriodLength.WEEK, "2027-03-01"),
            of(PeriodLength.MONTH, "2027-02-01"),
            of(PeriodLength.YEAR, "2026-01-01"),
            range("2026-02-10", "2026-06-03"),
            range("2027-01-15", "2029-12-14"),
            range("1995-01-01", "2029-12-31"),
        )
        for (choice in lengths) {
            for (letter in listOf(5f, 6f, 9f, 12f, 16f)) {
                val steps = choice.steps(today).size
                val placed = placeLabels(choices(choice), 340f, 8f) { it.length * letter }
                for (label in placed) {
                    val width = label.text.length * letter
                    assertTrue(label.left >= 0 && label.left + width <= 340f, "$choice: $label")
                    val centre = 340f * (label.step + 0.5f) / steps
                    val isAtEdge = label.left == 0f || label.left + width == 340f
                    assertTrue(isAtEdge || label.left + width / 2 in centre - 0.1f..centre + 0.1f, "$choice: $label")
                }
                for ((one, next) in placed.zipWithNext()) {
                    assertTrue(next.left - one.left - one.text.length * letter >= 8f, "$choice: $one, $next")
                }
            }
        }
    }
}
