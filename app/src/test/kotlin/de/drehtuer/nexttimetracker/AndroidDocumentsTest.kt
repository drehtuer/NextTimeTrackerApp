package de.drehtuer.nexttimetracker

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Looper
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AndroidDocumentsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val resolver = ApplicationProvider.getApplicationContext<Context>().contentResolver
    private val documents = AndroidDocuments(resolver)
    private lateinit var file: File

    @Before
    fun setUp() {
        file = folder.newFile("records.csv")
        TestProvider.folder = folder.root
        Robolectric.setupContentProvider(TestProvider::class.java, "test")
    }

    private fun address(name: String = file.name) = "content://test/$name"

    private fun readText(address: String) = runBlocking { documents.read(address) { it.readBytes().decodeToString() } }

    private fun writeText(address: String, text: String) =
        runBlocking { documents.write(address) { it.write(text.encodeToByteArray()) } }

    @Test
    fun `it reads a file and gives the result`() {
        file.writeText("Gärtnern")
        assertEquals("Gärtnern", readText(address()))
    }

    @Test
    fun `it writes a file`() {
        writeText(address(), "Gärtnern")
        assertEquals("Gärtnern", file.readText())
    }

    @Test
    fun `nothing is left of a longer file that is replaced`() {
        file.writeText("a much longer text than the new one")
        writeText(address(), "short")
        assertEquals("short", file.readText())
    }

    @Test
    fun `a file that cannot be opened is an IOException`() {
        for (name in listOf("gone/file", "forbidden")) {
            assertFailsWith<IOException>(name) { readText(address(name)) }
            assertFailsWith<IOException>(name) { writeText(address(name), "text") }
        }
    }

    @Test
    fun `an app that gives no stream is an IOException`() {
        assertFailsWith<IOException> { readText(address("nothing")) }
        assertFailsWith<IOException> { writeText(address("nothing"), "text") }
    }

    @Test
    fun `streams are used off the main thread, and closed after that`() = runBlocking {
        assertEquals(Looper.getMainLooper().thread, Thread.currentThread())
        val read = documents.read(address()) { it to Looper.getMainLooper().isCurrentThread }
        val written = documents.write(address()) { it to Looper.getMainLooper().isCurrentThread }
        assertFalse(read.second)
        assertFalse(written.second)
        assertFailsWith<IOException> { read.first.read() }
        assertFailsWith<IOException> { written.first.write(1) }
        Unit
    }

    @Test
    fun `an error while a file is used reaches the caller`() {
        val failure = assertFailsWith<IOException> {
            runBlocking { documents.read(address()) { throw IOException("x") } }
        }
        assertEquals("x", failure.message)
    }
}

/** Stands for the app that has the files. */
class TestProvider : ContentProvider() {
    override fun onCreate() = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? = when (val name = uri.path!!.drop(1)) {
        "forbidden" -> throw SecurityException("no access")
        "nothing" -> null
        else -> ParcelFileDescriptor.open(File(folder, name), ParcelFileDescriptor.parseMode(mode))
    }

    override fun query(uri: Uri, columns: Array<String>?, where: String?, values: Array<String>?, order: String?) =
        null as Cursor?

    override fun getType(uri: Uri) = null

    override fun insert(uri: Uri, values: ContentValues?) = null

    override fun update(uri: Uri, values: ContentValues?, where: String?, arguments: Array<String>?) = 0

    override fun delete(uri: Uri, where: String?, arguments: Array<String>?) = 0

    companion object {
        lateinit var folder: File
    }
}
