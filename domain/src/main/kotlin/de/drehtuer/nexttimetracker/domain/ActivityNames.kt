package de.drehtuer.nexttimetracker.domain

/** What makes a name unique: spaces around it and upper and lower case do not count. */
fun nameKey(name: String): String = name.trim().lowercase()

/** By name, without distinguishing upper and lower case. */
fun List<Activity>.inListOrder(): List<Activity> = sortedBy { nameKey(it.name) }
