package de.drehtuer.nexttimetracker.navigation

import de.drehtuer.nexttimetracker.domain.DateRange
import de.drehtuer.nexttimetracker.domain.Minute
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.PeriodLength
import de.drehtuer.nexttimetracker.domain.RecordTarget
import java.net.URLDecoder
import java.net.URLEncoder
import java.time.LocalDate

/** Writes the stack as text for the saved state of the activity, one line for each screen. */
fun ScreenStack.toText(): String = joinToString("\n") { screen ->
    when (screen) {
        is Screen.Day -> words("day", screen.date)
        Screen.Track -> "track"
        is Screen.RecordForm -> words(
            "record",
            screen.state,
            screen.target.words(),
            screen.times?.start?.value,
            screen.times?.end?.value,
            screen.date,
        )
        Screen.ActivityList -> "activities"
        is Screen.ActivityForm -> words("activity", screen.state, screen.activityId)
        is Screen.Statistics -> words("statistics", screen.period.words())
        Screen.Settings -> "settings"
        // Encoded, so that no address can contain a space or a line break.
        is Screen.Import -> words("import", URLEncoder.encode(screen.address, Charsets.UTF_8))
    }
}

private fun words(vararg words: Any?) = words.filterNotNull().joinToString(" ")

private fun RecordTarget.words(): String = when (this) {
    RecordTarget.New -> "new"
    is RecordTarget.Stored -> words("stored", recordId)
    is RecordTarget.RunningOf -> words("running", activityId)
}

private fun PeriodChoice.words(): String = when (this) {
    is PeriodChoice.Calendar -> words(length, date)
    is PeriodChoice.Range -> words(RANGE, days.first, days.last)
}

private const val RANGE = "range"

/** The stack that [text] was written from, or [START] if another version of the app wrote something unknown. */
fun stackOf(text: String): ScreenStack =
    runCatching { text.lines().map(::screenOf) }.getOrNull()?.takeIf { it.first() is Screen.Day } ?: START

private fun screenOf(line: String): Screen {
    val words = line.split(" ")
    return when (words[0]) {
        "day" -> Screen.Day(words.getOrNull(1)?.let(LocalDate::parse))
        "track" -> Screen.Track
        "record" -> recordFormOf(RecordFormState.valueOf(words[1]), words.drop(2))
        "activities" -> Screen.ActivityList
        "activity" -> Screen.ActivityForm(words.getOrNull(2)?.toLong(), ActivityFormState.valueOf(words[1]))
        "statistics" -> Screen.Statistics(periodOf(words.drop(1)))
        "settings" -> Screen.Settings
        "import" -> Screen.Import(URLDecoder.decode(words[1], Charsets.UTF_8))
        else -> throw IllegalArgumentException("unknown screen: $line")
    }
}

private fun periodOf(words: List<String>): PeriodChoice = if (words[0] == RANGE) {
    PeriodChoice.Range(DateRange(LocalDate.parse(words[1]), LocalDate.parse(words[2])))
} else {
    PeriodChoice.Calendar(PeriodLength.valueOf(words[0]), words.getOrNull(1)?.let(LocalDate::parse))
}

private fun recordFormOf(state: RecordFormState, words: List<String>): Screen.RecordForm = when (words[0]) {
    "new" -> newRecordFormOf(state, words.drop(1))
    "stored" -> Screen.RecordForm(RecordTarget.Stored(words[1].toLong()), state = state)
    "running" -> Screen.RecordForm(RecordTarget.RunningOf(words[1].toLong()), state = state)
    else -> throw IllegalArgumentException("unknown record: $words")
}

private fun newRecordFormOf(state: RecordFormState, words: List<String>): Screen.RecordForm {
    val times = if (words.size < 2) null else MinuteRange(Minute(words[0].toLong()), Minute(words[1].toLong()))
    return Screen.RecordForm(RecordTarget.New, times, state, words.singleOrNull()?.let(LocalDate::parse))
}
