package com.brayan.aeropdf.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Aero {
    val SkyTop = Color(0xFFEAF9FF)
    val SkyMid = Color(0xFF9EDCF7)
    val SkyDeep = Color(0xFF2E9BD6)
    val Aqua = Color(0xFF12B5DC)
    val Blue = Color(0xFF1A7FC4)
    val DeepBlue = Color(0xFF0E5A96)
    val Lime = Color(0xFF5CC43A)
    val LimeLight = Color(0xFFB8F27F)
    val Grass = Color(0xFF3FA52A)
    val Ink = Color(0xFF0B3A5B)
    val Danger = Color(0xFFE0483E)
    val Amber = Color(0xFFF5A623)

    val PenColors = listOf(
        Color(0xFF111111),
        Color(0xFF1A7FC4),
        Color(0xFFE0483E),
        Color(0xFF3FA52A),
        Color(0xFF8E44AD),
        Color(0xFFF5A623)
    )
    val HighlightColors = listOf(
        Color(0xFFFFEB3B),
        Color(0xFF7CFC6A),
        Color(0xFF5FD3FF),
        Color(0xFFFF8AD8),
        Color(0xFFFFB74D)
    )
}

fun Color.lighter(f: Float = 0.45f) = lerp(this, Color.White, f)
fun Color.darker(f: Float = 0.25f) = lerp(this, Color.Black, f)

private val AeroTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 34.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp)
)

@Composable
fun AeroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Aero.Blue,
            onPrimary = Color.White,
            secondary = Aero.Lime,
            onSecondary = Color.White,
            background = Aero.SkyMid,
            surface = Color.White,
            onSurface = Aero.Ink,
            onBackground = Aero.Ink,
            error = Aero.Danger
        ),
        typography = AeroTypography,
        content = content
    )
}
