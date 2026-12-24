package de.drehtuer.nexttimetracker.theme

import androidx.compose.ui.graphics.Color
import java.io.File

/** The tables of the capability visual-design, which is where the values of the theme come from. */
object DesignSpec {
    private val text = specFile().readText()

    /** The light and dark value of every colour role and activity colour, by name. */
    val colours: Map<String, Pair<Color, Color>> =
        Regex("""(?m)^\| (`\w+`(?:, `\w+`)*) \| `#(\w{6})` \| `#(\w{6})` \|$""").findAll(text).flatMap { match ->
            val (names, light, dark) = match.destructured
            names.split(", ").map { it.trim('`') to (colour(light) to colour(dark)) }
        }.toMap()

    /** Every activity icon with its Material Symbol, in order. */
    val icons: List<Pair<String, String>> =
        Regex("""(?m)^\| `(\w+)` \| `(\w+)` \|$""").findAll(text).map {
            it.groupValues[1] to it.groupValues[2]
        }.toList()

    private fun colour(hex: String) = Color(0xFF000000 or hex.toLong(radix = 16))

    /** In the change until it is archived, and in the specs from then on. */
    private fun specFile(): File {
        val openspec = File("../openspec")
        return openspec.walk().filter { it.path.endsWith("visual-design/spec.md") }
            .maxByOrNull { it.path.startsWith("../openspec/specs") }
            ?: error("no spec of visual-design in ${openspec.absolutePath}")
    }
}
