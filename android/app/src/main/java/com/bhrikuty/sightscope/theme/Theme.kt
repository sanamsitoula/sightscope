package com.bhrikuty.sightscope.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object SightTypography {
    val Display = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.0).sp)
    val Hero = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp)
    val SectionTitle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    val CardTitle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    val Body = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp)
    val Secondary = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp)
    val Overline = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.8.sp)
    val Metric = TextStyle(
        fontSize = 48.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    )
}

private val SightLightScheme = lightColorScheme(
    primary = SightColors.DeepSage,
    onPrimary = SightColors.Surface,
    primaryContainer = SightColors.SoftSage,
    onPrimaryContainer = SightColors.Ink,
    secondary = SightColors.Sage,
    onSecondary = SightColors.Surface,
    background = SightColors.Canvas,
    onBackground = SightColors.Ink,
    surface = SightColors.Surface,
    onSurface = SightColors.Ink,
    surfaceVariant = SightColors.WarmStone,
    onSurfaceVariant = SightColors.MutedText,
    outline = SightColors.Border,
    error = SightColors.Error,
    onError = SightColors.Surface
)

@Composable
fun SightScopeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SightLightScheme,
        typography = Typography(
            headlineLarge = SightTypography.Hero,
            titleLarge = SightTypography.SectionTitle,
            titleMedium = SightTypography.CardTitle,
            bodyLarge = SightTypography.Body,
            bodyMedium = SightTypography.Secondary,
            labelSmall = SightTypography.Overline
        ),
        content = content
    )
}
