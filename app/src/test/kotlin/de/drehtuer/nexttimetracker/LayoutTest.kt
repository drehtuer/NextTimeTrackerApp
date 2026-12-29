package de.drehtuer.nexttimetracker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.activities.ActivityFormScreen
import de.drehtuer.nexttimetracker.activities.ActivityListScreen
import de.drehtuer.nexttimetracker.day.DayScreen
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.DateRange
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.PeriodLength
import de.drehtuer.nexttimetracker.domain.RecordTarget
import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import de.drehtuer.nexttimetracker.importing.ImportScreen
import de.drehtuer.nexttimetracker.navigation.ActivityFormState
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.RecordFormState
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.record.RecordFormScreen
import de.drehtuer.nexttimetracker.settings.SettingsScreen
import de.drehtuer.nexttimetracker.statistics.STEP_TAG
import de.drehtuer.nexttimetracker.statistics.StatisticsScreen
import de.drehtuer.nexttimetracker.track.TrackScreen
import de.drehtuer.nexttimetracker.ui.ScreenServices
import de.drehtuer.nexttimetracker.ui.TestScreen
import de.drehtuer.nexttimetracker.widget.WidgetChoiceEnd
import de.drehtuer.nexttimetracker.widget.WidgetChoiceScreen
import java.time.LocalDate
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment

private const val LONG_NAME = "Preparing the presentation for the annual meeting of the allotment association"

/** What the user sees in one test: a screen with the usual data, after some clicks. */
class Sight(
    private val name: String,
    val prepare: suspend TestTracker.() -> Unit = { usualDay() },
    val then: TestScreen.() -> Unit = {},
    /** The content of the file that is imported. */
    val file: String? = null,
    val content: @Composable TestTracker.(ScreenServices, (NavigationEvent) -> Unit) -> Unit,
) {
    override fun toString() = name
}

private suspend fun TestTracker.record(name: String, start: String, end: String?) = store.transaction {
    insertRecord(TimeRecord(NOT_STORED, id(name), minute(start), end?.let(::minute), BERLIN))
}

/** With a long name, a record over midnight, untracked time and a selection that can be undone. */
private suspend fun TestTracker.usualDay() {
    addActivities("Garden", "Lunch", "Sleep", LONG_NAME)
    record("Sleep", "2027-02-28T23:15", "2027-03-01T07:25")
    record(LONG_NAME, "2027-03-01T08:30", "2027-03-01T12:15")
    select("Lunch", "13:10:00")
}

/** The day on which the clocks go back. */
private suspend fun TestTracker.repeatedHour() {
    clock.setTo("2027-10-31T12:00")
    addActivities("Sleep")
    record("Sleep", "2027-10-31T02:30", "2027-10-31T11:45")
}

private fun TestTracker.recordOf(name: String) =
    RecordTarget.Stored(store.records.first { it.activityId == id(name) }.id)

private val YESTERDAY = LocalDate.parse("2027-02-28")

private val DAYS = listOf(
    Sight("today") { services, send -> DayScreen(services, Screen.Day(), send) },
    Sight("yesterday") { services, send -> DayScreen(services, Screen.Day(YESTERDAY), send) },
    Sight("totals", then = { text("Totals").performClick() }) { services, send ->
        DayScreen(services, Screen.Day(), send)
    },
    Sight("repeated hour", { repeatedHour() }) { services, send -> DayScreen(services, Screen.Day(), send) },
    Sight(
        "two running",
        {
            usualDay()
            settings(Settings(severalActivities = true))
            waitForUndo()
            select(LONG_NAME, "13:20:00")
        },
    ) { services, send -> DayScreen(services, Screen.Day(), send) },
    Sight("first start", {}) { services, send -> DayScreen(services, Screen.Day(), send) },
    Sight("no record", { addActivities("Work") }) { services, send -> DayScreen(services, Screen.Day(), send) },
    Sight("before the first record") { services, send ->
        DayScreen(services, Screen.Day(YESTERDAY.minusYears(1)), send)
    },
    Sight("calendar", then = { click("Today, Mon, 1 March. Choose a date") }) { services, send ->
        DayScreen(services, Screen.Day(), send)
    },
)

private val ACTIVITIES = listOf(
    Sight("track") { services, send -> TrackScreen(services, send) },
    Sight("track nothing", {}) { services, send -> TrackScreen(services, send) },
    Sight("activities") { services, send -> ActivityListScreen(services, send) },
    Sight("new activity", then = { click("Save") }) { services, send ->
        ActivityFormScreen(services, Screen.ActivityForm(), send)
    },
    Sight("activity with records") { services, send ->
        ActivityFormScreen(services, Screen.ActivityForm(id(LONG_NAME)), send)
    },
    Sight("unused activity") { services, send ->
        ActivityFormScreen(services, Screen.ActivityForm(id("Garden")), send)
    },
    Sight("delete activity") { services, send ->
        ActivityFormScreen(services, Screen.ActivityForm(id("Garden"), ActivityFormState.CONFIRM_DELETE), send)
    },
    Sight("activity is gone") { services, send -> ActivityFormScreen(services, Screen.ActivityForm(99), send) },
    Sight("settings") { services, send -> SettingsScreen(services, send) },
    Sight("settings on first start", {}) { services, send -> SettingsScreen(services, send) },
    Sight(
        "settings after a failed export",
        then = {
            documents.isFull = true
            text("Export as CSV").performScrollTo().performClick()
            pickers.answer("file")
        },
    ) { services, send -> SettingsScreen(services, send) },
    Sight(
        "settings without a browser",
        then = { text("Source code").performScrollTo().performClick() },
    ) { services, send ->
        val none = object : UriHandler {
            override fun openUri(uri: String) = throw IllegalArgumentException(uri)
        }
        CompositionLocalProvider(LocalUriHandler provides none) { SettingsScreen(services, send) }
    },
)

private val NO_END = WidgetChoiceEnd({}, {}, {})

private val WIDGETS = listOf(
    Sight("widget choice", then = { text("Lunch").performClick() }) { services, _ ->
        WidgetChoiceScreen(services, setOf(id(LONG_NAME)), NO_END)
    },
    Sight("widget without a choice", {}) { services, _ -> WidgetChoiceScreen(services, emptySet(), NO_END) },
)

private val RECORDS = listOf(
    Sight("new record", then = { click("Save") }) { services, send ->
        RecordFormScreen(services, Screen.RecordForm(RecordTarget.New), send)
    },
    Sight("record") { services, send -> RecordFormScreen(services, Screen.RecordForm(recordOf(LONG_NAME)), send) },
    Sight("running record") { services, send ->
        RecordFormScreen(services, Screen.RecordForm(RecordTarget.RunningOf(id("Lunch"))), send)
    },
    Sight("record in the repeated hour", { repeatedHour() }) { services, send ->
        RecordFormScreen(services, Screen.RecordForm(recordOf("Sleep")), send)
    },
    Sight("time dialog", then = { click("Start time: 08:30") }) { services, send ->
        RecordFormScreen(services, Screen.RecordForm(recordOf(LONG_NAME)), send)
    },
    Sight("choose an activity", then = { click("Activity: $LONG_NAME") }) { services, send ->
        RecordFormScreen(services, Screen.RecordForm(recordOf(LONG_NAME)), send)
    },
    Sight("delete record") { services, send ->
        RecordFormScreen(services, Screen.RecordForm(recordOf(LONG_NAME), state = RecordFormState.CONFIRM_DELETE), send)
    },
    Sight("discard changes") { services, send ->
        RecordFormScreen(services, Screen.RecordForm(RecordTarget.New, state = RecordFormState.CONFIRM_DISCARD), send)
    },
    Sight(
        "effects on other records",
        {
            usualDay()
            record("Garden", "2027-03-01T08:00", "2027-03-01T13:00")
        },
    ) { services, send ->
        RecordFormScreen(services, Screen.RecordForm(recordOf("Garden"), state = RecordFormState.CONFIRM_EFFECTS), send)
    },
    Sight("record is gone") { services, send ->
        RecordFormScreen(services, Screen.RecordForm(RecordTarget.Stored(99)), send)
    },
)

private const val HEADER = "activity name,time started,time ended,comment,categories,record tags\n"

/** Has every number that the preview can show. */
private const val DIFFICULT_FILE = HEADER +
    "Reading,2025-10-26 02:15:00,2025-10-26 04:00:00,comment,,tag\n" +
    "Reading,2025-10-26 03:00:00,2025-10-26 05:00:00\n" +
    "$LONG_NAME and its guests,2027-03-01 08:00:00,2027-03-01 09:00:00\n" +
    "Reading,2027-03-01 09:00:00,2027-03-01 10:00:00\n" +
    "Reading,2027-02-27 09:00:05,2027-02-27 09:00:50\n" +
    "Reading,2027-03-01 09:00:00,2028-03-01 10:00:00\n" +
    "Reading,damaged,2027-03-01 10:00:00\n"

private val IMPORT = Screen.Import("file")

private val IMPORTS = listOf(
    Sight("import", file = DIFFICULT_FILE) { services, send -> ImportScreen(services, IMPORT, send) },
    Sight("import finished", then = { click("Import") }, file = DIFFICULT_FILE) { services, send ->
        ImportScreen(services, IMPORT, send)
    },
    Sight(
        "import has changed",
        then = {
            prepare { record("Garden", "2027-03-01T08:00", "2027-03-01T08:10") }
            click("Import")
        },
        file = DIFFICULT_FILE,
    ) { services, send -> ImportScreen(services, IMPORT, send) },
    Sight("nothing to import", file = "${HEADER}Garden,2027-03-01 09:00:00,2027-03-01 10:00:00") { services, send ->
        ImportScreen(services, IMPORT, send)
    },
    Sight("file is gone") { services, send -> ImportScreen(services, IMPORT, send) },
    Sight("other kind of file", file = "milk, bread") { services, send -> ImportScreen(services, IMPORT, send) },
)

private fun statistics(
    name: String,
    period: PeriodChoice = PeriodChoice.Calendar(PeriodLength.WEEK),
    prepare: suspend TestTracker.() -> Unit = { usualDay() },
    then: TestScreen.() -> Unit = {},
) = Sight(name, prepare, then) { services, send -> StatisticsScreen(services, Screen.Statistics(period), send) }

private val MONTH = PeriodChoice.Calendar(PeriodLength.MONTH)

private val STATISTICS = listOf(
    statistics("week as bars"),
    statistics("week as lines") { text("Lines").performScrollTo().performClick() },
    statistics("month as bars", MONTH),
    statistics("month as lines", MONTH) { text("Lines").performScrollTo().performClick() },
    statistics("year", PeriodChoice.Calendar(PeriodLength.YEAR)),
    statistics("range", PeriodChoice.Range(DateRange(LocalDate.parse("2026-02-10"), LocalDate.parse("2027-02-28")))),
    statistics("selected day", MONTH) { startingWith("Mon, 1 March").performClick() },
    statistics("hidden activity") { spoken("Hide Sleep").performScrollTo().performClick() },
    statistics("everything hidden") {
        listOf("Sleep", LONG_NAME, "Untracked").forEach {
            spoken("Hide $it").performScrollTo().performClick()
        }
    },
    statistics("choose a range") { text("Range").performClick() },
    statistics("last day of a range") {
        text("Range").performClick()
        click("Last day: Mon, 1 March")
    },
    statistics(
        "statistics before the first record",
        PeriodChoice.Calendar(PeriodLength.MONTH, YESTERDAY.minusYears(1)),
    ),
    statistics("statistics of nothing", prepare = {}),
)

/** Measures every screen as it is designed, at the usual and at twice the font size. */
@RunWith(ParameterizedRobolectricTestRunner::class)
class LayoutTest(private val sight: Sight, private val fontScale: Float) {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose, "13:10:00")

    /** On a [tall] screen, lists show all their entries. */
    private fun show(tall: Boolean = false) {
        if (tall) RuntimeEnvironment.setQualifiers("+h3000dp")
        RuntimeEnvironment.setFontScale(fontScale)
        screen.prepare(sight.prepare)
        sight.file?.let { screen.documents.add("file", it) }
        screen.show { services, send -> with(sight) { screen.tracker.content(services, send) } }
        compose.waitForIdle()
        sight.then(screen)
        compose.waitForIdle()
    }

    private fun nodes(matcher: SemanticsMatcher): List<SemanticsNode> =
        compose.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes()

    /** What the screen reader or the text of [node] says. */
    private fun name(node: SemanticsNode): String {
        val own = node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
            ?: node.config.getOrNull(SemanticsProperties.Text)?.joinToString()
        return own ?: node.children.joinToString("/", transform = ::name)
    }

    private fun isInScrollable(node: SemanticsNode) = generateSequence(node.parent) { it.parent }
        .any { SemanticsActions.ScrollBy in it.config }

    @Test
    fun `touch targets are at least 48 dp`() {
        show(tall = true)
        val small = nodes(hasClickAction()).filter { node ->
            // The layout, and not the touch bounds, which Compose widens over what is beside them.
            val size = node.layoutInfo
            // Only the steps of a graph may be narrower: the arrows above the list lead to each of them too.
            val isStep = node.config.getOrNull(SemanticsProperties.TestTag) == STEP_TAG
            val smallest = if (isStep) size.height else minOf(size.width, size.height)
            // One pixel less is from rounding, where a width is divided between several targets.
            smallest < with(size.density) { 48.dp.toPx() } - 1
        }
        assertEquals(emptyList(), small.map { "${name(it)}: ${it.layoutInfo.width} x ${it.layoutInfo.height} px" })
    }

    @Test
    fun `no text is cut off`() {
        show(tall = true)
        val cut = nodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)).filter { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            val visible = node.boundsInRoot
            val isNarrowed = !visible.isEmpty && visible.width < node.size.width - 1
            isNarrowed || layouts.any(::isCut)
        }
        // The names of activities may end with "…" after two lines, where the screen reader still says all of it.
        assertEquals(emptyList(), cut.map(::name).filter { it != LONG_NAME })
    }

    /** Not `hasVisualOverflow`, which is also set for a text that is narrower than the space it could have. */
    private fun isCut(layout: TextLayoutResult): Boolean {
        val lines = 0 until layout.lineCount
        val text = layout.layoutInput.text.text
        val isWordBroken = lines.drop(1).map(layout::getLineStart)
            .any { text[it - 1].isLetterOrDigit() && text[it].isLetterOrDigit() }
        return layout.didOverflowHeight ||
            isWordBroken ||
            lines.any {
                layout.isLineEllipsized(it) ||
                    layout.getLineRight(it) - layout.getLineLeft(it) > layout.size.width + 1
            }
    }

    @Test
    fun `everything that does not scroll is on the screen`() {
        show()
        val isText = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
        val hidden = nodes(hasClickAction() or isText).filterNot(::isInScrollable).filter { node ->
            val visible = node.boundsInRoot
            visible.width < node.size.width - 1 || visible.height < node.size.height - 1
        }
        assertEquals(emptyList(), hidden.map(::name))
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} at {1}")
        fun parameters(): List<Array<Any>> = (DAYS + ACTIVITIES + WIDGETS + RECORDS + IMPORTS + STATISTICS)
            .flatMap { sight -> listOf(arrayOf(sight, 1f), arrayOf(sight, 2f)) }
    }
}
