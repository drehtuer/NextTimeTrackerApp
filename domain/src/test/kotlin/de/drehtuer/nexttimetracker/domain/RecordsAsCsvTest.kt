package de.drehtuer.nexttimetracker.domain

import java.time.ZoneId
import kotlin.test.assertEquals
import org.junit.jupiter.api.Test

/** The scenarios of the `data-export` spec about the content of the file. */
class RecordsAsCsvTest {
    private val start = "\uFEFFActivity,Start,End,Minutes\r\n"

    private fun activity(id: Long, name: String, archived: Boolean = false) =
        Activity(id, name, "blue", "star", archived)

    private fun record(activityId: Long, from: String, to: String?) =
        TimeRecord(NOT_STORED, activityId, minute(from), to?.let { minute(it) }, BERLIN)

    /** The file with a single record of an activity with this [name]. */
    private fun export(name: String, from: String, to: String, zone: ZoneId = BERLIN) =
        recordsAsCsv(listOf(activity(1, name)), listOf(record(1, from, to)), zone)

    @Test
    fun `Records of a morning`() {
        val csv = recordsAsCsv(
            listOf(activity(1, "Work"), activity(2, "Lunch")),
            listOf(
                record(1, "2027-03-01T12:30", null),
                record(2, "2027-03-01T12:00", "2027-03-01T12:30"),
                record(1, "2027-03-01T09:00", "2027-03-01T12:00"),
            ),
            BERLIN,
        )

        val rows = "Work,2027-03-01 09:00,2027-03-01 12:00,180\r\nLunch,2027-03-01 12:00,2027-03-01 12:30,30\r\n"
        assertEquals(start + rows, csv)
    }

    @Test
    fun `records with the same start are in order of the name, and archived activities are included`() {
        val csv = recordsAsCsv(
            listOf(activity(1, "Travel"), activity(2, "reading", archived = true)),
            listOf(1L, 2L).map { record(it, "2027-03-01T08:00", "2027-03-01T09:00") },
            BERLIN,
        )

        val times = "2027-03-01 08:00,2027-03-01 09:00,60"
        assertEquals("${start}reading,$times\r\nTravel,$times\r\n", csv)
    }

    @Test
    fun `Record over midnight`() {
        val csv = export("Sleep", "2027-03-01T23:00", "2027-03-02T07:00")

        assertEquals("${start}Sleep,2027-03-01 23:00,2027-03-02 07:00,480\r\n", csv)
    }

    @Test
    fun `Clocks go back`() {
        val csv = export("Sleep", "2027-10-30T23:00", "2027-10-31T07:00")

        assertEquals("${start}Sleep,2027-10-30 23:00,2027-10-31 07:00,540\r\n", csv)
    }

    @Test
    fun `times are local in the given time zone, not in that of the record`() {
        val csv = export("Work", "2027-03-01T09:00", "2027-03-01T12:00", LONDON)

        assertEquals("${start}Work,2027-03-01 08:00,2027-03-01 11:00,180\r\n", csv)
    }

    @Test
    fun `Name with special characters`() {
        val csv = export("Work, \"office\"", "2027-03-01T09:00", "2027-03-01T12:00")

        assertEquals("$start\"Work, \"\"office\"\"\",2027-03-01 09:00,2027-03-01 12:00,180\r\n", csv)
    }

    @Test
    fun `Umlauts`() {
        val csv = export("Gärtnern", "2027-03-01T09:00", "2027-03-01T12:00")

        assertEquals("${start}Gärtnern,2027-03-01 09:00,2027-03-01 12:00,180\r\n", csv)
    }

    @Test
    fun `without finished records there is only the header`() {
        assertEquals(start, recordsAsCsv(emptyList(), emptyList(), BERLIN))
    }
}
