package de.drehtuer.nexttimetracker.statistics

import de.drehtuer.nexttimetracker.domain.DateRange
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.rangeChoice
import java.time.LocalDate

/** A range while the user chooses it. [choosesLast] says which of the two days the calendar is for. */
data class RangeDraft(
    val first: LocalDate,
    val last: LocalDate?,
    val today: LocalDate,
    val choosesLast: Boolean = false,
) {
    /** The day that is marked in the calendar. */
    val chosen: LocalDate? get() = if (choosesLast) last else first

    /** Null as long as the range is not complete. */
    val choice: PeriodChoice.Range? get() = last?.let { rangeChoice(first, it, today) }

    fun canChoose(date: LocalDate): Boolean = date <= today && (!choosesLast || date >= first)

    /** After the first day, the last one is next. It is empty if it would be before the first. */
    fun choose(date: LocalDate): RangeDraft = if (choosesLast) {
        copy(last = date)
    } else {
        copy(
            first = date,
            last = last?.takeIf {
                it >= date
            },
            choosesLast = true,
        )
    }

    fun toSaved(): List<String> =
        listOf(first.toString(), last?.toString().orEmpty(), today.toString(), choosesLast.toString())

    companion object {
        /** Begins with the period that is shown, without its days in the future. */
        fun of(shown: DateRange, today: LocalDate) = RangeDraft(shown.first, minOf(shown.last, today), today)

        fun ofSaved(saved: List<String>): RangeDraft {
            val (first, last, today) = saved
            return RangeDraft(
                LocalDate.parse(first),
                last.takeIf(String::isNotEmpty)?.let(LocalDate::parse),
                LocalDate.parse(today),
                choosesLast = saved.last().toBoolean(),
            )
        }
    }
}
