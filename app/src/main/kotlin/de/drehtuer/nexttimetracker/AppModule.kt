package de.drehtuer.nexttimetracker

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.drehtuer.nexttimetracker.data.openTrackerStore
import de.drehtuer.nexttimetracker.domain.Clock
import de.drehtuer.nexttimetracker.domain.TrackerStore
import de.drehtuer.nexttimetracker.domain.Tracking
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun store(@ApplicationContext context: Context): TrackerStore = openTrackerStore(context)

    @Provides
    @Singleton
    fun clock(@ApplicationContext context: Context): Clock = AndroidClock(context)

    @Provides
    fun tracking(store: TrackerStore, clock: Clock) = Tracking(store, clock)

    @Provides
    fun undoTimer(store: TrackerStore, tracking: Tracking, clock: Clock) = UndoTimer(store, tracking, clock)
}
