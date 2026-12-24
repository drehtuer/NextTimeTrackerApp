package de.drehtuer.nexttimetracker.ui

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import de.drehtuer.nexttimetracker.domain.ALWAYS
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UndoBarTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose)
    private var undone = 0

    private fun show(animated: Boolean) {
        lateinit var offer: UndoOffer
        screen.prepare {
            addActivities("Work")
            select("Work", "09:00:00")
            offer = checkNotNull(undoOffer(store.observe(ALWAYS).first()))
        }
        compose.setContent {
            NextTimeTrackerTheme { UndoBar(offer, screen.tracker.clock, { undone++ }, animated = animated) }
        }
    }

    @Test
    fun `it is read aloud when it appears, and undoes`() {
        show(animated = true)
        compose.onNodeWithText("Started Work")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        screen.click("Undo")
        assertEquals(1, undone)
    }

    @Test
    fun `it shows the time left`() {
        show(animated = true)
        compose.onAllNodesWithTag("time left").assertCountEquals(1)
    }

    @Test
    fun `it does not show the time left if animations are turned off`() {
        show(animated = false)
        compose.onAllNodesWithTag("time left").assertCountEquals(0)
    }
}
