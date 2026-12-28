package com.leadcloser.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val WarmIvory = Color(0xFFFAF7F2)
val CardSurface = Color(0xFFFFFFFF)
val SoftSand = Color(0xFFF1ECE2)
val HairlineBorder = Color(0xFFE4DAC8)
val Bronze = Color(0xFFB8935A)
val BronzeSoft = Color(0xFFF4ECDE)
val ForestGreen = Color(0xFF2F4F3F)
val ForestGreenSoft = Color(0xFFE3ECE7)
val InkDark = Color(0xFF1F2A24)
val InkMuted = Color(0xFF5D6861)
val ErrorRed = Color(0xFFB3261E)

private val LeadCloserColors = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = ForestGreenSoft,
    onPrimaryContainer = ForestGreen,
    secondary = Bronze,
    onSecondary = Color.White,
    secondaryContainer = BronzeSoft,
    onSecondaryContainer = InkDark,
    background = WarmIvory,
    onBackground = InkDark,
    surface = WarmIvory,
    onSurface = InkDark,
    surfaceVariant = SoftSand,
    onSurfaceVariant = InkMuted,
    outline = HairlineBorder,
    error = ErrorRed
)

@Composable
fun LeadCloserTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LeadCloserColors,
        content = content
    )
}
