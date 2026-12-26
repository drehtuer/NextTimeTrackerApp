package de.drehtuer.nexttimetracker.navigation

import de.drehtuer.nexttimetracker.domain.MinuteRange
import de.drehtuer.nexttimetracker.domain.PeriodChoice
import de.drehtuer.nexttimetracker.domain.PeriodLength
import de.drehtuer.nexttimetracker.domain.RecordTarget
import java.time.LocalDate

/**
 * A screen and what it was opened with. The map of all screens is in docs/architecture.adoc, "Screens and navigation".
 */
sealed interface Screen {
    /** Without a [date] it shows today, and follows midnight. */
    data class Day(val date: LocalDate? = null) : Screen

    data object Track : Screen

    /** [times] are the start and end of a new record, if they are known, and otherwise [date] is its day. */
    data class RecordForm(
        val target: RecordTarget,
        val times: MinuteRange? = null,
        val state: RecordFormState = RecordFormState.EDITING,
        val date: LocalDate? = null,
    ) : Screen

    data object ActivityList : Screen

    /** It begins with the current week. */
    data class Statistics(val period: PeriodChoice = PeriodChoice.Calendar(PeriodLength.WEEK)) : Screen

    /** Without an [activityId] it creates an activity. */
    data class ActivityForm(val activityId: Long? = null, val state: ActivityFormState = ActivityFormState.EDITING) :
        Screen

    data object Settings : Screen

    /** [address] is that of the chosen file. How far the import is does not belong to the navigation. */
    data class Import(val address: String) : Screen
}

enum class RecordFormState { EDITING, CONFIRM_EFFECTS, CONFIRM_DISCARD, CONFIRM_DELETE }

enum class ActivityFormState { EDITING, CONFIRM_DELETE }

sealed interface NavigationEvent {
    /** Without a [date] it goes to today. */
    data class ChooseDate(val date: LocalDate?) : NavigationEvent

    data class OpenRecord(val target: RecordTarget, val times: MinuteRange? = null, val date: LocalDate? = null) :
        NavigationEvent

    data object OpenTrack : NavigationEvent

    data object OpenActivities : NavigationEvent

    data object OpenSettings : NavigationEvent

    data object OpenStatistics : NavigationEvent

    data class ChoosePeriod(val period: PeriodChoice) : NavigationEvent

    /** The user has chosen the file at [address]. */
    data class OpenImport(val address: String) : NavigationEvent

    data class OpenActivity(val activityId: Long) : NavigationEvent

    data object CreateActivity : NavigationEvent

    /** Also cancels a dialog. [unsaved] says whether something was changed in a form. */
    data class Back(val unsaved: Boolean = false) : NavigationEvent

    /** Saving would affect other records, or would affect them differently than the user has seen. */
    data object AskForEffects : NavigationEvent

    data object AskToDelete : NavigationEvent

    /** What the user confirmed is not possible any more, so the form shows why. */
    data object Rejected : NavigationEvent

    /** The form has saved, archived or restored. */
    data object Saved : NavigationEvent

    data object Deleted : NavigationEvent

    data object Discard : NavigationEvent
}
