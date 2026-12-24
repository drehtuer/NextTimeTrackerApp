package de.drehtuer.nexttimetracker.domain

import java.time.Duration
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClockTest {
    private val clock = FakeClock("2027-03-01T09:00:40", BERLIN)

    @Test
    fun `a moment is the time and time zone of the clock, and its minute has no seconds`() {
        val moment = clock.moment()

        assertEquals(Moment(clock.now(), BERLIN), moment)
        assertEquals(minute("2027-03-01T09:00"), moment.minute)
    }

    @Test
    fun `the fake emits when the minute or the time zone changes`() = runTest {
        val seen = mutableListOf<ClockReading>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { clock.changes.toList(seen) }

        clock.advance(Duration.ofSeconds(10))
        clock.advance(Duration.ofSeconds(10))
        clock.travelTo(LONDON)
        clock.setTo("2027-03-01T10:00:00")

        assertEquals(
            listOf(
                ClockReading(minute("2027-03-01T09:00"), BERLIN),
                ClockReading(minute("2027-03-01T09:01"), BERLIN),
                ClockReading(minute("2027-03-01T09:01"), LONDON),
                ClockReading(minute("2027-03-01T10:00", LONDON), LONDON),
            ),
            seen,
        )
    }
}
