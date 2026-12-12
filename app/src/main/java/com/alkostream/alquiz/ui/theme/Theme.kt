package com.alkostream.alquiz.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColors = darkColorScheme(
    primary = NeonPurple,
    secondary = ElectricBlue,
    tertiary = GoldXp,
    background = BgDeep,
    surface = BgCard,
    onPrimary = TextPrimary,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = WrongRed
)

@Composable
fun AlquizTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = Typography,   // vjen nga Type.kt, mos e prek
        content = content
    )
}