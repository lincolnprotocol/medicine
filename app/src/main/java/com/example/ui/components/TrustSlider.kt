package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.TrustInteractionMode
import com.example.ui.theme.SleekAccentAmber
import com.example.ui.theme.SleekPrimary
import com.example.ui.theme.SleekSuccessGreen
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * High-precision tactile feedback engine for sustained Trust Slider verifications.
 * Produces progressive, accelerating rhythmic pulses as the 3-second timer advances,
 * followed by a harmonic confirmation signature upon verification.
 */
object TrustHapticEngine {
    fun triggerTouchRegistered(context: Context) {
        com.example.ui.haptics.UnifiedHapticFeedbackService.performTouchAcquired(context)
    }

    fun triggerProgressivePulse(context: Context, progressFraction: Float) {
        com.example.ui.haptics.UnifiedHapticFeedbackService.performHoldProgression(context, progressFraction)
    }

    fun triggerConfirmationSignature(context: Context) {
        com.example.ui.haptics.UnifiedHapticFeedbackService.performVerificationSuccess(context)
    }

    fun triggerEarlyReleaseCancellation(context: Context) {
        com.example.ui.haptics.UnifiedHapticFeedbackService.performHoldCancelledEarly(context)
    }
}

/**
 * Modern 'Hold-to-Verify' interaction component replacing simple sliders.
 * Requires a 3-second sustained press to trigger, delivering continuous
 * progress visual cues and tactile haptic feedback.
 */
@Composable
fun TrustSlider(
    modifier: Modifier = Modifier,
    medicationName: String,
    currentMode: TrustInteractionMode = TrustInteractionMode.TAP_AND_HOLD,
    onModeChanged: ((TrustInteractionMode) -> Unit)? = null,
    onConfirmed: () -> Unit
) {
    var activeMode by remember(currentMode) { mutableStateOf(currentMode) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Confirm Dose",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Confirm Dose",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(start = 4.dp)
                ) {
                    Text(
                        text = "Mindful Check-in",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Press and hold gently for 3 seconds once you've taken your $medicationName:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Primary 3-Second Hold to Verify
            HoldToVerifyInteraction(
                medicationName = medicationName,
                onConfirmed = onConfirmed
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Secondary option toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Alternative Gestures:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TrustInteractionMode.values().forEach { mode ->
                        val isSelected = activeMode == mode
                        AssistChip(
                            onClick = {
                                activeMode = mode
                                onModeChanged?.invoke(mode)
                            },
                            label = {
                                Text(
                                    text = when (mode) {
                                        TrustInteractionMode.TAP_AND_HOLD -> "Hold (3s)"
                                        TrustInteractionMode.SLIDE_AND_HOLD -> "Slide (3s)"
                                        TrustInteractionMode.DUAL_STEP_CONFIRM -> "2-Step"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            )
                        )
                    }
                }
            }

            if (activeMode == TrustInteractionMode.SLIDE_AND_HOLD) {
                Spacer(modifier = Modifier.height(12.dp))
                SlideAndHoldInteraction(
                    medicationName = medicationName,
                    onConfirmed = onConfirmed
                )
            } else if (activeMode == TrustInteractionMode.DUAL_STEP_CONFIRM) {
                Spacer(modifier = Modifier.height(12.dp))
                DualStepGestureInteraction(
                    medicationName = medicationName,
                    onConfirmed = onConfirmed
                )
            }
        }
    }
}

// ----------------------------------------------------
// 1. PRIMARY HOLD-TO-VERIFY (3-SECOND SUSTAINED PRESS WITH HAPTICS)
// ----------------------------------------------------
@Composable
fun HoldToVerifyInteraction(
    medicationName: String,
    modifier: Modifier = Modifier,
    onConfirmed: () -> Unit
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current

    var isPressing by remember { mutableStateOf(false) }
    var pressProgress by remember { mutableFloatStateOf(0f) }
    var isDone by remember { mutableStateOf(false) }
    var releasedEarlyWarning by remember { mutableStateOf(false) }

    LaunchedEffect(isPressing) {
        if (isPressing && !isDone) {
            releasedEarlyWarning = false
            TrustHapticEngine.triggerTouchRegistered(context)
            try {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Exception) {}

            val startTime = System.currentTimeMillis()
            val totalTime = 3000L // Strict 3.0-second sustained press
            var lastPulseStep = 0

            while (isPressing) {
                val elapsed = System.currentTimeMillis() - startTime
                val p = (elapsed.toFloat() / totalTime).coerceIn(0f, 1f)
                pressProgress = p

                // Custom progressive pulse cadence:
                // Triggers pulses every ~380ms with scaling amplitude and duration
                val currentPulseStep = (elapsed / 380).toInt()
                if (currentPulseStep > lastPulseStep) {
                    lastPulseStep = currentPulseStep
                    TrustHapticEngine.triggerProgressivePulse(context, p)
                }

                if (p >= 1f) {
                    isDone = true
                    isPressing = false
                    TrustHapticEngine.triggerConfirmationSignature(context)
                    try {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    } catch (_: Exception) {}
                    onConfirmed()
                    break
                }
                delay(20)
            }
        } else if (!isPressing && !isDone) {
            if (pressProgress > 0.05f) {
                releasedEarlyWarning = true
                TrustHapticEngine.triggerEarlyReleaseCancellation(context)
            }
            pressProgress = 0f
        }
    }

    val animatedScale by animateFloatAsState(
        targetValue = if (isPressing) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pressScale"
    )

    val surfaceColor by animateColorAsState(
        targetValue = when {
            isDone -> SleekSuccessGreen
            isPressing -> SleekAccentAmber
            else -> MaterialTheme.colorScheme.primary
        },
        label = "buttonColor"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = surfaceColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .scale(animatedScale)
                .shadow(if (isPressing) 8.dp else 2.dp, RoundedCornerShape(26.dp))
                .pointerInput(isDone) {
                    if (!isDone) {
                        detectTapGestures(
                            onPress = {
                                isPressing = true
                                tryAwaitRelease()
                                isPressing = false
                            }
                        )
                    }
                }
                .testTag("hold_to_verify_button")
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                // Background dynamic fill
                if (isPressing && !isDone) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction = pressProgress)
                            .align(Alignment.CenterStart)
                            .background(Color.White.copy(alpha = 0.25f))
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isDone -> Icons.Default.CheckCircle
                            isPressing -> Icons.Default.Fingerprint
                            else -> Icons.Default.TouchApp
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )

                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = when {
                                isDone -> "Dose Confirmed! ✨"
                                isPressing -> {
                                    val remainingSecs = (3.0 - (pressProgress * 3.0))
                                    "Holding... ${String.format(java.util.Locale.US, "%.1f", remainingSecs.coerceAtLeast(0.0))}s"
                                }
                                else -> "Hold to Confirm (3s)"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (isPressing) "Keep holding gently..." else "Feel the gentle vibration as it records",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Real-time progressive gauge
        AnimatedVisibility(visible = isPressing) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LinearProgressIndicator(
                    progress = { pressProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color.White,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        if (releasedEarlyWarning && !isDone && !isPressing) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Hold was released early. Please hold for full 3 seconds.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// 2. SLIDE AND HOLD (3s)
// ----------------------------------------------------
@Composable
private fun SlideAndHoldInteraction(
    medicationName: String,
    onConfirmed: () -> Unit
) {
    val context = LocalContext.current
    var offsetX by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isComplete by remember { mutableStateOf(false) }

    val maxDragWidth = 480f
    val threshold = 380f

    LaunchedEffect(isHolding) {
        if (isHolding && !isComplete) {
            TrustHapticEngine.triggerTouchRegistered(context)
            val startTime = System.currentTimeMillis()
            val totalHoldTime = 3000L
            var lastPulseStep = 0
            while (isHolding) {
                val elapsed = System.currentTimeMillis() - startTime
                val p = (elapsed.toFloat() / totalHoldTime).coerceIn(0f, 1f)
                holdProgress = p

                val currentPulseStep = (elapsed / 380).toInt()
                if (currentPulseStep > lastPulseStep) {
                    lastPulseStep = currentPulseStep
                    TrustHapticEngine.triggerProgressivePulse(context, p)
                }

                if (p >= 1f) {
                    isComplete = true
                    isHolding = false
                    TrustHapticEngine.triggerConfirmationSignature(context)
                    onConfirmed()
                    break
                }
                delay(20)
            }
        } else if (!isHolding && !isComplete) {
            if (holdProgress > 0.05f) {
                TrustHapticEngine.triggerEarlyReleaseCancellation(context)
            }
            holdProgress = 0f
            offsetX = 0f
        }
    }

    val sliderColor by animateColorAsState(
        targetValue = when {
            isComplete -> SleekSuccessGreen
            isHolding -> SleekAccentAmber
            else -> SleekPrimary
        },
        label = "sliderBg"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(29.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(29.dp))
            .testTag("trust_slider_track"),
        contentAlignment = Alignment.CenterStart
    ) {
        val fillWidthFraction = if (isHolding) holdProgress else (offsetX / maxDragWidth).coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction = fillWidthFraction)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            if (isHolding) SleekAccentAmber else MaterialTheme.colorScheme.primary
                        )
                    )
                )
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = when {
                    isComplete -> "Dose Confirmed!"
                    isHolding -> "HOLDING... ${(3 - (holdProgress * 3)).toInt() + 1}s"
                    offsetX > threshold -> "HOLD FOR 3 SECONDS"
                    else -> "SLIDE AND HOLD (3S) >>"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = if (isHolding) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .padding(4.dp)
                .size(50.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(sliderColor)
                .testTag("trust_slider_thumb")
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { isHolding = false },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val newOffset = (offsetX + dragAmount.x).coerceIn(0f, maxDragWidth)
                            offsetX = newOffset
                            if (newOffset >= threshold && !isHolding && !isComplete) {
                                isHolding = true
                            } else if (newOffset < threshold && isHolding) {
                                isHolding = false
                            }
                        },
                        onDragEnd = {
                            if (offsetX >= threshold && !isComplete) {
                                isHolding = true
                            } else if (!isComplete) {
                                isHolding = false
                                offsetX = 0f
                            }
                        },
                        onDragCancel = {
                            isHolding = false
                            if (!isComplete) offsetX = 0f
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isComplete) Icons.Default.CheckCircle else if (isHolding) Icons.Default.LockClock else Icons.Default.Shield,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// ----------------------------------------------------
// 3. DUAL-STEP GESTURE (Tap to Unlock + Quick Swipe)
// ----------------------------------------------------
@Composable
private fun DualStepGestureInteraction(
    medicationName: String,
    onConfirmed: () -> Unit
) {
    val context = LocalContext.current
    var isUnlocked by remember { mutableStateOf(false) }
    var swipeOffset by remember { mutableFloatStateOf(0f) }
    var isDone by remember { mutableStateOf(false) }

    val swipeMax = 360f

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!isUnlocked && !isDone) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("dual_step_prime_button")
            ) {
                TextButton(
                    onClick = {
                        TrustHapticEngine.triggerTouchRegistered(context)
                        isUnlocked = true
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(imageVector = Icons.Default.LockOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "1. TAP TO UNLOCK SAFETY SEAL",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            // Step 2: Quick Swipe release
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (isDone) SleekSuccessGreen else MaterialTheme.colorScheme.primaryContainer)
                    .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isDone) "Dose Confirmed!" else "2. QUICK SWIPE TO CONFIRM >>",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDone) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(swipeOffset.roundToInt(), 0) }
                        .padding(4.dp)
                        .size(48.dp)
                        .shadow(3.dp, CircleShape)
                        .clip(CircleShape)
                        .background(if (isDone) Color.White else MaterialTheme.colorScheme.primary)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val newOffset = (swipeOffset + dragAmount.x).coerceIn(0f, swipeMax)
                                    swipeOffset = newOffset
                                    if (newOffset >= swipeMax * 0.8f && !isDone) {
                                        isDone = true
                                        TrustHapticEngine.triggerConfirmationSignature(context)
                                        onConfirmed()
                                    }
                                },
                                onDragEnd = {
                                    if (!isDone) {
                                        if (swipeOffset > 0f) {
                                            TrustHapticEngine.triggerEarlyReleaseCancellation(context)
                                        }
                                        swipeOffset = 0f
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Default.Check else Icons.Default.ArrowForward,
                        contentDescription = null,
                        tint = if (isDone) SleekSuccessGreen else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
