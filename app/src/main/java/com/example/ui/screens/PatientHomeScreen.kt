package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.*
import com.example.ui.components.AdjustMedicationDialog
import com.example.ui.components.TrustSlider
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun PatientHomeScreen(
    profile: PatientProfile,
    medications: List<Medication>,
    doseLogs: List<DoseLog>,
    simulatedOffsetHours: Int,
    trustMode: TrustInteractionMode,
    onTrustModeChanged: (TrustInteractionMode) -> Unit,
    onOpenAiVerification: (DoseLog) -> Unit,
    onRecordTrustSliderDose: (DoseLog) -> Unit,
    onOpenAddMedication: () -> Unit,
    onOpenAdjustMedication: (Medication) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSupportChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSingpassConsent: () -> Unit,
    onOpenCureCelebration: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val simulatedNow = System.currentTimeMillis() + (simulatedOffsetHours * 3600 * 1000L)

    if (profile.ageTier == AgeTier.CHILDREN && !profile.isMinorVerified) {
        MinorConsentLockedBanner(
            patientName = profile.name,
            onOpenConsent = onOpenSingpassConsent,
            modifier = modifier
        )
        return
    }

    when (profile.ageTier) {
        AgeTier.SENIOR -> {
            SeniorPatientView(
                profile = profile,
                medications = medications,
                doseLogs = doseLogs,
                onOpenAiVerification = onOpenAiVerification,
                onRecordTrustSliderDose = onRecordTrustSliderDose,
                onOpenAdjustMedication = onOpenAdjustMedication,
                onOpenHistory = onOpenHistory,
                modifier = modifier
            )
        }
        AgeTier.CHILDREN -> {
            JuniorPatientView(
                profile = profile,
                medications = medications,
                doseLogs = doseLogs,
                onOpenAiVerification = onOpenAiVerification,
                onRecordTrustSliderDose = onRecordTrustSliderDose,
                onOpenAdjustMedication = onOpenAdjustMedication,
                onOpenHistory = onOpenHistory,
                modifier = modifier
            )
        }
        AgeTier.ADULT -> {
            AdultPatientView(
                profile = profile,
                medications = medications,
                doseLogs = doseLogs,
                simulatedNow = simulatedNow,
                trustMode = trustMode,
                onTrustModeChanged = onTrustModeChanged,
                onOpenAiVerification = onOpenAiVerification,
                onRecordTrustSliderDose = onRecordTrustSliderDose,
                onOpenAddMedication = onOpenAddMedication,
                onOpenAdjustMedication = onOpenAdjustMedication,
                onOpenHistory = onOpenHistory,
                onOpenSupportChat = onOpenSupportChat,
                onOpenSettings = onOpenSettings,
                onOpenCureCelebration = onOpenCureCelebration,
                modifier = modifier
            )
        }
    }
}

// ----------------------------------------------------
// 1. ADULT SLEEK VIEW
// ----------------------------------------------------
@Composable
private fun AdultPatientView(
    profile: PatientProfile,
    medications: List<Medication>,
    doseLogs: List<DoseLog>,
    simulatedNow: Long,
    trustMode: TrustInteractionMode,
    onTrustModeChanged: (TrustInteractionMode) -> Unit,
    onOpenAiVerification: (DoseLog) -> Unit,
    onRecordTrustSliderDose: (DoseLog) -> Unit,
    onOpenAddMedication: () -> Unit,
    onOpenAdjustMedication: (Medication) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSupportChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCureCelebration: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedTrustSliderLogId by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp)
    ) {
        // Quick Action Header Bar (Chat Support, History, Settings & Invite Code)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Haven Health Assistant Button
                FilledTonalButton(
                    onClick = onOpenSupportChat,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.1f),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(imageVector = Icons.Default.Spa, contentDescription = null, modifier = Modifier.size(18.dp), tint = SleekPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Haven Guide", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SleekPrimary)
                }

                // History Button
                OutlinedButton(
                    onClick = onOpenHistory,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Dose Log", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Settings & Invite Code Button
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(42.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        .testTag("patient_settings_button")
                ) {
                    Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings & Care Circle Code", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Active Prescriptions Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Your Medications",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap any medicine to view dosage and refill timeline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onOpenAddMedication,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (medications.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Medication, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("No active medication regimens", fontWeight = FontWeight.Bold)
                        Button(onClick = onOpenAddMedication, shape = RoundedCornerShape(12.dp)) {
                            Text("Add Your First Medication")
                        }
                    }
                }
            }
        } else {
            items(medications, key = { "med_${it.id}" }) { med ->
                AcuteRegimenCard(
                    medication = med,
                    onEditClick = { onOpenAdjustMedication(med) },
                    onCompleteCourse = { onOpenCureCelebration(med.name) }
                )
            }
        }

        // Today's Scheduled Dose Timeline
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Schedule & Verification",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onOpenHistory) {
                    Text("View Full Log >", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SleekPrimary)
                }
            }
        }

        if (doseLogs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No doses scheduled. Tap 'Add Med' to schedule your acute course.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(doseLogs.take(6), key = { "dose_${it.id}" }) { log ->
                AdultDoseCard(
                    doseLog = log,
                    simulatedNow = simulatedNow,
                    trustMode = trustMode,
                    onTrustModeChanged = onTrustModeChanged,
                    isTrustSliderExpanded = expandedTrustSliderLogId == log.id,
                    onToggleTrustSlider = {
                        expandedTrustSliderLogId = if (expandedTrustSliderLogId == log.id) null else log.id
                    },
                    onOpenAiVerification = { onOpenAiVerification(log) },
                    onRecordTrustSlider = {
                        onRecordTrustSliderDose(log)
                        expandedTrustSliderLogId = null
                    }
                )
            }
        }
    }
}

// ----------------------------------------------------
// 2. SENIOR / ACCESSIBILITY VIEW
// ----------------------------------------------------
@Composable
private fun SeniorPatientView(
    profile: PatientProfile,
    medications: List<Medication>,
    doseLogs: List<DoseLog>,
    onOpenAiVerification: (DoseLog) -> Unit,
    onRecordTrustSliderDose: (DoseLog) -> Unit,
    onOpenAdjustMedication: (Medication) -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(SeniorBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SeniorSurface,
                border = BorderStroke(2.dp, SeniorPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Hello, ${profile.name}",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = SeniorTextPrimary
                        )
                        Text(
                            text = "Large Print Mode • Guardian Connected",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SeniorPrimary
                        )
                    }
                    Button(
                        onClick = onOpenHistory,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SeniorPrimary)
                    ) {
                        Text("Log History", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text(
                text = "YOUR MEDICINES TODAY",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = SeniorTextPrimary
            )
        }

        items(doseLogs.take(4), key = { "senior_dose_${it.id}" }) { log ->
            SeniorDoseCard(
                doseLog = log,
                onOpenAiVerification = { onOpenAiVerification(log) },
                onRecordTrustSlider = { onRecordTrustSliderDose(log) }
            )
        }
    }
}

// ----------------------------------------------------
// 3. JUNIOR / ENGAGING VIEW (< 13 y/o)
// ----------------------------------------------------
@Composable
private fun JuniorPatientView(
    profile: PatientProfile,
    medications: List<Medication>,
    doseLogs: List<DoseLog>,
    onOpenAiVerification: (DoseLog) -> Unit,
    onRecordTrustSliderDose: (DoseLog) -> Unit,
    onOpenAdjustMedication: (Medication) -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(JuniorBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = JuniorPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = JuniorAccentYellow,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Badge",
                            tint = Color(0xFF6B4800),
                            modifier = Modifier.padding(12.dp).size(30.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Healing Superhero!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = "Defeat the bad germs! Take your doses to win health stars ⭐",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Healing Missions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = JuniorPrimary
                )
                TextButton(onClick = onOpenHistory) {
                    Text("Mission Log ⭐", fontWeight = FontWeight.Bold)
                }
            }
        }

        items(doseLogs.take(4), key = { "junior_dose_${it.id}" }) { log ->
            JuniorDoseCard(
                doseLog = log,
                onOpenAiVerification = { onOpenAiVerification(log) },
                onRecordTrustSlider = { onRecordTrustSliderDose(log) }
            )
        }
    }
}

// ----------------------------------------------------
// COMPONENTS
// ----------------------------------------------------

@Composable
private fun AcuteRegimenCard(
    medication: Medication,
    onEditClick: () -> Unit,
    onCompleteCourse: () -> Unit
) {
    val color = try {
        Color(android.graphics.Color.parseColor(medication.colorHex))
    } catch (e: Exception) {
        SleekPrimary
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditClick() }
            .testTag("medication_card_${medication.id}")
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Column {
                        Text(
                            text = medication.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = medication.illnessReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Day ${medication.currentDay} of ${medication.totalDays}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Adjust Dosage",
                            tint = SleekPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Dosage & Schedule Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dosage: ${medication.effectiveDosage}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = SleekPrimary
                )
                Text(
                    text = medication.frequency,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!medication.prescriptionPhotoUri.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BrandTealPrimary.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DocumentScanner,
                            contentDescription = "Prescription Photo",
                            tint = BrandTealPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Prescription Label Scan Saved",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandTealPrimary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Text(
                text = medication.instructions,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Tablet Inventory & Refill Context Badge
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (medication.isLowSupply) SleekAccentAmber.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (medication.isLowSupply) SleekAccentAmber else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (medication.isLowSupply) Icons.Default.Warning else Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = if (medication.isLowSupply) SleekAccentAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Supply: ${medication.remainingSupply} / ${medication.initialSupply} ${if (medication.formType == "TABLET") "tablets" else "units"} left",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (medication.isLowSupply) Color(0xFF825500) else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (medication.isRefillRequired) SleekAccentAmber.copy(alpha = 0.2f) else SleekSuccessGreen.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = if (medication.isRefillRequired) "Refill Required" else "Acute (No Refill)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (medication.isRefillRequired) SleekAccentAmber else SleekSuccessGreen,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Contextual Refill Advice
                    if (medication.isRefillRequired) {
                        if (medication.isLowSupply) {
                            Text(
                                text = "⚠️ Low Supply Alert! Only ~${medication.remainingDaysOfSupply} days remaining. Pharmacy check recommended at ${medication.pharmacyName} (${medication.refillReason}).",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF825500)
                            )
                        } else {
                            Text(
                                text = "Chronic/Prescribed refill active (~${medication.remainingDaysOfSupply} days left). Alert triggers at ≤ ${medication.lowSupplyThresholdUnits} tabs.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = "Self-limiting condition. No pharmacy refill required upon completion of this acute course.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Progress Bar
            val progress = (medication.currentDay.toFloat() / medication.totalDays.toFloat()).coerceIn(0f, 1f)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = color,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (medication.currentDay >= medication.totalDays) {
                Button(
                    onClick = onCompleteCourse,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SleekSuccessGreen)
                ) {
                    Icon(Icons.Default.Celebration, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (medication.isRefillRequired) "Course Milestone Reached" else "Acute Course Completed")
                }
            }
        }
    }
}

@Composable
private fun AdultDoseCard(
    doseLog: DoseLog,
    simulatedNow: Long,
    trustMode: TrustInteractionMode,
    onTrustModeChanged: (TrustInteractionMode) -> Unit,
    isTrustSliderExpanded: Boolean,
    onToggleTrustSlider: () -> Unit,
    onOpenAiVerification: () -> Unit,
    onRecordTrustSlider: () -> Unit
) {
    val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
    val timeStr = sdf.format(Date(doseLog.scheduledTimeMillis))
    val isTaken = doseLog.status == DoseStatus.TAKEN_AI_VERIFIED || doseLog.status == DoseStatus.TAKEN_TRUST_SLIDER
    val isWindowOpen = simulatedNow >= doseLog.scheduledTimeMillis && !isTaken

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isWindowOpen) SleekAccentAmber else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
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
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = if (isWindowOpen) SleekAccentAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Status Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        doseLog.status == DoseStatus.TAKEN_AI_VERIFIED -> SleekSuccessGreen.copy(alpha = 0.15f)
                        doseLog.status == DoseStatus.TAKEN_TRUST_SLIDER -> SleekAccentAmber.copy(alpha = 0.15f)
                        isWindowOpen -> SleekAccentAmber.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = if (isWindowOpen) Modifier.calmBreathPulse() else Modifier
                ) {
                    Text(
                        text = when (doseLog.status) {
                            DoseStatus.TAKEN_AI_VERIFIED -> if (doseLog.isAngelApproved) "Verified by Angel" else "AI Ingestion Verified"
                            DoseStatus.TAKEN_TRUST_SLIDER -> "Trust Slider (Off-Camera)"
                            DoseStatus.REJECTED_BY_ANGEL -> "Retake Requested"
                            else -> if (isWindowOpen) "DOSE WINDOW OPEN" else "Upcoming"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            doseLog.status == DoseStatus.TAKEN_AI_VERIFIED -> SleekSuccessGreen
                            doseLog.status == DoseStatus.TAKEN_TRUST_SLIDER -> SleekAccentAmber
                            isWindowOpen -> SleekAccentAmber
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "${doseLog.medicationName} • ${doseLog.dosageAmount}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (isTaken) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = SleekSuccessGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = doseLog.aiSummary ?: "Dose logged successfully.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenAiVerification,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("ai_video_verify_button_${doseLog.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SleekPrimary)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo Check", style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onToggleTrustSlider,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("toggle_trust_slider_${doseLog.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(18.dp), tint = SleekPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isTrustSliderExpanded) "Hide Check-in" else "Hold to Confirm", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (isTrustSliderExpanded) {
                    TrustSlider(
                        medicationName = doseLog.medicationName,
                        currentMode = trustMode,
                        onModeChanged = onTrustModeChanged,
                        onConfirmed = onRecordTrustSlider
                    )
                }
            }
        }
    }
}

@Composable
private fun SeniorDoseCard(
    doseLog: DoseLog,
    onOpenAiVerification: () -> Unit,
    onRecordTrustSlider: () -> Unit
) {
    val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
    val timeStr = sdf.format(Date(doseLog.scheduledTimeMillis))
    val isTaken = doseLog.status == DoseStatus.TAKEN_AI_VERIFIED || doseLog.status == DoseStatus.TAKEN_TRUST_SLIDER

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SeniorSurface,
        border = BorderStroke(2.dp, if (isTaken) SeniorPrimary else SeniorPrimary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = timeStr,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = SeniorPrimary
            )
            Text(
                text = "${doseLog.medicationName} (${doseLog.dosageAmount})",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = SeniorTextPrimary
            )

            if (isTaken) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SleekSuccessGreen.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "DONE • Medicine Taken & Verified",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = SleekSuccessGreen,
                        modifier = Modifier.padding(14.dp),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Button(
                    onClick = onOpenAiVerification,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SeniorPrimary)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("PRESS TO RECORD PILL", fontSize = 18.sp, fontWeight = FontWeight.Black)
                }

                OutlinedButton(
                    onClick = onRecordTrustSlider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("I ALREADY TOOK IT (TRUST MODE)", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun JuniorDoseCard(
    doseLog: DoseLog,
    onOpenAiVerification: () -> Unit,
    onRecordTrustSlider: () -> Unit
) {
    val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
    val timeStr = sdf.format(Date(doseLog.scheduledTimeMillis))
    val isTaken = doseLog.status == DoseStatus.TAKEN_AI_VERIFIED || doseLog.status == DoseStatus.TAKEN_TRUST_SLIDER

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = JuniorCard,
        border = BorderStroke(2.dp, if (isTaken) JuniorAccentGreen else JuniorPrimary),
        modifier = Modifier.fillMaxWidth()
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
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = JuniorPrimary
                )
                Text(
                    text = if (isTaken) "STAR EARNED ⭐" else "MISSION READY 🚀",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isTaken) JuniorAccentGreen else JuniorSecondary
                )
            }

            Text(
                text = "${doseLog.medicationName} (${doseLog.dosageAmount})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (isTaken) {
                Text(
                    text = "Awesome job! You drank your water and took your medicine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JuniorAccentGreen
                )
            } else {
                Button(
                    onClick = onOpenAiVerification,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = JuniorPrimary)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Show Camera & Take Medicine", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MinorConsentLockedBanner(
    patientName: String,
    onOpenConsent: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SleekErrorRed.copy(alpha = 0.15f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = SleekErrorRed,
                        modifier = Modifier.padding(16.dp).size(32.dp)
                    )
                }

                Text(
                    text = "Parent Singpass Consent Required",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Because $patientName is under 13, Singapore PDPA Law requires an adult parent/guardian to authenticate with Singpass to enable acute medication tracking.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onOpenConsent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC00000))
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Parent Singpass Consent", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
