package de.drehtuer.nexttimetracker.ui

import java.io.InputStream
import java.io.OutputStream

/**
 * The files that the user chooses in Android's file picker, by the address that it gives. The stream is only open
 * while `use` runs, which is on a background thread. A file that cannot be opened, read or written is an
 * [java.io.IOException].
 */
interface Documents {
    suspend fun <T> read(address: String, use: (InputStream) -> T): T

    /** Replaces what is in the file. If this fails, a part of the new content may be left in it. */
    suspend fun <T> write(address: String, use: (OutputStream) -> T): T
}
