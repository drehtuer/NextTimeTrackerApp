package de.drehtuer.nexttimetracker.widget

import android.app.AlarmManager
import android.app.Application
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.XmlResourceParser
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.nexttimetracker.MainActivity
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.data.openTrackerStore
import de.drehtuer.nexttimetracker.domain.ALWAYS
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.Snapshot
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowAppWidgetManager
import org.robolectric.shadows.ShadowLooper

/** The widgets as they are put together by Hilt and the manifest, with the real database and clock. */
@RunWith(RobolectricTestRunner::class)
class WidgetReceiversTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    /** The same files that the app uses. */
    private val store = openTrackerStore(app)
    private val choices = StoredWidgetChoices(app.getSharedPreferences("widgets", Context.MODE_PRIVATE))
    private val manager = AppWidgetManager.getInstance(app)
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private var work = 0L
    private val activityWidget = 1
    private val overview = 2

    @Before
    fun placeWidgets() {
        work = runBlocking {
            store.transaction { insertActivity(Activity(NOT_STORED, "Work", "blue", "work")) }
        }
        shadowOf(manager).place(app, activityWidget, ActivityWidgetProvider::class.java)
        shadowOf(manager).place(app, overview, OverviewWidgetProvider::class.java)
        choices.chooseActivities(activityWidget, setOf(work))
    }

    @After
    fun endWork() = endBackgroundWork(app)

    private fun send(receiver: Class<out BroadcastReceiver>, action: String?) =
        app.sendBroadcast(Intent(action).setClass(app, receiver))

    /** The receivers work in the background and in real time. */
    private fun waitUntil(what: String, isTrue: () -> Boolean) {
        repeat(1_000) {
            ShadowLooper.idleMainLooper()
            if (isTrue()) return
            Thread.sleep(10)
        }
        error("$what did not happen")
    }

    /** Until no update is left that would set the alarm, so that the next alarm has a new cause. */
    private fun waitForQuiet() {
        repeat(20) {
            AndroidWidgets(app).refreshAt(null)
            ShadowLooper.idleMainLooper()
            Thread.sleep(200)
            if (alarms.scheduledAlarms.isEmpty()) return
        }
        error("The updates do not end")
    }

    /** Asks again each time, because the store of the test is not told what the one of the app changes. */
    private fun snapshot(what: String, isRight: (Snapshot) -> Boolean): Snapshot {
        lateinit var last: Snapshot
        waitUntil(what) {
            last = runBlocking { store.observe(ALWAYS).first() }
            isRight(last)
        }
        return last
    }

    /** Null as long as the widget is not drawn. */
    private fun text(widget: Int, id: Int): String? =
        shadowOf(manager).getViewFor(widget)?.findViewById<TextView>(id)?.text?.toString()

    @Test
    fun `an update draws the widgets and plans the next one`() {
        val update = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(overview))
        app.sendBroadcast(update.setClass(app, OverviewWidgetProvider::class.java))
        waitUntil("the update") { text(overview, R.id.message) == "Nothing tracked yet" }
        waitUntil("the alarm") { alarms.scheduledAlarms.isNotEmpty() }
        assertEquals(AlarmManager.RTC, alarms.scheduledAlarms.single().type)
        assertFalse(alarms.scheduledAlarms.single().isAllowWhileIdle)
    }

    @Test
    fun `taps select, undo and switch the overview`() {
        send(WidgetActionReceiver::class.java, "select $work")
        assertEquals(work, snapshot("the selection") { it.pending != null }.pending?.activityId)
        waitUntil("the offer to undo") { text(activityWidget, R.id.undo_text) == "Started Work" }
        send(WidgetActionReceiver::class.java, "undo")
        assertEquals(emptyList(), snapshot("undo") { it.pending == null }.records)

        send(WidgetActionReceiver::class.java, "show $overview TOTALS")
        waitUntil("the switch") { choices.view(overview) == OverviewView.TOTALS }
        send(WidgetActionReceiver::class.java, "delete everything")
        ShadowLooper.idleMainLooper()
        assertEquals(1, snapshot("nothing") { true }.activities.size)
    }

    @Test
    fun `the alarm and a change of the time or the time zone lead to an update`() {
        for (action in listOf(
            WidgetRefreshReceiver.REFRESH,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )) {
            waitForQuiet()
            send(WidgetRefreshReceiver::class.java, action)
            waitUntil("the update after $action") { alarms.scheduledAlarms.isNotEmpty() }
        }
        for (action in listOf(null, "something else")) assertFalse(WidgetRefreshReceiver.isCause(action))
        val filtered = listOf(Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED).map { action ->
            app.packageManager.queryBroadcastReceivers(Intent(action).setPackage(app.packageName), 0)
                .map { it.activityInfo.name }
        }
        assertEquals(List(2) { listOf(WidgetRefreshReceiver::class.java.name) }, filtered)
    }

    @Test
    fun `without anything due the alarm is cancelled`() {
        val widgets = AndroidWidgets(app)
        widgets.refreshAt(java.time.Instant.now().plusSeconds(60))
        assertEquals(1, alarms.scheduledAlarms.size)
        widgets.refreshAt(null)
        assertEquals(0, alarms.scheduledAlarms.size)
    }

    @Test
    fun `choices go with their widget`() {
        val ids = AppWidgetManager.EXTRA_APPWIDGET_IDS
        val restored = Intent(AppWidgetManager.ACTION_APPWIDGET_RESTORED)
            .putExtra(
                AppWidgetManager.EXTRA_APPWIDGET_OLD_IDS,
                intArrayOf(activityWidget),
            ).putExtra(ids, intArrayOf(77))
        app.sendBroadcast(restored.setClass(app, ActivityWidgetProvider::class.java))
        waitUntil("the move") { choices.activities(77) == setOf(work) }
        val deleted = Intent(
            AppWidgetManager.ACTION_APPWIDGET_DELETED,
        ).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 77)
        app.sendBroadcast(deleted.setClass(app, ActivityWidgetProvider::class.java))
        waitUntil("the removal") { choices.activities(77).isEmpty() }
    }

    private fun restore(provider: Class<out BroadcastReceiver>, old: Int, new: Int) = app.sendBroadcast(
        Intent(AppWidgetManager.ACTION_APPWIDGET_RESTORED).setClass(app, provider)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_OLD_IDS, intArrayOf(old))
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(new)),
    )

    /** Android tells each kind of widget on its own, and a new ID can be the old one of a widget of the other kind. */
    @Test
    fun `restoring one kind of widget leaves the choices of the other`() {
        choices.chooseActivities(75, setOf(work))
        choices.chooseView(80, OverviewView.TOTALS)
        restore(ActivityWidgetProvider::class.java, old = 75, new = 80)
        restore(OverviewWidgetProvider::class.java, old = 80, new = 81)
        ShadowLooper.idleMainLooper()
        assertEquals(setOf(work), choices.activities(80))
        assertEquals(OverviewView.TOTALS, choices.view(81))
    }

    /** The width from which the wide layout fits depends on the font size. */
    @Test
    fun `a change of the font size leads to an update`() {
        waitForQuiet()
        app.onConfigurationChanged(Configuration(app.resources.configuration).apply { fontScale = 2f })
        waitUntil("the update") { alarms.scheduledAlarms.isNotEmpty() }
    }

    /** As when it is too large for Android. */
    @Implements(AppWidgetManager::class)
    class FullManager : ShadowAppWidgetManager() {
        @Implementation
        override fun updateAppWidget(widgetId: Int, views: RemoteViews): Unit = error("too large")
    }

    @Test
    @Config(shadows = [FullManager::class])
    fun `a widget that cannot be drawn ends neither the app nor the updates`() {
        val widgets = AndroidWidgets(app)
        widgets.draw(activityWidget, ActivityWidget(emptyList(), null))
        widgets.draw(overview, OverviewWidget("as of 09:00", OverviewContent.Message("Nothing tracked yet")))
        waitForQuiet()
        send(WidgetRefreshReceiver::class.java, WidgetRefreshReceiver.REFRESH)
        waitUntil("the next refresh") { alarms.scheduledAlarms.isNotEmpty() }
    }

    @Test
    fun `an overview opens the app like its icon`() {
        val widgets = AndroidWidgets(app)
        widgets.draw(overview, OverviewWidget("as of 09:00", OverviewContent.Message("Nothing tracked yet")))
        shadowOf(manager).getViewFor(overview).findViewById<View>(android.R.id.background).performClick()
        val opened = assertNotNull(shadowOf(app).nextStartedActivity)
        assertEquals(ComponentName(app, MainActivity::class.java), opened.component)
        assertEquals(Intent.ACTION_MAIN to setOf(Intent.CATEGORY_LAUNCHER), opened.action to opened.categories)
    }

    @Test
    fun `all layouts have only views that Android allows in a widget`() {
        val layouts = R.layout::class.java.fields.filter { it.name.startsWith("widget_") }
        assertTrue(layouts.size > 2)
        for (layout in layouts) {
            val inflater = LayoutInflater.from(app).cloneInContext(app)
            inflater.setFilter { it.isAnnotationPresent(RemoteViews.RemoteView::class.java) }
            assertNotNull(inflater.inflate(layout.getInt(null), FrameLayout(app), true), layout.name)
        }
    }

    @Test
    fun `the launcher offers both, only for the home screen`() {
        val expected = mapOf(
            ActivityWidgetProvider::class.java to ("Activities" to "Start, switch and stop activities"),
            OverviewWidgetProvider::class.java to ("Day overview" to "What you tracked today"),
        )
        val home = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN or
            AppWidgetProviderInfo.WIDGET_CATEGORY_NOT_KEYGUARD
        for ((provider, texts) in expected) {
            val info = app.packageManager
                .getReceiverInfo(ComponentName(app, provider), PackageManager.GET_META_DATA)
            assertEquals(texts, info.loadLabel(app.packageManager) to app.getString(info.descriptionRes))
            val widget = info.loadXmlMetaData(app.packageManager, AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)
            while (widget.name != "appwidget-provider") widget.next()
            assertEquals(texts.second, app.getString(widget.resource("description")))
            assertEquals(home, widget.getAttributeIntValue(ANDROID, "widgetCategory", 0))
            assertTrue(widget.resource("previewLayout") != 0)
            val choice = WidgetChoiceActivity::class.java.name.takeIf { provider == ActivityWidgetProvider::class.java }
            assertEquals(choice, widget.getAttributeValue(ANDROID, "configure"))
            val reconfigurable = AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE.takeIf { choice != null } ?: 0
            assertEquals(reconfigurable, widget.getAttributeIntValue(ANDROID, "widgetFeatures", 0))
        }
    }

    private fun XmlResourceParser.resource(name: String) = getAttributeResourceValue(ANDROID, name, 0)

    private companion object {
        const val ANDROID = "http://schemas.android.com/apk/res/android"
    }
}
