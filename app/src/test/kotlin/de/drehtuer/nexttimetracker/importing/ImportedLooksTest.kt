package de.drehtuer.nexttimetracker.importing

import androidx.compose.ui.graphics.toArgb
import de.drehtuer.nexttimetracker.domain.Activity
import de.drehtuer.nexttimetracker.domain.BERLIN
import de.drehtuer.nexttimetracker.domain.ImportCounts
import de.drehtuer.nexttimetracker.domain.ImportFile
import de.drehtuer.nexttimetracker.domain.ImportedActivity
import de.drehtuer.nexttimetracker.domain.ImportedLook
import de.drehtuer.nexttimetracker.theme.ActivityColour
import java.io.File
import kotlin.test.assertEquals
import org.junit.Test

class ImportedLooksTest {
    /** The tables of the spec, which is in the change until it is archived. */
    private val spec = File("../openspec").walk().filter { it.path.endsWith("data-import/spec.md") }
        .maxBy { it.path.startsWith("../openspec/specs") }.readText()

    private fun rows(pattern: String) = Regex(pattern, RegexOption.MULTILINE).findAll(spec)
        .map { it.groupValues[1] to it.groupValues[2] }.toList()

    private fun colour(number: Int?, mixed: Int? = null) = colourFor(ImportedLook("", number, mixed)).key

    private fun icon(name: String) = iconFor(ImportedLook(name, null, null)).key

    @Test
    fun `every number of a colour is matched as in the spec`() {
        val inSpec = rows("""^\| (\d.*) \| `(\w+)` \|$""").flatMap { (numbers, key) ->
            Regex("""\d+""").findAll(numbers).map { it.value.toInt() to key }
        }.toMap()
        assertEquals((0..18).toSet(), inSpec.keys)
        assertEquals(inSpec, inSpec.mapValues { colour(it.key) })
    }

    @Test
    fun `an unknown number becomes the default`() {
        assertEquals(listOf("blue", "blue", "blue"), listOf(-1, 19, null).map(::colour))
    }

    @Test
    fun `every icon is matched as in the spec`() {
        val inSpec = rows("""^\| ((?:`\w+`(?:, )?)+) \| `(\w+)` \|$""").flatMap { (names, key) ->
            names.split(", ").map { "ic_${it.trim('`')}_24px" to key }
        }
        assertEquals(97, inSpec.size)
        assertEquals(inSpec.size, inSpec.toMap().size)
        for ((name, key) in inSpec) assertEquals(key, icon(name), name)
    }

    @Test
    fun `any other icon, an emoji and a text become the default`() {
        for (name in listOf("ic_extension_24px", "🎸", "work", "Wo", "")) assertEquals("label", icon(name), name)
    }

    @Test
    fun `a mixed colour becomes the closest one, whatever its number is`() {
        assertEquals("teal", colour(1, 0xFF0A7A70.toInt()))
        assertEquals("olive", colour(null, 0xFF000000.toInt()))
        assertEquals("plum", colour(0, 0xFFFFFFFF.toInt()))
    }

    @Test
    fun `the light shade of each colour becomes that colour, also if it is transparent`() {
        for (colour in ActivityColour.entries) {
            val shade = colour.shade(darkTheme = false).toArgb()
            assertEquals(colour.key, colour(null, shade))
            assertEquals(colour.key, colour(null, shade and 0xFFFFFF))
        }
    }

    @Test
    fun `everything else of an activity stays as it is in the file`() {
        val file = ImportFile(
            listOf(
                ImportedActivity(4, "Sport", ImportedLook("ic_pool_24px", 9, null), archived = true),
                ImportedActivity(2, "Garden", look = null),
            ),
            emptyList(),
            ImportCounts(),
            BERLIN,
            hasLocalTimes = false,
        )
        val data = matchLooks(file)
        assertEquals(file, data.file)
        assertEquals(
            listOf(
                Activity(4, "Sport", "teal", "swimming", archived = true),
                Activity(2, "Garden", "blue", "label"),
            ),
            data.activities,
        )
    }
}
