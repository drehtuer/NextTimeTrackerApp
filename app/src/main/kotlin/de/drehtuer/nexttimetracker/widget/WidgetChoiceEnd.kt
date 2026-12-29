package de.drehtuer.nexttimetracker.widget

/** Where the screen to choose activities leads to. */
data class WidgetChoiceEnd(val back: () -> Unit, val save: (Set<Long>) -> Unit, val openApp: () -> Unit)
