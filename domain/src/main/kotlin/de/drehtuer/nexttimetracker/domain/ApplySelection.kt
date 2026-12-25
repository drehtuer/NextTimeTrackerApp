package de.drehtuer.nexttimetracker.domain

/**
 * What [selection] does to the [running] records. It counts from its own minute, however late it is applied. Both what
 * is shown and what is stored come from here, so they cannot differ.
 */
fun changesOf(selection: PendingSelection, running: List<TimeRecord>, severalActivities: Boolean): RecordChanges {
    val minute = Minute.of(selection.selectedAt)
    val own = running.filter { it.activityId == selection.activityId }
    return when (selection.action) {
        SelectionAction.STOP -> endAt(minute, own)

        SelectionAction.START -> {
            val others = if (severalActivities) emptyList() else running - own.toSet()
            val started = TimeRecord(NOT_STORED, selection.activityId, minute, null, selection.zone)
            // An activity has at most one running record.
            endAt(minute, others).copy(insert = if (own.isEmpty()) listOf(started) else emptyList())
        }
    }
}

/** Ends [running] records at [minute]. Those that would last less than a minute are not kept. */
fun endAt(minute: Minute, running: List<TimeRecord>): RecordChanges {
    val (kept, dropped) = running.partition { it.start < minute }
    return RecordChanges(update = kept.map { it.copy(end = minute) }, delete = dropped)
}

private val ALL_TIME = MinuteRange(Minute(Long.MIN_VALUE), Minute(Long.MAX_VALUE))

/** Everything that is stored, with the pending selection applied. */
internal suspend fun TrackerReader.wholeSnapshot(): Snapshot {
    val records = records(ALL_TIME)
    return Snapshot(activities(), records, records.minOfOrNull { it.start }, settings(), pendingSelection())
        .withPendingApplied()
}

/** The snapshot as it is to be shown: with the pending selection already in the records. */
fun Snapshot.withPendingApplied(): Snapshot {
    val selection = pending ?: return this
    val changes = changesOf(selection, records.filter { it.running }, settings.severalActivities)
    val updated = changes.update.associateBy { it.id }
    val shown = records.filter { it !in changes.delete }.map { updated[it.id] ?: it } + changes.insert
    // The first record is outside of the range, unless it was dropped just now or is the one that starts.
    val storedFirst = firstStart.takeIf { start -> changes.delete.none { it.start == start } }
    return copy(records = shown, firstStart = listOfNotNull(storedFirst, shown.minOfOrNull { it.start }).minOrNull())
}
