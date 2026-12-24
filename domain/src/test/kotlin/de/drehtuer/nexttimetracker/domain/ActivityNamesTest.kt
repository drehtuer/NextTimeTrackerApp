package de.drehtuer.nexttimetracker.domain

import kotlin.test.assertEquals
import org.junit.jupiter.api.Test

class ActivityNamesTest {
    @Test
    fun `spaces around a name and its case do not count`() {
        assertEquals(nameKey("Work"), nameKey(" wORK  "))
    }

    @Test
    fun `activities are listed by name without distinguishing case`() {
        val activities = listOf("work", "Reading", "Sport").mapIndexed { i, name -> Activity(i + 1L, name, "c", "i") }

        assertEquals(listOf("Reading", "Sport", "work"), activities.inListOrder().map { it.name })
    }
}
