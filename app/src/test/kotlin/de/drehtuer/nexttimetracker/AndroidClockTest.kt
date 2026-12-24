package de.drehtuer.nexttimetracker

import android.app.Application
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.LONDON
import de.drehtuer.nexttimetracker.domain.moment
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.TimeZone
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AndroidClockTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private var time = Instant.parse("2027-03-01T09:00:40Z")
    private val clock = AndroidClock(app) { time.toEpochMilli() }
    private val zoneBefore = TimeZone.getDefault()
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val seen = mutableListOf<ClockReading>()

    @Before
    fun setUp() = TimeZone.setDefault(TimeZone.getTimeZone(BERLIN))

    @After
    fun tearDown() {
        scope.cancel()
        TimeZone.setDefault(zoneBefore)
    }

    private fun broadcast(action: String) {
        app.sendBroadcast(Intent(action))
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun reading(zone: ZoneId = BERLIN) = ClockReading(clock.moment().minute, zone)

    private fun receivers() = shadowOf(app).registeredReceivers.count {
        it.intentFilter.hasAction(Intent.ACTION_TIME_TICK)
    }

    @Test
    fun `it emits when the minute or the time zone changes`() {
        val expected = mutableListOf(reading())
        scope.launch { clock.changes.toList(seen) }
        assertEquals(expected, seen)

        time += Duration.ofMinutes(1)
        broadcast(Intent.ACTION_TIME_TICK)
        expected += reading()
        assertEquals(expected, seen)

        TimeZone.setDefault(TimeZone.getTimeZone(LONDON))
        broadcast(Intent.ACTION_TIMEZONE_CHANGED)
        expected += reading(LONDON)
        assertEquals(expected, seen)

        time += Duration.ofHours(5)
        broadcast(Intent.ACTION_TIME_CHANGED)
        expected += reading(LONDON)
        assertEquals(expected, seen)
    }

    @Test
    fun `by default it is the time and time zone of the phone`() {
        val before = System.currentTimeMillis()
        val moment = AndroidClock(app).moment()

        assertTrue(moment.instant.toEpochMilli() in before..System.currentTimeMillis())
        assertEquals(BERLIN, moment.zone)
    }

    @Test
    fun `it does not emit when nothing has changed`() {
        scope.launch { clock.changes.toList(seen) }

        broadcast(Intent.ACTION_TIME_TICK)

        assertEquals(1, seen.size)
    }

    @Test
    fun `without a collector it does no work`() {
        val collecting = scope.launch { clock.changes.toList(seen) }
        assertEquals(1, receivers())

        collecting.cancel()

        assertEquals(0, receivers())
    }
}
