package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.models.*
import com.example.ui.components.AdherenceTrendVisualizer
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationHistoryScreen(
    doseLogs: List<DoseLog>,
    medications: List<Medication>,
    onGenerateReport: (AdherenceReportRange) -> AdherenceReport,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showReportDialog by remember { mutableStateOf(false) }
    var selectedReportRange by remember { mutableStateOf(AdherenceReportRange.WEEKLY) }
    var activeReport by remember { mutableStateOf<AdherenceReport?>(null) }

    val timeFormat = remember { SimpleDateFormat("EEE, d MMM • h:mm a", Locale.getDefault()) }
    val shortTimeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    // Sorted chronological logs (newest first)
    val sortedLogs = remember(doseLogs, selectedFilter) {
        val filtered = when (selectedFilter) {
            "AI_VERIFIED" -> doseLogs.filter { it.status == DoseStatus.TAKEN_AI_VERIFIED }
            "TRUST_SLIDER" -> doseLogs.filter { it.status == DoseStatus.TAKEN_TRUST_SLIDER }
            "MISSED" -> doseLogs.filter { it.status == DoseStatus.MISSED }
            "TAKEN" -> doseLogs.filter { it.status == DoseStatus.TAKEN_AI_VERIFIED || it.status == DoseStatus.TAKEN_TRUST_SLIDER }
            else -> doseLogs
        }
        filtered.sortedByDescending { it.takenTimeMillis ?: it.scheduledTimeMillis }
    }

    if (showReportDialog && activeReport != null) {
        AdherenceReportModal(
            report = activeReport!!,
            onDismiss = { showReportDialog = false },
            onCopyReport = { text ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Haven Adherence Report", text))
                Toast.makeText(context, "Report copied to clipboard", Toast.LENGTH_SHORT).show()
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Medication History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Intake timeline & adherence records",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = {
                            activeReport = onGenerateReport(selectedReportRange)
                            showReportDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Summarize, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Adherence Report", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
        ) {
            // Summary Header Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Intake Audit Overview",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "${doseLogs.count { it.status == DoseStatus.TAKEN_AI_VERIFIED || it.status == DoseStatus.TAKEN_TRUST_SLIDER }} / ${doseLogs.size} Logged",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // AI Verified Stat
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Videocam, contentDescription = null, tint = SleekPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("AI Video", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = "${doseLogs.count { it.status == DoseStatus.TAKEN_AI_VERIFIED }} doses",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Trust Slider Stat
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Shield, contentDescription = null, tint = SleekAccentAmber, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Honor Trust", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = "${doseLogs.count { it.status == DoseStatus.TAKEN_TRUST_SLIDER }} doses",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Missed Stat
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = SleekErrorRed, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Missed", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = "${doseLogs.count { it.status == DoseStatus.MISSED }} doses",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (doseLogs.any { it.status == DoseStatus.MISSED }) SleekErrorRed else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Visual Adherence Trends Chart Component (AI-verified, Trust Slider, Missed)
            item {
                AdherenceTrendVisualizer(
                    doseLogs = doseLogs
                )
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL" to "All Logs",
                        "TAKEN" to "All Taken",
                        "AI_VERIFIED" to "AI Verified",
                        "TRUST_SLIDER" to "Trust Slider",
                        "MISSED" to "Missed"
                    ).forEach { (key, label) ->
                        val isSelected = selectedFilter == key
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilter = key },
                            label = { Text(label, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }
                }
            }

            // Log Items
            if (sortedLogs.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(imageVector = Icons.Default.EventNote, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No medication logs match this filter", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(sortedLogs, key = { "history_${it.id}" }) { log ->
                    DoseHistoryCard(
                        log = log,
                        timeFormat = timeFormat
                    )
                }
            }
        }
    }
}

@Composable
private fun DoseHistoryCard(
    log: DoseLog,
    timeFormat: SimpleDateFormat
) {
    val isTaken = log.status == DoseStatus.TAKEN_AI_VERIFIED || log.status == DoseStatus.TAKEN_TRUST_SLIDER
    val isMissed = log.status == DoseStatus.MISSED

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            when {
                log.status == DoseStatus.TAKEN_AI_VERIFIED -> SleekSuccessGreen.copy(alpha = 0.5f)
                log.status == DoseStatus.TAKEN_TRUST_SLIDER -> SleekAccentAmber.copy(alpha = 0.5f)
                isMissed -> SleekErrorRed.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                        color = when (log.status) {
                            DoseStatus.TAKEN_AI_VERIFIED -> SleekSuccessGreen.copy(alpha = 0.15f)
                            DoseStatus.TAKEN_TRUST_SLIDER -> SleekAccentAmber.copy(alpha = 0.15f)
                            DoseStatus.MISSED -> SleekErrorRed.copy(alpha = 0.15f)
                            else -> MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = when (log.status) {
                                DoseStatus.TAKEN_AI_VERIFIED -> Icons.Default.CheckCircle
                                DoseStatus.TAKEN_TRUST_SLIDER -> Icons.Default.Shield
                                DoseStatus.MISSED -> Icons.Default.ErrorOutline
                                else -> Icons.Default.Schedule
                            },
                            contentDescription = null,
                            tint = when (log.status) {
                                DoseStatus.TAKEN_AI_VERIFIED -> SleekSuccessGreen
                                DoseStatus.TAKEN_TRUST_SLIDER -> SleekAccentAmber
                                DoseStatus.MISSED -> SleekErrorRed
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp)
                        )
                    }

                    Column {
                        Text(
                            text = log.medicationName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = log.dosageAmount,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Status Badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when (log.status) {
                        DoseStatus.TAKEN_AI_VERIFIED -> SleekSuccessGreen
                        DoseStatus.TAKEN_TRUST_SLIDER -> SleekAccentAmber
                        DoseStatus.MISSED -> SleekErrorRed
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = when (log.status) {
                            DoseStatus.TAKEN_AI_VERIFIED -> "AI VERIFIED"
                            DoseStatus.TAKEN_TRUST_SLIDER -> "TRUST SLIDER"
                            DoseStatus.MISSED -> "MISSED"
                            else -> "PENDING"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when (log.status) {
                            DoseStatus.TAKEN_AI_VERIFIED, DoseStatus.MISSED -> Color.White
                            DoseStatus.TAKEN_TRUST_SLIDER -> Color.Black
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (log.takenTimeMillis != null) "Time Taken:" else "Scheduled Time:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = timeFormat.format(Date(log.takenTimeMillis ?: log.scheduledTimeMillis)),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (log.aiConfidenceScore != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "AI Confidence: ${(log.aiConfidenceScore * 100).toInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (!log.aiSummary.isNullOrBlank()) {
                Text(
                    text = log.aiSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }

            if (log.isAngelApproved) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(imageVector = Icons.Default.Verified, contentDescription = null, tint = SleekPrimary, modifier = Modifier.size(14.dp))
                    Text(
                        text = log.angelNotes ?: "Reviewed & Approved by Guardian Angel",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = SleekPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun AdherenceReportModal(
    report: AdherenceReport,
    onDismiss: () -> Unit,
    onCopyReport: (String) -> Unit
) {
    val reportText = remember(report) {
        """
        ========================================
        HAVEN MEDICATION ADHERENCE REPORT
        ========================================
        Report Type: ${report.title}
        Period: ${report.dateRangeText}
        Overall Adherence Rate: ${report.adherencePercentage}%
        
        TOTAL DOSES: ${report.totalScheduledDoses}
        - Verified Ingestions: ${report.totalTakenDoses}
          * Multimodal AI Screened: ${report.aiVerifiedCount}
          * Honor-System Trust Verified: ${report.trustSliderCount}
        - Missed Doses: ${report.missedCount}
        - Pending Doses: ${report.pendingCount}
        
        ACTIVE REGIMENS:
        ${report.activeMedications.joinToString("\n") { "• $it" }}
        
        CLINICAL EVALUATION:
        ${report.clinicalSummary}
        ========================================
        Generated on: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(report.generatedAtMillis))}
        """.trimIndent()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(28.dp))
                .testTag("adherence_report_modal"),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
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
                        Icon(imageVector = Icons.Default.Assessment, contentDescription = null, tint = SleekPrimary)
                        Text(
                            text = "Adherence Report",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Adherence Gauge Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${report.adherencePercentage}%",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${report.dateRangeText} • ${if (report.adherencePercentage >= 85) "Optimal Compliance" else "Action Needed"}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Detailed metrics
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Scheduled Doses:", style = MaterialTheme.typography.bodySmall)
                            Text("${report.totalScheduledDoses}", fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("AI Video Verified:", style = MaterialTheme.typography.bodySmall)
                            Text("${report.aiVerifiedCount}", fontWeight = FontWeight.Bold, color = SleekSuccessGreen)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Honor Trust Slider:", style = MaterialTheme.typography.bodySmall)
                            Text("${report.trustSliderCount}", fontWeight = FontWeight.Bold, color = SleekAccentAmber)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Missed Doses:", style = MaterialTheme.typography.bodySmall)
                            Text("${report.missedCount}", fontWeight = FontWeight.Bold, color = if (report.missedCount > 0) SleekErrorRed else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                // Clinical summary
                Text(
                    text = report.clinicalSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Close")
                    }

                    Button(
                        onClick = { onCopyReport(reportText) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SleekPrimary)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy / Export")
                    }
                }
            }
        }
    }
}
