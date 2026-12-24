package de.drehtuer.nexttimetracker.activities

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.theme.ActivityColour
import de.drehtuer.nexttimetracker.theme.ActivityIcon
import de.drehtuer.nexttimetracker.theme.LocalDarkTheme

private const val COLOURS_IN_ROW = 6
private const val ICONS_IN_ROW = 7

/** The chosen one has a ring and a check mark. */
@Composable
fun ColourChooser(chosen: ActivityColour, onChoose: (ActivityColour) -> Unit) {
    val dark = LocalDarkTheme.current
    ChoiceGrid(ActivityColour.entries, COLOURS_IN_ROW, chosen, ActivityColour::key, onChoose) { colour ->
        val ring = if (colour == chosen) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.background
        Box(Modifier.size(44.dp).border(2.dp, ring, CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(36.dp).background(colour.shade(dark), CircleShape), contentAlignment = Alignment.Center) {
                if (colour == chosen) {
                    Icon(painterResource(R.drawable.ic_check), null, tint = ActivityColour.content(dark))
                }
            }
        }
    }
}

/** The chosen one is on the chosen [colour]. */
@Composable
fun IconChooser(chosen: ActivityIcon, colour: ActivityColour, onChoose: (ActivityIcon) -> Unit) {
    val dark = LocalDarkTheme.current
    ChoiceGrid(ActivityIcon.entries, ICONS_IN_ROW, chosen, ActivityIcon::key, onChoose) { icon ->
        val isChosen = icon == chosen
        Box(
            Modifier.size(44.dp).background(
                if (isChosen) colour.shade(dark) else MaterialTheme.colorScheme.background,
                MaterialTheme.shapes.medium,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(icon.drawable),
                null,
                tint = if (isChosen) ActivityColour.content(dark) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Rows of [columns] choices. A screen reader calls each one by its [label]. */
@Composable
private fun <T> ChoiceGrid(
    choices: List<T>,
    columns: Int,
    chosen: T,
    label: (T) -> String,
    onChoose: (T) -> Unit,
    item: @Composable (T) -> Unit,
) {
    Column(Modifier.selectableGroup()) {
        for (row in choices.chunked(columns)) {
            Row(Modifier.fillMaxWidth()) {
                for (choice in row) {
                    Box(
                        Modifier.weight(1f).heightIn(min = 48.dp)
                            .selectable(choice == chosen, role = Role.RadioButton) { onChoose(choice) }
                            .semantics { contentDescription = label(choice) },
                        contentAlignment = Alignment.Center,
                    ) { item(choice) }
                }
            }
        }
    }
}
