package de.drehtuer.nexttimetracker.theme

import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class ActivityLooksTest {
    @Test
    fun `the colours are those of the spec, in the same order`() {
        val inSpec = DesignSpec.colours.filterKeys { it in ActivityColour.entries.map(ActivityColour::key) }
        assertEquals(12, ActivityColour.entries.size)
        assertEquals(inSpec.toList(), ActivityColour.entries.map { it.key to (it.shade(false) to it.shade(true)) })
    }

    @Test
    fun `the icons are those of the spec, in the same order`() {
        assertEquals(DesignSpec.icons.map { it.first }, ActivityIcon.entries.map { it.key })
    }

    @Test
    fun `every icon has a drawable of its own, with the symbol of the spec`() {
        assertEquals(ActivityIcon.entries.size, ActivityIcon.entries.map { it.drawable }.distinct().size)
        for ((key, symbol) in DesignSpec.icons) {
            val drawable = File("src/main/res/drawable/ic_activity_$key.xml").readText()
            assertTrue("\"$symbol\"" in drawable, key)
        }
    }

    @Test
    fun `keys lead back to their colour and icon`() {
        ActivityColour.entries.forEach { assertEquals(it, ActivityColour.of(it.key)) }
        ActivityIcon.entries.forEach { assertEquals(it, ActivityIcon.of(it.key)) }
    }

    @Test
    fun `an unknown key falls back to the default`() {
        assertEquals("blue", ActivityColour.of("ultraviolet").key)
        assertEquals("label", ActivityIcon.of("submarine").key)
    }
}
