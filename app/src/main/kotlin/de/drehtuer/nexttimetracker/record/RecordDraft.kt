package de.drehtuer.nexttimetracker.record

import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.DayCalculator
import de.drehtuer.nexttimetracker.domain.EditProblem
import de.drehtuer.nexttimetracker.domain.EnteredTime
import de.drehtuer.nexttimetracker.domain.Minute
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.Occurrence
import de.drehtuer.nexttimetracker.domain.RecordEdit
import de.drehtuer.nexttimetracker.domain.TimeRecord
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** A date, and the time once the user has chosen one. */
data class DraftTime(val date: LocalDate, val time: LocalTime? = null, val occurrence: Occurrence? = null) {
    val entered: EnteredTime? get() = time?.let { EnteredTime(date.atTime(it), occurrence) }

    fun with(date: LocalDate) = DraftTime(date, time)

    fun with(time: LocalTime) = DraftTime(date, time)

    /** Changes the date over midnight. Without a time there is nothing to move. */
    fun moved(minutes: Long, zone: ZoneId): DraftTime = entered?.moved(minutes, zone)?.let(::draftTime) ?: this

    companion object {
        fun of(minute: Minute, zone: ZoneId): DraftTime = draftTime(EnteredTime.of(minute, zone))
    }
}

private fun draftTime(entered: EnteredTime) =
    DraftTime(entered.dateTime.toLocalDate(), entered.dateTime.toLocalTime(), entered.occurrence)

/** What the form of a record contains. */
data class RecordDraft(
    /** Null for a new record. */
    val recordId: Long?,
    val activityId: Long?,
    val start: DraftTime,
    /** Null while the record keeps running. */
    val end: DraftTime?,
) {
    fun toEdit() = RecordEdit(recordId, activityId, start.entered, end?.entered)

    /** The problems that may be solved by changing this into [changed], so that their messages disappear. */
    fun solvedBy(changed: RecordDraft): Set<EditProblem> = buildSet {
        if (changed.activityId != activityId) add(EditProblem.ACTIVITY_MISSING)
        if (changed.start != start) addAll(START_PROBLEMS)
        if (changed.end != end) addAll(END_PROBLEMS)
        if (changed.start != start || changed.end != end) add(EditProblem.END_NOT_AFTER_START)
    }
}

val START_PROBLEMS = setOf(
    EditProblem.START_MISSING,
    EditProblem.START_DOES_NOT_EXIST,
    EditProblem.START_OCCURS_TWICE,
    EditProblem.START_IN_FUTURE,
)

val END_PROBLEMS = setOf(
    EditProblem.END_MISSING,
    EditProblem.END_DOES_NOT_EXIST,
    EditProblem.END_OCCURS_TWICE,
    EditProblem.END_IN_FUTURE,
    EditProblem.END_NOT_AFTER_START,
)

fun draftOf(record: TimeRecord, zone: ZoneId) = RecordDraft(
    record.id,
    record.activityId,
    DraftTime.of(record.start, zone),
    record.end?.let { DraftTime.of(it, zone) },
)

/**
 * With the end of [record], which is this one as it is now, if it was stopped while the form was open. An end that the
 * user has set stays. The result is only for showing and saving: what the user entered must not contain this end, so
 * that it disappears again if the stop is undone.
 */
fun RecordDraft.following(record: TimeRecord?, zone: ZoneId): RecordDraft {
    val stopped = record?.takeIf { end == null && it.id == recordId }?.end ?: return this
    return copy(end = DraftTime.of(stopped, zone))
}

/** The days in which a record with this [start] is found, also if the time zone has changed since it was opened. */
fun daysAround(start: DraftTime, zone: ZoneId) = MinuteRange(
    DayCalculator.rangeOf(start.date.minusDays(1), zone).start,
    DayCalculator.rangeOf(start.date.plusDays(1), zone).end,
)

/** For a new record with known [times], or on [date], which is today if it is null. */
fun newDraft(times: MinuteRange?, date: LocalDate?, now: ClockReading): RecordDraft {
    val free = DraftTime(date ?: now.minute.toInstant().atZone(now.zone).toLocalDate())
    return RecordDraft(
        recordId = null,
        activityId = null,
        start = times?.let { DraftTime.of(it.start, now.zone) } ?: free,
        end = times?.let { DraftTime.of(it.end, now.zone) } ?: free,
    )
}

private const val NOTHING = "-"
private const val VALUES_OF_TIME = 3

/** For the saved state of the activity. */
fun RecordDraft.toText(): String = (listOf(recordId, activityId) + start.values() + end?.values().orEmpty())
    .joinToString(" ") { it?.toString() ?: NOTHING }

private fun DraftTime.values(): List<Any?> = listOf(date, time, occurrence)

/** The draft that [text] was written from, or null if another version of the app wrote something unknown. */
fun draftOf(text: String): RecordDraft? = runCatching {
    val values = text.split(" ").map { value -> value.takeIf { it != NOTHING } }
    val times = values.drop(2).chunked(VALUES_OF_TIME) { (date, time, occurrence) ->
        DraftTime(
            LocalDate.parse(date),
            time?.let(LocalTime::parse),
            occurrence?.let(Occurrence::valueOf),
        )
    }
    RecordDraft(values[0]?.toLong(), values[1]?.toLong(), times[0], times.getOrNull(1))
}.getOrNull()
