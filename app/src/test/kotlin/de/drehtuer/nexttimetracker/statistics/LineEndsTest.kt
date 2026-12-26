package de.drehtuer.nexttimetracker.statistics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import java.time.LocalDate
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class LineEndsTest {
    @Test
    fun `symbols with enough room stay where they are`() {
        assertEquals(listOf(100f, 20f, 60f), spread(listOf(100f, 20f, 60f), size = 20f, height = 224f))
        assertEquals(emptyList(), spread(emptyList(), size = 20f, height = 224f))
    }

    @Test
    fun `those that would overlap move apart, in the same order`() {
        assertEquals(listOf(120f, 100f, 140f), spread(listOf(101f, 100f, 102f), size = 20f, height = 224f))
    }

    @Test
    fun `at the edges they move inwards`() {
        assertEquals(listOf(10f, 30f), spread(listOf(0f, 0f), size = 20f, height = 224f))
        assertEquals(listOf(194f, 214f), spread(listOf(224f, 224f), size = 20f, height = 224f))
    }

    @Test
    fun `any number that fits neither overlaps nor leaves the graph`() {
        val random = Random(1)
        repeat(500) {
            val wanted = List(random.nextInt(1, 14)) { random.nextFloat() * 240 }
            val sorted = spread(wanted, size = 18f, height = 240f).sorted()
            assertTrue(sorted.first() >= 8.99f && sorted.last() <= 231.01f, "$wanted: $sorted")
            assertTrue(sorted.zipWithNext().all { (one, next) -> next - one >= 17.99f }, "$wanted: $sorted")
        }
    }

    private val density = Density(2f)

    /** The week of 1 March 2027 with [lines] until [days] are over. All of it is untracked, as only places count. */
    private fun ends(days: Int, vararg lines: Long): List<LineEnd> {
        val steps = (0L..6L).map { day ->
            val minutes = lines.toList().takeIf { day < days }
            GraphStep(LocalDate.parse("2027-03-01").plusDays(day), minutes, false, false, "")
        }
        val graph = GraphModel(lines.map { null }, steps, showsLines = true, Scale(60, 4), emptyList())
        val frame = GraphFrame(left = 100f, top = 20f, width = 700f, height = 480f, steps = 7, graph.scale)
        return density.lineEnds(graph, frame)
    }

    @Test
    fun `a symbol is right after the last step with a time`() {
        val end = ends(3, 120).single()
        assertEquals(Offset(350f, 260f), end.from)
        assertEquals(Offset(404f, 260f), end.to)
        assertEquals(Offset(424f, 260f), end.centre)
        assertEquals(824f, ends(7, 120).single().centre.x)
    }

    @Test
    fun `symbols of the same height move apart, and the lines lead to them`() {
        val ends = ends(3, 120, 120)
        assertEquals(listOf(260f, 260f), ends.map { it.from.y })
        assertEquals(listOf(260f, 300f), ends.map { it.centre.y })
        assertEquals(ends.map { it.centre.y }, ends.map { it.to.y })
    }

    @Test
    fun `the symbols are smaller if there are many`() {
        assertEquals(
            40f,
            ends(
                3,
                *LongArray(10) {
                    0
                },
            ).map { it.centre.y }.sorted().zipWithNext { a, b -> b - a }.min(),
        )
        assertEquals(
            36f,
            ends(
                3,
                *LongArray(11) {
                    0
                },
            ).map { it.centre.y }.sorted().zipWithNext { a, b -> b - a }.min(),
        )
    }
}
