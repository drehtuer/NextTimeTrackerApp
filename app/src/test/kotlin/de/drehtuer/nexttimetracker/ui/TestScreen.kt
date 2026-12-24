package de.drehtuer.nexttimetracker.ui

import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/** A screen on fake data. It is spoken to by what is on it, and keeps where it wanted to go in [sent]. */
class TestScreen(private val compose: ComposeContentTestRule, startTime: String = "09:00:00") {
    val tracker = TestTracker(startTime)
    val services = ScreenServices(tracker.store, tracker.clock, CoroutineScope(Dispatchers.Unconfined))
    private var back: OnBackPressedDispatcherOwner? = null
    val sent = mutableListOf<NavigationEvent>()

    fun prepare(block: suspend TestTracker.() -> Unit) = runBlocking { tracker.block() }

    fun show(content: @Composable (ScreenServices, (NavigationEvent) -> Unit) -> Unit) = compose.setContent {
        back = LocalOnBackPressedDispatcherOwner.current
        NextTimeTrackerTheme { content(services) { sent += it } }
    }

    /** The back gesture. To be called on the main thread. */
    fun pressBack() = checkNotNull(back).onBackPressedDispatcher.onBackPressed()

    /** Also finds a text that is read aloud differently. */
    fun text(text: String): SemanticsNodeInteraction = compose.onNodeWithText(text, useUnmergedTree = true)

    fun spoken(label: String): SemanticsNodeInteraction = compose.onNodeWithContentDescription(label)

    fun shows(vararg texts: String) = texts.forEach { text(it).assertIsDisplayed() }

    fun hides(vararg texts: String) =
        texts.forEach { compose.onAllNodesWithText(it, useUnmergedTree = true).assertCountEquals(0) }

    fun click(label: String) {
        spoken(label).performClick()
        compose.waitForIdle()
    }
}
