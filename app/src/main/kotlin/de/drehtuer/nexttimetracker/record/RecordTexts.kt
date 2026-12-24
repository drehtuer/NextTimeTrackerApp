package de.drehtuer.nexttimetracker.record

import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.CheckedTimes
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.EditPlan
import de.drehtuer.nexttimetracker.domain.EditProblem
import de.drehtuer.nexttimetracker.domain.Moment
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.checkTimes
import de.drehtuer.nexttimetracker.domain.durationText
import de.drehtuer.nexttimetracker.domain.inListOrder
import de.drehtuer.nexttimetracker.domain.timeText
import java.time.LocalTime
import java.time.ZoneId

/**
 * Null if [time] exists after all, as in another time zone. Only the message for a time that does not exist needs it.
 */
fun problemText(problem: EditProblem, time: DraftTime, zone: ZoneId): String? = when (problem) {
    EditProblem.ACTIVITY_MISSING -> "Choose an activity."
    EditProblem.START_MISSING -> "Choose a start time."
    EditProblem.END_MISSING -> "Choose an end time."
    EditProblem.START_IN_FUTURE -> "The start is in the future."
    EditProblem.END_IN_FUTURE -> "The end is in the future."
    EditProblem.END_NOT_AFTER_START -> "The end has to be after the start."
    EditProblem.START_OCCURS_TWICE, EditProblem.END_OCCURS_TWICE -> "Choose which ${time.time} you mean."
    EditProblem.START_DOES_NOT_EXIST, EditProblem.END_DOES_NOT_EXIST -> skippedText(time, zone)
}

private fun skippedText(time: DraftTime, zone: ZoneId): String? {
    val change = time.entered?.let { zone.rules.getTransition(it.dateTime) } ?: return null
    val (from, to) = listOf(change.dateTimeBefore, change.dateTimeAfter).map { it.toLocalTime() }
    return "${time.time} does not exist on this day. The clocks go from $from to $to."
}

/** How long the record lasts, or null while its times are not valid. */
fun draftDurationText(draft: RecordDraft, now: ClockReading): String? {
    val isRunning = draft.recordId != null && draft.end == null
    val moment = Moment(now.minute.toInstant(), now.zone)
    val times = checkTimes(draft.start.entered, draft.end?.entered, isRunning, moment)
    return (times as? CheckedTimes.Valid)?.let { (start, end) ->
        durationText((end ?: now.minute) - start) + if (end == null) " so far" else ""
    }
}

/** Asks before the record that was opened as [draft] is deleted. */
fun deleteText(name: String, draft: RecordDraft, zone: ZoneId): String {
    val (start, end) = listOf(draft.start, draft.end).map { time -> time?.entered?.let { timeText(it, zone) } }
    return if (end == null) {
        "$name has been running since $start. Deleting the record also stops it. This cannot be undone."
    } else {
        "$name, $start – $end, is removed from the day. This cannot be undone."
    }
}

/** What saving does to another record: its times now, and those of each part that remains. */
data class EffectRow(val activity: Activity, val now: String, val after: List<String>)

fun effectRows(plan: EditPlan, activities: List<Activity>, zone: ZoneId): List<EffectRow> =
    plan.effects.mapNotNull { effect ->
        activities.find { it.id == effect.before.activityId }?.let { activity ->
            val after = effect.after.map { timesText(it, zone) }.ifEmpty { listOf("Removed") }
            EffectRow(activity, "Now ${timesText(effect.before, zone)}", after)
        }
    }

private fun timesText(record: TimeRecord, zone: ZoneId) =
    "${timeText(record.start, zone)} – ${record.end?.let { timeText(it, zone) } ?: "now"}"

/** What a record can be changed to. The activity it [opened] with can be kept, even if it is archived. */
fun choosableActivities(activities: List<Activity>, opened: Long?): List<Activity> =
    activities.filter { !it.archived || it.id == opened }.inListOrder()

/** What the user typed into a field for hours or minutes, or null if it cannot become a number up to [max]. */
fun typedNumber(text: String, max: Int): String? =
    text.takeIf { typed -> typed.length <= 2 && typed.all { it in '0'..'9' } && (typed.toIntOrNull() ?: 0) <= max }

/** Null until both fields are filled. */
fun typedTime(hour: String, minute: String): LocalTime? {
    return LocalTime.of(hour.toIntOrNull() ?: return null, minute.toIntOrNull() ?: return null)
}
