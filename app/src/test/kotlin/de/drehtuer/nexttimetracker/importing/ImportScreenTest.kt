package de.drehtuer.nexttimetracker.importing

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.TrackerStore
import de.drehtuer.nexttimetracker.domain.TrackerTransaction
import de.drehtuer.nexttimetracker.domain.minute
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme
import de.drehtuer.nexttimetracker.ui.ScreenServices
import de.drehtuer.nexttimetracker.ui.TestScreen
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val HEADER = "activity name,time started,time ended,comment,categories,record tags\n"
private const val CHANGED = "Your records have changed in the meantime. Importing now does this:"

@RunWith(RobolectricTestRunner::class)
class ImportScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose, "20:00:00")
    private val tracker get() = screen.tracker

    private fun show(file: String? = null, services: ScreenServices = screen.services) {
        file?.let { screen.documents.add("file", HEADER + it) }
        screen.show { _, send -> ImportScreen(services, Screen.Import("file"), send) }
        compose.waitForIdle()
    }

    /** The text and its number are read as one. */
    private fun showsNumber(text: String, number: Int) =
        compose.onNode(hasText(text) and hasText("$number")).assertExists()

    private fun trackLunch(from: String, to: String) = screen.prepare {
        store.transaction {
            val (start, end) = listOf(from, to).map { minute("2027-03-01T$it") }
            insertRecord(TimeRecord(NOT_STORED, id("Lunch"), start, end, BERLIN))
        }
    }

    /** A store that fails after everything was written, or waits for [gate] before that. */
    private fun servicesWith(fails: Boolean = false, gate: CompletableDeferred<Unit>? = null): ScreenServices {
        val store = object : TrackerStore by tracker.store {
            override suspend fun <T> transaction(block: suspend TrackerTransaction.() -> T): T =
                tracker.store.transaction {
                    val before = activities()
                    val result = block()
                    if (activities() != before) {
                        gate?.await()
                        check(!fails) { "no space left" }
                    }
                    result
                }
        }
        return ScreenServices(store, tracker.clock, screen.documents, CoroutineScope(Dispatchers.Unconfined))
    }

    @Test
    fun `Preview - it says what would be added, and nothing is written`() {
        screen.prepare { addActivities("work") }
        show(
            """
            Work,2025-03-01 09:00:00,2025-03-01 12:00:00
            Garden,2027-02-05 18:00:00,2027-02-05 19:00:00
            """.trimIndent(),
        )
        compose.onNode(hasText("Import") and isHeading()).assertIsDisplayed()
        screen.shows("From 1 March 2025 to 5 February 2027", "New activities", "Garden")
        screen.shows("Times are read as local times in Europe/Berlin.", NEVER_IMPORTED)
        showsNumber("Records to add", 2)
        screen.hides("Work", "Not imported as they are", CHANGED)
        assertEquals(emptyList(), tracker.stored)
    }

    @Test
    fun `Preview - it says what is not imported as it is`() {
        screen.prepare { addActivities("Lunch", "Work") }
        trackLunch("12:00", "12:30")
        show(
            """
            Work,2027-03-01T09:00:00+01:00,2027-03-01T17:00:00+01:00,a comment,,a tag
            Work,damaged,2027-03-01T17:00:00+01:00
            """.trimIndent(),
        )
        showsNumber("Records to add", 2)
        screen.shows("Not imported as they are")
        showsNumber("Shortened, time partly tracked already", 1)
        showsNumber("Cannot be read", 1)
        showsNumber("Comment is not imported", 1)
        showsNumber("Tags are not imported", 1)
        screen.hides("New activities", "Times are read as local times in Europe/Berlin.")
    }

    @Test
    fun `Many new activities - the list scrolls and Import stays`() {
        show((10..59).joinToString("\n") { "Activity $it,2027-03-01 09:00:00,2027-03-01 12:00:00" })
        screen.text("Activity 59").assertIsNotDisplayed()
        screen.spoken("Import").assertIsDisplayed()
        screen.text("Activity 59").performScrollTo().assertIsDisplayed()
        screen.spoken("Import").assertIsDisplayed()
    }

    @Test
    fun `Import succeeds`() {
        show("Work,2027-03-01 09:00:00,2027-03-01 12:00:00")
        screen.click("Import")
        screen.shows("Import finished")
        showsNumber("Records added", 1)
        showsNumber("Activities added", 1)
        assertEquals(listOf("Work 09:00-12:00"), tracker.stored)
        screen.click("Done")
        assertEquals<List<NavigationEvent>>(listOf(NavigationEvent.Back()), screen.sent)
    }

    @Test
    fun `Nothing to add`() {
        screen.prepare { addActivities("Lunch", "Work") }
        trackLunch("12:00", "12:30")
        show("Work,2027-03-01 12:00:00,2027-03-01 12:10:00")
        screen.shows("Nothing to import", "Everything in this file is already in the app, or cannot be imported.")
        showsNumber("Left out, time tracked already", 1)
        screen.hides(CHANGED, "Records to add")
        compose.onAllNodes(hasText("Done")).assertCountEquals(0)
        goesBack()
    }

    @Test
    fun `Selection undone after the preview`() {
        screen.prepare {
            addActivities("Lunch", "Work")
            select("Lunch", "19:59:58")
            at("20:00:01")
        }
        show("Work,2027-03-01 19:00:00,2027-03-01 20:00:00")
        showsNumber("Shortened, time partly tracked already", 1)
        screen.click("Undo")
        screen.click("Import")
        screen.shows(CHANGED)
        screen.hides("Shortened, time partly tracked already")
        assertEquals(emptyList(), tracker.stored)
        screen.click("Import")
        screen.shows("Import finished")
        assertEquals(listOf("Work 19:00-20:00"), tracker.stored)
    }

    @Test
    fun `everything was tracked since the preview`() {
        screen.prepare { addActivities("Lunch", "Work") }
        show("Work,2027-03-01 09:00:00,2027-03-01 12:00:00")
        trackLunch("08:00", "13:00")
        screen.click("Import")
        screen.shows(CHANGED, "Nothing to import")
        assertEquals(listOf("Lunch 08:00-13:00"), tracker.stored)
    }

    @Test
    fun `File is gone`() {
        show()
        screen.shows("The file could not be read", "Choose it again in the settings.")
        goesBack()
    }

    @Test
    fun `Another kind of file`() {
        screen.documents.add("file", "milk, bread")
        show()
        screen.shows("This file cannot be imported", "Choose a backup or CSV file from SimpleTimeTracker.")
        goesBack()
    }

    @Test
    fun `an import that fails changes nothing`() {
        show("Work,2027-03-01 09:00:00,2027-03-01 12:00:00", servicesWith(fails = true))
        screen.click("Import")
        screen.shows("The import failed.", "Nothing was changed.")
        assertEquals(emptyList(), tracker.store.activities)
    }

    @Test
    fun `File is being read - progress is shown after half a second`() {
        val gate = CompletableDeferred<Unit>()
        screen.documents.gate = gate
        compose.mainClock.autoAdvance = false
        show("Work,2027-03-01 09:00:00,2027-03-01 12:00:00")
        waitsWith("Reading the file")
        gate.complete(Unit)
        compose.mainClock.advanceTimeBy(100)
        screen.shows("Records to add")
        screen.hides("Reading the file")
    }

    @Test
    fun `leaving does not interrupt an import`() {
        val gate = CompletableDeferred<Unit>()
        compose.mainClock.autoAdvance = false
        show("Work,2027-03-01 09:00:00,2027-03-01 12:00:00", servicesWith(gate = gate))
        compose.mainClock.advanceTimeBy(100)
        screen.click("Import")
        waitsWith("Importing")
        compose.runOnIdle { screen.pressBack() }
        assertEquals<List<NavigationEvent>>(listOf(NavigationEvent.Back()), screen.sent)
        gate.complete(Unit)
        assertEquals(listOf("Work 09:00-12:00"), tracker.stored)
    }

    /** With the button on the screen, and not the arrow in the title bar. */
    private fun goesBack() {
        compose.onAllNodes(hasContentDescription("Back")).assertCountEquals(2)[1].performClick()
        assertEquals<List<NavigationEvent>>(listOf(NavigationEvent.Back()), screen.sent)
    }

    private fun waitsWith(text: String) {
        val indicator = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)
        compose.mainClock.advanceTimeBy(300)
        screen.hides(text)
        compose.mainClock.advanceTimeBy(400)
        screen.shows(text)
        compose.onNode(indicator, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `after the end of the process a preview is planned again, and a result stays`() {
        screen.prepare { addActivities("Lunch") }
        screen.documents.add("file", "${HEADER}Work,2027-03-01 09:00:00,2027-03-01 12:00:00")
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            NextTimeTrackerTheme { ImportScreen(screen.services, Screen.Import("file")) { screen.sent += it } }
        }
        showsNumber("Records to add", 1)
        trackLunch("10:00", "11:00")
        restoration.emulateSavedInstanceStateRestore()
        showsNumber("Records to add", 2)
        screen.hides(CHANGED)

        screen.click("Import")
        restoration.emulateSavedInstanceStateRestore()
        showsNumber("Records added", 2)
    }
}
