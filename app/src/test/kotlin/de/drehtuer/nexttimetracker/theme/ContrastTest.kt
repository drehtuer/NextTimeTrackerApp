package de.drehtuer.nexttimetracker.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.assertTrue
import org.junit.Test

class ContrastTest {
    private val themes = mapOf(false to LightColours, true to DarkColours)

    private fun contrast(a: Color, b: Color): Float {
        val (darker, lighter) = listOf(a.luminance(), b.luminance()).sorted()
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private fun assertContrast(minimum: Float, foreground: Color, background: Color, what: String) {
        val contrast = contrast(foreground, background)
        assertTrue(contrast >= minimum, "$what has only $contrast:1")
    }

    private fun ColorScheme.surfaces() = listOf(surface, surfaceContainer, surfaceContainerHigh)

    @Test
    fun `an icon can be read on every activity colour`() {
        for (dark in themes.keys) {
            for (colour in ActivityColour.entries) {
                assertContrast(4.5f, ActivityColour.content(dark), colour.shade(dark), "$colour, dark: $dark")
            }
        }
    }

    @Test
    fun `every activity colour stands out from every surface`() {
        for ((dark, scheme) in themes) {
            for (colour in ActivityColour.entries) {
                for (surface in scheme.surfaces() + scheme.primaryContainer) {
                    assertContrast(3f, colour.shade(dark), surface, "$colour on $surface, dark: $dark")
                }
            }
        }
    }

    @Test
    fun `text can be read on every surface`() {
        for (scheme in themes.values) {
            for (text in listOf(scheme.onSurface, scheme.onSurfaceVariant, scheme.primary, scheme.error)) {
                scheme.surfaces().forEach { assertContrast(4.5f, text, it, "$text on $it") }
            }
        }
    }

    @Test
    fun `text can be read on every filled part`() {
        for (scheme in themes.values) {
            listOf(
                scheme.onPrimary to scheme.primary,
                scheme.onPrimaryContainer to scheme.primaryContainer,
                scheme.onSecondary to scheme.secondary,
                scheme.onSecondaryContainer to scheme.secondaryContainer,
                scheme.inverseOnSurface to scheme.inverseSurface,
                scheme.inversePrimary to scheme.inverseSurface,
                scheme.onError to scheme.error,
                scheme.onErrorContainer to scheme.errorContainer,
            ).forEach { (text, background) -> assertContrast(4.5f, text, background, "$text on $background") }
        }
    }

    @Test
    fun `edges stand out from every surface`() {
        for (scheme in themes.values) {
            scheme.surfaces().forEach { assertContrast(3f, scheme.outline, it, "outline on $it") }
        }
    }
}
