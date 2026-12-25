package de.drehtuer.nexttimetracker.domain

data class RecordsExport(
    /** The content of the file. */
    val csv: String,
    /** The number of records in it. */
    val records: Int,
)

/** Gives the finished records as a file for spreadsheets. Changes nothing. */
class Exporting(private val store: TrackerStore, private val clock: Clock) {
    /** Whether there is a finished record to export, with the pending selection applied. Reads no list of records. */
    suspend fun hasRecords(): Boolean = store.transaction {
        val ended = pendingSelection()?.let { changesOf(it, runningRecords(), settings().severalActivities).update }
        !ended.isNullOrEmpty() || activities().any { hasFinishedRecords(it.id) }
    }

    /** With the pending selection applied, which can still be undone afterwards. */
    suspend fun export(): RecordsExport = store.transaction {
        val shown = wholeSnapshot()
        val finished = shown.records.filterNot { it.running }
        RecordsExport(recordsAsCsv(shown.activities, finished, clock.zone()), finished.size)
    }
}
