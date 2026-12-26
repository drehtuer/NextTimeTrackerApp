package de.drehtuer.nexttimetracker.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.R

/** The day or period that is shown, with [text] below its [name]. With [onClick] another one can be chosen here. */
@Composable
fun TimeName(name: String, text: String, spoken: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val action = onClick?.let { Modifier.clickable(role = Role.Button, onClick = it) } ?: Modifier
    Box(modifier.heightIn(min = 56.dp).then(action), contentAlignment = Alignment.Center) {
        Column(
            Modifier.clearAndSetSemantics {
                contentDescription = spoken
                heading()
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(name, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val colour = MaterialTheme.colorScheme.onSurfaceVariant
                Text(
                    text,
                    Modifier.weight(1f, fill = false),
                    color = colour,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (onClick != null) {
                    Icon(painterResource(R.drawable.ic_expand), null, Modifier.size(20.dp), tint = colour)
                }
            }
        }
    }
}
