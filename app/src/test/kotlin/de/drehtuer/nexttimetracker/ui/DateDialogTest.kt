package de.drehtuer.nexttimetracker.ui

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DateDialogTest {
    @get:Rule
    val compose = createComposeRule()

    private val screen = TestScreen(compose)
    private val pressed = mutableListOf<String>()

    private fun show(onToday: (() -> Unit)?) = screen.show { _, _ ->
        DateDialog(
            title = "Choose a day",
            confirm = "Show day",
            date = LocalDate.parse("2027-02-15"),
            latest = LocalDate.parse("2027-03-01"),
            onChoose = { pressed += "$it" },
            onCancel = { pressed += "Cancel" },
            onToday = onToday,
        )
    }

    @Test
    fun `dates survive the way through the calendar`() {
        for (date in listOf("1969-12-31", "2027-03-01", "2027-10-31").map(LocalDate::parse)) {
            assertEquals(date, utcDateOf(date.toUtcMillis()))
        }
        assertEquals(LocalDate.parse("2027-03-01"), utcDateOf(LocalDate.parse("2027-03-02").toUtcMillis() - 1))
    }

    @Test
    fun `every button does what it says`() {
        show { pressed += "Today" }
        listOf("Today", "Cancel", "Show day").forEach(screen::click)
        assertEquals(listOf("Today", "Cancel", "2027-02-15"), pressed)
    }

    @Test
    fun `the buttons stand side by side`() {
        show {}
        val buttons = listOf("Today", "Cancel", "Show day").map { screen.text(it).getUnclippedBoundsInRoot() }
        buttons.zipWithNext { left, right -> assertTrue(left.right < right.left, "$left, $right") }
    }

    @Test
    fun `in a large font no button covers another`() {
        RuntimeEnvironment.setFontScale(2f)
        show {}
        val buttons = listOf("Today", "Cancel", "Show day").map { screen.text(it).getUnclippedBoundsInRoot() }
        for ((index, one) in buttons.withIndex()) {
            for (other in buttons.drop(index + 1)) {
                val besides = one.right <= other.left || other.right <= one.left
                val stacked = one.bottom <= other.top || other.bottom <= one.top
                assertTrue(besides || stacked, "$one, $other")
            }
        }
    }

    @Test
    fun `today is only offered if asked for`() {
        show(onToday = null)
        screen.hides("Today")
        screen.click("Cancel")
        assertEquals(listOf("Cancel"), pressed)
    }
}
