package de.drehtuer.nexttimetracker.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

/** The only source of the time and the time zone in this module. */
interface Clock {
    fun now(): Instant

    fun zone(): ZoneId

    /**
     * Emits the current minute and time zone at once, and again whenever one of them changes. Without a collector it
     * does no work.
     */
    val changes: Flow<ClockReading>
}

data class ClockReading(val minute: Minute, val zone: ZoneId) {
    val date: LocalDate get() = minute.toInstant().atZone(zone).toLocalDate()
}

/** The time and the time zone in which something happens. */
data class Moment(val instant: Instant, val zone: ZoneId) {
    val minute: Minute get() = Minute.of(instant)
}

fun Clock.moment(): Moment = Moment(now(), zone())
