package de.drehtuer.nexttimetracker.navigation

import de.drehtuer.nexttimetracker.domain.RecordTarget
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.AskForEffects
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.AskToDelete
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.Back
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.ChooseDate
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.ChoosePeriod
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.CreateActivity
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.Deleted
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.Discard
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenActivities
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenActivity
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenImport
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenRecord
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenSettings
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenStatistics
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenTrack
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.Rejected
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.Saved
import de.drehtuer.nexttimetracker.navigation.Screen.ActivityForm
import de.drehtuer.nexttimetracker.navigation.Screen.ActivityList
import de.drehtuer.nexttimetracker.navigation.Screen.Day
import de.drehtuer.nexttimetracker.navigation.Screen.Import
import de.drehtuer.nexttimetracker.navigation.Screen.RecordForm
import de.drehtuer.nexttimetracker.navigation.Screen.Settings
import de.drehtuer.nexttimetracker.navigation.Screen.Statistics
import de.drehtuer.nexttimetracker.navigation.Screen.Track
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class TransitionsTest {
    private val new = OpenRecord(RecordTarget.New)
    private val newForGap = OpenRecord(RecordTarget.New, TIMES)
    private val newOnDate = OpenRecord(RecordTarget.New, date = DATE)
    private val stored = OpenRecord(RecordTarget.Stored(5))
    private val running = OpenRecord(RecordTarget.RunningOf(7))
    private val back = Back(unsaved = false)
    private val backUnsaved = Back(unsaved = true)

    /**
     * The diagrams in docs/architecture.adoc, written down independently of the code: for each screen, the events that
     * change something and the screens that then replace it. No screen means that it closes.
     */
    private fun drawn(screen: Screen): Map<NavigationEvent, List<Screen>> = when (screen) {
        is Day -> mapOf(
            ChooseDate(null) to listOf(Day()),
            ChooseDate(DATE) to listOf(Day(DATE)),
            new to listOf(screen, RecordForm(RecordTarget.New)),
            newForGap to listOf(screen, RecordForm(RecordTarget.New, TIMES)),
            newOnDate to listOf(screen, RecordForm(RecordTarget.New, date = DATE)),
            stored to listOf(screen, RecordForm(RecordTarget.Stored(5))),
            running to listOf(screen, RecordForm(RecordTarget.RunningOf(7))),
            OpenTrack to listOf(screen, Track),
            OpenActivities to listOf(screen, ActivityList),
            OpenSettings to listOf(screen, Settings),
            OpenStatistics to listOf(screen, Statistics()),
            CreateActivity to listOf(screen, ActivityForm()),
            back to emptyList(),
            backUnsaved to emptyList(),
        )

        Track -> mapOf(
            CreateActivity to listOf(Track, ActivityForm()),
            back to emptyList(),
            backUnsaved to emptyList(),
        )

        ActivityList -> mapOf(
            CreateActivity to listOf(ActivityList, ActivityForm()),
            OpenActivity(7) to listOf(ActivityList, ActivityForm(7)),
            back to emptyList(),
            backUnsaved to emptyList(),
        )

        is Statistics -> PERIODS.associate { ChoosePeriod(it) to listOf(Statistics(it)) } +
            mapOf(back to emptyList(), backUnsaved to emptyList())

        Settings -> mapOf(
            OpenImport(ADDRESS) to listOf(Settings, Import(ADDRESS)),
            back to emptyList(),
            backUnsaved to emptyList(),
        )

        is Import -> mapOf(back to emptyList(), backUnsaved to emptyList())

        is RecordForm -> drawn(screen)

        is ActivityForm -> drawn(screen)
    }

    private fun drawn(form: RecordForm): Map<NavigationEvent, List<Screen>> {
        val editing = listOf(form.copy(state = RecordFormState.EDITING))
        return when (form.state) {
            RecordFormState.EDITING -> buildMap {
                put(Saved, emptyList())
                put(back, emptyList())
                put(backUnsaved, listOf(form.copy(state = RecordFormState.CONFIRM_DISCARD)))
                put(AskForEffects, listOf(form.copy(state = RecordFormState.CONFIRM_EFFECTS)))
                if (form.target != RecordTarget.New) {
                    put(AskToDelete, listOf(form.copy(state = RecordFormState.CONFIRM_DELETE)))
                }
            }

            RecordFormState.CONFIRM_EFFECTS ->
                mapOf(Saved to emptyList(), Rejected to editing, back to editing, backUnsaved to editing)

            RecordFormState.CONFIRM_DISCARD ->
                mapOf(Discard to emptyList(), back to editing, backUnsaved to editing)

            RecordFormState.CONFIRM_DELETE ->
                mapOf(Deleted to emptyList(), back to editing, backUnsaved to editing)
        }
    }

    private fun drawn(form: ActivityForm): Map<NavigationEvent, List<Screen>> = when (form.state) {
        ActivityFormState.EDITING -> buildMap {
            put(Saved, emptyList())
            put(back, emptyList())
            put(backUnsaved, emptyList())
            if (form.activityId != null) {
                put(AskToDelete, listOf(form.copy(state = ActivityFormState.CONFIRM_DELETE)))
            }
        }

        ActivityFormState.CONFIRM_DELETE -> {
            val editing = listOf(form.copy(state = ActivityFormState.EDITING))
            mapOf(Deleted to emptyList(), Rejected to editing, back to editing, backUnsaved to editing)
        }
    }

    @Test
    fun `every event on every possible stack does what is drawn, and nothing if it is not drawn`() {
        for (stack in reachable()) {
            val drawn = drawn(stack.last())
            for (event in EVENTS) {
                val expected = drawn[event]?.let { stack.dropLast(1) + it } ?: stack
                assertEquals(expected, stack.after(event), "$event on $stack")
            }
        }
    }

    @Test
    fun `every screen and every dialog can be reached`() {
        val screens = reachable().map { it.last() }.toSet()

        assertEquals(setOf(Day(), Day(DATE)), screens.filterIsInstance<Day>().toSet())
        assertTrue(screens.containsAll(listOf(Track, ActivityList, Settings, Import(ADDRESS))))
        assertEquals(PERIODS.toSet(), screens.filterIsInstance<Statistics>().map { it.period }.toSet())
        val records = screens.filterIsInstance<RecordForm>()
        assertEquals(RecordFormState.entries.toSet(), records.map { it.state }.toSet())
        assertEquals(setOf(RecordTarget.New, stored.target, running.target), records.map { it.target }.toSet())
        val activities = screens.filterIsInstance<ActivityForm>()
        val states = ActivityFormState.entries
        assertEquals(states.map { ActivityForm(7, it) }.toSet() + ActivityForm(), activities.toSet())
    }

    @Test
    fun `every screen and every dialog can be left, back to the home screen and out of the app`() {
        for (stack in reachable()) {
            var left = stack
            // Back closes a dialog first, and then the form without saving.
            repeat(stack.size + 1) { if (left.isNotEmpty()) left = left.after(back) }
            assertTrue(left.isEmpty(), "still in $left, from $stack")
            assertTrue(reachable(stack).contains(START), "no way back to today from $stack")
        }
    }

    @Test
    fun `the home screen is always at the bottom, and only there`() {
        for (stack in reachable()) {
            assertEquals(listOf(0), stack.indices.filter { stack[it] is Day }, "$stack")
        }
    }

    @Test
    fun `an activity form returns to where it was opened`() {
        val openers = reachable().filter { it.last() is ActivityForm }.map { it.dropLast(1).last()::class }.toSet()

        assertEquals(setOf(Day::class, Track::class, ActivityList::class), openers)
    }

    @Test
    fun `a double tap opens a screen only once`() {
        for (event in listOf(new, OpenTrack, OpenActivities, OpenSettings, OpenStatistics, CreateActivity)) {
            val once = START.after(event)
            assertEquals(once, once.after(event))
        }
        val once = START.after(OpenSettings).after(OpenImport(ADDRESS))
        assertEquals(once, once.after(OpenImport(ADDRESS)))
    }
}
