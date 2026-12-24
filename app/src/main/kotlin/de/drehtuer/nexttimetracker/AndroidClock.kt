package de.drehtuer.nexttimetracker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import de.drehtuer.nexttimetracker.domain.Clock
import de.drehtuer.nexttimetracker.domain.ClockReading
import de.drehtuer.nexttimetracker.domain.moment
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

/** The clock of the phone. Android itself says when a minute begins, and when the time or the time zone is changed. */
class AndroidClock(
    private val context: Context,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
) : Clock {
    override fun now(): Instant = Instant.ofEpochMilli(currentTimeMillis())

    override fun zone(): ZoneId = ZoneId.systemDefault()

    override val changes: Flow<ClockReading> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(reading())
            }
        }
        context.registerReceiver(receiver, CHANGES, Context.RECEIVER_NOT_EXPORTED)
        // After registering, so that no change in between is missed.
        trySend(reading())
        awaitClose { context.unregisterReceiver(receiver) }
    }.conflate().distinctUntilChanged()

    private fun reading() = moment().let { ClockReading(it.minute, it.zone) }

    private companion object {
        val CHANGES = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
    }
}
