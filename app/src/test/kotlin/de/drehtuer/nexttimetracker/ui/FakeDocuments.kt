package de.drehtuer.nexttimetracker.ui

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CompletableDeferred

/** Files in memory, by their address. One that is not in [files] cannot be read, but can be written. */
class FakeDocuments : Documents {
    val files = mutableMapOf<String, ByteArray>()

    /** Whether writing fails, after a part of the file was written. */
    var isFull = false

    /** Reading and writing wait for this. */
    var gate = CompletableDeferred(Unit)

    fun add(address: String, text: String) {
        files[address] = text.encodeToByteArray()
    }

    override suspend fun <T> read(address: String, use: (InputStream) -> T): T {
        gate.await()
        val content = files[address] ?: throw IOException("no file $address")
        return content.inputStream().use(use)
    }

    override suspend fun <T> write(address: String, use: (OutputStream) -> T): T {
        gate.await()
        val written = ByteArrayOutputStream()
        val result = use(written)
        val content = written.toByteArray()
        files[address] = if (isFull) content.copyOf(content.size / 2) else content
        if (isFull) throw IOException("no space left")
        return result
    }
}
