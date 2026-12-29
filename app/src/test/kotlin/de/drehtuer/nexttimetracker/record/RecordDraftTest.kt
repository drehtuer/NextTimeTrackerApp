package de.drehtuer.nexttimetracker.record

import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.EditProblem
import de.drehtuer.nexttimetracker.domain.EnteredTime
import de.drehtuer.nexttimetracker.domain.LONDON
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.Occurrence
import de.drehtuer.nexttimetracker.domain.RecordEdit
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

class RecordDraftTest {
    private val now = ClockReading(minute("2027-03-01T13:10"), BERLIN)
    private val date = LocalDate.parse("2027-03-01")
    private val repeated = DraftTime(LocalDate.parse("2027-10-31"), LocalTime.parse("02:30"), Occurrence.FIRST)
    private val draft = RecordDraft(5, 7, DraftTime(date, LocalTime.parse("08:30")), repeated)

    @Test
    fun `a new time or date has to be chosen anew if it occurs twice`() {
        assertEquals(DraftTime(date, repeated.time), repeated.with(date))
        assertEquals(DraftTime(repeated.date, LocalTime.NOON), repeated.with(LocalTime.NOON))
    }

    @Test
    fun `moving changes the date over midnight`() {
        val start = DraftTime(date, LocalTime.parse("00:05"))
        assertEquals(DraftTime(date.minusDays(1), LocalTime.parse("23:50")), start.moved(-15, BERLIN))
        assertEquals(DraftTime(date), DraftTime(date).moved(-15, BERLIN))
    }

    @Test
    fun `a new record has the known times, or only a date`() {
        val times = MinuteRange(minute("2027-03-01T23:00"), minute("2027-03-02T00:00"))
        val midnight = DraftTime(date.plusDays(1), LocalTime.MIDNIGHT)
        assertEquals(
            RecordDraft(null, null, DraftTime(date, LocalTime.parse("23:00")), midnight),
            newDraft(times, null, now),
        )
        assertEquals(RecordDraft(null, null, DraftTime(date), DraftTime(date)), newDraft(null, null, now))
        val before = date.minusDays(2)
        assertEquals(RecordDraft(null, null, DraftTime(before), DraftTime(before)), newDraft(null, before, now))
    }

    @Test
    fun `a stored record is shown as it is`() {
        val record = TimeRecord(5, 7, minute("2027-03-01T08:30"), null, BERLIN)
        val start = DraftTime(date, LocalTime.parse("08:30"))
        assertEquals(RecordDraft(5, 7, start, null), draftOf(record, BERLIN))
        val ended = record.copy(end = minute("2027-03-01T12:00"))
        assertEquals(DraftTime(date, LocalTime.NOON), draftOf(ended, BERLIN).end)
    }

    @Test
    fun `it follows its record exactly if only the record has an end`() {
        val running = TimeRecord(5, 7, minute("2027-03-01T08:30"), null, BERLIN)
        val stopped = running.copy(end = minute("2027-03-01T12:00"))
        val open = draftOf(running, BERLIN)
        val ended = open.copy(end = DraftTime(date, LocalTime.parse("11:45")))
        val withoutTime = open.copy(end = DraftTime(date))
        val new = newDraft(null, null, now)
        val newRunning = new.copy(end = null)
        for (entered in listOf(open, ended, withoutTime, new, newRunning)) {
            for (record in listOf(running, stopped, stopped.copy(id = 6), null)) {
                val follows = entered == open && record == stopped
                val expected = if (follows) open.copy(end = DraftTime(date, LocalTime.NOON)) else entered
                assertEquals(expected, entered.following(record, BERLIN), "$entered, $record")
            }
        }
    }

    @Test
    fun `the end of a followed record is told in the current time zone`() {
        val stopped = TimeRecord(5, 7, minute("2027-03-01T08:30"), minute("2027-03-01T12:00"), BERLIN)
        val open = draftOf(stopped.copy(end = null), BERLIN)
        assertEquals(DraftTime(date, LocalTime.parse("11:00")), open.following(stopped, LONDON).end)
    }

    @Test
    fun `a record is found around its start, also in another time zone`() {
        val start = DraftTime(date, LocalTime.parse("00:10"))
        assertEquals(
            MinuteRange(minute("2027-02-28T00:00"), minute("2027-03-03T00:00")),
            daysAround(start, BERLIN),
        )
        val record = TimeRecord(5, 7, minute("2027-03-01T00:10"), minute("2027-03-01T00:20"), BERLIN)
        for (zone in listOf("Pacific/Auckland", "Pacific/Honolulu")) {
            assertTrue(record.touches(daysAround(start, ZoneId.of(zone))), zone)
        }
    }

    @Test
    fun `it can be saved as it was entered`() {
        val start = EnteredTime(LocalDateTime.parse("2027-03-01T08:30"))
        val end = EnteredTime(LocalDateTime.parse("2027-10-31T02:30"), Occurrence.FIRST)
        assertEquals(RecordEdit(5, 7, start, end), draft.toEdit())
        assertEquals(RecordEdit(5, 7, null, null), draft.copy(start = DraftTime(date), end = null).toEdit())
    }

    @Test
    fun `a change may only solve the problems of what was changed`() {
        assertEquals(emptySet(), draft.solvedBy(draft))
        assertEquals(setOf(EditProblem.ACTIVITY_MISSING), draft.solvedBy(draft.copy(activityId = 8)))
        assertEquals(
            START_PROBLEMS + EditProblem.END_NOT_AFTER_START,
            draft.solvedBy(draft.copy(start = DraftTime(date))),
        )
        assertEquals(END_PROBLEMS, draft.solvedBy(draft.copy(end = null)))
    }

    @Test
    fun `every problem belongs to one field`() {
        assertEquals(
            EditProblem.entries.toList().sorted(),
            (START_PROBLEMS.toList() + END_PROBLEMS + EditProblem.ACTIVITY_MISSING).sorted(),
        )
    }

    @Test
    fun `every draft is the same after saving and restoring`() {
        for (saved in listOf(draft, draft.copy(end = null), newDraft(null, null, now))) {
            assertEquals(saved, draftOf(saved.toText()))
        }
    }

    @Test
    fun `text that is unknown is no draft`() {
        for (text in listOf("", "5 7", "5 7 yesterday - -", "5 7 2027-03-01 08:30", "5 7 2027-03-01 08:30 THIRD")) {
            assertNull(draftOf(text), text)
        }
    }
}
