package de.drehtuer.nexttimetracker.activities

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.ActivityInput
import de.drehtuer.nexttimetracker.domain.ActivityUse
import de.drehtuer.nexttimetracker.domain.DeleteActivityResult
import de.drehtuer.nexttimetracker.domain.NameProblem
import de.drehtuer.nexttimetracker.domain.SaveActivityResult
import de.drehtuer.nexttimetracker.navigation.ActivityFormState
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.theme.ActivityColour
import de.drehtuer.nexttimetracker.theme.ActivityIcon
import de.drehtuer.nexttimetracker.ui.ActivitySymbol
import de.drehtuer.nexttimetracker.ui.EmptyScreen
import de.drehtuer.nexttimetracker.ui.ErrorText
import de.drehtuer.nexttimetracker.ui.FieldOutline
import de.drehtuer.nexttimetracker.ui.FilledAction
import de.drehtuer.nexttimetracker.ui.Question
import de.drehtuer.nexttimetracker.ui.ScreenFrame
import de.drehtuer.nexttimetracker.ui.ScreenServices
import de.drehtuer.nexttimetracker.ui.SectionLabel
import de.drehtuer.nexttimetracker.ui.Shown
import de.drehtuer.nexttimetracker.ui.TextAction
import de.drehtuer.nexttimetracker.ui.TitleBar
import de.drehtuer.nexttimetracker.ui.undoBarFor
import kotlinx.coroutines.launch

private val NEW_ACTIVITY = ActivityInput("", ActivityColour.DEFAULT.key, ActivityIcon.DEFAULT.key)

/** Creates or changes an activity. What was entered survives the end of the process, but not leaving the screen. */
@Composable
fun ActivityFormScreen(services: ScreenServices, screen: Screen.ActivityForm, send: (NavigationEvent) -> Unit) {
    val current by remember(services) { services.observe() }.collectAsStateWithLifecycle(null)
    val shown = current ?: return
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }

    /** One at a time, so that a double tap does not save twice. */
    fun carryOut(action: suspend () -> NavigationEvent?) {
        if (busy) return
        busy = true
        scope.launch {
            val event = services.await(action)
            if (event != null) send(event)
            busy = false
        }
    }

    val stored = shown.snapshot.activities.find { it.id == screen.activityId }
    var wasStored by remember { mutableStateOf(stored) }
    if (stored != null) wasStored = stored
    if (screen.activityId != null && stored == null && !busy) {
        GoneScreen(onBack = { send(NavigationEvent.Back()) })
    } else {
        // While the activity is being deleted, the form stays as it was.
        ActivityForm(services, shown, screen, wasStored, ::carryOut, send)
    }
}

@Composable
private fun GoneScreen(onBack: () -> Unit) {
    ScreenFrame(topBar = { TitleBar("Edit activity", onBack) }) {
        EmptyScreen(R.drawable.ic_delete, "This activity is gone", "It was deleted in the meantime.") {
            FilledAction("Back", onBack)
        }
    }
}

@Composable
private fun ActivityForm(
    services: ScreenServices,
    shown: Shown,
    screen: Screen.ActivityForm,
    stored: Activity?,
    carryOut: (suspend () -> NavigationEvent?) -> Unit,
    send: (NavigationEvent) -> Unit,
) {
    var entered by rememberSaveable(stateSaver = InputSaver) { mutableStateOf(null) }
    var problem by rememberSaveable { mutableStateOf<NameProblem?>(null) }
    var notDeleted by rememberSaveable { mutableStateOf(false) }
    val input = entered ?: stored?.let { ActivityInput(it.name, it.colour, it.icon) } ?: NEW_ACTIVITY

    ScreenFrame(
        topBar = {
            TitleBar(if (stored == null) "New activity" else "Edit activity", { send(NavigationEvent.Back()) }) {
                TextAction(
                    "Save",
                    onClick = {
                        carryOut {
                            val result =
                                with(services.activities) { stored?.let { edit(it.id, input) } ?: create(input) }
                            problem = (result as? SaveActivityResult.Rejected)?.problem
                            NavigationEvent.Saved.takeIf { result is SaveActivityResult.Saved }
                        }
                    },
                )
            }
        },
        undo = undoBarFor(shown, services),
    ) {
        Column {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NameField(input, problem) { name ->
                    entered = input.copy(name = name)
                    problem = null
                }
                Looks(input) { entered = it }
            }
            stored?.let { ActivityActions(services, shown, it, notDeleted, carryOut, send) }
        }
    }
    if (stored != null && screen.state == ActivityFormState.CONFIRM_DELETE) {
        DeleteQuestion(stored.name, onCancel = { send(NavigationEvent.Back()) }) {
            carryOut {
                notDeleted = services.activities.delete(stored.id) == DeleteActivityResult.IN_USE
                if (notDeleted) NavigationEvent.Rejected else NavigationEvent.Deleted
            }
        }
    }
}

@Composable
private fun DeleteQuestion(name: String, onCancel: () -> Unit, onDelete: () -> Unit) {
    Question("Delete $name?", "It has no records. This cannot be undone.", "Delete", onDelete, onCancel)
}

@Composable
private fun NameField(input: ActivityInput, problem: NameProblem?, onChange: (String) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ActivitySymbol(input.colour, input.icon, size = 56.dp)
            BasicTextField(
                input.name,
                onChange,
                Modifier.weight(1f).semantics { contentDescription = "Name" },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                singleLine = true,
                interactionSource = interaction,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            ) { field ->
                FieldOutline("Name", input.name, problem != null, interaction, "Such as Work", content = field)
            }
        }
        problem?.let { ErrorText(nameProblemText(it)) }
    }
}

@Composable
private fun Looks(input: ActivityInput, onChange: (ActivityInput) -> Unit) {
    val colour = ActivityColour.of(input.colour)
    SectionLabel("Colour", Modifier.padding(top = 8.dp))
    ColourChooser(colour) { onChange(input.copy(colour = it.key)) }
    SectionLabel("Icon", Modifier.padding(top = 8.dp))
    IconChooser(ActivityIcon.of(input.icon), colour) { onChange(input.copy(icon = it.key)) }
}

@Composable
private fun ActivityActions(
    services: ScreenServices,
    shown: Shown,
    activity: Activity,
    notDeleted: Boolean,
    carryOut: (suspend () -> NavigationEvent?) -> Unit,
    send: (NavigationEvent) -> Unit,
) {
    val current by produceState<ActivityUse?>(null, shown.snapshot) { value = services.activities.useOf(activity.id) }
    val use = current ?: return
    val note = if (notDeleted) notDeletedText(activity.name) else activityNote(activity, use)
    HorizontalDivider()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        note?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (activity.archived) {
                TextAction("Restore", icon = R.drawable.ic_unarchive, onClick = {
                    carryOut {
                        services.activities.restore(activity.id)
                        NavigationEvent.Saved
                    }
                })
            } else {
                TextAction("Archive", icon = R.drawable.ic_archive, onClick = {
                    carryOut {
                        services.activities.archive(activity.id)
                        NavigationEvent.Saved
                    }
                })
            }
            if (use == ActivityUse.NONE) {
                TextAction(
                    "Delete",
                    { send(NavigationEvent.AskToDelete) },
                    icon = R.drawable.ic_delete,
                    colour = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** Null until the user changes something. */
private val InputSaver = Saver<ActivityInput?, List<String>>(
    save = { input -> input?.let { listOf(it.name, it.colour, it.icon) } },
    restore = { (name, colour, icon) -> ActivityInput(name, colour, icon) },
)
