package flow.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Calm dark colour schemes the user picks in the menu. Cards get lighter than [background]
 * through the [primary]-tinted tonal elevation, so each palette only sets its base colours.
 */
enum class DarkPalette(
    val background: Color,
    val primary: Color,
    internal val onPrimary: Color,
    internal val primaryContainer: Color,
    internal val onPrimaryContainer: Color,
    internal val onBackground: Color,
    internal val outline: Color,
    internal val outlineVariant: Color,
) {
    /** Deep navy with the indigo of the app icon. */
    Night(
        background = Color(0xFF0E1120),
        primary = Color(0xFFB4BEFF),
        onPrimary = Color(0xFF14206B),
        primaryContainer = Color(0xFF2B3570),
        onPrimaryContainer = Color(0xFFDEE1FF),
        onBackground = Color(0xFFE8EAF6),
        outline = Color(0xFF8C92AE),
        outlineVariant = Color(0xFF2C3352),
    ),

    /** Neutral charcoal with a steel-blue accent. */
    Graphite(
        background = Color(0xFF121314),
        primary = Color(0xFFAFC6E4),
        onPrimary = Color(0xFF14304C),
        primaryContainer = Color(0xFF2D3A4A),
        onPrimaryContainer = Color(0xFFD5E4F7),
        onBackground = Color(0xFFE4E5E7),
        outline = Color(0xFF8E9196),
        outlineVariant = Color(0xFF2E3033),
    ),

    /** Dark green-grey with a soft mint accent. */
    Pine(
        background = Color(0xFF0E1512),
        primary = Color(0xFF8FD3B0),
        onPrimary = Color(0xFF00391F),
        primaryContainer = Color(0xFF1F3A2E),
        onPrimaryContainer = Color(0xFFC8F0DA),
        onBackground = Color(0xFFE2ECE6),
        outline = Color(0xFF86998F),
        outlineVariant = Color(0xFF26332D),
    ),

    /** Muted plum with a lavender accent. */
    Dusk(
        background = Color(0xFF141019),
        primary = Color(0xFFCDB6F2),
        onPrimary = Color(0xFF341A5C),
        primaryContainer = Color(0xFF3A2C55),
        onPrimaryContainer = Color(0xFFEADDFF),
        onBackground = Color(0xFFECE6F2),
        outline = Color(0xFF9A90A8),
        outlineVariant = Color(0xFF322A3C),
    ),

    /** Warm charcoal with an amber accent. */
    Ember(
        background = Color(0xFF15110E),
        primary = Color(0xFFE8B98A),
        onPrimary = Color(0xFF452A0E),
        primaryContainer = Color(0xFF4A3420),
        onPrimaryContainer = Color(0xFFFFDDB8),
        onBackground = Color(0xFFEFE6DE),
        outline = Color(0xFFA39488),
        outlineVariant = Color(0xFF3A2F27),
    ),
}
