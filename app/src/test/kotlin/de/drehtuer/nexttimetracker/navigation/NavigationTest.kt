package de.drehtuer.nexttimetracker.navigation

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import de.drehtuer.nexttimetracker.domain.RecordTarget
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NavigationTest {
    @get:Rule
    val compose = createComposeRule()

    private var left = 0

    private fun Navigation.send(event: NavigationEvent) = send(event) { left++ }

    @Test
    fun `it starts at today`() {
        assertEquals(Screen.Day(), Navigation().current)
    }

    @Test
    fun `it follows events, and keeps the home screen when the user leaves`() {
        val navigation = Navigation()
        navigation.send(NavigationEvent.ChooseDate(DATE))
        navigation.send(NavigationEvent.OpenTrack)
        assertEquals(Screen.Track, navigation.current)

        navigation.send(NavigationEvent.Back())
        assertEquals(0, left)

        navigation.send(NavigationEvent.Back())
        assertEquals(1, left)
        assertEquals(Screen.Day(DATE), navigation.current)
    }

    @Test
    fun `the stack survives the end of the process, with an open dialog`() {
        val restoration = StateRestorationTester(compose)
        lateinit var navigation: Navigation
        restoration.setContent { navigation = rememberNavigation() }
        compose.runOnIdle {
            navigation.send(NavigationEvent.ChooseDate(DATE))
            navigation.send(NavigationEvent.OpenRecord(RecordTarget.Stored(5)))
            navigation.send(NavigationEvent.AskToDelete)
        }
        val before = navigation

        restoration.emulateSavedInstanceStateRestore()

        compose.runOnIdle {
            assertNotSame(before, navigation)
            val form = Screen.RecordForm(RecordTarget.Stored(5), state = RecordFormState.CONFIRM_DELETE)
            assertEquals(listOf(Screen.Day(DATE), form), navigation.stack)
        }
    }
}
