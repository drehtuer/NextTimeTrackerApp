package de.drehtuer.nexttimetracker.domain

import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HEADER = listOf("Activity", "Start", "End", "Minutes")
private val LOCAL_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT)

/**
 * The finished ones of [records] as a CSV file for spreadsheets, with local times in [zone]. [activities] has to
 * contain the activity of each record.
 */
fun recordsAsCsv(activities: List<Activity>, records: List<TimeRecord>, zone: ZoneId): String {
    val names = activities.associate { it.id to it.name }
    val rows = records
        .mapNotNull { record ->
            record.end?.let { FinishedRecord(names.getValue(record.activityId), record.start, it) }
        }
        .sortedWith(compareBy({ it.start }, { nameKey(it.name) }))
        .map { listOf(it.name, localTime(it.start, zone), localTime(it.end, zone), "${it.end - it.start}") }
    return (listOf(HEADER) + rows).joinToString("", prefix = BYTE_ORDER_MARK, transform = ::csvRow)
}

private class FinishedRecord(val name: String, val start: Minute, val end: Minute)

private fun localTime(minute: Minute, zone: ZoneId) = LOCAL_TIME.format(minute.toInstant().atZone(zone))
