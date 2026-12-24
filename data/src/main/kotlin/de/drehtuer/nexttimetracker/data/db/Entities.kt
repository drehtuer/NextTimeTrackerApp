package de.drehtuer.nexttimetracker.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import de.drehtuer.nexttimetracker.domain.SelectionAction

/** The ID of the only row in a table that has just one. */
internal const val SINGLE_ROW_ID = 1

@Entity(tableName = "activity", indices = [Index("name_key", unique = true)])
internal data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    /** The name as it has to be unique: see `nameKey` in `:domain`. */
    @ColumnInfo(name = "name_key") val nameKey: String,
    val colour: String,
    val icon: String,
    val archived: Boolean,
)

/** The foreign key has no cascade, so an activity with records cannot be deleted. */
@Entity(
    tableName = "record",
    foreignKeys = [ForeignKey(ActivityEntity::class, parentColumns = ["id"], childColumns = ["activity_id"])],
    indices = [Index("activity_id"), Index("start_minute"), Index("end_minute")],
)
internal data class RecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    @ColumnInfo(name = "activity_id") val activityId: Long,
    @ColumnInfo(name = "start_minute") val startMinute: Long,
    /** Null while the record is running. */
    @ColumnInfo(name = "end_minute") val endMinute: Long?,
    @ColumnInfo(name = "zone_id") val zoneId: String,
)

@Entity(
    tableName = "pending_selection",
    foreignKeys = [ForeignKey(ActivityEntity::class, parentColumns = ["id"], childColumns = ["activity_id"])],
    indices = [Index("activity_id")],
)
internal data class PendingSelectionEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "activity_id") val activityId: Long,
    val action: SelectionAction,
    @ColumnInfo(name = "selected_at_ms") val selectedAtMs: Long,
    @ColumnInfo(name = "expires_at_ms") val expiresAtMs: Long,
    @ColumnInfo(name = "zone_id") val zoneId: String,
)

@Entity(tableName = "settings")
internal data class SettingsEntity(
    @PrimaryKey val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "several_activities") val severalActivities: Boolean,
    /** 0 is off. */
    @ColumnInfo(name = "undo_seconds") val undoSeconds: Long,
)
