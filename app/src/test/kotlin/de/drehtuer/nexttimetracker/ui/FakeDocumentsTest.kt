package de.drehtuer.nexttimetracker.ui

import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** The fake keeps what [Documents] promises. */
class FakeDocumentsTest {
    private val documents = FakeDocuments()

    @Test
    fun `it reads what was added and what was written`() = runTest {
        documents.add("old", "a long text")
        assertEquals("a long text", documents.read("old") { it.readBytes().decodeToString() })
        assertEquals(5, documents.write("old") { it.write("short".encodeToByteArray()).let { 5 } })
        assertEquals("short", documents.read("old") { it.readBytes().decodeToString() })
    }

    @Test
    fun `it fails for an unknown file, and when it is full`() = runTest {
        assertFailsWith<IOException> { documents.read("gone") { } }
        documents.isFull = true
        assertFailsWith<IOException> { documents.write("new") { it.write("text".encodeToByteArray()) } }
        assertEquals("te", documents.files.getValue("new").decodeToString())
    }
}
