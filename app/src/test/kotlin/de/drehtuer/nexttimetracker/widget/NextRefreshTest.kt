package de.drehtuer.nexttimetracker.widget

import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.PendingSelection
import de.drehtuer.nexttimetracker.domain.SelectionAction
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class NextRefreshTest {
    private fun at(time: String): Instant = Instant.parse("2027-03-01T${time}Z")

    private fun pending(from: String, until: String) =
        PendingSelection(1, SelectionAction.START, at(from), at(until), BERLIN)

    @Test
    fun `without a selection and an overview there is none`() {
        assertNull(nextRefresh(null, hasOverview = false, at("09:00:10")))
    }

    @Test
    fun `an overview is drawn again when the next minute starts`() {
        assertEquals(at("09:01:00"), nextRefresh(null, hasOverview = true, at("09:00:10")))
        assertEquals(at("09:01:00"), nextRefresh(null, hasOverview = true, at("09:00:00")))
    }

    @Test
    fun `undo disappears when its time is over`() {
        val pending = pending("09:00:10", "09:00:15")
        assertEquals(at("09:00:15"), nextRefresh(pending, hasOverview = false, at("09:00:11")))
        assertEquals(at("09:00:15"), nextRefresh(pending, hasOverview = true, at("09:00:11")))
    }

    @Test
    fun `the next minute can start before the undo time is over`() {
        val pending = pending("09:00:58", "09:01:03")
        assertEquals(at("09:01:00"), nextRefresh(pending, hasOverview = true, at("09:00:59")))
        assertEquals(at("09:01:03"), nextRefresh(pending, hasOverview = false, at("09:00:59")))
    }

    @Test
    fun `an expired selection is due at once, also after the clock was set back`() {
        val pending = pending("09:00:10", "09:00:15")
        for (hasOverview in listOf(false, true)) {
            assertEquals(at("09:00:20"), nextRefresh(pending, hasOverview, at("09:00:20")))
            assertEquals(at("08:00:00"), nextRefresh(pending, hasOverview, at("08:00:00")))
        }
    }
}
