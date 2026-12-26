package de.drehtuer.nexttimetracker.navigation

import de.drehtuer.nexttimetracker.domain.DateRange
import de.drehtuer.nexttimetracker.domain.Minute
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.PeriodLength
import de.drehtuer.nexttimetracker.domain.RecordTarget
import java.time.LocalDate

val DATE: LocalDate = LocalDate.parse("2027-03-01")
val TIMES = MinuteRange(Minute(100), Minute(130))

/** Every kind of period. */
val PERIODS: List<PeriodChoice> = PeriodLength.entries.flatMap {
    listOf(PeriodChoice.Calendar(it), PeriodChoice.Calendar(it, DATE))
} + PeriodChoice.Range(DateRange(DATE, DATE.plusDays(9)))

/** Harder to save than a real one. */
const val ADDRESS = "content://files/My backup+1%20ä\n.txt"

/** Every event, with every kind of content. */
val EVENTS: List<NavigationEvent> = listOf(
    NavigationEvent.ChooseDate(null),
    NavigationEvent.ChooseDate(DATE),
    NavigationEvent.OpenRecord(RecordTarget.New),
    NavigationEvent.OpenRecord(RecordTarget.New, TIMES),
    NavigationEvent.OpenRecord(RecordTarget.New, date = DATE),
    NavigationEvent.OpenRecord(RecordTarget.Stored(5)),
    NavigationEvent.OpenRecord(RecordTarget.RunningOf(7)),
    NavigationEvent.OpenTrack,
    NavigationEvent.OpenActivities,
    NavigationEvent.OpenSettings,
    NavigationEvent.OpenImport(ADDRESS),
    NavigationEvent.OpenActivity(7),
    NavigationEvent.CreateActivity,
    NavigationEvent.Back(unsaved = false),
    NavigationEvent.Back(unsaved = true),
    NavigationEvent.AskForEffects,
    NavigationEvent.AskToDelete,
    NavigationEvent.Rejected,
    NavigationEvent.Saved,
    NavigationEvent.Deleted,
    NavigationEvent.Discard,
    NavigationEvent.OpenStatistics,
) + PERIODS.map(NavigationEvent::ChoosePeriod)

/** Every stack that can be reached from [start]. */
fun reachable(start: ScreenStack = START): Set<ScreenStack> {
    val found = mutableSetOf(start)
    val open = ArrayDeque(found)
    while (open.isNotEmpty()) {
        val stack = open.removeFirst()
        EVENTS.map(stack::after).filter { it.isNotEmpty() && found.add(it) }.forEach(open::add)
    }
    return found
}
