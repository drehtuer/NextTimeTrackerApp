package de.drehtuer.nexttimetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.theme.ActivityColour
import de.drehtuer.nexttimetracker.theme.ActivityIcon
import de.drehtuer.nexttimetracker.theme.LocalDarkTheme

/** The part of a symbol that its icon takes. */
const val ICON_PART = 0.6f

/** The icon of an activity on its colour. Always next to its name, so a screen reader skips it. */
@Composable
fun ActivitySymbol(colour: String, icon: String, size: Dp = 40.dp) {
    val dark = LocalDarkTheme.current
    Box(
        Modifier.size(size).background(ActivityColour.of(colour).shade(dark), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(ActivityIcon.of(icon).drawable),
            contentDescription = null,
            Modifier.size(size * ICON_PART),
            tint = ActivityColour.content(dark),
        )
    }
}
