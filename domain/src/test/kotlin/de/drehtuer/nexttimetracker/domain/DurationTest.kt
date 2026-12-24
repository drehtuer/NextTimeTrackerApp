package de.drehtuer.nexttimetracker.domain

import java.time.ZoneId
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/**
 * The scenarios of the `time-tracking` spec under "Durations are elapsed time" and "Clock set back", tracked from the
 * selection to the record.
 */
class DurationTest {
    private val clock = FakeClock("2027-01-01T00:00:00", BERLIN)
    private val store = FakeTrackerStore()
    private val tracking = Tracking(store, clock)

    /** Tracks one activity between two local times, and returns its record. */
    private suspend fun track(from: String, to: String, endZone: ZoneId = BERLIN): TimeRecord {
        store.transaction { setSettings(Settings(undoTime = UndoTime.OFF)) }
        val sleep = store.transaction { insertActivity(Activity(NOT_STORED, "Sleep", "blue", "bed")) }
        clock.setTo(from)
        tracking.select(sleep)
        clock.travelTo(endZone)
        clock.setTo(to)
        tracking.select(sleep)
        return store.records.single()
    }

    private suspend fun minutesOf(from: String, to: String, endZone: ZoneId = BERLIN) =
        track(from, to, endZone).durationAt(clock.moment().minute)

    @Test
    fun `Over midnight`() = runTest {
        assertEquals(8 * 60L, minutesOf("2027-03-01T23:00:00", "2027-03-02T07:00:00"))
    }

    @Test
    fun `Clocks go forward`() = runTest {
        assertEquals(7 * 60L, minutesOf("2027-03-27T23:00:00", "2027-03-28T07:00:00"))
    }

    @Test
    fun `Clocks go back`() = runTest {
        assertEquals(9 * 60L, minutesOf("2027-10-30T23:00:00", "2027-10-31T07:00:00"))
    }

    @Test
    fun `Leap day`() = runTest {
        assertEquals(26 * 60L, minutesOf("2028-02-28T23:00:00", "2028-03-01T01:00:00"))
    }

    @Test
    fun `Time zone change while travelling`() = runTest {
        val record = track("2027-01-15T10:00:00", "2027-01-15T10:00:00", endZone = LONDON)

        assertEquals(60, record.durationAt(clock.moment().minute))
        assertEquals(BERLIN, record.zone)
    }

    @Test
    fun `Restart - a running activity needs no process`() = runTest {
        val record = TimeRecord(1, 1, minute("2027-03-01T09:00"), null, BERLIN)

        assertEquals(120, record.durationAt(minute("2027-03-01T11:00")))
    }

    @Test
    fun `Clock corrected backwards`() = runTest {
        val record = TimeRecord(1, 1, minute("2027-03-01T10:00"), null, BERLIN)

        assertEquals(0, record.durationAt(minute("2027-03-01T09:50")))
    }
}
