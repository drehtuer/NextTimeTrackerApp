package de.drehtuer.nexttimetracker.activities

import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.ActivityUse
import de.drehtuer.nexttimetracker.domain.NameProblem
import kotlin.test.assertEquals
import org.junit.Test

class ActivityTextsTest {
    private val sport = Activity(1, "Sport", "green", "running")

    @Test
    fun `every rejected name has its text`() {
        val expected = mapOf(
            NameProblem.EMPTY to "Enter a name.",
            NameProblem.TAKEN to "There is already an activity with this name.",
            NameProblem.TAKEN_BY_ARCHIVED to
                "An archived activity has this name. You can restore it under Activities.",
            NameProblem.RESERVED to
                "“Untracked” is used for time without an activity. Choose another name.",
        )
        assertEquals(expected, NameProblem.entries.associateWith(::nameProblemText))
    }

    @Test
    fun `the note says why an activity cannot be deleted`() {
        val expected = mapOf(
            ActivityUse.NONE to null,
            ActivityUse.RUNNING to "Sport is running, so it can be archived but not deleted.",
            ActivityUse.RECORDED to "Sport has records, so it can be archived but not deleted.",
        )
        assertEquals(expected, ActivityUse.entries.associateWith { activityNote(sport, it) })
    }

    @Test
    fun `the note says that an activity is archived`() {
        val archived = sport.copy(archived = true)
        assertEquals("Sport is archived.", activityNote(archived, ActivityUse.NONE))
        assertEquals(
            "Sport is archived. It has records, so it cannot be deleted.",
            activityNote(archived, ActivityUse.RECORDED),
        )
    }
}
