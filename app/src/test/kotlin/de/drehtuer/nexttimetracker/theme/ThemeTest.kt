package de.drehtuer.nexttimetracker.theme

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ThemeTest {
    @get:Rule
    val compose = createComposeRule()

    /** What a screen sees that uses the theme as it is. */
    private fun <T> inTheme(read: @Composable () -> T): T {
        var value: T? = null
        compose.setContent { NextTimeTrackerTheme { value = read() } }
        compose.waitForIdle()
        return checkNotNull(value)
    }

    private fun ColorScheme.byRole(): Map<String, Color> = mapOf(
        "primary" to primary,
        "onPrimary" to onPrimary,
        "primaryContainer" to primaryContainer,
        "onPrimaryContainer" to onPrimaryContainer,
        "secondary" to secondary,
        "onSecondary" to onSecondary,
        "secondaryContainer" to secondaryContainer,
        "onSecondaryContainer" to onSecondaryContainer,
        "background" to background,
        "onBackground" to onBackground,
        "surfaceContainer" to surfaceContainer,
        "surfaceContainerHigh" to surfaceContainerHigh,
        "surfaceVariant" to surfaceVariant,
        "onSurfaceVariant" to onSurfaceVariant,
        "outline" to outline,
        "outlineVariant" to outlineVariant,
        "inverseSurface" to inverseSurface,
        "inverseOnSurface" to inverseOnSurface,
        "inversePrimary" to inversePrimary,
        "error" to error,
        "onError" to onError,
        "errorContainer" to errorContainer,
        "onErrorContainer" to onErrorContainer,
        "surface" to surface,
        "onSurface" to onSurface,
    )

    @Test
    fun `every colour role has the value of the spec`() {
        for ((role, colour) in LightColours.byRole()) assertEquals(DesignSpec.colours[role]?.first, colour, role)
        for ((role, colour) in DarkColours.byRole()) assertEquals(DesignSpec.colours[role]?.second, colour, role)
    }

    @Test
    fun `no surface has a tint of Material`() {
        for (scheme in listOf(LightColours, DarkColours)) {
            with(scheme) {
                assertEquals(setOf(surface), setOf(surfaceContainerLowest, surfaceContainerLow, surfaceTint))
                assertEquals(surfaceContainerHigh, surfaceContainerHighest)
            }
        }
    }

    @Test
    @Config(qualifiers = "notnight")
    fun `it is light when the system is light`() {
        val (background, dark) = inTheme { MaterialTheme.colorScheme.background to LocalDarkTheme.current }
        assertEquals(Color(0xFFF8F8F8), background)
        assertEquals(false, dark)
    }

    @Test
    @Config(qualifiers = "night")
    fun `it is dark when the system is dark`() {
        val (background, dark) = inTheme { MaterialTheme.colorScheme.background to LocalDarkTheme.current }
        assertEquals(Color(0xFF121212), background)
        assertEquals(true, dark)
    }

    @Test
    fun `text has the sizes and weights of the spec`() {
        val styles = inTheme {
            with(MaterialTheme.typography) {
                listOf(
                    displaySmall,
                    headlineSmall,
                    titleLarge,
                    titleMedium,
                    bodyLarge,
                    bodyMedium,
                    labelLarge,
                    labelMedium,
                )
            }
        }
        val expected = listOf(
            Triple(36, 44, FontWeight.Normal),
            Triple(24, 32, FontWeight.Normal),
            Triple(18, 24, FontWeight.Medium),
            Triple(16, 24, FontWeight.Medium),
            Triple(16, 24, FontWeight.Normal),
            Triple(14, 20, FontWeight.Normal),
            Triple(14, 20, FontWeight.Medium),
            Triple(12, 16, FontWeight.Medium),
        ).map { (size, height, weight) -> Triple(size.sp, height.sp, weight) }
        assertEquals(expected, styles.map { Triple(it.fontSize, it.lineHeight, it.fontWeight) })
    }

    @Test
    fun `corners have the radii of the spec`() {
        val shapes = inTheme { with(MaterialTheme.shapes) { listOf(small, medium, extraLarge) } }
        assertEquals(listOf(8.dp, 12.dp, 28.dp).map { CornerSize(it) }, shapes.map { it.topStart })
    }

    @Test
    fun `times have digits of the same width`() {
        assertEquals("tnum", TextStyle().tabular().fontFeatureSettings)
    }
}
