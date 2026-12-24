package de.drehtuer.nexttimetracker.ui

import de.drehtuer.nexttimetracker.domain.ALWAYS
import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.domain.TestTracker
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class UndoOfferTest {
    private val tracker = TestTracker()

    private suspend fun offer() = undoOffer(tracker.store.observe(ALWAYS).first())

    @Test
    fun `nothing can be undone without a selection`() = runTest {
        assertNull(offer())
    }

    @Test
    fun `it says what the selection did`() = runTest {
        tracker.addActivities("Work", "Lunch")
        tracker.select("Work", "09:00:00")
        assertEquals("Started Work", offer()?.text)
        tracker.waitForUndo()
        tracker.select("Lunch", "12:00:00")
        assertEquals("Switched to Lunch", offer()?.text)
        tracker.waitForUndo()
        tracker.select("Lunch", "12:30:00")
        assertEquals("Stopped Lunch", offer()?.text)
    }

    @Test
    fun `with several activities, starting one replaces none`() = runTest {
        tracker.addActivities("Travel", "Reading")
        tracker.settings(Settings(severalActivities = true))
        tracker.select("Travel", "08:00:00")
        tracker.waitForUndo()
        tracker.select("Reading", "08:30:00")
        assertEquals("Started Reading", offer()?.text)
    }

    @Test
    fun `an activity that is gone cannot be named`() = runTest {
        tracker.addActivities("Work")
        tracker.select("Work", "09:00:00")
        val snapshot = tracker.store.observe(ALWAYS).first()
        assertNull(undoOffer(snapshot.copy(activities = emptyList())))
    }

    @Test
    fun `the time left goes from all to nothing`() = runTest {
        tracker.addActivities("Work")
        tracker.select("Work", "09:00:00")
        val offer = checkNotNull(offer())
        val start = tracker.clock.now()
        assertEquals(1f, offer.partLeft(start))
        assertEquals(0.4f, offer.partLeft(start.plusSeconds(3)))
        assertEquals(Duration.ofSeconds(2), offer.timeLeft(start.plusSeconds(3)))
        assertEquals(0f, offer.partLeft(start.plusSeconds(9)))
        assertEquals(1f, offer.partLeft(start.minusSeconds(60)), "the clock was set back")
    }
}
