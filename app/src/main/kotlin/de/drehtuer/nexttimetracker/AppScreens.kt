package de.drehtuer.nexttimetracker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import de.drehtuer.nexttimetracker.activities.ActivityFormScreen
import de.drehtuer.nexttimetracker.activities.ActivityListScreen
import de.drehtuer.nexttimetracker.day.DayScreen
import de.drehtuer.nexttimetracker.importing.ImportScreen
import de.drehtuer.nexttimetracker.navigation.Navigation
import de.drehtuer.nexttimetracker.navigation.NavigationEvent
import de.drehtuer.nexttimetracker.navigation.Screen
import de.drehtuer.nexttimetracker.navigation.rememberNavigation
import de.drehtuer.nexttimetracker.record.RecordFormScreen
import de.drehtuer.nexttimetracker.settings.SettingsScreen
import de.drehtuer.nexttimetracker.track.TrackScreen
import de.drehtuer.nexttimetracker.ui.ScreenServices

/**
 * Shows the current screen. Each one keeps its state, such as how far it is scrolled, until it is closed. After that a
 * new one at the same place starts afresh.
 */
@Composable
fun AppScreens(services: ScreenServices, navigation: Navigation = rememberNavigation()) {
    val states = rememberSaveableStateHolder()
    val place = navigation.stack.lastIndex
    val send = { event: NavigationEvent ->
        val before = navigation.stack.size
        // The home screen leaves the back gesture to Android, so no event leads out of the app.
        navigation.send(event, leave = {})
        for (closed in navigation.stack.size until before) states.removeState(closed)
    }
    states.SaveableStateProvider(place) {
        when (val screen = navigation.current) {
            is Screen.Day -> DayScreen(services, screen, send)
            Screen.Track -> TrackScreen(services, send)
            is Screen.RecordForm -> RecordFormScreen(services, screen, send)
            Screen.ActivityList -> ActivityListScreen(services, send)
            is Screen.ActivityForm -> ActivityFormScreen(services, screen, send)
            // Nothing opens the statistics yet: their screen waits for its design (change add-graphs, group 5).
            is Screen.Statistics -> Unit
            Screen.Settings -> SettingsScreen(services, send)
            is Screen.Import -> ImportScreen(services, screen, send)
        }
    }
}
