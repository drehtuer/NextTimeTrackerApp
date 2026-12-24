package de.drehtuer.nexttimetracker.domain

import java.time.Instant

private const val SECONDS_PER_MINUTE = 60L

/** A whole minute since the epoch, in UTC. Starts and ends are kept in this unit, so a duration is a subtraction. */
@JvmInline
value class Minute(val value: Long) : Comparable<Minute> {
    override fun compareTo(other: Minute): Int = value.compareTo(other.value)

    /** The number of minutes from [other] to this one. */
    operator fun minus(other: Minute): Long = value - other.value

    fun toInstant(): Instant = Instant.ofEpochSecond(value * SECONDS_PER_MINUTE)

    companion object {
        /** Cuts off the seconds. Rounds down before 1970 too. */
        fun of(instant: Instant): Minute = Minute(Math.floorDiv(instant.epochSecond, SECONDS_PER_MINUTE))
    }
}

/** The time from [start] up to, but not including, [end]. */
data class MinuteRange(val start: Minute, val end: Minute)
