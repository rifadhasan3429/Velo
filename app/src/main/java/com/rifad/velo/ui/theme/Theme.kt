package com.rifad.velo.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.rifad.velo.domain.model.AppThemeMode

val VeloCyan = Color(0xFF00E5FF)
val VeloEmerald = Color(0xFF00E676)
val VeloAmber = Color(0xFFFFB300)
val PitchBlack = Color(0xFF000000)
val AmoledSurface = Color(0xFF0B0F17)
val AmoledCard = Color(0xFF131926)

private val PitchBlackDarkScheme = darkColorScheme(
    primary = VeloCyan,
    onPrimary = Color(0xFF00363D),
    primaryContainer = Color(0xFF004F58),
    onPrimaryContainer = Color(0xFF97F0FF),
    secondary = VeloEmerald,
    onSecondary = Color(0xFF003919),
    secondaryContainer = Color(0xFF005227),
    onSecondaryContainer = Color(0xFF72FF9F),
    tertiary = VeloAmber,
    background = PitchBlack,
    onBackground = Color(0xFFE6E9F0),
    surface = AmoledSurface,
    onSurface = Color(0xFFE6E9F0),
    surfaceVariant = AmoledCard,
    onSurfaceVariant = Color(0xFFA8B2C1),
    outline = Color(0xFF2B3548)
)

private val VeloLightScheme = lightColorScheme(
    primary = Color(0xFF006874),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF97F0FF),
    onPrimaryContainer = Color(0xFF001F24),
    secondary = Color(0xFF006D36),
    onSecondary = Color.White,
    background = Color(0xFFF6F9FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFE9EFF6)
)

@Composable
fun VeloTheme(
    themeMode: AppThemeMode = AppThemeMode.AMOLED_DARK,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        AppThemeMode.AMOLED_DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> PitchBlackDarkScheme
        else -> VeloLightScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
