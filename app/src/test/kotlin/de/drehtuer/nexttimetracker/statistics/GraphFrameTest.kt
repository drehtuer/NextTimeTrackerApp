package de.drehtuer.nexttimetracker.statistics

import kotlin.test.assertEquals
import org.junit.Test

class GraphFrameTest {
    private fun frame(steps: Int) =
        GraphFrame(left = 40f, top = 10f, width = 240f, height = 200f, steps = steps, Scale(60, 2))

    @Test
    fun `it divides its width between the steps and its height by the scale`() {
        val frame = frame(6)
        assertEquals(listOf(280f, 210f, 40f), listOf(frame.right, frame.bottom, frame.stepWidth))
        assertEquals(listOf(40f, 80f, 280f), listOf(0, 1, 6).map(frame::leftOf))
        assertEquals(listOf(60f, 260f), listOf(0, 5).map(frame::centreOf))
        assertEquals(listOf(210f, 110f, 10f), listOf(0L, 60L, 120L).map(frame::yOf))
        assertEquals(50f, frame.heightOf(30))
    }

    @Test
    fun `bars are closer to each other from 13 steps on, and never too wide`() {
        assertEquals(0.68f * 20, frame(12).barWidth(32f), 0.01f)
        assertEquals(0.76f * 240 / 13, frame(13).barWidth(32f), 0.01f)
        assertEquals(32f, frame(1).barWidth(32f))
    }
}
