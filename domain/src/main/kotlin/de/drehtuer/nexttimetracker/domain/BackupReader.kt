package de.drehtuer.nexttimetracker.domain

import java.time.Instant
import java.time.ZoneId

// The format is described in docs/architecture.adoc, "Files".
private const val FIRST_LINE = "app simple time tracker"
private const val ACTIVITY = "recordType"
private const val RECORD = "record"
private const val TAG_OF_RECORD = "recordToRecordTag"

private const val ID = 1

private const val ACTIVITY_NAME = 2
private const val ACTIVITY_ICON = 3
private const val ACTIVITY_COLOUR = 4
private const val ACTIVITY_ARCHIVED = 5
private const val ACTIVITY_MIXED_COLOUR = 7

private const val RECORD_ACTIVITY = 2
private const val RECORD_START = 3
private const val RECORD_END = 4
private const val RECORD_COMMENT = 5
private const val RECORD_OLD_TAG = 6

private const val TAG_ID = 2

/** Whether [text] is a backup of SimpleTimeTracker, judged by its first line. */
internal fun isBackup(text: String): Boolean =
    text.removePrefix(BYTE_ORDER_MARK).substringBefore('\n').removeSuffix("\r") == FIRST_LINE

/** Reads a backup. Kinds of rows and columns that it does not know are ignored, and the rows can be in any order. */
internal fun readBackup(text: String, zone: ZoneId): ImportFile {
    val rows = text.split('\n').map { BackupRow(it.removeSuffix("\r").split('\t')) }.groupBy { it.kind }
    val activities = rows[ACTIVITY].orEmpty().mapNotNull(::activityOf).distinctBy { it.id }
    val activityIds = activities.map { it.id }.toSet()
    val taggedRecords = rows[TAG_OF_RECORD].orEmpty().filter { it.isReference(TAG_ID) }.map { it.long(ID) }.toSet()
    val records = rows[RECORD].orEmpty().map { row ->
        FileRecord(
            activityId = row.long(RECORD_ACTIVITY)?.takeIf { it in activityIds },
            start = row.long(RECORD_START)?.let(Instant::ofEpochMilli),
            end = row.long(RECORD_END)?.let(Instant::ofEpochMilli),
            timeOccursTwice = false,
            hasComment = row.text(RECORD_COMMENT).isNotBlank(),
            hasTags = row.isReference(RECORD_OLD_TAG) || (row.isReference(ID) && row.long(ID) in taggedRecords),
        )
    }
    return importFileOf(activities, records, zone, hasLocalTimes = false)
}

private fun activityOf(row: BackupRow): ImportedActivity? {
    val id = row.long(ID)
    val name = row.text(ACTIVITY_NAME).trim()
    if (id == null || name.isEmpty()) return null
    val look = ImportedLook(row.text(ACTIVITY_ICON), row.int(ACTIVITY_COLOUR), row.int(ACTIVITY_MIXED_COLOUR))
    return ImportedActivity(id, name, look, archived = row.text(ACTIVITY_ARCHIVED) == "1")
}

/** A missing column is the same as an empty one. */
private class BackupRow(private val columns: List<String>) {
    val kind: String get() = columns.first()

    fun text(column: Int): String = columns.getOrNull(column).orEmpty()

    fun long(column: Int): Long? = text(column).toLongOrNull()

    fun int(column: Int): Int? = text(column).toIntOrNull()

    /** Whether the column has the ID of something. 0 stands for nothing, like an empty column. */
    fun isReference(column: Int): Boolean = (long(column) ?: 0L) != 0L
}
