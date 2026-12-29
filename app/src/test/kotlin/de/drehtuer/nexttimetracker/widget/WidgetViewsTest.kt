package de.drehtuer.nexttimetracker.widget

import android.app.Activity
import android.app.Application
import android.app.PendingIntent
import android.appwidget.AppWidgetHostView
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Parcel
import android.util.SizeF
import android.view.MotionEvent
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.RemoteViews
import android.widget.TextView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.children
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.theme.ActivityColour
import de.drehtuer.nexttimetracker.theme.DesignSpec
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

private const val LONG_NAME = "Preparing the presentation for the annual meeting of the allotment association"

/** Draws the widgets as a launcher does: from the `RemoteViews` alone, in a frame of a given size. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class WidgetViewsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val density get() = context.resources.displayMetrics.density
    private val tracker = TestTracker()

    private val taps = WidgetTaps(
        send = { broadcast(it.toText()) },
        sendOfRow = broadcast(null),
        openApp = PendingIntent.getActivity(context, 0, Intent("open"), PendingIntent.FLAG_IMMUTABLE),
        choose = { PendingIntent.getActivity(context, 0, Intent("choose $it"), PendingIntent.FLAG_IMMUTABLE) },
    )

    private fun broadcast(action: String?): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(action).setPackage(context.packageName),
        if (action == null) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE,
    )

    private val drawing get() = WidgetViews(context.packageName, context.resources.configuration.fontScale)

    private fun Int.dp() = (this * density).toInt()

    private fun show(views: RemoteViews, width: Int, height: Int): ViewGroup {
        // Lists are only filled in a parent of this kind.
        val frame = AppWidgetHostView(context)
        frame.addView(views.applyFor(SizeF(width.toFloat(), height.toFloat()), frame))
        return frame.apply { layOut(width, height) }
    }

    private fun View.layOut(width: Int, height: Int) {
        // The launcher does this too when it resizes a widget.
        requestLayout()
        measure(
            MeasureSpec.makeMeasureSpec(width.dp(), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height.dp(), MeasureSpec.EXACTLY),
        )
        layout(0, 0, measuredWidth, measuredHeight)
        draw(Canvas(Bitmap.createBitmap(measuredWidth, measuredHeight, Bitmap.Config.ARGB_8888)))
    }

    /** What `AppWidgetHostView` calls. It is the only way to say how large the widget is, but not public. */
    private fun RemoteViews.applyFor(size: SizeF, parent: ViewGroup): View = RemoteViews::class.java.methods
        .single { it.name == "apply" && it.parameterTypes.lastOrNull() == SizeF::class.java && it.parameterCount == 4 }
        .invoke(this, context, parent, null, size) as View

    private fun RemoteViews.reapplyFor(size: SizeF, view: View) {
        RemoteViews::class.java.methods
            .single { it.name == "reapply" && it.parameterCount == 5 && it.parameterTypes[3] == SizeF::class.java }
            .invoke(this, context, view, null, size, null)
    }

    private fun activities(vararg chosen: String, width: Int = 340, height: Int = 400) =
        show(drawing.activities(runBlocking { tracker.activityWidget(*chosen) }, 7, taps), width, height)

    private fun overview(view: OverviewView = OverviewView.ENTRIES, width: Int = 340, height: Int = 700) =
        show(drawing.overview(runBlocking { tracker.overview(view) }, 7, taps), width, height)

    private fun View.all(): List<View> = listOf(this) + (this as? ViewGroup)?.children.orEmpty().flatMap { it.all() }

    private fun View.seen() = all().filter { it.isShown || it.visibilityUpTo(this) }

    /** A view without a window is never "shown". */
    private fun View.visibilityUpTo(root: View): Boolean =
        visibility == View.VISIBLE && (this === root || (parent as View).visibilityUpTo(root))

    private fun View.texts() = seen().filterIsInstance<TextView>().map { it.text.toString() }

    private fun View.rows(list: Int): List<View> = findViewById<ListView>(list).children.toList()

    private fun View.text(id: Int) = findViewById<TextView>(id)

    private fun role(name: String): Int = DesignSpec.colours.getValue(name).let { (light, dark) ->
        (if (context.resources.configuration.isNightModeActive) dark else light).toArgb()
    }

    private fun View.backgroundColour() = (background as GradientDrawable).color?.defaultColor

    private fun usualDay() = runBlocking {
        with(tracker) {
            addActivities("Lunch", "Work", LONG_NAME)
            record("Work", "2027-03-01T09:00", "2027-03-01T12:00")
            record(LONG_NAME, "2027-03-01T12:30", "2027-03-01T13:45")
            select("Work", "15:00:00")
            at("15:00:01")
        }
    }

    private fun checkColours() {
        usualDay()
        val widget = activities("Work", "Lunch")
        assertEquals(role("surface"), widget.findViewById<View>(android.R.id.background).backgroundColour())
        assertEquals(role("inverseSurface"), widget.findViewById<View>(R.id.undo_bar).backgroundColour())
        assertEquals(role("inversePrimary"), widget.text(R.id.undo).currentTextColor)
        val (lunch, work) = widget.rows(R.id.rows)
        assertEquals(role("surfaceContainer"), lunch.findViewById<View>(R.id.row).backgroundColour())
        assertEquals(role("onSurface"), lunch.text(R.id.name).currentTextColor)
        assertEquals(role("primaryContainer"), work.findViewById<View>(R.id.row).backgroundColour())
        assertEquals(role("onPrimaryContainer"), work.text(R.id.since).currentTextColor)
        val shade = ActivityColour.BLUE.shade(context.resources.configuration.isNightModeActive).toArgb()
        assertEquals(shade, work.findViewById<View>(R.id.symbol).backgroundTintList?.defaultColor)

        val bars = overview(OverviewView.TOTALS).rows(R.id.totals)
        assertEquals(shade, bars.first().findViewById<ProgressBar>(R.id.bar).progressTintList?.defaultColor)
        assertEquals(role("onSurfaceVariant"), bars.last().text(R.id.name).currentTextColor)
    }

    @Test
    @Config(qualifiers = "notnight")
    fun `it has the light colours of the spec`() = checkColours()

    @Test
    @Config(qualifiers = "night")
    fun `it has the dark colours of the spec`() = checkColours()

    @Test
    fun `every colour resource has the value of its role`() {
        val roles = mapOf(
            R.color.background to "background",
            R.color.primary to "primary",
            R.color.primary_container to "primaryContainer",
            R.color.on_primary_container to "onPrimaryContainer",
            R.color.surface_container to "surfaceContainer",
            R.color.surface_container_high to "surfaceContainerHigh",
            R.color.on_surface to "onSurface",
            R.color.on_surface_variant to "onSurfaceVariant",
            R.color.outline to "outline",
            R.color.inverse_surface to "inverseSurface",
            R.color.inverse_on_surface to "inverseOnSurface",
            R.color.inverse_primary to "inversePrimary",
        )
        for (night in listOf("+notnight", "+night")) {
            RuntimeEnvironment.setQualifiers(night)
            for ((id, role) in roles) assertEquals(Color(role(role)), Color(context.getColor(id)), "$role, $night")
        }
    }

    @Test
    fun `rows say what is running and what a tap does`() {
        usualDay()
        val widget = activities("Work", "Lunch")
        assertEquals(listOf("Lunch", "Work", "since 15:00", "Started Work", "Undo"), widget.texts())
        val (lunch, work) = widget.rows(R.id.rows).map { it.findViewById<View>(R.id.row) }
        assertEquals("Start Lunch", lunch.contentDescription)
        assertEquals("Stop Work, running since 15:00", work.contentDescription)
        assertEquals(R.drawable.ic_play, lunch.icon(R.id.state))
        assertEquals(R.drawable.ic_stop, work.icon(R.id.state))
        assertEquals(R.drawable.ic_activity_label, work.icon(R.id.symbol))
    }

    private fun View.icon(id: Int) = shadowOf(findViewById<ImageView>(id).drawable).createdFromResId

    @Test
    fun `undo shortens the list and moves no row`() {
        usualDay()
        val before = activities("Work", "Lunch")
        runBlocking { tracker.waitForUndo() }
        val after = activities("Work", "Lunch")
        assertEquals(after.rows(R.id.rows).map { it.top }, before.rows(R.id.rows).map { it.top })
        assertTrue(before.findViewById<View>(R.id.rows).height < after.findViewById<View>(R.id.rows).height)
        assertEquals(listOf("Lunch", "Work", "since 15:00"), after.texts())
    }

    @Test
    fun `without rows it offers to choose activities`() {
        runBlocking { tracker.addActivities("Work") }
        val widget = activities()
        assertEquals(listOf("No activities here", "Choose activities"), widget.texts())
        widget.findViewById<View>(R.id.choose).performClick()
        val app = shadowOf(ApplicationProvider.getApplicationContext<Application>())
        assertEquals("choose 7", app.nextStartedActivity?.action)
    }

    @Test
    fun `taps send their actions`() {
        usualDay()
        val app = shadowOf(ApplicationProvider.getApplicationContext<Application>())
        val widget = activities("Work", "Lunch")
        widget.findViewById<View>(R.id.undo).performClick()
        assertEquals("undo", app.broadcastIntents.last().action)
        widget.rows(R.id.rows).first().findViewById<View>(R.id.row).performClick()
        assertEquals("select ${tracker.id("Lunch")}", app.broadcastIntents.last().action)

        overview().findViewById<View>(R.id.other_view).performClick()
        assertEquals("show 7 TOTALS", app.broadcastIntents.last().action)
        overview(OverviewView.TOTALS).findViewById<View>(R.id.other_view).performClick()
        assertEquals("show 7 ENTRIES", app.broadcastIntents.last().action)
        for ((view, list) in listOf(OverviewView.ENTRIES to R.id.entries, OverviewView.TOTALS to R.id.totals)) {
            assertNull(app.nextStartedActivity)
            overview(view).rows(list).first().findViewById<View>(R.id.row).performClick()
            assertEquals("open", app.nextStartedActivity?.action)
        }
        overview().findViewById<View>(android.R.id.background).performClick()
        assertEquals("open", app.nextStartedActivity?.action)
    }

    private fun View.tap() {
        val at = Rect(0, 0, width, height)
        (rootView as ViewGroup).offsetDescendantRectToMyCoords(this, at)
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(0, 0, action, at.exactCenterX(), at.exactCenterY(), 0)
            rootView.dispatchTouchEvent(event)
            ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)
        }
    }

    /** The launcher takes a widget from the page and puts it back when it is pressed for long. */
    @Test
    fun `rows can be tapped after the widget was lifted`() {
        usualDay()
        val page = Robolectric.buildActivity(Activity::class.java).setup().get().let { activity ->
            FrameLayout(activity).also(activity::setContentView)
        }
        val app = shadowOf(ApplicationProvider.getApplicationContext<Application>())
        val widget = activities("Work", "Lunch")
        page.addView(widget, 340.dp(), 400.dp())
        ShadowLooper.idleMainLooper()
        widget.rows(R.id.rows).first().tap()
        assertEquals(listOf("select ${tracker.id("Lunch")}"), app.broadcastIntents.map { it.action })

        page.removeView(widget)
        page.addView(widget)
        ShadowLooper.idleMainLooper()
        widget.rows(R.id.rows).last().tap()
        assertEquals("select ${tracker.id("Work")}", app.broadcastIntents.last().action)
    }

    @Test
    fun `the overview shows entries`() {
        usualDay()
        val widget = overview()
        assertEquals(listOf("Today", "as of 15:00", "Totals"), widget.texts().take(3))
        assertEquals("Show totals", widget.findViewById<View>(R.id.other_view).contentDescription)
        val rows = widget.rows(R.id.entries)
        assertEquals(listOf("Work", "09:00 – 12:00", "3 h"), rows.first().texts())
        assertEquals(listOf("Untracked", "12:00 – 12:30", "30 min"), rows[1].texts())
        assertEquals(listOf("Work", "15:00 – now", "0 min"), rows.last().texts())
        assertEquals("Work, 09:00 to 12:00, 3 h", rows.first().findViewById<View>(R.id.row).contentDescription)
        assertEquals(role("primaryContainer"), rows.last().findViewById<View>(R.id.row).backgroundColour())
        assertNull(rows[1].findViewById<View>(R.id.row).background)
        assertEquals(R.drawable.ic_untracked, rows[1].icon(R.id.symbol))
    }

    private fun View.background(id: Int) =
        context.resources.getResourceEntryName(shadowOf(findViewById<View>(id).background).createdFromResId)

    /** The launcher uses the view of one row for another one. Robolectric always makes a new view, so this does it. */
    @Test
    fun `a row that is used again has the symbol of its new content`() {
        usualDay()
        val entries = runBlocking { tracker.overview() }.content as OverviewContent.Entries
        val totals = runBlocking { tracker.overview(OverviewView.TOTALS) }.content as OverviewContent.Totals
        val work = ActivityColour.BLUE.shade(context.resources.configuration.isNightModeActive).toArgb()
        for (space in OverviewSpace.entries) {
            val rows = mapOf(
                "entry" to entries.rows.take(2).map { drawing.entryRow(it, space) },
                "total" to listOf(totals.rows.first(), totals.rows.last()).map { drawing.totalRow(it, space) },
            )
            for ((kind, views) in rows) {
                val (tracked, untracked) = views
                val row = untracked.apply(context, AppWidgetHostView(context))
                tracked.reapply(context, row)
                assertEquals("widget_symbol", row.background(R.id.symbol), "$kind, $space")
                assertEquals(work, row.findViewById<View>(R.id.symbol).backgroundTintList?.defaultColor)
                untracked.reapply(context, row)
                assertEquals("widget_symbol_untracked", row.background(R.id.symbol), "$kind, $space")
                assertNull(row.findViewById<View>(R.id.symbol).backgroundTintList, "$kind, $space")
            }
        }
    }

    @Test
    fun `the overview shows totals`() {
        usualDay()
        val widget = overview(OverviewView.TOTALS)
        assertEquals("Entries", widget.text(R.id.other_view).text)
        assertEquals("Show entries", widget.findViewById<View>(R.id.other_view).contentDescription)
        val rows = widget.rows(R.id.totals)
        assertEquals(
            listOf(listOf("Work", "3 h"), listOf(LONG_NAME, "1 h 15 min"), listOf("Untracked", "1 h 45 min")),
            rows.map { it.texts() },
        )
        assertEquals("Work, 3 h", rows.first().findViewById<View>(R.id.row).contentDescription)
        assertEquals(listOf(1000, 416), rows.take(2).map { it.findViewById<ProgressBar>(R.id.bar).progress })
        assertEquals(583, rows.last().findViewById<ProgressBar>(R.id.bar_untracked).progress)
        assertEquals(View.GONE, rows.last().findViewById<View>(R.id.bar).visibility)
        assertEquals(View.GONE, rows.first().findViewById<View>(R.id.bar_untracked).visibility)
    }

    @Test
    fun `an overview without entries has neither a list nor the button`() {
        assertEquals(listOf("Today", "as of 09:00", "No activities yet"), overview().texts())
    }

    @Test
    fun `a day of 100 entries starts with the latest one`() {
        runBlocking {
            tracker.addActivities("Work")
            repeat(50) {
                val start = 10 * it
                tracker.record("Work", at(start), at(start + 5))
            }
            tracker.at("08:20:00")
        }
        val list = overview(height = 300).findViewById<ListView>(R.id.entries)
        assertEquals(100, list.adapter.count)
        assertEquals(99, list.lastVisiblePosition)
        assertTrue(list.firstVisiblePosition > 80)
    }

    @Test
    fun `a day of 100 entries can be sent to the launcher`() {
        runBlocking {
            tracker.addActivities("Work")
            repeat(50) { tracker.record("Work", at(10 * it), at(10 * it + 5)) }
            tracker.at("08:20:00")
        }
        val parcel = Parcel.obtain()
        drawing.overview(runBlocking { tracker.overview() }, 7, taps).writeToParcel(parcel, 0)
        // Android allows about 1 MB for everything that is on its way to a process.
        assertTrue(parcel.dataSize() < 500_000, "${parcel.dataSize()} bytes")
        parcel.recycle()
    }

    private fun tenEntries() = runBlocking {
        tracker.addActivities("Work", "Lunch")
        repeat(10) { tracker.record("Work", at(10 * it), at(10 * it + 10)) }
        tracker.at("01:40:00")
    }

    /** Draws the current state into a widget that is already on the home screen. */
    private fun ViewGroup.redraw(width: Int, height: Int) {
        val views = drawing.overview(runBlocking { tracker.overview(OverviewView.ENTRIES) }, 7, taps)
        views.reapplyFor(SizeF(width.toFloat(), height.toFloat()), getChildAt(0))
        layOut(width, height)
    }

    @Test
    fun `an entry that is added is visible if the latest one was`() {
        tenEntries()
        val widget = overview(height = 300)
        runBlocking { tracker.select("Lunch", "01:40:00") }
        widget.redraw(340, 300)
        val list = widget.findViewById<ListView>(R.id.entries)
        assertEquals(10, list.lastVisiblePosition)
        assertTrue(list.children.last().bottom <= list.height)
    }

    @Test
    fun `an entry that is added does not move a list that the user has scrolled`() {
        tenEntries()
        val widget = overview(height = 300)
        val list = widget.findViewById<ListView>(R.id.entries)
        list.setSelection(2)
        widget.layOut(340, 300)
        runBlocking { tracker.select("Lunch", "01:40:00") }
        widget.redraw(340, 300)
        assertEquals(11, list.adapter.count)
        assertEquals(2, list.firstVisiblePosition)
    }

    @Test
    fun `the latest entry is visible again after the widget was made smaller`() {
        tenEntries()
        val widget = overview(height = 400)
        for (height in listOf(350, 300, 250)) widget.layOut(340, height)
        widget.redraw(340, 250)
        val list = widget.findViewById<ListView>(R.id.entries)
        assertEquals(9, list.lastVisiblePosition)
        assertTrue(list.children.last().bottom <= list.height)
    }

    /** The smallest size on the Pixel 10a, 3 × 2 cells. */
    private fun smallest(view: OverviewView = OverviewView.ENTRIES) = overview(view, width = 218, height = 205)

    @Test
    @Config(fontScale = 2f)
    fun `the smallest overview shows a whole entry at the largest font size`() {
        usualDay()
        val widget = smallest()
        val list = widget.findViewById<ListView>(R.id.entries)
        val latest = list.children.last()
        assertEquals(listOf("Work", "15:00 – now", "0 min"), latest.texts())
        assertTrue(latest.top >= 0 && latest.bottom <= list.height, "${latest.top}..${latest.bottom} of ${list.height}")
        for (row in list.children) {
            assertEquals(
                listOf(1, 1),
                listOf(R.id.times, R.id.duration).map {
                    row.text(it).lineCount
                },
            )
        }
    }

    @Test
    @Config(fontScale = 2f)
    fun `the head of a low overview has one line and an icon`() {
        usualDay()
        val app = shadowOf(ApplicationProvider.getApplicationContext<Application>())
        val expected = listOf(
            Triple(OverviewView.ENTRIES, R.drawable.ic_totals, "Show totals"),
            Triple(OverviewView.TOTALS, R.drawable.ic_entries, "Show entries"),
        )
        for ((view, icon, spoken) in expected) {
            val widget = smallest(view)
            assertEquals("as of 15:00", widget.texts().first())
            assertEquals(1, widget.text(R.id.as_of).lineCount)
            assertEquals("Today, as of 15:00", widget.text(R.id.as_of).contentDescription)
            assertEquals(icon, widget.icon(R.id.other_view))
            val button = widget.findViewById<View>(R.id.other_view)
            assertEquals(spoken, button.contentDescription)
            button.performClick()
            val other = OverviewView.entries.single { it != view }
            assertEquals("show 7 $other", app.broadcastIntents.last().action)
        }
    }

    @Test
    fun `at the normal font size the smallest overview has its usual head`() {
        usualDay()
        assertEquals(listOf("Today", "as of 15:00", "Totals"), smallest().texts().take(3))
    }

    private fun at(minutes: Int) = "2027-03-01T%02d:%02d".format(minutes / 60, minutes % 60)

    private fun checkLayout(width: Int, height: Int, view: View, what: String) {
        for (text in view.seen().filterIsInstance<TextView>()) {
            val layout = checkNotNull(text.layout) { "$what: ${text.text} is not laid out" }
            val isName = text.id == R.id.name
            for (line in 0 until layout.lineCount) {
                assertTrue(isName || layout.getEllipsisCount(line) == 0, "$what: ${text.text} is cut off")
                // A word that is broken has no space before the break.
                val end = layout.getLineEnd(line)
                val broken = end < text.text.length && !text.text[end - 1].isWhitespace()
                assertTrue(isName || !broken, "$what, $width x $height: ${text.text} is broken")
            }
            assertTrue(text.width > 0 && layout.height <= text.height, "$what: ${text.text} has no room")
        }
        for (target in view.seen().filter { it.hasOnClickListeners() || it.id == R.id.row }) {
            assertTrue(target.width >= 48.dp() && target.height >= 48.dp(), "$what: ${target.id} is too small")
        }
    }

    /** "Undo" is usable for every name, and the list keeps some space. */
    private fun checkUndoInSmallestSize() {
        runBlocking { tracker.addActivities("Lunch", LONG_NAME) }
        val started = listOf("Lunch", LONG_NAME, "Lunch")
        for ((second, name) in (started + "Lunch").withIndex()) {
            runBlocking { tracker.select(name, "09:00:0$second") }
            for (width in listOf(140, 340)) {
                val widget = activities("Lunch", width = width, height = 205)
                val bar = widget.findViewById<ViewGroup>(R.id.undo_bar)
                val undo = widget.findViewById<View>(R.id.undo)
                val what = "$name, $width dp"
                assertTrue(undo.height >= 48.dp() && undo.width >= 48.dp(), "$what: ${undo.width} x ${undo.height}")
                assertTrue(undo.bottom <= bar.height && bar.bottom <= 193.dp(), "$what: ${undo.bottom}, ${bar.bottom}")
                val text = widget.text(R.id.undo_text)
                assertTrue(text.layout.height <= text.height, "$what: the text has no room")
                assertTrue(name != "Lunch" || !text.isCutOff(), "$what: the text is cut off")
                assertTrue(name != "Lunch" || !text.breaksWords(), "$what: a word is broken in '${text.text}'")
                val place = Rect(0, 0, text.width - text.paddingRight, text.height)
                bar.offsetDescendantRectToMyCoords(text, place)
                assertTrue(place.right <= bar.width - 4.dp(), "$what: the text touches the edge")
                assertTrue(widget.findViewById<View>(R.id.rows).height >= 32.dp(), "$what: no room for the list")
            }
        }
    }

    private fun TextView.breaksWords() = (1 until layout.lineCount).any { text[layout.getLineStart(it) - 1] != ' ' }

    private fun TextView.isCutOff() = (0 until layout.lineCount).any { layout.getEllipsisCount(it) > 0 }

    @Test
    fun `undo fits into the smallest widget`() = checkUndoInSmallestSize()

    @Test
    @Config(fontScale = 2f)
    fun `undo fits into the smallest widget at the largest font size`() = checkUndoInSmallestSize()

    private fun checkSizes() {
        usualDay()
        runBlocking { tracker.settings(Settings(severalActivities = true)) }
        for ((width, height) in listOf(150 to 700, 180 to 700, 340 to 700)) {
            checkLayout(width, height, activities("Work", "Lunch", width = width, height = height), "activities")
            checkLayout(width, height, activities(width = width, height = height), "nothing chosen")
        }
        for ((width, height) in listOf(218 to 205, 240 to 900, 270 to 900, 340 to 900)) {
            for (view in OverviewView.entries) {
                checkLayout(width, height, overview(view, width, height), "overview, $view")
            }
        }
    }

    @Test
    fun `everything fits at the normal font size`() = checkSizes()

    @Test
    @Config(fontScale = 2f)
    fun `everything fits at the largest font size`() = checkSizes()
}
