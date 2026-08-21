package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.*
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.CureTrackViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: CureTrackViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiThemeMode by viewModel.uiThemeMode.collectAsStateWithLifecycle()
            val fontScale by viewModel.fontScale.collectAsStateWithLifecycle()
            AgeAdaptiveThemeProvider(ageTier = uiThemeMode, fontScale = fontScale) {
                CureTrackApp(viewModel)
            }
        }
    }
}

enum class HavenAppScreen {
    AUTH,
    BIOMETRIC_LOCK,
    ACCESSIBILITY,
    PRIVACY_CENTER,
    ONBOARDING,
    PATIENT_INVITE,
    ANGEL_LINK,
    HISTORY,
    SUPPORT_CHAT,
    MAIN_SCAFFOLD
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CureTrackApp(viewModel: CureTrackViewModel) {
    val currentRole by viewModel.currentRole.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val medications by viewModel.medications.collectAsStateWithLifecycle()
    val doseLogs by viewModel.doseLogs.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val simulatedOffsetHours by viewModel.simulatedOffsetHours.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()
    val trustMode by viewModel.trustMode.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val fontScale by viewModel.fontScale.collectAsStateWithLifecycle()
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsStateWithLifecycle()
    val isAppUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var showOnboarding by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Patient Home, 1: Angel Console, 2: Analytics
    var showAddMedDialog by remember { mutableStateOf(false) }
    var editingMedication by remember { mutableStateOf<Medication?>(null) }
    var activeAiDoseLog by remember { mutableStateOf<DoseLog?>(null) }
    var showSingpassConsent by remember { mutableStateOf(false) }
    var celebrationMedicationName by remember { mutableStateOf<String?>(null) }
    var showTimeSimulatorSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showSecurityAuditDialog by remember { mutableStateOf(false) }
    var showDataHealthDialog by remember { mutableStateOf(false) }
    var showHistoryScreen by remember { mutableStateOf(false) }
    var showSupportChatScreen by remember { mutableStateOf(false) }
    var showPatientInviteScreen by remember { mutableStateOf(false) }
    var showAngelLinkScreen by remember { mutableStateOf(false) }
    var showAccessibilitySettings by remember { mutableStateOf(false) }
    var showPrivacyCenter by remember { mutableStateOf(false) }
    var showEmergencyKitDialog by remember { mutableStateOf(false) }

    // Request Notification Permission on Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Schedule WorkManager notification alarms whenever dose logs load or change
    LaunchedEffect(doseLogs) {
        if (doseLogs.isNotEmpty()) {
            viewModel.scheduleUpcomingMedicationAlerts()
        }
    }

    // Sync selected tab if role switches
    LaunchedEffect(currentRole) {
        selectedTab = if (currentRole == UserRole.PATIENT) 0 else 1
    }

    val currentScreen = when {
        !authState.isAuthenticated -> HavenAppScreen.AUTH
        isBiometricEnabled && !isAppUnlocked -> HavenAppScreen.BIOMETRIC_LOCK
        showAccessibilitySettings -> HavenAppScreen.ACCESSIBILITY
        showPrivacyCenter -> HavenAppScreen.PRIVACY_CENTER
        showOnboarding -> HavenAppScreen.ONBOARDING
        showPatientInviteScreen -> HavenAppScreen.PATIENT_INVITE
        showAngelLinkScreen -> HavenAppScreen.ANGEL_LINK
        showHistoryScreen -> HavenAppScreen.HISTORY
        showSupportChatScreen -> HavenAppScreen.SUPPORT_CHAT
        else -> HavenAppScreen.MAIN_SCAFFOLD
    }

    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = { CalmMotion.screenTransitionSpec() },
        label = "calm_screen_transition"
    ) { screen ->
        when (screen) {
            HavenAppScreen.AUTH -> {
                AuthGatewayScreen(
                    authState = authState,
                    onGoogleSignIn = { actCtx, onError ->
                        viewModel.initiateGoogleSignIn(actCtx, onError)
                    },
                    onSignUp = { name, email, password, role, age, onError ->
                        viewModel.signUpWithCredentials(
                            name = name,
                            email = email,
                            passwordPlain = password,
                            role = role,
                            age = age,
                            onSuccess = {},
                            onError = onError
                        )
                    },
                    onSignIn = { email, password, onError ->
                        viewModel.signInWithCredentials(
                            email = email,
                            passwordPlain = password,
                            onSuccess = {},
                            onError = onError
                        )
                    },
                    onExploreAsGuest = {
                        viewModel.signInAsGuestDemo()
                    }
                )
            }
            HavenAppScreen.BIOMETRIC_LOCK -> {
                BiometricLockScreen(
                    patientName = profile.name,
                    onUnlockSuccess = { viewModel.unlockApp() }
                )
            }
            HavenAppScreen.ACCESSIBILITY -> {
                AccessibilitySettingsScreen(
                    currentAgeTier = profile.ageTier,
                    currentFontScale = fontScale,
                    onFontScaleChange = { scale -> viewModel.setFontScale(scale) },
                    onResetToDefault = { viewModel.resetFontScaleToDefault() },
                    onAgeTierChange = { tier -> viewModel.setAgeTier(tier) },
                    onBack = { showAccessibilitySettings = false }
                )
            }
            HavenAppScreen.PRIVACY_CENTER -> {
                PrivacyCenterScreen(
                    profile = profile,
                    doseLogs = doseLogs,
                    auditLogs = auditLogs,
                    onPurgeSingleIngestionLog = { doseId -> viewModel.purgeSingleDoseAiData(doseId) },
                    onPurgeAllAiMetadata = { viewModel.purgeAllAiMetadata() },
                    onRevokeAngelAccess = { angelName -> viewModel.revokeAngelAccess(angelName) },
                    onBack = { showPrivacyCenter = false }
                )
            }
            HavenAppScreen.ONBOARDING -> {
                OnboardingScreen(onFinish = { showOnboarding = false })
            }
            HavenAppScreen.PATIENT_INVITE -> {
                PatientInviteCodeScreen(
                    profile = profile,
                    onBack = { showPatientInviteScreen = false },
                    onGenerateNewCode = { viewModel.generateNewInviteCode() },
                    onRevokeAngel = { angelName -> viewModel.revokeAngelAccess(angelName) },
                    onRevokeAllAngels = { viewModel.revokeAllAngelsAccess() }
                )
            }
            HavenAppScreen.ANGEL_LINK -> {
                AngelLinkPatientScreen(
                    linkedAngelNames = profile.linkedAngelNames,
                    onLinkCode = { code ->
                        viewModel.linkAngelByCode(code)
                        showAngelLinkScreen = false
                    },
                    onBack = { showAngelLinkScreen = false }
                )
            }
            HavenAppScreen.HISTORY -> {
                MedicationHistoryScreen(
                    doseLogs = doseLogs,
                    medications = medications,
                    onBack = { showHistoryScreen = false },
                    onGenerateReport = { range -> viewModel.generateAdherenceReport(range) }
                )
            }
            HavenAppScreen.SUPPORT_CHAT -> {
                SupportChatbotScreen(
                    messages = chatMessages,
                    isLoading = isChatLoading,
                    medications = medications,
                    onSendMessage = { query -> viewModel.sendChatMessage(query) },
                    onClearChat = { viewModel.clearChatHistory() },
                    onBack = { showSupportChatScreen = false }
                )
            }
            HavenAppScreen.MAIN_SCAFFOLD -> {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("cure_track_root"),
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_haven_brand_logo),
                                        contentDescription = "Haven Logo",
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Haven",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Medicine & Care Circle",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            },
                            actions = {
                                // Quick Tour / Onboarding Icon
                                IconButton(onClick = { showOnboarding = true }) {
                                    Icon(
                                        imageVector = Icons.Default.HelpOutline,
                                        contentDescription = "Tour & Guide",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Time Simulator Pill
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (simulatedOffsetHours > 0) SleekAccentAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .clickable { showTimeSimulatorSheet = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FastForward,
                                            contentDescription = "Simulate Time",
                                            tint = if (simulatedOffsetHours > 0) SleekAccentAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (simulatedOffsetHours == 0) "Time Sim" else "+${simulatedOffsetHours}h Sim",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (simulatedOffsetHours > 0) SleekAccentAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Settings & Invite Code Quick Button
                                IconButton(
                                    onClick = { showSettingsDialog = true },
                                    modifier = Modifier.testTag("top_bar_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Settings & Pairing Code",
                                        tint = SleekPrimary
                                    )
                                }

                                // Child / Adult Theme Switcher Pill
                                val uiThemeMode by viewModel.uiThemeMode.collectAsStateWithLifecycle()
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (uiThemeMode == AgeTier.CHILDREN) SleekAccentAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .clickable { viewModel.toggleChildAdultTheme() }
                                        .testTag("theme_mode_toggle_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (uiThemeMode == AgeTier.CHILDREN) Icons.Default.ChildCare else Icons.Default.Person,
                                            contentDescription = "Toggle Child/Adult Theme",
                                            tint = if (uiThemeMode == AgeTier.CHILDREN) SleekAccentAmber else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (uiThemeMode == AgeTier.CHILDREN) "Child" else "Adult",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (uiThemeMode == AgeTier.CHILDREN) SleekAccentAmber else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                // Role Switcher Chip
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (currentRole == UserRole.PATIENT) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .clickable {
                                            viewModel.switchRole(
                                                if (currentRole == UserRole.PATIENT) UserRole.ANGEL else UserRole.PATIENT
                                            )
                                        }
                                        .testTag("role_switcher_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (currentRole == UserRole.PATIENT) Icons.Default.Person else Icons.Default.Favorite,
                                            contentDescription = null,
                                            tint = if (currentRole == UserRole.PATIENT) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (currentRole == UserRole.PATIENT) "My View" else "Care Circle",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (currentRole == UserRole.PATIENT) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            modifier = Modifier.navigationBarsPadding(),
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp
                        ) {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = {
                                    selectedTab = 0
                                    viewModel.switchRole(UserRole.PATIENT)
                                },
                                icon = { Icon(Icons.Default.Medication, contentDescription = "Medicines") },
                                label = { Text("Medicines") },
                                modifier = Modifier.testTag("nav_patient_tab")
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = {
                                    selectedTab = 1
                                    viewModel.switchRole(UserRole.ANGEL)
                                },
                                icon = { Icon(Icons.Default.VolunteerActivism, contentDescription = "Care Circle") },
                                label = { Text("Care Circle") },
                                modifier = Modifier.testTag("nav_angel_tab")
                            )
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                icon = { Icon(Icons.Default.BarChart, contentDescription = "Insights") },
                                label = { Text("Insights") },
                                modifier = Modifier.testTag("nav_analytics_tab")
                            )
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        // Age Tier Selector Subheader (when on Patient Tab)
                        if (selectedTab == 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "AGE-ADAPTIVE UI:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(
                                            AgeTier.JUNIOR to "Junior (12)",
                                            AgeTier.ADULT to "Adult",
                                            AgeTier.SENIOR to "Senior (75+)"
                                        ).forEach { (tier, label) ->
                                            val isSelected = profile.ageTier == tier
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                                modifier = Modifier
                                                    .clickable { viewModel.setAgeTier(tier) }
                                                    .testTag("age_tier_${tier.name.lowercase()}")
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Main Content Body with Calming Tab Transitions
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = { CalmMotion.tabTransitionSpec(targetState, initialState) },
                            label = "calm_tab_transition"
                        ) { tabIndex ->
                            when (tabIndex) {
                                0 -> {
                                    PatientHomeScreen(
                                        profile = profile,
                                        medications = medications,
                                        doseLogs = doseLogs,
                                        simulatedOffsetHours = simulatedOffsetHours,
                                        trustMode = trustMode,
                                        onTrustModeChanged = { mode -> viewModel.setTrustMode(mode) },
                                        onOpenAiVerification = { log -> activeAiDoseLog = log },
                                        onRecordTrustSliderDose = { log -> viewModel.recordTrustSliderDose(log) },
                                        onOpenAddMedication = { showAddMedDialog = true },
                                        onOpenAdjustMedication = { med -> editingMedication = med },
                                        onOpenHistory = { showHistoryScreen = true },
                                        onOpenSupportChat = { showSupportChatScreen = true },
                                        onOpenSettings = { showSettingsDialog = true },
                                        onOpenSingpassConsent = { showSingpassConsent = true },
                                        onOpenCureCelebration = { name -> celebrationMedicationName = name }
                                    )
                                }
                                1 -> {
                                    AngelDashboardScreen(
                                        profile = profile,
                                        medications = medications,
                                        doseLogs = doseLogs,
                                        notifications = notifications,
                                        simulatedOffsetHours = simulatedOffsetHours,
                                        onApproveDose = { id -> viewModel.approveAngelDose(id) },
                                        onRejectDose = { id, reason -> viewModel.rejectAngelDose(id, reason) },
                                        onSendReminder = { medName -> viewModel.sendAngelReminder(medName) },
                                        onSendCaregiverNudge = { patientName, medName -> viewModel.sendCaregiverNudge(patientName, medName) },
                                        onSendQuickAlert = { patientName, medName, alertType, message ->
                                            viewModel.sendQuickAlert(patientName, medName, alertType, message)
                                        },
                                        onTriggerMissedAlert = { log -> viewModel.triggerMissedDoseAlert(log) },
                                        onOpenAddMedication = { showAddMedDialog = true },
                                        onOpenAdjustMedication = { med -> editingMedication = med },
                                        onOpenHistory = { showHistoryScreen = true },
                                        onOpenLinkPatient = { showAngelLinkScreen = true },
                                        onOpenAuditLogs = { showSecurityAuditDialog = true },
                                        auditLogs = auditLogs
                                    )
                                }
                                2 -> {
                                    AnalyticsScreen(
                                        medications = medications,
                                        doseLogs = doseLogs,
                                        onPurgeAllData = { viewModel.purgeAllData() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal: AI Ingestion Verification (Step 1)
    activeAiDoseLog?.let { doseLog ->
        AiVerificationModal(
            doseLog = doseLog,
            onDismiss = { activeAiDoseLog = null },
            onVerifyWithAi = { log -> viewModel.verifyIngestionWithAi(log) },
            onVerificationSuccess = { log, score, summary ->
                viewModel.recordAiDose(log, score, summary)
            }
        )
    }

    // Modal: Add Acute / Chronic Medication Regimen
    if (showAddMedDialog) {
        AddMedicationDialog(
            onDismiss = { showAddMedDialog = false },
            onAddMedication = { name, illness, dosage, instructions, timesPerDay, totalDays, colorHex, formType,
                                initialSupply, remainingSupply, unitsPerDose, isRefillRequired, refillReason, lowSupplyThresholdUnits, pharmacyName,
                                prescriptionPhotoUri, frequency ->
                viewModel.addMedication(
                    name = name,
                    illness = illness,
                    dosage = dosage,
                    instructions = instructions,
                    timesPerDay = timesPerDay,
                    totalDays = totalDays,
                    colorHex = colorHex,
                    formType = formType,
                    initialSupply = initialSupply,
                    remainingSupply = remainingSupply,
                    unitsPerDose = unitsPerDose,
                    isRefillRequired = isRefillRequired,
                    refillReason = refillReason,
                    lowSupplyThresholdUnits = lowSupplyThresholdUnits,
                    pharmacyName = pharmacyName,
                    prescriptionPhotoUri = prescriptionPhotoUri,
                    frequency = frequency
                )
            }
        )
    }

    // Modal: Adjust / Edit Existing Medication Regimen
    editingMedication?.let { med ->
        AdjustMedicationDialog(
            medication = med,
            onDismiss = { editingMedication = null },
            onSaveAdjustments = { name, illness, dosage, instructions, timesPerDay, totalDays, colorHex, formType,
                                  initialSupply, remainingSupply, unitsPerDose, isRefillRequired, refillReason, lowSupplyThresholdUnits, pharmacyName ->
                viewModel.updateMedication(
                    medicationId = med.id,
                    name = name,
                    illness = illness,
                    dosage = dosage,
                    instructions = instructions,
                    timesPerDay = timesPerDay,
                    totalDays = totalDays,
                    colorHex = colorHex,
                    formType = formType,
                    initialSupply = initialSupply,
                    remainingSupply = remainingSupply,
                    unitsPerDose = unitsPerDose,
                    isRefillRequired = isRefillRequired,
                    refillReason = refillReason,
                    lowSupplyThresholdUnits = lowSupplyThresholdUnits,
                    pharmacyName = pharmacyName
                )
                editingMedication = null
            },
            onRestockMedication = { medId, addedUnits ->
                viewModel.restockMedication(medId, addedUnits)
            },
            onDeleteMedication = { medId ->
                viewModel.deleteMedication(medId)
                editingMedication = null
            }
        )
    }

    // Modal: Settings Dialog (Authentication, Theme, Notification Alert, Account Deletion & Pairing)
    if (showSettingsDialog) {
        SettingsDialog(
            profile = profile,
            authState = authState,
            selectedTrustMode = trustMode,
            onTrustModeChanged = { mode -> viewModel.setTrustMode(mode) },
            onAgeChanged = { newAge -> viewModel.setAge(newAge) },
            onAgeTierChanged = { tier -> viewModel.setAgeTier(tier) },
            onGenerateNewInviteCode = { viewModel.generateNewInviteCode() },
            onOpenInviteCodeScreen = {
                showSettingsDialog = false
                showPatientInviteScreen = true
            },
            onTestNotificationAlert = {
                val firstMed = medications.firstOrNull()
                viewModel.triggerTestNotificationAlert(
                    firstMed?.name ?: "Amoxicillin",
                    firstMed?.dosageAmount ?: "500mg"
                )
            },
            onGoogleSignInClick = { ctx -> viewModel.initiateGoogleSignIn(ctx) },
            onSignOutClick = { viewModel.signOut() },
            onDeleteAccount = { viewModel.deleteAccountAndPurgeData() },
            onRestartOnboarding = {
                showSettingsDialog = false
                showOnboarding = true
            },
            onOpenAdherenceReport = {
                showSettingsDialog = false
                showHistoryScreen = true
            },
            onOpenAuditLogs = {
                showSettingsDialog = false
                showSecurityAuditDialog = true
            },
            onOpenDataHealth = {
                showSettingsDialog = false
                showDataHealthDialog = true
            },
            currentFontScale = fontScale,
            onFontScaleChanged = { scale -> viewModel.setFontScale(scale) },
            onResetFontScale = { viewModel.resetFontScaleToDefault() },
            isBiometricEnabled = isBiometricEnabled,
            onToggleBiometrics = { enabled -> viewModel.setBiometricEnabled(enabled) },
            onOpenAccessibilitySettings = {
                showSettingsDialog = false
                showAccessibilitySettings = true
            },
            onOpenPrivacyCenter = {
                showSettingsDialog = false
                showPrivacyCenter = true
            },
            onOpenEmergencyKit = {
                showSettingsDialog = false
                showEmergencyKitDialog = true
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    // Modal: Offline Emergency Medical ID Kit
    if (showEmergencyKitDialog) {
        OfflineEmergencyKitDialog(
            profile = profile,
            medications = medications,
            onDismiss = { showEmergencyKitDialog = false }
        )
    }

    // Modal: Data Health & PDPA Privacy Console (Right to be Forgotten)
    if (showDataHealthDialog) {
        DataHealthDialog(
            profile = profile,
            medications = medications,
            doseLogs = doseLogs,
            auditLogs = auditLogs,
            onPurgeAiMetadata = { viewModel.purgeAiIngestionMetadata() },
            onPurgeHistoricalLogs = { days -> viewModel.purgeHistoricalDoseLogs(days) },
            onRevokeAllAngels = { viewModel.revokeAllAngelsAccess() },
            onCompleteRightToErasure = { viewModel.deleteAccountAndPurgeData() },
            onDismiss = { showDataHealthDialog = false }
        )
    }

    // Modal: Security & Audit Trail Dialog (Immutable Ledger)
    if (showSecurityAuditDialog) {
        SecurityAuditLogDialog(
            auditLogs = auditLogs,
            onDismiss = { showSecurityAuditDialog = false }
        )
    }

    // Modal: Singpass Minor Consent
    if (showSingpassConsent) {
        SingpassConsentModal(
            minorName = profile.name,
            onDismiss = { showSingpassConsent = false },
            onConsentApproved = { guardianName, nric ->
                viewModel.completeMinorConsent(guardianName, nric)
            }
        )
    }

    // Modal: Cure Celebration & PDPA Auto-Purge
    celebrationMedicationName?.let { medName ->
        CureCelebrationDialog(
            medicationName = medName,
            onDismiss = { celebrationMedicationName = null },
            onPurgeData = { viewModel.purgeAllData() }
        )
    }

    // Time Simulation Bottom Sheet / Dialog
    if (showTimeSimulatorSheet) {
        AlertDialog(
            onDismissRequest = { showTimeSimulatorSheet = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = SleekPrimary)
                    Text("Dose Window Time Simulator")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Simulate time progression to test live dose states and Angel triggers:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            viewModel.advanceSimulatedTime(1)
                            showTimeSimulatorSheet = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SleekAccentAmber)
                    ) {
                        Text("+1 Hour (Open Dose Window & Angel Remind Button)", color = Color.Black)
                    }

                    Button(
                        onClick = {
                            viewModel.advanceSimulatedTime(3)
                            showTimeSimulatorSheet = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SleekAlertRed)
                    ) {
                        Text("+3 Hours (Trigger Missed Dose & Red Call Alert)")
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.resetSimulatedTime()
                            showTimeSimulatorSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset to Current Real Time")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimeSimulatorSheet = false }) {
                    Text("Close")
                }
            }
        )
    }
}
