package de.drehtuer.nexttimetracker.domain

import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/** The fake has to keep the promises of [TrackerStore], or tests that use it prove nothing. */
class FakeTrackerStoreTest {
    private val store = FakeTrackerStore()
    private val work = Activity(NOT_STORED, "Work", "blue", "case")
    private val nine = minute("2027-03-01T09:00")
    private val ten = minute("2027-03-01T10:00")

    @Test
    fun `reads see earlier writes of the transaction`() = runTest {
        store.transaction {
            val id = insertActivity(work)
            val record = insertRecord(TimeRecord(NOT_STORED, id, nine, null, BERLIN))
            assertEquals(listOf(record), runningRecords().map { it.id })
            assertEquals(false, hasFinishedRecords(id))
            updateRecord(record(record)!!.copy(end = ten))
            assertEquals(emptyList(), runningRecords())
            assertEquals(listOf(record), records(MinuteRange(nine, ten)).map { it.id })
            assertEquals(true, hasRecords(id))
            assertEquals(true, hasFinishedRecords(id))
            deleteRecord(record)
            assertNull(record(record))
            updateActivity(activities().single().copy(name = "Job"))
            assertEquals("Job", activities().single().name)
            deleteActivity(id)
        }

        assertEquals(emptyList(), store.activities)
    }

    @Test
    fun `many records are inserted under new IDs`() = runTest {
        store.transaction {
            val id = insertActivity(work)
            val record = TimeRecord(NOT_STORED, id, nine, ten, BERLIN)
            insertRecords(listOf(record, record))
            insertRecord(record)
        }

        assertEquals(3, store.records.map { it.id }.minus(NOT_STORED).distinct().size)
    }

    @Test
    fun `a transaction that fails changes nothing`() = runTest {
        assertFailsWith<IllegalStateException> {
            store.transaction {
                insertActivity(work)
                error("stop")
            }
        }

        assertEquals(emptyList(), store.activities)
    }

    @Test
    fun `names are unique and used activities cannot be deleted`() = runTest {
        val id = store.transaction { insertActivity(work) }
        store.transaction { insertRecord(TimeRecord(NOT_STORED, id, nine, null, BERLIN)) }

        assertFailsWith<IllegalStateException> { store.transaction { insertActivity(work.copy(name = " work")) } }
        assertFailsWith<IllegalStateException> { store.transaction { deleteActivity(id) } }
    }

    @Test
    fun `a snapshot has the records of its range and the running ones`() = runTest {
        val at = Instant.parse("2027-03-01T09:00:00Z")
        val pending = PendingSelection(1, SelectionAction.START, at, at.plusSeconds(5), BERLIN)
        store.transaction {
            val id = insertActivity(work)
            insertRecord(TimeRecord(NOT_STORED, id, nine, ten, BERLIN))
            insertRecord(TimeRecord(NOT_STORED, id, minute("2027-03-01T12:00"), null, BERLIN))
            setSettings(Settings(severalActivities = true))
            setPendingSelection(pending)
        }

        val later = MinuteRange(minute("2027-03-01T10:00"), minute("2027-03-01T11:00"))
        val snapshot = store.observe(later).first()

        assertEquals(listOf(null), snapshot.records.map { it.end })
        assertEquals(nine, snapshot.firstStart)
        assertEquals(store.settings, snapshot.settings)
        assertEquals(pending, store.pending)
        assertEquals(2, store.records.size)
        assertEquals(pending, store.transaction { pendingSelection() })
        assertEquals(Settings(severalActivities = true), store.transaction { settings() })
    }
}
