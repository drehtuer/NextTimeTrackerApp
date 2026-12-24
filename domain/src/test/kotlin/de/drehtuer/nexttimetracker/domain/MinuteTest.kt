package de.drehtuer.nexttimetracker.domain

import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class MinuteTest {
    @Test
    fun `seconds are cut off, not rounded`() {
        val nine = Minute.of(Instant.parse("2027-03-01T09:00:00Z"))

        assertEquals(nine, Minute.of(Instant.parse("2027-03-01T09:00:40Z")))
        assertEquals(nine, Minute.of(Instant.parse("2027-03-01T09:00:59.999Z")))
        assertEquals(1, Minute.of(Instant.parse("2027-03-01T09:01:00Z")) - nine)
    }

    @Test
    fun `seconds are cut off before 1970 as well`() {
        assertEquals(Minute(-1), Minute.of(Instant.parse("1969-12-31T23:59:30Z")))
    }

    @Test
    fun `a minute is the instant at its beginning`() {
        val minute = Minute.of(Instant.parse("2027-03-01T09:00:40Z"))

        assertEquals(Instant.parse("2027-03-01T09:00:00Z"), minute.toInstant())
    }

    @Test
    fun `minutes are ordered by time`() {
        assertTrue(Minute(1) < Minute(2))
    }
}
