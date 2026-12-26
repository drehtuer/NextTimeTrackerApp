package de.drehtuer.nexttimetracker.statistics

import de.drehtuer.nexttimetracker.domain.CalendarUnit
import de.drehtuer.nexttimetracker.domain.DateRange
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.PeriodLength
import de.drehtuer.nexttimetracker.domain.dateText
import de.drehtuer.nexttimetracker.domain.days
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.util.Locale

private fun LocalDate.text(pattern: String): String = format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))

/** " 2026", or nothing in the current year. */
private fun yearOf(date: LocalDate, today: LocalDate) = if (date.year == today.year) "" else " ${date.year}"

/** The name of a period or of a step, such as "1 – 7 March", "December 2026" or "Sat, 16 January". */
fun nameOf(days: DateRange, unit: CalendarUnit?, today: LocalDate): String {
    val (first, last) = days
    val isWhole = unit?.around(first) == days
    return when {
        first == last -> dateText(first, today)
        isWhole && unit == CalendarUnit.MONTH -> first.text("MMMM") + yearOf(first, today)
        isWhole && unit == CalendarUnit.YEAR -> first.year.toString()
        first.year != last.year -> "${first.text(SHORT_WITH_YEAR)} – ${last.text(SHORT_WITH_YEAR)}"
        first.month == last.month -> "${first.dayOfMonth} – ${last.text("d MMMM")}${yearOf(last, today)}"
        else -> "${first.text(SHORT)} – ${last.text(SHORT)}${yearOf(last, today)}"
    }
}

private const val SHORT = "d MMM"
private const val SHORT_WITH_YEAR = "d MMM yyyy"

fun PeriodChoice.name(today: LocalDate): String =
    nameOf(days(today), (this as? PeriodChoice.Calendar)?.length?.unit, today)

/** What stands below [name], such as "This week", "Week 53" or "31 days". */
fun PeriodChoice.explanation(today: LocalDate): String {
    val days = days(today)
    return when (this) {
        is PeriodChoice.Range -> daysText(days)

        is PeriodChoice.Calendar -> when {
            today in days -> "This ${length.word}"
            days.last.plusDays(1) == length.unit.around(today).first -> "Last ${length.word}"
            length == PeriodLength.WEEK -> "Week ${days.first.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"
            else -> daysText(days)
        }
    }
}

private fun daysText(days: DateRange): String {
    val number = ChronoUnit.DAYS.between(days.first, days.last) + 1
    return if (number == 1L) "1 day" else "%,d days".format(Locale.ENGLISH, number)
}

/** For texts such as "Previous week". */
val PeriodLength.word: String get() = unit.word

val CalendarUnit.word: String get() = name.lowercase(Locale.ROOT)

/** For texts such as "Whole range". */
val PeriodChoice.word: String
    get() = when (this) {
        is PeriodChoice.Calendar -> length.word
        is PeriodChoice.Range -> "range"
    }
