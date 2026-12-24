package de.drehtuer.nexttimetracker.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.drehtuer.nexttimetracker.R
import de.drehtuer.nexttimetracker.domain.Clock

/** The bar for a [ScreenFrame], or null if there is nothing to undo. */
fun undoBarFor(shown: Shown, services: ScreenServices): (@Composable () -> Unit)? = shown.undo?.let { offer ->
    { UndoBar(offer, services.clock, onUndo = { services.launch { services.tracking.undo() } }) }
}

/** Shown for as long as there is an [offer]. The time that is left is only drawn if animations are turned on. */
@Composable
fun UndoBar(
    offer: UndoOffer,
    clock: Clock,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
    animated: Boolean = ValueAnimator.areAnimatorsEnabled(),
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shape = MaterialTheme.shapes.small,
    ) {
        Column {
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    offer.text,
                    Modifier.weight(1f).padding(vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextAction("Undo", onUndo, icon = R.drawable.ic_undo, colour = MaterialTheme.colorScheme.inversePrimary)
            }
            if (animated) TimeLeft(offer, clock)
        }
    }
}

@Composable
private fun TimeLeft(offer: UndoOffer, clock: Clock) {
    val part = remember(offer) { Animatable(offer.partLeft(clock.now())) }
    LaunchedEffect(offer) {
        part.animateTo(0f, tween(offer.timeLeft(clock.now()).toMillis().toInt(), easing = LinearEasing))
    }
    Box(
        Modifier.testTag("time left").fillMaxWidth().height(3.dp)
            .graphicsLayer {
                scaleX = part.value
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .background(MaterialTheme.colorScheme.inversePrimary),
    )
}
