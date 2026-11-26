package com.example.pantrypulse.ui.theme

import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color

enum class VisualTheme(
    val title: String,
    val description: String,
    val lightAccent: Color,
    val darkAccent: Color,
    val lightBackground: Color,
    val darkBackground: Color,
    val lightSurface: Color,
    val darkSurface: Color,
    val lightContainer: Color,
    val darkContainer: Color,
    val lightSecondary: Color,
    val darkSecondary: Color,
) {
    PULSE("Pulse", "Fresh lime · breathing rings",
        Color(0xFF38651F), Color(0xFFB5F477), Color(0xFFF7FAF3), Color(0xFF0B1210),
        Color(0xFFEEF3E9), Color(0xFF151F1A), Color(0xFFE3EEDB), Color(0xFF1C2C20),
        Color(0xFF28685E), Color(0xFF93D9CF)),
    GARDEN("Garden", "Vegetable greens · drifting leaves",
        Color(0xFF286334), Color(0xFF91E6A0), Color(0xFFF3FAEE), Color(0xFF0A180E),
        Color(0xFFE8F2E1), Color(0xFF13261B), Color(0xFFD8EBCD), Color(0xFF203F28),
        Color(0xFF8A4B10), Color(0xFFF4B77E)),
    CITRUS("Citrus", "Golden orange · spinning sunbursts",
        Color(0xFF8B4A00), Color(0xFFFFCA7B), Color(0xFFFFFAF0), Color(0xFF20140B),
        Color(0xFFFFF0DA), Color(0xFF302114), Color(0xFFFFE1B3), Color(0xFF4B3217),
        Color(0xFF626B18), Color(0xFFC9DC7B)),
    AURORA("Aurora", "Mint and lilac · flowing ribbons",
        Color(0xFF006B60), Color(0xFF6EE7D0), Color(0xFFF0FBF8), Color(0xFF081A1B),
        Color(0xFFDFF2EC), Color(0xFF102B2C), Color(0xFFCBEBE3), Color(0xFF164441),
        Color(0xFF76549A), Color(0xFFD7B5FA)),
    COSMIC("Cosmic", "Violet and blue · orbiting stars",
        Color(0xFF5943A3), Color(0xFFC9B6FF), Color(0xFFF8F4FF), Color(0xFF120E24),
        Color(0xFFEEE7FA), Color(0xFF211936), Color(0xFFDED3F5), Color(0xFF362657),
        Color(0xFF355D99), Color(0xFF9EC5FF));

    fun colors(dark: Boolean): ColorScheme {
        val accent = if (dark) darkAccent else lightAccent
        val secondary = if (dark) darkSecondary else lightSecondary
        val background = if (dark) darkBackground else lightBackground
        val surface = if (dark) darkSurface else lightSurface
        val container = if (dark) darkContainer else lightContainer
        val ink = if (dark) Color(0xFFF0F2F0) else Color(0xFF1B211E)
        val muted = if (dark) Color(0xFFADB8B3) else Color(0xFF536158)
        val base = if (dark) darkColorScheme() else lightColorScheme()
        return base.copy(
            primary = accent, onPrimary = if (dark) Color(0xFF172017) else Color.White,
            secondary = secondary, onSecondary = if (dark) Color(0xFF172017) else Color.White,
            background = background, onBackground = ink, surface = surface, onSurface = ink,
            primaryContainer = container, onPrimaryContainer = ink,
            secondaryContainer = container, onSecondaryContainer = accent,
            surfaceVariant = container, onSurfaceVariant = muted,
            surfaceContainer = surface, surfaceContainerLow = surface,
            surfaceContainerHigh = container, surfaceContainerHighest = container,
            surfaceContainerLowest = background, surfaceDim = surface, surfaceBright = surface,
            inverseSurface = if (dark) container else darkContainer,
            inverseOnSurface = Color(0xFFF0F2F0),
            outline = if (dark) Color(0xFF62716A) else Color(0xFF74816F),
            outlineVariant = accent.copy(alpha = .24f),
            tertiary = if (dark) Color(0xFFF2C078) else Color(0xFF805000),
            error = if (dark) Color(0xFFFF917F) else Color(0xFFA33125)
        )
    }
}
