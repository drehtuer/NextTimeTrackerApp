package de.drehtuer.nexttimetracker.statistics

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.DateRange
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.PeriodLength
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.theme.ActivityColour
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme
import de.drehtuer.nexttimetracker.ui.TestScreen
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The scenarios of the `statistics` spec. It is Wednesday, 3 March 2027 at 13:00, and "Work" is running. */
@RunWith(RobolectricTestRunner::class)
class StatisticsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose, "13:00:00")

    private val week = PeriodChoice.Calendar(PeriodLength.WEEK)
    private val month = PeriodChoice.Calendar(PeriodLength.MONTH)

    private fun record(name: String, start: String, end: String?) = screen.prepare {
        store.transaction { insertRecord(TimeRecord(NOT_STORED, id(name), minute(start), end?.let(::minute), BERLIN)) }
    }

    private fun usualWeek() {
        screen.prepare {
            clock.setTo("2027-03-03T13:00")
            store.transaction {
                insertActivity(Activity(NOT_STORED, "Work", "blue", "work"))
                insertActivity(Activity(NOT_STORED, "Sport", "green", "running"))
            }
        }
        record("Work", "2027-03-01T08:00", "2027-03-01T16:00")
        record("Sport", "2027-03-01T17:00", "2027-03-01T18:00")
        record("Work", "2027-03-02T08:00", "2027-03-02T16:00")
        record("Work", "2027-03-03T09:00", null)
    }

    private fun show(period: PeriodChoice = week) {
        usualWeek()
        showOnly(period)
    }

    private fun showOnly(period: PeriodChoice) = screen.showForm(Screen.Statistics(period)) { services, form, send ->
        StatisticsScreen(services, form, send)
    }

    private fun tap(text: String) {
        screen.text(text).performClick()
        compose.waitForIdle()
    }

    private fun select(step: String) {
        screen.startingWith(step).performClick()
        compose.waitForIdle()
    }

    private fun steps(): List<String> = compose.onAllNodes(hasTestTag(STEP_TAG)).fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.ContentDescription].single() }

    /** Whether [colour] is anywhere between the period and the list. */
    private fun isInGraph(colour: String): Boolean {
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        val density = compose.density.density
        val top = (screen.text("This week").getUnclippedBoundsInRoot().bottom.value * density).toInt()
        val bottom = (screen.text("Bars").getUnclippedBoundsInRoot().top.value * density).toInt() - 10
        val wanted: Color = ActivityColour.of(colour).shade(darkTheme = false)
        return (top until bottom).any { y -> (0 until pixels.width).any { x -> pixels[x, y] == wanted } }
    }

    @Test
    fun `Open the statistics`() {
        show()
        screen.shows("Statistics", "1 – 7 March", "This week", "Whole week", "Not complete")
        compose.onNodeWithText("Week").assertIsSelected()
        compose.onNodeWithText("Bars").assertIsSelected()
        screen.hides("Show all")
        assertTrue(isInGraph("blue") && isInGraph("green"))
    }

    @Test
    fun `the screen reader gets the steps until today`() {
        show()
        screen.click("Hide Untracked")
        assertEquals(
            listOf(
                "Mon, 1 March. Work 8 h, Sport 1 h",
                "Tue, 2 March. Work 8 h, Sport 0 min",
                "Wed, 3 March, not complete. Work 4 h, Sport 0 min",
            ),
            steps(),
        )
        select("Tue, 2 March")
        screen.startingWith("Tue, 2 March").assertIsSelected()
        screen.startingWith("Mon, 1 March").assertIsNotSelected()
    }

    @Test
    fun `the screen reader finds each step of a month where it is drawn`() {
        show(month)
        val steps = compose.onAllNodes(hasTestTag(STEP_TAG)).fetchSemanticsNodes()
        assertEquals(3, steps.size)
        assertEquals(steps.map { it.boundsInRoot }, steps.map { it.touchBoundsInRoot })
    }

    @Test
    fun `it moves between periods`() {
        show(month)
        screen.shows("March", "This month")
        screen.spoken("Next month").assertIsNotEnabled()
        screen.click("Previous month")
        screen.shows("February", "Last month", "Before your first record", "You started tracking on Mon, 1 March.")
        screen.hides("Bars", "Whole month")
        screen.click("Next month")
        screen.shows("March", "Whole month")
        screen.click("Back")
        screen.shows("closed")
    }

    @Test
    fun `From the current month to a week and a year`() {
        show(month)
        tap("Year")
        screen.shows("2027", "This year")
        tap("Week")
        screen.shows("1 – 7 March")
        val sent = screen.sent.size
        tap("Week")
        assertEquals(sent, screen.sent.size)
    }

    @Test
    fun `Select a day, move on, and return to the week`() {
        show()
        select("Tue, 2 March")
        screen.shows("Tue, 2 March", "0 min")
        screen.hides("Whole week")
        screen.click("Next day")
        screen.shows("Wed, 3 March")
        screen.spoken("Next day").assertIsNotEnabled()
        screen.click("Previous day")
        screen.click("Previous day")
        screen.shows("Mon, 1 March")
        screen.spoken("Previous day").assertIsNotEnabled()
        screen.click("Show the whole week")
        screen.shows("Whole week")
        select("Mon, 1 March")
        select("Mon, 1 March")
        screen.shows("Whole week")
    }

    @Test
    fun `Another month - the step is closed, but what is hidden stays`() {
        show()
        tap("Lines")
        screen.click("Hide Work")
        select("Tue, 2 March")
        tap("Month")
        screen.shows("Whole month", "Show all")
        compose.onNodeWithText("Lines").assertIsSelected()
        screen.spoken("Work, 20 h, hidden").assertExists()
    }

    @Test
    fun `the length that is chosen already keeps the step, also in a past period`() {
        usualWeek()
        record("Work", "2027-02-10T08:00", "2027-02-10T10:00")
        showOnly(month)
        screen.click("Previous month")
        select("Wed, 10 February")
        val sent = screen.sent.size
        tap("Month")
        assertEquals(sent, screen.sent.size)
        screen.shows("Wed, 10 February")
        screen.hides("Whole month")
    }

    @Test
    fun `Hide an activity and show it again, in bars and lines`() {
        show()
        for (kind in listOf("Bars", "Lines")) {
            tap(kind)
            assertTrue(isInGraph("blue"), kind)
            screen.click("Hide Work")
            assertFalse(isInGraph("blue"), kind)
            assertTrue(isInGraph("green"), kind)
            screen.spoken("Work, 20 h, hidden").assertExists()
            screen.click("Show Work")
            screen.hides("Show all")
        }
    }

    @Test
    fun `Only sport, and all again`() {
        show()
        val sport = screen.spoken("Sport, 1 h, shown")
        fun action() = sport.fetchSemanticsNode().config[SemanticsActions.OnClick].label
        assertEquals("Show only this", action())
        sport.performClick()
        assertEquals("Show all", action())
        assertEquals("Mon, 1 March. Sport 1 h", steps().first())
        sport.performClick()
        screen.hides("Show all")
        sport.performClick()
        screen.click("Show all")
        screen.hides("Show all")
        assertEquals("Mon, 1 March. Work 8 h, Sport 1 h, Untracked 7 h", steps().first())
    }

    @Test
    fun `Everything is hidden - the list stays where it is`() {
        show()
        fun top() = screen.text("Whole week").getUnclippedBoundsInRoot().top
        val before = top()
        listOf("Hide Work", "Hide Sport", "Hide Untracked").forEach(screen::click)
        screen.shows("Everything is hidden")
        assertEquals(before, top())
        assertEquals(emptyList(), steps())
        compose.onAllNodesWithContentDescription("Show ", substring = true).assertCountEquals(4)
        screen.click("Show Sport")
        screen.hides("Everything is hidden")
    }

    @Test
    fun `Nothing tracked at all`() {
        showOnly(week)
        screen.shows("Nothing tracked yet", "Once you track something, you see here how your time changes.")
        screen.hides("Week", "Bars")
    }

    @Test
    fun `Running activity, and undo`() {
        show()
        screen.spoken("Work, 20 h, shown").assertExists()
        screen.prepare { clock.setTo("2027-03-03T13:01") }
        compose.waitForIdle()
        screen.spoken("Work, 20 h 1 min, shown").assertExists()
        screen.prepare {
            clock.setTo("2027-03-03T13:01:58")
            tracking.select(id("Sport"))
            clock.setTo("2027-03-03T13:02:00")
        }
        compose.waitForIdle()
        screen.spoken("Sport, 1 h 1 min, shown").assertExists()
        screen.click("Undo")
        screen.spoken("Sport, 1 h, shown").assertExists()
        screen.spoken("Work, 20 h 2 min, shown").assertExists()
    }

    @Test
    fun `A new week begins`() {
        show()
        select("Wed, 3 March")
        screen.prepare { clock.setTo("2027-03-08T00:10") }
        compose.waitForIdle()
        screen.shows("8 – 14 March", "Whole week")
    }

    @Test
    fun `From the current month to a range`() {
        show(month)
        tap("Range")
        screen.shows("Choose a range")
        screen.spoken("First day: Mon, 1 March").assertExists()
        screen.spoken("Last day: Wed, 3 March").assertExists()
        screen.click("Cancel")
        screen.hides("Choose a range")
        screen.shows("Whole month")

        tap("Range")
        screen.click("Show range")
        assertEquals(
            NavigationEvent.ChoosePeriod(PeriodChoice.Range(DateRange(day(1), day(3)))),
            screen.sent.last(),
        )
        screen.shows("1 – 3 March", "3 days", "Whole range")
        screen.click("1 – 3 March, 3 days. Choose a range")
        screen.shows("Choose a range")
    }

    private fun day(day: Int) = LocalDate.of(2027, 3, day)

    private fun inCalendar(date: String) = compose.onNode(hasText(date, substring = true))

    @Test
    fun `both days of a range are chosen one after the other`() {
        show()
        tap("Range")
        inCalendar(" 4 March 2027").assertIsNotEnabled()
        inCalendar(" 2 March 2027").performClick()
        compose.waitForIdle()
        screen.spoken("First day: Tue, 2 March").assertExists()
        inCalendar(" 1 March 2027").assertIsNotEnabled()
        inCalendar(" 2 March 2027").performClick()
        compose.waitForIdle()
        screen.spoken("Last day: Tue, 2 March").assertExists()
        screen.click("Show range")
        screen.shows("Tue, 2 March", "1 day")
    }

    @Test
    fun `First day after the last`() {
        show(PeriodChoice.Range(DateRange(day(1), day(1))))
        screen.click("Mon, 1 March, 1 day. Choose a range")
        inCalendar(" 2 March 2027").performClick()
        compose.waitForIdle()
        screen.spoken("Show range").assertIsNotEnabled()
        screen.click("First day: Tue, 2 March")
        inCalendar(" 2 March 2027").performClick()
        compose.waitForIdle()
        inCalendar(" 3 March 2027").performClick()
        compose.waitForIdle()
        screen.spoken("Show range").assertIsEnabled()
    }

    @Test
    fun `an open dialog keeps what was chosen after the end of the process`() {
        usualWeek()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            NextTimeTrackerTheme { StatisticsScreen(screen.services, Screen.Statistics(week)) {} }
        }
        tap("Range")
        inCalendar(" 2 March 2027").performClick()
        restoration.emulateSavedInstanceStateRestore()
        screen.shows("Choose a range")
        screen.spoken("First day: Tue, 2 March").assertExists()
        compose.onNode(hasContentDescription("Last day: Wed, 3 March")).performClick()
        inCalendar(" 1 March 2027").assertIsNotEnabled()
    }
}
