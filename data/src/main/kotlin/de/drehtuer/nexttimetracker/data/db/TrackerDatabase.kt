package de.drehtuer.nexttimetracker.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** All data of the app. The schema of every version is exported to `data/schemas/`. */
@Database(
    entities = [
        ActivityEntity::class,
        RecordEntity::class,
        PendingSelectionEntity::class,
        SettingsEntity::class,
    ],
    version = 1,
)
internal abstract class TrackerDatabase : RoomDatabase() {
    abstract fun activities(): ActivityDao

    abstract fun records(): RecordDao

    abstract fun state(): StateDao

    companion object {
        const val NAME = "nexttimetracker.db"

        fun open(context: Context): TrackerDatabase =
            Room.databaseBuilder(context, TrackerDatabase::class.java, NAME).build()
    }
}
