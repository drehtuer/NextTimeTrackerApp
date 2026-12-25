package de.drehtuer.nexttimetracker.settings

import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.ui.ScreenServices
import java.io.IOException
import java.io.Serializable

/** The number of [records] that were written, or null if this failed. Kept in the saved state of the settings. */
data class ExportResult(val records: Int?) : Serializable {
    private companion object {
        const val serialVersionUID = 1L
    }
}

/** Writes all finished records to the file at [address]. */
suspend fun exportTo(address: String, services: ScreenServices): ExportResult {
    val export = services.exporting.export()
    return try {
        services.documents.write(address) { it.write(export.csv.encodeToByteArray()) }
        ExportResult(export.records)
    } catch (ignored: IOException) {
        ExportResult(null)
    }
}

/** What the file picker suggests, such as "NextTimeTracker-2027-03-01.csv". */
fun exportName(now: ClockReading): String =
    "NextTimeTracker-${now.minute.toInstant().atZone(now.zone).toLocalDate()}.csv"
