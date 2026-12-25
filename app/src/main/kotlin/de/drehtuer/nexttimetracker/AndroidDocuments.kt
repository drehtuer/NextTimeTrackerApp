package de.drehtuer.nexttimetracker

import android.content.ContentResolver
import android.net.Uri
import androidx.core.net.toUri
import de.drehtuer.nexttimetracker.ui.Documents
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Files of the Storage Access Framework, which need no permission. */
class AndroidDocuments(
    private val resolver: ContentResolver,
    private val background: CoroutineDispatcher = Dispatchers.IO,
) : Documents {
    override suspend fun <T> read(address: String, use: (InputStream) -> T): T =
        withContext(background) { open(address, resolver::openInputStream).use(use) }

    // "t" cuts off what is left of a longer file.
    override suspend fun <T> write(address: String, use: (OutputStream) -> T): T =
        withContext(background) { open(address) { resolver.openOutputStream(it, "wt") }.use(use) }

    // The file belongs to another app, which can pass on any of its exceptions. Lost access is a SecurityException.
    @Suppress("TooGenericExceptionCaught")
    private fun <S : Closeable> open(address: String, open: (Uri) -> S?): S {
        val stream = try {
            open(address.toUri())
        } catch (failure: RuntimeException) {
            throw IOException("Cannot open the file", failure)
        }
        return stream ?: throw IOException("The app that has the file does not answer")
    }
}
