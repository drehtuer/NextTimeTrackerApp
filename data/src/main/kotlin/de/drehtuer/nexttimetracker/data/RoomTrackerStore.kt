package de.drehtuer.nexttimetracker.data

import android.content.Context
import androidx.room.withTransaction
import de.drehtuer.nexttimetracker.data.db.TrackerDatabase
import de.drehtuer.nexttimetracker.data.db.toDomain
import de.drehtuer.nexttimetracker.data.db.toEntity
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.Minute
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.PendingSelection
import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.domain.Snapshot
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.TrackerStore
import de.drehtuer.nexttimetracker.domain.TrackerTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The store of the app. There must only be one, because it is what makes transactions run one after the other. */
fun openTrackerStore(context: Context): TrackerStore = RoomTrackerStore(TrackerDatabase.open(context))

internal class RoomTrackerStore(private val database: TrackerDatabase) : TrackerStore {
    private val access = RoomTransaction(database)

    /**
     * Room only says that something has changed. Reading everything in one transaction is what keeps a snapshot from
     * mixing the states before and after a commit.
     */
    override fun observe(range: MinuteRange): Flow<Snapshot> =
        database.invalidationTracker.createFlow("activity", "record", "pending_selection", "settings")
            .conflate()
            .map { database.withTransaction { access.snapshot(range) } }
            .distinctUntilChanged()

    override suspend fun <T> transaction(block: suspend TrackerTransaction.() -> T): T =
        database.withTransaction { access.block() }
}

/** Only to be used inside of a transaction. */
private class RoomTransaction(database: TrackerDatabase) : TrackerTransaction {
    private val activities = database.activities()
    private val records = database.records()
    private val state = database.state()

    suspend fun snapshot(range: MinuteRange) = Snapshot(
        activities = activities(),
        records = (records(range) + runningRecords()).distinct(),
        firstStart = records.firstStart()?.let(::Minute),
        settings = settings(),
        pending = pendingSelection(),
    )

    override suspend fun activities() = activities.all().map { it.toDomain() }

    override suspend fun records(range: MinuteRange) =
        records.touching(range.start.value, range.end.value).map { it.toDomain() }

    override suspend fun runningRecords() = records.running().map { it.toDomain() }

    override suspend fun record(id: Long) = records.find(id)?.toDomain()

    override suspend fun hasRecords(activityId: Long) = records.existsFor(activityId)

    override suspend fun hasFinishedRecords(activityId: Long) = records.finishedExistsFor(activityId)

    override suspend fun settings() = state.settings()?.toDomain() ?: Settings()

    override suspend fun pendingSelection() = state.pendingSelection()?.toDomain()

    override suspend fun insertActivity(activity: Activity) = activities.insert(activity.toEntity())

    override suspend fun updateActivity(activity: Activity) = activities.update(activity.toEntity())

    override suspend fun deleteActivity(id: Long) = activities.delete(id)

    override suspend fun insertRecord(record: TimeRecord) = records.insert(record.toEntity())

    override suspend fun insertRecords(records: List<TimeRecord>) =
        this.records.insertAll(records.map { it.toEntity() })

    override suspend fun updateRecord(record: TimeRecord) = records.update(record.toEntity())

    override suspend fun deleteRecord(id: Long) = records.delete(id)

    override suspend fun setSettings(settings: Settings) = state.save(settings.toEntity())

    override suspend fun setPendingSelection(pending: PendingSelection?) =
        if (pending == null) state.deletePendingSelection() else state.save(pending.toEntity())
}
