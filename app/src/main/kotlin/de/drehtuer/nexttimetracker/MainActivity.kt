package de.drehtuer.nexttimetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import de.drehtuer.nexttimetracker.theme.NextTimeTrackerTheme
import de.drehtuer.nexttimetracker.ui.ScreenServices
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var services: ScreenServices

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { NextTimeTrackerTheme { AppScreens(services) } }
    }
}
