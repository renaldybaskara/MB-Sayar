package com.mbsayar.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

private val MbSayarLightColors = lightColorScheme(
    primary = Color(0xFF5B5CE2),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE9E8FF),
    onPrimaryContainer = Color(0xFF20206D),
    background = Color(0xFFFAFAFC),
    onBackground = Color(0xFF25252C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF25252C),
    surfaceVariant = Color(0xFFF0F0F5),
    onSurfaceVariant = Color(0xFF5C5C67),
    outline = Color(0xFFC6C5D0),
    error = Color(0xFFB3261E)
)

private val MbSayarTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 56.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp
    )
)

@Composable
fun MbSayarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MbSayarLightColors,
        typography = MbSayarTypography,
        content = content
    )
}
