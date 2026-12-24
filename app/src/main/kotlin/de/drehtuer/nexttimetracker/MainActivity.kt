package de.drehtuer.nexttimetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme

/** Shows nothing yet. The screens follow in task group 7 of the change `add-activity-tracking`. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { NextTimeTrackerTheme {} }
    }
}
