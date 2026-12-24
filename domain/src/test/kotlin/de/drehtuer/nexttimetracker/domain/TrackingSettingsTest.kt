package de.drehtuer.nexttimetracker.domain

import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/** The scenarios of the `time-tracking` spec about the settings. */
class TrackingSettingsTest {
    private val tracker = TestTracker()

    private fun test(block: suspend TestTracker.() -> Unit) = runTest {
        tracker.addActivities("Work", "Travel", "Reading")
        tracker.block()
    }

    private suspend fun TestTracker.start(name: String, time: String) {
        select(name, time)
        waitForUndo()
    }

    @Test
    fun `Turned off while several are running`() = test {
        tracking.setSeveralActivities(true)
        start("Travel", "08:00:00")
        start("Reading", "08:30:00")

        at("09:00:00")
        tracking.setSeveralActivities(false)

        assertEquals(listOf("Travel 08:00-09:00", "Reading 08:30-"), stored)
        assertEquals(false, store.settings.severalActivities)
    }

    @Test
    fun `Turned off when both started in the same minute`() = test {
        tracking.setSeveralActivities(true)
        start("Reading", "08:00:00")
        start("Travel", "08:00:30")

        at("09:00:00")
        tracking.setSeveralActivities(false)

        assertEquals(listOf("Reading 08:00-09:00", "Travel 08:00-"), stored)
    }

    @Test
    fun `the one that started last stays, even if another one was selected later`() = test {
        tracking.setSeveralActivities(true)
        start("Reading", "08:30:00")
        start("Travel", "08:00:00")

        at("09:00:00")
        tracking.setSeveralActivities(false)

        assertEquals(listOf("Travel 08:00-09:00", "Reading 08:30-"), stored)
    }

    @Test
    fun `turned off in the minute in which both started`() = test {
        tracking.setSeveralActivities(true)
        start("Travel", "08:00:00")
        start("Reading", "08:00:20")

        tracking.setSeveralActivities(false)

        assertEquals(listOf("Reading 08:00-"), stored)
    }

    @Test
    fun `turned off while one or none is running`() = test {
        tracking.setSeveralActivities(true)
        tracking.setSeveralActivities(false)
        assertEquals(emptyList(), stored)

        tracking.setSeveralActivities(true)
        start("Travel", "08:00:00")
        tracking.setSeveralActivities(false)
        assertEquals(listOf("Travel 08:00-"), stored)
    }

    @Test
    fun `Setting changed within the undo time`() = test {
        select("Work", "09:00:00")
        at("09:00:02")
        tracking.setSeveralActivities(true)

        assertEquals(listOf("Work 09:00-"), stored)
        assertNull(store.pending)
        assertEquals(true, store.settings.severalActivities)
    }

    @Test
    fun `a selection counts under the setting it was made with`() = test {
        start("Work", "08:00:00")
        select("Travel", "09:00:00")
        tracking.setSeveralActivities(true)

        assertEquals(listOf("Work 08:00-09:00", "Travel 09:00-"), stored)
    }

    @Test
    fun `setting the same value again does not end the undo time`() = test {
        select("Work", "09:00:00")
        tracking.setSeveralActivities(false)

        assertNotNull(store.pending)
    }

    @Test
    fun `a new undo time applies from the next selection on`() = test {
        select("Work", "09:00:00")
        val pending = store.pending
        tracking.setUndoTime(UndoTime.TEN_SECONDS)
        assertEquals(pending, store.pending)

        select("Travel", "10:00:00")
        at("10:00:09")
        tracking.commitExpired()
        assertNotNull(store.pending)

        at("10:00:10")
        tracking.commitExpired()
        assertNull(store.pending)
    }
}
