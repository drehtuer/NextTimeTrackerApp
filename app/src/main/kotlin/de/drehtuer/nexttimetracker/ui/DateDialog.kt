package de.drehtuer.nexttimetracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

/**
 * A calendar that starts at [date] and offers no day after [latest], not even if [date] is one. [onToday] adds the
 * button "Today".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(
    title: String,
    confirm: String,
    date: LocalDate,
    latest: LocalDate,
    onChoose: (LocalDate) -> Unit,
    onCancel: () -> Unit,
    onToday: (() -> Unit)? = null,
) {
    val state =
        rememberSaveable(saver = calendarSaver(latest)) { calendarAt(minOf(date, latest), latest) }
    DatePickerDialog(
        onDismissRequest = onCancel,
        confirmButton = {
            TextAction(confirm, onClick = { state.selectedDateMillis?.let { onChoose(utcDateOf(it)) } })
        },
        dismissButton = {
            // The dialog expects a single button here and would draw two on top of each other.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                onToday?.let { TextAction("Today", it) }
                TextAction("Cancel", onCancel)
            }
        },
    ) {
        DatePicker(
            state,
            title = null,
            headline = {
                Text(
                    title,
                    Modifier.padding(start = 24.dp, top = 24.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            showModeToggle = false,
        )
    }
}

/** The calendar counts in milliseconds from the epoch to midnight in UTC, whatever the time zone is. */
fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun utcDateOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

/** All texts of the app are English, so the calendar is as well. In the United Kingdom, weeks start on Monday. */
@OptIn(ExperimentalMaterial3Api::class)
fun calendarAt(
    date: LocalDate?,
    latest: LocalDate,
    shownMonth: LocalDate? = date,
    canChoose: (LocalDate) -> Boolean = { it <= latest },
) = DatePickerState(
    locale = Locale.UK,
    initialSelectedDateMillis = date?.toUtcMillis(),
    initialDisplayedMonthMillis = shownMonth?.toUtcMillis(),
    yearRange = DatePickerDefaults.YearRange.first..latest.year,
    selectableDates = object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long) = canChoose(utcDateOf(utcTimeMillis))

        override fun isSelectableYear(year: Int) = year <= latest.year
    },
)

@OptIn(ExperimentalMaterial3Api::class)
private fun calendarSaver(latest: LocalDate) = Saver<DatePickerState, Long>(
    save = { it.selectedDateMillis },
    restore = { calendarAt(utcDateOf(it), latest) },
)
