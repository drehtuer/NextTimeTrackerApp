package de.drehtuer.nexttimetracker.activities

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTextReplacement
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.navigation.ActivityFormState
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.theme.ActivityColour
import de.drehtuer.nexttimetracker.theme.ActivityIcon
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme
import de.drehtuer.nexttimetracker.ui.TestScreen
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ActivityFormScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose)
    private val tracker get() = screen.tracker

    /** The form for [name], or for a new activity. */
    private fun show(name: String? = null, state: ActivityFormState = ActivityFormState.EDITING) =
        screen.showForm(Screen.ActivityForm(name?.let(tracker::id), state)) { services, form, send ->
            ActivityFormScreen(services, form, send)
        }

    private fun enterName(name: String) = screen.spoken("Name").performTextReplacement(name)

    @Test
    fun `a new activity is created with what was entered`() {
        show()
        screen.shows("New activity", "Colour", "Icon")
        screen.hides("Archive", "Delete")
        screen.spoken("blue").assertIsSelected()
        screen.spoken("label").assertIsSelected()

        enterName("Sport")
        screen.click("green")
        screen.click("cycling")
        screen.click("Save")

        val sport = Activity(tracker.id("Sport"), "Sport", "green", "cycling")
        assertEquals(listOf(sport), tracker.store.activities)
        screen.shows("closed")
    }

    @Test
    fun `an activity is changed, also while it runs`() {
        screen.prepare {
            addActivities("Sport")
            select("Sport", "09:00:00")
        }
        show("Sport")
        screen.shows("Edit activity")
        enterName("Running")
        screen.click("Save")
        assertEquals(listOf("Running 09:00-"), tracker.shown)
        screen.shows("closed")
    }

    @Test
    fun `every rejected name is explained, until it is changed`() {
        screen.prepare {
            addActivities("Work", "Garden")
            screen.services.activities.archive(id("Garden"))
        }
        show()
        for ((name, text) in listOf(
            "  " to "Enter a name.",
            " work" to "There is already an activity with this name.",
            "Garden" to "An archived activity has this name. You can restore it under Activities.",
            "untracked" to "“Untracked” is used for time without an activity. Choose another name.",
        )) {
            enterName(name)
            screen.hides(text)
            screen.click("Save")
            screen.shows(text)
        }
        enterName("Sport")
        screen.hides("“Untracked” is used for time without an activity. Choose another name.")
        assertEquals(2, tracker.store.activities.size)
    }

    @Test
    fun `going back drops the changes without a question`() {
        screen.prepare { addActivities("Work") }
        show("Work")
        screen.click("pink")
        screen.click("Back")
        screen.shows("closed")
        assertEquals("blue", tracker.store.activities.single().colour)
    }

    @Test
    fun `an unused activity is deleted after a question`() {
        screen.prepare { addActivities("Sport") }
        show("Sport")
        screen.click("Delete")
        screen.shows("Delete Sport?", "It has no records. This cannot be undone.")
        screen.click("Cancel")
        screen.hides("Delete Sport?")
        assertEquals(1, tracker.store.activities.size)

        screen.click("Delete")
        screen.confirm("Delete")
        assertEquals(emptyList(), tracker.store.activities)
        screen.shows("closed")
        assertEquals(NavigationEvent.Deleted, screen.sent.last())
    }

    @Test
    fun `an activity that was started in the meantime is not deleted`() {
        screen.prepare { addActivities("Sport") }
        show("Sport", ActivityFormState.CONFIRM_DELETE)
        screen.prepare { select("Sport", "09:00:00") }
        screen.confirm("Delete")
        screen.shows("Sport was not deleted, because it is in use now. You can archive it instead.", "Archive")
        screen.hides("Delete", "Delete Sport?")
        assertEquals(listOf("Sport 09:00-"), tracker.stored)
    }

    @Test
    fun `an activity with records can only be archived`() {
        screen.prepare {
            addActivities("Work")
            select("Work", "09:00:00")
            waitForUndo()
            select("Work", "10:00:00")
        }
        show("Work")
        screen.shows("Work has records, so it can be archived but not deleted.")
        screen.hides("Delete")
        screen.click("Archive")
        assertEquals(true, tracker.store.activities.single().archived)
        assertEquals(listOf("Work 09:00-10:00"), tracker.stored)
        screen.shows("closed")
    }

    @Test
    fun `an archived activity can be restored`() {
        screen.prepare {
            addActivities("Garden")
            screen.services.activities.archive(id("Garden"))
        }
        show("Garden")
        screen.shows("Garden is archived.", "Delete")
        screen.hides("Archive")
        screen.click("Restore")
        assertEquals(false, tracker.store.activities.single().archived)
        screen.shows("closed")
    }

    @Test
    fun `an activity that is gone cannot be changed`() {
        screen.prepare { addActivities("Work") }
        show("Work")
        screen.prepare { screen.services.activities.delete(id("Work")) }
        compose.waitForIdle()
        screen.shows("This activity is gone", "It was deleted in the meantime.")
        compose.runOnIdle { screen.pressBack() }
        screen.shows("closed")
    }

    @Test
    fun `a selection can still be undone here`() {
        screen.prepare {
            addActivities("Work")
            select("Work", "09:00:00")
        }
        show("Work")
        screen.shows("Work is running, so it can be archived but not deleted.")
        screen.click("Undo")
        assertEquals(emptyList(), tracker.shown)
        screen.hides("Undo")
        screen.shows("Delete")
    }

    @Test
    fun `what was entered survives the end of the process`() {
        screen.prepare { addActivities("Work") }
        val form = Screen.ActivityForm(tracker.id("Work"))
        val restoration = StateRestorationTester(compose)
        restoration.setContent { NextTimeTrackerTheme { ActivityFormScreen(screen.services, form) {} } }
        enterName(" ")
        screen.click("violet")
        screen.click("Save")
        restoration.emulateSavedInstanceStateRestore()
        screen.spoken("violet").assertIsSelected()
        screen.shows("Enter a name.")
        enterName("Job")
        screen.spoken("Name").assertTextContains("Job")
    }

    @Test
    fun `all colours and icons are offered`() {
        show()
        ActivityColour.entries.forEach { screen.spoken(it.key).assertExists() }
        ActivityIcon.entries.forEach { screen.spoken(it.key).assertExists() }
    }
}
