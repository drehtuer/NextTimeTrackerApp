package de.drehtuer.nexttimetracker.domain

import kotlinx.coroutines.flow.Flow

/** Keeps all data of the app. See docs/architecture.adoc, "Interfaces between the modules". */
interface TrackerStore {
    /**
     * Emits the current [Snapshot] and a new one after each change. Every snapshot comes from a single state of the
     * store. Show it with [Snapshot.withPendingApplied], never the records alone.
     */
    fun observe(range: MinuteRange): Flow<Snapshot>

    /**
     * Runs [block] as one transaction. Transactions run one after the other, and are written completely, or not at all
     * if [block] throws.
     */
    suspend fun <T> transaction(block: suspend TrackerTransaction.() -> T): T
}

data class Snapshot(
    /** In no particular order; see [inListOrder]. */
    val activities: List<Activity>,
    /** The records that touch the range that was asked for, and every running one. */
    val records: List<TimeRecord>,
    /** The start of the first record ever, also if it is outside of the range. */
    val firstStart: Minute?,
    val settings: Settings,
    val pending: PendingSelection?,
)

/** The reads of a transaction. */
interface TrackerReader {
    suspend fun activities(): List<Activity>

    /** The records that touch [range]. */
    suspend fun records(range: MinuteRange): List<TimeRecord>

    suspend fun runningRecords(): List<TimeRecord>

    suspend fun record(id: Long): TimeRecord?

    suspend fun hasRecords(activityId: Long): Boolean

    /** Like [hasRecords], but without running ones. */
    suspend fun hasFinishedRecords(activityId: Long): Boolean

    suspend fun settings(): Settings

    suspend fun pendingSelection(): PendingSelection?
}

/** The reads and writes of a transaction. Reads see what was written before them. */
interface TrackerTransaction : TrackerReader {
    /** Stores [activity] under a new ID, which is returned. Throws if the name is taken. */
    suspend fun insertActivity(activity: Activity): Long

    /** Throws if the name is taken. */
    suspend fun updateActivity(activity: Activity)

    /** Throws if the activity has records. */
    suspend fun deleteActivity(id: Long)

    /** Stores [record] under a new ID, which is returned. */
    suspend fun insertRecord(record: TimeRecord): Long

    /** Stores many [records] at once, each under a new ID. */
    suspend fun insertRecords(records: List<TimeRecord>)

    suspend fun updateRecord(record: TimeRecord)

    suspend fun deleteRecord(id: Long)

    suspend fun setSettings(settings: Settings)

    suspend fun setPendingSelection(pending: PendingSelection?)
}
