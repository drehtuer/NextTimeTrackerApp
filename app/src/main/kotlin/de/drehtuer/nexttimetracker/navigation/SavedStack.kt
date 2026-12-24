package de.drehtuer.nexttimetracker.navigation

import de.drehtuer.nexttimetracker.domain.Minute
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.RecordTarget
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
        )
        Screen.ActivityList -> "activities"
        is Screen.ActivityForm -> words("activity", screen.state, screen.activityId)
        Screen.Settings -> "settings"
    }
}

private fun words(vararg words: Any?) = words.filterNotNull().joinToString(" ")

private fun RecordTarget.words(): String = when (this) {
    RecordTarget.New -> "new"
    is RecordTarget.Stored -> words("stored", recordId)
    is RecordTarget.RunningOf -> words("running", activityId)
}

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
        "settings" -> Screen.Settings
        else -> throw IllegalArgumentException("unknown screen: $line")
    }
}

private fun recordFormOf(state: RecordFormState, words: List<String>): Screen.RecordForm {
    val numbers = words.drop(1).map(String::toLong)
    return when (words[0]) {
        "new" -> {
            val times = if (numbers.isEmpty()) null else MinuteRange(Minute(numbers[0]), Minute(numbers[1]))
            Screen.RecordForm(RecordTarget.New, times, state)
        }

        "stored" -> Screen.RecordForm(RecordTarget.Stored(numbers[0]), null, state)
        "running" -> Screen.RecordForm(RecordTarget.RunningOf(numbers[0]), null, state)
        else -> throw IllegalArgumentException("unknown record: $words")
    }
}
