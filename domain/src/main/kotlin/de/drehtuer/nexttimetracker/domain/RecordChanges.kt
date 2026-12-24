package de.drehtuer.nexttimetracker.domain

/** Changes to records. */
data class RecordChanges(
    val insert: List<TimeRecord> = emptyList(),
    val update: List<TimeRecord> = emptyList(),
    val delete: List<TimeRecord> = emptyList(),
)

suspend fun TrackerTransaction.write(changes: RecordChanges) {
    changes.delete.forEach { deleteRecord(it.id) }
    changes.update.forEach { updateRecord(it) }
    changes.insert.forEach { insertRecord(it) }
}
