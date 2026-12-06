package com.fahm.qudrat.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NavyDeep = Color(0xFF071121)
val NavyCard = Color(0xFF0D1E38)
val NavyHeader = Color(0xFF0B1B34)
val TealAccent = Color(0xFF14B8A6)
val TurquoiseAccent = Color(0xFF2DD4BF)
val SoftGrayBg = Color(0xFFF8FAFC)
val SoftBorder = Color(0xFFE2E8F0)

private val DarkColors = darkColorScheme(
    primary = TurquoiseAccent,
    onPrimary = NavyDeep,
    secondary = TealAccent,
    background = NavyDeep,
    surface = NavyCard,
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9),
    outline = Color(0xFF1E293B)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = Color.White,
    secondary = TealAccent,
    background = SoftGrayBg,
    surface = Color.White,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    outline = SoftBorder
)

@Composable
fun FahmTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
