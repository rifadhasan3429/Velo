package com.rifad.velo.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.rifad.velo.domain.model.AppThemeMode

private val PitchBlackDarkScheme = darkColorScheme(
    primary = Color(0xFF00E5FF),
    onPrimary = Color(0xFF00141A),
    primaryContainer = Color(0xFF003B44),
    onPrimaryContainer = Color(0xFF97F0FF),
    secondary = Color(0xFF00E676),
    onSecondary = Color(0xFF002111),
    secondaryContainer = Color(0xFF052E1E),
    onSecondaryContainer = Color(0xFF72FF9F),
    tertiary = Color(0xFFFFB300),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F5FA),
    surface = Color(0xFF080C14),
    onSurface = Color(0xFFF2F5FA),
    surfaceVariant = Color(0xFF0F1624),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF233047)
)

private val PureLightScheme = lightColorScheme(
    primary = Color(0xFF0066FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF001A43),
    secondary = Color(0xFF00875A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3F8E2),
    onSecondaryContainer = Color(0xFF002114),
    tertiary = Color(0xFFD97706),
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1)
)
@Composable
fun VeloTheme(
    themeMode: AppThemeMode = AppThemeMode.AMOLED_DARK,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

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
        else -> PureLightScheme
    }

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
