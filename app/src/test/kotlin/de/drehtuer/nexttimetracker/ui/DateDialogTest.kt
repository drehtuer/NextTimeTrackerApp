package de.drehtuer.nexttimetracker.ui

import java.time.LocalDate
import kotlin.test.assertEquals
import org.junit.Test

class DateDialogTest {
    @Test
    fun `dates survive the way through the calendar`() {
        for (date in listOf("1969-12-31", "2027-03-01", "2027-10-31").map(LocalDate::parse)) {
            assertEquals(date, utcDateOf(date.toUtcMillis()))
        }
        assertEquals(LocalDate.parse("2027-03-01"), utcDateOf(LocalDate.parse("2027-03-02").toUtcMillis() - 1))
    }
}
