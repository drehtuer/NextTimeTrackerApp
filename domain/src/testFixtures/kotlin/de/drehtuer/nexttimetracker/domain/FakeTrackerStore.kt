package de.drehtuer.nexttimetracker.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** A store in memory, with the guarantees that [TrackerStore] asks for. */
class FakeTrackerStore : TrackerStore {
    private val mutex = Mutex()
    private val state = MutableStateFlow(State())

    val activities: List<Activity> get() = state.value.activities
    val records: List<TimeRecord> get() = state.value.records
    val settings: Settings get() = state.value.settings
    val pending: PendingSelection? get() = state.value.pending

    override fun observe(range: MinuteRange): Flow<Snapshot> = state.map { it.snapshot(range) }.distinctUntilChanged()

    override suspend fun <T> transaction(block: suspend TrackerTransaction.() -> T): T = mutex.withLock {
        val transaction = FakeTransaction(state.value)
        val result = transaction.block()
        state.value = transaction.state
        result
    }

    data class State(
        val activities: List<Activity> = emptyList(),
        val records: List<TimeRecord> = emptyList(),
        val settings: Settings = Settings(),
        val pending: PendingSelection? = null,
        val nextId: Long = 1,
    ) {
        fun snapshot(range: MinuteRange) = Snapshot(
            activities = activities,
            records = records.filter { it.running || it.touches(range) },
            firstStart = records.minOfOrNull { it.start },
            settings = settings,
            pending = pending,
        )
    }
}

private class FakeTransaction(var state: FakeTrackerStore.State) : TrackerTransaction {
    override suspend fun activities() = state.activities

    override suspend fun records(range: MinuteRange) = state.records.filter { it.touches(range) }

    override suspend fun runningRecords() = state.records.filter { it.running }

    override suspend fun record(id: Long) = state.records.find { it.id == id }

    override suspend fun hasRecords(activityId: Long) = state.records.any { it.activityId == activityId }

    override suspend fun hasFinishedRecords(activityId: Long) =
        state.records.any { it.activityId == activityId && !it.running }

    override suspend fun settings() = state.settings

    override suspend fun pendingSelection() = state.pending

    override suspend fun insertActivity(activity: Activity): Long {
        val id = state.nextId
        requireFreeName(activity.copy(id = id))
        state = state.copy(activities = state.activities + activity.copy(id = id), nextId = id + 1)
        return id
    }

    override suspend fun updateActivity(activity: Activity) {
        requireFreeName(activity)
        state = state.copy(activities = state.activities.map { if (it.id == activity.id) activity else it })
    }

    override suspend fun deleteActivity(id: Long) {
        check(!hasRecords(id)) { "Activity $id has records" }
        state = state.copy(activities = state.activities.filter { it.id != id })
    }

    override suspend fun insertRecord(record: TimeRecord): Long {
        val id = state.nextId
        state = state.copy(records = state.records + record.copy(id = id), nextId = id + 1)
        return id
    }

    override suspend fun insertRecords(records: List<TimeRecord>) {
        val stored = records.mapIndexed { index, record -> record.copy(id = state.nextId + index) }
        state = state.copy(records = state.records + stored, nextId = state.nextId + stored.size)
    }

    override suspend fun updateRecord(record: TimeRecord) {
        state = state.copy(records = state.records.map { if (it.id == record.id) record else it })
    }

    override suspend fun deleteRecord(id: Long) {
        state = state.copy(records = state.records.filter { it.id != id })
    }

    override suspend fun setSettings(settings: Settings) {
        state = state.copy(settings = settings)
    }

    override suspend fun setPendingSelection(pending: PendingSelection?) {
        state = state.copy(pending = pending)
    }

    private fun requireFreeName(activity: Activity) {
        check(state.activities.none { it.id != activity.id && nameKey(it.name) == nameKey(activity.name) }) {
            "The name ${activity.name} is taken"
        }
    }
}
