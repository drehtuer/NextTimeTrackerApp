package de.drehtuer.nexttimetracker.day

import de.drehtuer.nexttimetracker.domain.ALWAYS
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.RecordTarget
import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import de.drehtuer.nexttimetracker.domain.withPendingApplied
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class DayModelTest {
    private val tracker = TestTracker()
    private val today = LocalDate.parse(TestTracker.DATE)

    private suspend fun model(date: LocalDate? = null): DayModel {
        val now = tracker.clock.changes.first()
        return dayModel(tracker.store.observe(ALWAYS).first().withPendingApplied(), shownDate(date, now), now)
    }

    private suspend fun rows(date: LocalDate? = null) = assertIs<DayContent.Tracked>(model(date).content).entries

    /** Times such as "2027-03-01T09:00". */
    private suspend fun record(name: String, start: String, end: String?) = tracker.store.transaction {
        insertRecord(TimeRecord(NOT_STORED, tracker.id(name), minute(start), end?.let(::minute), BERLIN))
    }

    @Test
    fun `the shown date is never in the future`() {
        val now = ClockReading(minute("2027-03-01T00:00"), BERLIN)
        assertEquals(today, shownDate(null, now))
        assertEquals(today, shownDate(today, now))
        assertEquals(today, shownDate(today.plusDays(1), now))
        assertEquals(today.minusDays(1), shownDate(today.minusDays(1), now))
    }

    @Test
    fun `today is chosen without its date`() = runTest {
        val model = model(today.minusDays(1))
        assertEquals("Yesterday" to "Sun, 28 February", model.name to model.dateText)
        assertEquals(false, model.isToday)
        assertEquals(NavigationEvent.ChooseDate(null), model.choose(today))
        assertEquals(NavigationEvent.ChooseDate(today.minusDays(2)), model.choose(today.minusDays(2)))
    }

    @Test
    fun `a day without entries says why`() = runTest {
        assertEquals(DayContent.NoActivities, model().content)
        assertNull(model().running)
        tracker.addActivities("Work")
        assertEquals(DayContent.NoRecords, model().content)
        tracker.select("Work", "09:00:00")
        assertEquals(DayContent.BeforeFirstRecord("Mon, 1 March"), model(today.minusDays(1)).content)
        assertEquals(1, rows().size)
    }

    @Test
    fun `entries have their times, durations and labels`() = runTest {
        tracker.addActivities("Sleep", "Work", "Lunch")
        record("Sleep", "2027-02-28T23:00", "2027-03-01T07:00")
        record("Lunch", "2027-03-01T12:00", "2027-03-01T12:30")
        record("Work", "2027-03-01T12:30", null)
        tracker.at("13:10:00")
        assertEquals(
            listOf(
                "Sleep, 00:00 to 07:00, 7 h, began the day before",
                "Untracked, 07:00 to 12:00, 5 h. Add a record",
                "Lunch, 12:00 to 12:30, 30 min",
                "Work, 12:30 to now, 40 min, running",
            ),
            rows().map { it.spoken },
        )
        assertEquals("12:30 – now", rows().last().times)
        assertEquals("Sleep, 23:00 to 24:00, 1 h, continues the next day", rows(today.minusDays(1)).single().spoken)
    }

    @Test
    fun `untracked time ends now, unless an activity has just been started`() = runTest {
        tracker.addActivities("Work")
        record("Work", "2027-03-01T09:00", "2027-03-01T17:00")
        tracker.at("18:00:00")
        assertEquals("17:00 – now", rows().last().times)
        tracker.select("Work", "18:00:00")
        assertEquals(listOf("09:00 – 17:00", "17:00 – 18:00", "18:00 – now"), rows().map { it.times })
    }

    @Test
    fun `a day without records is untracked from start to end`() = runTest {
        tracker.addActivities("Work")
        record("Work", "2027-02-20T09:00", "2027-02-20T10:00")
        assertEquals(
            "Untracked, 00:00 to 24:00, 24 h. Add a record",
            rows(LocalDate.parse("2027-02-25")).single().spoken,
        )
    }

    @Test
    fun `an entry opens its record, or a new one for its time`() = runTest {
        tracker.addActivities("Work", "Lunch")
        val work = record("Work", "2027-03-01T09:00", "2027-03-01T12:00")
        tracker.select("Lunch", "13:00:00")
        assertEquals(
            listOf(
                NavigationEvent.OpenRecord(RecordTarget.Stored(work)),
                NavigationEvent.OpenRecord(
                    RecordTarget.New,
                    MinuteRange(minute("2027-03-01T12:00"), minute("2027-03-01T13:00")),
                ),
                NavigationEvent.OpenRecord(RecordTarget.RunningOf(tracker.id("Lunch"))),
            ),
            rows().map { it.opens },
        )
    }

    @Test
    fun `the bar says what is running, whichever day is shown`() = runTest {
        tracker.addActivities("Travel", "Reading")
        assertEquals(RunningNow(null, "Nothing is running", null, "Start"), model().running)

        tracker.settings(Settings(severalActivities = true))
        tracker.select("Travel", "08:00:00")
        tracker.waitForUndo()
        tracker.at("08:20:00")
        val travel = tracker.store.activities.first()
        val expected = RunningNow(travel, "Travel", "since 08:00 · 20 min", "Switch")
        assertEquals(expected, model().running)
        assertEquals(expected, model(today.minusDays(3)).running)

        tracker.select("Reading", "08:30:00")
        tracker.at("08:40:00")
        val reading = tracker.store.activities.last()
        assertEquals(RunningNow(reading, "Reading and 1 more", "since 08:30 · 10 min", "Track"), model().running)
    }

    @Test
    fun `of two started in the same minute, the later selection is named`() = runTest {
        tracker.addActivities("Travel", "Reading")
        tracker.settings(Settings(severalActivities = true))
        tracker.select("Reading", "08:00:00")
        tracker.waitForUndo()
        tracker.select("Travel", "08:00:30")
        assertEquals("Travel and 1 more", model().running?.text)
        tracker.waitForUndo()
        assertEquals("Travel and 1 more", model().running?.text)
    }

    @Test
    fun `every bar can be seen`() {
        assertEquals(1f, barPart(40, 40))
        assertEquals(0.5f, barPart(20, 40))
        assertEquals(0.02f, barPart(0, 40))
        assertEquals(0.02f, barPart(0, 0))
    }
}
