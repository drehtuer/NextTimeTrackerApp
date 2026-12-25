package de.drehtuer.nexttimetracker.importing

import de.drehtuer.nexttimetracker.domain.ImportFile
import de.drehtuer.nexttimetracker.domain.ImportPlan
import de.drehtuer.nexttimetracker.domain.Minute
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What a number of the import counts. */
data class CountRow(val text: String, val number: Int)

/** The records that are not imported as they are in the file, without the cases that did not occur. */
fun notImportedRows(plan: ImportPlan): List<CountRow> = listOf(
    CountRow("Shortened, time partly tracked already", plan.counts.shortened),
    CountRow("Left out, time tracked already", plan.counts.covered),
    CountRow("Merged with a record of the same activity", plan.counts.merged),
    CountRow("Time occurs twice, may be an hour off", plan.counts.timeOccursTwice),
    CountRow("Shorter than a minute", plan.fileCounts.tooShort),
    CountRow("In the future", plan.counts.inFuture),
    CountRow("Cannot be read", plan.fileCounts.unreadable),
    CountRow("Comment is not imported", plan.fileCounts.withComment),
    CountRow("Tags are not imported", plan.fileCounts.withTags),
).filter { it.number > 0 }

private val DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

/** The days of the records to add, such as "From 1 March 2025 to 5 February 2027". Null if there are none. */
fun periodText(plan: ImportPlan, zone: ZoneId): String? {
    val first = plan.records.minOfOrNull { it.start } ?: return null
    // A record that ends at midnight has no time on the next day.
    val last = plan.records.mapNotNull { it.end }.maxOf { Minute(it.value - 1) }
    return listOf(first, last).map { DATE.format(it.toInstant().atZone(zone)) }
        .let { (from, to) -> "From $from to $to" }
}

/** Null if all times in the file say what they mean. */
fun localTimesText(file: ImportFile): String? =
    if (file.hasLocalTimes) "Times are read as local times in ${file.zone.id}." else null

const val NEVER_IMPORTED = "Categories, goals and settings are not imported. " +
    "An activity that is still running in SimpleTimeTracker is not in its files."

/** What went wrong, and what can be done about it. */
data class FailureTexts(val title: String, val text: String)

fun failureTexts(reason: ImportFailure): FailureTexts = when (reason) {
    ImportFailure.UNREADABLE -> FailureTexts("The file could not be read", "Choose it again in the settings.")

    ImportFailure.OTHER_KIND -> FailureTexts(
        "This file cannot be imported",
        "Choose a backup or CSV file from SimpleTimeTracker.",
    )

    ImportFailure.NOT_WRITTEN -> FailureTexts("The import failed.", "Nothing was changed.")
}
