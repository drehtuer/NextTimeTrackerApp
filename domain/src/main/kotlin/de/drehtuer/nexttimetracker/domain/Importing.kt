package de.drehtuer.nexttimetracker.domain

sealed interface ImportResult {
    /** Everything of the plan was written. */
    data object Imported : ImportResult

    /** Nothing was imported: [plan] is what the import would do now, and no longer what the user has seen. */
    data class PlanChanged(val plan: ImportPlan) : ImportResult
}

/** Plans and carries out an import. */
class Importing(private val store: TrackerStore, private val clock: Clock) {
    /** Says what importing [data] would do, with the pending selection applied. Writes nothing. */
    suspend fun plan(data: ImportData): ImportPlan = store.transaction { planFor(data, clock.moment()) }

    /**
     * Imports [data] if this still does exactly what [shown] says. The pending selection counts in any case. If writing
     * fails, this throws and nothing is written.
     */
    suspend fun run(data: ImportData, shown: ImportPlan): ImportResult = store.transaction {
        val now = clock.moment()
        settle(now)
        val plan = planFor(data, now)
        if (plan == shown) {
            write(plan)
            ImportResult.Imported
        } else {
            ImportResult.PlanChanged(plan)
        }
    }
}

private suspend fun TrackerReader.planFor(data: ImportData, now: Moment): ImportPlan {
    val shown = wholeSnapshot()
    return planImport(data, shown.activities, shown.records, now.minute)
}

private suspend fun TrackerTransaction.write(plan: ImportPlan) {
    val ids = plan.newActivities.associate { it.id to insertActivity(it.copy(id = NOT_STORED)) }
    insertRecords(plan.records.map { it.copy(activityId = ids[it.activityId] ?: it.activityId) })
}
