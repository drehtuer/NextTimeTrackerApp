package de.drehtuer.nexttimetracker.activities

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.ui.TestScreen
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ActivityListScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose)

    private fun show(vararg activities: String) {
        screen.prepare { addActivities(*activities) }
        screen.show { services, send -> ActivityListScreen(services, send) }
    }

    @Test
    fun `archived activities come last`() {
        show("work", "Garden", "Reading")
        screen.hides("Archived")
        screen.prepare { screen.services.activities.archive(id("Garden")) }
        compose.waitForIdle()
        val expected = listOf("Reading", "work", "Archived", "Garden")
        assertEquals(expected, expected.sortedBy { screen.text(it).getUnclippedBoundsInRoot().top.value })
    }

    @Test
    fun `it opens and creates activities, and leads back`() {
        show("Work")
        screen.text("Work").performClick()
        screen.click("New activity")
        screen.click("Back")
        val work = screen.tracker.id("Work")
        assertEquals(
            listOf(NavigationEvent.OpenActivity(work), NavigationEvent.CreateActivity, NavigationEvent.Back()),
            screen.sent,
        )
    }

    @Test
    fun `without an activity it offers to create one`() {
        show()
        screen.shows("No activities yet")
        screen.hides("New")
        screen.click("Create activity")
        assertEquals<List<NavigationEvent>>(listOf(NavigationEvent.CreateActivity), screen.sent)
    }

    @Test
    fun `a selection can still be undone here`() {
        show("Work")
        screen.prepare { select("Work", "09:00:00") }
        compose.waitForIdle()
        screen.shows("Started Work")
        screen.click("Undo")
        assertEquals(emptyList(), screen.tracker.shown)
        screen.hides("Started Work")
    }
}
