package de.drehtuer.nexttimetracker.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Carries out one action of a form at a time, so that a double tap does not save twice. */
class Actions(
    private val services: ScreenServices,
    private val scope: CoroutineScope,
    private val send: (NavigationEvent) -> Unit,
) {
    var isBusy by mutableStateOf(false)
        private set

    /** The result of [action] says where it leads to. */
    fun carryOut(action: suspend () -> NavigationEvent?) {
        if (isBusy) return
        isBusy = true
        scope.launch {
            services.await(action)?.let(send)
            isBusy = false
        }
    }
}

@Composable
fun rememberActions(services: ScreenServices, send: (NavigationEvent) -> Unit): Actions {
    val scope = rememberCoroutineScope()
    val currentSend by rememberUpdatedState(send)
    return remember(services) { Actions(services, scope) { currentSend(it) } }
}
