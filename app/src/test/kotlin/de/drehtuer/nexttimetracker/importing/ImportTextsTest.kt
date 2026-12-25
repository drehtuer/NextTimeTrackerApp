package de.drehtuer.nexttimetracker.importing

import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.ImportCounts
import de.drehtuer.nexttimetracker.domain.ImportFile
import de.drehtuer.nexttimetracker.domain.ImportPlan
import de.drehtuer.nexttimetracker.domain.LONDON
import de.drehtuer.nexttimetracker.domain.NOT_STORED
import de.drehtuer.nexttimetracker.domain.PlanCounts
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.minute
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class ImportTextsTest {
    private val empty = ImportPlan(emptyList(), emptyList(), PlanCounts(), ImportCounts())

    private fun record(start: String, end: String) = TimeRecord(NOT_STORED, 1, minute(start), minute(end), BERLIN)

    @Test
    fun `every number is shown with its text, in the order of the spec`() {
        val plan = empty.copy(
            counts = PlanCounts(shortened = 1, covered = 2, merged = 3, timeOccursTwice = 4, inFuture = 6),
            fileCounts = ImportCounts(tooShort = 5, unreadable = 7, withComment = 12, withTags = 30),
        )
        val expected = listOf(
            CountRow("Shortened, time partly tracked already", 1),
            CountRow("Left out, time tracked already", 2),
            CountRow("Merged with a record of the same activity", 3),
            CountRow("Time occurs twice, may be an hour off", 4),
            CountRow("Shorter than a minute", 5),
            CountRow("In the future", 6),
            CountRow("Cannot be read", 7),
            CountRow("Comment is not imported", 12),
            CountRow("Tags are not imported", 30),
        )
        assertEquals(expected, notImportedRows(plan))
    }

    @Test
    fun `a number that is zero is not shown`() {
        assertEquals(emptyList(), notImportedRows(empty))
        assertEquals(
            listOf(CountRow("In the future", 1)),
            notImportedRows(empty.copy(counts = PlanCounts(inFuture = 1))),
        )
    }

    @Test
    fun `the period is from the first start to the last end, whatever the order is`() {
        val plan = empty.copy(
            records = listOf(
                record("2025-03-01T09:00", "2027-02-05T10:00"),
                record("2026-01-01T09:00", "2026-01-01T10:00"),
            ),
        )
        assertEquals("From 1 March 2025 to 5 February 2027", periodText(plan, BERLIN))
        assertNull(periodText(empty, BERLIN))
    }

    @Test
    fun `a record up to midnight does not reach the next day, in the time zone of the file`() {
        val plan = empty.copy(records = listOf(record("2027-03-01T00:00", "2027-03-02T00:00")))
        assertEquals("From 1 March 2027 to 1 March 2027", periodText(plan, BERLIN))
        assertEquals("From 28 February 2027 to 1 March 2027", periodText(plan, LONDON))
    }

    @Test
    fun `the time zone is only named if it matters`() {
        val file = ImportFile(emptyList(), emptyList(), ImportCounts(), BERLIN, hasLocalTimes = true)
        assertEquals("Times are read as local times in Europe/Berlin.", localTimesText(file))
        assertNull(localTimesText(file.copy(hasLocalTimes = false)))
    }

    @Test
    fun `every failure has its texts`() {
        assertEquals(
            listOf(
                FailureTexts("The file could not be read", "Choose it again in the settings."),
                FailureTexts("This file cannot be imported", "Choose a backup or CSV file from SimpleTimeTracker."),
                FailureTexts("The import failed.", "Nothing was changed."),
            ),
            ImportFailure.entries.map(::failureTexts),
        )
    }
}
