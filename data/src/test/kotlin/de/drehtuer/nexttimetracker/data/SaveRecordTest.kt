package de.drehtuer.nexttimetracker.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.nexttimetracker.data.db.TrackerDatabase
import de.drehtuer.nexttimetracker.domain.ALWAYS
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.EditPlan
import de.drehtuer.nexttimetracker.domain.EnteredTime
import de.drehtuer.nexttimetracker.domain.FakeClock
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.PlanResult
import de.drehtuer.nexttimetracker.domain.RecordEdit
import de.drehtuer.nexttimetracker.domain.RecordEditing
import de.drehtuer.nexttimetracker.domain.SaveRecordResult
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Saves an edit plan in the real database. The rules themselves are tested in `:domain`. */
@RunWith(RobolectricTestRunner::class)
class SaveRecordTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, TrackerDatabase::class.java).build()
    private val store = RoomTrackerStore(database)
    private val editing = RecordEditing(store, FakeClock("2027-03-01T20:00:00", BERLIN))

    private suspend fun add(name: String) =
        store.transaction { insertActivity(Activity(NOT_STORED, name, "blue", "star")) }

    private suspend fun recordWork(): TimeRecord {
        val record = TimeRecord(NOT_STORED, add("Work"), time("09:00"), time("17:00"), BERLIN)
        return record.copy(id = store.transaction { insertRecord(record) })
    }

    private fun time(time: String) = minute("2027-03-01T$time")

    private suspend fun lunchBreak() =
        RecordEdit(null, add("Lunch"), EnteredTime.of(time("12:00"), BERLIN), EnteredTime.of(time("12:30"), BERLIN))

    private suspend fun plan(edit: RecordEdit): EditPlan = assertIs<PlanResult.Planned>(editing.plan(edit)).plan

    private suspend fun records() = store.observe(ALWAYS).first().records

    private fun times(records: List<TimeRecord>) = records.sortedBy { it.start }.map { it.start to it.end }

    @After
    fun tearDown() = database.close()

    @Test
    fun `a plan is written in one transaction`() = runBlocking {
        val before = recordWork()
        val edit = lunchBreak()
        val seen = CopyOnWriteArrayList<List<TimeRecord>>()
        val collector = launch(Dispatchers.Default) { store.observe(ALWAYS).map { it.records }.toList(seen) }
        withTimeout(TIMEOUT_MS) { while (seen.isEmpty()) delay(1) }

        assertEquals(SaveRecordResult.Saved, editing.save(edit, plan(edit)))

        withTimeout(TIMEOUT_MS) { while (seen.last().size != 3) delay(1) }
        collector.cancel()
        assertEquals(
            listOf(time("09:00") to time("12:00"), time("12:00") to time("12:30"), time("12:30") to time("17:00")),
            times(seen.last()),
        )
        assertTrue(seen.all { it == listOf(before) || it == seen.last() }, "a part of the plan was visible: $seen")
    }

    @Test
    fun `a plan is refused if the records changed since it was shown`() = runBlocking {
        val work = recordWork()
        val edit = lunchBreak()
        val shown = plan(edit)
        val changed = work.copy(end = time("12:15"))
        store.transaction { updateRecord(changed) }

        val result = editing.save(edit, shown)

        assertEquals(SaveRecordResult.NotSaved(PlanResult.Planned(plan(edit))), result)
        assertEquals(listOf(changed), records())
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
