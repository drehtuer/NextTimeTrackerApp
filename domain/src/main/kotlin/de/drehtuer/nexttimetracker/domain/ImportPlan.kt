package de.drehtuer.nexttimetracker.domain

/** What is to be imported: a file, with the colours and icons of its activities matched to those of the app. */
data class ImportData(
    val file: ImportFile,
    /** Those of the [file] in the same order, with the ID that they have there. */
    val activities: List<Activity>,
)

/** What an import would do. Two plans are equal if they add the same and leave out the same. */
data class ImportPlan(
    /** In the order of the file. Their IDs are negative and only valid within the plan. */
    val newActivities: List<Activity>,
    /** In order of their start. They belong to an activity of the app or to one of [newActivities]. */
    val records: List<TimeRecord>,
    val counts: PlanCounts,
    /** What was already counted when the file was read. */
    val fileCounts: ImportCounts,
) {
    /** Whether the import would add nothing. */
    val isEmpty: Boolean get() = newActivities.isEmpty() && records.isEmpty()
}

/** Numbers of records that are not imported as they are in the file. */
data class PlanCounts(
    /** Shortened or split, because some of their time was tracked already. Counted after merging. */
    val shortened: Int = 0,
    /** Left out, because all of their time was tracked already. Counted after merging. */
    val covered: Int = 0,
    /** Became part of an earlier record of the same activity. That one is not counted. */
    val merged: Int = 0,
    /** With a time that occurs twice, also if they are left out. */
    val timeOccursTwice: Int = 0,
    /** Left out, because they end later than now. */
    val inFuture: Int = 0,
)

/**
 * Plans to add [data] to the [activities] and [records] of the app. What is there already stays as it is: imported
 * records only get the time in which nothing was tracked, and a running record takes all time from its start on.
 */
fun planImport(data: ImportData, activities: List<Activity>, records: List<TimeRecord>, now: Minute): ImportPlan {
    val matches = matchActivities(data.activities, activities)
    val (past, future) = data.file.records.partition { it.end <= now }
    val merged = past
        .groupBy({ matches.targets.getValue(it.activityId) }, { MinuteRange(it.start, it.end) })
        .flatMap { (activityId, ranges) -> joinOverlapping(ranges).map { activityId to it } }
        .sortedBy { (_, range) -> range.start }
    val ranges = merged.map { (_, range) -> range }
    val parts = freeParts(ranges, trackedTime(records))
    return ImportPlan(
        newActivities = matches.new,
        records = merged.zip(parts).flatMap { (record, free) ->
            free.map { TimeRecord(NOT_STORED, record.first, it.start, it.end, data.file.zone) }
        },
        counts = PlanCounts(
            shortened = ranges.zip(parts).count { (range, free) -> free.isNotEmpty() && free != listOf(range) },
            covered = parts.count { it.isEmpty() },
            merged = past.size - merged.size,
            timeOccursTwice = data.file.records.count { it.timeOccursTwice },
            inFuture = future.size,
        ),
        fileCounts = data.file.counts,
    )
}

private class ActivityMatches(
    val new: List<Activity>,
    /** From the ID in the file to that of an activity of the app, or of a new one. */
    val targets: Map<Long, Long>,
)

private fun matchActivities(imported: List<Activity>, existing: List<Activity>): ActivityMatches {
    val named = imported.map { it.copy(name = importedName(it.name)) }
    val existingIds = existing.associate { nameKey(it.name) to it.id }
    val new = named
        .groupBy { nameKey(it.name) }
        .filterKeys { it !in existingIds }
        .values
        .mapIndexed { index, same ->
            // One that was archived and created again is still in use.
            same.first().copy(id = -1L - index, archived = same.all { it.archived })
        }
    val ids = existingIds + new.associate { nameKey(it.name) to it.id }
    return ActivityMatches(new, named.associate { it.id to ids.getValue(nameKey(it.name)) })
}

private fun importedName(name: String) = if (nameKey(name) == RESERVED_KEY) "Untracked (imported)" else name.trim()

/** The time that the [records] take, in order and without overlaps. */
private fun trackedTime(records: List<TimeRecord>): List<MinuteRange> = joinOverlapping(
    records.map { MinuteRange(it.start, it.end ?: Minute(Long.MAX_VALUE)) }.filter { it.start < it.end },
)

/** In order of the start. Ranges that only follow each other stay separate. */
private fun joinOverlapping(ranges: List<MinuteRange>): List<MinuteRange> {
    val joined = mutableListOf<MinuteRange>()
    for (range in ranges.sortedBy { it.start }) {
        val last = joined.lastOrNull()
        if (last != null && range.start < last.end) {
            joined[joined.lastIndex] = last.copy(end = maxOf(last.end, range.end))
        } else {
            joined += range
        }
    }
    return joined
}

/**
 * The parts of each of the [ranges] that are outside of [tracked]. Both have to be in order of their start, so that a
 * single pass is enough. [tracked] must not overlap, while [ranges] can.
 */
private fun freeParts(ranges: List<MinuteRange>, tracked: List<MinuteRange>): List<List<MinuteRange>> {
    var next = 0
    return ranges.map { range ->
        while (next < tracked.size && tracked[next].end <= range.start) next++
        partsOutside(range, tracked.subList(next, tracked.size))
    }
}

private fun partsOutside(range: MinuteRange, tracked: List<MinuteRange>): List<MinuteRange> {
    val parts = mutableListOf<MinuteRange>()
    var from = range.start
    for (taken in tracked) {
        if (taken.start >= range.end) break
        if (from < taken.start) parts += MinuteRange(from, taken.start)
        from = taken.end
    }
    if (from < range.end) parts += MinuteRange(from, range.end)
    return parts
}
