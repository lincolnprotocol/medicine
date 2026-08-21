package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.models.AuditOperationType
import com.example.data.models.SecurityAuditLog
import com.example.ui.theme.SleekAccentAmber
import com.example.ui.theme.SleekPrimary
import com.example.ui.theme.SleekSuccessGreen
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityAuditLogDialog(
    auditLogs: List<SecurityAuditLog>,
    onDismiss: () -> Unit
) {
    val sdf = SimpleDateFormat("MMM d, yyyy • h:mm:ss a", Locale.getDefault())

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = SleekPrimary,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Security & Audit Trail",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Immutable Guardian Operation Ledger",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Security Badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SleekSuccessGreen.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, SleekSuccessGreen.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = SleekSuccessGreen, modifier = Modifier.size(14.dp))
                            Text("Cloud KMS AES-256", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SleekSuccessGreen)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SleekPrimary.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, SleekPrimary.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = SleekPrimary, modifier = Modifier.size(14.dp))
                            Text("ReCAPTCHA AppCheck", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SleekPrimary)
                        }
                    }
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant)

                // Audit Logs List
                if (auditLogs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.HistoryEdu,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "No guardian operations recorded yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "All dose approvals, rejections, and regimen changes by Angels are logged here in real time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(auditLogs, key = { it.id }) { log ->
                            AuditLogItemCard(log = log, formattedTime = sdf.format(Date(log.timestampMillis)))
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SleekPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
private fun AuditLogItemCard(log: SecurityAuditLog, formattedTime: String) {
    val (typeColor, typeIcon, typeLabel) = when (log.operationType) {
        AuditOperationType.DOSE_APPROVED -> Triple(SleekSuccessGreen, Icons.Default.CheckCircle, "DOSE APPROVED")
        AuditOperationType.DOSE_REJECTED -> Triple(Color(0xFFBA1A1A), Icons.Default.Cancel, "DOSE REJECTED")
        AuditOperationType.MEDICATION_ADDED -> Triple(SleekPrimary, Icons.Default.AddCircle, "REGIMEN CREATED")
        AuditOperationType.MEDICATION_ADJUSTED -> Triple(SleekAccentAmber, Icons.Default.Edit, "REGIMEN ADJUSTED")
        AuditOperationType.MEDICATION_DELETED -> Triple(Color(0xFFBA1A1A), Icons.Default.Delete, "REGIMEN REMOVED")
        AuditOperationType.REMINDER_SENT -> Triple(Color(0xFF006C5F), Icons.Default.NotificationsActive, "REMINDER DISPATCHED")
        AuditOperationType.PATIENT_LINKED -> Triple(SleekPrimary, Icons.Default.Link, "PATIENT PAIRED")
        AuditOperationType.ANGEL_ACCESS_GRANTED -> Triple(SleekSuccessGreen, Icons.Default.VerifiedUser, "ANGEL ACCESS GRANTED")
        AuditOperationType.ANGEL_ACCESS_REVOKED -> Triple(Color(0xFFBA1A1A), Icons.Default.LinkOff, "ANGEL REVOKED")
        AuditOperationType.AI_METADATA_PURGED -> Triple(SleekAccentAmber, Icons.Default.CleaningServices, "AI METADATA PURGED")
        AuditOperationType.HISTORICAL_LOGS_PURGED -> Triple(Color(0xFFBA1A1A), Icons.Default.DeleteSweep, "LOGS PURGED")
        AuditOperationType.MEDICATION_RESTOCKED -> Triple(SleekSuccessGreen, Icons.Default.Inventory, "MED RESTOCKED")
        AuditOperationType.DATA_PURGE_REQUESTED -> Triple(Color(0xFFBA1A1A), Icons.Default.DeleteForever, "PDPA FULL PURGE")
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        border = BorderStroke(1.dp, typeColor.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(typeIcon, contentDescription = null, tint = typeColor, modifier = Modifier.size(16.dp))
                    Text(
                        text = typeLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = typeColor
                    )
                }

                Text(
                    text = formattedTime,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = log.operationDetails,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Actor: ${log.actorName} (${log.actorRole})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = "Device Hash: ${log.ipOrDeviceIdHash}",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
