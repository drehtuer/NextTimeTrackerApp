package de.drehtuer.nexttimetracker.domain

import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.jupiter.api.Test

/** Recognising the format of a file. */
class ImportFileTest {
    private val header = "activity name,time started,time ended"
    private val row = "Work,2027-03-01 09:00:00,2027-03-01 12:00:00"

    private fun read(text: String) = readImportFile(text, BERLIN)

    @Test
    fun `Renamed backup`() {
        val activity = "recordType\t1\tWork"

        listOf("\n", "\r\n").forEach { end ->
            assertEquals("Work", read("app simple time tracker$end$activity")?.activities?.single()?.name)
            assertEquals("Work", read("\uFEFFapp simple time tracker$end$activity")?.activities?.single()?.name)
        }
        assertEquals(emptyList(), read("app simple time tracker")?.activities)
    }

    @Test
    fun `a file whose first line only begins like a backup is none`() {
        assertNull(read("app simple time tracker 2\nrecordType\t1\tWork"))
    }

    @Test
    fun `a CSV file is recognised with and without a header`() {
        assertEquals(1, read("$header\n$row")?.records?.size)
        assertEquals(1, read(row)?.records?.size)
    }

    @Test
    fun `a CSV file needs a header or a record that can be read`() {
        assertEquals(ImportCounts(), assertNotNull(read(header)).counts)
        assertEquals(ImportCounts(unreadable = 1), assertNotNull(read("$header\ndamaged")).counts)
        assertEquals(ImportCounts(unreadable = 1), assertNotNull(read("damaged\n$row")).counts)
        assertEquals(
            ImportCounts(tooShort = 1),
            assertNotNull(read("Work,2027-03-01 09:00:00,2027-03-01 09:00:00")).counts,
        )
        assertNull(read("name,from,to\nWork,9,12"))
    }

    @Test
    fun `an empty file is of another kind`() {
        listOf("", "\uFEFF", "\n\n").forEach { assertNull(read(it)) }
    }

    @Test
    fun `Another kind of file`() {
        val photo = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()) + Random(1).nextBytes(100_000)

        assertNull(read(photo.decodeToString()))
    }

    @Test
    fun `the app's own export is of another kind`() {
        val record = TimeRecord(1, 1, minute("2027-03-01T09:00"), minute("2027-03-01T12:00"), BERLIN)

        assertNull(read(recordsAsCsv(listOf(Activity(1, "Work", "blue", "work")), listOf(record), BERLIN)))
    }
}
