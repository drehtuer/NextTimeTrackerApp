package de.drehtuer.nexttimetracker.record

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.EditPlan
import de.drehtuer.nexttimetracker.domain.EditProblem
import de.drehtuer.nexttimetracker.domain.PlanResult
import de.drehtuer.nexttimetracker.domain.RecordEdit
import de.drehtuer.nexttimetracker.domain.RecordEditing
import de.drehtuer.nexttimetracker.domain.RecordTarget
import de.drehtuer.nexttimetracker.domain.SaveRecordResult
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.Screen

/**
 * What the user does in the form of a record, up to saving it. Its functions return where this leads to, or null if
 * the form just stays.
 */
class RecordEditor(private val records: RecordEditing) {
    /** The record as it was opened. Null until then. */
    var initial: RecordDraft? by mutableStateOf(null)
        private set
    var draft: RecordDraft? by mutableStateOf(null)
        private set
    var problems: Set<EditProblem> by mutableStateOf(emptySet())
        private set

    /** The record does not exist any more. */
    var isGone: Boolean by mutableStateOf(false)
        private set

    /** What the user is asked to confirm. */
    var plan: EditPlan? by mutableStateOf(null)
        private set

    /** The user has confirmed another plan before, but the records have changed since. */
    var planHasChanged: Boolean by mutableStateOf(false)
        private set

    val isUnsaved: Boolean get() = !isGone && draft != initial

    /** Does nothing if the form is open already, as after the end of the process. */
    suspend fun open(form: Screen.RecordForm, now: ClockReading) {
        if (draft != null || isGone) return
        val record = records.open(form.target)
        val opened = when {
            record != null -> draftOf(record, now.zone)
            form.target == RecordTarget.New -> newDraft(form.times, form.date, now)
            else -> null
        }
        initial = opened
        draft = opened
        isGone = opened == null
    }

    fun change(changed: RecordDraft) {
        problems = problems - draft?.solvedBy(changed).orEmpty()
        draft = changed
    }

    /**
     * Asks first if other records would change. Like the functions below, it takes what the form [shows]: the draft,
     * and the end of a record that was stopped in the meantime.
     */
    suspend fun save(shows: RecordDraft? = draft): NavigationEvent? =
        shows?.toEdit()?.let { goOn(it, records.plan(it), isConfirmed = false) }

    /** Saves what the user was asked. If saving would do something else by now, it asks again. */
    suspend fun confirm(shows: RecordDraft? = draft): NavigationEvent? =
        shows?.let { write(it.toEdit(), isConfirmed = true) }

    /** After the end of the process, the question is still open, but not what it was about. */
    suspend fun askAgain(shows: RecordDraft? = draft): NavigationEvent? {
        val result = shows?.takeIf { plan == null }?.let { records.plan(it.toEdit()) } ?: return null
        plan = (result as? PlanResult.Planned)?.plan?.takeIf { it.effects.isNotEmpty() }
        return NavigationEvent.Rejected.takeIf { plan == null }
    }

    suspend fun delete(): NavigationEvent? = initial?.recordId?.let {
        records.delete(it)
        NavigationEvent.Deleted
    }

    private suspend fun write(edit: RecordEdit, isConfirmed: Boolean): NavigationEvent? {
        val shown = plan ?: return null
        return when (val result = records.save(edit, shown)) {
            SaveRecordResult.Saved -> NavigationEvent.Saved
            is SaveRecordResult.NotSaved -> goOn(edit, result.result, isConfirmed)
        }
    }

    private suspend fun goOn(edit: RecordEdit, result: PlanResult, isConfirmed: Boolean): NavigationEvent? =
        when (result) {
            PlanResult.Missing -> {
                isGone = true
                NavigationEvent.Rejected
            }

            is PlanResult.Invalid -> {
                problems = result.problems
                NavigationEvent.Rejected
            }

            is PlanResult.Planned -> {
                plan = result.plan
                planHasChanged = isConfirmed
                if (result.plan.effects.isEmpty()) write(edit, isConfirmed) else NavigationEvent.AskForEffects
            }
        }

    companion object {
        fun saver(records: RecordEditing) = Saver<RecordEditor, List<String>>(
            save = { editor ->
                val drafts = listOfNotNull(editor.initial, editor.draft).map { it.toText() }
                drafts + editor.problems.joinToString(" ") { it.name } + editor.isGone.toString()
            },
            restore = { values -> RecordEditor(records).apply { restore(values) } },
        )
    }

    /** Without a draft, or with an unknown one, the record is opened again. */
    private fun restore(values: List<String>) {
        isGone = values.last().toBoolean()
        val drafts = values.dropLast(2).map(::draftOf)
        if (drafts.size != 2 || null in drafts) return
        initial = drafts[0]
        draft = drafts[1]
        problems = EditProblem.entries.filter { it.name in values[2].split(" ") }.toSet()
    }
}
