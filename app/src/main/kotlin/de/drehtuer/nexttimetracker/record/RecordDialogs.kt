package de.drehtuer.nexttimetracker.record

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.theme.tabular
import de.drehtuer.nexttimetracker.ui.ActivitySymbol
import de.drehtuer.nexttimetracker.ui.TextAction
import java.time.LocalTime

private const val LAST_HOUR = 23
private const val LAST_MINUTE = 59

/** Enters a time with the keyboard. It stays open until both fields are filled. */
@Composable
fun TimeDialog(title: String, time: LocalTime?, onChoose: (LocalTime) -> Unit, onCancel: () -> Unit) {
    val (hourNow, minuteNow) = time?.toString()?.split(":") ?: listOf("", "")
    var hour by rememberSaveable { mutableStateOf(hourNow) }
    var minute by rememberSaveable { mutableStateOf(minuteNow) }
    val (hourFocus, minuteFocus) = remember { FocusRequester.createRefs() }
    LaunchedEffect(Unit) { hourFocus.requestFocus() }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NumberField("Hour", hour, LAST_HOUR, hourFocus, ImeAction.Next) {
                    hour = it
                    if (it.length == 2) minuteFocus.requestFocus()
                }
                Text(":", style = MaterialTheme.typography.displaySmall)
                NumberField("Minute", minute, LAST_MINUTE, minuteFocus, ImeAction.Done) { minute = it }
            }
        },
        confirmButton = { TextAction("Set time", { typedTime(hour, minute)?.let(onChoose) }) },
        dismissButton = { TextAction("Cancel", onCancel) },
    )
}

/** Its number is selected when it gets the focus, so that typing replaces it. */
@Composable
private fun NumberField(
    label: String,
    number: String,
    max: Int,
    focus: FocusRequester,
    action: ImeAction,
    onChange: (String) -> Unit,
) {
    var selection by remember { mutableStateOf(TextRange(number.length)) }
    OutlinedTextField(
        TextFieldValue(number, selection),
        { typed ->
            typedNumber(typed.text, max)?.let {
                selection = typed.selection
                if (it != number) onChange(it)
            }
        },
        Modifier.width(112.dp).focusRequester(focus).semantics { contentDescription = label }
            .onFocusChanged { if (it.isFocused) selection = TextRange(0, number.length) },
        textStyle = MaterialTheme.typography.displaySmall.tabular().copy(textAlign = TextAlign.Center),
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = action),
        singleLine = true,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivitySheet(activities: List<Activity>, chosen: Long?, onChoose: (Long) -> Unit, onCancel: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        // The handle can also be tapped, but by itself it is narrower than a touch target.
        dragHandle = {
            Box(Modifier.widthIn(min = 48.dp), Alignment.Center) { BottomSheetDefaults.DragHandle() }
        },
    ) {
        Text(
            "Choose an activity",
            Modifier.padding(horizontal = 24.dp, vertical = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        LazyColumn(Modifier.navigationBarsPadding()) {
            items(activities, key = { it.id }) { activity ->
                Row(
                    Modifier.fillMaxWidth()
                        .selectable(activity.id == chosen, role = Role.RadioButton) { onChoose(activity.id) }
                        .heightIn(min = 56.dp).padding(horizontal = 24.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ActivitySymbol(activity.colour, activity.icon)
                    Column(Modifier.weight(1f)) {
                        Text(activity.name, style = MaterialTheme.typography.bodyLarge)
                        if (activity.archived) {
                            Text(
                                "Archived",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    if (activity.id == chosen) {
                        Icon(painterResource(R.drawable.ic_check), null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

/** Shows what else saving changes. [haveChanged] says that it is not what the user has confirmed before. */
@Composable
fun EffectsQuestion(effects: List<EffectRow>, haveChanged: Boolean, onSave: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Change other records?") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (haveChanged) ChangedNote() else Text("Saving also changes these records. This cannot be undone.")
                effects.forEach { EffectItem(it) }
            }
        },
        confirmButton = { TextAction("Save", onSave) },
        dismissButton = { TextAction("Cancel", onCancel) },
    )
}

@Composable
private fun ChangedNote() {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.ic_info), null, Modifier.size(20.dp))
            Text("Your records have changed in the meantime. Saving now does this:")
        }
    }
}

@Composable
private fun EffectItem(effect: EffectRow) {
    val colours = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyMedium.tabular()
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ActivitySymbol(effect.activity.colour, effect.activity.icon, size = 32.dp)
        Column {
            Text(effect.activity.name, color = colours.onSurface, style = MaterialTheme.typography.titleMedium)
            Text(effect.now, style = style)
            for (part in effect.after) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_arrow_forward), null, Modifier.size(16.dp))
                    Text(part, color = colours.onSurface, style = style)
                }
            }
        }
    }
}
