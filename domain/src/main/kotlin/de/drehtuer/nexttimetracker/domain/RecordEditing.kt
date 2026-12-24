package de.drehtuer.nexttimetracker.domain

/** What the user entered for a record. */
data class RecordEdit(
    /** Null for a new record. */
    val recordId: Long?,
    /** Null if the user has not chosen one yet. */
    val activityId: Long?,
    val start: EnteredTime,
    /** Null if the record keeps running. */
    val end: EnteredTime?,
)

sealed interface PlanResult {
    data class Planned(val plan: EditPlan) : PlanResult

    data class Invalid(val problems: Set<EditProblem>) : PlanResult

    /** The record was deleted in the meantime. */
    data object Missing : PlanResult
}

/** Checks, saves and deletes records that the user enters. */
class RecordEditing(private val store: TrackerStore, private val clock: Clock) {
    /** Says what saving [edit] would do. Writes nothing. */
    suspend fun plan(edit: RecordEdit): PlanResult = store.transaction { planFor(edit, clock.moment()) }

    /** Affects no other record. Does nothing if the record is gone already. */
    suspend fun delete(recordId: Long) = store.transaction {
        settle(clock.moment())
        deleteRecord(recordId)
    }
}

private suspend fun TrackerReader.planFor(edit: RecordEdit, now: Moment): PlanResult {
    val before = edit.recordId?.let { record(it) ?: return PlanResult.Missing }
    val activity = activities().find { it.id == edit.activityId }
    // A record can keep an archived activity, but not get one.
    val allowed = activity != null && (!activity.archived || activity.id == before?.activityId)
    val times = checkTimes(edit.start, edit.end, isRunning = before?.running == true, now)
    val problems = setOfNotNull(EditProblem.ACTIVITY_MISSING.takeUnless { allowed }) +
        (times as? CheckedTimes.Invalid)?.problems.orEmpty()
    return if (activity != null && times is CheckedTimes.Valid && problems.isEmpty()) {
        val saved = TimeRecord(
            id = before?.id ?: NOT_STORED,
            activityId = activity.id,
            start = times.start,
            end = times.end,
            zone = before?.zone ?: now.zone,
        )
        val others = records(MinuteRange(saved.start, saved.end ?: now.minute)) + runningRecords()
        PlanResult.Planned(planSave(before, saved, others.distinct(), settings().severalActivities, now.minute))
    } else {
        PlanResult.Invalid(problems)
    }
}
