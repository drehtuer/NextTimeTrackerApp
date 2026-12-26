package de.drehtuer.nexttimetracker.statistics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.DayCalculator
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.PeriodLength
import de.drehtuer.nexttimetracker.domain.days
import de.drehtuer.nexttimetracker.domain.step
import de.drehtuer.nexttimetracker.domain.withLength
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.ui.EmptyScreen
import de.drehtuer.nexttimetracker.ui.ScreenFrame
import de.drehtuer.nexttimetracker.ui.ScreenServices
import de.drehtuer.nexttimetracker.ui.Segments
import de.drehtuer.nexttimetracker.ui.SideOrBelow
import de.drehtuer.nexttimetracker.ui.SymbolButton
import de.drehtuer.nexttimetracker.ui.TextAction
import de.drehtuer.nexttimetracker.ui.TimeName
import de.drehtuer.nexttimetracker.ui.TitleBar
import de.drehtuer.nexttimetracker.ui.TotalRow
import de.drehtuer.nexttimetracker.ui.barPart
import de.drehtuer.nexttimetracker.ui.undoBarFor
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** How the time of each activity changed in a week, month, year or range, and how much it was. */
@Composable
fun StatisticsScreen(services: ScreenServices, screen: Screen.Statistics, send: (NavigationEvent) -> Unit) {
    // The numbers come with their period, so a new one is never shown with those of the one before.
    val current by remember(services, screen.period) {
        services.observe { DayCalculator.rangeOf(screen.period.days(it.date), it.zone) }
            .map { it to periodData(it.snapshot, screen.period, it.now) }
            .flowOn(services.background)
    }.collectAsStateWithLifecycle(null)
    val (shown, data) = current ?: return
    var view by rememberSaveable(
        stateSaver = listSaver<StatisticsView, String>({
            it.toSaved()
        }, StatisticsView::ofSaved),
    ) {
        mutableStateOf(StatisticsView())
    }
    var choosesRange by rememberSaveable { mutableStateOf(false) }
    val model = remember(data, view) { statisticsModel(data, view) }
    val choose = { choice: PeriodChoice ->
        // The length that is chosen already can be touched too, and changes nothing.
        if (choice != data.choice) {
            view = view.close()
            send(NavigationEvent.ChoosePeriod(choice))
        }
    }

    ScreenFrame(
        topBar = { TitleBar("Statistics", onBack = { send(NavigationEvent.Back()) }) },
        undo = undoBarFor(shown, services),
    ) {
        val period = @Composable {
            LengthBar(
                data.choice,
                onLength = { choose(data.choice.withLength(it, data.today)) },
                onRange = { choosesRange = true },
            )
            PeriodBar(model.period, choose, onRange = { choosesRange = true })
        }
        when (val content = model.content) {
            StatisticsContent.NothingTracked -> NothingTracked()

            is StatisticsContent.BeforeFirstRecord -> Column {
                period()
                EmptyScreen(
                    R.drawable.ic_calendar,
                    "Before your first record",
                    "You started tracking on ${content.firstDate}.",
                )
            }

            is StatisticsContent.Tracked -> Tracked(data, content, view, onChange = { view = it }, period)
        }
    }

    if (choosesRange) {
        RangeDialog(
            RangeDraft.of(data.statistics.days, data.today),
            onChoose = {
                choosesRange = false
                choose(it)
            },
            onCancel = { choosesRange = false },
        )
    }
}

@Composable
private fun NothingTracked() = EmptyScreen(
    R.drawable.ic_statistics,
    "Nothing tracked yet",
    "Once you track something, you see here how your time changes.",
)

@Composable
private fun Tracked(
    data: PeriodData,
    content: StatisticsContent.Tracked,
    view: StatisticsView,
    onChange: (StatisticsView) -> Unit,
    period: @Composable () -> Unit,
) = HeadAndList(
    head = {
        Column {
            period()
            StatisticsGraph(content.graph, { onChange(view.select(it)) }, Modifier.padding(horizontal = 16.dp))
            GraphSwitch(view, content.canShowAll, onChange)
        }
    },
) { StatisticsList(data, content, view, onChange) }

private val LENGTHS = listOf("Week", "Month", "Year", "Range")

/** The range comes after the lengths of the calendar. With a large font, each two of them share a row. */
@Composable
private fun LengthBar(choice: PeriodChoice, onLength: (PeriodLength) -> Unit, onRange: () -> Unit) {
    val selected = (choice as? PeriodChoice.Calendar)?.length?.ordinal ?: LENGTHS.lastIndex
    val select = { index: Int -> PeriodLength.entries.getOrNull(index)?.let(onLength) ?: onRange() }
    val inRow = if (LocalDensity.current.fontScale >= LARGE_FONT) 2 else LENGTHS.size
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LENGTHS.indices.chunked(inRow).forEach { row ->
            Segments(
                row.map(LENGTHS::get),
                (selected - row.first()).takeIf { it in row.indices },
                { select(row[it]) },
                Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The period with the ones before and after it. A range has none, but can be changed here. */
@Composable
private fun PeriodBar(period: PeriodHeader, onChoose: (PeriodChoice) -> Unit, onRange: () -> Unit) {
    val spoken = "${period.name}, ${period.explanation}"
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (period.choice is PeriodChoice.Range) {
            TimeName(
                period.name,
                period.explanation,
                "$spoken. Choose a range",
                Modifier.weight(1f).padding(horizontal = 12.dp),
                onRange,
            )
        } else {
            val word = period.choice.word
            Arrow(R.drawable.ic_chevron_left, "Previous $word", period.previous, onChoose)
            TimeName(period.name, period.explanation, spoken, Modifier.weight(1f))
            Arrow(R.drawable.ic_chevron_right, "Next $word", period.next, onChoose)
        }
    }
}

/** Leads to [target], or is disabled without one. */
@Composable
private fun <T : Any> Arrow(icon: Int, label: String, target: T?, onClick: (T) -> Unit) =
    SymbolButton(icon, label, { target?.let(onClick) }, enabled = target != null)

@Composable
private fun GraphSwitch(view: StatisticsView, canShowAll: Boolean, onChange: (StatisticsView) -> Unit) {
    SideOrBelow(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        side = { if (canShowAll) TextAction("Show all", { onChange(view.showAll()) }) },
    ) {
        Segments(
            listOf("Bars", "Lines"),
            selected = if (view.showsLines) 1 else 0,
            { onChange(view.copy(showsLines = it == 1)) },
        )
    }
}

@Composable
private fun StatisticsList(
    data: PeriodData,
    content: StatisticsContent.Tracked,
    view: StatisticsView,
    onChange: (StatisticsView) -> Unit,
) {
    val longest = content.rows.maxOfOrNull { it.minutes } ?: 0
    Column(Modifier.padding(bottom = 8.dp)) {
        ListHeading(content.heading, data.choice, view, onChange)
        for (row in content.rows) {
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                val onlyThis = {
                    onChange(if (row.isOnlyShown) view.showAll() else view.showOnly(row.id, data.all))
                }
                Box(
                    Modifier.weight(1f)
                        .clickable(onClickLabel = row.action, role = Role.Button, onClick = onlyThis)
                        .semantics { contentDescription = row.spoken },
                ) {
                    TotalRow(
                        row.activity,
                        row.minutes,
                        barPart(row.minutes, longest).takeIf { row.minutes > 0 },
                        Modifier.clearAndSetSemantics {},
                        isMuted = !row.isShown,
                    )
                }
                SymbolButton(
                    if (row.isShown) R.drawable.ic_visible else R.drawable.ic_hidden,
                    row.toggle,
                    { onChange(view.toggle(row.id)) },
                )
            }
        }
    }
}

/** What the times in the list are of, and the way to the other steps. */
@Composable
private fun ListHeading(
    heading: StepHeading,
    choice: PeriodChoice,
    view: StatisticsView,
    onChange: (StatisticsView) -> Unit,
) {
    val style = MaterialTheme.typography.titleMedium
    if (!heading.isStep) {
        Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
            Text(heading.text, Modifier.semantics { heading() }, style = style)
        }
        return
    }
    val word = choice.step.word
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Arrow(R.drawable.ic_chevron_left, "Previous $word", heading.previous) { onChange(view.select(it)) }
        Text(heading.text, Modifier.weight(1f).semantics { heading() }, textAlign = TextAlign.Center, style = style)
        Arrow(R.drawable.ic_chevron_right, "Next $word", heading.next) { onChange(view.select(it)) }
        SymbolButton(R.drawable.ic_close, "Show the whole ${choice.word}", { onChange(view.close()) })
    }
}
