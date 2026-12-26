package de.drehtuer.nexttimetracker.statistics

import java.time.LocalDate

/** Stands for untracked time where activities have their ID. */
const val UNTRACKED = -1L

/** How the user looks at a period. Ends when the statistics are closed. */
data class StatisticsView(
    val showsLines: Boolean = false,
    /** The IDs of activities, or [UNTRACKED]. */
    val hidden: Set<Long> = emptySet(),
    /** The first day of the selected step. */
    val selected: LocalDate? = null,
) {
    fun toggle(id: Long) = copy(hidden = if (id in hidden) hidden - id else hidden + id)

    /** Hides all others of [all], also those without time in this period, as another one can have them. */
    fun showOnly(id: Long, all: Set<Long>) = copy(hidden = all - id)

    fun showAll() = copy(hidden = emptySet())

    /** Selecting the same step again returns to the whole period. */
    fun select(step: LocalDate) = copy(selected = step.takeIf { it != selected })

    fun close() = copy(selected = null)

    /** The state of the screen that Android keeps. */
    fun toSaved(): List<String> =
        listOf(showsLines.toString(), hidden.joinToString(SEPARATOR), selected?.toString().orEmpty())

    companion object {
        private const val SEPARATOR = ","

        fun ofSaved(saved: List<String>): StatisticsView {
            val (lines, hidden, selected) = saved
            return StatisticsView(
                lines.toBoolean(),
                hidden.split(SEPARATOR).filter(String::isNotEmpty).map(String::toLong).toSet(),
                selected.takeIf(String::isNotEmpty)?.let(LocalDate::parse),
            )
        }
    }
}
