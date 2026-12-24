package de.drehtuer.nexttimetracker.domain

import java.time.Duration

/** The store, clock and use cases of a test, spoken to by the names of activities and by local times of [DATE]. */
class TestTracker(startTime: String = "09:00:00") {
    val store = FakeTrackerStore()
    val clock = FakeClock("${DATE}T$startTime", BERLIN)
    val tracking = Tracking(store, clock)

    suspend fun addActivities(vararg names: String) = store.transaction {
        names.forEach { insertActivity(Activity(NOT_STORED, it, "blue", "star")) }
    }

    suspend fun settings(settings: Settings) = store.transaction { setSettings(settings) }

    fun id(name: String): Long = store.activities.single { it.name == name }.id

    fun at(time: String) = clock.setTo("${DATE}T$time")

    suspend fun select(name: String, time: String) {
        at(time)
        tracking.select(id(name))
    }

    /** Lets the undo time pass and commits, as `UndoTimer` does. */
    suspend fun waitForUndo() {
        clock.advance(Duration.ofSeconds(UndoTime.TEN_SECONDS.seconds))
        tracking.commitExpired()
    }

    /** The stored records in order of their start, such as "Work 09:00-12:00" or "Work 09:00-". */
    val stored: List<String> get() = describe(store.records)

    /** What a screen shows: [stored] with the pending selection applied. */
    val shown: List<String>
        get() = describe(
            Snapshot(store.activities, store.records, null, store.settings, store.pending).withPendingApplied().records,
        )

    private fun describe(records: List<TimeRecord>) = records.sortedBy { it.start }.map { record ->
        val name = store.activities.single { it.id == record.activityId }.name
        "$name ${time(record.start)}-${record.end?.let(::time).orEmpty()}"
    }

    private fun time(minute: Minute) = minute.toInstant().atZone(BERLIN).toLocalTime().toString()

    companion object {
        const val DATE = "2027-03-01"
    }
}
