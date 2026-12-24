package de.drehtuer.nexttimetracker

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class NextTimeTrackerApplication : Application() {
    /** Lives as long as the process. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Inject
    lateinit var undoTimer: UndoTimer

    override fun onCreate() {
        super.onCreate()
        scope.launch { undoTimer.run() }
    }
}
