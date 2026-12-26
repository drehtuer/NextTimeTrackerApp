package de.drehtuer.nexttimetracker.statistics

private const val MOST_LINES = 4
private const val HOUR = 60L
private const val DAY = 24 * HOUR

/** The scale of the graph in minutes. It has a line at 0, and [lines] above it, one [interval] apart. */
data class Scale(val interval: Long, val lines: Int) {
    val end: Long get() = interval * lines
}

/** The smallest round interval that reaches [highest] with few enough lines. */
fun scaleFor(highest: Long): Scale {
    val interval = INTERVALS.first { highest <= it * MOST_LINES }
    return Scale(interval, lines = ((highest + interval - 1) / interval).toInt().coerceAtLeast(1))
}

/** Up to a day they are parts of an hour or of a day, and after that 1, 2 and 5 times 1, 10, 100 and so on days. */
private val INTERVALS: Sequence<Long> =
    listOf(1L, 5L, 10L, 15L, 30L, HOUR, 2 * HOUR, 3 * HOUR, 6 * HOUR, 12 * HOUR).asSequence() +
        generateSequence(DAY) { it * 10 }.flatMap { listOf(it, 2 * it, 5 * it) }
