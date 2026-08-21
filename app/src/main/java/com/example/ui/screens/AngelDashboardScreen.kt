package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AngelDashboardScreen(
    profile: PatientProfile,
    medications: List<Medication>,
    doseLogs: List<DoseLog>,
    notifications: List<AngelNotification>,
    simulatedOffsetHours: Int,
    onApproveDose: (Long) -> Unit,
    onRejectDose: (Long, String) -> Unit,
    onSendReminder: (String) -> Unit,
    onTriggerMissedAlert: (DoseLog) -> Unit,
    onOpenAddMedication: () -> Unit,
    onOpenAdjustMedication: (Medication) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenLinkPatient: () -> Unit = {},
    onOpenAuditLogs: () -> Unit = {},
    onSendCaregiverNudge: (String, String) -> Unit = { _, _ -> },
    onSendQuickAlert: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    auditLogs: List<SecurityAuditLog> = emptyList(),
    modifier: Modifier = Modifier
) {
    val simulatedNow = System.currentTimeMillis() + (simulatedOffsetHours * 3600 * 1000L)

    var showQuickAlertDialog by remember { mutableStateOf(false) }
    var quickAlertSelectedMed by remember { mutableStateOf(medications.firstOrNull()?.name ?: "Augmentin 625mg") }

    // Pending AI approvals
    val pendingAiReviews = doseLogs.filter {
        it.status == DoseStatus.TAKEN_AI_VERIFIED && !it.isAngelApproved
    }

    // Active window doses
    val openWindowDoses = doseLogs.filter {
        val diff = simulatedNow - it.scheduledTimeMillis
        diff in 0..(2 * 3600 * 1000L) && it.status == DoseStatus.PENDING
    }

    // Missed / Overdue doses (> 2 hours past schedule)
    val missedDoses = doseLogs.filter {
        val diff = simulatedNow - it.scheduledTimeMillis
        diff > (2 * 3600 * 1000L) && it.status == DoseStatus.PENDING
    }

    // Low Supply Medications requiring refill
    val lowSupplyMeds = medications.filter { it.isRefillRequired && it.isLowSupply }

    var reminderSentMedication by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp)
    ) {
        // Angel Header Card with Quick History Access
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SleekPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SleekAccentAmber,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolunteerActivism,
                                    contentDescription = "Care Circle",
                                    tint = Color(0xFF332000),
                                    modifier = Modifier.padding(10.dp).size(26.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Care Circle Console",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Caring for: ${profile.name} (Code: ${profile.inviteCode})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    quickAlertSelectedMed = medications.firstOrNull()?.name ?: "Augmentin 625mg"
                                    showQuickAlertDialog = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = SleekErrorRed.copy(alpha = 0.35f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("angel_quick_alert_header_button")
                            ) {
                                Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Alert", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            FilledTonalButton(
                                onClick = onOpenAuditLogs,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = SleekSuccessGreen.copy(alpha = 0.35f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Audit", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            FilledTonalButton(
                                onClick = onOpenLinkPatient,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = SleekAccentAmber.copy(alpha = 0.3f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Link", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            FilledTonalButton(
                                onClick = onOpenHistory,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.White.copy(alpha = 0.2f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Summarize, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Reports", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 1. CRITICAL URGENT MISSED DOSE WARNING BANNER
        if (missedDoses.isNotEmpty()) {
            items(missedDoses, key = { "missed_${it.id}" }) { missed ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SleekErrorRed.copy(alpha = 0.12f),
                    border = BorderStroke(2.dp, SleekErrorRed),
                    modifier = Modifier.fillMaxWidth().testTag("missed_dose_warning_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Alert",
                                tint = SleekErrorRed,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "CRITICAL MISSED MEDICATION",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = SleekErrorRed
                            )
                        }

                        Text(
                            text = "Call the user to take their medication",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = SleekErrorRed
                        )

                        Text(
                            text = "${profile.name} has exceeded the scheduled time window for ${missed.medicationName} (${missed.dosageAmount}). Direct voice contact is advised.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    quickAlertSelectedMed = missed.medicationName
                                    showQuickAlertDialog = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("angel_quick_alert_btn_${missed.id}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SleekErrorRed)
                            ) {
                                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Quick Alert", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    onSendReminder(missed.medicationName)
                                    reminderSentMedication = missed.medicationName
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("call_user_urgent_action"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call Alex")
                            }

                            IconButton(
                                onClick = {
                                    onSendCaregiverNudge(profile.name, missed.medicationName)
                                    reminderSentMedication = missed.medicationName
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = "Voice Nudge", tint = SleekPrimary)
                            }
                        }
                    }
                }
            }
        }

        // 1.5 LOW SUPPLY PHARMACY CHECK ALERTS
        if (lowSupplyMeds.isNotEmpty()) {
            item {
                Text(
                    text = "Pharmacy Refill Alerts (Low Supply)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SleekAccentAmber
                )
            }

            items(lowSupplyMeds, key = { "low_supply_${it.id}" }) { lowMed ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SleekAccentAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.5.dp, SleekAccentAmber),
                    modifier = Modifier.fillMaxWidth().testTag("angel_low_supply_card_${lowMed.id}")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.LocalPharmacy, contentDescription = null, tint = SleekAccentAmber)
                                Text(
                                    text = "LOW SUPPLY: ${lowMed.remainingSupply} TABS LEFT",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    color = Color(0xFF825500)
                                )
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = SleekAccentAmber) {
                                Text(
                                    text = "~${lowMed.remainingDaysOfSupply} Days Left",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "${lowMed.name} (${lowMed.dosageAmount}) for ${profile.name}'s ${lowMed.illnessReason}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "Condition: ${lowMed.refillReason}. Threshold reached (≤ ${lowMed.lowSupplyThresholdUnits} units). Please advise a pharmacy check at ${lowMed.pharmacyName}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSendCaregiverNudge(profile.name, "Refill ${lowMed.name} at ${lowMed.pharmacyName}")
                                    reminderSentMedication = lowMed.name
                                },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SleekAccentAmber)
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Black)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Refill Reminder", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = { onOpenAdjustMedication(lowMed) },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Manage Stock", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // 2. DYNAMIC REMIND BUTTON WHEN DOSE WINDOW OPENS
        if (openWindowDoses.isNotEmpty()) {
            item {
                Text(
                    text = "Active Dose Windows Open Now",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(openWindowDoses, key = { "open_${it.id}" }) { openDose ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SleekAccentAmber.copy(alpha = 0.15f)),
                    border = BorderStroke(1.5.dp, SleekAccentAmber),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = null,
                                    tint = SleekAccentAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Window Open",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekAccentAmber
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${openDose.medicationName} (${openDose.dosageAmount})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {
                                onSendCaregiverNudge(profile.name, openDose.medicationName)
                                reminderSentMedication = openDose.medicationName
                            },
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("angel_remind_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SleekAccentAmber)
                        ) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Black)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (reminderSentMedication == openDose.medicationName) "Nudge Sent!" else "Voice Nudge",
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    }
                }
            }
        }

        // 3. HUMAN APPROVAL QUEUE FOR AI INGESTIONS
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AI Ingestion Screenings Awaiting Approval",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (pendingAiReviews.isNotEmpty()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${pendingAiReviews.size} Pending",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (pendingAiReviews.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = SleekSuccessGreen
                        )
                        Text(
                            text = "All AI-verified ingestion checks have been reviewed!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(pendingAiReviews, key = { "pending_${it.id}" }) { pendingLog ->
                AngelApprovalCard(
                    doseLog = pendingLog,
                    onApprove = { onApproveDose(pendingLog.id) },
                    onReject = { reason -> onRejectDose(pendingLog.id, reason) }
                )
            }
        }

        // 4. Remote Regimen Adjustment
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Patient's Active Regimens",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap to adjust dosage & schedule remotely",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onOpenAddMedication,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(medications, key = { "angel_med_${it.id}" }) { med ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (med.isLowSupply) SleekAccentAmber else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAdjustMedication(med) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = med.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (med.isRefillRequired) {
                                    if (med.isLowSupply) SleekAccentAmber else SleekAccentAmber.copy(alpha = 0.2f)
                                } else SleekSuccessGreen.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = if (med.isRefillRequired) {
                                        if (med.isLowSupply) "Low Supply" else "Refill Enabled"
                                    } else "Acute",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (med.isRefillRequired && med.isLowSupply) Color.Black else if (med.isRefillRequired) SleekAccentAmber else SleekSuccessGreen,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${med.dosageAmount} (${med.timesPerDay}x/day) • Supply: ${med.remainingSupply}/${med.initialSupply} left",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onOpenAdjustMedication(med) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Regimen", tint = SleekPrimary)
                    }
                }
            }
        }

        // 5. DEDICATED REAL-TIME SAFETY FEED (Transparency & Security Audit Log)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShieldMoon,
                            contentDescription = "Safety Shield",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(6.dp).size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Angel-Patient Safety Feed",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Real-time log of security events & access changes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onOpenAuditLogs,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Full Log", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (auditLogs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("empty_safety_feed")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = SleekSuccessGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "Safety Feed Active & Synchronized",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "All patient authorizations and medication changes will stream here in real-time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            // Show up to 5 most recent security audit events in the feed
            items(auditLogs.take(6), key = { "safety_event_${it.id}" }) { log ->
                SafetyFeedEventCard(log = log)
            }
        }
    }

    if (showQuickAlertDialog) {
        QuickAlertDialog(
            patientName = profile.name,
            medicationName = quickAlertSelectedMed,
            allMedications = medications,
            onDismiss = { showQuickAlertDialog = false },
            onSendAlert = { medName, alertType, note ->
                onSendQuickAlert(profile.name, medName, alertType, note)
                showQuickAlertDialog = false
            }
        )
    }
}

@Composable
fun SafetyFeedEventCard(log: SecurityAuditLog) {
    val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    val formattedTime = sdf.format(Date(log.timestampMillis))

    val (badgeColor, badgeTextColor, icon, categoryLabel) = when (log.operationType) {
        AuditOperationType.ANGEL_ACCESS_REVOKED -> Quadruple(
            SleekErrorRed.copy(alpha = 0.15f),
            SleekErrorRed,
            Icons.Default.PersonOff,
            "ACCESS REVOKED"
        )
        AuditOperationType.PATIENT_LINKED -> Quadruple(
            SleekSuccessGreen.copy(alpha = 0.15f),
            SleekSuccessGreen,
            Icons.Default.PersonAdd,
            "GUARDIAN LINKED"
        )
        AuditOperationType.ANGEL_ACCESS_GRANTED -> Quadruple(
            SleekSuccessGreen.copy(alpha = 0.15f),
            SleekSuccessGreen,
            Icons.Default.VerifiedUser,
            "ANGEL ACCESS GRANTED"
        )
        AuditOperationType.MEDICATION_ADDED -> Quadruple(
            BrandTealPrimary.copy(alpha = 0.15f),
            BrandTealPrimary,
            Icons.Default.Medication,
            "REGIMEN CREATED"
        )
        AuditOperationType.MEDICATION_ADJUSTED -> Quadruple(
            SleekAccentAmber.copy(alpha = 0.18f),
            Color(0xFF825500),
            Icons.Default.EditCalendar,
            "REGIMEN MODIFIED"
        )
        AuditOperationType.MEDICATION_DELETED -> Quadruple(
            SleekErrorRed.copy(alpha = 0.12f),
            SleekErrorRed,
            Icons.Default.DeleteForever,
            "REGIMEN DELETED"
        )
        AuditOperationType.AI_METADATA_PURGED, AuditOperationType.HISTORICAL_LOGS_PURGED, AuditOperationType.DATA_PURGE_REQUESTED -> Quadruple(
            Color(0xFF6750A4).copy(alpha = 0.15f),
            Color(0xFF6750A4),
            Icons.Default.AutoDelete,
            "PDPA DATA PURGE"
        )
        AuditOperationType.DOSE_APPROVED -> Quadruple(
            SleekSuccessGreen.copy(alpha = 0.15f),
            SleekSuccessGreen,
            Icons.Default.CheckCircle,
            "DOSE VERIFIED"
        )
        AuditOperationType.DOSE_REJECTED -> Quadruple(
            SleekAccentAmber.copy(alpha = 0.18f),
            Color(0xFF825500),
            Icons.Default.Cancel,
            "DOSE REJECTED"
        )
        AuditOperationType.REMINDER_SENT -> Quadruple(
            BrandTealPrimary.copy(alpha = 0.15f),
            BrandTealPrimary,
            Icons.Default.NotificationAdd,
            "REMINDER DISPATCHED"
        )
        AuditOperationType.MEDICATION_RESTOCKED -> Quadruple(
            SleekSuccessGreen.copy(alpha = 0.15f),
            SleekSuccessGreen,
            Icons.Default.Inventory2,
            "SUPPLY RESTOCKED"
        )
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (log.operationType == AuditOperationType.ANGEL_ACCESS_REVOKED) SleekErrorRed else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth().testTag("safety_feed_item_${log.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(imageVector = icon, contentDescription = null, tint = badgeTextColor, modifier = Modifier.size(14.dp))
                        Text(
                            text = categoryLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = badgeTextColor
                        )
                    }
                }

                Text(
                    text = formattedTime,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = log.operationDetails,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Actor: ${log.actorName} (${log.actorRole})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Encrypted",
                        tint = SleekSuccessGreen,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "KMS Signed",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = SleekSuccessGreen
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun AngelApprovalCard(
    doseLog: DoseLog,
    onApprove: () -> Unit,
    onReject: (String) -> Unit
) {
    val score = (doseLog.aiConfidenceScore ?: 0.95f) * 100
    val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
    val timeStr = sdf.format(Date(doseLog.takenTimeMillis ?: doseLog.scheduledTimeMillis))

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, SleekPrimary),
        modifier = Modifier.fillMaxWidth().testTag("pending_angel_review_${doseLog.id}")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SmartToy,
                        contentDescription = null,
                        tint = SleekPrimary
                    )
                    Text(
                        text = "AI Screened at $timeStr",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${score.toInt()}% AI Match",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "${doseLog.medicationName} • ${doseLog.dosageAmount}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = doseLog.aiSummary ?: "AI identified pill ingestion gesture and water glass intake.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onApprove,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("angel_approve_btn_${doseLog.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SleekSuccessGreen)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Approve Ingestion", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { onReject("Unclear gesture in frame") },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Request Retake")
                }
            }
        }
    }
}

@Composable
fun QuickAlertDialog(
    patientName: String,
    medicationName: String,
    allMedications: List<Medication>,
    onDismiss: () -> Unit,
    onSendAlert: (medName: String, alertType: String, note: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMed by remember { mutableStateOf(medicationName) }
    var selectedAlertType by remember { mutableStateOf("Critical Missed Dose") }
    var customNote by remember { mutableStateOf("Please take your scheduled medication immediately.") }

    val presetAlerts = listOf(
        "Critical Missed Dose" to "Please take your scheduled medication immediately. Your Guardian is monitoring.",
        "Take With Food" to "Reminder: This medication must be taken with or immediately after food.",
        "Hydration Warning" to "Please drink a full glass of water with this dose to prevent irritation.",
        "Emergency SOS Nudge" to "Urgent: Guardian Angel requesting immediate confirmation of medication intake."
    )

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth(0.95f)
                .testTag("quick_alert_modal_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SleekErrorRed,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "INSTANT QUICK ALERT",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SleekErrorRed
                        )
                        Text(
                            text = "Push notification & high-priority chime to $patientName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Medication selector
                Text(
                    text = "Target Prescription:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allMedications.take(3).forEach { med ->
                        val isSel = selectedMed == med.name
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSel) SleekPrimary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedMed = med.name }
                        ) {
                            Text(
                                text = med.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Alert Type Presets
                Text(
                    text = "Alert Type & Preset Message:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presetAlerts.forEach { (type, defaultText) ->
                        val isTypeSel = selectedAlertType == type
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isTypeSel) SleekErrorRed.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(if (isTypeSel) 1.5.dp else 1.dp, if (isTypeSel) SleekErrorRed else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedAlertType = type
                                    customNote = defaultText
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(
                                    selected = isTypeSel,
                                    onClick = {
                                        selectedAlertType = type
                                        customNote = defaultText
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = SleekErrorRed)
                                )
                                Column {
                                    Text(
                                        text = type,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isTypeSel) SleekErrorRed else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = defaultText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customNote,
                    onValueChange = { customNote = it },
                    label = { Text("Message Body") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 2
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            onSendAlert(selectedMed, selectedAlertType, customNote)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("send_instant_quick_alert_action"),
                        colors = ButtonDefaults.buttonColors(containerColor = SleekErrorRed),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Send Alert", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
