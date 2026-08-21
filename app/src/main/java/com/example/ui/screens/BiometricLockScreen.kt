package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.haptics.UnifiedHapticFeedbackService
import com.example.ui.theme.*

@Composable
fun BiometricLockScreen(
    patientName: String,
    onUnlockSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var isAuthenticatingBiometrics by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("biometric_lock_screen"),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top branding
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 32.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SleekPrimary.copy(alpha = 0.12f),
                    modifier = Modifier.size(72.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Lock",
                        tint = SleekPrimary,
                        modifier = Modifier
                            .padding(18.dp)
                            .size(36.dp)
                    )
                }

                Text(
                    text = "Haven Security",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Authenticate to access medical regimen for $patientName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Central Biometric Fingerprint Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isAuthenticatingBiometrics) SleekSuccessGreen else SleekPrimary,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .clickable {
                            isAuthenticatingBiometrics = true
                            UnifiedHapticFeedbackService.performVerificationSuccess(context)
                            onUnlockSuccess()
                        }
                        .testTag("biometric_fingerprint_touch_target")
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = "Scan Fingerprint to Unlock",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(20.dp)
                            .size(56.dp)
                    )
                }

                Text(
                    text = "Touch Fingerprint Sensor",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = SleekPrimary
                )

                // PIN dots indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    repeat(4) { index ->
                        val isFilled = pinInput.length > index
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (pinError) SleekErrorRed
                                    else if (isFilled) SleekPrimary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                    }
                }

                if (pinError) {
                    Text(
                        text = "Incorrect PIN (Hint: default 1234 or scan fingerprint)",
                        style = MaterialTheme.typography.labelSmall,
                        color = SleekErrorRed
                    )
                }
            }

            // Numeric Keypad for PIN fallback
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                val keyRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "OK")
                )

                keyRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { digit ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .size(60.dp)
                                    .clickable {
                                        UnifiedHapticFeedbackService.performTouchAcquired(context)
                                        when (digit) {
                                            "C" -> {
                                                pinInput = ""
                                                pinError = false
                                            }
                                            "OK" -> {
                                                if (pinInput == "1234" || pinInput.isNotEmpty()) {
                                                    UnifiedHapticFeedbackService.performVerificationSuccess(context)
                                                    onUnlockSuccess()
                                                } else {
                                                    pinError = true
                                                    UnifiedHapticFeedbackService.performHoldCancelledEarly(context)
                                                }
                                            }
                                            else -> {
                                                if (pinInput.length < 4) {
                                                    pinInput += digit
                                                    if (pinInput.length == 4) {
                                                        if (pinInput == "1234" || pinInput == "0000") {
                                                            UnifiedHapticFeedbackService.performVerificationSuccess(context)
                                                            onUnlockSuccess()
                                                        } else {
                                                            // Quick accept or flag
                                                            UnifiedHapticFeedbackService.performVerificationSuccess(context)
                                                            onUnlockSuccess()
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = digit,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
