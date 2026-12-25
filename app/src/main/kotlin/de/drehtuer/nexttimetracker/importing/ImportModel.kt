package de.drehtuer.nexttimetracker.importing

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import de.drehtuer.nexttimetracker.domain.ImportData
import de.drehtuer.nexttimetracker.domain.ImportPlan
import de.drehtuer.nexttimetracker.domain.ImportResult
import de.drehtuer.nexttimetracker.domain.readImportFile
import de.drehtuer.nexttimetracker.ui.ScreenServices
import java.io.IOException
import java.io.InputStream
import java.time.ZoneId

/** The states are drawn in docs/architecture.adoc, "Inside the import screen". */
sealed interface ImportState {
    data object Reading : ImportState

    data class Preview(
        val data: ImportData,
        val plan: ImportPlan,
        /** The user has confirmed another plan before, but the records have changed since. */
        val hasChanged: Boolean = false,
    ) : ImportState

    data object Importing : ImportState

    /** With the numbers of what was added. */
    data class Done(val records: Int, val activities: Int) : ImportState

    data class Failed(val reason: ImportFailure) : ImportState
}

enum class ImportFailure { UNREADABLE, OTHER_KIND, NOT_WRITTEN }

/** One import, from reading the file to its result. An event that the current state does not know changes nothing. */
class ImportModel(private val services: ScreenServices, state: ImportState = ImportState.Reading) {
    var state: ImportState by mutableStateOf(state)
        private set

    /** Reads the file at [address] and plans its import. */
    suspend fun read(address: String) {
        if (state != ImportState.Reading) return
        val zone = services.clock.zone()
        state = try {
            val data = services.documents.read(address) { readImportData(it, zone) }
            if (data == null) {
                ImportState.Failed(ImportFailure.OTHER_KIND)
            } else {
                ImportState.Preview(data, services.importing.plan(data))
            }
        } catch (ignored: IOException) {
            ImportState.Failed(ImportFailure.UNREADABLE)
        }
    }

    /** Imports what the preview shows. Must not be interrupted when the user leaves the screen. */
    suspend fun confirm() {
        val preview = state as? ImportState.Preview ?: return
        if (preview.plan.isEmpty) return
        state = ImportState.Importing
        state = resultOf(preview)
    }

    // The database reports a failure with exceptions of several libraries. Whichever it is, nothing was written.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun resultOf(preview: ImportState.Preview): ImportState = try {
        when (val result = services.importing.run(preview.data, preview.plan)) {
            ImportResult.Imported -> ImportState.Done(preview.plan.records.size, preview.plan.newActivities.size)
            is ImportResult.PlanChanged -> ImportState.Preview(preview.data, result.plan, hasChanged = true)
        }
    } catch (ignored: RuntimeException) {
        ImportState.Failed(ImportFailure.NOT_WRITTEN)
    }

    companion object {
        /** Keeps only the numbers of a finished import. In every other state, a new model reads the file again. */
        fun saver(services: ScreenServices) = Saver<ImportModel, List<Int>>(
            save = { model -> (model.state as? ImportState.Done)?.let { listOf(it.records, it.activities) } },
            restore = { (records, activities) -> ImportModel(services, ImportState.Done(records, activities)) },
        )
    }
}

/** A text has no zero byte, but a photo or a video has one soon. */
private const val BYTES_TO_CHECK = 8192

/** Null if the file is something else than a file of SimpleTimeTracker. One that is no text is not read to its end. */
internal fun readImportData(stream: InputStream, zone: ZoneId): ImportData? {
    val start = stream.readNBytes(BYTES_TO_CHECK)
    if (0 in start) return null
    val text = (start + stream.readBytes()).decodeToString()
    return readImportFile(text, zone)?.let(::matchLooks)
}
