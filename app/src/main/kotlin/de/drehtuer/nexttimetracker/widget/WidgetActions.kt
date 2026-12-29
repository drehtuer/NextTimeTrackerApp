package de.drehtuer.nexttimetracker.widget

import de.drehtuer.nexttimetracker.domain.Tracking

/** Carries out what the user taps in a widget. */
class WidgetActions(
    private val tracking: Tracking,
    private val choices: WidgetChoices,
    private val updater: WidgetUpdater,
) {
    /** Returns when the widgets show the result. */
    suspend fun carryOut(action: WidgetAction) {
        when (action) {
            is WidgetAction.Select -> tracking.select(action.activityId)
            WidgetAction.Undo -> tracking.undo()
            is WidgetAction.Show -> choices.chooseView(action.widgetId, action.view)
        }
        updater.update()
    }
}
