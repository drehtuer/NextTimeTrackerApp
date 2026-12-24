package de.drehtuer.nexttimetracker.track

import de.drehtuer.nexttimetracker.domain.ALWAYS
import de.drehtuer.nexttimetracker.domain.Activities
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.domain.withPendingApplied
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class TrackRowTest {
    private val tracker = TestTracker()

    private suspend fun rows() =
        trackRows(tracker.store.observe(ALWAYS).first().withPendingApplied(), tracker.clock.changes.first())

    @Test
    fun `activities are in the order of their names, without archived ones`() = runTest {
        tracker.addActivities("work", "Sport", "Reading")
        Activities(tracker.store, tracker.clock).archive(tracker.id("Sport"))
        assertEquals(listOf("Reading", "work"), rows().map { it.activity.name })
    }

    @Test
    fun `a row says what runs and what selecting it does`() = runTest {
        tracker.addActivities("Work", "Lunch")
        tracker.select("Work", "12:30:00")
        tracker.at("13:40:00")
        val (lunch, work) = rows()
        assertEquals(TrackRow(lunch.activity, null, null), lunch)
        assertEquals("Start Lunch", lunch.spoken)
        assertEquals("12:30" to "1 h 10 min", work.since to work.duration)
        assertEquals("Stop Work, running since 12:30", work.spoken)
    }

    @Test
    fun `a clock that was set back shows no negative duration`() = runTest {
        tracker.addActivities("Work")
        tracker.select("Work", "10:00:00")
        tracker.waitForUndo()
        tracker.at("09:50:00")
        assertEquals("0 min", rows().single().duration)
    }
}
