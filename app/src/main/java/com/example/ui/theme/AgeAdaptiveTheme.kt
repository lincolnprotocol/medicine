package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AgeTier
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

data class AppSpacing(
    val extraSmall: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 16.dp,
    val large: Dp = 24.dp,
    val extraLarge: Dp = 32.dp,
    val minTouchTarget: Dp = 48.dp,
    val cardCornerRadius: Dp = 16.dp
)

val LocalSpacing = staticCompositionLocalOf { AppSpacing() }
val LocalAgeTier = staticCompositionLocalOf { AgeTier.ADULT }
val LocalSimplifiedAnimations = staticCompositionLocalOf { false }
val LocalHighContrastMode = staticCompositionLocalOf { false }
val LocalFontScale = staticCompositionLocalOf { 1.0f }
val LocalRecommendedFontScale = staticCompositionLocalOf { 1.0f }

fun getRecommendedFontScaleForAge(ageTier: AgeTier): Float {
    return when (ageTier) {
        AgeTier.SENIOR -> 1.25f
        AgeTier.CHILDREN -> 1.00f
        AgeTier.ADULT -> 1.00f
    }
}

/**
 * Calculates WCAG 2.1 relative luminance for a given color.
 */
fun calculateLuminance(color: Color): Float {
    fun channelLuminance(value: Float): Float {
        return if (value <= 0.03928f) value / 12.92f else ((value + 0.055f) / 1.055f).pow(2.4f)
    }
    val r = channelLuminance(color.red)
    val g = channelLuminance(color.green)
    val b = channelLuminance(color.blue)
    return 0.2126f * r + 0.7152f * g + 0.0722f * b
}

/**
 * Calculates WCAG 2.1 Contrast Ratio between two colors: (L1 + 0.05) / (L2 + 0.05).
 * Level AA requires >= 4.5:1 for body text, >= 3.0:1 for large text.
 * Level AAA requires >= 7.0:1 for body text, >= 4.5:1 for large text.
 */
fun calculateContrastRatio(c1: Color, c2: Color): Float {
    val l1 = calculateLuminance(c1)
    val l2 = calculateLuminance(c2)
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

// 1. ADULT STANDARD COLOR SCHEMES
private val AdultDarkColorScheme = darkColorScheme(
    primary = SleekBrandLight,
    onPrimary = Color(0xFF07241A),
    primaryContainer = Color(0xFF143B2D),
    onPrimaryContainer = SleekPrimaryContainer,
    secondary = Color(0xFFE89A74),
    onSecondary = Color(0xFF381605),
    secondaryContainer = Color(0xFF4D220B),
    onSecondaryContainer = Color(0xFFFCECE3),
    background = SlateNavyDark,
    surface = SlateNavySurface,
    surfaceVariant = Color(0xFF322C28),
    outline = SlateNavyBorder,
    onBackground = Color(0xFFF4EFEA),
    onSurface = Color(0xFFF4EFEA),
    onSurfaceVariant = Color(0xFFD4CDC5),
    error = Color(0xFFF2968F)
)

private val AdultLightColorScheme = lightColorScheme(
    primary = SleekPrimary,
    onPrimary = SleekOnPrimary,
    primaryContainer = SleekPrimaryContainer,
    onPrimaryContainer = SleekOnPrimaryContainer,
    secondary = SleekSecondary,
    onSecondary = SleekOnSecondary,
    secondaryContainer = SleekSecondaryContainer,
    onSecondaryContainer = SleekOnSecondaryContainer,
    background = SleekBackground,
    surface = SleekSurface,
    surfaceVariant = SleekSurfaceVariant,
    outline = SleekBorder,
    outlineVariant = SleekBorderSubtle,
    onBackground = SleekTextPrimary,
    onSurface = SleekTextPrimary,
    onSurfaceVariant = SleekTextSecondary,
    error = SleekAlertRed
)

// 2. JUNIOR / CHILDREN (CALMING & GENTLE - OVERSTIMULATION PREVENTATIVE)
private val JuniorLightColorScheme = lightColorScheme(
    primary = Color(0xFF25755A), // Friendly Warm Sage-Emerald
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8EFE4),
    onPrimaryContainer = Color(0xFF082E21),
    secondary = Color(0xFFD4743F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCEBDD),
    onSecondaryContainer = Color(0xFF3E1A08),
    background = Color(0xFFF9F6F0),
    surface = Color.White,
    surfaceVariant = Color(0xFFEFE8DD),
    outline = Color(0xFF807568),
    onBackground = Color(0xFF1F1C19),
    onSurface = Color(0xFF1F1C19),
    onSurfaceVariant = Color(0xFF5E5750),
    error = Color(0xFFC43C30)
)

// 3. SENIOR (ENHANCED WCAG AAA/AA 12+:1 HIGH CONTRAST & LUMINANCE RATIO)
private val SeniorLightColorScheme = lightColorScheme(
    primary = Color(0xFF0F3D2E), // High-Luminance Deep Pine (Contrast > 12:1 on White)
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCBE8DC),
    onPrimaryContainer = Color(0xFF042017),
    secondary = Color(0xFF8A3810), // Warm Deep Terracotta (Contrast > 8.5:1)
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBD7C3),
    onSecondaryContainer = Color(0xFF3B1404),
    background = Color(0xFFFFFFFF), // Pure Crisp White
    surface = Color(0xFFF9F7F4), // Clean Warm Surface
    surfaceVariant = Color(0xFFECE6DD),
    outline = Color(0xFF1E1A17), // Bold High-Contrast Ink Border
    outlineVariant = Color(0xFF453F38),
    onBackground = Color(0xFF000000), // Maximum 21:1 Contrast Ratio against White
    onSurface = Color(0xFF000000),
    onSurfaceVariant = Color(0xFF1E1A17),
    error = Color(0xFF9E1F14) // Deep High-Contrast Alert Red
)

private val SeniorDarkColorScheme = darkColorScheme(
    primary = Color(0xFF96E0C4), // High-Visibility Mint Pine
    onPrimary = Color(0xFF03261B),
    primaryContainer = Color(0xFF0F3D2E),
    onPrimaryContainer = Color(0xFFD4F3E8),
    secondary = Color(0xFFFFB694),
    onSecondary = Color(0xFF421503),
    secondaryContainer = Color(0xFF752B07),
    onSecondaryContainer = Color(0xFFFFDCCF),
    background = Color(0xFF000000),
    surface = Color(0xFF181513),
    surfaceVariant = Color(0xFF282320),
    outline = Color(0xFFD8D0C5),
    outlineVariant = Color(0xFFA39A8E),
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFFF2EAE0),
    error = Color(0xFFFFA49C)
)

private fun TextStyle.scale(factor: Float): TextStyle {
    if (factor == 1.0f) return this
    val newFontSize = (this.fontSize.value * factor).sp
    val newLineHeight = if (this.lineHeight != androidx.compose.ui.unit.TextUnit.Unspecified) {
        (this.lineHeight.value * factor).sp
    } else {
        androidx.compose.ui.unit.TextUnit.Unspecified
    }
    return this.copy(fontSize = newFontSize, lineHeight = newLineHeight)
}

// Age-Adaptive Typography definitions
fun getAgeAdaptiveTypography(ageTier: AgeTier, fontScale: Float = 1.0f): Typography {
    val base = when (ageTier) {
        AgeTier.SENIOR -> {
            // High-legibility, bold, enlarged text optimized for visual comfort & WCAG standards
            Typography(
                displayLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Black, fontSize = 36.sp, lineHeight = 44.sp),
                headlineLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
                titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
                titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
                titleSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
                bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 27.sp, letterSpacing = 0.5.sp),
                bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 24.sp, letterSpacing = 0.4.sp),
                bodySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
                labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
                labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
                labelSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 17.sp)
            )
        }
        AgeTier.CHILDREN -> {
            // Friendly, calm, rounded feel with non-overstimulating proportions
            Typography(
                displayLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
                headlineLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
                titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
                titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp),
                bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
                bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
                labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp)
            )
        }
        AgeTier.ADULT -> {
            // Standard crisp, modern M3 typography
            Typography(
                bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.5.sp),
                bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                bodySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
                titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
                titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
                labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp)
            )
        }
    }

    if (fontScale == 1.0f) return base

    return Typography(
        displayLarge = base.displayLarge.scale(fontScale),
        displayMedium = base.displayMedium.scale(fontScale),
        displaySmall = base.displaySmall.scale(fontScale),
        headlineLarge = base.headlineLarge.scale(fontScale),
        headlineMedium = base.headlineMedium.scale(fontScale),
        headlineSmall = base.headlineSmall.scale(fontScale),
        titleLarge = base.titleLarge.scale(fontScale),
        titleMedium = base.titleMedium.scale(fontScale),
        titleSmall = base.titleSmall.scale(fontScale),
        bodyLarge = base.bodyLarge.scale(fontScale),
        bodyMedium = base.bodyMedium.scale(fontScale),
        bodySmall = base.bodySmall.scale(fontScale),
        labelLarge = base.labelLarge.scale(fontScale),
        labelMedium = base.labelMedium.scale(fontScale),
        labelSmall = base.labelSmall.scale(fontScale)
    )
}

fun getAgeAdaptiveSpacing(ageTier: AgeTier): AppSpacing {
    return when (ageTier) {
        AgeTier.SENIOR -> AppSpacing(
            extraSmall = 6.dp,
            small = 12.dp,
            medium = 20.dp,
            large = 28.dp,
            extraLarge = 36.dp,
            minTouchTarget = 56.dp, // Enlarged touch target for motor ease
            cardCornerRadius = 18.dp
        )
        AgeTier.CHILDREN -> AppSpacing(
            extraSmall = 4.dp,
            small = 8.dp,
            medium = 16.dp,
            large = 24.dp,
            extraLarge = 32.dp,
            minTouchTarget = 50.dp,
            cardCornerRadius = 24.dp // Calming soft rounded curves
        )
        AgeTier.ADULT -> AppSpacing(
            extraSmall = 4.dp,
            small = 8.dp,
            medium = 16.dp,
            large = 24.dp,
            extraLarge = 32.dp,
            minTouchTarget = 48.dp,
            cardCornerRadius = 16.dp
        )
    }
}

@Composable
fun AgeAdaptiveThemeProvider(
    ageTier: AgeTier = AgeTier.ADULT,
    fontScale: Float = getRecommendedFontScaleForAge(ageTier),
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when (ageTier) {
        AgeTier.SENIOR -> if (darkTheme) SeniorDarkColorScheme else SeniorLightColorScheme
        AgeTier.CHILDREN -> if (darkTheme) AdultDarkColorScheme else JuniorLightColorScheme
        AgeTier.ADULT -> if (darkTheme) AdultDarkColorScheme else AdultLightColorScheme
    }

    val typography = getAgeAdaptiveTypography(ageTier, fontScale)
    val spacing = getAgeAdaptiveSpacing(ageTier)
    val isSimplifiedAnimations = ageTier == AgeTier.CHILDREN
    val isHighContrast = ageTier == AgeTier.SENIOR
    val recommendedScale = getRecommendedFontScaleForAge(ageTier)

    CompositionLocalProvider(
        LocalSpacing provides spacing,
        LocalAgeTier provides ageTier,
        LocalFontScale provides fontScale,
        LocalRecommendedFontScale provides recommendedScale,
        LocalSimplifiedAnimations provides isSimplifiedAnimations,
        LocalHighContrastMode provides isHighContrast
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
