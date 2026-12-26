package de.drehtuer.nexttimetracker.ui

import de.drehtuer.nexttimetracker.domain.Activities
import de.drehtuer.nexttimetracker.domain.Clock
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.Exporting
import de.drehtuer.nexttimetracker.domain.Importing
import de.drehtuer.nexttimetracker.domain.Minute
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.RecordEditing
import de.drehtuer.nexttimetracker.domain.Snapshot
import de.drehtuer.nexttimetracker.domain.TrackerStore
import de.drehtuer.nexttimetracker.domain.Tracking
import de.drehtuer.nexttimetracker.domain.withPendingApplied
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * All that screens can read and do. It keeps the store to itself, so that a screen can only change data through the use
 * cases. [scope] has to live as long as the app and run on the main thread. [background] is for long calculations.
 */
class ScreenServices(
    private val store: TrackerStore,
    val clock: Clock,
    val documents: Documents,
    private val scope: CoroutineScope,
    val background: CoroutineDispatcher = Dispatchers.Default,
) {
    val tracking = Tracking(store, clock)
    val activities = Activities(store, clock)
    val records = RecordEditing(store, clock)
    val importing = Importing(store, clock)
    val exporting = Exporting(store, clock)

    /** What to show, whenever the data, the minute or the time zone changes. [range] says which records are needed. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(range: (ClockReading) -> MinuteRange = { NO_RECORDS }): Flow<Shown> =
        clock.changes.flatMapLatest { now ->
            store.observe(range(now)).map { Shown(it.withPendingApplied().copy(pending = null), undoOffer(it), now) }
        }

    /** Carries out what the user decided, one after the other. It is finished even if the user leaves the screen. */
    fun launch(action: suspend () -> Unit) {
        scope.launch { action() }
    }

    /** Like [launch], for a screen that waits for the result. */
    suspend fun <T> await(action: suspend () -> T): T = scope.async { action() }.await()

    private companion object {
        /** Running records are part of every snapshot. */
        val NO_RECORDS = MinuteRange(Minute(0), Minute(0))
    }
}

/** What a screen shows. The pending selection is in the records of [snapshot] already. */
data class Shown(val snapshot: Snapshot, val undo: UndoOffer?, val now: ClockReading)
