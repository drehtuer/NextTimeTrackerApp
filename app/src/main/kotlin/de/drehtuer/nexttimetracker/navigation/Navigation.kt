package de.drehtuer.nexttimetracker.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** Knows where the user is. What an event leads to is decided by [after] alone. */
class Navigation(stack: ScreenStack = START) {
    var stack: ScreenStack by mutableStateOf(stack)
        private set

    val current: Screen get() = stack.last()

    /** Calls [leave] when the user leaves the app. The home screen stays, for when the user comes back. */
    fun send(event: NavigationEvent, leave: () -> Unit) {
        val next = stack.after(event)
        if (next.isEmpty()) leave() else stack = next
    }

    companion object {
        val Saver = Saver<Navigation, String>(save = { it.stack.toText() }, restore = { Navigation(stackOf(it)) })
    }
}

/** Survives the end of the process, but not a fresh start of the app. */
@Composable
fun rememberNavigation(): Navigation = rememberSaveable(saver = Navigation.Saver) { Navigation() }
