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
    val current by remember(services) { services.observe() }.collectAsStateWithLifecycle(null)
    val shown = current ?: return
    val editor = rememberSaveable(saver = RecordEditor.saver(services.records)) { RecordEditor(services.records) }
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
        ScreenFrame(
            topBar = { TitleBar(title, back) },
            bottomBar = { FormActions(editor, actions, canDelete = draft.recordId != null, send) },
        ) { FormFields(editor, draft, shown) }
        FormQuestions(screen.state, editor, actions, shown, send)
    }
}

@Composable
private fun FormActions(editor: RecordEditor, actions: Actions, canDelete: Boolean, send: (NavigationEvent) -> Unit) {
    SpreadOrStack(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        gapBelow = 4.dp,
        mainIsLast = true,
    ) {
        if (canDelete) {
            TextAction(
                "Delete",
                { send(NavigationEvent.AskToDelete) },
                icon = R.drawable.ic_delete,
                colour = MaterialTheme.colorScheme.error,
            )
        }
        FilledAction("Save", { actions.carryOut(editor::save) })
    }
}

@Composable
private fun FormFields(editor: RecordEditor, draft: RecordDraft, shown: Shown) {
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
        if (draft.end == null) {
            StillRunning(onSetEnd = { editor.change(draft.copy(end = DraftTime.of(shown.now.minute, zone))) })
        } else {
            TimeFields("End", draft.end, messages(END_PROBLEMS, draft.end), shown.now) {
                editor.change(draft.copy(end = it))
            }
        }
        draftDurationText(draft, shown.now)?.let { duration ->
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

/** The dialogs are states of the navigation, so the back gesture closes them first. */
@Composable
private fun FormQuestions(
    state: RecordFormState,
    editor: RecordEditor,
    actions: Actions,
    shown: Shown,
    send: (NavigationEvent) -> Unit,
) {
    val cancel = { send(NavigationEvent.Back()) }
    when (state) {
        RecordFormState.EDITING -> Unit

        RecordFormState.CONFIRM_DISCARD -> Question(
            "Discard changes?",
            "What you changed in this record is lost.",
            confirm = "Discard",
            onConfirm = { send(NavigationEvent.Discard) },
            onCancel = cancel,
            cancel = "Keep editing",
        )

        RecordFormState.CONFIRM_DELETE -> editor.initial?.let { opened ->
            val name = shown.snapshot.activities.find { it.id == opened.activityId }?.name.orEmpty()
            Question(
                "Delete this record?",
                deleteText(name, opened, shown.now.zone),
                confirm = "Delete",
                onConfirm = { actions.carryOut(editor::delete) },
                onCancel = cancel,
            )
        }

        RecordFormState.CONFIRM_EFFECTS -> {
            LaunchedEffect(editor) { actions.carryOut(editor::askAgain) }
            editor.plan?.let { plan ->
                EffectsQuestion(
                    effectRows(plan, shown.snapshot.activities, shown.now.zone),
                    editor.planHasChanged,
                    onSave = { actions.carryOut(editor::confirm) },
                    onCancel = cancel,
                )
            }
        }
    }
}
