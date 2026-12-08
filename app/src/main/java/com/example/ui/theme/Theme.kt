package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ObituryLightColorScheme = lightColorScheme(
    primary = MaroonPrimary,
    onPrimary = PaperWhite,
    primaryContainer = BlushIconBg,
    onPrimaryContainer = MaroonDeep,
    secondary = MagentaAccent,
    onSecondary = PaperWhite,
    secondaryContainer = BlushCardBg,
    onSecondaryContainer = MaroonDeep,
    tertiary = GoldWarm,
    onTertiary = PaperWhite,
    background = PaperWhite,
    onBackground = InkBlack,
    surface = PaperWhite,
    onSurface = InkBlack,
    surfaceVariant = BlushCardBg,
    onSurfaceVariant = CharcoalMuted,
    outline = BlushBorder,
    outlineVariant = SubtleOutline,
    error = DangerRed,
    onError = Color.White
)

@Composable
fun ObituryTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ObituryLightColorScheme,
        typography = ObituryTypography,
        content = content
    )
}
