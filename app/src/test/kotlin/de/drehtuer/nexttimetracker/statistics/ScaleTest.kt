package de.drehtuer.nexttimetracker.statistics

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class ScaleTest {
    private val hour = 60L
    private val day = 24 * hour

    @Test
    fun `without any time it ends at one minute`() {
        assertEquals(Scale(1, 1), scaleFor(0))
        assertEquals(1, scaleFor(0).end)
    }

    @Test
    fun `it ends at the first multiple that reaches the highest value`() {
        assertEquals(Scale(1, 1), scaleFor(1))
        assertEquals(Scale(3 * hour, 3), scaleFor(9 * hour))
        assertEquals(Scale(3 * hour, 4), scaleFor(9 * hour + 1))
        assertEquals(Scale(6 * hour, 4), scaleFor(day))
        assertEquals(Scale(10 * day, 4), scaleFor(31 * day))
    }

    @Test
    fun `the interval changes where the one before needs more than four lines`() {
        val intervals = listOf(1L, 5, 10, 15, 30) + listOf(1, 2, 3, 6, 12, 24).map { it * hour } +
            listOf(2, 5, 10, 20, 50, 100, 200, 500, 1000).map { it * day }
        for ((interval, next) in intervals.zipWithNext()) {
            assertEquals(Scale(interval, 4), scaleFor(4 * interval))
            assertEquals(next, scaleFor(4 * interval + 1).interval)
        }
    }

    @Test
    fun `it always reaches the highest value with one to four lines, and without a line to spare`() {
        for (highest in (0L..3000L) + (1..5000L).map { it * 997 }) {
            val scale = scaleFor(highest)
            assertTrue(scale.lines in 1..4, "$highest: $scale")
            assertTrue(scale.end >= highest, "$highest: $scale")
            assertTrue(scale.lines == 1 || scale.end - scale.interval < highest, "$highest: $scale")
        }
    }
}
