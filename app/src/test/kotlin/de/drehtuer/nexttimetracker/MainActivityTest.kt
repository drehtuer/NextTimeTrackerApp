package de.drehtuer.nexttimetracker

import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import kotlin.test.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @Test
    fun `the app starts`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            assertEquals(Lifecycle.State.RESUMED, it.state)
        }
    }
}
