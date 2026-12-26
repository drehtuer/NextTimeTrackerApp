package de.drehtuer.nexttimetracker.statistics

import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.DateRange
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.PeriodLength
import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.domain.Snapshot
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

/** It is Wednesday, 3 March 2027 at 13:00. Everything began on Monday at 08:00. */
class StatisticsModelTest {
    private val names = listOf("Work", "Sleep", "Sport", "Garden")
    private val activities = names.mapIndexed { index, name -> Activity(index + 1L, name, "blue", "star") }
    private val now = ClockReading(minute("2027-03-03T13:00"), BERLIN)
    private val week = PeriodChoice.Calendar(PeriodLength.WEEK)
    private val records = listOf(
        record("Work", "2027-03-01T08:00", "2027-03-01T17:00"),
        record("Sport", "2027-03-01T17:00", "2027-03-01T18:00"),
        record("Sleep", "2027-03-01T18:00", "2027-03-02T06:00"),
        record("Work", "2027-03-02T06:00", "2027-03-02T14:00"),
        record("Work", "2027-03-03T09:00", null),
    )

    private fun id(name: String) = names.indexOf(name) + 1L

    private fun day(day: Int) = LocalDate.of(2027, 3, day)

    private fun record(name: String, start: String, end: String?) =
        TimeRecord(0, id(name), minute(start), end?.let(::minute), BERLIN)

    private fun data(
        choice: PeriodChoice = week,
        records: List<TimeRecord> = this.records,
        now: ClockReading = this.now,
    ) = periodData(Snapshot(activities, records, records.minOfOrNull { it.start }, Settings(), null), choice, now)

    private fun model(view: StatisticsView = StatisticsView(), data: PeriodData = data()) = statisticsModel(data, view)

    private fun tracked(view: StatisticsView = StatisticsView(), data: PeriodData = data()) =
        assertIs<StatisticsContent.Tracked>(model(view, data).content)

    @Test
    fun `the period has its name, and leads to the ones beside it`() {
        val header = model().period
        assertEquals("1 – 7 March" to "This week", header.name to header.explanation)
        assertEquals(PeriodChoice.Calendar(PeriodLength.WEEK, day(1).minusWeeks(1)), header.previous)
        assertNull(header.next)
    }

    @Test
    fun `the list has the totals, longest first and untracked time last`() {
        val content = tracked()
        assertEquals(StepHeading("Whole week", isStep = false), content.heading)
        assertEquals(
            listOf("Work, 21 h, shown", "Sleep, 12 h, shown", "Sport, 1 h, shown", "Untracked, 19 h, shown"),
            content.rows.map { it.spoken },
        )
        assertEquals(listOf(1L, 2L, 3L, UNTRACKED), content.rows.map { it.id })
        assertFalse(content.canShowAll)
    }

    @Test
    fun `without untracked time it is not in the list`() {
        val monday = PeriodChoice.Range(DateRange(day(1), day(1)))
        assertEquals(listOf("Work", "Sleep", "Sport"), tracked(data = data(monday)).rows.map { it.name })
        assertEquals("Whole range", tracked(data = data(monday)).heading.text)
    }

    @Test
    fun `each step is read aloud`() {
        assertEquals(
            listOf(
                "Mon, 1 March. Work 9 h, Sleep 6 h, Sport 1 h, Untracked 0 min",
                "Tue, 2 March. Work 8 h, Sleep 6 h, Sport 0 min, Untracked 10 h",
                "Wed, 3 March, not complete. Work 4 h, Sleep 0 min, Sport 0 min, Untracked 9 h",
            ),
            tracked().graph.steps.filter { it.minutes != null }.map { it.spoken },
        )
    }

    @Test
    fun `Step in the future - it has no times, no mark and cannot be selected`() {
        val steps = tracked(StatisticsView(selected = day(4))).graph.steps
        assertEquals(7, steps.size)
        for (step in steps.drop(3)) {
            assertEquals(
                listOf(null, false, false),
                step.run {
                    listOf(minutes, isIncomplete, isSelected)
                },
            )
        }
        assertTrue(steps[2].isIncomplete)
        assertFalse(steps[0].isIncomplete)
        assertFalse(tracked(StatisticsView(selected = day(4))).heading.isStep)
    }

    @Test
    fun `Activity without time in the step - and the order stays`() {
        val content = tracked(StatisticsView(selected = day(2)))
        assertEquals(listOf("8 h", "6 h", "0 min", "10 h"), content.rows.map { it.duration })
        assertEquals(StepHeading("Tue, 2 March", isStep = true, previous = day(1), next = day(3)), content.heading)
    }

    @Test
    fun `the arrows lead only to steps that can be selected`() {
        assertNull(tracked(StatisticsView(selected = day(1))).heading.previous)
        assertEquals(day(2), tracked(StatisticsView(selected = day(1))).heading.next)
        assertNull(tracked(StatisticsView(selected = day(3))).heading.next)
        val first = tracked(StatisticsView(selected = day(1)), data(PeriodChoice.Calendar(PeriodLength.MONTH)))
        assertNull(first.heading.previous)
    }

    @Test
    fun `Hide the longest activity - the scale adapts`() {
        assertEquals(24 * 60L, tracked().graph.scale.end)
        val content = tracked(StatisticsView(hidden = setOf(id("Work"), id("Sleep"), UNTRACKED)))
        assertEquals(60L, content.graph.scale.end)
        assertEquals(listOf("Sport"), content.graph.series.map { it?.name })
        assertEquals(listOf(false, false, true, false), content.rows.map { it.isShown })
        assertEquals("Work, 21 h, hidden" to "Show Work", content.rows[0].spoken to content.rows[0].toggle)
        assertEquals("Hide Sport", content.rows[2].toggle)
    }

    @Test
    fun `lines have the scale of the highest point, bars that of the highest bar`() {
        val view = StatisticsView(hidden = setOf(UNTRACKED))
        assertEquals(18 * 60L, tracked(view).graph.scale.end)
        assertEquals(9 * 60L, tracked(view.copy(showsLines = true)).graph.scale.end)
    }

    @Test
    fun `Everything is hidden`() {
        for (lines in listOf(false, true)) {
            val content = tracked(StatisticsView(lines, activities.map { it.id }.toSet() + UNTRACKED))
            assertEquals(emptyList(), content.graph.series)
            assertEquals(1, content.graph.scale.end)
            assertEquals(4, content.rows.size)
        }
    }

    @Test
    fun `selecting the only shown one shows all, and any other only this`() {
        val content = tracked(StatisticsView().showOnly(id("Sport"), data().all))
        assertEquals(
            listOf("Show only this", "Show only this", "Show all", "Show only this"),
            content.rows.map { it.action },
        )
        assertTrue(content.canShowAll)
        assertTrue(tracked().rows.none { it.isOnlyShown })
    }

    @Test
    fun `Another month - what is hidden or shown alone stays so for activities that only it has`() {
        val inApril = data(
            PeriodChoice.Range(DateRange(day(1), day(1).plusMonths(2))),
            records + record("Garden", "2027-04-01T08:00", "2027-04-01T17:00"),
            ClockReading(minute("2027-06-01T13:00"), BERLIN),
        )
        val content = tracked(StatisticsView().showOnly(id("Sport"), data().all), inApril)
        assertEquals(listOf("Sport"), content.rows.filter { it.isShown }.map { it.name })
        assertTrue(tracked(StatisticsView(hidden = setOf(id("Garden")))).canShowAll)
    }

    @Test
    fun `Before the first record, and nothing tracked at all`() {
        val february = PeriodChoice.Calendar(PeriodLength.MONTH, LocalDate.parse("2027-02-01"))
        val before = model(data = data(february))
        assertEquals(StatisticsContent.BeforeFirstRecord("Mon, 1 March"), before.content)
        assertEquals(PeriodChoice.Calendar(PeriodLength.MONTH), before.period.next)
        assertEquals(StatisticsContent.NothingTracked, model(data = data(records = emptyList())).content)
    }

    @Test
    fun `with many steps only the special ones have a point`() {
        val month = data(PeriodChoice.Calendar(PeriodLength.MONTH))
        fun points(view: StatisticsView, data: PeriodData) = tracked(view, data).graph.run {
            steps.filter { it.minutes != null && hasPoint(it) }.map { it.first.dayOfMonth }
        }
        assertEquals(listOf(3), points(StatisticsView(), month))
        assertEquals(listOf(1, 3), points(StatisticsView(selected = day(1)), month))
        assertEquals(listOf(1, 2, 3), points(StatisticsView(), data()))
        // A line of one step would not be seen without it.
        val oneDay = data(
            PeriodChoice.Calendar(PeriodLength.MONTH, day(1)),
            listOf(record("Work", "2027-03-31T09:00", "2027-03-31T10:00")),
            ClockReading(minute("2027-04-01T00:00"), BERLIN),
        )
        assertEquals(listOf(31), points(StatisticsView(), oneDay))
    }

    @Test
    fun `at most 13 lines end in a symbol, those with the longest totals`() {
        val steps = listOf(GraphStep(day(1), List(15) { if (it == 14) 99L else it.toLong() }, false, false, ""))
        val later = steps.map { it.copy(minutes = null) }
        val graph = GraphModel(List(15) { null }, steps + later, showsLines = true, scaleFor(99), emptyList())
        assertEquals(listOf(14) + (13 downTo 2).toList(), graph.namedLines)
    }

    @Test
    fun `every event does the same in every state`() {
        val all = setOf(1L, 2L, UNTRACKED)
        val subsets = all.fold(listOf(emptySet<Long>())) { sets, id -> sets + sets.map { it + id } }
        val views = listOf(false, true).flatMap { lines ->
            subsets.flatMap { hidden -> listOf(null, day(1), day(2)).map { StatisticsView(lines, hidden, it) } }
        }
        assertEquals(48, views.toSet().size)
        for (view in views) {
            assertEquals(view, StatisticsView.ofSaved(view.toSaved()))
            assertEquals(StatisticsView(view.showsLines, emptySet(), view.selected), view.showAll())
            assertEquals(StatisticsView(view.showsLines, view.hidden, null), view.close())
            for (id in all) {
                val toggled = if (id in view.hidden) view.hidden - id else view.hidden + id
                assertEquals(StatisticsView(view.showsLines, toggled, view.selected), view.toggle(id))
                assertEquals(StatisticsView(view.showsLines, all - id, view.selected), view.showOnly(id, all))
            }
            for (step in listOf(day(1), day(2))) {
                val selected = if (step == view.selected) null else step
                assertEquals(StatisticsView(view.showsLines, view.hidden, selected), view.select(step))
            }
        }
    }

    @Test
    fun `A new week begins - a selected step of the week before is dropped`() {
        val nextWeek = data(now = ClockReading(minute("2027-03-08T00:10"), BERLIN))
        val content = tracked(StatisticsView(selected = day(3)), nextWeek)
        assertEquals("Whole week", content.heading.text)
        assertTrue(content.graph.steps.none { it.isSelected })
    }
}
