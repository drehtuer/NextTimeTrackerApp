package de.drehtuer.nexttimetracker.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.R

/** The outline of a field around its [content], with the [label] in its edge. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FieldOutline(
    label: String,
    value: String,
    isError: Boolean,
    interaction: InteractionSource,
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    OutlinedTextFieldDefaults.DecorationBox(
        value = value,
        innerTextField = content,
        enabled = true,
        singleLine = true,
        visualTransformation = VisualTransformation.None,
        interactionSource = interaction,
        isError = isError,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        container = {
            OutlinedTextFieldDefaults.Container(
                enabled = true,
                isError = isError,
                interactionSource = interaction,
                shape = MaterialTheme.shapes.small,
                unfocusedBorderThickness = if (isError) 2.dp else 1.dp,
            )
        },
    )
}

/** What is wrong with the field above. Read aloud when it appears. */
@Composable
fun ErrorText(text: String) {
    Row(
        Modifier.padding(top = 4.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SmallIcon(R.drawable.ic_error)
        Text(text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SmallIcon(@DrawableRes icon: Int) {
    Icon(painterResource(icon), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error)
}

/** The heading of a part of a screen. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.semantics { heading() },
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.labelMedium,
    )
}
