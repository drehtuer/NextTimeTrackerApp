package de.drehtuer.nexttimetracker.day

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.RecordTarget
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme
import de.drehtuer.nexttimetracker.ui.TestScreen
import java.time.Duration
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DayScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose, "13:10:00")
    private val tracker get() = screen.tracker

    private fun show(date: String? = null) =
        screen.showForm(Screen.Day(date?.let(LocalDate::parse))) { services, day, send ->
            DayScreen(services, day, send)
        }

    /** Times such as "2027-03-01T09:00". */
    private fun record(name: String, start: String, end: String?) = screen.prepare {
        store.transaction {
            insertRecord(TimeRecord(NOT_STORED, id(name), minute(start), end?.let(::minute), BERLIN))
        }
    }

    /** "Sleep" over midnight, then "Work" from 08:30 to 12:00 and from 12:30 on. */
    private fun usualDay() {
        screen.prepare { addActivities("Sleep", "Work") }
        record("Sleep", "2027-02-28T23:00", "2027-03-01T07:00")
        record("Work", "2027-03-01T08:30", "2027-03-01T12:00")
        record("Work", "2027-03-01T12:30", null)
    }

    @Test
    fun `it starts with today and what is running`() {
        usualDay()
        show()
        screen.spoken("Today, Mon, 1 March. Choose a date").assertExists()
        screen.shows("Entries", "Running", "12:30 – now", "Began the day before", "since 12:30 · 40 min", "Switch")
        screen.spoken("Next day").assertIsNotEnabled()
        screen.spoken("Work, 12:30 to now, 40 min, running").assertExists()
    }

    @Test
    fun `it moves by a day, but not into the future`() {
        usualDay()
        show()
        screen.click("Previous day")
        screen.shows("Yesterday", "Sun, 28 February", "23:00 – 24:00", "Continues the next day", "Switch")
        screen.spoken("Next day").assertIsEnabled()
        screen.click("Previous day")
        screen.shows("Saturday", "27 February", "Before your first record", "You started tracking on Sun, 28 February.")
        screen.click("Next day")
        screen.click("Next day")
        screen.shows("Today")
        assertEquals(NavigationEvent.ChooseDate(null), screen.sent.last())
    }

    @Test
    fun `it follows midnight`() {
        usualDay()
        show()
        screen.prepare { clock.advance(Duration.ofHours(11)) }
        compose.waitForIdle()
        screen.shows("Today", "Tue, 2 March", "00:00 – now", "10 min")
        screen.click("Previous day")
        screen.shows("Yesterday", "Mon, 1 March")
    }

    @Test
    fun `the totals replace the entries`() {
        usualDay()
        show()
        screen.text("Totals").performClick()
        compose.waitForIdle()
        screen.shows("7 h", "4 h 10 min", "2 h")
        screen.hides("Running", "12:30 – now")
        compose.onNodeWithText("Totals").assertIsSelected()
        val tops = listOf("7 h", "4 h 10 min", "2 h").map { screen.text(it).getUnclippedBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        screen.text("Entries").performClick()
        compose.waitForIdle()
        screen.shows("Running")
    }

    @Test
    fun `without untracked time the totals leave it out`() {
        screen.prepare { addActivities("Work") }
        record("Work", "2027-03-01T09:00", null)
        show()
        screen.text("Totals").performClick()
        compose.waitForIdle()
        screen.shows("4 h 10 min")
        screen.hides("Untracked")
    }

    @Test
    fun `a long day opens with the latest entry visible, and the day before at its start`() {
        screen.prepare { addActivities("Work", "Lunch") }
        for (day in listOf("2027-02-28", "2027-03-01")) {
            for (minute in 10..49) {
                record(if (minute % 2 == 0) "Work" else "Lunch", "${day}T12:$minute", "${day}T12:${minute + 1}")
            }
        }
        show()
        screen.shows("12:50 – now")
        screen.click("Previous day")
        screen.shows("12:10 – 12:11")
    }

    @Test
    fun `untracked time leads to a new record for it`() {
        usualDay()
        show()
        screen.click("Untracked, 12:00 to 12:30, 30 min. Add a record")
        val times = MinuteRange(minute("2027-03-01T12:00"), minute("2027-03-01T12:30"))
        assertEquals(listOf<NavigationEvent>(NavigationEvent.OpenRecord(RecordTarget.New, times)), screen.sent)
        screen.shows("closed")
    }

    @Test
    fun `every button leads to its screen`() {
        usualDay()
        screen.show { services, send -> DayScreen(services, Screen.Day(), send) }
        listOf("Activities", "Settings", "Statistics", "Add a record", "Switch").forEach(screen::click)
        assertEquals(
            listOf(
                NavigationEvent.OpenActivities,
                NavigationEvent.OpenSettings,
                NavigationEvent.OpenStatistics,
                NavigationEvent.OpenRecord(RecordTarget.New, date = LocalDate.parse(TestTracker.DATE)),
                NavigationEvent.OpenTrack,
            ),
            screen.sent,
        )
    }

    @Test
    fun `a day can be picked`() {
        usualDay()
        show()
        screen.click("Today, Mon, 1 March. Choose a date")
        screen.shows("Choose a day")
        screen.click("Cancel")
        screen.hides("Choose a day")

        screen.click("Today, Mon, 1 March. Choose a date")
        compose.onNode(hasText(" 2 March 2027", substring = true)).assertIsNotEnabled()
        screen.click("Show day")
        assertEquals(listOf<NavigationEvent>(NavigationEvent.ChooseDate(null)), screen.sent)
    }

    @Test
    fun `from another day, today is one step away`() {
        usualDay()
        show("2027-02-10")
        screen.click("Wednesday, 10 February. Choose a date")
        compose.onNode(hasText("15 February 2027", substring = true)).performClick()
        screen.click("Show day")
        screen.shows("Monday", "15 February")
        screen.click("Monday, 15 February. Choose a date")
        screen.click("Today")
        screen.hides("Choose a day")
        screen.shows("Today")
    }

    @Test
    fun `an open calendar keeps the picked day after the end of the process`() {
        usualDay()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            NextTimeTrackerTheme { DayScreen(screen.services, Screen.Day()) { screen.sent += it } }
        }
        screen.click("Today, Mon, 1 March. Choose a date")
        screen.click("Change to previous month")
        compose.onNode(hasText("15 February 2027", substring = true)).performClick()
        restoration.emulateSavedInstanceStateRestore()
        screen.click("Show day")
        assertEquals(NavigationEvent.ChooseDate(LocalDate.parse("2027-02-15")), screen.sent.single())
    }

    @Test
    fun `the first start leads to an activity`() {
        show()
        screen.shows("Today", "No activities yet")
        screen.hides("Entries", "Add", "Start")
        screen.spoken("Previous day").assertIsNotEnabled()
        screen.click("Create activity")
        assertEquals(listOf<NavigationEvent>(NavigationEvent.CreateActivity), screen.sent)
    }

    @Test
    fun `with activities but no record it says how to begin`() {
        screen.prepare { addActivities("Work") }
        show()
        screen.shows(
            "Nothing tracked yet",
            "Start an activity, or add a record for something you did earlier.",
            "Nothing is running",
            "Start",
        )
    }

    @Test
    fun `a selection is shown at once, and can be undone`() {
        usualDay()
        screen.prepare { select("Sleep", "13:10:00") }
        show()
        screen.shows("Switched to Sleep", "since 13:10 · 0 min", "13:10 – now", "12:30 – 13:10")
        screen.click("Undo")
        screen.shows("12:30 – now")
        assertEquals(3, tracker.store.records.size)
    }

    @Test
    fun `where the text gets too long for one line, durations and buttons move below it`() {
        RuntimeEnvironment.setFontScale(2f)
        usualDay()
        show()
        fun bounds(text: String) = screen.text(text).getUnclippedBoundsInRoot()
        assertTrue(bounds("7 h").top >= bounds("Began the day before").bottom)
        assertTrue(bounds("Switch").top >= bounds("since 12:30 · 40 min").bottom)
    }
}
