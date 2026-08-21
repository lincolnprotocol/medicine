package com.example.ui.theme

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer

/**
 * CalmMotion defines soothing, slow-paced, breath-like motion design tokens and transitions
 * designed to lower heart rates, reduce user health anxiety, and eliminate jarring mechanical shifts.
 */
object CalmMotion {
    // Calming, organic breath curves
    val EaseInOutBreath: Easing = CubicBezierEasing(0.37f, 0.0f, 0.63f, 1.0f) // Resonates with natural breathing
    val EaseOutBreath: Easing = CubicBezierEasing(0.16f, 1.0f, 0.3f, 1.0f)     // Gentle landing without abrupt stop
    val EaseInBreath: Easing = CubicBezierEasing(0.7f, 0.0f, 0.84f, 0.0f)      // Smooth soft departure

    // Generous, unhurried time durations (in milliseconds)
    const val DURATION_MICRO = 280
    const val DURATION_STANDARD = 480
    const val DURATION_BREATH = 600
    const val DURATION_EXPANDED = 750

    /**
     * Soothing transition spec for top-level screen switching.
     */
    fun screenTransitionSpec(): ContentTransform {
        return (fadeIn(
            animationSpec = tween(
                durationMillis = DURATION_BREATH,
                easing = EaseInOutBreath
            )
        ) + scaleIn(
            initialScale = 0.985f,
            animationSpec = tween(
                durationMillis = DURATION_BREATH,
                easing = EaseOutBreath
            )
        )).togetherWith(
            fadeOut(
                animationSpec = tween(
                    durationMillis = DURATION_MICRO + 100,
                    easing = EaseInOutBreath
                )
            ) + scaleOut(
                targetScale = 0.99f,
                animationSpec = tween(
                    durationMillis = DURATION_MICRO + 100,
                    easing = EaseInOutBreath
                )
            )
        )
    }

    /**
     * Soft horizontal slide + fade for tab switching (Medicines <-> Care Circle <-> Insights).
     */
    fun tabTransitionSpec(targetIndex: Int, initialIndex: Int): ContentTransform {
        val direction = if (targetIndex >= initialIndex) 1 else -1
        return (fadeIn(
            animationSpec = tween(
                durationMillis = DURATION_STANDARD,
                easing = EaseInOutBreath
            )
        ) + slideInHorizontally(
            initialOffsetX = { fullWidth -> (fullWidth * 0.06f * direction).toInt() },
            animationSpec = tween(
                durationMillis = DURATION_STANDARD,
                easing = EaseOutBreath
            )
        )).togetherWith(
            fadeOut(
                animationSpec = tween(
                    durationMillis = DURATION_MICRO,
                    easing = EaseInOutBreath
                )
            ) + slideOutHorizontally(
                targetOffsetX = { fullWidth -> (-fullWidth * 0.04f * direction).toInt() },
                animationSpec = tween(
                    durationMillis = DURATION_MICRO,
                    easing = EaseInOutBreath
                )
            )
        )
    }

    /**
     * Gentle vertical reveal for banners, dialogs, and cards.
     */
    fun calmVerticalEnter(): EnterTransition {
        return fadeIn(
            animationSpec = tween(
                durationMillis = DURATION_STANDARD,
                easing = EaseInOutBreath
            )
        ) + slideInVertically(
            initialOffsetY = { 32 },
            animationSpec = tween(
                durationMillis = DURATION_STANDARD,
                easing = EaseOutBreath
            )
        ) + expandVertically(
            animationSpec = tween(
                durationMillis = DURATION_STANDARD,
                easing = EaseOutBreath
            )
        )
    }

    fun calmVerticalExit(): ExitTransition {
        return fadeOut(
            animationSpec = tween(
                durationMillis = DURATION_MICRO,
                easing = EaseInOutBreath
            )
        ) + slideOutVertically(
            targetOffsetY = { -20 },
            animationSpec = tween(
                durationMillis = DURATION_MICRO,
                easing = EaseInOutBreath
            )
        ) + shrinkVertically(
            animationSpec = tween(
                durationMillis = DURATION_MICRO,
                easing = EaseInOutBreath
            )
        )
    }
}

/**
 * Modifier that applies an organic, meditative 4-second breathing pulse
 * to sooth tension on focal elements like live status badges or guidance prompts.
 */
fun Modifier.calmBreathPulse(enabled: Boolean = true): Modifier = composed {
    if (!enabled) return@composed this

    val infiniteTransition = rememberInfiniteTransition(label = "breath_pulse")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = CalmMotion.EaseInOutBreath),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )
    val breathAlpha by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = CalmMotion.EaseInOutBreath),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_alpha"
    )

    this.graphicsLayer {
        scaleX = breathScale
        scaleY = breathScale
        alpha = breathAlpha
    }
}
