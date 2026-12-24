package de.drehtuer.nexttimetracker.theme

import androidx.compose.ui.graphics.Color

/**
 * The colours of activities, in the order in which they are offered. The [key] is stored with the activity, so it must
 * never change.
 */
enum class ActivityColour(val key: String, private val light: Color, private val dark: Color) {
    BLUE("blue", Color(0xFF1276C7), Color(0xFF5595EE)),
    CYAN("cyan", Color(0xFF02546D), Color(0xFF48A6C7)),
    TEAL("teal", Color(0xFF00655E), Color(0xFF74E3C8)),
    GREEN("green", Color(0xFF2A8449), Color(0xFF97EAA1)),
    OLIVE("olive", Color(0xFF3E450D), Color(0xFFA1AC4B)),
    GOLD("gold", Color(0xFF8D7118), Color(0xFFE2BF49)),
    ORANGE("orange", Color(0xFF9C4300), Color(0xFFD87D2C)),
    BROWN("brown", Color(0xFF6E4A3A), Color(0xFFBA8A5E)),
    PINK("pink", Color(0xFFB8437F), Color(0xFFE3729C)),
    PLUM("plum", Color(0xFF9B5CA0), Color(0xFFEEBAFB)),
    VIOLET("violet", Color(0xFF5C4295), Color(0xFFB6ACFE)),
    SLATE("slate", Color(0xFF31383F), Color(0xFF9FBACB)),
    ;

    fun shade(darkTheme: Boolean): Color = if (darkTheme) dark else light

    companion object {
        private val ON_LIGHT = Color(0xFFFFFFFF)
        private val ON_DARK = Color(0xFF1B1B1B)

        /** What a new activity starts with. */
        val DEFAULT = BLUE

        /** The default for a key that this version does not know. */
        fun of(key: String): ActivityColour = entries.find { it.key == key } ?: DEFAULT

        /** For an icon on any of the colours. */
        fun content(darkTheme: Boolean): Color = if (darkTheme) ON_DARK else ON_LIGHT
    }
}
