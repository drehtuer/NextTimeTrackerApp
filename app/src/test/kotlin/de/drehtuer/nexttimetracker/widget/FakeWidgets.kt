package de.drehtuer.nexttimetracker.widget

import java.time.Instant

class FakeWidgetChoices : WidgetChoices {
    private val activities = mutableMapOf<Int, Set<Long>>()
    private val views = mutableMapOf<Int, OverviewView>()

    override fun activities(widgetId: Int) = activities[widgetId].orEmpty()

    override fun chooseActivities(widgetId: Int, activityIds: Set<Long>) {
        activities[widgetId] = activityIds
    }

    override fun view(widgetId: Int) = views[widgetId] ?: OverviewView.ENTRIES

    override fun chooseView(widgetId: Int, view: OverviewView) {
        views[widgetId] = view
    }

    override fun remove(widgetIds: List<Int>) {
        activities -= widgetIds.toSet()
        views -= widgetIds.toSet()
    }

    override fun moveActivities(ids: List<Pair<Int, Int>>) {
        val moved = ids.map { (old, new) -> new to activities(old) }
        activities -= ids.map { it.first }.toSet()
        activities += moved
    }

    override fun moveViews(ids: List<Pair<Int, Int>>) {
        val moved = ids.map { (old, new) -> new to view(old) }
        views -= ids.map { it.first }.toSet()
        views += moved
    }
}

/** A home screen that remembers what was drawn on it. */
class FakePlacedWidgets : PlacedWidgets {
    override var activities = emptyList<Int>()
    override var overviews = emptyList<Int>()

    val drawnActivities = mutableMapOf<Int, ActivityWidget>()
    val drawnOverviews = mutableMapOf<Int, OverviewWidget>()
    var updates = 0
        private set
    var refresh: Instant? = null
        private set

    override fun draw(widgetId: Int, widget: ActivityWidget) {
        drawnActivities[widgetId] = widget
    }

    override fun draw(widgetId: Int, widget: OverviewWidget) {
        drawnOverviews[widgetId] = widget
    }

    override fun refreshAt(time: Instant?) {
        updates++
        refresh = time
    }
}
