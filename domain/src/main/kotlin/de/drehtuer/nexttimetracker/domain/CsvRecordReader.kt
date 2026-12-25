package de.drehtuer.nexttimetracker.domain

import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

// The format is described in docs/architecture.adoc, "Files".
private val HEADER = listOf("activity name", "time started", "time ended")

private const val NAME = 0
private const val START = 1
private const val END = 2
private const val COMMENT = 3
private const val TAGS = 5

private val LOCAL_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss", Locale.ROOT)
    .withResolverStyle(ResolverStyle.STRICT)

/**
 * Reads a CSV file of SimpleTimeTracker. Null if it is something else: it has neither the header nor a single record
 * that can be read.
 */
internal fun readCsvRecords(text: String, zone: ZoneId): ImportFile? {
    val rows = parseCsv(text)
    val hasHeader = rows.firstOrNull()?.take(HEADER.size)?.map { it.trim().lowercase() } == HEADER
    val csvRecords = rows.drop(if (hasHeader) 1 else 0).filter { it != listOf("") }.map(::CsvRecord)

    val ids = csvRecords.map { it.name }.filter { it.isNotEmpty() }.distinct().withIndex()
        .associate { (index, name) -> name to index.toLong() }
    val records = csvRecords.map { it.toFileRecord(ids[it.name], zone) }
    // A damaged row can have anything in place of a name, which must not become an activity.
    val usedIds = records.mapNotNull { it.readable?.activityId }.toSet()
    if (!hasHeader && usedIds.isEmpty()) return null

    val activities = ids.filterValues { it in usedIds }.map { (name, id) -> ImportedActivity(id, name, look = null) }
    return importFileOf(activities, records, zone, hasLocalTimes = csvRecords.any { it.hasLocalTime })
}

private class CsvRecord(private val values: List<String>) {
    val name = text(NAME)
    private val start = parseTime(text(START))
    private val end = parseTime(text(END))

    val hasLocalTime: Boolean get() = start is FileTime.Local || end is FileTime.Local

    fun toFileRecord(activityId: Long?, zone: ZoneId): FileRecord {
        val starts = start?.instantsIn(zone).orEmpty()
        val ends = end?.instantsIn(zone).orEmpty()
        val from = starts.firstOrNull()
        return FileRecord(
            activityId = activityId,
            start = from,
            end = ends.firstOrNull { from != null && it > from } ?: ends.lastOrNull(),
            timeOccursTwice = starts.size > 1 || ends.size > 1,
            hasComment = text(COMMENT).isNotEmpty(),
            hasTags = text(TAGS).isNotEmpty(),
        )
    }

    private fun text(column: Int) = values.getOrNull(column).orEmpty().trim()
}

private sealed interface FileTime {
    /** The instants that can be meant, in order: none if a local time does not exist, two if it occurs twice. */
    fun instantsIn(zone: ZoneId): List<Instant>

    class Exact(private val instant: Instant) : FileTime {
        override fun instantsIn(zone: ZoneId) = listOf(instant)
    }

    class Local(private val dateTime: LocalDateTime) : FileTime {
        override fun instantsIn(zone: ZoneId) = zone.rules.getValidOffsets(dateTime).map { dateTime.toInstant(it) }
    }
}

private fun parseTime(text: String): FileTime? = try {
    if ('T' in text) {
        FileTime.Exact(OffsetDateTime.parse(text).toInstant())
    } else {
        FileTime.Local(LocalDateTime.parse(text, LOCAL_TIME))
    }
} catch (ignored: DateTimeParseException) {
    null
}
