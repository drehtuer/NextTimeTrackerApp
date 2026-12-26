package de.drehtuer.nexttimetracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme
import de.drehtuer.nexttimetracker.ui.TestScreen
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The way through the app. What each screen does is tested with that screen. */
@RunWith(RobolectricTestRunner::class)
class AppScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose, "13:10:00")
    private val tracker get() = screen.tracker

    private fun show() = screen.show { services, _ -> AppScreens(services) }

    private fun choose(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    /** Records of one minute each, from 12:10 on. */
    private fun manyRecords(count: Int) = screen.prepare {
        store.transaction {
            repeat(count) {
                val start = minute("2027-03-01T12:${10 + it}")
                val end = minute("2027-03-01T12:${11 + it}")
                insertRecord(TimeRecord(NOT_STORED, activities()[it % activities().size].id, start, end, BERLIN))
            }
        }
    }

    @Test
    fun `First start - from nothing to a running activity`() {
        show()
        screen.click("Create activity")
        screen.spoken("Name").performTextReplacement("Work")
        screen.click("Save")
        screen.shows("Nothing tracked yet")
        screen.click("Start")
        screen.click("Start Work")
        screen.click("Back")
        screen.shows("13:10 – now", "Started Work", "Switch")
        assertEquals(listOf("Work 13:10-"), tracker.shown)
    }

    @Test
    fun `all screens can be reached and left`() {
        screen.prepare { addActivities("Work") }
        show()
        screen.click("Activities")
        choose("Work")
        screen.shows("Edit activity")
        screen.click("Back")
        screen.click("New activity")
        screen.shows("New activity")
        screen.click("Back")
        screen.shows("Activities")
        screen.click("Back")

        screen.click("Settings")
        screen.shows("Time to undo")
        compose.runOnIdle { screen.pressBack() }

        screen.click("Start")
        screen.click("New activity")
        screen.click("Back")
        screen.shows("Track")
        screen.click("Back")

        screen.click("Add a record")
        screen.shows("New record")
        screen.click("Back")
        screen.shows("Today", "Nothing tracked yet")

        screen.click("Statistics")
        screen.shows("Nothing tracked yet", "Once you track something, you see here how your time changes.")
        screen.click("Back")
        screen.shows("Today", "Start")
    }

    @Test
    fun `From a past day - the statistics lead back to it, and start afresh the next time`() {
        screen.prepare { addActivities("Work") }
        manyRecords(2)
        show()
        screen.click("Previous day")
        choose("Totals")
        screen.click("Statistics")
        screen.shows("1 – 7 March", "Whole week")
        choose("Lines")
        choose("Month")
        screen.click("Hide Work")
        screen.shows("March", "Show all")
        screen.click("Back")
        screen.shows("Yesterday")
        screen.click("Statistics")
        compose.onNodeWithText("Bars").assertIsSelected()
        screen.shows("Whole week")
        screen.hides("Show all")
    }

    @Test
    fun `a chosen file is imported, and leads back to the settings`() {
        screen.documents.add("file", "Work,2027-03-01 09:00:00,2027-03-01 12:00:00")
        show()
        screen.click("Settings")
        compose.onNodeWithText("Import from SimpleTimeTracker").performScrollTo().performClick()
        compose.runOnIdle { screen.pickers.answer("file") }
        compose.waitForIdle()
        screen.click("Import")
        screen.click("Done")
        screen.shows("Settings", "Import from SimpleTimeTracker")
        screen.click("Back")
        screen.spoken("Work, 09:00 to 12:00, 3 h").assertExists()
    }

    @Test
    fun `Leave the preview - nothing is imported, also if the file is chosen again`() {
        screen.documents.add("file", "Work,2027-03-01 09:00:00,2027-03-01 12:00:00")
        show()
        screen.click("Settings")
        val waysBack = listOf({ screen.click("Back") }, { compose.runOnIdle { screen.pressBack() } })
        for (goBack in waysBack) {
            compose.onNodeWithText("Import from SimpleTimeTracker").performScrollTo().performClick()
            compose.runOnIdle { screen.pickers.answer("file") }
            compose.waitForIdle()
            screen.shows("Records to add", "New activities", "Work")
            goBack()
            screen.shows("Settings", "Import from SimpleTimeTracker")
            assertEquals(emptyList(), tracker.stored)
            assertEquals(emptyList(), tracker.store.activities)
        }
    }

    @Test
    fun `settings take effect on the next selection`() {
        screen.prepare { addActivities("Travel", "Reading") }
        show()
        screen.click("Settings")
        choose("Several activities at a time")
        choose("Off")
        screen.click("Back")
        screen.click("Start")
        screen.click("Start Travel")
        screen.hides("Undo")
        screen.click("Start Reading")
        screen.click("Back")
        screen.shows("Reading and 1 more", "Track")
        assertEquals(setOf("Travel 13:10-", "Reading 13:10-"), tracker.stored.toSet())
    }

    @Test
    fun `a record is added on the shown day`() {
        screen.prepare { addActivities("Sport") }
        show()
        screen.click("Previous day")
        screen.click("Add a record")
        screen.spoken("Start date: Sun, 28 February").assertExists()
    }

    @Test
    fun `untracked time is filled`() {
        screen.prepare { addActivities("Work", "Lunch") }
        manyRecords(1)
        show()
        screen.click("Untracked, 12:11 to now, 59 min. Add a record")
        screen.click("Activity: Choose")
        compose.onNode(hasText("Lunch") and hasAnyAncestor(isDialog())).performClick()
        compose.waitForIdle()
        screen.click("Save")
        screen.spoken("Lunch, 12:11 to 13:10, 59 min").assertExists()
    }

    @Test
    fun `a form that was closed starts afresh, but the day stays as it was`() {
        screen.prepare { addActivities("Work", "Lunch") }
        manyRecords(1)
        show()
        choose("Totals")
        repeat(2) {
            screen.click("Add a record")
            screen.spoken("Activity: Choose").assertExists()
            screen.click("Activity: Choose")
            compose.onNode(hasText("Lunch") and hasAnyAncestor(isDialog())).performClick()
            compose.waitForIdle()
            screen.click("Back")
            screen.confirm("Discard")
            compose.onNodeWithText("Totals").assertIsSelected()
        }
    }

    @Test
    fun `the day keeps its place in the list, and shows a new entry at the end`() {
        screen.prepare { addActivities("Work", "Lunch") }
        manyRecords(30)
        show()
        screen.shows("12:40 – now")
        screen.click("Lunch, 12:35 to 12:36, 1 min")
        screen.click("Back")
        screen.shows("12:35 – 12:36", "12:40 – now")

        screen.click("Start")
        screen.click("Start Work")
        screen.click("Back")
        screen.shows("13:10 – now")
    }

    @Test
    fun `it returns to the same place after the end of the process`() {
        screen.prepare { addActivities("Work") }
        val restoration = StateRestorationTester(compose)
        restoration.setContent { NextTimeTrackerTheme { AppScreens(screen.services) } }
        screen.click("Activities")
        choose("Work")
        screen.spoken("Name").performTextReplacement("Job")
        restoration.emulateSavedInstanceStateRestore()
        screen.shows("Edit activity", "Job")
        screen.click("Save")
        screen.shows("Activities", "Job")
    }

    @Test
    fun `the statistics stay as they were after the end of the process`() {
        screen.prepare { addActivities("Work") }
        manyRecords(2)
        val restoration = StateRestorationTester(compose)
        restoration.setContent { NextTimeTrackerTheme { AppScreens(screen.services) } }
        screen.click("Statistics")
        choose("Month")
        choose("Lines")
        screen.click("Hide Untracked")
        screen.startingWith("Mon, 1 March").performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Month").assertIsSelected()
        compose.onNodeWithText("Lines").assertIsSelected()
        screen.shows("Mon, 1 March", "Show all")
        screen.spoken("Show Untracked").assertIsDisplayed()
    }
}
