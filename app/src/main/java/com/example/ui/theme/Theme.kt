package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = MineralTeal,
    onPrimary = Color.White,
    primaryContainer = GlacierMist,
    onPrimaryContainer = MineralTealDark,
    secondary = WarmAmber,
    onSecondary = Color.White,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = ForestOk,
    onTertiary = Color.White,
    tertiaryContainer = ForestOkContainer,
    onTertiaryContainer = Color(0xFF052E16),
    background = AlabasterCanvas,
    onBackground = ObsidianInk,
    surface = PureSurface,
    onSurface = ObsidianInk,
    surfaceVariant = SoftStoneSurface,
    onSurfaceVariant = SlateBody,
    outline = CrispDivider,
    outlineVariant = Color(0xFFE9E6DF),
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorCrimsonContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColors = darkColorScheme(
    primary = GlacierAccent,
    onPrimary = MineralTealDark,
    primaryContainer = Color(0xFF1A3A4A),
    onPrimaryContainer = GlacierMist,
    secondary = WarmAmberDark,
    onSecondary = Color(0xFF2D1602),
    secondaryContainer = WarmAmberDarkContainer,
    onSecondaryContainer = WarmAmberContainer,
    tertiary = ForestOkDark,
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = ForestOkDarkContainer,
    onTertiaryContainer = ForestOkContainer,
    background = DarkObsidian,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF262C35),
    error = ErrorCrimsonDark,
    onError = Color(0xFF450A0A),
    errorContainer = ErrorCrimsonDarkContainer,
    onErrorContainer = ErrorCrimsonContainer
)

private val DriveFolioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DriveFolioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DriveFolioTypography,
        shapes = DriveFolioShapes,
        content = content
    )
}
