package de.drehtuer.nexttimetracker.domain

/** What the user enters for an activity. */
data class ActivityInput(val name: String, val colour: String, val icon: String)

enum class NameProblem { EMPTY, TAKEN, TAKEN_BY_ARCHIVED, RESERVED }

sealed interface SaveActivityResult {
    data class Saved(val id: Long) : SaveActivityResult

    data class Rejected(val problem: NameProblem) : SaveActivityResult

    /** The activity was deleted in the meantime. */
    data object Missing : SaveActivityResult
}

enum class DeleteActivityResult {
    DELETED,

    /** It has records, or is running. It can only be archived. */
    IN_USE,
}

/** What an activity is used for, which decides whether it can be deleted. */
enum class ActivityUse {
    /** It can be deleted. */
    NONE,

    /** It is running, and this is its first record. */
    RUNNING,

    RECORDED,
}

/** Creates, changes, archives and deletes activities. */
class Activities(private val store: TrackerStore, private val clock: Clock) {
    suspend fun create(input: ActivityInput): SaveActivityResult = store.transaction {
        val problem = nameProblem(input.name, activities())
        if (problem == null) {
            SaveActivityResult.Saved(
                insertActivity(Activity(NOT_STORED, input.name.trim(), input.colour, input.icon)),
            )
        } else {
            SaveActivityResult.Rejected(problem)
        }
    }

    /** Leaves records and a pending selection as they are. */
    suspend fun edit(id: Long, input: ActivityInput): SaveActivityResult = store.transaction {
        val (own, others) = activities().partition { it.id == id }
        val problem = nameProblem(input.name, others)
        when {
            own.isEmpty() -> SaveActivityResult.Missing

            problem != null -> SaveActivityResult.Rejected(problem)

            else -> {
                updateActivity(
                    own.single().copy(name = input.name.trim(), colour = input.colour, icon = input.icon),
                )
                SaveActivityResult.Saved(id)
            }
        }
    }

    /** Stops the activity if it is running. */
    suspend fun archive(id: Long) = store.transaction {
        val now = clock.moment()
        settle(now)
        write(endAt(now.minute, runningRecords().filter { it.activityId == id }))
        setArchived(id, true)
    }

    suspend fun restore(id: Long) = store.transaction { setArchived(id, false) }

    /** Deletes the activity if it has no records. A pending selection counts first, and may be its first record. */
    suspend fun delete(id: Long): DeleteActivityResult = store.transaction {
        settle(clock.moment())
        if (hasRecords(id)) {
            DeleteActivityResult.IN_USE
        } else {
            deleteActivity(id)
            DeleteActivityResult.DELETED
        }
    }

    /** With the pending selection, as the user sees it. Writes nothing. */
    suspend fun useOf(id: Long): ActivityUse = store.transaction {
        val running = runningRecords()
        val changes =
            pendingSelection()?.let { changesOf(it, running, settings().severalActivities) } ?: RecordChanges()
        val stopped = (changes.update + changes.delete).map { it.id }
        when {
            hasFinishedRecords(id) || changes.update.any { it.activityId == id } -> ActivityUse.RECORDED
            (running.filter { it.id !in stopped } + changes.insert).any { it.activityId == id } -> ActivityUse.RUNNING
            else -> ActivityUse.NONE
        }
    }

    private suspend fun TrackerTransaction.setArchived(id: Long, archived: Boolean) {
        activities().find { it.id == id }?.let { updateActivity(it.copy(archived = archived)) }
    }
}

/** What is wrong with [name], given all [others], archived ones included. */
fun nameProblem(name: String, others: List<Activity>): NameProblem? {
    val key = nameKey(name)
    val sameName = others.find { nameKey(it.name) == key }
    return when {
        key.isEmpty() -> NameProblem.EMPTY
        key == RESERVED_KEY -> NameProblem.RESERVED
        sameName == null -> null
        sameName.archived -> NameProblem.TAKEN_BY_ARCHIVED
        else -> NameProblem.TAKEN
    }
}

/** Time without an activity is shown under this name. */
internal const val RESERVED_KEY = "untracked"
