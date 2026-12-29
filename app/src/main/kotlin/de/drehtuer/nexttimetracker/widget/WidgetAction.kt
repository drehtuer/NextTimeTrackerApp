package de.drehtuer.nexttimetracker.widget

/** What a tap in a widget does. */
sealed interface WidgetAction {
    data class Select(val activityId: Long) : WidgetAction

    data object Undo : WidgetAction

    /** Switches one overview between entries and totals. */
    data class Show(val widgetId: Int, val view: OverviewView) : WidgetAction
}

private const val SELECT = "select"
private const val UNDO = "undo"
private const val SHOW = "show"

/** For an intent. Different actions have different texts, so that Android can tell their intents apart. */
fun WidgetAction.toText(): String = when (this) {
    is WidgetAction.Select -> "$SELECT $activityId"
    WidgetAction.Undo -> UNDO
    is WidgetAction.Show -> "$SHOW $widgetId ${view.name}"
}

/** The action that [text] was written from, or null if it is none. */
fun widgetActionOf(text: String?): WidgetAction? {
    val words = text.orEmpty().split(" ")
    val values = words.drop(1)
    return when (words.first() to values.size) {
        SELECT to 1 -> values.first().toLongOrNull()?.let(WidgetAction::Select)
        UNDO to 0 -> WidgetAction.Undo
        SHOW to 2 -> showOf(values.first().toIntOrNull(), OverviewView.entries.find { it.name == values.last() })
        else -> null
    }
}

private fun showOf(widgetId: Int?, view: OverviewView?): WidgetAction? =
    if (widgetId == null || view == null) null else WidgetAction.Show(widgetId, view)
