package de.drehtuer.nexttimetracker

import android.app.Application
import android.content.res.Configuration
import dagger.hilt.android.HiltAndroidApp
import de.drehtuer.nexttimetracker.widget.WidgetUpdater
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class NextTimeTrackerApplication : Application() {
    /** Lives as long as the process. Only tests end it. */
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Inject
    lateinit var undoTimer: UndoTimer

    @Inject
    lateinit var widgetUpdater: WidgetUpdater

    override fun onCreate() {
        super.onCreate()
        scope.launch { undoTimer.run() }
        scope.launch { widgetUpdater.run() }
    }

    /** Which layout of a widget fits depends on the font size. Without a process, this waits for the next update. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        scope.launch { widgetUpdater.update() }
    }
}
