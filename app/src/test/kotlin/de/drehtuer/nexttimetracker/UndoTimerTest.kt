package de.drehtuer.nexttimetracker

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.nexttimetracker.data.openTrackerStore
import de.drehtuer.nexttimetracker.domain.ALWAYS
import de.drehtuer.nexttimetracker.domain.Activities
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.ActivityInput
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.Clock
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.FakeClock
import de.drehtuer.nexttimetracker.domain.FakeTrackerStore
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.TrackerStore
import de.drehtuer.nexttimetracker.domain.Tracking
import de.drehtuer.nexttimetracker.domain.minute
import java.time.Instant
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Without the application of the app, whose own timer would commit in the same database, by the clock of the computer.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class UndoTimerTest {
    /** Runs with the virtual time of a test. [offsetMs] sets it, as a user sets the clock of the phone. */
    private class VirtualClock(private val scheduler: TestCoroutineScheduler) : Clock {
        var offsetMs = 0L

        override fun now(): Instant = START.plusMillis(scheduler.currentTime + offsetMs)

        override fun zone(): ZoneId = BERLIN

        override val changes: Flow<ClockReading> = emptyFlow()
    }

    private val fakeStore = FakeTrackerStore()

    private suspend fun TrackerStore.add(name: String) =
        transaction { insertActivity(Activity(NOT_STORED, name, "blue", "star")) }

    private fun TestScope.startTimer(clock: Clock): Tracking {
        val tracking = Tracking(fakeStore, clock)
        backgroundScope.launch { UndoTimer(fakeStore, tracking, clock).run() }
        return tracking
    }

    @Test
    fun `it commits when the undo time is over`() = runTest {
        val work = fakeStore.add("Work")
        startTimer(VirtualClock(testScheduler)).select(work)

        advanceTimeBy(4_999)
        assertNotNull(fakeStore.pending)

        advanceTimeBy(2)
        assertNull(fakeStore.pending)
        assertEquals(1, fakeStore.records.size)
    }

    @Test
    fun `another selection starts the undo time anew`() = runTest {
        val (work, lunch) = listOf(fakeStore.add("Work"), fakeStore.add("Lunch"))
        val tracking = startTimer(VirtualClock(testScheduler))
        tracking.select(work)
        advanceTimeBy(4_000)
        tracking.select(lunch)

        advanceTimeBy(4_999)
        assertEquals(lunch, fakeStore.pending?.activityId)

        advanceTimeBy(2)
        assertEquals(listOf(lunch), fakeStore.records.map { it.activityId })
    }

    @Test
    fun `after undo there is nothing to commit`() = runTest {
        val work = fakeStore.add("Work")
        val tracking = startTimer(VirtualClock(testScheduler))
        tracking.select(work)
        advanceTimeBy(1_000)
        tracking.undo()

        advanceTimeBy(10_000)
        assertEquals(emptyList(), fakeStore.records)
    }

    @Test
    fun `it waits longer if the clock was set back a little, and commits if it was set to before the selection`() =
        runTest {
            val work = fakeStore.add("Work")
            val clock = VirtualClock(testScheduler)
            val tracking = startTimer(clock)
            tracking.select(work)
            advanceTimeBy(3_000)
            clock.offsetMs = -2_000
            advanceTimeBy(3_000)
            assertNotNull(fakeStore.pending)
            advanceTimeBy(2_000)
            assertNull(fakeStore.pending)

            tracking.select(work)
            runCurrent()
            clock.offsetMs = -60_000
            advanceTimeBy(5_001)
            assertNull(fakeStore.pending)
        }

    /** The scenario "App ends within the undo time" of the `time-tracking` spec, with the real database. */
    @Test
    fun `App ends within the undo time`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clock = FakeClock("2027-03-01T09:00:00", BERLIN)
        val before = openTrackerStore(context)
        Tracking(before, clock).select(before.add("Work"))

        clock.setTo("2027-03-01T14:30:00")
        val after = openTrackerStore(context)
        val timer = launch { UndoTimer(after, Tracking(after, clock), clock).run() }
        val snapshot = withTimeout(10_000) { after.observe(ALWAYS).first { it.pending == null } }
        timer.cancel()

        assertEquals(minute("2027-03-01T09:00"), snapshot.records.single().start)
        assertNull(snapshot.records.single().end)
    }

    @Test
    fun `renaming an activity leaves the selection pending`() = runBlocking {
        val store = openTrackerStore(ApplicationProvider.getApplicationContext())
        val clock = FakeClock("2027-03-01T09:00:00", BERLIN)
        val work = store.add("Work")
        Tracking(store, clock).select(work)

        Activities(store, clock).edit(work, ActivityInput("Job", "red", "star"))

        val snapshot = store.observe(ALWAYS).first()
        assertEquals("Job", snapshot.activities.single().name)
        assertEquals(work, snapshot.pending?.activityId)
        assertEquals(emptyList(), snapshot.records)
    }

    private companion object {
        val START: Instant = Instant.parse("2027-03-01T08:00:00Z")
    }
}
