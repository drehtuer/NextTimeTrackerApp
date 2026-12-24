package de.drehtuer.nexttimetracker.domain

import java.time.LocalDateTime
import java.time.ZoneId

val BERLIN: ZoneId = ZoneId.of("Europe/Berlin")
val LONDON: ZoneId = ZoneId.of("Europe/London")

/** The minute of a local time such as "2027-03-01T09:00". If it occurs twice, this is the first one. */
fun minute(localTime: String, zone: ZoneId = BERLIN): Minute =
    Minute.of(LocalDateTime.parse(localTime).atZone(zone).toInstant())

/** A range that contains every record. */
val ALWAYS = MinuteRange(Minute(Long.MIN_VALUE), Minute(Long.MAX_VALUE))
