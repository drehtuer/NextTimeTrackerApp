package de.drehtuer.nexttimetracker.settings

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.LONDON
import de.drehtuer.nexttimetracker.domain.minute
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.ui.TestScreen
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val IMPORT = "Import from SimpleTimeTracker"
private const val EXPORT = "Export as CSV"
private const val FAILED = "The file could not be written. It may be incomplete."
private const val CONTENT = "\uFEFFActivity,Start,End,Minutes\r\nWork,2027-03-01 09:00,2027-03-01 12:00,180\r\n"

/** The scenarios of the specs about choosing a file and about the result of an export. */
@RunWith(RobolectricTestRunner::class)
class DataSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose)
    private val files get() = screen.documents.files

    private fun show() = screen.show { services, send -> SettingsScreen(services, send) }

    /** "Work" from 09:00 to 12:00. */
    private fun recordWork() = screen.prepare {
        addActivities("Work")
        select("Work", "09:00:00")
        waitForUndo()
        select("Work", "12:00:00")
        waitForUndo()
    }

    private fun choose(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun answer(address: String?) {
        compose.runOnIdle { screen.pickers.answer(address) }
        compose.waitForIdle()
    }

    private fun showsBelow(text: String) = screen.text(text).performScrollTo().assertIsDisplayed()

    @Test
    fun `File chosen`() {
        show()
        showsBelow("Data")
        showsBelow("Reads a backup or CSV file.")
        choose(IMPORT)
        assertEquals(listOf<Any?>("*/*"), assertIs<Array<*>>(screen.pickers.opened.single()).toList())
        answer("content://files/backup%201")
        assertEquals<List<NavigationEvent>>(
            listOf(NavigationEvent.OpenImport("content://files/backup%201")),
            screen.sent,
        )
    }

    @Test
    fun `No file chosen`() {
        show()
        choose(IMPORT)
        answer(null)
        assertTrue(screen.sent.isEmpty())
        showsBelow(IMPORT)
    }

    @Test
    fun `Export finished, with the suggested name`() {
        recordWork()
        show()
        showsBelow("All finished records, for a spreadsheet.")
        choose(EXPORT)
        assertEquals(listOf<Any?>("NextTimeTracker-2027-03-01.csv"), screen.pickers.opened)
        answer("content://files/new")
        showsBelow("Exported. Records: 1")
        assertEquals(CONTENT, files.getValue("content://files/new").decodeToString())
    }

    @Test
    fun `Picker left`() {
        recordWork()
        show()
        choose(EXPORT)
        answer(null)
        assertTrue(files.isEmpty())
        screen.hides("Exported. Records: 1", FAILED)
    }

    @Test
    fun `No space left, and then it works`() {
        recordWork()
        show()
        screen.documents.isFull = true
        choose(EXPORT)
        answer("content://files/new")
        showsBelow(FAILED)

        screen.documents.isFull = false
        choose(EXPORT)
        answer("content://files/new")
        showsBelow("Exported. Records: 1")
        screen.hides(FAILED)
    }

    @Test
    fun `First start - there is nothing to export until a record is finished`() {
        screen.prepare { addActivities("Work") }
        show()
        compose.onNodeWithText(EXPORT).performScrollTo().assertIsNotEnabled()
        showsBelow("There are no finished records yet.")

        screen.prepare { select("Work", "09:00:00") }
        compose.onNodeWithText(EXPORT).assertIsNotEnabled()
        screen.prepare {
            waitForUndo()
            select("Work", "12:00:00")
        }
        compose.onNodeWithText(EXPORT).assertIsEnabled()
        screen.prepare { tracking.undo() }
        compose.onNodeWithText(EXPORT).assertIsNotEnabled()
    }

    @Test
    fun `the result stays until the settings are closed`() {
        recordWork()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides screen.pickers) {
                SettingsScreen(screen.services) {}
            }
        }
        choose(EXPORT)
        answer("content://files/new")
        restoration.emulateSavedInstanceStateRestore()
        showsBelow("Exported. Records: 1")
    }

    @Test
    fun `the suggested name has the date in the current time zone`() {
        val midnight = minute("2027-03-01T00:00")
        assertEquals("NextTimeTracker-2027-03-01.csv", exportName(ClockReading(midnight, BERLIN)))
        assertEquals("NextTimeTracker-2027-02-28.csv", exportName(ClockReading(midnight, LONDON)))
    }
}
