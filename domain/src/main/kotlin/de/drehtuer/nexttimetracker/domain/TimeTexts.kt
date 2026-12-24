package de.drehtuer.nexttimetracker.domain

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MINUTES_PER_HOUR = 60
private val CLOCK_TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

/** A duration such as "45 min", "3 h" or "1 h 15 min". */
fun durationText(minutes: Long): String {
    val hours = minutes / MINUTES_PER_HOUR
    val rest = minutes % MINUTES_PER_HOUR
    return when {
        hours == 0L -> "$rest min"
        rest == 0L -> "$hours h"
        else -> "$hours h $rest min"
    }
}

/**
 * The local time in [zone], such as "09:00". In an hour that occurs twice, it says which one is meant: "02:30 summer
 * time".
 */
fun timeText(minute: Minute, zone: ZoneId): String {
    val time = minute.toInstant().atZone(zone)
    val mark = repeatedHourText(time.toLocalDateTime(), time.offset, zone)
    return listOfNotNull(CLOCK_TIME.format(time), mark).joinToString(" ")
}

/** Which of the two occurrences of [time] has [offset], or null if it only occurs once. */
fun repeatedHourText(time: LocalDateTime, offset: ZoneOffset, zone: ZoneId): String? {
    val offsets = zone.rules.getValidOffsets(time)
    if (offsets.size < 2) return null
    val inSummerTime = offsets.map { zone.rules.isDaylightSavings(time.toInstant(it)) }
    return when {
        // The clocks were set back for another reason than the end of summer time.
        inSummerTime.distinct().size == 1 -> "UTC$offset"
        zone.rules.isDaylightSavings(time.toInstant(offset)) -> "summer time"
        else -> "standard time"
    }
}
