package de.drehtuer.nexttimetracker.activities

import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.ActivityUse
import de.drehtuer.nexttimetracker.domain.NameProblem

fun nameProblemText(problem: NameProblem): String = when (problem) {
    NameProblem.EMPTY -> "Enter a name."
    NameProblem.TAKEN -> "There is already an activity with this name."
    NameProblem.TAKEN_BY_ARCHIVED -> "An archived activity has this name. You can restore it under Activities."
    NameProblem.RESERVED -> "“Untracked” is used for time without an activity. Choose another name."
}

/** Why [activity] cannot be deleted or tracked, or null if it can. */
fun activityNote(activity: Activity, use: ActivityUse): String? = with(activity) {
    when {
        archived && use == ActivityUse.NONE -> "$name is archived."
        archived -> "$name is archived. It has records, so it cannot be deleted."
        use == ActivityUse.RECORDED -> "$name has records, so it can be archived but not deleted."
        use == ActivityUse.RUNNING -> "$name is running, so it can be archived but not deleted."
        else -> null
    }
}

/** After trying to delete an activity that was put to use in the meantime. */
fun notDeletedText(name: String): String =
    "$name was not deleted, because it is in use now. You can archive it instead."
