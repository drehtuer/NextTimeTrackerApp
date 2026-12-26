package de.drehtuer.nexttimetracker.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MINUTES_PER_HOUR = 60
private val CLOCK_TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

private fun LocalDate.format(pattern: String): String = format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))

/** "Today", "Yesterday" or the weekday, such as "Saturday". */
fun dayName(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> date.format("EEEE")
}

/** What stands below [dayName]: a date that only has the weekday if the name does not have it. */
fun dayDate(date: LocalDate, today: LocalDate): String =
    if (date < today.minusDays(1)) dateWithYear("d MMMM", date, today) else dateText(date, today)

/** A date such as "Mon, 1 March", with the year if it is not the current one. */
fun dateText(date: LocalDate, today: LocalDate): String = dateWithYear("EEE, d MMMM", date, today)

private fun dateWithYear(pattern: String, date: LocalDate, today: LocalDate) =
    date.format(if (date.year == today.year) pattern else "$pattern yyyy")

/** A duration such as "45 min", "3 h", "1 h 15 min" or "2,190 h". */
fun durationText(minutes: Long): String {
    val hours = "%,d h".format(Locale.ENGLISH, minutes / MINUTES_PER_HOUR)
    val rest = minutes % MINUTES_PER_HOUR
    return when {
        minutes < MINUTES_PER_HOUR -> "$rest min"
        rest == 0L -> hours
        else -> "$hours $rest min"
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

/** What the user entered, such as "09:00", or "02:30 summer time" if it occurs twice and one of them is chosen. */
fun timeText(entered: EnteredTime, zone: ZoneId): String {
    val mark = entered.offsetIn(zone)?.let { repeatedHourText(entered.dateTime, it, zone) }
    return listOfNotNull(CLOCK_TIME.format(entered.dateTime), mark).joinToString(" ")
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
