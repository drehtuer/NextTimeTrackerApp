package de.drehtuer.nexttimetracker.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val AppTypography = Typography().run {
    copy(
        displaySmall = displaySmall.sized(36, 44, FontWeight.Normal),
        headlineSmall = headlineSmall.sized(24, 32, FontWeight.Normal),
        titleLarge = titleLarge.sized(18, 24, FontWeight.Medium),
        titleMedium = titleMedium.sized(16, 24, FontWeight.Medium),
        bodyLarge = bodyLarge.sized(16, 24, FontWeight.Normal),
        bodyMedium = bodyMedium.sized(14, 20, FontWeight.Normal),
        labelLarge = labelLarge.sized(14, 20, FontWeight.Medium),
        labelMedium = labelMedium.sized(12, 16, FontWeight.Medium),
    )
}

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun TextStyle.sized(size: Int, height: Int, weight: FontWeight) =
    copy(fontSize = size.sp, lineHeight = height.sp, fontWeight = weight, letterSpacing = 0.sp)

/** For times and durations, so that their digits line up. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/** Whether the theme around is the dark one, for the shade of [ActivityColour]. */
val LocalDarkTheme = staticCompositionLocalOf { false }

/** Follows the system. Deliberately without dynamic colour. */
@Composable
fun NextTimeTrackerTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColours else LightColours,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
