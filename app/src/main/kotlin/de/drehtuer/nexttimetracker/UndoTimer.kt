package de.drehtuer.nexttimetracker

import de.drehtuer.nexttimetracker.domain.Clock
import de.drehtuer.nexttimetracker.domain.Minute
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.PendingSelection
import de.drehtuer.nexttimetracker.domain.TrackerStore
import de.drehtuer.nexttimetracker.domain.Tracking
import java.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Commits the pending selection when its undo time is over, and at the start of the app if that was while it was not
 * running. Nothing depends on this being punctual. See docs/architecture.adoc, "Selecting and undoing".
 */
class UndoTimer(private val store: TrackerStore, private val tracking: Tracking, private val clock: Clock) {
    /** Runs until it is cancelled. */
    suspend fun run() = store.observe(NO_RECORDS)
        .map { it.pending }
        .distinctUntilChanged()
        .collectLatest { pending -> pending?.let { commitWhenOver(it) } }

    private suspend fun commitWhenOver(pending: PendingSelection) {
        // Asks the clock again after waiting, because it may have been set in the meantime.
        while (!pending.isExpired(clock.now())) {
            delay(Duration.between(clock.now(), pending.expiresAt).toMillis().coerceAtLeast(1))
        }
        tracking.commitExpired()
    }

    private companion object {
        val NO_RECORDS = MinuteRange(Minute(0), Minute(0))
    }
}
