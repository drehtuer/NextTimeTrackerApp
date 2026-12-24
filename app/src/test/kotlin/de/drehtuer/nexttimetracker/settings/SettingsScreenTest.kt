package de.drehtuer.nexttimetracker.settings

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.domain.UndoTime
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.ui.TestScreen
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose)
    private val tracker get() = screen.tracker

    private fun show() = screen.show { services, send -> SettingsScreen(services, send) }

    private fun choose(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    @Test
    fun `it shows the default settings`() {
        show()
        screen.shows(
            "Settings",
            "Tracking",
            "Starting an activity stops the one that is running.",
            "Time to undo",
            "How long you can undo after you start, switch or stop an activity.",
        )
        compose.onNodeWithText("Several activities at a time").assertIsOff()
        compose.onNodeWithText("5 seconds").assertIsSelected()
        listOf("Off", "3 seconds", "10 seconds").forEach { compose.onNodeWithText(it).assertIsNotSelected() }
    }

    @Test
    fun `several activities can be tracked until it is turned off`() {
        screen.prepare { addActivities("Travel", "Reading") }
        show()
        choose("Several activities at a time")
        compose.onNodeWithText("Several activities at a time").assertIsOn()
        screen.shows("If you turn this off while several are running, only the one you started last keeps running.")
        screen.prepare {
            select("Travel", "08:00:00")
            waitForUndo()
            select("Reading", "08:30:00")
            at("09:00:00")
        }
        assertEquals(listOf("Travel 08:00-", "Reading 08:30-"), tracker.shown)

        choose("Several activities at a time")
        assertEquals(listOf("Travel 08:00-09:00", "Reading 08:30-"), tracker.stored)
    }

    @Test
    fun `every undo time can be chosen`() {
        show()
        for ((text, time) in listOf(
            "Off" to UndoTime.OFF,
            "3 seconds" to UndoTime.THREE_SECONDS,
            "10 seconds" to UndoTime.TEN_SECONDS,
            "5 seconds" to UndoTime.FIVE_SECONDS,
        )) {
            choose(text)
            compose.onNodeWithText(text).assertIsSelected()
            assertEquals(Settings(undoTime = time), tracker.store.settings)
        }
    }

    @Test
    fun `a selection can still be undone here, until the setting makes it count`() {
        screen.prepare {
            addActivities("Work")
            select("Work", "09:00:00")
        }
        show()
        screen.shows("Started Work", "Undo")
        choose("10 seconds")
        screen.shows("Undo")
        choose("Several activities at a time")
        screen.hides("Undo")
        assertEquals(listOf("Work 09:00-"), tracker.stored)
    }

    @Test
    fun `it leads back`() {
        show()
        screen.click("Back")
        compose.runOnIdle { screen.pressBack() }
        assertEquals<List<NavigationEvent>>(List(2) { NavigationEvent.Back() }, screen.sent)
    }
}
