package de.drehtuer.nexttimetracker.widget

import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.widget.OverviewView.TOTALS
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** The scenarios of the capability `widgets` for the widget "Day overview". */
class OverviewWidgetTest {
    private val tracker = TestTracker()

    private suspend fun entries() = assertIs<OverviewContent.Entries>(tracker.overview().content).rows

    private suspend fun totals() = assertIs<OverviewContent.Totals>(tracker.overview(TOTALS).content).rows

    private suspend fun entryTexts() = entries().map { "${nameOf(it.activity)} ${it.times} ${it.duration}" }

    private suspend fun totalTexts() = totals().map { "${nameOf(it.activity)} ${it.duration}" }

    @Test
    fun `of a very long day it shows the latest entries and all totals`() = runTest {
        tracker.addActivities("Work")
        repeat(80) {
            val start = "2027-03-01T%02d:%02d".format(it / 6, it % 6 * 10)
            tracker.record("Work", start, start.dropLast(1) + "5")
        }
        tracker.at("13:15:00")
        assertEquals(100, entries().size)
        assertEquals("Work 13:10 – 13:15 5 min", entryTexts().last())
        assertEquals("Untracked 04:55 – 05:00 5 min", entryTexts().first())
        assertEquals(listOf("Work 6 h 40 min", "Untracked 6 h 35 min"), totalTexts())
    }

    @Test
    fun `it says why there is nothing to show`() = runTest {
        for (view in OverviewView.entries) {
            assertEquals(OverviewContent.Message("No activities yet"), TestTracker().overview(view).content)
        }
        tracker.addActivities("Work")
        assertEquals(OverviewContent.Message("Nothing tracked yet"), tracker.overview().content)
        tracker.record("Work", "2027-03-02T09:00", "2027-03-02T10:00")
        assertEquals(OverviewContent.Message("Before your first record"), tracker.overview().content)
    }

    @Test
    fun `entries are those of the day view up to now`() = runTest {
        tracker.addActivities("Sleep", "Work")
        tracker.record("Sleep", "2027-02-28T23:00", "2027-03-01T07:00")
        tracker.record("Work", "2027-03-01T12:30", null)
        tracker.at("13:10:00")
        assertEquals("as of 13:10", tracker.overview().asOf)
        assertEquals(
            listOf("Sleep 00:00 – 07:00 7 h", "Untracked 07:00 – 12:30 5 h 30 min", "Work 12:30 – now 40 min"),
            entryTexts(),
        )
        assertEquals(listOf(false, false, true), entries().map { it.running })
        assertEquals(
            listOf(
                "Sleep, 00:00 to 07:00, 7 h, began the day before",
                "Untracked, 07:00 to 12:30, 5 h 30 min",
                "Work, 12:30 to now, 40 min, running",
            ),
            entries().map { it.spoken },
        )
    }

    @Test
    fun `totals are longest first, with untracked time last`() = runTest {
        tracker.addActivities("Lunch", "Work")
        tracker.record("Lunch", "2027-03-01T08:00", "2027-03-01T09:00")
        tracker.record("Work", "2027-03-01T13:00", "2027-03-01T15:00")
        tracker.at("15:00:00")
        assertEquals(listOf("Work 2 h", "Lunch 1 h", "Untracked 4 h"), totalTexts())
        assertEquals(listOf(0.5f, 0.25f, 1f), totals().map { it.part })
        assertEquals(listOf("Work, 2 h", "Lunch, 1 h", "Untracked, 4 h"), totals().map { it.spoken })
    }

    @Test
    fun `without untracked time there is no total for it`() = runTest {
        tracker.addActivities("Work")
        tracker.select("Work", "09:00:00")
        assertEquals(listOf("Work 0 min"), totalTexts())
    }

    @Test
    fun `overlapping activities count in full`() = runTest {
        tracker.addActivities("Travel", "Reading")
        tracker.record("Travel", "2027-03-01T08:00", "2027-03-01T09:00")
        tracker.record("Reading", "2027-03-01T08:30", "2027-03-01T09:30")
        tracker.at("09:30:00")
        assertEquals(listOf("Reading 1 h", "Travel 1 h"), totalTexts())
    }

    @Test
    fun `a selection that can still be undone is shown`() = runTest {
        tracker.addActivities("Lunch", "Work")
        tracker.settings(Settings())
        tracker.record("Work", "2027-03-01T09:00", null)
        tracker.select("Lunch", "12:00:00")
        assertEquals(listOf("Work 09:00 – 12:00 3 h", "Lunch 12:00 – now 0 min"), entryTexts())
    }

    @Test
    fun `after midnight only the new day is shown`() = runTest {
        tracker.addActivities("Work", "Sleep")
        tracker.record("Work", "2027-03-01T20:00", "2027-03-01T22:00")
        tracker.record("Sleep", "2027-03-01T22:00", null)
        tracker.clock.setTo("2027-03-02T07:00:00")
        assertEquals(listOf("Sleep 00:00 – now 7 h"), entryTexts())
    }

    @Test
    fun `the times of a day on which the clocks go back add up`() = runTest {
        tracker.addActivities("Sleep")
        tracker.record("Sleep", "2027-10-30T23:00", "2027-10-31T07:00")
        tracker.clock.setTo("2027-10-31T23:59:00")
        assertEquals(listOf("Sleep 8 h", "Untracked 16 h 59 min"), totalTexts())
    }
}
