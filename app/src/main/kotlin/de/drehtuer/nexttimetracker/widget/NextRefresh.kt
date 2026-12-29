package de.drehtuer.nexttimetracker.widget

import de.drehtuer.nexttimetracker.domain.Minute
import de.drehtuer.nexttimetracker.domain.PendingSelection
import java.time.Duration
import java.time.Instant

/**
 * When the widgets have to be drawn again although nothing is changed: at the end of the undo time, and with an
 * overview at the start of the next minute. Null if time alone changes nothing.
 */
fun nextRefresh(pending: PendingSelection?, hasOverview: Boolean, now: Instant): Instant? = listOfNotNull(
    pending?.let { if (it.isExpired(now)) now else it.expiresAt },
    (Minute.of(now).toInstant() + Duration.ofMinutes(1)).takeIf { hasOverview },
).minOrNull()
