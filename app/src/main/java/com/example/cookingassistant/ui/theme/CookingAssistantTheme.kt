package com.example.cookingassistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CookingColorScheme = lightColorScheme(
    primary = Color(0xFF93452F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCF),
    onPrimaryContainer = Color(0xFF371006),
    secondary = Color(0xFF59664A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE8CE),
    onSecondaryContainer = Color(0xFF171F0F),
    background = Color(0xFFFFF8F3),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF1E5DD),
    onSurface = Color(0xFF211A16),
    onSurfaceVariant = Color(0xFF51443D),
    outline = Color(0xFF82736B)
)

@Composable
fun CookingAssistantTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CookingColorScheme,
        content = content
    )
}
