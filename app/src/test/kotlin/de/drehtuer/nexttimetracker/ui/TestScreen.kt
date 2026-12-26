package de.drehtuer.nexttimetracker.ui

import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.navigation.Navigation
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.START
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/** A screen on fake data. It is spoken to by what is on it, and keeps where it wanted to go in [sent]. */
class TestScreen(private val compose: ComposeContentTestRule, startTime: String = "09:00:00") {
    val tracker = TestTracker(startTime)
    val documents = FakeDocuments()
    val pickers = FakePickers()
    val services = ScreenServices(
        tracker.store,
        tracker.clock,
        documents,
        CoroutineScope(Dispatchers.Unconfined),
        background = Dispatchers.Unconfined,
    )
    private var back: OnBackPressedDispatcherOwner? = null
    val sent = mutableListOf<NavigationEvent>()

    fun prepare(block: suspend TestTracker.() -> Unit) = runBlocking { tracker.block() }

    fun show(content: @Composable (ScreenServices, (NavigationEvent) -> Unit) -> Unit) = compose.setContent {
        back = LocalOnBackPressedDispatcherOwner.current
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides pickers) {
            NextTimeTrackerTheme { content(services) { sent += it } }
        }
    }

    /** The back gesture. To be called on the main thread. */
    fun pressBack() = checkNotNull(back).onBackPressedDispatcher.onBackPressed()

    /**
     * Shows a form that is opened from today, and after it is left the text "closed". The dialogs of a form are part
     * of the navigation, so it has to be real here.
     */
    inline fun <reified T : Screen> showForm(
        form: T,
        crossinline content: @Composable (ScreenServices, T, (NavigationEvent) -> Unit) -> Unit,
    ) {
        val navigation = Navigation(START + form)
        show { services, send ->
            val current = navigation.current
            if (current is T) {
                content(services, current) { event ->
                    send(event)
                    navigation.send(event) {}
                }
            } else {
                Text("closed")
            }
        }
    }

    /** Also finds a text that is read aloud differently. */
    fun text(text: String): SemanticsNodeInteraction = compose.onNodeWithText(text, useUnmergedTree = true)

    fun spoken(label: String): SemanticsNodeInteraction = compose.onNodeWithContentDescription(label)

    /** For what is read aloud with a longer text, of which only the beginning matters. */
    fun startingWith(label: String): SemanticsNodeInteraction = compose.onNode(
        SemanticsMatcher("is read as '$label…'") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any {
                it.startsWith("$label.") ||
                    it.startsWith("$label,")
            } ==
                true
        },
    )

    fun shows(vararg texts: String) = texts.forEach { text(it).assertIsDisplayed() }

    fun hides(vararg texts: String) =
        texts.forEach { compose.onAllNodesWithText(it, useUnmergedTree = true).assertCountEquals(0) }

    fun click(label: String) {
        spoken(label).performClick()
        compose.waitForIdle()
    }

    /** Clicks a button of the open dialog. The screen behind it may have one with the same text. */
    fun confirm(label: String) {
        compose.onNode(hasContentDescription(label) and hasAnyAncestor(isDialog())).performClick()
        compose.waitForIdle()
    }
}
