package de.drehtuer.nexttimetracker.record

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.RecordTarget
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import de.drehtuer.nexttimetracker.navigation.RecordFormState
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme
import de.drehtuer.nexttimetracker.ui.TestScreen
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RecordFormScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose, "13:10:00")
    private val tracker get() = screen.tracker

    private fun show(form: Screen.RecordForm) =
        screen.showForm(form) { services, current, send -> RecordFormScreen(services, current, send) }

    private fun showNew(date: String? = null) =
        show(Screen.RecordForm(RecordTarget.New, date = date?.let(LocalDate::parse)))

    private fun showStored(id: Long) = show(Screen.RecordForm(RecordTarget.Stored(id)))

    /** Times such as "2027-03-01T09:00". */
    private fun record(name: String, start: String, end: String?): Long {
        screen.prepare {
            store.transaction {
                insertRecord(TimeRecord(NOT_STORED, id(name), minute(start), end?.let(::minute), BERLIN))
            }
        }
        return tracker.store.records.last().id
    }

    /** "Work" from 08:30 to 12:00, opened. */
    private fun showWork() {
        screen.prepare { addActivities("Work", "Lunch") }
        showStored(record("Work", "2027-03-01T08:30", "2027-03-01T12:00"))
    }

    private fun enterTime(field: String, hour: String, minute: String) {
        screen.click(field)
        screen.spoken("Hour").performTextReplacement(hour)
        screen.spoken("Minute").performTextReplacement(minute)
        screen.confirm("Set time")
    }

    private fun chooseActivity(field: String, name: String) {
        screen.click(field)
        compose.onNode(hasText(name) and hasAnyAncestor(isDialog())).performClick()
        compose.waitForIdle()
    }

    @Test
    fun `a record is shown with its fields and changed by the buttons`() {
        showWork()
        screen.shows("Edit record", "Duration", "3 h 30 min", "Delete", "Save")
        listOf("Activity: Work", "Start date: Mon, 1 March", "Start time: 08:30", "End time: 12:00")
            .forEach { screen.spoken(it).assertExists() }
        screen.click("Start 15 minutes earlier")
        screen.click("Start 5 minutes later")
        screen.click("End 15 minutes later")
        screen.click("End 5 minutes earlier")
        screen.shows("3 h 50 min")
        assertEquals(listOf("Work 08:30-12:00"), tracker.stored)
        screen.click("Save")
        assertEquals(listOf("Work 08:20-12:10"), tracker.stored)
        screen.shows("closed")
    }

    @Test
    fun `a new record needs an activity and times`() {
        screen.prepare { addActivities("Sport") }
        showNew("2027-02-27")
        screen.shows("New record")
        screen.hides("Delete", "Duration")
        screen.spoken("Start date: Sat, 27 February").assertExists()
        screen.spoken("End date: Sat, 27 February").assertExists()
        screen.spoken("Start 15 minutes earlier").assertIsNotEnabled()

        screen.click("Save")
        screen.shows("Choose an activity.", "Choose a start time.", "Choose an end time.")
        chooseActivity("Activity: Choose", "Sport")
        screen.hides("Choose an activity.")
        screen.shows("Choose a start time.", "Choose an end time.")

        enterTime("Start time: Choose", "18", "00")
        enterTime("End time: Choose", "19", "00")
        screen.spoken("Start 15 minutes earlier").assertIsEnabled()
        screen.shows("1 h")
        screen.click("Save")
        screen.shows("closed")
        assertEquals(minute("2027-02-27T18:00"), tracker.store.records.single().start)
    }

    @Test
    fun `untracked time fills a new record`() {
        screen.prepare { addActivities("Sport") }
        val times = MinuteRange(minute("2027-03-01T07:00"), minute("2027-03-01T08:30"))
        show(Screen.RecordForm(RecordTarget.New, times))
        screen.shows("1 h 30 min")
        chooseActivity("Activity: Choose", "Sport")
        screen.click("Save")
        assertEquals(listOf("Sport 07:00-08:30"), tracker.stored)
    }

    @Test
    fun `the time dialog only takes complete times`() {
        showWork()
        screen.click("End time: 12:00")
        screen.spoken("Hour").performTextReplacement("24")
        screen.spoken("Hour").performTextReplacement("")
        screen.confirm("Set time")
        screen.shows("Hour", "Minute")
        screen.spoken("Hour").performTextInput("1")
        screen.confirm("Cancel")
        screen.spoken("End time: 12:00").assertExists()
        enterTime("End time: 12:00", "8", "15")
        screen.click("Save")
        screen.shows("The end has to be after the start.")
        screen.hides("Duration")
        screen.click("Start 15 minutes earlier")
        screen.hides("The end has to be after the start.")
    }

    @Test
    fun `the date can be changed`() {
        tracker.clock.setTo("2027-03-10T12:00")
        showWork()
        screen.click("End date: Mon, 1 March")
        screen.confirm("Cancel")
        screen.click("End date: Mon, 1 March")
        compose.onNode(hasText(" 2 March 2027", substring = true)).performClick()
        screen.confirm("Set date")
        screen.shows("27 h 30 min")
        screen.spoken("Start date: Mon, 1 March").assertExists()
        screen.spoken("End date: Tue, 2 March").assertExists()
    }

    @Test
    fun `a running record can get an end`() {
        screen.prepare { addActivities("Work") }
        showStored(record("Work", "2027-03-01T12:30", null))
        screen.shows("Still running", "40 min so far")
        screen.text("Set an end").performClick()
        compose.waitForIdle()
        screen.hides("Still running")
        screen.shows("40 min")
        enterTime("End time: 13:10", "13", "00")
        screen.click("Save")
        assertEquals(listOf("Work 12:30-13:00"), tracker.stored)
    }

    /** "Work", running since 09:00 and opened. */
    private fun showRunningWork() {
        screen.prepare { addActivities("Work", "Lunch") }
        tracker.at("11:50:00")
        showStored(record("Work", "2027-03-01T09:00", null))
        screen.shows("Still running")
    }

    /** Selects in a widget at 12:00, while the form is open. */
    private fun selectInWidget(name: String) {
        screen.prepare { select(name, "12:00:00") }
        compose.waitForIdle()
    }

    private fun waitForUndo() {
        screen.prepare { waitForUndo() }
        compose.waitForIdle()
    }

    @Test
    fun `a record that is stopped in a widget shows its real end`() {
        showRunningWork()
        selectInWidget("Lunch")
        for (step in listOf({}, ::waitForUndo)) {
            step()
            screen.hides("Still running", "Set an end")
            screen.spoken("End time: 12:00").assertExists()
            screen.shows("3 h")
        }
        screen.click("Back")
        screen.shows("closed")
    }

    @Test
    fun `a stopped record is saved with its real end, within the undo time and after it`() {
        showRunningWork()
        screen.click("Start 15 minutes earlier")
        selectInWidget("Lunch")
        screen.spoken("Start time: 08:45").assertExists()
        screen.click("Save")
        assertEquals(listOf("Work 08:45-12:00", "Lunch 12:00-"), tracker.stored)
        screen.shows("closed")
    }

    @Test
    fun `a stop that counts already is saved too`() {
        showRunningWork()
        screen.click("Start 15 minutes earlier")
        selectInWidget("Work")
        waitForUndo()
        screen.click("Save")
        assertEquals(listOf("Work 08:45-12:00"), tracker.stored)
        screen.shows("closed")
    }

    @Test
    fun `an end that was set before stays`() {
        showRunningWork()
        screen.text("Set an end").performClick()
        compose.waitForIdle()
        screen.click("End 5 minutes earlier")
        selectInWidget("Lunch")
        screen.spoken("End time: 11:45").assertExists()
        screen.shows("2 h 45 min")
    }

    @Test
    fun `if the stop is undone, it is still running`() {
        showRunningWork()
        screen.click("Start 15 minutes earlier")
        selectInWidget("Lunch")
        screen.prepare { tracking.undo() }
        compose.waitForIdle()
        screen.shows("Still running")
        screen.click("Save")
        assertEquals(listOf("Work 08:45-"), tracker.stored)
    }

    @Test
    fun `the real end can be changed`() {
        showRunningWork()
        selectInWidget("Lunch")
        screen.click("End 15 minutes earlier")
        screen.prepare { tracking.undo() }
        compose.waitForIdle()
        screen.spoken("End time: 11:45").assertExists()
        screen.click("Back")
        screen.shows("Discard changes?")
    }

    @Test
    fun `deleting a stopped record names its real times`() {
        showRunningWork()
        screen.click("Start 15 minutes earlier")
        selectInWidget("Lunch")
        screen.click("Delete")
        screen.shows("Work, 09:00 – 12:00, is removed from the day. This cannot be undone.")
        screen.confirm("Delete")
        assertEquals(listOf("Lunch 12:00-"), tracker.stored)
    }

    @Test
    fun `a record that was stopped at once is gone`() {
        screen.prepare { addActivities("Work") }
        tracker.at("12:00:00")
        showStored(record("Work", "2027-03-01T12:00", null))
        selectInWidget("Work")
        screen.click("Save")
        screen.shows("This record is gone")
    }

    @Test
    fun `the real end is shown and used in the question after the end of the process`() {
        screen.prepare { addActivities("Work", "Lunch") }
        tracker.at("11:50:00")
        record("Lunch", "2027-03-01T08:00", "2027-03-01T09:00")
        val restoration = StateRestorationTester(compose)
        var form = Screen.RecordForm(RecordTarget.Stored(record("Work", "2027-03-01T09:00", null)))
        restoration.setContent {
            NextTimeTrackerTheme { RecordFormScreen(screen.services, form) { screen.sent += it } }
        }
        screen.click("Start 15 minutes earlier")
        selectInWidget("Work")
        waitForUndo()
        form = form.copy(state = RecordFormState.CONFIRM_EFFECTS)
        restoration.emulateSavedInstanceStateRestore()
        screen.spoken("End time: 12:00").assertExists()
        screen.shows("Now 08:00 – 09:00", "08:00 – 08:45")
        screen.confirm("Save")
        assertEquals(listOf("Lunch 08:00-08:45", "Work 08:45-12:00"), tracker.stored)
    }

    @Test
    fun `an entry that can still be undone is opened`() {
        screen.prepare {
            addActivities("Work")
            select("Work", "13:10:00")
        }
        show(Screen.RecordForm(RecordTarget.RunningOf(tracker.id("Work"))))
        screen.shows("Edit record", "Still running", "0 min so far")
        screen.hides("Undo")
        screen.click("Start 5 minutes earlier")
        screen.click("Save")
        assertEquals(listOf("Work 13:05-"), tracker.stored)
    }

    @Test
    fun `the activity can be changed, and an archived one kept`() {
        screen.prepare {
            addActivities("Garden", "Music", "Work")
            screen.services.activities.archive(id("Garden"))
            screen.services.activities.archive(id("Music"))
        }
        showStored(record("Garden", "2027-03-01T08:30", "2027-03-01T12:00"))
        screen.click("Activity: Garden")
        screen.shows("Choose an activity", "Archived", "Work")
        screen.hides("Music")
        compose.onNode(hasText("Garden") and hasAnyAncestor(isDialog())).assertIsSelected()
        compose.onNode(hasText("Work") and hasAnyAncestor(isDialog())).assertIsNotSelected().performClick()
        compose.waitForIdle()
        screen.click("Save")
        assertEquals(listOf("Work 08:30-12:00"), tracker.stored)
    }

    @Test
    fun `a time that occurs twice has to be chosen`() {
        tracker.clock.setTo("2027-10-31T12:00")
        screen.prepare { addActivities("Sleep") }
        showStored(record("Sleep", "2027-10-30T23:00", "2027-10-31T08:00"))
        enterTime("End time: 08:00", "02", "30")
        screen.shows("The clocks go back, so 02:30 occurs twice.")
        compose.onNodeWithText("02:30 summer time").assertIsNotSelected()
        compose.onNodeWithText("02:30 standard time").assertIsNotSelected()
        screen.click("Save")
        screen.shows("Choose which 02:30 you mean.")
        compose.onNodeWithText("02:30 standard time").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("02:30 standard time").assertIsSelected()
        screen.hides("Choose which 02:30 you mean.")
        screen.shows("4 h 30 min")
        screen.click("Save")
        assertEquals(minute("2027-10-31T02:30").value + 60, tracker.store.records.single().end?.value)
    }

    @Test
    fun `a time that does not exist is explained`() {
        tracker.clock.setTo("2027-03-28T12:00")
        screen.prepare { addActivities("Sleep") }
        showStored(record("Sleep", "2027-03-27T23:00", "2027-03-28T08:00"))
        enterTime("End time: 08:00", "02", "30")
        screen.click("Save")
        screen.shows("02:30 does not exist on this day. The clocks go from 02:00 to 03:00.")
    }

    @Test
    fun `effects on other records are shown before saving`() {
        screen.prepare { addActivities("Work", "Lunch") }
        record("Work", "2027-03-01T09:00", "2027-03-01T13:00")
        show(Screen.RecordForm(RecordTarget.New, MinuteRange(minute("2027-03-01T12:00"), minute("2027-03-01T12:30"))))
        chooseActivity("Activity: Choose", "Lunch")
        screen.click("Save")
        screen.shows(
            "Change other records?",
            "Saving also changes these records. This cannot be undone.",
            "Now 09:00 – 13:00",
            "09:00 – 12:00",
            "12:30 – 13:00",
        )
        screen.confirm("Cancel")
        screen.hides("Change other records?")
        screen.spoken("Start time: 12:00").assertExists()
        assertEquals(listOf("Work 09:00-13:00"), tracker.stored)

        screen.click("Save")
        screen.prepare {
            store.transaction { updateRecord(store.records.single().copy(end = minute("2027-03-01T12:15"))) }
        }
        screen.confirm("Save")
        screen.shows("Your records have changed in the meantime. Saving now does this:", "Now 09:00 – 12:15")
        screen.confirm("Save")
        assertEquals(listOf("Work 09:00-12:00", "Lunch 12:00-12:30"), tracker.stored)
        screen.shows("closed")
    }

    @Test
    fun `changes are only discarded after a question`() {
        showWork()
        screen.click("Start 15 minutes earlier")
        screen.click("Back")
        screen.shows("Discard changes?", "What you changed in this record is lost.")
        screen.confirm("Keep editing")
        screen.spoken("Start time: 08:15").assertExists()
        compose.runOnIdle { screen.pressBack() }
        screen.confirm("Discard")
        screen.shows("closed")
        assertEquals(listOf("Work 08:30-12:00"), tracker.stored)
    }

    @Test
    fun `without changes it closes at once`() {
        showWork()
        screen.click("Start 15 minutes earlier")
        screen.click("Start 15 minutes later")
        screen.click("Back")
        screen.shows("closed")
    }

    @Test
    fun `a record is deleted after a question`() {
        showWork()
        screen.click("Delete")
        screen.shows("Delete this record?", "Work, 08:30 – 12:00, is removed from the day. This cannot be undone.")
        screen.confirm("Cancel")
        screen.click("Delete")
        screen.confirm("Delete")
        assertEquals(emptyList(), tracker.stored)
        screen.shows("closed")
    }

    @Test
    fun `a record that is gone leads back`() {
        showStored(99)
        screen.shows("This record is gone", "It was deleted or replaced in the meantime.")
        screen.click("Back to the day")
        screen.shows("closed")
    }

    @Test
    fun `the form and its question survive the end of the process`() {
        screen.prepare { addActivities("Work", "Lunch") }
        record("Work", "2027-03-01T09:00", "2027-03-01T13:00")
        val lunch = record("Lunch", "2027-03-01T13:00", "2027-03-01T13:10")
        val restoration = StateRestorationTester(compose)
        var form = Screen.RecordForm(RecordTarget.Stored(lunch))
        restoration.setContent {
            NextTimeTrackerTheme { RecordFormScreen(screen.services, form) { screen.sent += it } }
        }
        screen.click("Start 15 minutes earlier")
        form = form.copy(state = RecordFormState.CONFIRM_EFFECTS)
        restoration.emulateSavedInstanceStateRestore()
        screen.spoken("Start time: 12:45").assertExists()
        screen.shows("Now 09:00 – 13:00", "09:00 – 12:45")
    }

    @Test
    fun `where the text gets too long for one line, the time moves below the date`() {
        RuntimeEnvironment.setFontScale(2f)
        screen.prepare { addActivities("Work") }
        showStored(record("Work", "2026-09-30T08:30", "2026-09-30T12:00"))
        fun bounds(label: String) = screen.spoken(label).getUnclippedBoundsInRoot()
        assertTrue(bounds("Start time: 08:30").top >= bounds("Start date: Wed, 30 September 2026").bottom)
        compose.onAllNodesWithText("−15", useUnmergedTree = true).assertCountEquals(2)
    }
}
