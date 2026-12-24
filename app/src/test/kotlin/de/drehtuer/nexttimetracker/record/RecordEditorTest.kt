package de.drehtuer.nexttimetracker.record

import androidx.compose.runtime.saveable.SaverScope
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.EditProblem
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.RecordEditing
import de.drehtuer.nexttimetracker.domain.RecordTarget
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.Screen
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class RecordEditorTest {
    private val tracker = TestTracker("18:00:00")
    private val records = RecordEditing(tracker.store, tracker.clock)
    private val editor = RecordEditor(records)

    private fun time(time: String) = DraftTime(LocalDate.parse(TestTracker.DATE), LocalTime.parse(time))

    private suspend fun record(name: String, from: String, to: String?): Long = tracker.store.transaction {
        val (start, end) = listOf(from, to).map { time -> time?.let { minute("${TestTracker.DATE}T$it") } }
        insertRecord(TimeRecord(NOT_STORED, tracker.id(name), start!!, end, BERLIN))
    }

    private suspend fun open(target: RecordTarget = RecordTarget.New, editor: RecordEditor = this.editor) =
        editor.open(Screen.RecordForm(target), tracker.clock.changes.first())

    private fun enter(name: String?, from: String, to: String?) = editor.change(
        checkNotNull(editor.draft).copy(
            activityId = name?.let(tracker::id),
            start = time(from),
            end = to?.let(::time),
        ),
    )

    private fun restored(editor: RecordEditor = this.editor, change: (List<String>) -> List<String> = { it }) =
        with(RecordEditor.saver(records)) {
            checkNotNull(restore(change(checkNotNull(SaverScope { true }.save(editor)))))
        }

    /** "Work" from 09:00 to 17:00, and a new "Lunch" in it that waits for the answer. */
    private suspend fun askAboutLunch() {
        tracker.addActivities("Work", "Lunch")
        record("Work", "09:00", "17:00")
        open()
        enter("Lunch", "12:00", "12:30")
        assertEquals(NavigationEvent.AskForEffects, editor.save())
    }

    @Test
    fun `before it is opened it does nothing`() = runTest {
        assertNull(editor.save())
        assertNull(editor.confirm())
        assertNull(editor.askAgain())
        assertNull(editor.delete())
    }

    @Test
    fun `a new record is saved at once if it affects no other`() = runTest {
        tracker.addActivities("Sport")
        open()
        assertFalse(editor.isUnsaved)
        enter("Sport", "16:00", "17:00")
        assertTrue(editor.isUnsaved)
        assertEquals(NavigationEvent.Saved, editor.save())
        assertEquals(listOf("Sport 16:00-17:00"), tracker.stored)
    }

    @Test
    fun `it opens a record only once`() = runTest {
        tracker.addActivities("Work")
        val work = record("Work", "09:00", null)
        open(RecordTarget.Stored(work))
        assertEquals(RecordDraft(work, tracker.id("Work"), time("09:00"), null), editor.draft)
        enter("Work", "09:30", null)
        open(RecordTarget.Stored(work))
        assertEquals(time("09:30"), editor.draft?.start)
        assertEquals(time("09:00"), editor.initial?.start)
    }

    @Test
    fun `a pending start can be edited, and cannot be undone after that`() = runTest {
        tracker.addActivities("Work")
        tracker.select("Work", "18:00:00")
        open(RecordTarget.RunningOf(tracker.id("Work")))
        assertNull(tracker.store.pending)
        assertNotNull(editor.draft?.recordId)
    }

    @Test
    fun `problems stay until their field is changed`() = runTest {
        tracker.addActivities("Work")
        open()
        assertEquals(NavigationEvent.Rejected, editor.save())
        val all = setOf(EditProblem.ACTIVITY_MISSING, EditProblem.START_MISSING, EditProblem.END_MISSING)
        assertEquals(all, editor.problems)
        editor.change(editor.draft!!.copy(activityId = tracker.id("Work")))
        assertEquals(all - EditProblem.ACTIVITY_MISSING, editor.problems)
        editor.change(editor.draft!!.copy(start = time("09:00")))
        assertEquals(setOf(EditProblem.END_MISSING), editor.problems)
    }

    @Test
    fun `effects on other records are saved after they are confirmed`() = runTest {
        askAboutLunch()
        assertFalse(editor.planHasChanged)
        assertEquals(listOf("Work 09:00-17:00"), tracker.stored)
        assertEquals(NavigationEvent.Saved, editor.confirm())
        assertEquals(listOf("Work 09:00-12:00", "Lunch 12:00-12:30", "Work 12:30-17:00"), tracker.stored)
    }

    @Test
    fun `if the effects have changed, it asks again`() = runTest {
        askAboutLunch()
        tracker.store.transaction { updateRecord(tracker.store.records.first().copy(end = minute("2027-03-01T12:15"))) }
        assertEquals(NavigationEvent.AskForEffects, editor.confirm())
        assertTrue(editor.planHasChanged)
        assertEquals(listOf("Work 09:00-12:15"), tracker.stored)
        assertEquals(NavigationEvent.Saved, editor.confirm())
        assertEquals(listOf("Work 09:00-12:00", "Lunch 12:00-12:30"), tracker.stored)
    }

    @Test
    fun `if the effects have disappeared, it saves`() = runTest {
        askAboutLunch()
        tracker.store.transaction { deleteRecord(tracker.store.records.single().id) }
        assertEquals(NavigationEvent.Saved, editor.confirm())
        assertEquals(listOf("Lunch 12:00-12:30"), tracker.stored)
    }

    @Test
    fun `if it is not possible any more, it says why`() = runTest {
        askAboutLunch()
        tracker.at("12:10:00")
        assertEquals(NavigationEvent.Rejected, editor.confirm())
        assertEquals(setOf(EditProblem.END_IN_FUTURE), editor.problems)
    }

    @Test
    fun `a record that is gone cannot be opened or saved`() = runTest {
        tracker.addActivities("Work")
        open(RecordTarget.Stored(99))
        assertTrue(editor.isGone)
        assertFalse(editor.isUnsaved)

        val work = record("Work", "09:00", "10:00")
        val other = RecordEditor(records)
        open(RecordTarget.Stored(work), other)
        other.change(other.draft!!.copy(start = time("09:30")))
        records.delete(work)
        assertEquals(NavigationEvent.Rejected, other.save())
        assertTrue(other.isGone)
        assertFalse(other.isUnsaved)
    }

    @Test
    fun `a record is deleted, but not a new one`() = runTest {
        tracker.addActivities("Work")
        val work = record("Work", "09:00", null)
        open(RecordTarget.Stored(work))
        assertEquals(NavigationEvent.Deleted, editor.delete())
        assertEquals(emptyList(), tracker.stored)
        val new = RecordEditor(records)
        open(editor = new)
        assertNull(new.delete())
    }

    @Test
    fun `what was entered survives saving and restoring`() = runTest {
        tracker.addActivities("Work")
        open()
        editor.save()
        editor.change(editor.draft!!.copy(start = time("09:00")))
        val copy = restored()
        assertEquals(editor.initial, copy.initial)
        assertEquals(editor.draft, copy.draft)
        assertEquals(setOf(EditProblem.ACTIVITY_MISSING, EditProblem.END_MISSING), copy.problems)
        assertFalse(copy.isGone)

        val gone = RecordEditor(records)
        open(RecordTarget.Stored(99), gone)
        assertTrue(restored(gone).isGone)
    }

    @Test
    fun `without a known draft the record is opened again`() = runTest {
        assertNull(restored().draft)
        open()
        val copy = restored { listOf("unknown") + it.drop(1) }
        assertNull(copy.draft)
        open(editor = copy)
        assertNotNull(copy.draft)
    }

    @Test
    fun `a question that was open is asked again after restoring`() = runTest {
        askAboutLunch()
        assertNull(editor.askAgain())
        val copy = restored()
        assertNull(copy.plan)
        assertNull(copy.askAgain())
        assertEquals(editor.plan, copy.plan)
    }

    @Test
    fun `a question without effects is not asked again, and nothing is saved`() = runTest {
        askAboutLunch()
        tracker.store.transaction { deleteRecord(tracker.store.records.single().id) }
        assertEquals(NavigationEvent.Rejected, restored().askAgain())
        tracker.at("12:10:00")
        assertEquals(NavigationEvent.Rejected, restored().askAgain())
        assertEquals(emptyList(), tracker.stored)
    }
}
