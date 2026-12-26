package de.drehtuer.nexttimetracker.navigation

import de.drehtuer.nexttimetracker.domain.RecordTarget
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.AskForEffects
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.AskToDelete
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.Back
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.ChooseDate
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.ChoosePeriod
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.CreateActivity
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.Deleted
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.Discard
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenActivities
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenActivity
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenImport
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenRecord
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenSettings
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenStatistics
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.OpenTrack
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.Rejected
import de.drehtuer.nexttimetracker.navigation.NavigationEvent.Saved

/** The screens from the home screen to the current one, which is the last. */
typealias ScreenStack = List<Screen>

val START: ScreenStack = listOf(Screen.Day())

/**
 * The stack after [event]. It is empty when the user leaves the app. An event that the current screen does not know
 * changes nothing, so that a double tap cannot open a screen twice.
 */
fun ScreenStack.after(event: NavigationEvent): ScreenStack = when (val step = last().on(event)) {
    Step.Stay -> this
    Step.Close -> dropLast(1)
    is Step.Open -> this + step.screen
    is Step.Become -> dropLast(1) + step.screen
}

private sealed interface Step {
    data object Stay : Step

    data object Close : Step

    data class Open(val screen: Screen) : Step

    data class Become(val screen: Screen) : Step
}

private fun Screen.on(event: NavigationEvent): Step = when (this) {
    is Screen.Day -> onDay(event)
    Screen.Track -> if (event == CreateActivity) Step.Open(Screen.ActivityForm()) else closeOnBack(event)
    is Screen.RecordForm -> on(event)
    Screen.ActivityList -> onActivityList(event)
    is Screen.Statistics -> if (event is ChoosePeriod) {
        Step.Become(
            Screen.Statistics(event.period),
        )
    } else {
        closeOnBack(event)
    }
    is Screen.ActivityForm -> on(event)
    Screen.Settings -> if (event is OpenImport) Step.Open(Screen.Import(event.address)) else closeOnBack(event)
    is Screen.Import -> closeOnBack(event)
}

private fun closeOnBack(event: NavigationEvent) = if (event is Back) Step.Close else Step.Stay

private fun onDay(event: NavigationEvent): Step = when (event) {
    is ChooseDate -> Step.Become(Screen.Day(event.date))
    is OpenRecord -> Step.Open(Screen.RecordForm(event.target, event.times, date = event.date))
    OpenTrack -> Step.Open(Screen.Track)
    OpenActivities -> Step.Open(Screen.ActivityList)
    OpenSettings -> Step.Open(Screen.Settings)
    OpenStatistics -> Step.Open(Screen.Statistics())
    CreateActivity -> Step.Open(Screen.ActivityForm())
    else -> closeOnBack(event)
}

private fun onActivityList(event: NavigationEvent): Step = when (event) {
    is OpenActivity -> Step.Open(Screen.ActivityForm(event.activityId))
    CreateActivity -> Step.Open(Screen.ActivityForm())
    else -> closeOnBack(event)
}

private fun Screen.RecordForm.on(event: NavigationEvent): Step = when (state) {
    RecordFormState.EDITING -> whileEditing(event)

    RecordFormState.CONFIRM_EFFECTS -> when (event) {
        Saved -> Step.Close
        is Back, Rejected -> become(RecordFormState.EDITING)
        else -> Step.Stay
    }

    RecordFormState.CONFIRM_DISCARD -> when (event) {
        Discard -> Step.Close
        is Back -> become(RecordFormState.EDITING)
        else -> Step.Stay
    }

    RecordFormState.CONFIRM_DELETE -> when (event) {
        Deleted -> Step.Close
        is Back -> become(RecordFormState.EDITING)
        else -> Step.Stay
    }
}

private fun Screen.RecordForm.whileEditing(event: NavigationEvent): Step = when (event) {
    Saved -> Step.Close
    AskForEffects -> become(RecordFormState.CONFIRM_EFFECTS)
    AskToDelete -> if (target == RecordTarget.New) Step.Stay else become(RecordFormState.CONFIRM_DELETE)
    is Back -> if (event.unsaved) become(RecordFormState.CONFIRM_DISCARD) else Step.Close
    else -> Step.Stay
}

private fun Screen.RecordForm.become(state: RecordFormState) = Step.Become(copy(state = state))

private fun Screen.ActivityForm.on(event: NavigationEvent): Step = when (state) {
    ActivityFormState.EDITING -> when (event) {
        Saved, is Back -> Step.Close
        AskToDelete -> if (activityId == null) Step.Stay else become(ActivityFormState.CONFIRM_DELETE)
        else -> Step.Stay
    }

    ActivityFormState.CONFIRM_DELETE -> when (event) {
        Deleted -> Step.Close
        is Back, Rejected -> become(ActivityFormState.EDITING)
        else -> Step.Stay
    }
}

private fun Screen.ActivityForm.become(state: ActivityFormState) = Step.Become(copy(state = state))
