package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import com.example.data.models.DoseLog
import com.example.data.models.Medication
import com.example.data.models.PatientProfile
import com.example.data.models.SecurityAuditLog
import com.example.ui.theme.SleekAccentAmber
import com.example.ui.theme.SleekAlertRed
import com.example.ui.theme.SleekPrimary
import com.example.ui.theme.SleekSuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataHealthDialog(
    profile: PatientProfile,
    medications: List<Medication>,
    doseLogs: List<DoseLog>,
    auditLogs: List<SecurityAuditLog>,
    onPurgeAiMetadata: () -> Unit,
    onPurgeHistoricalLogs: (Int) -> Unit,
    onRevokeAllAngels: () -> Unit,
    onCompleteRightToErasure: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showConfirmAiPurge by remember { mutableStateOf(false) }
    var showConfirmHistoricalPurge by remember { mutableStateOf(false) }
    var showConfirmRevokeAll by remember { mutableStateOf(false) }
    var showConfirmFullErasure by remember { mutableStateOf(false) }

    val aiVerifiedCount = doseLogs.count { it.aiSummary != null && it.aiSummary != "[PDPA PURGED]" }
    val completedLogsCount = doseLogs.count { it.status.name.startsWith("TAKEN") || it.status.name == "MISSED" }

    // Confirmation Modals
    if (showConfirmAiPurge) {
        AlertDialog(
            onDismissRequest = { showConfirmAiPurge = false },
            icon = { Icon(Icons.Default.CleaningServices, contentDescription = null, tint = SleekAccentAmber) },
            title = { Text("Purge AI Vision & Telemetry Metadata?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This will securely wipe all Gemini AI clinical summaries, confidence scores, and vision prompt traces from both local storage and cloud mirrors. Your prescription schedules will remain active."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPurgeAiMetadata()
                        showConfirmAiPurge = false
                        Toast.makeText(context, "AI Vision metadata permanently purged.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SleekAccentAmber)
                ) {
                    Text("Purge AI Metadata", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmAiPurge = false }) { Text("Cancel") }
            }
        )
    }

    if (showConfirmHistoricalPurge) {
        AlertDialog(
            onDismissRequest = { showConfirmHistoricalPurge = false },
            icon = { Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = SleekAlertRed) },
            title = { Text("Purge Completed Dose Records?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "All historical taken and missed dose logs will be permanently erased. Upcoming scheduled doses will remain active so you can continue your acute course."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPurgeHistoricalLogs(0)
                        showConfirmHistoricalPurge = false
                        Toast.makeText(context, "Historical dose records purged.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SleekAlertRed)
                ) {
                    Text("Permanently Erase Logs")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmHistoricalPurge = false }) { Text("Cancel") }
            }
        )
    }

    if (showConfirmRevokeAll) {
        AlertDialog(
            onDismissRequest = { showConfirmRevokeAll = false },
            icon = { Icon(Icons.Default.LinkOff, contentDescription = null, tint = SleekAlertRed) },
            title = { Text("Revoke All Guardian Angels?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "All paired caregivers and family members will immediately lose visibility into your medication schedules, adherence logs, and alert notifications."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRevokeAllAngels()
                        showConfirmRevokeAll = false
                        Toast.makeText(context, "All Guardian Angel authorizations revoked.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SleekAlertRed)
                ) {
                    Text("Revoke All Access")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmRevokeAll = false }) { Text("Cancel") }
            }
        )
    }

    if (showConfirmFullErasure) {
        AlertDialog(
            onDismissRequest = { showConfirmFullErasure = false },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = SleekAlertRed) },
            title = { Text("PDPA Article 24: Complete Right to be Forgotten?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "WARNING: This action is permanent and irreversible. Your entire patient profile, all active medication schedules, historical dose logs, notification alarms, and cloud encryption keys will be permanently erased."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCompleteRightToErasure()
                        showConfirmFullErasure = false
                        Toast.makeText(context, "Full Right to be Forgotten executed. All records erased.", Toast.LENGTH_LONG).show()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SleekAlertRed)
                ) {
                    Text("Execute Full Data Erasure")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmFullErasure = false }) { Text("Cancel") }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("data_health_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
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
                            color = SleekPrimary.copy(alpha = 0.15f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.HealthAndSafety,
                                contentDescription = null,
                                tint = SleekPrimary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Data Health & Privacy",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "PDPA Right-to-Forgotten & Minimization",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Compliance Banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SleekSuccessGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SleekSuccessGreen.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.GppGood,
                            contentDescription = null,
                            tint = SleekSuccessGreen,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = "Singapore PDPA & Health Data Compliant",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SleekSuccessGreen
                            )
                            Text(
                                text = "Zero video retention policy: camera feeds are evaluated strictly on-device/in-memory and immediately discarded post-inference.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Data Footprint Breakdown
                Text(
                    text = "Current Local & Cloud Footprint",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Regimens",
                        value = "${medications.size}",
                        subtitle = "Active prescriptions",
                        icon = Icons.Default.Medication,
                        tint = SleekPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Completed Doses",
                        value = "$completedLogsCount",
                        subtitle = "Historical records",
                        icon = Icons.Default.FactCheck,
                        tint = SleekAccentAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "AI Summaries",
                        value = "$aiVerifiedCount",
                        subtitle = "Vision telemetry logs",
                        icon = Icons.Default.AutoAwesome,
                        tint = SleekPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Video Retention",
                        value = "0 Bytes",
                        subtitle = "Zero-retention active",
                        icon = Icons.Default.VideocamOff,
                        tint = SleekSuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant)

                // Granular Purge Actions
                Text(
                    text = "Data Minimization & Erasure Controls",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                // Action 1: Purge AI Metadata
                PurgeActionCard(
                    icon = Icons.Default.CleaningServices,
                    iconTint = SleekAccentAmber,
                    title = "Purge AI Ingestion & Vision Metadata",
                    description = "Permanently remove all AI verification summaries, confidence score logs, and vision prompt traces while keeping dosage schedules.",
                    buttonText = "Purge AI Metadata ($aiVerifiedCount)",
                    buttonColor = SleekAccentAmber,
                    onClick = { showConfirmAiPurge = true }
                )

                // Action 2: Purge Historical Dose Records
                PurgeActionCard(
                    icon = Icons.Default.DeleteSweep,
                    iconTint = SleekAlertRed,
                    title = "Purge Historical Dose Logs",
                    description = "Erase all past taken and missed medication dose logs to minimize on-device and cloud health data storage.",
                    buttonText = "Purge Historical Logs ($completedLogsCount)",
                    buttonColor = SleekAlertRed,
                    onClick = { showConfirmHistoricalPurge = true }
                )

                // Action 3: Revoke All Angels
                if (profile.linkedAngelNames.isNotEmpty()) {
                    PurgeActionCard(
                        icon = Icons.Default.LinkOff,
                        iconTint = SleekAlertRed,
                        title = "Revoke All Guardian Angel Visibility",
                        description = "Immediately disconnect all ${profile.linkedAngelNames.size} linked Guardian Angels (${profile.linkedAngelNames.joinToString()}) and invalidate active pairing tokens.",
                        buttonText = "Revoke All Angels (${profile.linkedAngelNames.size})",
                        buttonColor = SleekAlertRed,
                        onClick = { showConfirmRevokeAll = true }
                    )
                }

                // Action 4: Complete Right to be Forgotten
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SleekAlertRed.copy(alpha = 0.08f)),
                    border = BorderStroke(1.5.dp, SleekAlertRed.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = SleekAlertRed)
                            Text(
                                text = "Complete Right to be Forgotten (Full Wipe)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SleekAlertRed
                            )
                        }

                        Text(
                            text = "Permanently deletes your patient identity, local SQLite tables, Cloud Firestore mirrors, Cloud KMS keys, and reminder alarms per Singapore PDPA Section 24.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { showConfirmFullErasure = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SleekAlertRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Execute Permanent Account & Data Deletion", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = tint
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PurgeActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    buttonText: String,
    buttonColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )

            FilledTonalButton(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = buttonColor.copy(alpha = 0.15f),
                    contentColor = if (buttonColor == SleekAccentAmber) Color(0xFF633B00) else buttonColor
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(buttonText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
