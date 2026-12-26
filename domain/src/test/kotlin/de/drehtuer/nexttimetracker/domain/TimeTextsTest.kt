package de.drehtuer.nexttimetracker.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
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
        assertEquals("999 h 59 min", durationText(59_999))
        assertEquals("1,000 h", durationText(60_000))
        assertEquals("2,825 h 6 min", durationText(169_506))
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

    private val today = LocalDate.parse("2027-03-01")

    private fun names(date: String) = LocalDate.parse(date).let { dayName(it, today) to dayDate(it, today) }

    @Test
    fun `Two days ago`() {
        assertEquals("Today" to "Mon, 1 March", names("2027-03-01"))
        assertEquals("Yesterday" to "Sun, 28 February", names("2027-02-28"))
        assertEquals("Saturday" to "27 February", names("2027-02-27"))
    }

    @Test
    fun `Another year`() {
        assertEquals("Thursday" to "31 December 2026", names("2026-12-31"))
        assertEquals("Thu, 31 December 2026", dateText(LocalDate.parse("2026-12-31"), today))
        assertEquals("Sat, 27 February", dateText(LocalDate.parse("2027-02-27"), today))
    }

    @Test
    fun `yesterday can be in another year`() {
        val newYear = LocalDate.parse("2027-01-01")
        assertEquals("Yesterday", dayName(newYear.minusDays(1), newYear))
        assertEquals("Thu, 31 December 2026", dayDate(newYear.minusDays(1), newYear))
    }

    @Test
    fun `an entered time is marked once it is known which one is meant`() {
        val repeated = EnteredTime(LocalDateTime.parse("2027-10-31T02:30"))
        assertEquals("02:30", timeText(repeated, BERLIN))
        assertEquals("02:30 summer time", timeText(repeated.copy(occurrence = Occurrence.FIRST), BERLIN))
        assertEquals("02:30 standard time", timeText(repeated.copy(occurrence = Occurrence.SECOND), BERLIN))
        assertEquals("09:05", timeText(EnteredTime(LocalDateTime.parse("2027-03-01T09:05")), BERLIN))
        assertEquals("02:30", timeText(EnteredTime(LocalDateTime.parse("2027-03-28T02:30")), BERLIN))
    }
}
