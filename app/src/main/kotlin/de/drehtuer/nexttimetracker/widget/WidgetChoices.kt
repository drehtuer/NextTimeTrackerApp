package de.drehtuer.nexttimetracker.widget

import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * What the user has chosen for each widget, by the ID that Android gave it. See docs/architecture.adoc,
 * "Interfaces between the modules".
 */
interface WidgetChoices {
    /** Can contain activities that are archived or do not exist any more. */
    fun activities(widgetId: Int): Set<Long>

    fun chooseActivities(widgetId: Int, activityIds: Set<Long>)

    fun view(widgetId: Int): OverviewView

    fun chooseView(widgetId: Int, view: OverviewView)

    fun remove(widgetIds: List<Int>)

    /**
     * A launcher has restored widgets "Activities" under new IDs. [ids] are pairs of an old and a new one. A new ID can
     * also be the old one of an overview, so its view stays as it is.
     */
    fun moveActivities(ids: List<Pair<Int, Int>>)

    /** The same for overviews. */
    fun moveViews(ids: List<Pair<Int, Int>>)
}

class StoredWidgetChoices(private val stored: SharedPreferences) : WidgetChoices {
    override fun activities(widgetId: Int): Set<Long> =
        stored.getStringSet(activitiesKey(widgetId), null).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    override fun chooseActivities(widgetId: Int, activityIds: Set<Long>) =
        stored.edit { putActivities(widgetId, activityIds) }

    override fun view(widgetId: Int): OverviewView {
        val name = stored.getString(viewKey(widgetId), null)
        return OverviewView.entries.find { it.name == name } ?: OverviewView.ENTRIES
    }

    override fun chooseView(widgetId: Int, view: OverviewView) = stored.edit { putView(widgetId, view) }

    override fun remove(widgetIds: List<Int>) = stored.edit { removeAll(widgetIds) }

    // Both read first, because a new ID can be the old one of another widget.

    override fun moveActivities(ids: List<Pair<Int, Int>>) {
        val moved = ids.map { (old, new) -> new to activities(old) }
        stored.edit {
            for ((old, _) in ids) remove(activitiesKey(old))
            for ((id, activities) in moved) putActivities(id, activities)
        }
    }

    override fun moveViews(ids: List<Pair<Int, Int>>) {
        val moved = ids.map { (old, new) -> new to view(old) }
        stored.edit {
            for ((old, _) in ids) remove(viewKey(old))
            for ((id, view) in moved) putView(id, view)
        }
    }

    private fun SharedPreferences.Editor.putActivities(widgetId: Int, activityIds: Set<Long>) =
        putStringSet(activitiesKey(widgetId), activityIds.map { it.toString() }.toSet())

    private fun SharedPreferences.Editor.putView(widgetId: Int, view: OverviewView) =
        putString(viewKey(widgetId), view.name)

    private fun SharedPreferences.Editor.removeAll(widgetIds: List<Int>) =
        widgetIds.forEach { remove(activitiesKey(it)).remove(viewKey(it)) }

    private fun activitiesKey(widgetId: Int) = "activities $widgetId"

    private fun viewKey(widgetId: Int) = "view $widgetId"
}
