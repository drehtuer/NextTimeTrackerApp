package de.drehtuer.nexttimetracker.importing

import androidx.compose.runtime.saveable.SaverScope
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.LONDON
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.TestTracker
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.TrackerStore
import de.drehtuer.nexttimetracker.domain.TrackerTransaction
import de.drehtuer.nexttimetracker.domain.minute
import de.drehtuer.nexttimetracker.ui.FakeDocuments
import de.drehtuer.nexttimetracker.ui.ScreenServices
import java.io.InputStream
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

private const val HEADER = "activity name,time started,time ended\n"
private const val WORK = "${HEADER}Work,2027-03-01 09:00:00,2027-03-01 12:00:00\n"

/** The states of the diagram in docs/architecture.adoc. A preview with nothing to add behaves differently. */
private enum class State { READING, PREVIEW, NOTHING_TO_ADD, IMPORTING, DONE, UNREADABLE, OTHER_KIND, NOT_WRITTEN }

/** An event with the condition on which its effect depends. */
private enum class Event {
    READ_FILE,
    READ_FILE_WITH_NOTHING_TO_ADD,
    READ_MISSING_FILE,
    READ_OTHER_KIND,
    CONFIRM,
    CONFIRM_AFTER_CHANGE,
    CONFIRM_AFTER_ALL_WAS_TRACKED,
    CONFIRM_AND_FAIL_TO_WRITE,
}

/** What the diagram draws. Every other combination changes nothing. */
private val DRAWN = mapOf(
    (State.READING to Event.READ_FILE) to State.PREVIEW,
    (State.READING to Event.READ_FILE_WITH_NOTHING_TO_ADD) to State.NOTHING_TO_ADD,
    (State.READING to Event.READ_MISSING_FILE) to State.UNREADABLE,
    (State.READING to Event.READ_OTHER_KIND) to State.OTHER_KIND,
    (State.PREVIEW to Event.CONFIRM) to State.DONE,
    (State.PREVIEW to Event.CONFIRM_AFTER_CHANGE) to State.PREVIEW,
    (State.PREVIEW to Event.CONFIRM_AFTER_ALL_WAS_TRACKED) to State.NOTHING_TO_ADD,
    (State.PREVIEW to Event.CONFIRM_AND_FAIL_TO_WRITE) to State.NOT_WRITTEN,
)

/** An app that is empty, but for the activity "Lunch", at 20:00. */
private class ImportTest {
    val tracker = TestTracker("20:00:00")
    val documents = FakeDocuments().apply {
        add("work", WORK)
        add("nothing", HEADER)
        add("photo", "\u0000\u0001")
    }

    /** Whether writing fails, after everything was written. */
    var fails = false
    var gate = CompletableDeferred(Unit)

    private val store = object : TrackerStore by tracker.store {
        override suspend fun <T> transaction(block: suspend TrackerTransaction.() -> T): T {
            gate.await()
            return tracker.store.transaction { block().also { check(!fails) { "no space left" } } }
        }
    }
    val services = ScreenServices(store, tracker.clock, documents, CoroutineScope(Dispatchers.Unconfined))

    suspend fun track(from: String, to: String) = tracker.store.transaction {
        val (start, end) = listOf(from, to).map { minute("${TestTracker.DATE}T$it") }
        insertRecord(TimeRecord(NOT_STORED, tracker.id("Lunch"), start, end, BERLIN))
    }

    suspend fun modelIn(state: State): ImportModel {
        tracker.addActivities("Lunch")
        val model = when (state) {
            State.READING -> ImportModel(services)
            State.PREVIEW -> ImportModel(services).apply { read("work") }
            State.NOTHING_TO_ADD -> ImportModel(services).apply { read("nothing") }
            State.IMPORTING -> ImportModel(services, ImportState.Importing)
            State.DONE -> ImportModel(services, ImportState.Done(3, 1))
            State.UNREADABLE -> ImportModel(services, ImportState.Failed(ImportFailure.UNREADABLE))
            State.OTHER_KIND -> ImportModel(services, ImportState.Failed(ImportFailure.OTHER_KIND))
            State.NOT_WRITTEN -> ImportModel(services, ImportState.Failed(ImportFailure.NOT_WRITTEN))
        }
        assertEquals(state, stateOf(model))
        return model
    }

    suspend fun send(event: Event, model: ImportModel) = when (event) {
        Event.READ_FILE -> model.read("work")

        Event.READ_FILE_WITH_NOTHING_TO_ADD -> model.read("nothing")

        Event.READ_MISSING_FILE -> model.read("gone")

        Event.READ_OTHER_KIND -> model.read("photo")

        Event.CONFIRM -> model.confirm()

        Event.CONFIRM_AFTER_CHANGE -> {
            track("10:00", "11:00")
            model.confirm()
        }

        Event.CONFIRM_AFTER_ALL_WAS_TRACKED -> {
            track("08:00", "13:00")
            tracker.addActivities("Work")
            model.confirm()
        }

        Event.CONFIRM_AND_FAIL_TO_WRITE -> {
            fails = true
            model.confirm()
        }
    }
}

private fun stateOf(model: ImportModel): State = when (val state = model.state) {
    ImportState.Reading -> State.READING

    is ImportState.Preview -> if (state.plan.isEmpty) State.NOTHING_TO_ADD else State.PREVIEW

    ImportState.Importing -> State.IMPORTING

    is ImportState.Done -> State.DONE

    is ImportState.Failed -> when (state.reason) {
        ImportFailure.UNREADABLE -> State.UNREADABLE
        ImportFailure.OTHER_KIND -> State.OTHER_KIND
        ImportFailure.NOT_WRITTEN -> State.NOT_WRITTEN
    }
}

class ImportModelTest {
    private val test = ImportTest()
    private val tracker = test.tracker

    @Test
    fun `every event in every state does what is drawn, and nothing if it is not drawn`() = runTest {
        for (state in State.entries) {
            for (event in Event.entries) {
                val test = ImportTest()
                val model = test.modelIn(state)
                val before = model.state

                test.send(event, model)

                val expected = DRAWN[state to event]
                if (expected == null) {
                    assertEquals(before, model.state, "$event in $state")
                } else {
                    assertEquals(expected, stateOf(model), "$event in $state")
                }
                val isImported = "Work 09:00-12:00" in test.tracker.stored
                assertEquals(expected == State.DONE, isImported, "$event in $state")
            }
        }
    }

    @Test
    fun `every state can be reached`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val model = test.modelIn(State.PREVIEW)
        test.gate = gate
        launch { model.confirm() }
        runCurrent()
        assertEquals(State.IMPORTING, stateOf(model))
        gate.complete(Unit)
        runCurrent()
        assertEquals(State.DONE, stateOf(model))

        val reached = mutableSetOf(State.READING)
        do {
            val isNew = reached.addAll(DRAWN.filterKeys { it.first in reached }.values)
        } while (isNew)
        assertEquals(State.entries - State.IMPORTING, reached.sorted())
    }

    @Test
    fun `the preview is planned from the file, and the result has its numbers`() = runTest {
        val model = test.modelIn(State.PREVIEW)
        val preview = assertIs<ImportState.Preview>(model.state)
        assertFalse(preview.hasChanged)
        assertEquals(listOf("Work"), preview.plan.newActivities.map { it.name })
        assertEquals(1, preview.plan.records.size)
        assertEquals(emptyList(), tracker.stored)

        model.confirm()
        assertEquals(ImportState.Done(records = 1, activities = 1), model.state)
        assertEquals(listOf("Work 09:00-12:00"), tracker.stored)
    }

    @Test
    fun `after a change it shows the new plan, which can be confirmed`() = runTest {
        val model = test.modelIn(State.PREVIEW)
        test.send(Event.CONFIRM_AFTER_CHANGE, model)
        val preview = assertIs<ImportState.Preview>(model.state)
        assertTrue(preview.hasChanged)
        assertEquals(2, preview.plan.records.size)
        assertEquals(listOf("Lunch 10:00-11:00"), tracker.stored)

        model.confirm()
        assertEquals(ImportState.Done(records = 2, activities = 1), model.state)
        assertEquals(listOf("Work 09:00-10:00", "Lunch 10:00-11:00", "Work 11:00-12:00"), tracker.stored)
    }

    @Test
    fun `confirming twice imports once`() = runTest {
        val model = test.modelIn(State.PREVIEW)
        test.gate = CompletableDeferred()
        repeat(2) { launch { model.confirm() } }
        runCurrent()
        test.gate.complete(Unit)
        runCurrent()
        assertEquals(ImportState.Done(records = 1, activities = 1), model.state)
        assertEquals(listOf("Work 09:00-12:00"), tracker.stored)
    }

    @Test
    fun `the time zone stays the one in which the file was read`() = runTest {
        val model = test.modelIn(State.PREVIEW)
        tracker.clock.travelTo(LONDON)
        model.confirm()
        assertEquals(listOf(BERLIN), tracker.store.records.map { it.zone })
        assertEquals(listOf("Work 09:00-12:00"), tracker.stored)
    }

    @Test
    fun `only a finished import survives the end of the process`() = runTest {
        for (state in State.entries) {
            val model = ImportTest().modelIn(state)
            with(ImportModel.saver(test.services)) {
                val saved = SaverScope { true }.save(model)
                if (state == State.DONE) {
                    assertEquals(model.state, assertNotNull(restore(assertNotNull(saved))).state)
                } else {
                    assertNull(saved, "$state")
                }
            }
        }
    }

    @Test
    fun `a text is read to its end, and its looks are matched`() {
        val rows = (1..1000).joinToString("") { "Gärtnern $it,2027-03-01 09:00:00,2027-03-01 12:00:00\n" }
        val data = assertNotNull(readImportData((HEADER + rows).byteInputStream(), BERLIN))
        assertEquals(1000, data.file.records.size)
        assertEquals("Gärtnern 1000", data.activities.last().name)
        assertEquals("blue", data.activities.last().colour)
    }

    @Test
    fun `other kinds of files are not imported`() {
        assertNull(readImportData("Shopping list: milk, bread".byteInputStream(), BERLIN))
        assertNull(readImportData("".byteInputStream(), BERLIN))
        assertNull(readImportData(endlessVideo(), BERLIN))
    }

    /** Reading this to its end would never finish. */
    private fun endlessVideo() = object : InputStream() {
        override fun read() = 0
    }
}
