package de.drehtuer.nexttimetracker.domain

import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

/** The scenarios of the `record-editing` spec about times. */
class EnteredTimesTest {
    private fun entered(time: String, occurrence: Occurrence? = null) =
        EnteredTime(LocalDateTime.parse(time), occurrence)

    private fun now(time: String, zone: ZoneId = BERLIN) =
        Moment(LocalDateTime.parse(time).atZone(zone).toInstant(), zone)

    private fun check(
        start: EnteredTime?,
        end: EnteredTime?,
        isRunning: Boolean = false,
        now: Moment = now("2027-12-01T00:00:00"),
    ) = checkTimes(start, end, isRunning, now)

    private fun invalid(vararg problems: EditProblem) = CheckedTimes.Invalid(problems.toSet())

    private fun assertMinutes(expected: Long, checked: CheckedTimes) {
        val valid = assertIs<CheckedTimes.Valid>(checked)
        assertEquals(expected, valid.end!! - valid.start)
    }

    @Test
    fun `End before start`() {
        val start = entered("2027-03-01T12:00")

        assertEquals(invalid(EditProblem.END_NOT_AFTER_START), check(start, entered("2027-03-01T11:30")))
        assertEquals(invalid(EditProblem.END_NOT_AFTER_START), check(start, start))
        assertMinutes(1, check(start, entered("2027-03-01T12:01")))
    }

    @Test
    fun `Future end`() {
        val now = now("2027-03-01T15:00:30")
        val start = entered("2027-03-01T12:00")

        assertEquals(invalid(EditProblem.END_IN_FUTURE), check(start, entered("2027-03-01T16:00"), now = now))
        assertEquals(invalid(EditProblem.END_IN_FUTURE), check(start, entered("2027-03-01T15:01"), now = now))
        assertMinutes(180, check(start, entered("2027-03-01T15:00"), now = now))
    }

    @Test
    fun `a start in the future is reported, also for a running record`() {
        val now = now("2027-03-01T15:00:00")
        val start = entered("2027-03-01T15:01")

        assertEquals(invalid(EditProblem.START_IN_FUTURE), check(start, null, isRunning = true, now = now))
        assertEquals(
            invalid(EditProblem.START_IN_FUTURE, EditProblem.END_NOT_AFTER_START),
            check(start, entered("2027-03-01T14:00"), now = now),
        )
    }

    @Test
    fun `Record over midnight`() {
        assertMinutes(480, check(entered("2027-03-01T23:00"), entered("2027-03-02T07:00")))
    }

    @Test
    fun `Time occurs twice`() {
        val time = "2027-10-31T02:30"
        val start = entered("2027-10-31T01:30")

        assertTrue(entered(time).occursTwice(BERLIN))
        assertEquals(invalid(EditProblem.END_OCCURS_TWICE), check(start, entered(time)))
        assertMinutes(60, check(start, entered(time, Occurrence.FIRST)))
        assertMinutes(120, check(start, entered(time, Occurrence.SECOND)))
        assertEquals(invalid(EditProblem.START_OCCURS_TWICE), check(entered(time), entered("2027-10-31T04:00")))
        assertMinutes(60, check(entered(time, Occurrence.FIRST), entered(time, Occurrence.SECOND)))
    }

    @Test
    fun `Time does not exist`() {
        val skipped = entered("2027-03-28T02:30")

        assertFalse(skipped.occursTwice(BERLIN))
        assertEquals(invalid(EditProblem.START_DOES_NOT_EXIST), check(skipped, entered("2027-03-28T04:00")))
        assertEquals(invalid(EditProblem.END_DOES_NOT_EXIST), check(entered("2027-03-28T01:00"), skipped))
        assertEquals(
            invalid(EditProblem.START_DOES_NOT_EXIST, EditProblem.END_DOES_NOT_EXIST),
            check(skipped, skipped),
        )
    }

    @Test
    fun `a choice for a time that occurs once is ignored`() {
        val start = entered("2027-03-01T09:00", Occurrence.SECOND)

        assertFalse(start.occursTwice(BERLIN))
        assertMinutes(60, check(start, entered("2027-03-01T10:00", Occurrence.FIRST)))
    }

    @Test
    fun `only a running record can be without an end`() {
        val start = entered("2027-03-01T09:00")

        assertEquals(CheckedTimes.Valid(minute("2027-03-01T09:00"), null), check(start, null, isRunning = true))
        assertEquals(invalid(EditProblem.END_MISSING), check(start, null, isRunning = false))
    }

    @Test
    fun `times are taken in the current time zone`() {
        val now = now("2027-12-01T00:00:00", LONDON)

        val checked = check(entered("2027-03-01T09:00"), entered("2027-03-01T10:00"), now = now)

        assertEquals(CheckedTimes.Valid(minute("2027-03-01T10:00"), minute("2027-03-01T11:00")), checked)
    }

    @Test
    fun `a stored time is entered as itself, also in the repeated hour`() {
        val first = minute("2027-10-31T02:30")
        val second = Minute(first.value + 60)

        assertEquals(entered("2027-03-01T09:00"), EnteredTime.of(minute("2027-03-01T09:00"), BERLIN))
        assertEquals(entered("2027-10-31T02:30", Occurrence.FIRST), EnteredTime.of(first, BERLIN))
        assertEquals(entered("2027-10-31T02:30", Occurrence.SECOND), EnteredTime.of(second, BERLIN))
        assertEquals(
            CheckedTimes.Valid(first, second),
            check(EnteredTime.of(first, BERLIN), EnteredTime.of(second, BERLIN)),
        )
    }

    @Test
    fun `a missing start is reported with the other problems`() {
        assertEquals(invalid(EditProblem.START_MISSING), check(null, entered("2027-03-01T12:00")))
        assertEquals(invalid(EditProblem.START_MISSING, EditProblem.END_MISSING), check(null, null))
        assertEquals(
            invalid(EditProblem.START_MISSING, EditProblem.END_DOES_NOT_EXIST),
            check(null, entered("2027-03-28T02:30")),
        )
    }

    @Test
    fun `an entered time can be moved over midnight`() {
        assertEquals(entered("2027-02-28T23:50"), entered("2027-03-01T00:05").moved(-15, BERLIN))
        assertEquals(entered("2027-03-01T00:05"), entered("2027-02-28T23:50").moved(15, BERLIN))
    }

    @Test
    fun `moving a time counts the minutes that pass when the clocks change`() {
        assertEquals(entered("2027-03-28T03:05"), entered("2027-03-28T01:50").moved(15, BERLIN))
        assertEquals(entered("2027-10-31T02:05", Occurrence.FIRST), entered("2027-10-31T01:50").moved(15, BERLIN))
        assertEquals(
            entered("2027-10-31T02:05", Occurrence.SECOND),
            entered("2027-10-31T02:50", Occurrence.FIRST).moved(15, BERLIN),
        )
        assertEquals(entered("2027-10-31T03:05"), entered("2027-10-31T02:50", Occurrence.SECOND).moved(15, BERLIN))
    }

    @Test
    fun `a time that does not say which minute is meant moves on the clock`() {
        assertEquals(entered("2027-03-28T02:15"), entered("2027-03-28T02:30").moved(-15, BERLIN))
        assertEquals(entered("2027-10-31T02:45"), entered("2027-10-31T02:30").moved(15, BERLIN))
    }
}
