package de.drehtuer.nexttimetracker.domain

import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

/** The scenarios of the `data-import` spec about CSV files. */
class CsvRecordReaderTest {
    private val header =
        "activity name,time started,time ended,comment,categories,record tags,duration,duration minutes"

    private fun read(vararg rows: String, zone: ZoneId = BERLIN): ImportFile =
        assertNotNull(readImportFile((listOf(header) + rows).joinToString("\n"), zone))

    /** The records such as "Work 2027-03-01T09:00 180", with their start in Berlin and their minutes. */
    private fun ImportFile.described() = records.map { record ->
        val name = activities.single { it.id == record.activityId }.name
        "$name ${record.start.toInstant().atZone(BERLIN).toLocalDateTime()} ${record.end - record.start}"
    }

    @Test
    fun `Name with a comma`() {
        val file = read("\"Work, office\",2027-03-01 09:00:00,2027-03-01 12:00:00")

        assertEquals(listOf("Work, office 2027-03-01T09:00 180"), file.described())
        assertEquals(listOf(null), file.activities.map { it.look })
    }

    @Test
    fun `Header row`() {
        val row = "Work,2027-03-01 09:00:00,2027-03-01 12:00:00"

        assertEquals(ImportCounts(), read(row).counts)
        assertEquals(read(row), readImportFile("\uFEFF$header\r\n$row\r\n\r\n", BERLIN))
        assertEquals(read(row), readImportFile(row, BERLIN))
    }

    @Test
    fun `an activity is listed once, and names are compared as they are`() {
        val times = "2027-03-01 09:00:00,2027-03-01 12:00:00"

        val file = read("Sport,$times", " Sport ,$times", "sport,$times")

        assertEquals(listOf("Sport", "sport"), file.activities.map { it.name })
        assertEquals(3, file.records.size)
    }

    @Test
    fun `Time zone shown`() {
        assertTrue(read("Work,2027-03-01 09:00:00,2027-03-01 12:00:00").hasLocalTimes)
        assertTrue(read("Work,2027-03-01T08:00:00Z,2027-03-01 12:00:00").hasLocalTimes)
        assertFalse(read("Work,2027-03-01T08:00:00Z,2027-03-01T09:00:00Z").hasLocalTimes)
    }

    @Test
    fun `Times with an offset`() {
        val file = read(
            "Work,2027-03-01T08:00:00Z,2027-03-01T09:00:00Z",
            "Work,2027-03-01T09:00:00+01:00,2027-03-01T10:00:00+01:00",
        )

        assertEquals(List(2) { "Work 2027-03-01T09:00 60" }, file.described())
    }

    @Test
    fun `local times are taken in the given time zone`() {
        val file = read("Work,2027-03-01 09:00:00,2027-03-01 12:00:00", zone = LONDON)

        assertEquals(listOf("Work 2027-03-01T10:00 180"), file.described())
        assertEquals(LONDON, file.zone)
    }

    @Test
    fun `Time occurs twice`() {
        val file = read("Sleep,2027-10-31 01:30:00,2027-10-31 02:30:00")

        assertEquals(listOf("Sleep 2027-10-31T01:30 60"), file.described())
        assertTrue(file.records.single().timeOccursTwice)
    }

    @Test
    fun `a start that occurs twice is the first one`() {
        val file = read("Sleep,2027-10-31 02:30:00,2027-10-31 03:30:00")

        assertEquals(listOf("Sleep 2027-10-31T02:30 120"), file.described())
        assertTrue(file.records.single().timeOccursTwice)
    }

    @Test
    fun `End only fits the second occurrence`() {
        val file = read("Sleep,2027-10-31 02:45:00,2027-10-31 02:15:00")

        assertEquals(listOf("Sleep 2027-10-31T02:45 30"), file.described())
        assertTrue(file.records.single().timeOccursTwice)
    }

    @Test
    fun `times that occur once are not marked`() {
        val file = read(
            "Sleep,2027-10-31 01:30:00,2027-10-31 03:30:00",
            "Sleep,2027-10-31T02:30:00+02:00,2027-10-31T02:30:00+01:00",
        )

        assertEquals(listOf(false, false), file.records.map { it.timeOccursTwice })
        assertEquals(listOf(180L, 60L), file.records.map { it.end - it.start })
    }

    @Test
    fun `Time does not exist`() {
        val file = read(
            "Sleep,2027-03-28 02:30:00,2027-03-28 04:00:00",
            "Sleep,2027-03-28 01:00:00,2027-03-28 02:30:00",
        )

        assertEquals(emptyList(), file.records)
        assertEquals(ImportCounts(unreadable = 2), file.counts)
    }

    @Test
    fun `Records that follow each other`() {
        val file = read(
            "Work,2027-03-01 09:00:20,2027-03-01 12:00:40",
            "Lunch,2027-03-01 12:00:40,2027-03-01 12:30:10",
        )

        assertEquals(listOf("Work 2027-03-01T09:00 180", "Lunch 2027-03-01T12:00 30"), file.described())
    }

    @Test
    fun `Shorter than a minute`() {
        val file = read("Sport,2027-03-01 10:00:05,2027-03-01 10:00:50")

        assertEquals(emptyList(), file.records)
        assertEquals(ImportCounts(tooShort = 1), file.counts)
    }

    @Test
    fun `Damaged row`() {
        val damaged = arrayOf(
            "A,yesterday,2027-03-01 12:00:00",
            "B,2027-02-30 09:00:00,2027-03-01 12:00:00",
            "C,2027-03-01 09:00:00",
            "D",
            "E,2027-03-01 12:00:00,2027-03-01 09:00:00",
            "F,2027-03-01T25:00:00Z,2027-03-01 12:00:00",
            "G,2027-03-01 09:00,2027-03-01 12:00",
            " ,2027-03-01 09:00:00,2027-03-01 12:00:00",
        )

        val file = read(*damaged, "Work,2027-03-01 09:00:00,2027-03-01 12:00:00")

        assertEquals(listOf("Work 2027-03-01T09:00 180"), file.described())
        assertEquals(listOf("Work"), file.activities.map { it.name })
        assertEquals(ImportCounts(unreadable = damaged.size), file.counts)
    }

    @Test
    fun `an unclosed quote only affects its own row`() {
        val file = read(
            "Work,2027-03-01 09:00:00,2027-03-01 12:00:00,\"open",
            "Lunch,2027-03-01 12:00:00,2027-03-01 12:30:00",
        )

        assertEquals(listOf("Work 2027-03-01T09:00 180", "Lunch 2027-03-01T12:00 30"), file.described())
    }

    @Test
    fun `Comments and tags`() {
        val times = "2027-03-01 09:00:00,2027-03-01 12:00:00"

        val file = read(
            "Work,$times,\"two\nlines\",Job,Tag,3:00:00,180",
            "Work,$times,,Job,\"A, B\",3:00:00,180",
            "Work,$times,,Job,,3:00:00,180",
            "Work,$times, ,Job, ,3:00:00,180",
        )

        assertEquals(ImportCounts(withComment = 1, withTags = 2), file.counts)
    }
}
