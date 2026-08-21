package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = SleekBrandLight,
    onPrimary = Color(0xFF07241A),
    primaryContainer = Color(0xFF143B2D),
    onPrimaryContainer = SleekPrimaryContainer,
    secondary = Color(0xFFE89A74),
    onSecondary = Color(0xFF381605),
    secondaryContainer = Color(0xFF4D220B),
    onSecondaryContainer = Color(0xFFFCECE3),
    tertiary = SleekAccentAmber,
    background = SlateNavyDark,
    surface = SlateNavySurface,
    surfaceVariant = Color(0xFF322C28),
    outline = SlateNavyBorder,
    outlineVariant = Color(0xFF322C28),
    onBackground = Color(0xFFF4EFEA),
    onSurface = Color(0xFFF4EFEA),
    onSurfaceVariant = Color(0xFFD4CDC5),
    error = Color(0xFFF2968F),
    errorContainer = Color(0xFF751C15),
    onError = Color.White,
    onErrorContainer = Color(0xFFFDECEB)
)

private val LightColorScheme = lightColorScheme(
    primary = SleekPrimary,
    onPrimary = SleekOnPrimary,
    primaryContainer = SleekPrimaryContainer,
    onPrimaryContainer = SleekOnPrimaryContainer,
    secondary = SleekSecondary,
    onSecondary = SleekOnSecondary,
    secondaryContainer = SleekSecondaryContainer,
    onSecondaryContainer = SleekOnSecondaryContainer,
    tertiary = Color(0xFF7D5260),
    background = SleekBackground,
    surface = SleekSurface,
    surfaceVariant = SleekSurfaceVariant,
    outline = SleekBorder,
    outlineVariant = SleekBorderSubtle,
    onBackground = SleekTextPrimary,
    onSurface = SleekTextPrimary,
    onSurfaceVariant = SleekTextSecondary,
    error = SleekAlertRed,
    errorContainer = SleekAlertRedContainer,
    onError = Color.White,
    onErrorContainer = SleekAlertOnRedContainer
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

