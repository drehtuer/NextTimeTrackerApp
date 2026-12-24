package de.drehtuer.nexttimetracker.domain

/** What the user entered for a record. */
data class RecordEdit(
    /** Null for a new record. */
    val recordId: Long?,
    /** Null if the user has not chosen one yet. */
    val activityId: Long?,
    /** Null if the user has not chosen one yet. */
    val start: EnteredTime?,
    /** Null if the record keeps running, or if the user has not chosen one yet. */
    val end: EnteredTime?,
)

sealed interface PlanResult {
    data class Planned(val plan: EditPlan) : PlanResult

    data class Invalid(val problems: Set<EditProblem>) : PlanResult

    /** The record was deleted in the meantime. */
    data object Missing : PlanResult
}

sealed interface SaveRecordResult {
    data object Saved : SaveRecordResult

    /** Nothing was written: [result] is no longer the plan that the user has seen, or no plan at all. */
    data class NotSaved(val result: PlanResult) : SaveRecordResult
}

/** What the view for a record is opened with. */
sealed interface RecordTarget {
    data object New : RecordTarget

    data class Stored(val recordId: Long) : RecordTarget

    /** For the entry of a pending start, which has no record yet when it is shown. */
    data class RunningOf(val activityId: Long) : RecordTarget
}

/** Checks, saves and deletes records that the user enters. */
class RecordEditing(private val store: TrackerStore, private val clock: Clock) {
    /**
     * To be called when the view for a record opens, also for a new one: it makes a pending selection count, so that
     * every record that is shown can be edited. Returns the record, or null if it is a new one or gone.
     */
    suspend fun open(target: RecordTarget): TimeRecord? = store.transaction {
        settle(clock.moment())
        when (target) {
            RecordTarget.New -> null
            is RecordTarget.Stored -> record(target.recordId)
            is RecordTarget.RunningOf -> runningRecords().find { it.activityId == target.activityId }
        }
    }

    /** Says what saving [edit] would do. Writes nothing. */
    suspend fun plan(edit: RecordEdit): PlanResult = store.transaction { planFor(edit, clock.moment()) }

    /** Saves [edit] if this still does exactly what [shown] says. */
    suspend fun save(edit: RecordEdit, shown: EditPlan): SaveRecordResult = store.transaction {
        val now = clock.moment()
        settle(now)
        val result = planFor(edit, now)
        if (result == PlanResult.Planned(shown)) {
            write(shown.changes)
            SaveRecordResult.Saved
        } else {
            SaveRecordResult.NotSaved(result)
        }
    }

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
