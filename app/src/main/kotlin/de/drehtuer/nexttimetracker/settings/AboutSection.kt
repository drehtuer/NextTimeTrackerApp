package de.drehtuer.nexttimetracker.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.BuildConfig
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.ui.ErrorText
import de.drehtuer.nexttimetracker.ui.SideOrBelow

private const val SOURCE_CODE = "github.com/drehtuer/NextTimeTrackerApp"

/** What the app says about itself. The browser loads the linked page, so the app needs no permission. */
@Composable
fun AboutSection() {
    Version(versionText(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
    val links = LocalUriHandler.current
    var hasFailed by rememberSaveable { mutableStateOf(false) }
    SourceCode { hasFailed = !links.opens("https://$SOURCE_CODE") }
    if (hasFailed) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
            ErrorText("There is no app that can open the link.")
        }
    }
}

@Composable
private fun Version(version: String) {
    SideOrBelow(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
            .heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        side = { Explanation(version) },
    ) {
        Column {
            Text("Version", style = MaterialTheme.typography.bodyLarge)
            Explanation("Free software, GPL-3.0")
        }
    }
}

@Composable
private fun SourceCode(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Source code", style = MaterialTheme.typography.bodyLarge)
            Text(
                SOURCE_CODE,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Icon(
            painterResource(R.drawable.ic_open_in_new),
            "Opens in the browser",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** False if no app can open the [address]. */
private fun UriHandler.opens(address: String): Boolean = try {
    openUri(address)
    true
} catch (ignored: IllegalArgumentException) {
    false
}

/** The version as it was built, such as "0.1.0 (build 1)". */
fun versionText(name: String, build: Int): String = "$name (build $build)"
