package de.drehtuer.nexttimetracker.ui

import kotlin.test.assertEquals
import org.junit.Test

class TotalRowTest {
    @Test
    fun `every bar can be seen`() {
        assertEquals(1f, barPart(40, 40))
        assertEquals(0.5f, barPart(20, 40))
        assertEquals(0.02f, barPart(0, 40))
        assertEquals(0.02f, barPart(0, 0))
    }
}
