package de.drehtuer.nexttimetracker.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** The days from [first] to [last], both included. */
data class DateRange(val first: LocalDate, val last: LocalDate) {
    init {
        require(first <= last) { "$last is before $first" }
    }

    operator fun contains(date: LocalDate): Boolean = date in first..last
}

/** A unit of the calendar. Weeks begin on Monday. */
enum class CalendarUnit {
    DAY,
    WEEK,
    MONTH,
    YEAR,
    ;

    /** The day, week, month or year that contains [date]. */
    fun around(date: LocalDate): DateRange = when (this) {
        DAY -> DateRange(date, date)

        WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .let { DateRange(it, it.plusWeeks(1).minusDays(1)) }

        MONTH -> DateRange(date.withDayOfMonth(1), date.with(TemporalAdjusters.lastDayOfMonth()))

        YEAR -> DateRange(date.withDayOfYear(1), date.with(TemporalAdjusters.lastDayOfYear()))
    }
}

/** The lengths a period of the statistics can have, apart from a free range, and the [step] it is divided into. */
enum class PeriodLength(val unit: CalendarUnit, val step: CalendarUnit) {
    WEEK(CalendarUnit.WEEK, CalendarUnit.DAY),
    MONTH(CalendarUnit.MONTH, CalendarUnit.DAY),
    YEAR(CalendarUnit.YEAR, CalendarUnit.MONTH),
}

/** The period that the user chose for the statistics. */
sealed interface PeriodChoice {
    /** The week, month or year that contains [date]. Without a [date] it is the current one, and follows midnight. */
    data class Calendar(val length: PeriodLength, val date: LocalDate? = null) : PeriodChoice

    data class Range(val days: DateRange) : PeriodChoice
}

/** The days that are shown. */
fun PeriodChoice.days(today: LocalDate): DateRange = when (this) {
    // The clock may have been set to before the chosen date. The future is not offered, so it counts as today.
    is PeriodChoice.Calendar -> length.unit.around(minOf(date ?: today, today))

    is PeriodChoice.Range -> days
}

/** The period before this one, or null for a free range, which has none. */
fun PeriodChoice.previous(today: LocalDate): PeriodChoice? = when (this) {
    is PeriodChoice.Calendar -> calendarPeriod(length, days(today).first.minusDays(1), today)
    is PeriodChoice.Range -> null
}

/** The period after this one, or null if it would begin in the future, and for a free range. */
fun PeriodChoice.next(today: LocalDate): PeriodChoice? = when (this) {
    is PeriodChoice.Calendar ->
        days(today).last.plusDays(1).takeIf { it <= today }?.let { calendarPeriod(length, it, today) }

    is PeriodChoice.Range -> null
}

/** What is shown after a change to [length]: the current period if today was shown, otherwise where this one begins. */
fun PeriodChoice.withLength(length: PeriodLength, today: LocalDate): PeriodChoice.Calendar {
    val shown = days(today)
    return calendarPeriod(length, if (today in shown) today else shown.first, today)
}

/** The range from [first] to [last], or null if it is not allowed: it ends before it begins, or in the future. */
fun rangeChoice(first: LocalDate, last: LocalDate, today: LocalDate): PeriodChoice.Range? =
    if (first <= last && last <= today) PeriodChoice.Range(DateRange(first, last)) else null

/**
 * The period that contains [date]. The current one is chosen without its date, so that it follows midnight, and a past
 * one with its first day, so that the same period is always the same choice.
 */
private fun calendarPeriod(length: PeriodLength, date: LocalDate, today: LocalDate) =
    PeriodChoice.Calendar(length, length.unit.around(date).first.takeIf { it < length.unit.around(today).first })

/** What the graph divides the period into. */
val PeriodChoice.step: CalendarUnit
    get() = when (this) {
        is PeriodChoice.Calendar -> length.step
        is PeriodChoice.Range -> stepOfRange(days)
    }

/** One step of the graph. It is not [whole] if a part of its week, month or year is outside of the period. */
data class PeriodStep(val days: DateRange, val whole: Boolean)

/** Divides the period into the steps of its graph, in order. */
fun PeriodChoice.steps(today: LocalDate): List<PeriodStep> {
    val period = days(today)
    return generateSequence(step.around(period.first)) { step.around(it.last.plusDays(1)) }
        .takeWhile { it.first <= period.last }
        .map { PeriodStep(DateRange(maxOf(it.first, period.first), minOf(it.last, period.last)), it.isWithin(period)) }
        .toList()
}

private fun DateRange.isWithin(other: DateRange) = first in other && last in other

private const val MOST_DAYS = 31
private const val MOST_DAYS_IN_WEEKS = 182
private const val MOST_YEARS_IN_MONTHS = 3L

private fun stepOfRange(days: DateRange): CalendarUnit {
    val number = ChronoUnit.DAYS.between(days.first, days.last) + 1
    return when {
        number <= MOST_DAYS -> CalendarUnit.DAY
        number <= MOST_DAYS_IN_WEEKS -> CalendarUnit.WEEK
        days.last < days.first.plusYears(MOST_YEARS_IN_MONTHS) -> CalendarUnit.MONTH
        else -> CalendarUnit.YEAR
    }
}
