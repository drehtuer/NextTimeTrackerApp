package de.drehtuer.nexttimetracker.widget

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.nexttimetracker.MainActivity
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.data.openTrackerStore
import de.drehtuer.nexttimetracker.domain.Activity as Tracked
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper

/** With the real database and choices, and the result that the launcher gets. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class WidgetChoiceActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val manager = AppWidgetManager.getInstance(app)
    private val choices = StoredWidgetChoices(app.getSharedPreferences("widgets", Context.MODE_PRIVATE))
    private val widgetId = 7

    /** Android has reserved the widget, but not sent an update for it. */
    @Before
    fun reserveWidget() {
        val info = AppWidgetProviderInfo().apply { provider = ComponentName(app, ActivityWidgetProvider::class.java) }
        shadowOf(manager).addBoundWidget(widgetId, info)
    }

    private fun addWork(): Long = runBlocking {
        openTrackerStore(app).transaction { insertActivity(Tracked(NOT_STORED, "Work", "blue", "work")) }
    }

    private fun open(intent: Intent = WidgetChoiceActivity.intent(app, widgetId)) =
        ActivityScenario.launchActivityForResult<WidgetChoiceActivity>(intent)

    private fun click(matcher: SemanticsMatcher) {
        compose.waitUntilExactlyOneExists(matcher, timeoutMillis = 30_000)
        compose.onNode(matcher).performClick()
    }

    private fun ActivityScenario<*>.assertResult(code: Int, id: Int = widgetId) {
        assertEquals(code, result.resultCode)
        assertEquals(id, result.resultData?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1))
    }

    @Test
    fun `saving places the widget and draws it`() {
        val work = addWork()
        val scenario = open()
        click(hasText("Work"))
        click(hasContentDescription("Save") and isEnabled())
        scenario.assertResult(Activity.RESULT_OK)
        assertEquals(setOf(work), choices.activities(widgetId))
        compose.waitUntil(timeoutMillis = 30_000) {
            // The update is started on the main thread, which only runs here when it is told to.
            ShadowLooper.idleMainLooper()
            shadowOf(manager).getViewFor(widgetId)?.findViewById<View>(R.id.empty)?.visibility == View.GONE
        }
    }

    @Test
    fun `going back places no widget`() {
        addWork()
        val scenario = open()
        click(hasText("Work"))
        click(hasContentDescription("Back"))
        scenario.assertResult(Activity.RESULT_CANCELED)
        assertEquals(emptySet(), choices.activities(widgetId))
    }

    @Test
    fun `without activities it opens the app and places no widget`() {
        val scenario = open()
        click(hasContentDescription("Open the app"))
        scenario.assertResult(Activity.RESULT_CANCELED)
        assertEquals(ComponentName(app, MainActivity::class.java), shadowOf(app).nextStartedActivity?.component)
    }

    @Test
    fun `without a widget it closes at once`() {
        open(Intent(app, WidgetChoiceActivity::class.java))
            .assertResult(Activity.RESULT_CANCELED, AppWidgetManager.INVALID_APPWIDGET_ID)
    }

    @Test
    fun `each widget has an intent of its own`() {
        val (first, second) = listOf(1, 2).map { WidgetChoiceActivity.intent(app, it) }
        assertFalse(first.filterEquals(second))
    }
}
