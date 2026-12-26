package de.drehtuer.nexttimetracker.navigation

import kotlin.test.assertEquals
import org.junit.Test

class SavedStackTest {
    @Test
    fun `every possible stack is the same after saving and restoring`() {
        for (stack in reachable()) {
            assertEquals(stack, stackOf(stack.toText()))
        }
    }

    @Test
    fun `text that is unknown leads to the start`() {
        val unknown = listOf(
            "",
            "calendar",
            "day yesterday",
            "track",
            "day\nrecord",
            "day\nrecord EDITING gone 5",
            "day\nrecord EDITING stored",
            "day\nrecord EDITING new 100",
            "day\nrecord SLEEPING new",
            "day\nactivity EDITING seven",
            "day\nsettings\nimport",
            "day\nstatistics",
            "day\nstatistics DECADE",
            "day\nstatistics WEEK monday",
            "day\nstatistics range 2027-03-01",
            "day\nstatistics range 2027-03-02 2027-03-01",
        )

        for (text in unknown) {
            assertEquals(START, stackOf(text), text)
        }
    }
}
