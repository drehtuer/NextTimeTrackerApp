package de.drehtuer.nexttimetracker.widget

import de.drehtuer.nexttimetracker.day.shownDate
import de.drehtuer.nexttimetracker.domain.Clock
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.DayCalculator
import de.drehtuer.nexttimetracker.domain.TrackerStore
import de.drehtuer.nexttimetracker.domain.Tracking
import de.drehtuer.nexttimetracker.domain.moment
import de.drehtuer.nexttimetracker.domain.withPendingApplied
import de.drehtuer.nexttimetracker.track.trackRows
import de.drehtuer.nexttimetracker.ui.undoOffer
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The widgets on the home screen, and the alarm that refreshes them. */
interface PlacedWidgets {
    /** The IDs of the widgets "Activities". */
    val activities: List<Int>

    /** The IDs of the widgets "Day overview". */
    val overviews: List<Int>

    /** Tracking does not depend on widgets, so one that cannot be drawn keeps what it shows, and nothing is thrown. */
    fun draw(widgetId: Int, widget: ActivityWidget)

    /** The same as for the other widget. */
    fun draw(widgetId: Int, widget: OverviewWidget)

    /** Replaces the refresh that was planned before. Null if none is needed. */
    fun refreshAt(time: Instant?)
}

/** Draws all widgets, and is the only one that does. See docs/architecture.adoc, "Widgets". */
class WidgetUpdater(
    private val store: TrackerStore,
    private val tracking: Tracking,
    private val clock: Clock,
    private val choices: WidgetChoices,
    private val placed: PlacedWidgets,
) {
    private val mutex = Mutex()

    /** A store only reports changes of the records that it was asked for, so this has to follow the day. */
    private val today = MutableStateFlow(rangeOfToday(clock.reading()))

    /** Updates after every change in the store, until it is cancelled. */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun run() = today.flatMapLatest { store.observe(it) }.collect { update() }

    /** Draws the current state. One update runs at a time, so an older state never replaces a newer one. */
    suspend fun update() = mutex.withLock {
        val (activities, overviews) = placed.activities to placed.overviews
        if (activities.isEmpty() && overviews.isEmpty()) return@withLock
        tracking.commitExpired()
        val now = clock.reading()
        today.value = rangeOfToday(now)
        val stored = store.observe(today.value).first()
        val shown = stored.withPendingApplied().copy(pending = null)
        val rows = trackRows(shown, now)
        val undo = undoOffer(stored)
        for (id in activities) placed.draw(id, activityWidget(rows, choices.activities(id), undo))
        for (id in overviews) placed.draw(id, overviewWidget(shown, choices.view(id), now))
        placed.refreshAt(nextRefresh(stored.pending, overviews.isNotEmpty(), clock.now()))
    }
}

private fun Clock.reading() = moment().let { ClockReading(it.minute, it.zone) }

private fun rangeOfToday(now: ClockReading) = DayCalculator.rangeOf(shownDate(null, now), now.zone)
