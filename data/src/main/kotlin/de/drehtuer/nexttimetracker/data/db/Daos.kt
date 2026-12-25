package de.drehtuer.nexttimetracker.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert

@Dao
internal interface ActivityDao {
    @Query("SELECT * FROM activity")
    suspend fun all(): List<ActivityEntity>

    @Insert
    suspend fun insert(entity: ActivityEntity): Long

    @Update
    suspend fun update(entity: ActivityEntity)

    @Query("DELETE FROM activity WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
internal interface RecordDao {
    /** The same condition as `TimeRecord.touches` in `:domain`. */
    @Query(
        "SELECT * FROM record WHERE start_minute < :endMinute AND (end_minute IS NULL OR end_minute > :startMinute)",
    )
    suspend fun touching(startMinute: Long, endMinute: Long): List<RecordEntity>

    @Query("SELECT * FROM record WHERE end_minute IS NULL")
    suspend fun running(): List<RecordEntity>

    @Query("SELECT * FROM record WHERE id = :id")
    suspend fun find(id: Long): RecordEntity?

    @Query("SELECT EXISTS (SELECT 1 FROM record WHERE activity_id = :activityId)")
    suspend fun existsFor(activityId: Long): Boolean

    @Query("SELECT EXISTS (SELECT 1 FROM record WHERE activity_id = :activityId AND end_minute IS NOT NULL)")
    suspend fun finishedExistsFor(activityId: Long): Boolean

    @Query("SELECT MIN(start_minute) FROM record")
    suspend fun firstStart(): Long?

    @Insert
    suspend fun insert(entity: RecordEntity): Long

    @Insert
    suspend fun insertAll(entities: List<RecordEntity>)

    @Update
    suspend fun update(entity: RecordEntity)

    @Query("DELETE FROM record WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
internal interface StateDao {
    @Query("SELECT * FROM settings WHERE id = $SINGLE_ROW_ID")
    suspend fun settings(): SettingsEntity?

    @Upsert
    suspend fun save(entity: SettingsEntity)

    @Query("SELECT * FROM pending_selection WHERE id = $SINGLE_ROW_ID")
    suspend fun pendingSelection(): PendingSelectionEntity?

    @Upsert
    suspend fun save(entity: PendingSelectionEntity)

    @Query("DELETE FROM pending_selection")
    suspend fun deletePendingSelection()
}
