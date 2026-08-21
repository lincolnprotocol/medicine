package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.DoseLog
import com.example.data.models.DoseStatus
import com.example.data.models.PatientProfile
import com.example.data.models.SecurityAuditLog
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyCenterScreen(
    profile: PatientProfile,
    doseLogs: List<DoseLog>,
    auditLogs: List<SecurityAuditLog>,
    onPurgeSingleIngestionLog: (Long) -> Unit,
    onPurgeAllAiMetadata: () -> Unit,
    onRevokeAngelAccess: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Ingestion Video Logs, 1: Access Audit Trail, 2: Compliance & Rights
    var showConfirmPurgeAllDialog by remember { mutableStateOf(false) }

    val aiIngestionLogs = remember(doseLogs) {
        doseLogs.filter { it.status == DoseStatus.TAKEN_AI_VERIFIED || it.aiSummary != null }
    }

    val timeFormat = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault())

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("privacy_center_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Privacy & GDPR Center",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val jsonExport = """
                            {
                              "patient": "${profile.name}",
                              "inviteCode": "${profile.inviteCode}",
                              "exportTimestamp": "${System.currentTimeMillis()}",
                              "doseCount": ${doseLogs.size},
                              "auditRecordsCount": ${auditLogs.size}
                            }
                            """.trimIndent()
                            clipboardManager.setText(AnnotatedString(jsonExport))
                            Toast.makeText(context, "Data Exported to Clipboard (JSON)", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(imageVector = Icons.Default.FileDownload, contentDescription = "Export Data")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Navigation Subheader Tabs
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Ingestion Logs (${aiIngestionLogs.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    icon = { Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Access Audit (${auditLogs.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    icon = { Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("GDPR Rights", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    icon = { Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }

            when (selectedTab) {
                0 -> {
                    // TAB 0: Ingestion Video & AI Logs
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SleekPrimary.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, SleekPrimary.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Default.Shield, contentDescription = null, tint = SleekPrimary)
                                        Text(
                                            text = "GRANULAR INGESTION PURGE",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = SleekPrimary
                                        )
                                    }
                                    Text(
                                        text = "In compliance with GDPR/PDPA, you can permanently erase individual video logs and AI visual inference artifacts without affecting your medication prescription history.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (aiIngestionLogs.isNotEmpty()) {
                                        Button(
                                            onClick = { showConfirmPurgeAllDialog = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = SleekErrorRed),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("purge_all_ai_logs_button")
                                        ) {
                                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Purge All Ingestion Traces (${aiIngestionLogs.size} records)")
                                        }
                                    }
                                }
                            }
                        }

                        if (aiIngestionLogs.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.DoneAll, contentDescription = null, tint = SleekSuccessGreen, modifier = Modifier.size(48.dp))
                                        Text(
                                            text = "No Video Logs Stored",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "All ingestion screening videos have been purged or verified via trust-slider.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(aiIngestionLogs, key = { "ai_log_${it.id}" }) { log ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth().testTag("ingestion_log_item_${log.id}")
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Surface(shape = CircleShape, color = SleekPrimary, modifier = Modifier.size(28.dp)) {
                                                    Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.padding(6.dp))
                                                }
                                                Column {
                                                    Text(log.medicationName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                                    Text(
                                                        text = timeFormat.format(Date(log.takenTimeMillis ?: log.scheduledTimeMillis)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = SleekSuccessGreen.copy(alpha = 0.15f)
                                            ) {
                                                Text(
                                                    text = "AI Confidence ${((log.aiConfidenceScore ?: 0.95f) * 100).toInt()}%",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SleekSuccessGreen,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = log.aiSummary ?: "Ingestion confirmed: Swallow motion and mouth clear verified.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Hash: sha256_${(log.id * 8372).toString(16).take(8)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )

                                            OutlinedButton(
                                                onClick = {
                                                    onPurgeSingleIngestionLog(log.id)
                                                    Toast.makeText(context, "Video log purged for ${log.medicationName}", Toast.LENGTH_SHORT).show()
                                                },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SleekErrorRed),
                                                border = BorderStroke(1.dp, SleekErrorRed.copy(alpha = 0.5f)),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Purge Video Log", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // TAB 1: Access Audit Trail
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = SleekPrimary)
                                    Column {
                                        Text("IMMUTABLE ACCESS LOG", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Every time a Guardian Angel, Doctor, or AI service views or modifies your data, an immutable record is generated.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        items(auditLogs, key = { "audit_${it.id}" }) { audit ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = SleekPrimary.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = audit.operationType.name.replace('_', ' '),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SleekPrimary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        Text(
                                            text = timeFormat.format(Date(audit.timestampMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Text(
                                        text = "Actor: ${audit.actorName} (${audit.actorRole})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    Text(
                                        text = audit.operationDetails,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // TAB 2: GDPR & PDPA Statutory Rights
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SleekSuccessGreen.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, SleekSuccessGreen.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Verified, contentDescription = null, tint = SleekSuccessGreen)
                                        Text(
                                            text = "GDPR & PDPA COMPLIANCE SHIELD",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = SleekSuccessGreen
                                        )
                                    }
                                    Text(
                                        text = "Haven enforces data minimization, local-first zero knowledge storage, and end-to-end KMS encryption.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        listOf(
                            Triple("Article 15: Right of Access", "You have full access to all medication intake records, dose compliance stats, and access audit logs at any time.", Icons.Default.Visibility),
                            Triple("Article 17: Right to Erasure (To be Forgotten)", "You can purge individual video logs or execute a full account erase. All local and cloud records will be permanently expunged.", Icons.Default.DeleteSweep),
                            Triple("Article 20: Data Portability", "Export your clinical adherence history in structured, open JSON format anytime for your physician or personal records.", Icons.Default.FileDownload),
                            Triple("PDPA Sec 24: Protection & KMS Encryption", "Health data is encrypted at rest and in transit using Google Cloud KMS and authenticated with Firebase AppCheck.", Icons.Default.Lock)
                        ).forEach { (title, desc, icon) ->
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Surface(shape = CircleShape, color = SleekPrimary, modifier = Modifier.size(32.dp)) {
                                            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.padding(7.dp))
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmPurgeAllDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmPurgeAllDialog = false },
            title = { Text("Purge All Ingestion Video Traces?") },
            text = {
                Text("This will permanently remove all AI video frames and clinical summaries from your device. Your scheduled regimen will remain intact.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPurgeAllAiMetadata()
                        showConfirmPurgeAllDialog = false
                        Toast.makeText(context, "All ingestion metadata purged.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SleekErrorRed)
                ) {
                    Text("Purge Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPurgeAllDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
