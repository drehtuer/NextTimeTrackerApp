package de.drehtuer.nexttimetracker.settings

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import de.drehtuer.nexttimetracker.BuildConfig
import de.drehtuer.nexttimetracker.ui.TestScreen
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

private const val ADDRESS = "github.com/drehtuer/NextTimeTrackerApp"
private const val FAILED = "There is no app that can open the link."

/** The scenarios of the spec "about". */
@RunWith(RobolectricTestRunner::class)
class AboutSectionTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose)

    private fun show() = screen.show { services, send -> SettingsScreen(services, send) }

    private fun showsBelow(text: String) = screen.text(text).performScrollTo().assertIsDisplayed()

    private fun openSourceCode() {
        compose.onNodeWithText("Source code").performScrollTo().performClick()
        compose.waitForIdle()
    }

    @Test
    fun `First start`() {
        show()
        listOf("About", "Version", "Source code", ADDRESS).forEach(::showsBelow)
        screen.hides(FAILED)
    }

    @Test
    fun `First release`() {
        assertEquals("0.1.0 (build 1)", versionText("0.1.0", 1))
    }

    @Test
    fun `the version is the one that was built, with the license`() {
        show()
        compose.onNodeWithText("Version")
            .assertTextContains("Free software, GPL-3.0")
            .assertTextContains("${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
    }

    @Test
    fun `Source code selected`() {
        show()
        openSourceCode()
        val app = ApplicationProvider.getApplicationContext<Application>()
        val started = assertNotNull(shadowOf(app).nextStartedActivity)
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals("https://$ADDRESS", started.dataString)
        screen.hides(FAILED)
    }

    @Test
    fun `No browser, and then there is one`() {
        var hasBrowser = false
        val links = object : UriHandler {
            override fun openUri(uri: String) = require(hasBrowser)
        }
        screen.show { services, send ->
            CompositionLocalProvider(LocalUriHandler provides links) { SettingsScreen(services, send) }
        }
        openSourceCode()
        showsBelow(FAILED)

        hasBrowser = true
        openSourceCode()
        screen.hides(FAILED)
    }
}
