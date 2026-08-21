package com.example.ui.components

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.models.Medication
import com.example.ui.theme.BrandTealPrimary
import com.example.ui.theme.SleekAccentAmber
import com.example.ui.theme.SleekSuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdjustMedicationDialog(
    medication: Medication,
    onDismiss: () -> Unit,
    onSaveAdjustments: (
        name: String,
        illness: String,
        dosage: String,
        instructions: String,
        timesPerDay: Int,
        totalDays: Int,
        colorHex: String,
        formType: String,
        initialSupply: Int,
        remainingSupply: Int,
        unitsPerDose: Int,
        isRefillRequired: Boolean,
        refillReason: String,
        lowSupplyThresholdUnits: Int,
        pharmacyName: String
    ) -> Unit,
    onRestockMedication: (medicationId: Long, addedUnits: Int) -> Unit,
    onDeleteMedication: (Long) -> Unit
) {
    var name by remember { mutableStateOf(medication.name) }
    var illnessReason by remember { mutableStateOf(medication.illnessReason) }
    var dosageAmount by remember { mutableStateOf(medication.dosageAmount) }
    var unitsPerDose by remember { mutableIntStateOf(medication.unitsPerDose) }
    var instructions by remember { mutableStateOf(medication.instructions) }
    var timesPerDay by remember { mutableIntStateOf(medication.timesPerDay) }
    var totalDays by remember { mutableIntStateOf(medication.totalDays) }
    var selectedColor by remember { mutableStateOf(medication.colorHex) }
    var formType by remember { mutableStateOf(medication.formType) }

    var initialSupply by remember { mutableIntStateOf(medication.initialSupply) }
    var remainingSupply by remember { mutableIntStateOf(medication.remainingSupply) }
    var isRefillRequired by remember { mutableStateOf(medication.isRefillRequired) }
    var refillReason by remember { mutableStateOf(medication.refillReason) }
    var lowSupplyThresholdUnits by remember { mutableIntStateOf(medication.lowSupplyThresholdUnits) }
    var pharmacyName by remember { mutableStateOf(medication.pharmacyName) }

    var showDeleteConfirm by remember { mutableStateOf(false) }

    val colorOptions = listOf("#00A896", "#028090", "#E63946", "#F4A261", "#457B9D", "#7209B7")
    val unitLabel = if (formType == "TABLET") "tabs" else if (formType == "CAPSULE") "caps" else "units"

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Regimen?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to remove ${medication.name}? This will delete all pending scheduled dose logs and supply logs.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMedication(medication.id)
                        showDeleteConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Regimen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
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
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .testTag("adjust_medication_dialog"),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Adjust Medication & Inventory",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Update prescription, tablet counts & refill policy",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Inventory & Restock Banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (medication.isLowSupply) SleekAccentAmber.copy(alpha = 0.15f) else BrandTealPrimary.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, if (medication.isLowSupply) SleekAccentAmber else BrandTealPrimary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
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
                                Icon(
                                    Icons.Default.Inventory2,
                                    contentDescription = null,
                                    tint = if (medication.isLowSupply) SleekAccentAmber else BrandTealPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Current Inventory: $remainingSupply $unitLabel",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Text(
                                text = "${medication.remainingDaysOfSupply} days remaining at ${timesPerDay * unitsPerDose} $unitLabel/day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                onRestockMedication(medication.id, 30)
                                remainingSupply += 30
                                initialSupply += 30
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+30 Tabs", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Medication Name") },
                    leadingIcon = { Icon(Icons.Default.Medication, contentDescription = null, tint = BrandTealPrimary) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = dosageAmount,
                    onValueChange = { dosageAmount = it },
                    label = { Text("Dosage per intake (e.g. 1 tablet (625mg))") },
                    leadingIcon = { Icon(Icons.Default.Vaccines, contentDescription = null, tint = BrandTealPrimary) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = illnessReason,
                    onValueChange = { illnessReason = it },
                    label = { Text("Prescribed For (Condition / Disease)") },
                    leadingIcon = { Icon(Icons.Default.Healing, contentDescription = null, tint = BrandTealPrimary) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instructions (e.g. After meals with water)") },
                    leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, tint = BrandTealPrimary) },
                    modifier = Modifier.fillMaxWidth()
                )

                // Frequency & Duration Steppers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Frequency",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(1, 2, 3, 4).forEach { count ->
                                FilterChip(
                                    selected = timesPerDay == count,
                                    onClick = { timesPerDay = count },
                                    label = { Text("${count}x", fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Units Per Dose",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(1, 2, 3).forEach { count ->
                                FilterChip(
                                    selected = unitsPerDose == count,
                                    onClick = { unitsPerDose = count },
                                    label = { Text("$count $unitLabel", fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }

                // Refill Policy Toggle
                Text(
                    text = "Refill & Low Supply Policy:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isRefillRequired,
                        onClick = {
                            isRefillRequired = false
                            refillReason = "Acute condition (No refill needed)"
                        },
                        label = { Text("Acute (No Refill)") },
                        leadingIcon = {
                            if (!isRefillRequired) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.weight(1f)
                    )

                    FilterChip(
                        selected = isRefillRequired,
                        onClick = {
                            isRefillRequired = true
                            refillReason = "Chronic condition (Refill Required)"
                        },
                        label = { Text("Chronic / Refill") },
                        leadingIcon = {
                            if (isRefillRequired) Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isRefillRequired) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SleekAccentAmber.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Low Supply Threshold:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FilledTonalIconButton(
                                        onClick = { if (lowSupplyThresholdUnits > 2) lowSupplyThresholdUnits-- },
                                        enabled = lowSupplyThresholdUnits > 2,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(14.dp))
                                    }
                                    Text("≤ $lowSupplyThresholdUnits tabs", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    FilledTonalIconButton(
                                        onClick = { if (lowSupplyThresholdUnits < 20) lowSupplyThresholdUnits++ },
                                        enabled = lowSupplyThresholdUnits < 20,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = pharmacyName,
                                onValueChange = { pharmacyName = it },
                                label = { Text("Pharmacy Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Remaining Supply Stepper
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Current In-Hand Count:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalIconButton(
                                onClick = { if (remainingSupply > 0) remainingSupply-- },
                                enabled = remainingSupply > 0,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = "$remainingSupply $unitLabel",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = BrandTealPrimary
                            )
                            FilledTonalIconButton(
                                onClick = { remainingSupply++ },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Color Theme
                Text(
                    text = "Badge Color:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    colorOptions.forEach { hex ->
                        val color = Color(android.graphics.Color.parseColor(hex))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { selectedColor = hex }
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedColor == hex) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Save button
                Button(
                    onClick = {
                        if (name.isNotBlank() && dosageAmount.isNotBlank()) {
                            onSaveAdjustments(
                                name.trim(),
                                illnessReason.ifBlank { "Prescribed Condition" }.trim(),
                                dosageAmount.trim(),
                                instructions.ifBlank { "Take as directed." }.trim(),
                                timesPerDay,
                                totalDays,
                                selectedColor,
                                formType,
                                initialSupply,
                                remainingSupply,
                                unitsPerDose,
                                isRefillRequired,
                                refillReason.trim(),
                                lowSupplyThresholdUnits,
                                pharmacyName.trim()
                            )
                            onDismiss()
                        }
                    },
                    enabled = name.isNotBlank() && dosageAmount.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_adjusted_medication_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Save & Update Schedule",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Delete button
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete Regimen")
                }
            }
        }
    }
}
