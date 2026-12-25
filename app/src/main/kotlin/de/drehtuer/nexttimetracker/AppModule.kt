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
import de.drehtuer.nexttimetracker.ui.Documents
import de.drehtuer.nexttimetracker.ui.ScreenServices
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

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
    fun documents(@ApplicationContext context: Context): Documents = AndroidDocuments(context.contentResolver)

    @Provides
    fun tracking(store: TrackerStore, clock: Clock) = Tracking(store, clock)

    /** Its scope lives as long as the process, so that what the user decided is finished on any screen. */
    @Provides
    @Singleton
    fun screenServices(store: TrackerStore, clock: Clock, documents: Documents) =
        ScreenServices(store, clock, documents, CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate))

    @Provides
    fun undoTimer(store: TrackerStore, tracking: Tracking, clock: Clock) = UndoTimer(store, tracking, clock)
}
