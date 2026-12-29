package de.drehtuer.nexttimetracker.widget

import de.drehtuer.nexttimetracker.domain.ALWAYS
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import de.drehtuer.nexttimetracker.domain.withPendingApplied
import de.drehtuer.nexttimetracker.track.trackRows
import de.drehtuer.nexttimetracker.ui.undoOffer
import kotlinx.coroutines.flow.first

/** Times such as "2027-03-01T09:00". */
suspend fun TestTracker.record(name: String, start: String, end: String?) = store.transaction {
    insertRecord(TimeRecord(NOT_STORED, id(name), minute(start), end?.let(::minute), BERLIN))
}

/** The widget "Activities" for the activities with the names [chosen]. */
suspend fun TestTracker.activityWidget(vararg chosen: String): ActivityWidget {
    val stored = store.observe(ALWAYS).first()
    val rows = trackRows(stored.withPendingApplied(), clock.changes.first())
    return activityWidget(rows, chosen.map { id(it) }.toSet(), undoOffer(stored))
}

suspend fun TestTracker.overview(view: OverviewView = OverviewView.ENTRIES): OverviewWidget =
    overviewWidget(store.observe(ALWAYS).first().withPendingApplied(), view, clock.changes.first())
