package de.drehtuer.nexttimetracker.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.nexttimetracker.data.db.SettingsEntity
import de.drehtuer.nexttimetracker.data.db.TrackerDatabase
import de.drehtuer.nexttimetracker.domain.ALWAYS
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.FakeClock
import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.PendingSelection
import de.drehtuer.nexttimetracker.domain.SelectionAction
import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.domain.Snapshot
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.Tracking
import de.drehtuer.nexttimetracker.domain.UndoTime
import de.drehtuer.nexttimetracker.domain.minute
import de.drehtuer.nexttimetracker.domain.withPendingApplied
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoomTrackerStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, TrackerDatabase::class.java).build()
    private val store = RoomTrackerStore(database)

    private val nine = minute("2027-03-01T09:00")
    private val ten = minute("2027-03-01T10:00")
    private val work = Activity(NOT_STORED, "Work", "blue", "case")

    private suspend fun snapshot(range: MinuteRange = ALWAYS): Snapshot = store.observe(range).first()

    @After
    fun tearDown() = database.close()

    @Test
    fun `an empty store has the default settings`() = runBlocking {
        assertEquals(Snapshot(emptyList(), emptyList(), null, Settings(), null), snapshot())
    }

    @Test
    fun `a running record is not a finished one`() = runBlocking {
        store.transaction {
            val id = insertActivity(work)
            insertRecord(TimeRecord(NOT_STORED, id, nine, null, BERLIN))
            assertTrue(hasRecords(id))
            assertFalse(hasFinishedRecords(id))
        }
    }

    @Test
    fun `everything comes back as it was written`() = runBlocking {
        val at = Instant.parse("2027-03-01T10:00:00.123Z")
        val settings = Settings(severalActivities = true, undoTime = UndoTime.TEN_SECONDS)
        val written = store.transaction {
            val activity = work.copy(id = insertActivity(work.copy(name = "Wörk")), name = "Work", archived = true)
            updateActivity(activity)
            val record = TimeRecord(NOT_STORED, activity.id, nine, null, BERLIN)
            val running = record.copy(id = insertRecord(record))
            val ended = record.copy(id = insertRecord(record), end = ten)
            updateRecord(ended)
            deleteRecord(insertRecord(record))
            val pending = PendingSelection(activity.id, SelectionAction.STOP, at, at.plusSeconds(10), BERLIN)
            setPendingSelection(pending)
            setSettings(settings)

            assertEquals(ended, record(ended.id))
            assertTrue(hasRecords(activity.id))
            assertTrue(hasFinishedRecords(activity.id))
            assertEquals(listOf(running), runningRecords())
            assertEquals(settings, settings())
            assertEquals(pending, pendingSelection())
            Snapshot(listOf(activity), listOf(running, ended), nine, settings, pending)
        }

        assertEquals(written, snapshot())

        store.transaction { setPendingSelection(null) }
        assertNull(snapshot().pending)
    }

    @Test
    fun `an unused activity can be deleted`() = runBlocking {
        val id = store.transaction { insertActivity(work) }
        store.transaction { deleteActivity(id) }

        assertEquals(emptyList(), snapshot().activities)
    }

    @Test
    fun `a snapshot has the records of its range, the running ones and the first start`() = runBlocking {
        store.transaction {
            val id = insertActivity(work)
            insertRecord(TimeRecord(NOT_STORED, id, nine, ten, BERLIN))
            insertRecord(TimeRecord(NOT_STORED, id, minute("2027-03-05T09:00"), null, BERLIN))
        }

        val between = snapshot(MinuteRange(ten, minute("2027-03-02T00:00")))

        assertEquals(listOf(null), between.records.map { it.end })
        assertEquals(nine, between.firstStart)
        assertEquals(2, snapshot(MinuteRange(nine, ten)).records.size)
    }

    @Test
    fun `an undo time that is not offered becomes the default`() = runBlocking {
        database.state().save(SettingsEntity(severalActivities = true, undoSeconds = 42))

        assertEquals(Settings(severalActivities = true), snapshot().settings)
    }

    @Test
    fun `a failure in the middle of a transaction changes nothing`() = runBlocking {
        val id = store.transaction { insertActivity(work) }
        val before = snapshot()

        assertFailsWith<IllegalStateException> {
            store.transaction {
                insertRecord(TimeRecord(NOT_STORED, id, nine, null, BERLIN))
                setSettings(Settings(severalActivities = true))
                error("stop")
            }
        }
        assertFailsWith<SQLiteConstraintException> {
            store.transaction {
                insertRecord(TimeRecord(NOT_STORED, id, nine, null, BERLIN))
                insertActivity(work)
            }
        }

        assertEquals(before, snapshot())
    }

    @Test
    fun `many records are inserted under new IDs`() = runBlocking {
        val id = store.transaction { insertActivity(work) }
        val record = TimeRecord(NOT_STORED, id, nine, ten, BERLIN)

        store.transaction { insertRecords(listOf(record, record.copy(start = ten, end = null))) }

        val stored = snapshot().records.sortedBy { it.start }
        assertEquals(listOf(nine to ten, ten to null), stored.map { it.start to it.end })
        assertEquals(2, stored.map { it.id }.minus(NOT_STORED).distinct().size)
    }

    @Test
    fun `a failure in the middle of many records writes none of them`() = runBlocking {
        val id = store.transaction { insertActivity(work) }
        val record = TimeRecord(NOT_STORED, id, nine, ten, BERLIN)
        val withoutActivity = record.copy(activityId = 999)

        assertFailsWith<SQLiteConstraintException> {
            store.transaction {
                insertActivity(work.copy(name = "Lunch"))
                insertRecords(listOf(record, withoutActivity, record))
            }
        }

        assertEquals(emptyList(), snapshot().records)
        assertEquals(listOf("Work"), snapshot().activities.map { it.name })
    }

    @Test
    fun `transactions run one after the other`() = runBlocking {
        val id = store.transaction { insertActivity(work.copy(name = "0")) }

        // Each one writes what it has read, so one that ran in between would be lost.
        List(CONCURRENT) {
            launch(Dispatchers.Default) {
                store.transaction {
                    val activity = activities().single()
                    updateActivity(activity.copy(name = (activity.name.toInt() + 1).toString()))
                }
            }
        }.joinAll()

        assertEquals("$CONCURRENT", snapshot().activities.single { it.id == id }.name)
    }

    /** Commits many selections while another thread collects, and looks at every snapshot it gets. */
    @Test
    fun `no snapshot during a commit lacks the selection or contains it twice`() = runBlocking {
        val clock = FakeClock("2027-03-01T00:00:00", BERLIN)
        val tracking = Tracking(store, clock)
        val ids = store.transaction { listOf("Work", "Lunch").map { insertActivity(work.copy(name = it)) } }
        tracking.select(ids[0])
        val snapshots = CopyOnWriteArrayList<Snapshot>()
        val collector = launch(Dispatchers.Default) { store.observe(ALWAYS).toList(snapshots) }
        withTimeout(TIMEOUT_MS) { while (snapshots.isEmpty()) delay(1) }

        // From here on, exactly one activity is running at any time.
        repeat(COMMITS) { round ->
            clock.advance(Duration.ofMinutes(2))
            tracking.commitExpired()
            tracking.select(ids[(round + 1) % 2])
        }
        val last = snapshot()
        withTimeout(TIMEOUT_MS) { while (snapshots.last() != last) delay(1) }
        collector.cancel()

        assertTrue(snapshots.size > 2, "only ${snapshots.size} snapshots")
        for (snapshot in snapshots) {
            assertEquals(1, snapshot.withPendingApplied().records.count { it.running }, "$snapshot")
        }
    }

    @Test
    fun `the app's store is a file that keeps its data`() = runBlocking {
        val id = openTrackerStore(context).transaction { insertActivity(work) }

        assertEquals(listOf(work.copy(id = id)), openTrackerStore(context).observe(ALWAYS).first().activities)
    }

    private companion object {
        const val CONCURRENT = 20
        const val COMMITS = 100
        const val TIMEOUT_MS = 10_000L
    }
}
