package de.drehtuer.nexttimetracker.data.db

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.nexttimetracker.domain.SelectionAction
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TrackerDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, TrackerDatabase::class.java).build()
    private val activities = database.activities()
    private val records = database.records()
    private val state = database.state()

    private val work = ActivityEntity(0, "Work", "work", "blue", "case", archived = false)

    private fun record(activity: Long, start: Long, end: Long?) = RecordEntity(0, activity, start, end, "Europe/Berlin")

    @After
    fun tearDown() = database.close()

    @Test
    fun `a duplicate name is rejected`() = runBlocking {
        activities.insert(work)

        assertFailsWith<SQLiteConstraintException> { activities.insert(work.copy(name = "WORK")) }
        assertEquals(listOf("Work"), activities.all().map { it.name })
    }

    @Test
    fun `renaming to a name that exists is rejected`() = runBlocking {
        activities.insert(work)
        val sport = activities.insert(work.copy(name = "Sport", nameKey = "sport"))

        assertFailsWith<SQLiteConstraintException> { activities.update(work.copy(id = sport)) }
        assertEquals(setOf("Work", "Sport"), activities.all().map { it.name }.toSet())
    }

    @Test
    fun `an activity with records cannot be deleted`() = runBlocking {
        val id = activities.insert(work)
        val record = records.insert(record(id, 10, 20))

        assertFailsWith<SQLiteConstraintException> { activities.delete(id) }
        assertEquals(1, activities.all().size)

        records.delete(record)
        activities.delete(id)
        assertEquals(emptyList(), activities.all())
    }

    @Test
    fun `an activity with a pending selection cannot be deleted`() = runBlocking {
        val id = activities.insert(work)
        state.save(PendingSelectionEntity(SINGLE_ROW_ID, id, SelectionAction.START, 1, 2, "Europe/Berlin"))

        assertFailsWith<SQLiteConstraintException> { activities.delete(id) }

        state.deletePendingSelection()
        activities.delete(id)
        assertNull(state.pendingSelection())
    }

    @Test
    fun `a record needs its activity`() = runBlocking {
        assertFailsWith<SQLiteConstraintException> { records.insert(record(99, 10, 20)) }
        assertNull(records.firstStart())
    }

    @Test
    fun `records are found by the time they touch`() = runBlocking {
        val id = activities.insert(work)
        val ended = records.insert(record(id, 10, 20))
        val running = records.insert(record(id, 30, null))

        suspend fun touching(from: Long, to: Long) = records.touching(from, to).map { it.id }

        assertEquals(listOf(ended), touching(19, 30))
        assertEquals(emptyList(), touching(20, 30))
        assertEquals(emptyList(), touching(0, 10))
        assertEquals(listOf(ended, running), touching(0, 31))
        assertEquals(listOf(running), touching(500, 600))
        assertEquals(listOf(running), records.running().map { it.id })
        assertEquals(10, records.firstStart())
        assertEquals(true, records.existsFor(id))
        assertEquals(false, records.existsFor(id + 1))
    }

    @Test
    fun `IDs are never used again, so the higher one is always the later one`() = runBlocking {
        val id = activities.insert(work)
        val first = records.insert(record(id, 10, 20))
        records.delete(first)

        assertTrue(records.insert(record(id, 10, 20)) > first)
        assertNull(records.find(first))
    }

    @Test
    fun `there is one row of settings and one pending selection`() = runBlocking {
        val id = activities.insert(work)
        assertNull(state.settings())

        state.save(SettingsEntity(severalActivities = false, undoSeconds = 5))
        state.save(SettingsEntity(severalActivities = true, undoSeconds = 0))
        val pending = PendingSelectionEntity(SINGLE_ROW_ID, id, SelectionAction.START, 1, 2, "Europe/Berlin")
        state.save(pending)
        state.save(pending.copy(action = SelectionAction.STOP))

        assertEquals(SettingsEntity(severalActivities = true, undoSeconds = 0), state.settings())
        assertEquals(pending.copy(action = SelectionAction.STOP), state.pendingSelection())
    }

    @Test
    fun `the database is a file that keeps its data`() = runBlocking {
        val first = TrackerDatabase.open(context)
        first.activities().insert(work)
        first.close()

        val second = TrackerDatabase.open(context)
        assertEquals(listOf("Work"), second.activities().all().map { it.name })
        second.close()
    }

    @Test
    fun `the schema of the current version is exported`() {
        val version = database.openHelper.readableDatabase.version

        assertTrue(File("schemas/${TrackerDatabase::class.java.name}/$version.json").exists())
    }
}
