package de.drehtuer.nexttimetracker.widget

import de.drehtuer.nexttimetracker.domain.LONDON
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.domain.TrackerStore
import de.drehtuer.nexttimetracker.domain.minute
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Test

private const val ACTIVITIES = 1
private const val OVERVIEW = 2

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetUpdaterTest {
    private val tracker = TestTracker()
    private val choices = FakeWidgetChoices()
    private val placed = FakePlacedWidgets()
    private val updater = updater(tracker.store)

    private fun updater(store: TrackerStore) = WidgetUpdater(store, tracker.tracking, tracker.clock, choices, placed)

    private fun place(activities: Boolean = true, overview: Boolean = true) {
        placed.activities = listOf(ACTIVITIES).filter { activities }
        placed.overviews = listOf(OVERVIEW).filter { overview }
    }

    private suspend fun chooseWork() {
        tracker.addActivities("Work", "Lunch")
        choices.chooseActivities(ACTIVITIES, setOf(tracker.id("Work")))
    }

    private fun TestScope.start() {
        backgroundScope.launch { updater.run() }
        runCurrent()
    }

    private fun entries() =
        assertIs<OverviewContent.Entries>(placed.drawnOverviews.getValue(OVERVIEW).content).rows.map { it.times }

    private fun since() = placed.drawnActivities.getValue(ACTIVITIES).rows.map { it.since }

    @Test
    fun `without a widget nothing is done`() = runTest {
        chooseWork()
        start()
        tracker.select("Work", "09:00:00")
        tracker.clock.advance(Duration.ofMinutes(1))
        updater.update()
        assertEquals(0, placed.updates)
        assertNotNull(tracker.store.pending)
    }

    @Test
    fun `every widget is drawn with its own choice`() = runTest {
        chooseWork()
        placed.activities = listOf(ACTIVITIES, 3)
        placed.overviews = listOf(OVERVIEW, 4)
        choices.chooseActivities(3, setOf(tracker.id("Lunch")))
        choices.chooseView(4, OverviewView.TOTALS)
        tracker.record("Work", "2027-03-01T08:00", "2027-03-01T09:00")
        updater.update()
        assertEquals(
            listOf("Work", "Lunch"),
            listOf(ACTIVITIES, 3).map { id ->
                placed.drawnActivities.getValue(id).rows.single().activity.name
            },
        )
        assertEquals(listOf("08:00 – 09:00"), entries())
        assertIs<OverviewContent.Totals>(placed.drawnOverviews.getValue(4).content)
    }

    @Test
    fun `every change in the store is drawn`() = runTest {
        chooseWork()
        place()
        start()
        tracker.select("Work", "09:00:00")
        runCurrent()
        assertEquals(listOf<String?>("09:00"), since())
        assertEquals("Started Work", placed.drawnActivities.getValue(ACTIVITIES).undo)
        assertEquals(listOf("09:00 – now"), entries())

        tracker.tracking.undo()
        runCurrent()
        assertEquals(listOf(null), since())

        tracker.record("Lunch", "2027-03-01T07:00", "2027-03-01T08:00")
        runCurrent()
        assertEquals(listOf("07:00 – 08:00", "08:00 – now"), entries())
    }

    @Test
    fun `changes are also drawn after midnight`() = runTest {
        chooseWork()
        place()
        start()
        tracker.clock.setTo("2027-03-02T08:00:00")
        updater.update()
        runCurrent()
        tracker.record("Work", "2027-03-02T07:00", "2027-03-02T08:00")
        runCurrent()
        assertEquals(listOf("07:00 – 08:00"), entries())
    }

    @Test
    fun `an expired selection is committed first`() = runTest {
        chooseWork()
        place()
        tracker.select("Work", "09:00:00")
        tracker.at("09:00:05")
        updater.update()
        assertNull(tracker.store.pending)
        assertEquals(listOf("Work 09:00-"), tracker.stored)
        assertNull(placed.drawnActivities.getValue(ACTIVITIES).undo)
        assertEquals(listOf<String?>("09:00"), since())
    }

    @Test
    fun `the refresh is set, replaced and cancelled`() = runTest {
        chooseWork()
        place(overview = false)
        updater.update()
        assertNull(placed.refresh)
        tracker.select("Work", "09:00:10")
        updater.update()
        assertEquals(minute("2027-03-01T09:00").toInstant().plusSeconds(15), placed.refresh)
        place()
        tracker.at("09:00:15")
        updater.update()
        assertEquals(minute("2027-03-01T09:01").toInstant(), placed.refresh)
        place(overview = false)
        updater.update()
        assertNull(placed.refresh)
    }

    @Test
    fun `the time and the time zone are those of the update`() = runTest {
        chooseWork()
        place()
        tracker.record("Work", "2027-03-01T10:00", null)
        tracker.at("10:30:00")
        tracker.clock.travelTo(LONDON)
        updater.update()
        assertEquals(listOf<String?>("09:00"), since())
        assertEquals("as of 09:30", placed.drawnOverviews.getValue(OVERVIEW).asOf)
    }

    @Test
    fun `updates do not overlap`() = runTest {
        chooseWork()
        place()
        var reading = 0
        val slow = object : TrackerStore by tracker.store {
            override fun observe(range: de.drehtuer.nexttimetracker.domain.MinuteRange) =
                tracker.store.observe(range).onStart {
                    assertEquals(1, ++reading)
                    repeat(5) { yield() }
                    reading--
                }
        }
        val updater = updater(slow)
        repeat(3) { launch { updater.update() } }
        testScheduler.advanceUntilIdle()
        assertEquals(3, placed.updates)
    }

    @Test
    fun `a tap is carried out and drawn`() = runTest {
        chooseWork()
        place()
        val actions = WidgetActions(tracker.tracking, choices, updater)
        actions.carryOut(WidgetAction.Select(tracker.id("Work")))
        assertEquals(listOf<String?>("09:00"), since())
        actions.carryOut(WidgetAction.Undo)
        assertEquals(listOf(null), since())
        assertEquals(emptyList(), tracker.stored)

        tracker.record("Lunch", "2027-03-01T08:00", "2027-03-01T09:00")
        actions.carryOut(WidgetAction.Show(OVERVIEW, OverviewView.TOTALS))
        assertIs<OverviewContent.Totals>(placed.drawnOverviews.getValue(OVERVIEW).content)
    }

    @Test
    fun `undo that is tapped too late changes nothing`() = runTest {
        chooseWork()
        place()
        val actions = WidgetActions(tracker.tracking, choices, updater)
        tracker.select("Work", "09:00:00")
        tracker.at("09:01:00")
        actions.carryOut(WidgetAction.Undo)
        assertEquals(listOf("Work 09:00-"), tracker.stored)
        assertNull(placed.drawnActivities.getValue(ACTIVITIES).undo)
    }
}
