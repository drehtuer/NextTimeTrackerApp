package de.drehtuer.nexttimetracker.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** A clock that only moves when a test moves it. */
class FakeClock(now: Instant, zone: ZoneId) : Clock {
    private val state = MutableStateFlow(now to zone)

    /** [localTime] such as "2027-03-01T09:00:40". */
    constructor(localTime: String, zone: ZoneId) : this(LocalDateTime.parse(localTime).atZone(zone).toInstant(), zone)

    override fun now(): Instant = state.value.first

    override fun zone(): ZoneId = state.value.second

    override val changes: Flow<ClockReading> =
        state.map { (now, zone) -> ClockReading(Minute.of(now), zone) }.distinctUntilChanged()

    fun setTo(localTime: String) {
        state.value = LocalDateTime.parse(localTime).atZone(zone()).toInstant() to zone()
    }

    fun advance(duration: Duration) {
        state.value = now() + duration to zone()
    }

    fun travelTo(zone: ZoneId) {
        state.value = now() to zone
    }
}
