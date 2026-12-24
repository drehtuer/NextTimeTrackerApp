package de.drehtuer.nexttimetracker.data.db

import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.Minute
import de.drehtuer.nexttimetracker.domain.PendingSelection
import de.drehtuer.nexttimetracker.domain.Settings
import de.drehtuer.nexttimetracker.domain.TimeRecord
import de.drehtuer.nexttimetracker.domain.UndoTime
import de.drehtuer.nexttimetracker.domain.nameKey
import java.time.Instant
import java.time.ZoneId

internal fun ActivityEntity.toDomain() = Activity(id, name, colour, icon, archived)

internal fun Activity.toEntity() = ActivityEntity(id, name, nameKey(name), colour, icon, archived)

internal fun RecordEntity.toDomain() =
    TimeRecord(id, activityId, Minute(startMinute), endMinute?.let(::Minute), ZoneId.of(zoneId))

internal fun TimeRecord.toEntity() = RecordEntity(id, activityId, start.value, end?.value, zone.id)

internal fun PendingSelectionEntity.toDomain() = PendingSelection(
    activityId = activityId,
    action = action,
    selectedAt = Instant.ofEpochMilli(selectedAtMs),
    expiresAt = Instant.ofEpochMilli(expiresAtMs),
    zone = ZoneId.of(zoneId),
)

internal fun PendingSelection.toEntity() = PendingSelectionEntity(
    activityId = activityId,
    action = action,
    selectedAtMs = selectedAt.toEpochMilli(),
    expiresAtMs = expiresAt.toEpochMilli(),
    zoneId = zone.id,
)

/** An undo time that this version does not offer becomes the default. */
internal fun SettingsEntity.toDomain() = Settings(
    severalActivities = severalActivities,
    undoTime = UndoTime.entries.find { it.seconds == undoSeconds } ?: Settings().undoTime,
)

internal fun Settings.toEntity() = SettingsEntity(severalActivities = severalActivities, undoSeconds = undoTime.seconds)
