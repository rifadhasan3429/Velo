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

private val VeloAmoledDarkScheme = darkColorScheme(
    primary = Color(0xFF00E5FF),
    onPrimary = Color(0xFF002026),
    primaryContainer = Color(0xFF004E59),
    onPrimaryContainer = Color(0xFFA6F4FF),
    secondary = Color(0xFF00E676),
    onSecondary = Color(0xFF00210D),
    secondaryContainer = Color(0xFF005227),
    onSecondaryContainer = Color(0xFFB9F6CA),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF090D12),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF121821),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF283548),
    error = Color(0xFFFF5252),
    onError = Color(0xFF2B0000)
)

private val VeloMidnightSlateScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF041E2B),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF022C22),
    secondaryContainer = Color(0xFF065F46),
    onSecondaryContainer = Color(0xFFD1FAE5),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF273549),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF475569),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

private val VeloLightScheme = lightColorScheme(
    primary = Color(0xFF0077B6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCAF0F8),
    onPrimaryContainer = Color(0xFF03045E),
    secondary = Color(0xFF00875A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3F9D8),
    onSecondaryContainer = Color(0xFF00210D),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEEF2F6),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFD32F2F),
    onError = Color(0xFFFFFFFF)
)

@Composable
fun VeloTheme(
    themeMode: AppThemeMode = AppThemeMode.AMOLED_DARK,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val systemDark = isSystemInDarkTheme()

    val isDark = when (themeMode) {
        AppThemeMode.AMOLED_DARK, AppThemeMode.MIDNIGHT_SLATE -> true
        AppThemeMode.CLEAN_LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        themeMode == AppThemeMode.MIDNIGHT_SLATE -> VeloMidnightSlateScheme
        themeMode == AppThemeMode.CLEAN_LIGHT -> VeloLightScheme
        themeMode == AppThemeMode.SYSTEM -> if (systemDark) VeloAmoledDarkScheme else VeloLightScheme
        else -> VeloAmoledDarkScheme
    }

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                // Dark icons on Light/White theme, Light icons on AMOLED/Dark theme
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
