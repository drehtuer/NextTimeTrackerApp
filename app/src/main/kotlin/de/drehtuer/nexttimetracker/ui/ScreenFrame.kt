package de.drehtuer.nexttimetracker.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.R

/**
 * The parts of every screen from top to bottom. [undo] and [bottomBar] take their space from [content], so they cover
 * nothing. A [bottomBar] has to leave room for the navigation bar itself, because its background goes on behind it.
 */
@Composable
fun ScreenFrame(
    topBar: @Composable () -> Unit,
    undo: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
        Column(Modifier.statusBarsPadding().windowInsetsPadding(sides).imePadding()) {
            topBar()
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            undo?.let { Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { it() } }
            if (bottomBar == null) {
                Spacer(Modifier.navigationBarsPadding())
            } else {
                bottomBar()
            }
        }
    }
}

/** The bar of every screen but the home screen. The back gesture does the same as its arrow. */
@Composable
fun TitleBar(title: String, onBack: () -> Unit, action: @Composable RowScope.() -> Unit = {}) {
    BackHandler(onBack = onBack)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SymbolButton(R.drawable.ic_arrow_back, "Back", onBack)
        Text(
            title,
            Modifier.weight(1f).padding(horizontal = 4.dp).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        action()
    }
}

/** A button without a text. [label] is what a screen reader says. */
@Composable
fun SymbolButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit, enabled: Boolean = true) {
    IconButton(onClick, enabled = enabled) { Icon(painterResource(icon), label) }
}
