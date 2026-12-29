package de.drehtuer.nexttimetracker.widget

import de.drehtuer.nexttimetracker.domain.Activities
import de.drehtuer.nexttimetracker.domain.LONDON
import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.domain.UndoTime
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** The scenarios of the capability `widgets` for the widget "Activities". */
class ActivityWidgetTest {
    private val tracker = TestTracker().apply {
        runBlocking { addActivities("Work", "Sleep", "Lunch", "Sport") }
    }
    private val activities = Activities(tracker.store, tracker.clock)

    private suspend fun rows(vararg chosen: String) =
        tracker.activityWidget(*chosen).rows.map { it.activity.name to it.since }

    @Test
    fun `it shows only the chosen activities, in the order of the track screen`() = runTest {
        assertEquals(listOf("Lunch" to null, "Work" to null), rows("Work", "Lunch"))
    }

    @Test
    fun `a selection does not change the order`() = runTest {
        tracker.select("Work", "12:30:00")
        assertEquals(listOf("Lunch" to null, "Work" to "12:30"), rows("Work", "Lunch"))
        tracker.select("Lunch", "12:40:00")
        assertEquals(listOf("Lunch" to "12:40", "Work" to null), rows("Work", "Lunch"))
    }

    @Test
    fun `several running activities are all shown as running`() = runTest {
        tracker.settings(Settings(severalActivities = true))
        tracker.select("Work", "08:00:00")
        tracker.select("Lunch", "08:30:00")
        assertEquals(listOf("Lunch" to "08:30", "Work" to "08:00"), rows("Work", "Lunch"))
    }

    @Test
    fun `a running activity that is not chosen is below the chosen ones, until it is stopped`() = runTest {
        tracker.select("Lunch", "09:00:00")
        assertEquals(listOf("Sport" to null, "Work" to null, "Lunch" to "09:00"), rows("Work", "Sport"))

        tracker.waitForUndo()
        tracker.select("Lunch", "09:30:00")
        assertEquals(listOf("Sport" to null, "Work" to null), rows("Work", "Sport"))
        assertEquals("Stopped Lunch", tracker.activityWidget("Work").undo)
    }

    @Test
    fun `undo is offered as in the app`() = runTest {
        assertNull(tracker.activityWidget("Work").undo)
        tracker.select("Work", "09:00:00")
        assertEquals("Started Work", tracker.activityWidget("Work").undo)
        tracker.waitForUndo()
        assertNull(tracker.activityWidget("Work").undo)
        tracker.select("Lunch", "12:00:00")
        assertEquals("Switched to Lunch", tracker.activityWidget("Work").undo)
        tracker.tracking.undo()
        assertEquals(ActivityWidget(tracker.activityWidget("Work").rows, null), tracker.activityWidget("Work"))
        assertEquals(listOf("Work" to "09:00"), rows("Work"))
    }

    @Test
    fun `without undo none is offered`() = runTest {
        tracker.settings(Settings(undoTime = UndoTime.OFF))
        tracker.select("Work", "09:00:00")
        assertEquals(listOf("Work" to "09:00"), rows("Work"))
        assertNull(tracker.activityWidget("Work").undo)
    }

    @Test
    fun `an archived activity is missing until it is restored`() = runTest {
        activities.archive(tracker.id("Sport"))
        assertEquals(listOf("Work" to null), rows("Work", "Sport"))
        assertEquals(emptyList(), rows("Sport"))
        activities.restore(tracker.id("Sport"))
        assertEquals(listOf("Sport" to null, "Work" to null), rows("Work", "Sport"))
    }

    @Test
    fun `an unknown activity is skipped`() {
        assertEquals(ActivityWidget(emptyList(), null), activityWidget(emptyList(), setOf(99L), null))
    }

    @Test
    fun `times follow the time zone`() = runTest {
        tracker.clock.setTo("2027-01-15T10:00:00")
        tracker.tracking.select(tracker.id("Work"))
        tracker.clock.travelTo(LONDON)
        assertEquals(listOf("Work" to "09:00"), rows("Work"))
    }
}
