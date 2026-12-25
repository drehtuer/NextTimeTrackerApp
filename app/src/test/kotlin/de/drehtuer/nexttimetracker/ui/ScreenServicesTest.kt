package de.drehtuer.nexttimetracker.ui

import de.drehtuer.nexttimetracker.domain.DayCalculator
import de.drehtuer.nexttimetracker.domain.LONDON
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.domain.minute
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenServicesTest {
    private val tracker = TestTracker()
    private val dispatcher = UnconfinedTestDispatcher()
    private val services =
        ScreenServices(tracker.store, tracker.clock, FakeDocuments(), CoroutineScope(SupervisorJob() + dispatcher))

    @Test
    fun `it shows the pending selection, and offers to undo it`() = runTest(dispatcher) {
        tracker.addActivities("Work")
        tracker.select("Work", "09:00:00")
        val shown = services.observe().first()
        assertEquals(listOf(minute("2027-03-01T09:00")), shown.snapshot.records.map { it.start })
        assertEquals("Started Work", shown.undo?.text)
    }

    @Test
    fun `it follows the data, the minute and the time zone`() = runTest(dispatcher) {
        val seen = mutableListOf<Shown>()
        backgroundScope.launch { services.observe().toList(seen) }
        tracker.addActivities("Work")
        tracker.at("09:01:00")
        tracker.clock.travelTo(LONDON)
        assertEquals(listOf(0, 1, 1, 1), seen.map { it.snapshot.activities.size })
        assertEquals(
            listOf("09:00", "09:00", "09:01", "09:01").map {
                minute("2027-03-01T$it")
            },
            seen.map { it.now.minute },
        )
        assertEquals(LONDON, seen.last().now.zone)
    }

    @Test
    fun `it reads the records of the range that was asked for`() = runTest(dispatcher) {
        tracker.addActivities("Work")
        tracker.select("Work", "09:00:00")
        tracker.waitForUndo()
        tracker.select("Work", "10:00:00")
        tracker.waitForUndo()
        assertEquals(0, services.observe().first().snapshot.records.size)
        val today = services.observe { DayCalculator.rangeOf(LocalDate.parse(TestTracker.DATE), it.zone) }
        assertEquals(1, today.first().snapshot.records.size)
    }

    @Test
    fun `an action is finished although the screen is gone`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        var finished = 0
        val screen = launch {
            services.await {
                gate.await()
                finished++
            }
        }
        services.launch {
            gate.await()
            finished++
        }
        screen.cancel()
        gate.complete(Unit)
        assertEquals(2, finished)
    }

    @Test
    fun `the result of an action comes back, and so does its failure`() = runTest(dispatcher) {
        assertEquals(5, services.await { 5 })
        assertFailsWith<IllegalStateException> { services.await { error("no") } }
    }
}
