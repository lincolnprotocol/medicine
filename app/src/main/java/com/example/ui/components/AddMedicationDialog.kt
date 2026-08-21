package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.BrandTealPrimary
import com.example.ui.theme.SleekAccentAmber
import com.example.ui.theme.SleekPrimary
import com.example.ui.theme.SleekSuccessGreen
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class ClinicalPreset(
    val title: String,
    val medName: String,
    val illness: String,
    val dosage: String,
    val unitsPerDose: Int,
    val instructions: String,
    val timesPerDay: Int,
    val totalDays: Int,
    val initialSupply: Int,
    val isRefillRequired: Boolean,
    val refillReason: String,
    val threshold: Int,
    val pharmacy: String,
    val form: String,
    val color: String
)

val CLINICAL_PRESETS = listOf(
    ClinicalPreset(
        title = "Throat Infection",
        medName = "Augmentin 625mg",
        illness = "Acute Bacterial Pharyngitis (Throat Infection)",
        dosage = "1 tablet (625mg)",
        unitsPerDose = 1,
        instructions = "Take with food and full glass of water. Complete full 7 days to eliminate infection.",
        timesPerDay = 2,
        totalDays = 7,
        initialSupply = 14,
        isRefillRequired = false,
        refillReason = "Acute bacterial throat infection (Self-limiting, no refill needed)",
        threshold = 4,
        pharmacy = "Polyclinic Pharmacy",
        form = "TABLET",
        color = "#6750A4"
    ),
    ClinicalPreset(
        title = "Type 2 Diabetes",
        medName = "Metformin 500mg",
        illness = "Type 2 Diabetes Mellitus",
        dosage = "1 tablet (500mg)",
        unitsPerDose = 1,
        instructions = "Take twice daily with meals to stabilize glycemic levels.",
        timesPerDay = 2,
        totalDays = 30,
        initialSupply = 60,
        isRefillRequired = true,
        refillReason = "Chronic condition: Type 2 Diabetes (Refill Required)",
        threshold = 6,
        pharmacy = "Guardian Pharmacy (Jurong Point)",
        form = "TABLET",
        color = "#028090"
    ),
    ClinicalPreset(
        title = "Hypertension",
        medName = "Amlodipine 5mg",
        illness = "Essential Hypertension",
        dosage = "1 tablet (5mg)",
        unitsPerDose = 1,
        instructions = "Take once every morning with water.",
        timesPerDay = 1,
        totalDays = 30,
        initialSupply = 30,
        isRefillRequired = true,
        refillReason = "Chronic condition: Hypertension (Continuous Refill)",
        threshold = 5,
        pharmacy = "National Polyclinic Pharmacy",
        form = "TABLET",
        color = "#00A896"
    ),
    ClinicalPreset(
        title = "Strep Throat",
        medName = "Amoxicillin 500mg",
        illness = "Acute Streptococcal Pharyngitis",
        dosage = "1 capsule (500mg)",
        unitsPerDose = 1,
        instructions = "Take every 8 hours. Complete full 10 days.",
        timesPerDay = 3,
        totalDays = 10,
        initialSupply = 30,
        isRefillRequired = false,
        refillReason = "Acute infection (No refill needed)",
        threshold = 6,
        pharmacy = "Watsons Pharmacy",
        form = "CAPSULE",
        color = "#E63946"
    ),
    ClinicalPreset(
        title = "Acute Pain/Fever",
        medName = "Paracetamol 500mg",
        illness = "Fever & Acute Body Ache",
        dosage = "2 tablets (1000mg)",
        unitsPerDose = 2,
        instructions = "Take every 6-8 hours as needed. Max 4000mg/day.",
        timesPerDay = 3,
        totalDays = 3,
        initialSupply = 18,
        isRefillRequired = false,
        refillReason = "Acute symptomatic relief (No refill needed)",
        threshold = 6,
        pharmacy = "Unity Pharmacy",
        form = "TABLET",
        color = "#825500"
    )
)

data class FormOption(val key: String, val label: String, val icon: ImageVector)

val FORM_OPTIONS = listOf(
    FormOption("TABLET", "Tablet", Icons.Default.Circle),
    FormOption("CAPSULE", "Capsule", Icons.Default.Vaccines),
    FormOption("LIQUID", "Liquid / Syrup", Icons.Default.WaterDrop),
    FormOption("DROPS", "Drops", Icons.Default.Opacity),
    FormOption("INHALER", "Inhaler", Icons.Default.Air)
)

enum class WizardStep(val stepNumber: Int, val title: String, val subtitle: String) {
    NAME(1, "Medication & Condition", "Identify drug and illness context"),
    DOSAGE(2, "Dosage & Strength", "Specify form and units per dose"),
    FREQUENCY(3, "Intake Frequency", "Set daily intake interval"),
    SUPPLY_CALCULATOR(4, "Supply & Refill Logic", "Tablet count & disease-aware refill"),
    REVIEW(5, "Instructions & Review", "Food advice & summary verification")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMedicationDialog(
    onDismiss: () -> Unit,
    onAddMedication: (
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
        pharmacyName: String,
        prescriptionPhotoUri: String?,
        frequency: String?
    ) -> Unit
) {
    var currentStep by remember { mutableStateOf(WizardStep.NAME) }

    var name by remember { mutableStateOf("") }
    var illnessReason by remember { mutableStateOf("") }
    var dosageAmount by remember { mutableStateOf("") }
    var unitsPerDose by remember { mutableIntStateOf(1) }
    var instructions by remember { mutableStateOf("") }
    var timesPerDay by remember { mutableIntStateOf(2) }
    var totalDays by remember { mutableIntStateOf(7) }
    var selectedColor by remember { mutableStateOf("#00A896") }
    var formType by remember { mutableStateOf("TABLET") }
    var prescriptionPhotoUri by remember { mutableStateOf<String?>(null) }
    var frequencyText by remember { mutableStateOf("Twice daily") }

    // Gemini Bottle Scanner State
    var isAnalyzingBottle by remember { mutableStateOf(false) }
    var analysisResultSummary by remember { mutableStateOf<String?>(null) }
    val bottleAnalyzer = remember { com.example.ai.GeminiBottleAnalyzerService() }
    val coroutineScope = rememberCoroutineScope()

    // Smart Supply & Refill State
    var initialSupply by remember { mutableIntStateOf(14) }
    var isRefillRequired by remember { mutableStateOf(false) }
    var refillReason by remember { mutableStateOf("Acute condition (No refill required)") }
    var lowSupplyThresholdUnits by remember { mutableIntStateOf(6) }
    var pharmacyName by remember { mutableStateOf("Guardian / Watsons / Polyclinic Pharmacy") }

    val colorOptions = listOf("#00A896", "#028090", "#E63946", "#F4A261", "#457B9D", "#7209B7")

    val commonDrugs = listOf(
        "Amoxicillin",
        "Augmentin",
        "Metformin",
        "Amlodipine",
        "Paracetamol",
        "Ibuprofen",
        "Azithromycin",
        "Salbutamol"
    )

    fun applyPreset(preset: ClinicalPreset) {
        name = preset.medName
        illnessReason = preset.illness
        dosageAmount = preset.dosage
        unitsPerDose = preset.unitsPerDose
        instructions = preset.instructions
        timesPerDay = preset.timesPerDay
        totalDays = preset.totalDays
        initialSupply = preset.initialSupply
        isRefillRequired = preset.isRefillRequired
        refillReason = preset.refillReason
        lowSupplyThresholdUnits = preset.threshold
        pharmacyName = preset.pharmacy
        formType = preset.form
        selectedColor = preset.color
        currentStep = WizardStep.SUPPLY_CALCULATOR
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
                .testTag("add_medication_dialog"),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Header with Step Indicator
                Column(modifier = Modifier.fillMaxWidth()) {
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
                                color = BrandTealPrimary.copy(alpha = 0.15f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${currentStep.stepNumber}/5",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = BrandTealPrimary
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = currentStep.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = currentStep.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Step Progress Bar
                    LinearProgressIndicator(
                        progress = { currentStep.stepNumber / 5f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = BrandTealPrimary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }

                // Main Interactive Body (Scrollable Step Content)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    AnimatedContent(
                        targetState = currentStep,
                        transitionSpec = {
                            if (targetState.stepNumber > initialState.stepNumber) {
                                slideInHorizontally { width -> width } + fadeIn() togetherWith
                                        slideOutHorizontally { width -> -width } + fadeOut()
                            } else {
                                slideInHorizontally { width -> -width } + fadeIn() togetherWith
                                        slideOutHorizontally { width -> width } + fadeOut()
                            }
                        },
                        label = "WizardStepTransition"
                    ) { step ->
                        when (step) {
                            // ----------------------------------------------------
                            // STEP 1: MEDICATION NAME & ILLNESS CONDITION
                            // ----------------------------------------------------
                            WizardStep.NAME -> {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    // Gemini AI Bottle / Label Vision Scanner Card
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = BrandTealPrimary.copy(alpha = 0.08f),
                                        border = BorderStroke(1.5.dp, BrandTealPrimary.copy(alpha = 0.35f)),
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
                                                Icon(
                                                    imageVector = Icons.Default.DocumentScanner,
                                                    contentDescription = "Gemini OCR",
                                                    tint = BrandTealPrimary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Gemini AI Bottle & Label Scanner",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = BrandTealPrimary
                                                    )
                                                    Text(
                                                        text = "Extract drug name, dosage & frequency from photo",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            if (isAnalyzingBottle) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.padding(vertical = 4.dp)
                                                ) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(20.dp),
                                                        strokeWidth = 2.dp,
                                                        color = BrandTealPrimary
                                                    )
                                                    Text(
                                                        text = "Gemini multimodal vision analyzing bottle label...",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = BrandTealPrimary
                                                    )
                                                }
                                            } else {
                                                Button(
                                                    onClick = {
                                                        isAnalyzingBottle = true
                                                        analysisResultSummary = null
                                                        coroutineScope.launch {
                                                            try {
                                                                val result = bottleAnalyzer.analyzeMedicationBottle(null)
                                                                name = result.name
                                                                dosageAmount = result.dosage
                                                                frequencyText = result.frequency
                                                                instructions = result.instructions
                                                                timesPerDay = result.timesPerDay
                                                                totalDays = result.totalDays
                                                                formType = result.formType
                                                                illnessReason = result.illnessReason
                                                                prescriptionPhotoUri = "content://media/prescriptions/scan_${System.currentTimeMillis()}.jpg"
                                                                analysisResultSummary = "Extracted ${result.name} (${result.dosage}) • ${(result.confidenceScore * 100).toInt()}% confidence"
                                                            } finally {
                                                                isAnalyzingBottle = false
                                                            }
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = BrandTealPrimary
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("scan_medication_bottle_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CameraAlt,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Scan Bottle / Prescription Label",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp
                                                    )
                                                }
                                            }

                                            analysisResultSummary?.let { summary ->
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = SleekSuccessGreen.copy(alpha = 0.15f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.CheckCircle,
                                                            contentDescription = null,
                                                            tint = SleekSuccessGreen,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Text(
                                                            text = summary,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = SleekSuccessGreen
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Or enter medication details manually:",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = { name = it },
                                        label = { Text("Medication Name (e.g. Augmentin, Metformin)") },
                                        placeholder = { Text("Type drug name...") },
                                        leadingIcon = { Icon(Icons.Default.Medication, contentDescription = null, tint = BrandTealPrimary) },
                                        trailingIcon = {
                                            if (name.isNotBlank()) {
                                                IconButton(onClick = { name = "" }) {
                                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("medication_name_input"),
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp)
                                    )

                                    // Quick Drug Suggestions
                                    Text(
                                        text = "Quick Prescriptions:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(commonDrugs) { drug ->
                                            SuggestionChip(
                                                onClick = {
                                                    name = drug
                                                    if (illnessReason.isBlank()) {
                                                        illnessReason = when (drug) {
                                                            "Augmentin" -> "Acute Bacterial Pharyngitis (Throat Infection)"
                                                            "Amoxicillin" -> "Acute Streptococcal Throat Infection"
                                                            "Metformin" -> "Type 2 Diabetes Mellitus"
                                                            "Amlodipine" -> "Essential Hypertension"
                                                            "Paracetamol" -> "Fever & Pain Relief"
                                                            "Ibuprofen" -> "Acute Inflammation & Pain"
                                                            "Azithromycin" -> "Acute Respiratory Infection"
                                                            "Salbutamol" -> "Asthma / Bronchospasm"
                                                            else -> "Prescribed Condition"
                                                        }
                                                    }
                                                    // Set reasonable default refill condition
                                                    if (drug in listOf("Metformin", "Amlodipine", "Salbutamol")) {
                                                        isRefillRequired = true
                                                        refillReason = "Chronic maintenance for $illnessReason"
                                                        totalDays = 30
                                                        initialSupply = 60
                                                    } else {
                                                        isRefillRequired = false
                                                        refillReason = "Acute self-limiting course (No refill needed)"
                                                        totalDays = 7
                                                        initialSupply = 14
                                                    }
                                                },
                                                label = { Text(drug, fontSize = 12.sp) }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Illness / Condition field
                                    OutlinedTextField(
                                        value = illnessReason,
                                        onValueChange = { illnessReason = it },
                                        label = { Text("What sickness or condition is being treated?") },
                                        placeholder = { Text("e.g. Throat Infection, Diabetes, Sinusitis") },
                                        leadingIcon = { Icon(Icons.Default.Healing, contentDescription = null, tint = BrandTealPrimary) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("illness_reason_input"),
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp)
                                    )

                                    // Quick Presets
                                    Text(
                                        text = "Or choose a standard clinical preset:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(CLINICAL_PRESETS) { preset ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier.clickable { applyPreset(preset) }
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(preset.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandTealPrimary)
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = if (preset.isRefillRequired) SleekAccentAmber.copy(alpha = 0.2f) else SleekSuccessGreen.copy(alpha = 0.2f)
                                                        ) {
                                                            Text(
                                                                text = if (preset.isRefillRequired) "Refill" else "Acute",
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (preset.isRefillRequired) SleekAccentAmber else SleekSuccessGreen,
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(preset.medName, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text("${preset.timesPerDay}x/day • ${preset.initialSupply} ${preset.form.lowercase()}s", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // ----------------------------------------------------
                            // STEP 2: DOSAGE & PHYSICAL FORMULATION
                            // ----------------------------------------------------
                            WizardStep.DOSAGE -> {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = BrandTealPrimary.copy(alpha = 0.1f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.Vaccines, contentDescription = null, tint = BrandTealPrimary)
                                            Text(
                                                text = "Dosage for ${name.ifBlank { "this medication" }}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandTealPrimary
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Medication Form:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(FORM_OPTIONS) { formOpt ->
                                            val isSelected = formType == formOpt.key
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) BrandTealPrimary else MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.clickable { formType = formOpt.key }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = formOpt.icon,
                                                        contentDescription = null,
                                                        tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = formOpt.label,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = dosageAmount,
                                        onValueChange = { dosageAmount = it },
                                        label = { Text("Strength / Unit (e.g. 1 tablet (625mg), 500mg)") },
                                        leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null, tint = BrandTealPrimary) },
                                        placeholder = { Text("e.g. 1 tablet (500mg)") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("dosage_amount_input"),
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp)
                                    )

                                    // Units Per Dose Stepper
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text("Units per dose:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text("How many pills/units taken each time", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                FilledTonalIconButton(
                                                    onClick = { if (unitsPerDose > 1) unitsPerDose-- },
                                                    enabled = unitsPerDose > 1
                                                ) {
                                                    Icon(Icons.Default.Remove, contentDescription = "Decrease")
                                                }
                                                Text(
                                                    text = "$unitsPerDose ${if (formType == "TABLET") "tab" else if (formType == "CAPSULE") "cap" else "unit"}",
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 15.sp,
                                                    color = BrandTealPrimary
                                                )
                                                FilledTonalIconButton(
                                                    onClick = { if (unitsPerDose < 6) unitsPerDose++ },
                                                    enabled = unitsPerDose < 6
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = "Increase")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // ----------------------------------------------------
                            // STEP 3: DAILY FREQUENCY & INTERVALS
                            // ----------------------------------------------------
                            WizardStep.FREQUENCY -> {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = BrandTealPrimary.copy(alpha = 0.1f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.Schedule, contentDescription = null, tint = BrandTealPrimary)
                                            Text(
                                                text = "How many times per day for $name?",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandTealPrimary
                                            )
                                        }
                                    }

                                    listOf(
                                        Triple(1, "Once Daily (Every 24h)", "Morning 08:00 AM"),
                                        Triple(2, "Twice Daily (Every 12h)", "Morning 08:00 AM & Evening 08:00 PM"),
                                        Triple(3, "Three Times Daily (Every 8h)", "08:00 AM, 02:00 PM, 08:00 PM"),
                                        Triple(4, "Four Times Daily (Every 6h)", "08:00 AM, 12:00 PM, 06:00 PM, 12:00 AM")
                                    ).forEach { (count, label, schedule) ->
                                        val isSelected = timesPerDay == count
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSelected) BrandTealPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                if (isSelected) 2.dp else 1.dp,
                                                if (isSelected) BrandTealPrimary else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    timesPerDay = count
                                                    // Auto adjust supply calculation for acute regimens
                                                    if (!isRefillRequired) {
                                                        initialSupply = timesPerDay * totalDays * unitsPerDose
                                                    }
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = label,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = if (isSelected) BrandTealPrimary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = schedule,
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = {
                                                        timesPerDay = count
                                                        if (!isRefillRequired) {
                                                            initialSupply = timesPerDay * totalDays * unitsPerDose
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // ----------------------------------------------------
                            // STEP 4: SUPPLY & REFILL LOGIC (Context-Aware Calculation)
                            // ----------------------------------------------------
                            WizardStep.SUPPLY_CALCULATOR -> {
                                val dailyUnits = (timesPerDay * unitsPerDose).coerceAtLeast(1)
                                val calculatedDays = (initialSupply / dailyUnits).coerceAtLeast(1)
                                val unitLabel = if (formType == "TABLET") "tablets" else if (formType == "CAPSULE") "capsules" else "units"

                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = BrandTealPrimary.copy(alpha = 0.1f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.Inventory, contentDescription = null, tint = BrandTealPrimary)
                                            Text(
                                                text = "Tablet Calculation & Refill Policy",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandTealPrimary
                                            )
                                        }
                                    }

                                    // Condition Context Selector: Acute vs Chronic / Refill Required
                                    Text(
                                        text = "Is this medication required for ongoing refills?",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        // Option 1: Acute / Self-limiting (No Refill)
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (!isRefillRequired) BrandTealPrimary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                if (!isRefillRequired) 2.dp else 1.dp,
                                                if (!isRefillRequired) BrandTealPrimary else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    isRefillRequired = false
                                                    refillReason = "Acute condition: ${illnessReason.ifBlank { "Throat Infection" }} (Self-limiting, no refill needed)"
                                                    initialSupply = timesPerDay * totalDays * unitsPerDose
                                                }
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = if (!isRefillRequired) BrandTealPrimary else MaterialTheme.colorScheme.outline,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        "Acute Sickness",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = if (!isRefillRequired) BrandTealPrimary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    "e.g. Throat infection, flu, acute course.",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    "No refill needed.",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SleekSuccessGreen
                                                )
                                            }
                                        }

                                        // Option 2: Chronic Disease or Doctor Refill Required
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isRefillRequired) SleekAccentAmber.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                if (isRefillRequired) 2.dp else 1.dp,
                                                if (isRefillRequired) SleekAccentAmber else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    isRefillRequired = true
                                                    refillReason = "Continuous maintenance for ${illnessReason.ifBlank { "Chronic condition" }} (Refill required)"
                                                    if (initialSupply < 30) initialSupply = 30
                                                    totalDays = 30
                                                }
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Autorenew,
                                                        contentDescription = null,
                                                        tint = if (isRefillRequired) SleekAccentAmber else MaterialTheme.colorScheme.outline,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        "Chronic / Refill",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = if (isRefillRequired) Color(0xFF825500) else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    "e.g. Diabetes, hypertension, doctor refill.",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    "Low Supply alerts enabled.",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SleekAccentAmber
                                                )
                                            }
                                        }
                                    }

                                    // Initial Supply Stepper
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text("Total Dispensed Supply:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                    Text("Starting quantity in bottle/box", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    FilledTonalIconButton(
                                                        onClick = { if (initialSupply > 1) initialSupply-- },
                                                        enabled = initialSupply > 1
                                                    ) {
                                                        Icon(Icons.Default.Remove, contentDescription = "Decrease")
                                                    }
                                                    Text(
                                                        text = "$initialSupply $unitLabel",
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 15.sp,
                                                        color = BrandTealPrimary
                                                    )
                                                    FilledTonalIconButton(
                                                        onClick = { if (initialSupply < 200) initialSupply++ },
                                                        enabled = initialSupply < 200
                                                    ) {
                                                        Icon(Icons.Default.Add, contentDescription = "Increase")
                                                    }
                                                }
                                            }

                                            // Quick Supply Chips
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                listOf(14, 28, 30, 60, 90).forEach { qty ->
                                                    FilterChip(
                                                        selected = initialSupply == qty,
                                                        onClick = { initialSupply = qty },
                                                        label = { Text("$qty $unitLabel", fontSize = 11.sp) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Course Duration Stepper
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text("Course / Prescription Days:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text("Active schedule window", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                FilledTonalIconButton(
                                                    onClick = { if (totalDays > 1) totalDays-- },
                                                    enabled = totalDays > 1
                                                ) {
                                                    Icon(Icons.Default.Remove, contentDescription = "Decrease")
                                                }
                                                Text(
                                                    text = "$totalDays days",
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 15.sp,
                                                    color = BrandTealPrimary
                                                )
                                                FilledTonalIconButton(
                                                    onClick = { if (totalDays < 90) totalDays++ },
                                                    enabled = totalDays < 90
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = "Increase")
                                                }
                                            }
                                        }
                                    }

                                    // Refill Configuration Section (Shown when Refill is required)
                                    if (isRefillRequired) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = SleekAccentAmber.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, SleekAccentAmber.copy(alpha = 0.5f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = SleekAccentAmber)
                                                    Text(
                                                        "Low Supply Notification Threshold",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = Color(0xFF825500)
                                                    )
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        "Trigger alert when remaining count reaches:",
                                                        fontSize = 12.sp,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        FilledTonalIconButton(
                                                            onClick = { if (lowSupplyThresholdUnits > 2) lowSupplyThresholdUnits-- },
                                                            enabled = lowSupplyThresholdUnits > 2
                                                        ) {
                                                            Icon(Icons.Default.Remove, contentDescription = null)
                                                        }
                                                        Text(
                                                            text = "≤ $lowSupplyThresholdUnits tabs",
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 13.sp,
                                                            color = Color(0xFF825500)
                                                        )
                                                        FilledTonalIconButton(
                                                            onClick = { if (lowSupplyThresholdUnits < 20) lowSupplyThresholdUnits++ },
                                                            enabled = lowSupplyThresholdUnits < 20
                                                        ) {
                                                            Icon(Icons.Default.Add, contentDescription = null)
                                                        }
                                                    }
                                                }

                                                OutlinedTextField(
                                                    value = pharmacyName,
                                                    onValueChange = { pharmacyName = it },
                                                    label = { Text("Designated Pharmacy for Refill Check") },
                                                    leadingIcon = { Icon(Icons.Default.LocalPharmacy, contentDescription = null, tint = SleekAccentAmber) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Dynamic Supply Calculation Card
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isRefillRequired) SleekAccentAmber.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primaryContainer
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Daily Consumption Rate:", fontSize = 12.sp)
                                                Text("$dailyUnits $unitLabel / day", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Total Supply Longevity:", fontSize = 12.sp)
                                                Text("$calculatedDays Days ($initialSupply $unitLabel)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                            if (isRefillRequired) {
                                                Text(
                                                    text = "⚠️ Automated 'Low Supply' notification will trigger when inventory drops to ≤ $lowSupplyThresholdUnits $unitLabel (~${(lowSupplyThresholdUnits / dailyUnits).coerceAtLeast(1)} days left) to advise a pharmacy check at $pharmacyName.",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF825500)
                                                )
                                            } else {
                                                Text(
                                                    text = "✅ Acute / self-limiting condition (${illnessReason.ifBlank { "Throat Infection" }}). No refill notification will trigger when the course finishes.",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SleekSuccessGreen
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // ----------------------------------------------------
                            // STEP 5: SPECIAL INSTRUCTIONS & FINAL REVIEW
                            // ----------------------------------------------------
                            WizardStep.REVIEW -> {
                                val dailyUnits = (timesPerDay * unitsPerDose).coerceAtLeast(1)
                                val unitLabel = if (formType == "TABLET") "tablets" else if (formType == "CAPSULE") "capsules" else "units"

                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Text(
                                        text = "Any food advice or special clinical notes?",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    // Food Advice Quick Chips
                                    val quickInstructions = listOf(
                                        "Take with or after meals",
                                        "Take on empty stomach (1h before / 2h after)",
                                        "Take with full glass of water",
                                        "Complete full acute course",
                                        "Avoid dairy within 2 hours"
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(quickInstructions) { advice ->
                                            SuggestionChip(
                                                onClick = {
                                                    instructions = if (instructions.isBlank()) advice else "$instructions. $advice"
                                                },
                                                label = { Text(advice, fontSize = 11.sp) }
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = instructions,
                                        onValueChange = { instructions = it },
                                        label = { Text("Clinical & Administration Notes") },
                                        placeholder = { Text("e.g. Take with food...") },
                                        leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, tint = BrandTealPrimary) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("instructions_input"),
                                        shape = RoundedCornerShape(16.dp)
                                    )

                                    // Card Color Theme Picker
                                    Text(
                                        text = "Regimen Card Color:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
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
                                                    .size(34.dp)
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
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Summary Verification Card
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        border = BorderStroke(1.5.dp, BrandTealPrimary)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isRefillRequired) "CHRONIC REFILL REGIMEN" else "ACUTE REGIMEN SUMMARY",
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 11.sp,
                                                    letterSpacing = 1.sp,
                                                    color = if (isRefillRequired) SleekAccentAmber else BrandTealPrimary
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = BrandTealPrimary
                                                ) {
                                                    Text(formType, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                                }
                                            }

                                            Text(
                                                text = "${name.ifBlank { "Medication" }} • ${dosageAmount.ifBlank { "$unitsPerDose $unitLabel" }}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Treating: ${illnessReason.ifBlank { "Prescribed Condition" }}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Schedule: ${timesPerDay}x daily ($dailyUnits $unitLabel/day) for $totalDays days",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Inventory: $initialSupply $unitLabel initially dispensed",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (isRefillRequired) {
                                                    "Refill Alert: Enabled (triggers when ≤ $lowSupplyThresholdUnits $unitLabel at $pharmacyName)"
                                                } else {
                                                    "Refill Alert: Suppressed (Acute self-limiting condition)"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isRefillRequired) SleekAccentAmber else SleekSuccessGreen,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Navigation Action Buttons (Back, Next, Submit)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentStep != WizardStep.NAME) {
                        OutlinedButton(
                            onClick = {
                                currentStep = when (currentStep) {
                                    WizardStep.DOSAGE -> WizardStep.NAME
                                    WizardStep.FREQUENCY -> WizardStep.DOSAGE
                                    WizardStep.SUPPLY_CALCULATOR -> WizardStep.FREQUENCY
                                    WizardStep.REVIEW -> WizardStep.SUPPLY_CALCULATOR
                                    WizardStep.NAME -> WizardStep.NAME
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.4f).height(50.dp)
                        ) {
                            Text("Back")
                        }
                    }

                    Button(
                        onClick = {
                            when (currentStep) {
                                WizardStep.NAME -> {
                                    if (name.isNotBlank()) currentStep = WizardStep.DOSAGE
                                }
                                WizardStep.DOSAGE -> {
                                    if (dosageAmount.isBlank()) {
                                        dosageAmount = "$unitsPerDose ${if (formType == "TABLET") "tablet" else if (formType == "CAPSULE") "capsule" else "unit"}"
                                    }
                                    currentStep = WizardStep.FREQUENCY
                                }
                                WizardStep.FREQUENCY -> {
                                    currentStep = WizardStep.SUPPLY_CALCULATOR
                                }
                                WizardStep.SUPPLY_CALCULATOR -> {
                                    currentStep = WizardStep.REVIEW
                                }
                                WizardStep.REVIEW -> {
                                    if (name.isNotBlank()) {
                                        onAddMedication(
                                            name.trim(),
                                            illnessReason.ifBlank { "Prescribed Condition" }.trim(),
                                            dosageAmount.ifBlank { "$unitsPerDose dose" }.trim(),
                                            instructions.ifBlank { "Take as directed by physician." }.trim(),
                                            timesPerDay,
                                            totalDays,
                                            selectedColor,
                                            formType,
                                            initialSupply,
                                            initialSupply,
                                            unitsPerDose,
                                            isRefillRequired,
                                            refillReason.ifBlank { if (isRefillRequired) "Chronic condition" else "Acute course" }.trim(),
                                            lowSupplyThresholdUnits,
                                            pharmacyName.ifBlank { "Guardian / Watsons / Polyclinic Pharmacy" }.trim(),
                                            prescriptionPhotoUri,
                                            frequencyText
                                        )
                                        onDismiss()
                                    }
                                }
                            }
                        },
                        enabled = when (currentStep) {
                            WizardStep.NAME -> name.isNotBlank()
                            else -> true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandTealPrimary),
                        modifier = Modifier
                            .weight(if (currentStep == WizardStep.NAME) 1f else 0.6f)
                            .height(50.dp)
                            .testTag(if (currentStep == WizardStep.REVIEW) "submit_new_medication_button" else "wizard_next_button")
                    ) {
                        Text(
                            text = when (currentStep) {
                                WizardStep.REVIEW -> "Save Regimen"
                                WizardStep.NAME -> "Continue to Dosage >"
                                WizardStep.DOSAGE -> "Set Frequency >"
                                WizardStep.FREQUENCY -> "Calculate Supply >"
                                WizardStep.SUPPLY_CALCULATOR -> "Review Regimen >"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
