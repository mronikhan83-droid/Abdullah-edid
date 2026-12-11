package com.abdullah.editor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val StudioBackground = Color(0xFF0D0F14)
val StudioSurface = Color(0xFF161922)
val StudioSurfaceElevated = Color(0xFF1F2430)
val StudioPrimary = Color(0xFF8B5CF6)
val StudioSecondary = Color(0xFF06B6D4)
val StudioOnSurface = Color(0xFFF3F4F6)
val StudioMutedText = Color(0xFF9CA3AF)
val StudioBorder = Color(0xFF2B3140)

private val DarkStudioColorScheme = darkColorScheme(
    primary = StudioPrimary,
    onPrimary = Color.White,
    secondary = StudioSecondary,
    onSecondary = Color.Black,
    background = StudioBackground,
    onBackground = StudioOnSurface,
    surface = StudioSurface,
    onSurface = StudioOnSurface,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = StudioMutedText,
    outline = StudioBorder
)

@Composable
fun AbdullahEditTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkStudioColorScheme,
        content = content
    )
}
