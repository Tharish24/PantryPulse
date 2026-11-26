package com.example.pantrypulse.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.pantrypulse.ThemeBackdrop

val LocalVisualTheme = staticCompositionLocalOf { VisualTheme.PULSE }

@Composable
fun PantryPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    visualTheme: VisualTheme = VisualTheme.PULSE,
    content: @Composable () -> Unit
) {
    val target = visualTheme.colors(darkTheme)
    val primary by animateColorAsState(target.primary, tween(450), label = "theme accent")
    val secondary by animateColorAsState(target.secondary, tween(450), label = "theme secondary")
    val background by animateColorAsState(target.background, tween(450), label = "theme background")
    val surface by animateColorAsState(target.surface, tween(450), label = "theme surface")
    val container by animateColorAsState(target.primaryContainer, tween(450), label = "theme cards")
    val colors = target.copy(primary = primary, secondary = secondary, background = background,
        surface = surface, primaryContainer = container, secondaryContainer = container)
    CompositionLocalProvider(LocalVisualTheme provides visualTheme) {
        MaterialTheme(colorScheme = colors) {
            Box(Modifier.fillMaxSize().background(colors.background)) {
                ThemeBackdrop(visualTheme)
                Surface(Modifier.fillMaxSize(), color = Color.Transparent, contentColor = colors.onBackground) {
                    content()
                }
            }
        }
    }
}
