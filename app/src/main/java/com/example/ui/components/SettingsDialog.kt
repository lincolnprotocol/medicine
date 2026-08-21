package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.models.AgeTier
import com.example.data.models.PatientProfile
import com.example.data.models.TrustInteractionMode
import com.example.data.repository.AuthState
import com.example.ui.theme.SleekAccentAmber
import com.example.ui.theme.SleekAlertRed
import com.example.ui.theme.SleekPrimary
import com.example.ui.theme.SleekSuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
    profile: PatientProfile,
    authState: AuthState,
    selectedTrustMode: TrustInteractionMode,
    onTrustModeChanged: (TrustInteractionMode) -> Unit,
    onAgeChanged: (Int) -> Unit,
    onAgeTierChanged: (AgeTier) -> Unit = {},
    onGenerateNewInviteCode: () -> Unit,
    onOpenInviteCodeScreen: () -> Unit,
    onTestNotificationAlert: () -> Unit,
    onGoogleSignInClick: (Context) -> Unit,
    onSignOutClick: () -> Unit,
    onDeleteAccount: () -> Unit,
    onRestartOnboarding: () -> Unit,
    onOpenAdherenceReport: () -> Unit,
    onOpenAuditLogs: () -> Unit = {},
    onOpenDataHealth: () -> Unit = {},
    currentFontScale: Float = 1.0f,
    onFontScaleChanged: (Float) -> Unit = {},
    onResetFontScale: () -> Unit = {},
    isBiometricEnabled: Boolean = false,
    onToggleBiometrics: (Boolean) -> Unit = {},
    onOpenAccessibilitySettings: () -> Unit = {},
    onOpenPrivacyCenter: () -> Unit = {},
    onOpenEmergencyKit: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var localAgeText by remember(profile.age) { mutableStateOf(profile.age.toString()) }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountConfirm = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = SleekAlertRed) },
            title = { Text("Delete Account & Erase All Data?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This action cannot be undone. In accordance with SG PDPA and healthcare privacy laws, your cloud profile, authentication tokens, guardian pairings, medication logs, and local database will be permanently wiped."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAccount()
                        showDeleteAccountConfirm = false
                        Toast.makeText(context, "Account and all data deleted.", Toast.LENGTH_LONG).show()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SleekAlertRed)
                ) {
                    Text("Permanently Delete Account")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .testTag("settings_dialog"),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SleekPrimary,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.padding(8.dp))
                        }
                        Column {
                            Text(
                                text = "Settings & Preferences",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Account, notifications, theme & privacy",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // 1. AGE-ADAPTIVE DYNAMIC THEME SELECTOR
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Palette, contentDescription = null, tint = SleekPrimary)
                                Text(
                                    text = "Patient Age & Adaptive Display",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when (profile.ageTier) {
                                    AgeTier.CHILDREN -> Color(0xFF006C5F)
                                    AgeTier.ADULT -> SleekPrimary
                                    AgeTier.SENIOR -> Color(0xFF1E3A8A)
                                }
                            ) {
                                Text(
                                    text = profile.ageTier.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "Set your age to calibrate visual layout, contrast, and touch accessibility:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Age Stepper & Direct Number Input
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val current = profile.age
                                    if (current > 1) {
                                        val newAge = current - 1
                                        localAgeText = newAge.toString()
                                        onAgeChanged(newAge)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(44.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("-", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedTextField(
                                value = localAgeText,
                                onValueChange = { input ->
                                    if (input.all { it.isDigit() } && input.length <= 3) {
                                        localAgeText = input
                                        input.toIntOrNull()?.let { validAge ->
                                            if (validAge in 1..120) {
                                                onAgeChanged(validAge)
                                            }
                                        }
                                    }
                                },
                                label = { Text("Patient Age") },
                                suffix = { Text("y/o") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedButton(
                                onClick = {
                                    val current = profile.age
                                    if (current < 110) {
                                        val newAge = current + 1
                                        localAgeText = newAge.toString()
                                        onAgeChanged(newAge)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(44.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Quick Age Presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(10 to "Kid (10)", 16 to "Youth (16)", 28 to "Adult (28)", 62 to "Senior (62)", 75 to "Senior (75+)").forEach { (presetAge, label) ->
                                val isSelected = profile.age == presetAge
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = if (isSelected) BorderStroke(1.dp, SleekPrimary) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            localAgeText = presetAge.toString()
                                            onAgeChanged(presetAge)
                                        }
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 9.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 5.dp, horizontal = 2.dp)
                                    )
                                }
                            }
                        }

                        // Active Tier Details Box
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = when (profile.ageTier) {
                                        AgeTier.CHILDREN -> Icons.Default.Stars
                                        AgeTier.ADULT -> Icons.Default.Tune
                                        AgeTier.SENIOR -> Icons.Default.Visibility
                                    },
                                    contentDescription = null,
                                    tint = when (profile.ageTier) {
                                        AgeTier.CHILDREN -> Color(0xFF006C5F)
                                        AgeTier.ADULT -> SleekPrimary
                                        AgeTier.SENIOR -> Color(0xFF1E3A8A)
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "${profile.ageTier.ageBracketText}: ${profile.ageTier.description}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // 1.5 ACCESSIBILITY & FONT SCALE SETTINGS (REAL-TIME SLIDER)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("accessibility_settings_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, SleekPrimary.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.FormatSize, contentDescription = null, tint = SleekPrimary)
                                Text(
                                    text = "Accessibility & Vision Scaling",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            TextButton(
                                onClick = onResetFontScale,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("settings_reset_font_button")
                            ) {
                                Text("Reset Default", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SleekPrimary)
                            }
                        }

                        Text(
                            text = "Current Font Scale: ${String.format("%.2f", currentFontScale)}x (Real-time app-wide font resizing)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Slider(
                            value = currentFontScale,
                            onValueChange = onFontScaleChanged,
                            valueRange = 0.75f..1.60f,
                            steps = 16,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_font_scale_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    onDismiss()
                                    onOpenAccessibilitySettings()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Full Accessibility Studio", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            FilledTonalButton(
                                onClick = {
                                    onDismiss()
                                    onOpenEmergencyKit()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = SleekAlertRed.copy(alpha = 0.15f), contentColor = SleekAlertRed),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.MedicalServices, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Emergency Kit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 1.8 BIOMETRIC SECURITY LOCK
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SleekPrimary.copy(alpha = 0.12f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = SleekPrimary, modifier = Modifier.padding(8.dp))
                            }
                            Column {
                                Text("Biometric App Lock", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text("Require fingerprint / face unlock to view medications", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Switch(
                            checked = isBiometricEnabled,
                            onCheckedChange = onToggleBiometrics,
                            modifier = Modifier.testTag("biometric_lock_toggle")
                        )
                    }
                }

                // 2. GUARDIAN ANGEL INVITE CODE (PROMINENT)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.5.dp, SleekPrimary.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.QrCode, contentDescription = null, tint = SleekPrimary)
                                Text(
                                    text = "Guardian Angel Pairing Code",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SleekPrimary
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "Share this 6-digit code with your guardian so they can track your acute regimen in real-time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )

                        // Invite Code Banner
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, SleekPrimary.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "YOUR INVITE CODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = profile.inviteCode,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 2.sp,
                                        color = SleekPrimary
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Haven Invite Code", profile.inviteCode))
                                            Toast.makeText(context, "Code ${profile.inviteCode} copied!", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Code", tint = SleekPrimary)
                                    }

                                    IconButton(onClick = onGenerateNewInviteCode) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Regenerate Code", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onDismiss()
                                onOpenInviteCodeScreen()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = SleekPrimary)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Dedicated Pairing Screen")
                        }
                    }
                }

                // 3. WORKMANAGER LOCAL NOTIFICATIONS
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = SleekPrimary)
                            Text(
                                text = "WorkManager Medication Alerts",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "Background alerts are scheduled directly into Android's WorkManager to guarantee timely dose reminders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedButton(
                            onClick = {
                                onTestNotificationAlert()
                                Toast.makeText(context, "WorkManager alert triggered!", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.NotificationAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Trigger Test Medication Alarm Now")
                        }
                    }
                }

                // 4. CLOUD PERSISTENCE & GOOGLE LOGIN / LOGOUT
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, tint = SleekPrimary)
                                Text(
                                    text = "Authentication & Cloud Sync",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (authState.isAuthenticated) SleekSuccessGreen else SleekAccentAmber
                            ) {
                                Text(
                                    text = if (authState.isAuthenticated) "AUTHENTICATED" else "GUEST / LOCAL",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (authState.isAuthenticated) Color.White else Color.Black,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = if (authState.isAuthenticated)
                                "Logged in as ${authState.displayName ?: authState.userEmail ?: "User"}. Cloud Firestore synchronization is active."
                            else
                                "Currently in local offline-first mode. Sign in to sync acute logs with your Guardian Angel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!authState.isAuthenticated) {
                            Button(
                                onClick = { onGoogleSignInClick(context) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SleekPrimary)
                            ) {
                                Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Log In with Google")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    onSignOutClick()
                                    Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Log Out")
                            }
                        }
                    }
                }

                // 5. QUICK ACTIONS (Onboarding, Reports, Audit Trail & Data Health)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onRestartOnboarding()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.HelpOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Guide", fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenAdherenceReport()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reports", fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenAuditLogs()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SleekPrimary),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Audit Trail", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // 6. DATA HEALTH & PDPA PRIVACY CONSOLE
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("data_health_settings_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, SleekSuccessGreen.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = SleekSuccessGreen)
                                Text(
                                    text = "Data Health & Privacy",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = SleekSuccessGreen.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "PDPA SEC 24",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekSuccessGreen,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "Manage storage footprint, purge AI screening metadata/video hashes, and execute granular Right to be Forgotten requests.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    onDismiss()
                                    onOpenPrivacyCenter()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = SleekSuccessGreen.copy(alpha = 0.15f),
                                    contentColor = SleekSuccessGreen
                                ),
                                modifier = Modifier.weight(1f).testTag("open_privacy_center_button")
                            ) {
                                Icon(Icons.Default.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Privacy Center", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }

                            FilledTonalButton(
                                onClick = {
                                    onDismiss()
                                    onOpenDataHealth()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = SleekPrimary.copy(alpha = 0.12f),
                                    contentColor = SleekPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ManageAccounts, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Data Health", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }

                // 7. DANGER ZONE: ACCOUNT DELETION & COMPLETE DATA ERASURE (PATIENTS & ANGELS)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SleekAlertRed.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, SleekAlertRed.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = SleekAlertRed)
                            Text(
                                text = "Account & Data Right to Erasure",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SleekAlertRed
                            )
                        }

                        Text(
                            text = "Delete your user/angel account and purge all records from this device and the cloud. In compliance with data ownership rights.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { showDeleteAccountConfirm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_account_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SleekAlertRed)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete Account & Wipe Data", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

