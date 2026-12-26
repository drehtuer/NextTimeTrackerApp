package de.drehtuer.nexttimetracker.statistics

import de.drehtuer.nexttimetracker.domain.CalendarUnit
import de.drehtuer.nexttimetracker.domain.DateRange
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.PeriodLength
import de.drehtuer.nexttimetracker.domain.step
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One way to label the steps: with [texts], one for each step, of which every [every]-th is shown. */
data class LabelChoice(val texts: List<String>, val every: Int)

/** A label below the step with the number [step], from [left] on. */
data class PlacedLabel(val step: Int, val text: String, val left: Float)

/** A pattern for the first day of a step, and how many steps are between two labels, the most detailed one first. */
private typealias Labelling = List<Pair<String, Int>>

private val DAYS_OF_WEEK: Labelling = listOf("EEE" to 1, "EEEEE" to 1)
private val DAYS_OF_MONTH: Labelling = listOf(1, 7, 14).map { "d" to it }
private val DAYS_OF_RANGE: Labelling = listOf(1, 2, 7, 14).map { "d MMM" to it }
private val WEEKS: Labelling = listOf(1, 2, 4, 8, 16).map { "d MMM" to it }
private val MONTHS_OF_YEAR: Labelling = listOf(1, 3, 6).map { "MMM" to it }
private val MONTHS_OF_RANGE: Labelling = listOf(1, 3, 6, 12, 24).map { "MMM yy" to it }
private val YEARS: Labelling = listOf(1, 2, 5, 10).map { "yyyy" to it }

private fun labellingOf(choice: PeriodChoice): Labelling {
    val length = (choice as? PeriodChoice.Calendar)?.length
    return when (choice.step) {
        CalendarUnit.DAY -> when (length) {
            null -> DAYS_OF_RANGE
            PeriodLength.WEEK -> DAYS_OF_WEEK
            else -> DAYS_OF_MONTH
        }

        CalendarUnit.WEEK -> WEEKS

        CalendarUnit.MONTH -> if (length == null) MONTHS_OF_RANGE else MONTHS_OF_YEAR

        CalendarUnit.YEAR -> YEARS
    }
}

/** The ways to label the [steps] of [choice], the most detailed one first. */
fun labelChoices(choice: PeriodChoice, steps: List<DateRange>): List<LabelChoice> =
    labellingOf(choice).map { (pattern, every) ->
        val format = DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)
        LabelChoice(steps.map { it.first.format(format) }, every)
    }

/**
 * The first of [choices] whose labels are at least [gap] apart, or else only the label of the first step. They are
 * centred below their steps, but stay within the [width] of all steps. [measure] gives the width of a text.
 */
fun placeLabels(choices: List<LabelChoice>, width: Float, gap: Float, measure: (String) -> Float): List<PlacedLabel> {
    fun place(choice: LabelChoice, steps: Iterable<Int>) = steps.map { step ->
        val text = choice.texts[step]
        val room = (width - measure(text)).coerceAtLeast(0f)
        val centre = width * (step + HALF) / choice.texts.size
        PlacedLabel(step, text, (centre - measure(text) / 2).coerceIn(0f, room))
    }
    return choices.asSequence()
        .map { place(it, it.texts.indices step it.every) }
        .firstOrNull { labels ->
            labels.zipWithNext().all { (one, next) -> next.left - one.left >= measure(one.text) + gap }
        }
        ?: place(choices.first(), listOf(0))
}

private const val HALF = 0.5f
