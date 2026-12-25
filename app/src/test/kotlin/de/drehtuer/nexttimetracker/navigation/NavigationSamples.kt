package de.drehtuer.nexttimetracker.navigation

import de.drehtuer.nexttimetracker.domain.Minute
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.RecordTarget
import java.time.LocalDate

val DATE: LocalDate = LocalDate.parse("2027-03-01")
val TIMES = MinuteRange(Minute(100), Minute(130))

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
)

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
