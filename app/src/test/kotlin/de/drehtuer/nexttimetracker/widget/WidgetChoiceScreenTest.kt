package de.drehtuer.nexttimetracker.widget

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme
import de.drehtuer.nexttimetracker.ui.TestScreen
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WidgetChoiceScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose)
    private val ends = mutableListOf<Any>()
    private val end = WidgetChoiceEnd(back = { ends += "back" }, save = { ends.add(it) }, openApp = { ends += "app" })

    private fun id(name: String) = screen.tracker.id(name)

    private fun show(vararg stored: String) {
        val ids = stored.map(::id).toSet()
        screen.show { services, _ -> WidgetChoiceScreen(services, ids, end) }
    }

    private fun row(name: String) = compose.onNodeWithText(name)

    private fun toggle(name: String) {
        row(name).performClick()
        compose.waitForIdle()
    }

    @Test
    fun `a new widget has no choice, and needs one`() {
        screen.prepare { addActivities("Work", "Lunch") }
        show()
        screen.shows("Choose activities")
        row("Work").assertIsOff()
        row("Lunch").assertIsOff()
        screen.spoken("Save").assertIsNotEnabled()
        toggle("Work")
        row("Work").assertIsOn()
        screen.spoken("Save").assertIsEnabled()
        toggle("Lunch")
        toggle("Work")
        screen.click("Save")
        assertEquals(listOf<Any>(setOf(id("Lunch"))), ends)
    }

    @Test
    fun `an existing choice can be changed, but not to nothing`() {
        screen.prepare { addActivities("Work", "Lunch", "Sport") }
        show("Work", "Lunch")
        row("Work").assertIsOn()
        row("Sport").assertIsOff()
        toggle("Work")
        toggle("Lunch")
        screen.spoken("Save").assertIsNotEnabled()
        toggle("Sport")
        screen.click("Save")
        assertEquals(listOf<Any>(setOf(id("Sport"))), ends)
    }

    @Test
    fun `back does not save`() {
        screen.prepare { addActivities("Work") }
        show()
        toggle("Work")
        screen.click("Back")
        compose.runOnIdle { screen.pressBack() }
        assertEquals(listOf<Any>("back", "back"), ends)
    }

    @Test
    fun `a chosen activity that is archived is kept, but does not count`() {
        screen.prepare {
            addActivities("Work", "Sport")
            screen.services.activities.archive(id("Sport"))
        }
        show("Sport")
        screen.hides("Sport")
        screen.spoken("Save").assertIsNotEnabled()
        toggle("Work")
        screen.click("Save")
        assertEquals(listOf<Any>(setOf(id("Work"), id("Sport"))), ends)
    }

    @Test
    fun `without an activity it leads to the app`() {
        screen.prepare {
            addActivities("Sport")
            screen.services.activities.archive(id("Sport"))
        }
        show("Sport")
        screen.shows("No activities to choose", "Create one in the app first, then add the widget again.")
        screen.spoken("Save").assertIsNotEnabled()
        screen.click("Open the app")
        assertEquals(listOf<Any>("app"), ends)
    }

    @Test
    fun `save stays visible above many activities`() {
        screen.prepare { addActivities(*Array(40) { "Activity %02d".format(it) }) }
        show()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Activity 39"))
        row("Activity 39").assertIsDisplayed()
        screen.spoken("Save").assertIsDisplayed()
    }

    @Test
    fun `the choice survives the end of the process`() {
        screen.prepare { addActivities("Work", "Lunch") }
        val restoration = StateRestorationTester(compose)
        val stored = setOf(id("Work"))
        restoration.setContent { NextTimeTrackerTheme { WidgetChoiceScreen(screen.services, stored, end) } }
        toggle("Work")
        toggle("Lunch")
        restoration.emulateSavedInstanceStateRestore()
        row("Work").assertIsOff()
        row("Lunch").assertIsOn()
    }
}
