package de.drehtuer.nexttimetracker.domain

import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ApplySelectionTest {
    private val nine = minute("2027-03-01T09:00")
    private val noon = minute("2027-03-01T12:00")
    private val work = TimeRecord(1, WORK, nine, null, BERLIN)
    private val travel = TimeRecord(2, TRAVEL, minute("2027-03-01T10:00"), null, BERLIN)

    @Test
    fun `start - nothing is running`() {
        val changes = changesOf(select(WORK, SelectionAction.START, "09:00:40"), emptyList(), false)

        assertEquals(RecordChanges(insert = listOf(TimeRecord(NOT_STORED, WORK, nine, null, BERLIN))), changes)
    }

    @Test
    fun `stop - the record ends in the minute of the selection`() {
        val changes = changesOf(select(WORK, SelectionAction.STOP, "12:00:10"), listOf(work), false)

        assertEquals(RecordChanges(update = listOf(work.copy(end = noon))), changes)
    }

    @Test
    fun `switch - the other activity ends in the minute in which the new one starts`() {
        val changes = changesOf(select(LUNCH, SelectionAction.START, "12:00:10"), listOf(work), false)

        assertEquals(listOf(work.copy(end = noon)), changes.update)
        assertEquals(listOf(TimeRecord(NOT_STORED, LUNCH, noon, null, BERLIN)), changes.insert)
        assertEquals(emptyList(), changes.delete)
    }

    @Test
    fun `with several activities a start stops nothing, and a stop only its own activity`() {
        val start = changesOf(select(LUNCH, SelectionAction.START, "12:00:10"), listOf(work, travel), true)
        val stop = changesOf(select(TRAVEL, SelectionAction.STOP, "12:00:10"), listOf(work, travel), true)

        assertEquals(emptyList(), start.update + start.delete)
        assertEquals(1, start.insert.size)
        assertEquals(RecordChanges(update = listOf(travel.copy(end = noon))), stop)
    }

    @Test
    fun `an activity that is already running does not get a second record`() {
        val changes = changesOf(select(WORK, SelectionAction.START, "12:00:10"), listOf(work), true)

        assertEquals(RecordChanges(), changes)
    }

    @Test
    fun `stopping an activity that is not running changes nothing`() {
        assertEquals(RecordChanges(), changesOf(select(LUNCH, SelectionAction.STOP, "12:00:10"), listOf(work), false))
    }

    @Test
    fun `a record shorter than a minute is dropped`() {
        val sport = TimeRecord(3, SPORT, minute("2027-03-01T10:00"), null, BERLIN)

        val changes = changesOf(select(WORK, SelectionAction.START, "10:00:50"), listOf(sport), false)

        assertEquals(listOf(sport), changes.delete)
        assertEquals(emptyList(), changes.update)
        assertEquals(minute("2027-03-01T10:00"), changes.insert.single().start)
    }

    @Test
    fun `a record that would end before it starts is dropped`() {
        val changes = changesOf(select(WORK, SelectionAction.STOP, "08:50:00"), listOf(work), false)

        assertEquals(RecordChanges(delete = listOf(work)), changes)
    }

    @Test
    fun `writing the changes leads to the records that were shown`() = runTest {
        val store = FakeTrackerStore()
        val sport = store.transaction { insertRecord(TimeRecord(NOT_STORED, SPORT, noon, null, BERLIN)) }
        store.transaction { insertRecord(TimeRecord(NOT_STORED, WORK, nine, null, BERLIN)) }
        val selection = select(LUNCH, SelectionAction.START, "12:00:10")
        val shown = snapshot(store.records, selection).withPendingApplied().records

        store.transaction { write(changesOf(selection, runningRecords(), false)) }

        assertEquals(shown.map { it.copy(id = 0) }, store.records.map { it.copy(id = 0) })
        assertEquals(2, store.records.size)
        assertEquals(emptyList(), store.records.filter { it.id == sport })
    }

    @Test
    fun `without a pending selection the snapshot is shown as it is`() {
        val snapshot = snapshot(listOf(work), null)

        assertSame(snapshot, snapshot.withPendingApplied())
    }

    @Test
    fun `a pending start is shown as running, also when it is the first record ever`() {
        val shown = snapshot(emptyList(), select(WORK, SelectionAction.START, "09:00:40")).withPendingApplied()

        assertEquals(listOf(TimeRecord(NOT_STORED, WORK, nine, null, BERLIN)), shown.records)
        assertEquals(nine, shown.firstStart)
    }

    @Test
    fun `the first record keeps its start if it is outside of the range`() {
        val first = minute("2026-01-01T09:00")

        val shown = snapshot(listOf(work), select(WORK, SelectionAction.STOP, "12:00:00")).copy(firstStart = first)
            .withPendingApplied()

        assertEquals(first, shown.firstStart)
        assertEquals(listOf(work.copy(end = noon)), shown.records)
    }

    @Test
    fun `records that the selection does not concern are shown as they are`() {
        val sleep = TimeRecord(3, SPORT, minute("2027-03-01T01:00"), minute("2027-03-01T07:00"), BERLIN)
        val short = TimeRecord(4, TRAVEL, noon, null, BERLIN)

        val shown = snapshot(
            listOf(sleep, short),
            select(LUNCH, SelectionAction.START, "12:00:30"),
        ).withPendingApplied()

        assertEquals(listOf(sleep, TimeRecord(NOT_STORED, LUNCH, noon, null, BERLIN)), shown.records)
        assertEquals(sleep.start, shown.firstStart)
    }

    @Test
    fun `a first record that is dropped is no longer the first one`() {
        val shown = snapshot(listOf(work), select(WORK, SelectionAction.STOP, "09:00:30")).withPendingApplied()

        assertEquals(emptyList(), shown.records)
        assertEquals(null, shown.firstStart)
    }

    private fun select(activity: Long, action: SelectionAction, time: String): PendingSelection {
        val at = LocalDateTime.parse("2027-03-01T$time").atZone(BERLIN).toInstant()
        return PendingSelection(activity, action, at, at.plusSeconds(5), BERLIN)
    }

    private fun snapshot(records: List<TimeRecord>, pending: PendingSelection?) =
        Snapshot(emptyList(), records, records.minOfOrNull { it.start }, Settings(), pending)

    private companion object {
        const val WORK = 1L
        const val LUNCH = 2L
        const val SPORT = 3L
        const val TRAVEL = 4L
    }
}
