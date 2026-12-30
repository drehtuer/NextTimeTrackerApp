package de.drehtuer.nexttimetracker.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Outlives the receivers. Tests wait for what runs in it. */
internal val SCOPE = CoroutineScope(SupervisorJob() + Dispatchers.Default)

/** Android may end the process once [work] is done, but not before. */
private fun BroadcastReceiver.finishAfter(work: suspend () -> Unit) {
    val broadcast = goAsync()
    SCOPE.launch {
        try {
            work()
        } finally {
            broadcast.finish()
        }
    }
}

/** What both widgets have in common. */
abstract class WidgetProvider : AppWidgetProvider() {
    @Inject
    lateinit var updater: WidgetUpdater

    @Inject
    lateinit var choices: WidgetChoices

    /** Also after a restart of the phone and an update of the app. */
    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) =
        finishAfter { updater.update() }

    override fun onDeleted(context: Context, widgetIds: IntArray) = choices.remove(widgetIds.toList())

    /** Android sends an update right after this. */
    override fun onRestored(context: Context, oldWidgetIds: IntArray, newWidgetIds: IntArray) =
        move(oldWidgetIds.zip(newWidgetIds))

    /** Android tells each provider only about its own widgets, so it moves only what belongs to them. */
    protected abstract fun move(ids: List<Pair<Int, Int>>)
}

@AndroidEntryPoint
class ActivityWidgetProvider : WidgetProvider() {
    override fun move(ids: List<Pair<Int, Int>>) = choices.moveActivities(ids)
}

@AndroidEntryPoint
class OverviewWidgetProvider : WidgetProvider() {
    override fun move(ids: List<Pair<Int, Int>>) = choices.moveViews(ids)
}

/** Receives the taps. The action of the intent is the text of a [WidgetAction]. */
@AndroidEntryPoint
class WidgetActionReceiver : BroadcastReceiver() {
    @Inject
    lateinit var actions: WidgetActions

    override fun onReceive(context: Context, intent: Intent) {
        val action = widgetActionOf(intent.action) ?: return
        finishAfter { actions.carryOut(action) }
    }
}

/** For the alarm, and for changes of the time and the time zone. All of them lead to the same update. */
@AndroidEntryPoint
class WidgetRefreshReceiver : BroadcastReceiver() {
    @Inject
    lateinit var updater: WidgetUpdater

    override fun onReceive(context: Context, intent: Intent) {
        if (isCause(intent.action)) finishAfter { updater.update() }
    }

    companion object {
        /** The action of the alarm. */
        const val REFRESH = "refresh"

        private val CAUSES = setOf(REFRESH, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED)

        fun isCause(action: String?): Boolean = action in CAUSES
    }
}
