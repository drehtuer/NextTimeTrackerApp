package de.drehtuer.nexttimetracker.record

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.EditProblem
import de.drehtuer.nexttimetracker.domain.RecordTarget
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.RecordFormState
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.theme.tabular
import de.drehtuer.nexttimetracker.ui.Actions
import de.drehtuer.nexttimetracker.ui.EmptyScreen
import de.drehtuer.nexttimetracker.ui.FilledAction
import de.drehtuer.nexttimetracker.ui.Question
import de.drehtuer.nexttimetracker.ui.ScreenFrame
import de.drehtuer.nexttimetracker.ui.ScreenServices
import de.drehtuer.nexttimetracker.ui.Shown
import de.drehtuer.nexttimetracker.ui.SideOrBelow
import de.drehtuer.nexttimetracker.ui.SpreadOrStack
import de.drehtuer.nexttimetracker.ui.TextAction
import de.drehtuer.nexttimetracker.ui.TitleBar
import de.drehtuer.nexttimetracker.ui.rememberActions

/** Adds, changes or deletes a record. What was entered survives the end of the process. */
@Composable
fun RecordFormScreen(services: ScreenServices, screen: Screen.RecordForm, send: (NavigationEvent) -> Unit) {
    val editor = rememberSaveable(saver = RecordEditor.saver(services.records)) { RecordEditor(services.records) }
    val start = editor.initial?.start
    val current by remember(services, start) {
        // A record that is stopped while the form is open is no longer in every snapshot.
        if (start == null) services.observe() else services.observe { daysAround(start, it.zone) }
    }.collectAsStateWithLifecycle(null)
    val shown = current ?: return
    val actions = rememberActions(services, send)
    LaunchedEffect(editor) { services.await { editor.open(screen, shown.now) } }

    val title = if (screen.target == RecordTarget.New) "New record" else "Edit record"
    val back = { send(NavigationEvent.Back(unsaved = editor.isUnsaved)) }
    val draft = editor.draft
    if (editor.isGone) {
        ScreenFrame(topBar = { TitleBar(title, back) }) {
            EmptyScreen(R.drawable.ic_delete, "This record is gone", "It was deleted or replaced in the meantime.") {
                FilledAction("Back to the day", back)
            }
        }
    } else if (draft != null) {
        val record = shown.snapshot.records.find { it.id == draft.recordId }
        val form = draft.following(record, shown.now.zone)
        ScreenFrame(
            topBar = { TitleBar(title, back) },
            bottomBar = { FormActions(editor, actions, form, send) },
        ) { FormFields(editor, draft, form, shown) }
        when (screen.state) {
            RecordFormState.EDITING -> Unit

            RecordFormState.CONFIRM_DISCARD -> DiscardQuestion(send)

            RecordFormState.CONFIRM_DELETE -> editor.initial?.let { opened ->
                DeleteQuestion(opened.following(record, shown.now.zone), shown, send) {
                    actions.carryOut(editor::delete)
                }
            }

            RecordFormState.CONFIRM_EFFECTS -> AskAboutEffects(editor, actions, form, shown, send)
        }
    }
}

@Composable
private fun FormActions(editor: RecordEditor, actions: Actions, form: RecordDraft, send: (NavigationEvent) -> Unit) {
    SpreadOrStack(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        gapBelow = 4.dp,
        mainIsLast = true,
    ) {
        if (form.recordId != null) {
            TextAction(
                "Delete",
                { send(NavigationEvent.AskToDelete) },
                icon = R.drawable.ic_delete,
                colour = MaterialTheme.colorScheme.error,
            )
        }
        FilledAction("Save", { actions.carryOut { editor.save(form) } })
    }
}

/** Shows [form], but changes [draft], so that only an end that the user has changed becomes part of it. */
@Composable
private fun FormFields(editor: RecordEditor, draft: RecordDraft, form: RecordDraft, shown: Shown) {
    var choosesActivity by rememberSaveable { mutableStateOf(false) }
    val zone = shown.now.zone

    /** The messages for one of the fields. */
    fun messages(of: Set<EditProblem>, time: DraftTime) =
        editor.problems.filter { it in of }.mapNotNull { problemText(it, time, zone) }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        ActivityField(
            shown.snapshot.activities.find { it.id == draft.activityId },
            messages(setOf(EditProblem.ACTIVITY_MISSING), draft.start),
            onClick = { choosesActivity = true },
        )
        TimeFields("Start", draft.start, messages(START_PROBLEMS, draft.start), shown.now) {
            editor.change(draft.copy(start = it))
        }
        if (form.end == null) {
            StillRunning(onSetEnd = { editor.change(draft.copy(end = DraftTime.of(shown.now.minute, zone))) })
        } else {
            TimeFields("End", form.end, messages(END_PROBLEMS, form.end), shown.now) {
                editor.change(draft.copy(end = it))
            }
        }
        draftDurationText(form, shown.now)?.let { duration ->
            SideOrBelow(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                side = { Text(duration, style = MaterialTheme.typography.titleMedium.tabular()) },
            ) {
                Text(
                    "Duration",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
    if (choosesActivity) {
        ActivitySheet(
            choosableActivities(shown.snapshot.activities, editor.initial?.activityId),
            draft.activityId,
            onChoose = {
                choosesActivity = false
                editor.change(draft.copy(activityId = it))
            },
            onCancel = { choosesActivity = false },
        )
    }
}

// The dialogs are states of the navigation, so the back gesture closes them first.

@Composable
private fun DiscardQuestion(send: (NavigationEvent) -> Unit) {
    Question(
        "Discard changes?",
        "What you changed in this record is lost.",
        confirm = "Discard",
        onConfirm = { send(NavigationEvent.Discard) },
        onCancel = { send(NavigationEvent.Back()) },
        cancel = "Keep editing",
    )
}

/** Names [stored], the record without what was entered. */
@Composable
private fun DeleteQuestion(stored: RecordDraft, shown: Shown, send: (NavigationEvent) -> Unit, onDelete: () -> Unit) {
    val name = shown.snapshot.activities.find { it.id == stored.activityId }?.name.orEmpty()
    Question(
        "Delete this record?",
        deleteText(name, stored, shown.now.zone),
        confirm = "Delete",
        onConfirm = onDelete,
        onCancel = { send(NavigationEvent.Back()) },
    )
}

@Composable
private fun AskAboutEffects(
    editor: RecordEditor,
    actions: Actions,
    form: RecordDraft,
    shown: Shown,
    send: (NavigationEvent) -> Unit,
) {
    LaunchedEffect(editor) { actions.carryOut { editor.askAgain(form) } }
    editor.plan?.let { plan ->
        EffectsQuestion(
            effectRows(plan, shown.snapshot.activities, shown.now.zone),
            editor.planHasChanged,
            onSave = { actions.carryOut { editor.confirm(form) } },
            onCancel = { send(NavigationEvent.Back()) },
        )
    }
}
