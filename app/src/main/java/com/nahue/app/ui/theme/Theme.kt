package com.nahue.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = BrandOnPrimary,
    primaryContainer = BrandPrimaryContainer,
    onPrimaryContainer = Color.White,
    secondary = BrandSecondary,
    onSecondary = BrandOnSecondary,
    secondaryContainer = BrandSurfaceVariant,
    onSecondaryContainer = BrandOnBackground,
    tertiary = BrandAccent,
    onTertiary = BrandOnPrimary,
    background = BrandBackground,
    onBackground = BrandOnBackground,
    surface = Color.White,
    onSurface = BrandOnBackground,
    surfaceVariant = BrandSurfaceVariant,
    onSurfaceVariant = BrandOnBackground.copy(alpha = 0.7f),
    outline = BrandPrimary.copy(alpha = 0.4f)
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandAccent,
    onPrimary = BrandOnPrimary,
    primaryContainer = BrandSecondary,
    onPrimaryContainer = Color.Black,
    secondary = BrandPrimary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1F2C4B),
    onSecondaryContainer = Color(0xFFCFD8FF),
    tertiary = BrandAccent,
    onTertiary = Color.Black,
    background = BrandSurfaceDark,
    onBackground = Color(0xFFE3E8F5),
    surface = BrandSurfaceDark,
    onSurface = Color(0xFFE3E8F5),
    surfaceVariant = Color(0xFF1F2C4B),
    onSurfaceVariant = Color(0xFFCFD8FF),
    outline = Color(0xFF5F6B95)
)

@Composable
fun NahueAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            view.context.findActivity()?.window?.let { window ->
                window.statusBarColor = colorScheme.primary.toArgb()
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

private fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
