package de.drehtuer.nexttimetracker.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/** Asks before something that cannot be undone. The back gesture is the same as [cancel]. */
@Composable
fun Question(
    title: String,
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    cancel: String = "Cancel",
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextAction(confirm, onConfirm, colour = MaterialTheme.colorScheme.error) },
        dismissButton = { TextAction(cancel, onCancel) },
    )
}
