package de.drehtuer.nexttimetracker.record

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.EnteredTime
import de.drehtuer.nexttimetracker.domain.Occurrence
import de.drehtuer.nexttimetracker.domain.dateText
import de.drehtuer.nexttimetracker.domain.timeText
import de.drehtuer.nexttimetracker.theme.tabular
import de.drehtuer.nexttimetracker.ui.ActivitySymbol
import de.drehtuer.nexttimetracker.ui.DateDialog
import de.drehtuer.nexttimetracker.ui.ErrorText
import de.drehtuer.nexttimetracker.ui.FieldOutline
import de.drehtuer.nexttimetracker.ui.SectionLabel
import de.drehtuer.nexttimetracker.ui.SideOrBelow
import de.drehtuer.nexttimetracker.ui.SpreadOrStack
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

private const val NOTHING_CHOSEN = "Choose"

/** By how many minutes the buttons below a time move it. */
private val STEPS = listOf(-15, -5, 5, 15)

@Composable
fun ActivityField(activity: Activity?, messages: List<String>, onClick: () -> Unit) {
    Column {
        ValueField(
            "Activity",
            activity?.name,
            messages.isNotEmpty(),
            onClick,
            symbol = activity?.let { { ActivitySymbol(it.colour, it.icon, size = 32.dp) } },
            icon = R.drawable.ic_expand,
        )
        messages.forEach { ErrorText(it) }
    }
}

/** Looks like a text field, but opens a dialog to choose the [value]. */
@Composable
private fun ValueField(
    label: String,
    value: String?,
    isError: Boolean,
    onClick: () -> Unit,
    symbol: (@Composable () -> Unit)? = null,
    @DrawableRes icon: Int? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val text = value ?: NOTHING_CHOSEN
    val colours = MaterialTheme.colorScheme
    // Not clipped to its shape, because the label is on the edge.
    Box(Modifier.clickable(interaction, null, role = Role.Button, onClick = onClick)) {
        Box(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "$label: $text" }) {
            FieldOutline(
                label,
                text,
                isError,
                interaction,
                leadingIcon = symbol,
                trailingIcon = icon?.let { { Icon(painterResource(it), null, tint = colours.onSurfaceVariant) } },
            ) {
                Text(
                    text,
                    Modifier.fillMaxWidth(),
                    color = if (value == null) colours.onSurfaceVariant else colours.onSurface,
                    style = MaterialTheme.typography.bodyLarge.tabular(),
                )
            }
        }
    }
}

/** The date and time of the start or end, called by its [name], and what helps to enter them. */
@Composable
fun TimeFields(
    name: String,
    value: DraftTime,
    messages: List<String>,
    now: ClockReading,
    onChange: (DraftTime) -> Unit,
) {
    var choosesDate by rememberSaveable { mutableStateOf(false) }
    var choosesTime by rememberSaveable { mutableStateOf(false) }
    val today: LocalDate = now.minute.toInstant().atZone(now.zone).toLocalDate()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SpreadOrStack(Modifier.fillMaxWidth()) {
            ValueField("$name date", dateText(value.date, today), false, { choosesDate = true })
            ValueField("$name time", value.time?.toString(), messages.isNotEmpty(), { choosesTime = true })
        }
        messages.forEach { ErrorText(it) }
        value.entered?.takeIf { it.occursTwice(now.zone) }?.let { entered ->
            OccurrenceChooser(entered, now.zone) { onChange(value.copy(occurrence = it)) }
        }
        StepButtons(name, enabled = value.time != null) { onChange(value.moved(it.toLong(), now.zone)) }
    }
    if (choosesDate) {
        DateDialog(
            "$name date",
            "Set date",
            value.date,
            latest = today,
            onChoose = {
                choosesDate = false
                onChange(value.with(it))
            },
            onCancel = { choosesDate = false },
        )
    }
    if (choosesTime) {
        TimeDialog(
            "$name time",
            value.time,
            onChoose = {
                choosesTime = false
                onChange(value.with(it))
            },
            onCancel = { choosesTime = false },
        )
    }
}

/** For a time that occurs twice. Neither is selected until the user chooses one. */
@Composable
private fun OccurrenceChooser(entered: EnteredTime, zone: ZoneId, onChoose: (Occurrence) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)) {
            Text(
                "The clocks go back, so ${entered.dateTime.toLocalTime()} occurs twice.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Column(Modifier.selectableGroup()) {
                for (occurrence in Occurrence.entries) {
                    val isChosen = occurrence == entered.occurrence
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .selectable(isChosen, role = Role.RadioButton) { onChoose(occurrence) },
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(isChosen, onClick = null)
                        Text(timeText(entered.copy(occurrence = occurrence), zone))
                    }
                }
            }
        }
    }
}

/** All four in one line. Where that is too narrow, they leave out "min". */
@Composable
private fun StepButtons(name: String, enabled: Boolean, onMove: (Int) -> Unit) {
    val style = MaterialTheme.typography.labelLarge
    val measurer = rememberTextMeasurer()
    val padding = 8.dp
    BoxWithConstraints {
        val room = with(LocalDensity.current) { ((maxWidth - padding * 3) / STEPS.size - padding * 2).toPx() }
        val fits = STEPS.all { measurer.measure(stepText(it) + " min", style).size.width <= room }
        Row(horizontalArrangement = Arrangement.spacedBy(padding)) {
            for (minutes in STEPS) {
                val colour = with(MaterialTheme.colorScheme) { if (enabled) outline else outlineVariant }
                OutlinedButton(
                    { onMove(minutes) },
                    Modifier.weight(1f).heightIn(min = 48.dp),
                    enabled = enabled,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, colour),
                    contentPadding = PaddingValues(horizontal = padding),
                ) {
                    Box(Modifier.clearAndSetSemantics { contentDescription = stepSpoken(name, minutes) }) {
                        Text(stepText(minutes) + if (fits) " min" else "", maxLines = 1, style = style)
                    }
                }
            }
        }
    }
}

private fun stepText(minutes: Int) = (if (minutes < 0) "−" else "+") + abs(minutes)

private fun stepSpoken(name: String, minutes: Int) =
    "$name ${abs(minutes)} minutes ${if (minutes < 0) "earlier" else "later"}"

/** Stands for the end of a running record. */
@Composable
fun StillRunning(onSetEnd: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionLabel("End", Modifier.padding(start = 4.dp))
        SideOrBelow(
            Modifier.fillMaxWidth(),
            side = { OutlinedButton(onSetEnd, Modifier.heightIn(min = 48.dp)) { Text("Set an end") } },
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_play), null, tint = MaterialTheme.colorScheme.primary)
                Text("Still running", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
