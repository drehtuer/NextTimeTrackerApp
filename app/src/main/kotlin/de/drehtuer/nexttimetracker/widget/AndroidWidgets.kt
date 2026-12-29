package de.drehtuer.nexttimetracker.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import de.drehtuer.nexttimetracker.MainActivity
import java.time.Instant

/** The widgets as Android and the launcher know them. */
class AndroidWidgets(private val context: Context) : PlacedWidgets {
    private val manager = AppWidgetManager.getInstance(context)
    private val alarms = context.getSystemService(AlarmManager::class.java)

    private val refresh = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, WidgetRefreshReceiver::class.java).setAction(WidgetRefreshReceiver.REFRESH),
        PendingIntent.FLAG_IMMUTABLE,
    )

    private val taps = WidgetTaps(
        send = { action -> sending(Intent().setAction(action.toText()), PendingIntent.FLAG_IMMUTABLE) },
        // Mutable, because each row adds its action. It names the receiver, so nothing else can be added.
        sendOfRow = sending(Intent(), PendingIntent.FLAG_MUTABLE),
        openApp = PendingIntent.getActivity(context, 0, asFromTheLauncher(), PendingIntent.FLAG_IMMUTABLE),
        choose = { widgetId ->
            val intent = WidgetChoiceActivity.intent(context, widgetId)
            PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        },
    )

    override val activities: List<Int> get() = idsOf(ActivityWidgetProvider::class.java)

    override val overviews: List<Int> get() = idsOf(OverviewWidgetProvider::class.java)

    override fun draw(widgetId: Int, widget: ActivityWidget) =
        send(widgetId, views().activities(widget, widgetId, taps))

    override fun draw(widgetId: Int, widget: OverviewWidget) = send(widgetId, views().overview(widget, widgetId, taps))

    // Android passes on any failure of the system, such as a widget that is too large, as a RuntimeException.
    @Suppress("TooGenericExceptionCaught")
    private fun send(widgetId: Int, views: RemoteViews) {
        try {
            manager.updateAppWidget(widgetId, views)
        } catch (failure: RuntimeException) {
            Log.e("AndroidWidgets", "Cannot draw widget $widgetId", failure)
        }
    }

    /** Inexact and without waking the phone, so that it needs no permission. */
    override fun refreshAt(time: Instant?) {
        if (time == null) alarms.cancel(refresh) else alarms.set(AlarmManager.RTC, time.toEpochMilli(), refresh)
    }

    /** The font size can change while the app is running. */
    private fun views() = WidgetViews(context.packageName, context.resources.configuration.fontScale)

    private fun idsOf(provider: Class<*>) = manager.getAppWidgetIds(ComponentName(context, provider)).toList()

    private fun sending(intent: Intent, flag: Int) =
        PendingIntent.getBroadcast(context, 0, intent.setClass(context, WidgetActionReceiver::class.java), flag)

    /** Shows the app as it was left, such as a form with changes. */
    private fun asFromTheLauncher() = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        .setClass(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
