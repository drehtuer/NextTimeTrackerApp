package de.drehtuer.nexttimetracker.widget

import android.app.PendingIntent
import android.content.Intent
import android.content.res.ColorStateList
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViews.RemoteCollectionItems
import androidx.annotation.ColorRes
import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import androidx.compose.ui.graphics.toArgb
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.theme.ActivityColour
import de.drehtuer.nexttimetracker.theme.ActivityIcon
import de.drehtuer.nexttimetracker.track.TrackRow

/** What the taps in a widget lead to. */
data class WidgetTaps(
    /** Sends an action. */
    val send: (WidgetAction) -> PendingIntent,
    /** Sends the action that a row adds with [rowIntent]. */
    val sendOfRow: PendingIntent,
    val openApp: PendingIntent,
    /** Opens the choice of the activities of a widget. */
    val choose: (widgetId: Int) -> PendingIntent,
)

/** For a row of a list, which cannot have a [PendingIntent] of its own. */
fun rowIntent(action: WidgetAction): Intent = Intent().setAction(action.toText())

/** From this width on, at the normal font size, texts and symbols of a row fit side by side. */
private const val WIDE_ACTIVITIES_DP = 210f
private const val WIDE_OVERVIEW_DP = 264f

/** From this height on, at the normal font size, a whole entry fits below a head of two lines. */
private const val HIGH_OVERVIEW_DP = 150f
private const val PROGRESS_MAX = 1000

/** How much space the overview has, for the font size of the system. */
enum class OverviewSpace(@LayoutRes val overview: Int, @LayoutRes val entry: Int, @LayoutRes val total: Int) {
    WIDE(R.layout.widget_overview, R.layout.widget_entry_row, R.layout.widget_total_row),
    NARROW(R.layout.widget_overview, R.layout.widget_entry_row_narrow, R.layout.widget_total_row_narrow),
    LOW(R.layout.widget_overview_low, R.layout.widget_entry_row_low, R.layout.widget_total_row_narrow),
}

/** Draws the widgets. The launcher takes the layout that fits the size, so that resizing does not need the app. */
class WidgetViews(private val packageName: String, private val fontScale: Float) {
    fun activities(widget: ActivityWidget, widgetId: Int, taps: WidgetTaps): RemoteViews = RemoteViews(
        mapOf(
            SizeF(0f, 0f) to activities(widget, widgetId, taps, narrow = true),
            SizeF(WIDE_ACTIVITIES_DP * fontScale, 0f) to activities(widget, widgetId, taps, narrow = false),
        ),
    )

    fun overview(widget: OverviewWidget, widgetId: Int, taps: WidgetTaps): RemoteViews = RemoteViews(
        mapOf(
            SizeF(0f, 0f) to OverviewSpace.LOW,
            SizeF(0f, HIGH_OVERVIEW_DP * fontScale) to OverviewSpace.NARROW,
            SizeF(WIDE_OVERVIEW_DP * fontScale, HIGH_OVERVIEW_DP * fontScale) to OverviewSpace.WIDE,
        ).mapValues { (_, space) -> overview(widget, widgetId, taps, space) },
    )

    private fun activities(widget: ActivityWidget, widgetId: Int, taps: WidgetTaps, narrow: Boolean) =
        bySpace(R.layout.widget_activities, R.layout.widget_activities_narrow, narrow).apply {
            show(R.id.rows, widget.rows.isNotEmpty())
            show(R.id.empty, widget.rows.isEmpty())
            show(R.id.undo_bar, widget.undo != null)
            setTextViewText(R.id.empty_text, "No activities here")
            setTextViewText(R.id.choose, "Choose activities")
            setOnClickPendingIntent(R.id.choose, taps.choose(widgetId))
            setTextViewText(R.id.undo_text, widget.undo)
            setTextViewText(R.id.undo, "Undo")
            setOnClickPendingIntent(R.id.undo, taps.send(WidgetAction.Undo))
            setPendingIntentTemplate(R.id.rows, taps.sendOfRow)
            setRemoteAdapter(R.id.rows, items(widget.rows, { it.activity.id }) { activityRow(it, narrow) })
        }

    fun activityRow(row: TrackRow, narrow: Boolean): RemoteViews {
        val running = row.since != null
        val text = if (running) R.color.on_primary_container else R.color.on_surface
        val symbol = if (running) R.color.on_primary_container else R.color.on_surface_variant
        return bySpace(R.layout.widget_activity_row, R.layout.widget_activity_row_narrow, narrow).apply {
            setInt(
                R.id.row,
                "setBackgroundResource",
                if (running) R.drawable.widget_row_running else R.drawable.widget_row,
            )
            setContentDescription(R.id.row, row.spoken)
            setOnClickFillInIntent(R.id.row, rowIntent(WidgetAction.Select(row.activity.id)))
            symbol(row.activity)
            text(R.id.name, row.activity.name, text)
            text(R.id.since, "since ${row.since}", text)
            show(R.id.since, running)
            setImageViewResource(R.id.state, if (running) R.drawable.ic_stop else R.drawable.ic_play)
            setColor(R.id.state, "setColorFilter", symbol)
        }
    }

    private fun overview(widget: OverviewWidget, widgetId: Int, taps: WidgetTaps, space: OverviewSpace) =
        RemoteViews(packageName, space.overview).apply {
            val content = widget.content
            setTextViewText(R.id.as_of, widget.asOf)
            if (space == OverviewSpace.LOW) {
                setContentDescription(R.id.as_of, "Today, ${widget.asOf}")
            } else {
                setTextViewText(R.id.today, "Today")
            }
            setOnClickPendingIntent(android.R.id.background, taps.openApp)
            show(R.id.entries, content is OverviewContent.Entries)
            show(R.id.totals, content is OverviewContent.Totals)
            show(R.id.message, content is OverviewContent.Message)
            show(R.id.other_view, content !is OverviewContent.Message)
            when (content) {
                is OverviewContent.Message -> setTextViewText(R.id.message, content.text)

                is OverviewContent.Entries -> {
                    otherView(OverviewView.TOTALS, widgetId, taps, space)
                    setPendingIntentTemplate(R.id.entries, taps.openApp)
                    setRemoteAdapter(R.id.entries, items(content.rows, { null }) { entryRow(it, space) })
                }

                is OverviewContent.Totals -> {
                    otherView(OverviewView.ENTRIES, widgetId, taps, space)
                    setPendingIntentTemplate(R.id.totals, taps.openApp)
                    setRemoteAdapter(R.id.totals, items(content.rows, { null }) { totalRow(it, space) })
                }
            }
        }

    /** The button that switches to [view]. */
    private fun RemoteViews.otherView(view: OverviewView, widgetId: Int, taps: WidgetTaps, space: OverviewSpace) {
        val totals = view == OverviewView.TOTALS
        if (space == OverviewSpace.LOW) {
            setImageViewResource(R.id.other_view, if (totals) R.drawable.ic_totals else R.drawable.ic_entries)
        } else {
            setTextViewText(R.id.other_view, if (totals) "Totals" else "Entries")
        }
        setContentDescription(R.id.other_view, if (totals) "Show totals" else "Show entries")
        setOnClickPendingIntent(R.id.other_view, taps.send(WidgetAction.Show(widgetId, view)))
    }

    fun entryRow(entry: OverviewEntry, space: OverviewSpace): RemoteViews {
        val quiet = if (entry.running) R.color.on_primary_container else R.color.on_surface_variant
        val text = when {
            entry.running -> R.color.on_primary_container
            entry.activity == null -> R.color.on_surface_variant
            else -> R.color.on_surface
        }
        return RemoteViews(packageName, space.entry).apply {
            val background = when {
                entry.running -> R.drawable.widget_row_running
                entry.activity == null -> 0
                else -> R.drawable.widget_row
            }
            setInt(R.id.row, "setBackgroundResource", background)
            setContentDescription(R.id.row, entry.spoken)
            setOnClickFillInIntent(R.id.row, Intent())
            symbol(entry.activity)
            text(R.id.name, nameOf(entry.activity), text)
            text(R.id.times, entry.times, quiet)
            text(R.id.duration, entry.duration, text)
        }
    }

    fun totalRow(total: OverviewTotal, space: OverviewSpace): RemoteViews {
        val text = if (total.activity == null) R.color.on_surface_variant else R.color.on_surface
        return RemoteViews(packageName, space.total).apply {
            setContentDescription(R.id.row, total.spoken)
            setOnClickFillInIntent(R.id.row, Intent())
            symbol(total.activity)
            text(R.id.name, nameOf(total.activity), text)
            text(R.id.duration, total.duration, text)
            show(R.id.bar, total.activity != null)
            show(R.id.bar_untracked, total.activity == null)
            val progress = (total.part * PROGRESS_MAX).toInt()
            setProgressBar(R.id.bar, PROGRESS_MAX, progress, false)
            setProgressBar(R.id.bar_untracked, PROGRESS_MAX, progress, false)
            total.activity?.let { tint(R.id.bar, "setProgressTintList", ActivityColour.of(it.colour)) }
        }
    }

    private fun bySpace(@LayoutRes wide: Int, @LayoutRes narrow: Int, isNarrow: Boolean) =
        RemoteViews(packageName, if (isNarrow) narrow else wide)
}

/**
 * The layout of a row is a frame around the view that is tapped. A list handles taps on its items itself, but no more
 * after a launcher has taken the widget from the page and put it back, which a long press does. A view in the item gets
 * its taps always.
 */
private fun <T> items(rows: List<T>, id: (T) -> Long?, draw: (T) -> RemoteViews): RemoteCollectionItems =
    RemoteCollectionItems.Builder().setViewTypeCount(1).setHasStableIds(true).apply {
        rows.forEachIndexed { index, row -> addItem(id(row) ?: index.toLong(), draw(row)) }
    }.build()

/**
 * Without an [activity] it is the dashed symbol of untracked time. Android uses the view of a row again for another
 * one, so both cases have to set the same things.
 */
private fun RemoteViews.symbol(activity: Activity?) {
    if (activity == null) {
        setInt(R.id.symbol, "setBackgroundResource", R.drawable.widget_symbol_untracked)
        setColorStateList(R.id.symbol, "setBackgroundTintList", null)
        setImageViewResource(R.id.symbol, R.drawable.ic_untracked)
        setColor(R.id.symbol, "setColorFilter", R.color.on_surface_variant)
    } else {
        setInt(R.id.symbol, "setBackgroundResource", R.drawable.widget_symbol)
        setImageViewResource(R.id.symbol, ActivityIcon.of(activity.icon).drawable)
        val content = listOf(false, true).map { ActivityColour.content(darkTheme = it).toArgb() }
        setColorInt(R.id.symbol, "setColorFilter", content.first(), content.last())
        tint(R.id.symbol, "setBackgroundTintList", ActivityColour.of(activity.colour))
    }
}

/** With both shades, so that a change of the theme does not need the app. */
private fun RemoteViews.tint(@IdRes view: Int, method: String, colour: ActivityColour) {
    val (light, dark) = listOf(false, true).map { ColorStateList.valueOf(colour.shade(darkTheme = it).toArgb()) }
    setColorStateList(view, method, light, dark)
}

private fun RemoteViews.text(@IdRes view: Int, text: String, @ColorRes colour: Int) {
    setTextViewText(view, text)
    setColor(view, "setTextColor", colour)
}

private fun RemoteViews.show(@IdRes view: Int, visible: Boolean) =
    setViewVisibility(view, if (visible) View.VISIBLE else View.GONE)
