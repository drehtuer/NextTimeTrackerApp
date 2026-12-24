package de.drehtuer.nexttimetracker.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SpreadOrStackTest {
    @get:Rule
    val compose = createComposeRule()

    /** Two parts of at least 80 dp and 40 dp, 20 dp high, in a line of [width]. */
    private fun show(width: Dp, mainIsLast: Boolean) = compose.setContent {
        SpreadOrStack(Modifier.width(width), gap = 10.dp, gapBelow = 5.dp, mainIsLast = mainIsLast) {
            Box(Modifier.widthIn(min = 80.dp).height(20.dp).testTag("first"))
            Box(Modifier.widthIn(min = 40.dp).height(20.dp).testTag("last"))
        }
    }

    /** Left, top and width. */
    private fun place(tag: String): List<Int> = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot().let { bounds ->
        listOf(bounds.left, bounds.top, bounds.right - bounds.left).map { it.value.roundToInt() }
    }

    @Test
    fun `parts that fit share the free width`() {
        show(170.dp, mainIsLast = false)
        assertEquals(listOf(0, 0, 100), place("first"))
        assertEquals(listOf(110, 0, 60), place("last"))
    }

    @Test
    fun `the main part gets all of the free width`() {
        show(170.dp, mainIsLast = true)
        assertEquals(listOf(0, 0, 80), place("first"))
        assertEquals(listOf(90, 0, 80), place("last"))
    }

    @Test
    fun `parts that do not fit are stacked`() {
        show(120.dp, mainIsLast = false)
        assertEquals(listOf(0, 0, 120), place("first"))
        assertEquals(listOf(0, 25, 120), place("last"))
    }

    @Test
    fun `the main part is at the top of the stack`() {
        show(120.dp, mainIsLast = true)
        assertEquals(listOf(0, 25, 120), place("first"))
        assertEquals(listOf(0, 0, 120), place("last"))
    }
}
