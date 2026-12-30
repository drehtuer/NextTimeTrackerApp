package de.drehtuer.nexttimetracker.widget

import android.app.Application
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import de.drehtuer.nexttimetracker.NextTimeTrackerApplication
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import org.robolectric.shadows.ShadowAppWidgetManager
import org.robolectric.shadows.ShadowLooper

/**
 * Places a widget without an update for it. `createWidget` of Robolectric calls `onUpdate` itself instead of sending a
 * broadcast. `goAsync` then returns null, which never happens on a phone, and the update fails in the background.
 */
fun ShadowAppWidgetManager.place(app: Application, widgetId: Int, provider: Class<out AppWidgetProvider>) =
    addBoundWidget(widgetId, AppWidgetProviderInfo().apply { this.provider = ComponentName(app, provider) })

/**
 * Ends what the app does in the background, and waits for it. After a test Robolectric takes Android away, so an update
 * that is still running fails, and `runTest` blames the next test for it.
 */
fun endBackgroundWork(app: Application) {
    // Delivers the broadcasts that are still on their way.
    ShadowLooper.idleMainLooper()
    runBlocking {
        (app as NextTimeTrackerApplication).scope.coroutineContext.job.cancelAndJoin()
        SCOPE.coroutineContext.job.children.toList().joinAll()
    }
}
