package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class PowerSemanticColors(
    val powerOnContainer: Color,
    val powerOnContainerEnd: Color,
    val onPowerOnContainer: Color,
    val powerOnAccent: Color,
    val powerOffContainer: Color,
    val powerOffContainerEnd: Color,
    val onPowerOffContainer: Color,
    val powerOffAccent: Color,
    val emergencyContainer: Color,
    val onEmergencyContainer: Color,
    val emergencyAccent: Color
)

private val LightPowerSemanticColors = PowerSemanticColors(
    powerOnContainer = PowerOnContainerLight,
    powerOnContainerEnd = PowerOnContainerEndLight,
    onPowerOnContainer = OnPowerOnContainerLight,
    powerOnAccent = PowerOnAccentLight,
    powerOffContainer = PowerOffContainerLight,
    powerOffContainerEnd = PowerOffContainerEndLight,
    onPowerOffContainer = OnPowerOffContainerLight,
    powerOffAccent = PowerOffAccentLight,
    emergencyContainer = EmergencyContainerLight,
    onEmergencyContainer = OnEmergencyContainerLight,
    emergencyAccent = EmergencyAccentLight
)

private val DarkPowerSemanticColors = PowerSemanticColors(
    powerOnContainer = PowerOnContainerDark,
    powerOnContainerEnd = PowerOnContainerEndDark,
    onPowerOnContainer = OnPowerOnContainerDark,
    powerOnAccent = PowerOnAccentDark,
    powerOffContainer = PowerOffContainerDark,
    powerOffContainerEnd = PowerOffContainerEndDark,
    onPowerOffContainer = OnPowerOffContainerDark,
    powerOffAccent = PowerOffAccentDark,
    emergencyContainer = EmergencyContainerDark,
    onEmergencyContainer = OnEmergencyContainerDark,
    emergencyAccent = EmergencyAccentDark
)

val LocalPowerColors = staticCompositionLocalOf { LightPowerSemanticColors }

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    background = BackgroundDark,
    surface = SurfaceDark,
    surfaceContainer = SurfaceContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    background = BackgroundLight,
    surface = SurfaceLight,
    surfaceContainer = SurfaceContainerLight
)

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SvitloCherkasyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = if (darkTheme) DarkPowerSemanticColors else LightPowerSemanticColors

    CompositionLocalProvider(LocalPowerColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ExpressiveShapes,
            content = content
        )
    }
}
