package de.drehtuer.nexttimetracker.statistics

import de.drehtuer.nexttimetracker.domain.DateRange
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

/** The scenarios of the `statistics` spec under "Choose a range" and "Limits of a range". */
class RangeDraftTest {
    private val today = day(17)

    private fun day(day: Int, month: Int = 3) = LocalDate.of(2027, month, day)

    private fun draft(first: LocalDate, last: LocalDate) = RangeDraft.of(DateRange(first, last), today)

    @Test
    fun `From the current month to a range`() {
        assertEquals(RangeDraft(day(1), today, today), draft(day(1), day(31)))
        assertEquals(RangeDraft(day(1, 2), day(28, 2), today), draft(day(1, 2), day(28, 2)))
    }

    @Test
    fun `First day after the last`() {
        val draft = draft(day(1, 2), day(17, 2)).choose(day(20, 2))
        assertNull(draft.last)
        assertNull(draft.choice)
        assertNull(draft.chosen)
        assertEquals(PeriodChoice.Range(DateRange(day(20, 2), day(28, 2))), draft.choose(day(28, 2)).choice)
    }

    @Test
    fun `the first day leads on to the last one, which stays if it can`() {
        val draft = draft(day(1), day(10))
        assertEquals(day(1), draft.chosen)
        for (first in listOf(day(5), day(10))) {
            val next = draft.choose(first)
            assertTrue(next.choosesLast)
            assertEquals(day(10), next.chosen)
            assertEquals(PeriodChoice.Range(DateRange(first, day(10))), next.choice)
        }
    }

    @Test
    fun `Range in the future, and last day before the first`() {
        val first = draft(day(9), day(14))
        assertTrue(first.canChoose(day(1)) && first.canChoose(today))
        assertFalse(first.canChoose(day(18)))
        val last = first.copy(choosesLast = true)
        assertEquals((9..17).toList(), (1..31).filter { last.canChoose(day(it)) })
    }

    @Test
    fun `it is kept with an empty last day too`() {
        val draft = draft(day(1), day(10))
        for (state in listOf(draft, draft.choose(day(12)), draft.choose(day(2)))) {
            assertEquals(state, RangeDraft.ofSaved(state.toSaved()))
        }
    }
}
