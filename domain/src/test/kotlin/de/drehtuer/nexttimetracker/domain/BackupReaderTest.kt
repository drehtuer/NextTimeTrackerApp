package de.drehtuer.nexttimetracker.domain

import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import org.junit.jupiter.api.Test

/** The scenarios of the `data-import` spec about backup files. */
class BackupReaderTest {
    private val work = row("recordType", 1, "Work", "ic_work_24px", 6, 0, 0, "", 0)
    private val start = "2027-03-01T09:00"
    private val end = "2027-03-01T12:00"

    private fun row(vararg columns: Any) = columns.joinToString("\t")

    private fun millis(time: String, seconds: Int = 0) = minute(time).toInstant().toEpochMilli() + seconds * 1000

    /** [more] has the columns after the end: the comment and, in old files, a tag. */
    private fun record(
        id: Any = 1,
        activity: Any = 1,
        from: Any = millis(start),
        to: Any = millis(end),
        more: String = "",
    ) = row("record", id, activity, from, to, more)

    private fun read(vararg rows: String, lineEnd: String = "\n"): ImportFile =
        assertNotNull(readImportFile((listOf("app simple time tracker") + rows).joinToString(lineEnd), BERLIN))

    private val imported = ImportedRecord(1, minute(start), minute(end))

    @Test
    fun `activities and records are read`() {
        val file = read(work, record())

        val activity = ImportedActivity(1, "Work", ImportedLook("ic_work_24px", 6, null))
        assertEquals(ImportFile(listOf(activity), listOf(imported), ImportCounts(), BERLIN, false), file)
    }

    @Test
    fun `Windows line ends and a line end at the end change nothing`() {
        assertEquals(read(work, record()), read(work, record(), "", lineEnd = "\r\n"))
    }

    @Test
    fun `Activity without records`() {
        val file = read(row("recordType", 7, " Garden ", "🎸", 9, 0))

        assertEquals(listOf(ImportedActivity(7, "Garden", ImportedLook("🎸", 9, null))), file.activities)
        assertEquals(emptyList(), file.records)
    }

    @Test
    fun `Archived activity`() {
        val file = read(row("recordType", 1, "Sport", "", 6, 1), record())

        assertEquals(listOf(true), file.activities.map { it.archived })
        assertEquals(listOf(imported), file.records)
    }

    @Test
    fun `a mixed colour is read as a signed number`() {
        val file = read(row("recordType", 1, "Sport", "", 0, 0, 0, 0xFF0A7A70.toInt()))

        assertEquals(0xFF0A7A70.toInt(), file.activities.single().look?.mixedColour)
    }

    @Test
    fun `Newer version of SimpleTimeTracker`() {
        val rows = arrayOf("hologram\t1\t2", "", "$work\tnew\tcolumns", record(more = "\t\t\tnew"), "prefs\t1")

        assertEquals(read(work, record()), read(*rows))
    }

    @Test
    fun `missing columns of an activity get defaults`() {
        val file = read(row("recordType", 1, "Work"))

        assertEquals(listOf(ImportedActivity(1, "Work", ImportedLook("", null, null))), file.activities)
    }

    @Test
    fun `an activity without an ID or a name is left out, and one with a repeated ID as well`() {
        val file = read(work, row("recordType", "x", "A"), row("recordType", 2, " "), "recordType", work)

        assertEquals(listOf("Work"), file.activities.map { it.name })
    }

    @Test
    fun `records can stand before their activity`() {
        assertEquals(listOf(imported), read(record(), work).records)
    }

    @Test
    fun `records without an activity or with a nameless one cannot be read`() {
        val file = read(work, row("recordType", 2, ""), record(activity = 2), record(activity = 3), record())

        assertEquals(listOf(imported), file.records)
        assertEquals(ImportCounts(unreadable = 2), file.counts)
    }

    @Test
    fun `Damaged row`() {
        val damaged = arrayOf(
            record(from = "x"),
            record(to = ""),
            record(from = millis(end), to = millis(start)),
            "record\t1\t1",
            "record",
        )

        val file = read(work, *damaged, record())

        assertEquals(listOf(imported), file.records)
        assertEquals(ImportCounts(unreadable = damaged.size), file.counts)
    }

    @Test
    fun `Shorter than a minute`() {
        val file = read(
            work,
            record(from = millis(start, seconds = 5), to = millis(start, seconds = 50)),
            record(to = millis(start)),
            record(from = millis(start, seconds = 59), to = millis(end, seconds = 1)),
        )

        assertEquals(listOf(imported), file.records)
        assertEquals(ImportCounts(tooShort = 2), file.counts)
    }

    @Test
    fun `an end before the start cannot be read, also within a minute`() {
        val file = read(work, record(from = millis(start, seconds = 50), to = millis(start, seconds = 5)))

        assertEquals(ImportCounts(unreadable = 1), file.counts)
    }

    @Test
    fun `Comments and tags`() {
        val file = read(
            work,
            record(id = 1, more = "one"),
            record(id = 2, more = "two"),
            record(id = 3, more = " "),
            row("recordToRecordTag", 1, 8),
            row("recordToRecordTag", 1, 9),
            row("recordToRecordTag", 3, 8),
            row("recordToRecordTag", 99, 8),
            row("recordToRecordTag", 2),
        )

        assertEquals(ImportCounts(withComment = 2, withTags = 2), file.counts)
    }

    @Test
    fun `tags of old files stand in the record`() {
        val file = read(work, record(id = 1, more = "\t4"), record(id = 2, more = "\t0"), record(id = 3))

        assertEquals(ImportCounts(withTags = 1), file.counts)
    }

    @Test
    fun `a record without an ID is imported, but no tag belongs to it`() {
        val file = read(work, record(id = "x"), row("recordToRecordTag", "x", 8))

        assertEquals(listOf(imported), file.records)
        assertEquals(ImportCounts(), file.counts)
    }
}
