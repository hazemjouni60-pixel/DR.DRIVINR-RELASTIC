package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CockpitDarkColorScheme = darkColorScheme(
    primary = ApexOrange,
    onPrimary = CarbonBlack,
    primaryContainer = CockpitSlate,
    onPrimaryContainer = ApexOrangeGlow,
    secondary = NavEmerald,
    onSecondary = CarbonBlack,
    secondaryContainer = GunmetalDark,
    onSecondaryContainer = NavEmerald,
    tertiary = InstrumentCyan,
    onTertiary = CarbonBlack,
    background = CarbonBlack,
    onBackground = ChromeSilver,
    surface = GunmetalDark,
    onSurface = ChromeSilver,
    surfaceVariant = CockpitSlate,
    onSurfaceVariant = MutedSteel,
    outline = BrushedSteel,
    error = AlertRed,
    onError = ChromeSilver
)

@Composable
fun RealDriveTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CockpitDarkColorScheme,
        typography = Typography,
        content = content
    )
}
