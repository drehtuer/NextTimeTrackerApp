package de.drehtuer.nexttimetracker

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.nexttimetracker.data.openTrackerStore
import de.drehtuer.nexttimetracker.domain.ALWAYS
import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.domain.UndoTime
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The whole app as it is put together by Hilt, with the real database and clock. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `the app starts with today`() {
        waitFor(hasText("No activities yet"))
        compose.onNodeWithText("Create activity", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `settings survive a restart`() {
        waitFor(hasContentDescription("Settings"))
        compose.onNodeWithContentDescription("Settings").performClick()
        waitFor(hasText("10 seconds"))
        compose.onNodeWithText("10 seconds").performClick()
        waitFor(hasText("10 seconds") and isSelected())
        compose.onNodeWithText("Several activities at a time").performClick()
        waitFor(hasText("Several activities at a time") and isOn())

        // What a new process would read.
        val reopened = openTrackerStore(ApplicationProvider.getApplicationContext())
        val stored = runBlocking { reopened.observe(ALWAYS).first().settings }
        assertEquals(Settings(severalActivities = true, undoTime = UndoTime.TEN_SECONDS), stored)

        compose.activityRule.scenario.recreate()
        waitFor(hasText("10 seconds"))
        compose.onNodeWithText("10 seconds").assertIsSelected()
        compose.onNodeWithText("Several activities at a time").assertIsOn()
    }

    // The real database answers in real time, and on a busy machine that takes longer than the default of one second.
    private fun waitFor(matcher: SemanticsMatcher) = compose.waitUntilExactlyOneExists(matcher, timeoutMillis = 30_000)
}
