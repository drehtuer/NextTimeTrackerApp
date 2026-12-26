package de.drehtuer.nexttimetracker.statistics

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.dateText
import de.drehtuer.nexttimetracker.ui.SpreadOrStack
import de.drehtuer.nexttimetracker.ui.TextAction
import de.drehtuer.nexttimetracker.ui.calendarAt
import de.drehtuer.nexttimetracker.ui.utcDateOf
import java.time.LocalDate

/** Asks for the first and the last day, one after the other, in the same calendar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RangeDialog(start: RangeDraft, onChoose: (PeriodChoice.Range) -> Unit, onCancel: () -> Unit) {
    val saver = listSaver<RangeDraft, String>({ it.toSaved() }, RangeDraft::ofSaved)
    var draft by rememberSaveable(stateSaver = saver) { mutableStateOf(start) }
    // Each of the two days has a calendar of its own, so that it opens at that day.
    val calendar = remember(draft.choosesLast) {
        val shownMonth = draft.chosen ?: draft.first
        val state = calendarAt(draft.chosen, draft.today, shownMonth) { draft.canChoose(it) }
        ReportingCalendar(state) { draft = draft.choose(it) }
    }
    DatePickerDialog(
        onDismissRequest = onCancel,
        confirmButton = {
            TextAction("Show range", { draft.choice?.let(onChoose) }, enabled = draft.choice != null)
        },
        dismissButton = { TextAction("Cancel", onCancel) },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(
                "Choose a range",
                Modifier.padding(start = 24.dp, top = 24.dp, bottom = 16.dp).semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
            )
            SpreadOrStack(Modifier.padding(horizontal = 24.dp)) {
                DayField("First day", draft.first, draft.today, isActive = !draft.choosesLast) {
                    draft = draft.copy(choosesLast = false)
                }
                DayField("Last day", draft.last, draft.today, isActive = draft.choosesLast) {
                    draft = draft.copy(choosesLast = true)
                }
            }
            DatePicker(calendar, title = null, headline = null, showModeToggle = false)
        }
    }
}

/** Also reports a day that was selected before, so that the first day can be kept with a single touch. */
@OptIn(ExperimentalMaterial3Api::class)
private class ReportingCalendar(private val state: DatePickerState, private val onChoose: (LocalDate) -> Unit) :
    DatePickerState by state {
    override var selectedDateMillis: Long?
        get() = state.selectedDateMillis
        set(value) {
            state.selectedDateMillis = value
            value?.let { onChoose(utcDateOf(it)) }
        }
}

@Composable
private fun DayField(label: String, date: LocalDate?, today: LocalDate, isActive: Boolean, onClick: () -> Unit) {
    val colours = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    val text = date?.let { dateText(it, today) }
    val edge = if (isActive) {
        Modifier.border(
            2.dp,
            colours.primary,
            shape,
        )
    } else {
        Modifier.border(1.dp, colours.outline, shape)
    }
    Column(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(shape).then(edge)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = "$label: ${text ?: "Choose"}" }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            color = if (isActive) colours.primary else colours.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        Text(text.orEmpty(), style = MaterialTheme.typography.bodyLarge)
    }
}
