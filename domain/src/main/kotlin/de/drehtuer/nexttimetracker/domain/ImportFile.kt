package de.drehtuer.nexttimetracker.domain

import java.time.Instant
import java.time.ZoneId

/** What a file of SimpleTimeTracker contains, whichever of its formats it has. */
data class ImportFile(
    /** As in the file, so two of them can have the same [nameKey]. */
    val activities: List<ImportedActivity>,
    /** In the order of the file. They can overlap, and can end in the future. */
    val records: List<ImportedRecord>,
    val counts: ImportCounts,
    /** The phone's time zone when the file was read. */
    val zone: ZoneId,
    /** Whether the file has times without a time zone, which were taken as local times in [zone]. */
    val hasLocalTimes: Boolean,
)

/** An activity with a name that is not blank. The [id] is only valid within its file. */
data class ImportedActivity(
    val id: Long,
    val name: String,
    /** Null if the format has none. */
    val look: ImportedLook?,
    val archived: Boolean = false,
)

/** The look of an activity in the terms of SimpleTimeTracker. */
data class ImportedLook(
    val icon: String,
    /** The number of a colour in the palette. Null if it cannot be read. */
    val colour: Int?,
    /** An ARGB value that the user mixed. It replaces [colour] if there is one. */
    val mixedColour: Int?,
)

/** A record that lasts at least a minute. */
data class ImportedRecord(
    /** The [ImportedActivity.id]. */
    val activityId: Long,
    val start: Minute,
    val end: Minute,
    /** Whether the start or the end is a local time that occurs twice, so that the record may be an hour off. */
    val timeOccursTwice: Boolean = false,
)

/** Numbers of records in a file. */
data class ImportCounts(
    /** Left out, because they are damaged or have no activity. */
    val unreadable: Int = 0,
    /** Left out, because they start and end in the same minute. */
    val tooShort: Int = 0,
    /** Records with a comment, also if they are left out. */
    val withComment: Int = 0,
    /** Records with tags, also if they are left out. */
    val withTags: Int = 0,
)

/** Reads the [text] of a file, in the [zone] of the phone. Null if it is not a file of SimpleTimeTracker. */
fun readImportFile(text: String, zone: ZoneId): ImportFile? =
    if (isBackup(text)) readBackup(text, zone) else readCsvRecords(text, zone)

/** A record as it is in a file. What cannot be read is null. */
internal class FileRecord(
    val activityId: Long?,
    val start: Instant?,
    val end: Instant?,
    val timeOccursTwice: Boolean,
    val hasComment: Boolean,
    val hasTags: Boolean,
) {
    /** The record to import, which can be too short, or null if it cannot be read. */
    val readable: ImportedRecord? = when {
        activityId == null || start == null || end == null -> null
        end < start -> null
        else -> ImportedRecord(activityId, Minute.of(start), Minute.of(end), timeOccursTwice)
    }
}

internal fun importFileOf(
    activities: List<ImportedActivity>,
    records: List<FileRecord>,
    zone: ZoneId,
    hasLocalTimes: Boolean,
): ImportFile {
    val (kept, tooShort) = records.mapNotNull { it.readable }.partition { it.end > it.start }
    val counts = ImportCounts(
        unreadable = records.count { it.readable == null },
        tooShort = tooShort.size,
        withComment = records.count { it.hasComment },
        withTags = records.count { it.hasTags },
    )
    return ImportFile(activities, kept, counts, zone, hasLocalTimes)
}
