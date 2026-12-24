package de.drehtuer.nexttimetracker.domain

/** What saving a record would do. Two plans are equal if they were made for the same records and do the same. */
data class EditPlan(
    /** The record as it is stored now, or null if it is a new one. */
    val before: TimeRecord?,
    val saved: TimeRecord,
    /** The other records that would change, in order of their start. The user has to confirm them. */
    val effects: List<RecordEffect>,
) {
    val changes: RecordChanges
        get() {
            val parts = effects.flatMap { it.after } + saved
            return RecordChanges(
                insert = parts.filter { it.id == NOT_STORED },
                update = parts.filter { it.id != NOT_STORED },
                delete = effects.filter { it.after.isEmpty() }.map { it.before },
            )
        }
}

/** What is left of another record: nothing, one part, or two if it is split. */
data class RecordEffect(val before: TimeRecord, val after: List<TimeRecord>)

/**
 * Plans to save [saved] in place of [before]. With one activity at a time it takes all of its time from the [others],
 * with several only from records of the same activity.
 */
fun planSave(
    before: TimeRecord?,
    saved: TimeRecord,
    others: List<TimeRecord>,
    severalActivities: Boolean,
    now: Minute,
): EditPlan {
    val effects = others
        .filter { it.id != saved.id && (!severalActivities || it.activityId == saved.activityId) }
        .sortedBy { it.start }
        .mapNotNull { effectOn(it, saved, now) }
    return EditPlan(before, saved, effects)
}

private fun effectOn(other: TimeRecord, saved: TimeRecord, now: Minute): RecordEffect? {
    val from = saved.start
    // While the saved record is running it lasts until now, and no other record that it covers can be running with it.
    val until = saved.end ?: maxOf(now, from).takeUnless { other.running }
    val untouched = when (until) {
        null -> false
        from -> true
        else -> !other.touches(MinuteRange(from, until))
    }
    return if (untouched) null else RecordEffect(other, partsOutside(other, from, until))
}

/**
 * The parts of [record] before [from] and after [until]. A null [until] leaves nothing after it. The last part keeps
 * the ID, so a running record keeps it when it is split.
 */
private fun partsOutside(record: TimeRecord, from: Minute, until: Minute?): List<TimeRecord> {
    val head = record.copy(end = from).takeIf { record.start < from }
    val tail = until?.let { record.copy(start = it) }?.takeIf { it.end == null || it.end > it.start }
    return if (tail == null) listOfNotNull(head) else listOfNotNull(head?.copy(id = NOT_STORED), tail)
}
