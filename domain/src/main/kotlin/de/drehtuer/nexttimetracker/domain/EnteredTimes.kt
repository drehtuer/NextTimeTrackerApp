package de.drehtuer.nexttimetracker.domain

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Which one is meant if a local time occurs twice, because the clocks go back. */
enum class Occurrence { FIRST, SECOND }

/** A local date and time as the user entered it. [occurrence] only matters if the time occurs twice. */
data class EnteredTime(val dateTime: LocalDateTime, val occurrence: Occurrence? = null) {
    /** Whether the user has to choose an [occurrence]. */
    fun occursTwice(zone: ZoneId): Boolean = zone.rules.getValidOffsets(dateTime).size > 1

    /** The offset that says which minute is meant, or null if nothing says it. */
    fun offsetIn(zone: ZoneId): ZoneOffset? {
        val offsets = zone.rules.getValidOffsets(dateTime)
        return when (occurrence) {
            Occurrence.FIRST -> offsets.firstOrNull()
            Occurrence.SECOND -> offsets.lastOrNull()
            null -> offsets.singleOrNull()
        }
    }

    /**
     * [minutes] later, or earlier if negative. It counts the minutes that really pass when the clocks change, unless it
     * is not known yet which minute is meant.
     */
    fun moved(minutes: Long, zone: ZoneId): EnteredTime {
        val offset = offsetIn(zone) ?: return EnteredTime(dateTime.plusMinutes(minutes))
        return of(Minute(Minute.of(dateTime.toInstant(offset)).value + minutes), zone)
    }

    companion object {
        /** What the user would have to enter for [minute]. */
        fun of(minute: Minute, zone: ZoneId): EnteredTime {
            val time = minute.toInstant().atZone(zone)
            val offsets = zone.rules.getValidOffsets(time.toLocalDateTime())
            val occurrence = when {
                offsets.size < 2 -> null
                time.offset == offsets.first() -> Occurrence.FIRST
                else -> Occurrence.SECOND
            }
            return EnteredTime(time.toLocalDateTime(), occurrence)
        }
    }
}

/** Why what the user entered for a record cannot be saved. */
enum class EditProblem {
    START_MISSING,
    START_DOES_NOT_EXIST,
    START_OCCURS_TWICE,
    START_IN_FUTURE,
    END_DOES_NOT_EXIST,
    END_OCCURS_TWICE,
    END_IN_FUTURE,
    END_NOT_AFTER_START,

    /** Only a record that is running already can be saved without an end. */
    END_MISSING,

    /** None is chosen, or one that cannot be chosen. */
    ACTIVITY_MISSING,
}

sealed interface CheckedTimes {
    data class Valid(val start: Minute, val end: Minute?) : CheckedTimes

    data class Invalid(val problems: Set<EditProblem>) : CheckedTimes
}

/**
 * Checks what the user entered, in the time zone of [now]. Without an [end] the record keeps running, which is only
 * possible if it [isRunning] already.
 */
fun checkTimes(start: EnteredTime?, end: EnteredTime?, isRunning: Boolean, now: Moment): CheckedTimes {
    val from = start?.let { resolve(it, now) }
    val to = end?.let { resolve(it, now) }
    val problems = setOfNotNull(
        EditProblem.START_MISSING.takeIf { start == null },
        from?.problem?.of(Side.START),
        to?.problem?.of(Side.END),
        EditProblem.END_MISSING.takeIf { end == null && !isRunning },
        EditProblem.END_NOT_AFTER_START.takeIf { isNotAfter(to?.minute, from?.minute) },
    )
    return if (problems.isEmpty() && from?.minute != null) {
        CheckedTimes.Valid(from.minute, to?.minute)
    } else {
        CheckedTimes.Invalid(problems)
    }
}

private enum class Side { START, END }

private enum class SideProblem(private val start: EditProblem, private val end: EditProblem) {
    DOES_NOT_EXIST(EditProblem.START_DOES_NOT_EXIST, EditProblem.END_DOES_NOT_EXIST),
    OCCURS_TWICE(EditProblem.START_OCCURS_TWICE, EditProblem.END_OCCURS_TWICE),
    IN_FUTURE(EditProblem.START_IN_FUTURE, EditProblem.END_IN_FUTURE),
    ;

    fun of(side: Side) = if (side == Side.START) start else end
}

/** [minute] is null if the time does not say which minute is meant. */
private class Resolved(val minute: Minute?, val problem: SideProblem?)

private fun isNotAfter(end: Minute?, start: Minute?) = end != null && start != null && end <= start

private fun resolve(entered: EnteredTime, now: Moment): Resolved {
    val offsets = now.zone.rules.getValidOffsets(entered.dateTime)
    val offset = entered.offsetIn(now.zone)
        ?: return Resolved(null, if (offsets.isEmpty()) SideProblem.DOES_NOT_EXIST else SideProblem.OCCURS_TWICE)
    val minute = Minute.of(entered.dateTime.toInstant(offset))
    return Resolved(minute, SideProblem.IN_FUTURE.takeIf { minute > now.minute })
}
