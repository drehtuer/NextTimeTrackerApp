package de.drehtuer.nexttimetracker.domain

import java.time.Instant
import java.time.ZoneId
import kotlin.test.assertEquals
import org.junit.jupiter.api.Test

class TimeTextsTest {
    private fun text(instant: String, zone: ZoneId = BERLIN) = timeText(Minute.of(Instant.parse(instant)), zone)

    @Test
    fun `durations have hours and minutes, and leave out what is zero`() {
        assertEquals("0 min", durationText(0))
        assertEquals("45 min", durationText(45))
        assertEquals("3 h", durationText(180))
        assertEquals("1 h 15 min", durationText(75))
        assertEquals("25 h", durationText(1500))
    }

    @Test
    fun `times are local and use 24 hours`() {
        assertEquals("09:05", text("2027-03-01T08:05:00Z"))
        assertEquals("00:00", text("2027-03-01T23:00:00Z"))
        assertEquals("17:30", text("2027-03-01T17:30:00Z", LONDON))
    }

    @Test
    fun `Repeated hour - 31 October 2027 in Berlin`() {
        assertEquals("01:59", text("2027-10-30T23:59:00Z"))
        assertEquals("02:00 summer time", text("2027-10-31T00:00:00Z"))
        assertEquals("02:30 summer time", text("2027-10-31T00:30:00Z"))
        assertEquals("02:00 standard time", text("2027-10-31T01:00:00Z"))
        assertEquals("02:30 standard time", text("2027-10-31T01:30:00Z"))
        assertEquals("03:00", text("2027-10-31T02:00:00Z"))
    }

    @Test
    fun `the hour after a skipped one needs no mark`() {
        assertEquals("01:59", text("2027-03-28T00:59:00Z"))
        assertEquals("03:00", text("2027-03-28T01:00:00Z"))
    }

    @Test
    fun `clocks that go back without summer time are told apart by their offset`() {
        // Moscow changed its standard time from UTC+4 to UTC+3 on 26 October 2014.
        val moscow = ZoneId.of("Europe/Moscow")

        assertEquals("01:30 UTC+04:00", text("2014-10-25T21:30:00Z", moscow))
        assertEquals("01:30 UTC+03:00", text("2014-10-25T22:30:00Z", moscow))
    }
}
