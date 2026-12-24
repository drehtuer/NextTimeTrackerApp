package de.drehtuer.nexttimetracker.track

import androidx.compose.ui.test.junit4.v2.createComposeRule
import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.ui.TestScreen
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TrackScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose)
    private val tracker get() = screen.tracker

    private fun show(vararg activities: String) {
        screen.prepare { addActivities(*activities) }
        screen.show { services, send -> TrackScreen(services, send) }
    }

    @Test
    fun `selecting an activity starts it`() {
        show("Work", "Lunch")
        screen.click("Start Work")
        assertEquals(listOf("Work 09:00-"), tracker.shown)
        screen.shows("Running since 09:00 · 0 min", "Stop", "Started Work", "Undo")
        tracker.at("09:40:00")
        compose.waitForIdle()
        screen.shows("Running since 09:00 · 40 min")
    }

    @Test
    fun `selecting another activity switches to it`() {
        show("Work", "Lunch")
        screen.prepare {
            select("Work", "09:00:00")
            waitForUndo()
            at("12:00:00")
        }
        compose.waitForIdle()
        screen.click("Start Lunch")
        assertEquals(listOf("Work 09:00-12:00", "Lunch 12:00-"), tracker.shown)
        screen.shows("Switched to Lunch", "Running since 12:00 · 0 min")
    }

    @Test
    fun `selecting a running activity stops it`() {
        show("Work")
        screen.prepare {
            select("Work", "09:00:00")
            waitForUndo()
            at("12:00:00")
        }
        compose.waitForIdle()
        screen.click("Stop Work, running since 09:00")
        assertEquals(listOf("Work 09:00-12:00"), tracker.shown)
        screen.shows("Stopped Work")
        screen.spoken("Start Work").assertExists()
    }

    @Test
    fun `undo restores what was running before`() {
        show("Work", "Sport")
        screen.prepare {
            select("Work", "09:00:00")
            waitForUndo()
            at("12:00:00")
        }
        compose.waitForIdle()
        screen.click("Start Sport")
        screen.click("Undo")
        assertEquals(listOf("Work 09:00-"), tracker.shown)
        screen.hides("Undo", "Switched to Sport")
        screen.spoken("Stop Work, running since 09:00").assertExists()
    }

    @Test
    fun `undo is offered until its time is over`() {
        show("Work")
        screen.click("Start Work")
        screen.shows("Undo")
        screen.prepare { waitForUndo() }
        compose.waitForIdle()
        screen.hides("Undo")
        assertEquals(listOf("Work 09:00-"), tracker.stored)
    }

    @Test
    fun `several activities can run`() {
        show("Travel", "Reading")
        screen.prepare { settings(Settings(severalActivities = true)) }
        screen.click("Start Travel")
        screen.click("Start Reading")
        assertEquals(setOf("Travel 09:00-", "Reading 09:00-"), tracker.shown.toSet())
        screen.shows("Started Reading")
    }

    @Test
    fun `without an activity it offers to create one`() {
        show()
        screen.shows("No activities yet", "Create what you want to track, such as Work, Lunch or Sleep.")
        screen.hides("New")
        screen.click("Create activity")
        assertEquals<List<NavigationEvent>>(listOf(NavigationEvent.CreateActivity), screen.sent)
    }

    @Test
    fun `if all activities are archived it says so`() {
        show("Work")
        screen.prepare { screen.services.activities.archive(id("Work")) }
        compose.waitForIdle()
        screen.shows("All activities are archived", "Create a new one, or restore one under Activities.")
        screen.click("Create activity")
        assertEquals<List<NavigationEvent>>(listOf(NavigationEvent.CreateActivity), screen.sent)
    }

    @Test
    fun `it leads to a new activity and back`() {
        show("Work")
        screen.click("New activity")
        screen.click("Back")
        assertEquals(listOf(NavigationEvent.CreateActivity, NavigationEvent.Back()), screen.sent)
    }

    @Test
    fun `the back gesture goes back`() {
        show("Work")
        compose.runOnIdle { screen.pressBack() }
        assertEquals<List<NavigationEvent>>(listOf(NavigationEvent.Back()), screen.sent)
    }
}
