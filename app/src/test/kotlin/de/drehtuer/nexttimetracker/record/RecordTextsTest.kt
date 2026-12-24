package de.drehtuer.nexttimetracker.record

import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.EditPlan
import de.drehtuer.nexttimetracker.domain.EditProblem
import de.drehtuer.nexttimetracker.domain.LONDON
import de.drehtuer.nexttimetracker.domain.Occurrence
import de.drehtuer.nexttimetracker.domain.RecordEffect
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class RecordTextsTest {
    private val now = ClockReading(minute("2027-03-01T13:10"), BERLIN)

    private fun time(time: String, date: String = "2027-03-01", occurrence: Occurrence? = null) =
        DraftTime(LocalDate.parse(date), LocalTime.parse(time), occurrence)

    private fun draft(start: DraftTime, end: DraftTime?) = RecordDraft(5, 7, start, end)

    @Test
    fun `every problem has its message`() {
        val skipped = time("02:30", "2027-03-28")
        val expected = mapOf(
            EditProblem.START_MISSING to "Choose a start time.",
            EditProblem.START_DOES_NOT_EXIST to
                "02:30 does not exist on this day. The clocks go from 02:00 to 03:00.",
            EditProblem.START_OCCURS_TWICE to "Choose which 02:30 you mean.",
            EditProblem.START_IN_FUTURE to "The start is in the future.",
            EditProblem.END_DOES_NOT_EXIST to
                "02:30 does not exist on this day. The clocks go from 02:00 to 03:00.",
            EditProblem.END_OCCURS_TWICE to "Choose which 02:30 you mean.",
            EditProblem.END_IN_FUTURE to "The end is in the future.",
            EditProblem.END_NOT_AFTER_START to "The end has to be after the start.",
            EditProblem.END_MISSING to "Choose an end time.",
            EditProblem.ACTIVITY_MISSING to "Choose an activity.",
        )
        assertEquals(expected, EditProblem.entries.associateWith { problemText(it, skipped, BERLIN) })
    }

    @Test
    fun `a time that exists after all has no message`() {
        assertNull(problemText(EditProblem.END_DOES_NOT_EXIST, time("02:30", "2027-03-28"), LONDON))
        assertNull(problemText(EditProblem.END_DOES_NOT_EXIST, DraftTime(LocalDate.parse("2027-03-28")), BERLIN))
    }

    @Test
    fun `the duration is only known while the times are valid`() {
        val start = time("08:30")
        assertEquals("3 h 30 min", draftDurationText(draft(start, time("12:00")), now))
        assertEquals("4 h 40 min so far", draftDurationText(draft(start, null), now))
        assertNull(draftDurationText(draft(start, null).copy(recordId = null), now))
        assertNull(draftDurationText(draft(start, time("08:30")), now))
        assertNull(draftDurationText(draft(start, time("13:11")), now))
        assertNull(draftDurationText(draft(DraftTime(start.date), time("12:00")), now))
    }

    @Test
    fun `the question before deleting names the record`() {
        assertEquals(
            "Work, 08:30 – 12:00, is removed from the day. This cannot be undone.",
            deleteText("Work", draft(time("08:30"), time("12:00")), BERLIN),
        )
        assertEquals(
            "Work has been running since 12:30. Deleting the record also stops it. This cannot be undone.",
            deleteText("Work", draft(time("12:30"), null), BERLIN),
        )
        val repeated = time("02:30", "2027-10-31", Occurrence.SECOND)
        assertEquals(
            "Work, 01:00 – 02:30 standard time, is removed from the day. This cannot be undone.",
            deleteText("Work", draft(time("01:00", "2027-10-31"), repeated), BERLIN),
        )
    }

    @Test
    fun `effects show the times before and after`() {
        val work = Activity(1, "Work", "blue", "work")
        val nine = TimeRecord(1, 1, minute("2027-03-01T09:00"), null, BERLIN)
        val noon = minute("2027-03-01T12:00")
        val effects = listOf(
            RecordEffect(nine, listOf(nine.copy(end = noon), nine.copy(start = minute("2027-03-01T12:30")))),
            RecordEffect(nine.copy(end = noon), emptyList()),
            RecordEffect(nine.copy(activityId = 99), emptyList()),
        )
        assertEquals(
            listOf(
                EffectRow(work, "Now 09:00 – now", listOf("09:00 – 12:00", "12:30 – now")),
                EffectRow(work, "Now 09:00 – 12:00", listOf("Removed")),
            ),
            effectRows(EditPlan(null, nine, effects), listOf(work), BERLIN),
        )
    }

    @Test
    fun `only the archived activity of the record itself can be chosen`() {
        val work = Activity(1, "work", "blue", "work")
        val garden = Activity(2, "Garden", "olive", "garden", archived = true)
        val music = Activity(3, "Music", "cyan", "music", archived = true)
        val all = listOf(work, garden, music)
        assertEquals(listOf(garden, work), choosableActivities(all, opened = 2))
        assertEquals(listOf(work), choosableActivities(all, opened = null))
    }

    @Test
    fun `only numbers of the clock can be typed`() {
        val typed = listOf("", "0", "09", "23")
        assertEquals(typed, typed.map { typedNumber(it, 23) })
        for (text in listOf("24", "123", "a", "-1", "٣")) assertNull(typedNumber(text, 23), text)
        assertEquals(LocalTime.of(9, 5), typedTime("9", "05"))
        assertNull(typedTime("", "05"))
        assertNull(typedTime("9", ""))
    }
}
