package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiVerificationResult
import com.example.ai.GeminiSupportService
import com.example.ai.GeminiVerificationService
import com.example.data.db.AppDatabase
import com.example.data.models.*
import com.example.data.repository.AuthResult
import com.example.data.repository.AuthState
import com.example.data.repository.CureTrackRepository
import com.example.data.repository.FirebaseSyncService
import com.example.security.AppCheckSecurityManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CureTrackViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = CureTrackRepository(
        database.userAccountDao(),
        database.medicationDao(),
        database.doseLogDao(),
        database.angelNotificationDao(),
        database.securityAuditLogDao()
    )
    private val geminiService = GeminiVerificationService()
    private val geminiBottleAnalyzerService = com.example.ai.GeminiBottleAnalyzerService()
    private val supportChatService = GeminiSupportService()
    val firebaseSyncService = FirebaseSyncService(application)
    val voiceGuidanceManager = com.example.ai.VoiceGuidanceManager(application)
    val biometricLockManager = com.example.security.BiometricLockManager(application)

    val isBiometricLockEnabled: StateFlow<Boolean> = biometricLockManager.isBiometricEnabled
    val isBiometricEnabled: StateFlow<Boolean> = biometricLockManager.isBiometricEnabled
    val isAppUnlocked: StateFlow<Boolean> = biometricLockManager.isAppUnlocked

    val syncBatchStats: StateFlow<com.example.data.sync.SyncBatchStats> = firebaseSyncService.batchManager.stats

    private val _fontScale = MutableStateFlow(1.0f)
    val fontScale: StateFlow<Float> = _fontScale.asStateFlow()

    private val _uiThemeMode = MutableStateFlow(AgeTier.ADULT)
    val uiThemeMode: StateFlow<AgeTier> = _uiThemeMode.asStateFlow()

    val isChildTheme: StateFlow<Boolean> = _uiThemeMode
        .map { it == AgeTier.CHILDREN }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _currentUserEmail = MutableStateFlow<String?>(null)
    val currentUserEmail: StateFlow<String?> = _currentUserEmail.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val medications: StateFlow<List<Medication>> = _currentUserEmail
        .flatMapLatest { email ->
            if (email.isNullOrBlank()) repository.allMedications
            else repository.getMedicationsForUser(email)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val doseLogs: StateFlow<List<DoseLog>> = _currentUserEmail
        .flatMapLatest { email ->
            if (email.isNullOrBlank()) repository.allDoseLogs
            else repository.getDoseLogsForUser(email)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val smartReminderRecommendations: StateFlow<List<com.example.ai.SmartReminderRecommendation>> =
        combine(medications, doseLogs) { meds, logs ->
            com.example.ai.SmartReminderPredictor.analyzeAndPredictOptimalTimes(meds, logs)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val notifications: StateFlow<List<AngelNotification>> = _currentUserEmail
        .flatMapLatest { email ->
            if (email.isNullOrBlank()) repository.allNotifications
            else repository.getNotificationsForUser(email)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<SecurityAuditLog>> = repository.allAuditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentRole = MutableStateFlow(UserRole.PATIENT)
    val currentRole: StateFlow<UserRole> = _currentRole.asStateFlow()

    private val _selectedTrustMode = MutableStateFlow(TrustInteractionMode.SLIDE_AND_HOLD)
    val trustMode: StateFlow<TrustInteractionMode> = _selectedTrustMode.asStateFlow()

    private val _profile = MutableStateFlow(
        PatientProfile(
            name = "Patient",
            birthYear = 1998,
            ageTier = AgeTier.ADULT,
            inviteCode = "CT-${(1000..9999).random()}",
            linkedAngelNames = emptyList(),
            isMinorVerified = true,
            singpassHolderName = null,
            pdpaConsentSigned = true
        )
    )
    val profile: StateFlow<PatientProfile> = _profile.asStateFlow()

    private val _authState = MutableStateFlow(AuthState())
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    // Support Chatbot Conversation History
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                sender = "assistant",
                content = "Hello! I am your Haven Health Guide. Ask me anything about your medications, food interactions, side effects, or schedule tips."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    // Time simulation offset (in hours)
    private val _simulatedOffsetHours = MutableStateFlow(0)
    val simulatedOffsetHours: StateFlow<Int> = _simulatedOffsetHours.asStateFlow()

    init {
        // Initialize Firebase AppCheck with ReCAPTCHA Enterprise
        AppCheckSecurityManager.initialize(application)
        checkFirebaseCurrentUser()
    }

    fun setTrustMode(mode: TrustInteractionMode) {
        _selectedTrustMode.value = mode
    }

    fun checkFirebaseCurrentUser() {
        val user = firebaseSyncService.getCurrentUser()
        if (user != null) {
            val userEmail = user.email?.lowercase()
            _currentUserEmail.value = userEmail
            _authState.value = AuthState(
                isAuthenticated = true,
                userEmail = userEmail,
                displayName = user.displayName ?: userEmail?.substringBefore("@"),
                userId = user.uid,
                isFirestoreSyncActive = true,
                syncStatusMessage = "Cloud Firestore Persistence Active (AppCheck & KMS Encrypted)",
                appCheckActive = true,
                kmsEncryptionActive = true
            )
            // Verify if first app launch initialization is needed
            viewModelScope.launch {
                val prefs = getApplication<Application>().getSharedPreferences("haven_user_init_state", Context.MODE_PRIVATE)
                val initKey = "init_${user.uid}"
                if (!prefs.getBoolean(initKey, false)) {
                    clearAndInitializeMedicationCollection(user.uid, userEmail ?: "")
                    prefs.edit().putBoolean(initKey, true).apply()
                }
            }
        } else {
            _authState.value = AuthState(
                isAuthenticated = false,
                syncStatusMessage = "Local Database Ready (Room + Offline)",
                appCheckActive = true,
                kmsEncryptionActive = true
            )
        }
    }

    /**
     * Clears and initializes the medication collection for Firestore and Room local database
     * on first app launch for new users, ensuring the UI starts in a clean empty state.
     */
    fun clearAndInitializeMedicationCollection(userId: String?, userEmail: String) {
        viewModelScope.launch {
            if (userEmail.isNotBlank()) {
                repository.clearUserMedicationsAndLogs(userEmail)
            }
            if (!userId.isNullOrBlank()) {
                firebaseSyncService.clearAndInitializeFirestoreMedications(userId)
            }
            val prefs = getApplication<Application>().getSharedPreferences("haven_user_init_state", Context.MODE_PRIVATE)
            if (!userId.isNullOrBlank()) {
                prefs.edit().putBoolean("init_$userId", true).apply()
            }
            if (userEmail.isNotBlank()) {
                prefs.edit().putBoolean("init_$userEmail", true).apply()
            }
        }
    }

    fun initiateGoogleSignIn(activityContext: Context, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            _authState.update { it.copy(syncStatusMessage = "Connecting to Google Account...") }
            val result = firebaseSyncService.startGoogleSignInFlow(activityContext)
            result.fold(
                onSuccess = { user ->
                    val userEmail = (user.email ?: "google.user@haven.app").trim().lowercase()
                    val displayName = user.displayName ?: userEmail.substringBefore("@")
                    _currentUserEmail.value = userEmail
                    _currentRole.value = UserRole.PATIENT

                    // Register user in local Room store if not existing
                    val existing = repository.getUserByEmail(userEmail)
                    if (existing == null) {
                        repository.registerUser(
                            email = userEmail,
                            name = displayName,
                            age = 28,
                            role = UserRole.PATIENT,
                            passwordPlain = "google_auth_${user.uid.take(8)}"
                        )
                        // Trigger clear-and-initialize on first launch for this new user
                        clearAndInitializeMedicationCollection(user.uid, userEmail)
                    } else {
                        val prefs = getApplication<Application>().getSharedPreferences("haven_user_init_state", Context.MODE_PRIVATE)
                        if (!prefs.getBoolean("init_${user.uid}", false)) {
                            clearAndInitializeMedicationCollection(user.uid, userEmail)
                        }
                    }

                    _profile.value = PatientProfile(
                        id = user.uid,
                        name = displayName,
                        age = 28,
                        birthYear = 1998,
                        ageTier = AgeTier.ADULT,
                        inviteCode = "CT-${(1000..9999).random()}",
                        linkedAngelNames = emptyList(),
                        isMinorVerified = true,
                        singpassHolderName = null,
                        pdpaConsentSigned = true
                    )

                    _authState.value = AuthState(
                        isAuthenticated = true,
                        userEmail = userEmail,
                        displayName = displayName,
                        userId = user.uid,
                        photoUrl = user.photoUrl?.toString(),
                        isFirestoreSyncActive = true,
                        syncStatusMessage = "Google Account Connected: $displayName",
                        appCheckActive = true,
                        kmsEncryptionActive = true
                    )
                },
                onFailure = { error ->
                    val errorMsg = error.localizedMessage ?: "Google Sign-In failed or was cancelled."
                    Log.w("CureTrackViewModel", "Google Sign-In failed: $errorMsg")
                    _authState.value = AuthState(
                        isAuthenticated = false,
                        syncStatusMessage = errorMsg,
                        appCheckActive = true,
                        kmsEncryptionActive = true
                    )
                    onError(errorMsg)
                }
            )
        }
    }

    fun sendChatMessage(text: String) {
        if (text.isBlank() || _isChatLoading.value) return
        val userMsg = ChatMessage(sender = "user", content = text)
        _chatMessages.update { it + userMsg }
        _isChatLoading.value = true

        viewModelScope.launch {
            val activeMedNames = medications.value.map { "${it.name} (${it.dosageAmount})" }
            val activeCondition = medications.value.firstOrNull()?.illnessReason ?: "Acute Bacterial Infection"

            val response = supportChatService.sendMessage(
                history = _chatMessages.value,
                userMessage = text,
                activeMedications = activeMedNames
            )

            val assistantMsg = ChatMessage(
                sender = "assistant",
                content = response.replyText,
                isGroundingUsed = response.isGroundingUsed,
                sources = response.sources
            )
            _chatMessages.update { it + assistantMsg }
            _isChatLoading.value = false
        }
    }

    fun clearChatHistory() {
        _chatMessages.value = listOf(
            ChatMessage(
                sender = "assistant",
                content = "Chat session cleared. How can I assist you with your medications today?"
            )
        )
    }

    fun switchRole(role: UserRole) {
        _currentRole.value = role
    }

    fun setAge(age: Int) {
        val tier = AgeTier.fromAge(age)
        _profile.update {
            it.copy(
                age = age,
                ageTier = tier,
                isMinorVerified = if (tier == AgeTier.CHILDREN) it.isMinorVerified else true
            )
        }
    }

    fun setAgeTier(tier: AgeTier) {
        val defaultAge = when (tier) {
            AgeTier.CHILDREN -> 12
            AgeTier.ADULT -> 28
            AgeTier.SENIOR -> 68
        }
        _profile.update {
            it.copy(
                age = defaultAge,
                ageTier = tier,
                isMinorVerified = if (tier == AgeTier.CHILDREN) it.isMinorVerified else true
            )
        }
    }

    fun generateNewInviteCode() {
        val randomDigits = (1000..9999).random()
        _profile.update { it.copy(inviteCode = "CT-$randomDigits") }
    }

    fun linkAngelByCode(code: String) {
        if (code.isNotBlank()) {
            _profile.update {
                val updated = it.linkedAngelNames + "Angel ($code)"
                it.copy(linkedAngelNames = updated.distinct())
            }
            viewModelScope.launch {
                val auditLog = repository.recordAuditLog(
                    patientUid = _authState.value.userId ?: "patient_alex",
                    patientName = _profile.value.name,
                    actorUid = _authState.value.userId ?: "angel_linked",
                    actorEmail = _authState.value.userEmail ?: "angel@guardian.org",
                    actorName = "Guardian Angel ($code)",
                    operationType = AuditOperationType.PATIENT_LINKED,
                    targetResource = "Patient Profile (${_profile.value.name})",
                    operationDetails = "Angel successfully paired with Patient using invitation code $code."
                )
                firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
            }
        }
    }

    fun completeMinorConsent(guardianName: String, nricMasked: String) {
        _profile.update {
            it.copy(
                isMinorVerified = true,
                singpassHolderName = guardianName
            )
        }
    }

    suspend fun verifyIngestionWithAi(doseLog: DoseLog): AiVerificationResult {
        return geminiService.verifyIngestion(
            medicationName = doseLog.medicationName,
            dosageAmount = doseLog.dosageAmount,
            imageBitmap = null
        )
    }

    fun recordAiDose(doseLog: DoseLog, score: Float, summary: String) {
        viewModelScope.launch {
            repository.recordAiVerifiedDose(doseLog, score, summary)
            firebaseSyncService.syncDoseLog(doseLog.copy(status = DoseStatus.TAKEN_AI_VERIFIED))
        }
    }

    fun recordTrustSliderDose(doseLog: DoseLog) {
        viewModelScope.launch {
            repository.recordRefinedTrustDose(doseLog, _selectedTrustMode.value)
            firebaseSyncService.syncDoseLog(doseLog.copy(status = DoseStatus.TAKEN_TRUST_SLIDER))
        }
    }

    fun approveAngelDose(doseLogId: Long, note: String? = null) {
        viewModelScope.launch {
            val dose = doseLogs.value.firstOrNull { it.id == doseLogId }
            val medName = dose?.medicationName ?: "Medication"
            repository.approveDoseByAngel(doseLogId, note)
            
            // Record transparent Security Audit Log
            val auditLog = repository.recordAuditLog(
                patientUid = _authState.value.userId ?: "patient_alex",
                patientName = _profile.value.name,
                actorUid = _authState.value.userId ?: "angel_uid",
                actorEmail = _authState.value.userEmail ?: "angel@guardian.org",
                actorName = _authState.value.displayName ?: "Guardian Angel",
                operationType = AuditOperationType.DOSE_APPROVED,
                targetResource = "DoseLog #$doseLogId ($medName)",
                operationDetails = "Guardian Angel reviewed and approved AI ingestion check for $medName. Note: ${note ?: "Standard Approval"}."
            )
            firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
        }
    }

    fun rejectAngelDose(doseLogId: Long, reason: String) {
        viewModelScope.launch {
            val dose = doseLogs.value.firstOrNull { it.id == doseLogId }
            val medName = dose?.medicationName ?: "Medication"
            repository.rejectDoseByAngel(doseLogId, reason)

            // Record transparent Security Audit Log
            val auditLog = repository.recordAuditLog(
                patientUid = _authState.value.userId ?: "patient_alex",
                patientName = _profile.value.name,
                actorUid = _authState.value.userId ?: "angel_uid",
                actorEmail = _authState.value.userEmail ?: "angel@guardian.org",
                actorName = _authState.value.displayName ?: "Guardian Angel",
                operationType = AuditOperationType.DOSE_REJECTED,
                targetResource = "DoseLog #$doseLogId ($medName)",
                operationDetails = "Guardian Angel rejected dose verification for $medName. Reason: $reason."
            )
            firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
        }
    }

    fun sendAngelReminder(medicationName: String) {
        viewModelScope.launch {
            repository.sendAngelReminder(medicationName)
            val auditLog = repository.recordAuditLog(
                patientUid = _authState.value.userId ?: "patient_alex",
                patientName = _profile.value.name,
                actorUid = _authState.value.userId ?: "angel_uid",
                actorEmail = _authState.value.userEmail ?: "angel@guardian.org",
                actorName = _authState.value.displayName ?: "Guardian Angel",
                operationType = AuditOperationType.REMINDER_SENT,
                targetResource = "Medication ($medicationName)",
                operationDetails = "Dispatched priority reminder to Patient for $medicationName."
            )
            firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
        }
    }

    fun triggerMissedDoseAlert(doseLog: DoseLog) {
        viewModelScope.launch {
            repository.triggerMissedDoseAlert(doseLog)
        }
    }

    fun toggleChildAdultTheme() {
        val next = if (_uiThemeMode.value == AgeTier.CHILDREN) AgeTier.ADULT else AgeTier.CHILDREN
        setUiTheme(next)
    }

    fun setUiTheme(tier: AgeTier) {
        _uiThemeMode.value = tier
        _profile.update { it.copy(ageTier = tier) }
        val recommendedFont = com.example.ui.theme.getRecommendedFontScaleForAge(tier)
        _fontScale.value = recommendedFont
    }

    suspend fun analyzeMedicationBottle(
        bitmap: android.graphics.Bitmap?
    ): com.example.ai.MedicationBottleAnalysisResult {
        return geminiBottleAnalyzerService.analyzeMedicationBottle(bitmap)
    }

    fun linkAngelContact(angelName: String, angelEmail: String = "") {
        _profile.update { current ->
            if (!current.linkedAngelNames.contains(angelName)) {
                current.copy(linkedAngelNames = current.linkedAngelNames + angelName)
            } else current
        }
        viewModelScope.launch {
            val patientUid = _authState.value.userId ?: "patient_self"
            val auditLog = repository.recordAuditLog(
                patientUid = patientUid,
                patientName = _profile.value.name,
                actorUid = patientUid,
                actorEmail = _authState.value.userEmail ?: "patient@curetrack.org",
                actorName = _profile.value.name,
                operationType = AuditOperationType.ANGEL_ACCESS_GRANTED,
                targetResource = "Angel Helper ($angelName)",
                operationDetails = "Patient shared acute care status & live adherence with trusted contact $angelName ($angelEmail)."
            )
            firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
        }
    }

    fun addMedication(
        name: String,
        illness: String,
        dosage: String,
        instructions: String,
        timesPerDay: Int,
        totalDays: Int,
        colorHex: String,
        formType: String,
        initialSupply: Int = 30,
        remainingSupply: Int = 30,
        unitsPerDose: Int = 1,
        isRefillRequired: Boolean = false,
        refillReason: String = "Acute course (No refill needed)",
        lowSupplyThresholdUnits: Int = 6,
        pharmacyName: String = "Guardian / Watsons / Polyclinic Pharmacy",
        prescriptionPhotoUri: String? = null,
        frequency: String? = null
    ) {
        val userEmail = _currentUserEmail.value ?: _authState.value.userEmail ?: ""
        viewModelScope.launch {
            val id = repository.insertMedicationWithSchedule(
                userEmail = userEmail,
                name = name,
                illnessReason = illness,
                dosageAmount = dosage,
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
            val freqText = frequency ?: when (timesPerDay) {
                1 -> "Once daily"
                2 -> "Twice daily"
                3 -> "Three times daily (Every 8h)"
                4 -> "Four times daily (Every 6h)"
                else -> "$timesPerDay times daily"
            }
            val newMed = Medication(
                id = id,
                userEmail = userEmail,
                name = name,
                dosage = dosage,
                dosageAmount = dosage,
                frequency = freqText,
                prescriptionPhotoUri = prescriptionPhotoUri,
                illnessReason = illness,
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
            firebaseSyncService.syncMedication(newMed)

            if (_currentRole.value == UserRole.ANGEL) {
                val auditLog = repository.recordAuditLog(
                    patientUid = _authState.value.userId ?: "patient_alex",
                    patientName = _profile.value.name,
                    actorUid = _authState.value.userId ?: "angel_uid",
                    actorEmail = _authState.value.userEmail ?: "angel@guardian.org",
                    actorName = _authState.value.displayName ?: "Guardian Angel",
                    operationType = AuditOperationType.MEDICATION_ADDED,
                    targetResource = "Medication ($name)",
                    operationDetails = "Guardian Angel prescribed/created regimen $name ($dosage, $timesPerDay x/day for $totalDays days, Refill: ${if (isRefillRequired) "Required ($refillReason)" else "None"})."
                )
                firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
            }
        }
    }

    fun updateMedication(
        medicationId: Long,
        name: String,
        illness: String,
        dosage: String,
        instructions: String,
        timesPerDay: Int,
        totalDays: Int,
        colorHex: String,
        formType: String,
        initialSupply: Int = 30,
        remainingSupply: Int = 30,
        unitsPerDose: Int = 1,
        isRefillRequired: Boolean = false,
        refillReason: String = "Acute course (No refill needed)",
        lowSupplyThresholdUnits: Int = 6,
        pharmacyName: String = "Guardian / Watsons / Polyclinic Pharmacy"
    ) {
        viewModelScope.launch {
            repository.updateMedicationAndReschedule(
                medicationId = medicationId,
                name = name,
                illnessReason = illness,
                dosageAmount = dosage,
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
            val updated = Medication(
                id = medicationId,
                name = name,
                illnessReason = illness,
                dosageAmount = dosage,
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
            firebaseSyncService.syncMedication(updated)

            if (_currentRole.value == UserRole.ANGEL) {
                val auditLog = repository.recordAuditLog(
                    patientUid = _authState.value.userId ?: "patient_alex",
                    patientName = _profile.value.name,
                    actorUid = _authState.value.userId ?: "angel_uid",
                    actorEmail = _authState.value.userEmail ?: "angel@guardian.org",
                    actorName = _authState.value.displayName ?: "Guardian Angel",
                    operationType = AuditOperationType.MEDICATION_ADJUSTED,
                    targetResource = "Medication #$medicationId ($name)",
                    operationDetails = "Guardian Angel adjusted dosage schedule to $dosage ($timesPerDay x/day, $totalDays days, Supply: $remainingSupply)."
                )
                firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
            }
        }
    }

    fun restockMedication(medicationId: Long, additionalUnits: Int = 30) {
        viewModelScope.launch {
            val updatedMed = repository.restockMedication(medicationId, additionalUnits)
            if (updatedMed != null) {
                firebaseSyncService.syncMedication(updatedMed)
                voiceGuidanceManager.speak("Medication ${updatedMed.name} restocked with $additionalUnits tablets. Inventory updated.")

                val auditLog = repository.recordAuditLog(
                    patientUid = _authState.value.userId ?: "patient_alex",
                    patientName = _profile.value.name,
                    actorUid = _authState.value.userId ?: "angel_uid",
                    actorEmail = _authState.value.userEmail ?: "angel@guardian.org",
                    actorName = _authState.value.displayName ?: if (_currentRole.value == UserRole.ANGEL) "Guardian Angel" else "Patient Alex",
                    operationType = AuditOperationType.MEDICATION_RESTOCKED,
                    targetResource = "Medication #$medicationId (${updatedMed.name})",
                    operationDetails = "Restocked +$additionalUnits units from pharmacy. New inventory: ${updatedMed.remainingSupply} ${updatedMed.formType.lowercase()}s."
                )
                firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
            }
        }
    }

    fun deleteMedication(medicationId: Long) {
        viewModelScope.launch {
            val medName = medications.value.firstOrNull { it.id == medicationId }?.name ?: "Medication #$medicationId"
            repository.deleteMedication(medicationId)

            if (_currentRole.value == UserRole.ANGEL) {
                val auditLog = repository.recordAuditLog(
                    patientUid = _authState.value.userId ?: "patient_alex",
                    patientName = _profile.value.name,
                    actorUid = _authState.value.userId ?: "angel_uid",
                    actorEmail = _authState.value.userEmail ?: "angel@guardian.org",
                    actorName = _authState.value.displayName ?: "Guardian Angel",
                    operationType = AuditOperationType.MEDICATION_DELETED,
                    targetResource = "Medication #$medicationId ($medName)",
                    operationDetails = "Guardian Angel deleted acute regimen $medName."
                )
                firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
            }
        }
    }

    fun purgeAllData() {
        viewModelScope.launch {
            repository.purgeAllDataForPdpa()
            com.example.notifications.MedicationNotificationScheduler.cancelAllReminders(getApplication())
        }
    }

    fun deleteAccountAndPurgeData() {
        viewModelScope.launch {
            // 1. Record final audit event
            val auditLog = repository.recordAuditLog(
                patientUid = _authState.value.userId ?: "patient_alex",
                patientName = _profile.value.name,
                actorUid = _authState.value.userId ?: "user_self",
                actorEmail = _authState.value.userEmail ?: "user@curetrack.org",
                actorName = _profile.value.name,
                operationType = AuditOperationType.DATA_PURGE_REQUESTED,
                targetResource = "Full Patient Account",
                operationDetails = "User executed PDPA Article right-to-erasure and purged all local & cloud records."
            )
            firebaseSyncService.recordCloudSecurityAuditLog(auditLog)

            // 2. Purge local Room database tables
            repository.purgeAllDataForPdpa()
            
            // 3. Cancel all WorkManager scheduled reminders
            com.example.notifications.MedicationNotificationScheduler.cancelAllReminders(getApplication())

            // 4. Clear cloud session
            firebaseSyncService.signOut()
            _authState.value = AuthState(
                isAuthenticated = false,
                syncStatusMessage = "Account and data deleted per PDPA right-to-erasure."
            )

            // 5. Reset profile state
            _profile.value = PatientProfile(
                name = "New Patient",
                birthYear = 2000,
                ageTier = AgeTier.ADULT,
                inviteCode = "CT-${(1000..9999).random()}",
                linkedAngelNames = emptyList(),
                isMinorVerified = true,
                singpassHolderName = null,
                pdpaConsentSigned = false
            )

            // 6. Reset chat
            clearChatHistory()
        }
    }

    fun scheduleUpcomingMedicationAlerts() {
        val app = getApplication<Application>()
        val pendingDoses = doseLogs.value.filter { it.status == DoseStatus.PENDING }
        pendingDoses.forEach { dose ->
            com.example.notifications.MedicationNotificationScheduler.scheduleDoseReminder(
                context = app,
                doseLogId = dose.id,
                medicationName = dose.medicationName,
                dosageAmount = dose.dosageAmount,
                scheduledTimeMillis = dose.scheduledTimeMillis
            )
        }
    }

    fun signUpWithCredentials(
        name: String,
        email: String,
        passwordPlain: String,
        role: UserRole,
        age: Int,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.registerUser(
                email = email,
                name = name,
                age = age,
                role = role,
                passwordPlain = passwordPlain
            )
            when (result) {
                is AuthResult.Success -> {
                    val user = result.user
                    _currentUserEmail.value = user.email
                    _currentRole.value = user.role
                    clearAndInitializeMedicationCollection(null, user.email)
                    val tier = AgeTier.fromAge(user.age)
                    _profile.value = PatientProfile(
                        id = "user_${user.email.hashCode()}",
                        name = user.name,
                        age = user.age,
                        birthYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) - user.age,
                        ageTier = tier,
                        inviteCode = user.inviteCode,
                        linkedAngelNames = emptyList(),
                        isMinorVerified = tier != AgeTier.CHILDREN,
                        singpassHolderName = null,
                        pdpaConsentSigned = true
                    )
                    _authState.value = AuthState(
                        isAuthenticated = true,
                        userEmail = user.email,
                        displayName = user.name,
                        userId = "usr_${user.email.hashCode()}",
                        isFirestoreSyncActive = true,
                        syncStatusMessage = "Account active: ${user.name} (${if (user.role == UserRole.PATIENT) "Patient" else "Guardian Angel"}).",
                        appCheckActive = true,
                        kmsEncryptionActive = true
                    )
                    onSuccess()
                }
                is AuthResult.Error -> {
                    onError(result.message)
                }
            }
        }
    }

    fun signInWithCredentials(
        email: String,
        passwordPlain: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.loginUser(email, passwordPlain)
            when (result) {
                is AuthResult.Success -> {
                    val user = result.user
                    _currentUserEmail.value = user.email
                    _currentRole.value = user.role
                    val tier = AgeTier.fromAge(user.age)
                    _profile.value = PatientProfile(
                        id = "user_${user.email.hashCode()}",
                        name = user.name,
                        age = user.age,
                        birthYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) - user.age,
                        ageTier = tier,
                        inviteCode = user.inviteCode,
                        linkedAngelNames = emptyList(),
                        isMinorVerified = tier != AgeTier.CHILDREN,
                        singpassHolderName = null,
                        pdpaConsentSigned = true
                    )
                    _authState.value = AuthState(
                        isAuthenticated = true,
                        userEmail = user.email,
                        displayName = user.name,
                        userId = "usr_${user.email.hashCode()}",
                        isFirestoreSyncActive = true,
                        syncStatusMessage = "Welcome back, ${user.name}!",
                        appCheckActive = true,
                        kmsEncryptionActive = true
                    )
                    onSuccess()
                }
                is AuthResult.Error -> {
                    onError(result.message)
                }
            }
        }
    }

    fun signInAsGuestDemo(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val demoEmail = "demo.alex@haven.app"
            var demoUser = repository.getUserByEmail(demoEmail)
            if (demoUser == null) {
                repository.registerUser(
                    email = demoEmail,
                    name = "Alex Tan",
                    age = 28,
                    role = UserRole.PATIENT,
                    passwordPlain = "demo12345"
                )
                repository.seedDemoRegimenForGuest(email = demoEmail, name = "Alex Tan")
                demoUser = repository.getUserByEmail(demoEmail)
            }
            if (demoUser != null) {
                _currentUserEmail.value = demoUser.email
                _currentRole.value = demoUser.role
                _profile.value = PatientProfile(
                    id = "demo_alex",
                    name = demoUser.name,
                    age = demoUser.age,
                    birthYear = 1998,
                    ageTier = AgeTier.ADULT,
                    inviteCode = demoUser.inviteCode,
                    linkedAngelNames = listOf("Dr. Sarah Tan (Mom)", "Marcus Lim (Care Circle)"),
                    isMinorVerified = true,
                    singpassHolderName = null,
                    pdpaConsentSigned = true
                )
                _authState.value = AuthState(
                    isAuthenticated = true,
                    userEmail = demoUser.email,
                    displayName = demoUser.name,
                    userId = "demo_alex_uid",
                    isFirestoreSyncActive = true,
                    syncStatusMessage = "Demo Regimen Active (Sample Patient)",
                    appCheckActive = true,
                    kmsEncryptionActive = true
                )
                onSuccess()
            }
        }
    }

    fun authenticateUser(email: String, name: String, role: UserRole, age: Int) {
        val tier = AgeTier.fromAge(age)
        _currentUserEmail.value = email.trim().lowercase()
        _currentRole.value = role
        _profile.update {
            it.copy(
                name = name,
                age = age,
                ageTier = tier,
                isMinorVerified = if (tier == AgeTier.CHILDREN) it.isMinorVerified else true,
                pdpaConsentSigned = true
            )
        }
        _authState.value = AuthState(
            isAuthenticated = true,
            userEmail = email,
            displayName = name,
            userId = "user_${System.currentTimeMillis()}",
            isFirestoreSyncActive = true,
            syncStatusMessage = "Signed In as ${if (role == UserRole.PATIENT) "Patient" else "Guardian Angel"}. Cloud Persistence & KMS Active.",
            appCheckActive = true,
            kmsEncryptionActive = true
        )
    }

    fun signOut() {
        firebaseSyncService.signOut()
        _currentUserEmail.value = null
        _authState.value = AuthState(
            isAuthenticated = false,
            syncStatusMessage = "Signed out. Operating in Local Room Persistence mode.",
            appCheckActive = true,
            kmsEncryptionActive = true
        )
    }

    fun speakDoseGuidance(medicationName: String, dosageAmount: String, instructions: String) {
        voiceGuidanceManager.speakDoseInstruction(medicationName, dosageAmount, instructions)
    }

    fun speakVerificationConfirmed(medicationName: String) {
        voiceGuidanceManager.speakVerificationSuccess(medicationName)
    }

    fun sendCaregiverNudge(patientName: String, medicationName: String) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            com.example.notifications.MedicationNotificationScheduler.triggerInstantTestAlert(
                context = app,
                medicationName = "$medicationName (Caregiver Alert from Angel)",
                dosageAmount = "Urgent: Please take scheduled dose"
            )
            voiceGuidanceManager.speak("Guardian Angel Alert: Please take your scheduled dose of $medicationName promptly.")

            val auditLog = repository.recordAuditLog(
                patientUid = _authState.value.userId ?: "patient_alex",
                patientName = _profile.value.name,
                actorUid = _authState.value.userId ?: "angel_uid",
                actorEmail = _authState.value.userEmail ?: "angel@guardian.org",
                actorName = _authState.value.displayName ?: "Guardian Angel",
                operationType = AuditOperationType.REMINDER_SENT,
                targetResource = "Voice Nudge ($medicationName)",
                operationDetails = "Guardian Angel sent urgent voice alert and notification for $medicationName to $patientName."
            )
            firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
        }
    }

    fun triggerTestNotificationAlert(medicationName: String, dosageAmount: String) {
        val app = getApplication<Application>()
        com.example.notifications.MedicationNotificationScheduler.triggerInstantTestAlert(
            context = app,
            medicationName = medicationName,
            dosageAmount = dosageAmount
        )
    }

    override fun onCleared() {
        super.onCleared()
        voiceGuidanceManager.shutdown()
    }

    fun advanceSimulatedTime(hours: Int) {
        _simulatedOffsetHours.value += hours
    }

    fun resetSimulatedTime() {
        _simulatedOffsetHours.value = 0
    }

    fun revokeAngelAccess(angelName: String) {
        _profile.update { current ->
            val updatedList = current.linkedAngelNames.filter { it != angelName }
            current.copy(linkedAngelNames = updatedList)
        }
        viewModelScope.launch {
            val auditLog = repository.recordAuditLog(
                patientUid = _authState.value.userId ?: "patient_alex",
                patientName = _profile.value.name,
                actorUid = _authState.value.userId ?: "patient_self",
                actorEmail = _authState.value.userEmail ?: "patient@curetrack.org",
                actorName = _profile.value.name,
                operationType = AuditOperationType.ANGEL_ACCESS_REVOKED,
                targetResource = "Guardian ($angelName)",
                operationDetails = "Patient immediately revoked monitoring authorization and data visibility for Guardian Angel $angelName."
            )
            firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
        }
    }

    fun revokeAllAngelsAccess() {
        val allAngels = _profile.value.linkedAngelNames
        _profile.update { it.copy(linkedAngelNames = emptyList()) }
        viewModelScope.launch {
            val auditLog = repository.recordAuditLog(
                patientUid = _authState.value.userId ?: "patient_alex",
                patientName = _profile.value.name,
                actorUid = _authState.value.userId ?: "patient_self",
                actorEmail = _authState.value.userEmail ?: "patient@curetrack.org",
                actorName = _profile.value.name,
                operationType = AuditOperationType.ANGEL_ACCESS_REVOKED,
                targetResource = "All Linked Guardians",
                operationDetails = "Patient terminated all active Guardian Angel access authorizations (${allAngels.joinToString()})."
            )
            firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
        }
    }

    fun purgeAiIngestionMetadata() {
        viewModelScope.launch {
            repository.purgeAiMetadataOnly()
            val auditLog = repository.recordAuditLog(
                patientUid = _authState.value.userId ?: "patient_alex",
                patientName = _profile.value.name,
                actorUid = _authState.value.userId ?: "patient_self",
                actorEmail = _authState.value.userEmail ?: "patient@curetrack.org",
                actorName = _profile.value.name,
                operationType = AuditOperationType.AI_METADATA_PURGED,
                targetResource = "AI Ingestion Screening Metadata",
                operationDetails = "Patient executed PDPA data minimization: purged all historical AI summaries, video hashes, and vision prompt traces."
            )
            firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
        }
    }

    fun purgeHistoricalDoseLogs(olderThanDays: Int = 0) {
        viewModelScope.launch {
            val cutoffMillis = System.currentTimeMillis() - (olderThanDays * 24L * 3600 * 1000)
            repository.purgeHistoricalLogsOnly(cutoffMillis)
            val auditLog = repository.recordAuditLog(
                patientUid = _authState.value.userId ?: "patient_alex",
                patientName = _profile.value.name,
                actorUid = _authState.value.userId ?: "patient_self",
                actorEmail = _authState.value.userEmail ?: "patient@curetrack.org",
                actorName = _profile.value.name,
                operationType = AuditOperationType.HISTORICAL_LOGS_PURGED,
                targetResource = "Historical Dose Records",
                operationDetails = "Patient purged completed medical dose logs (older than $olderThanDays days) under PDPA Right to be Forgotten."
            )
            firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
        }
    }

    fun setFontScale(scale: Float) {
        _fontScale.value = scale.coerceIn(0.75f, 1.60f)
    }

    fun resetFontScaleToRecommended() {
        val recommended = com.example.ui.theme.getRecommendedFontScaleForAge(_profile.value.ageTier)
        _fontScale.value = recommended
    }

    fun resetFontScaleToDefault() {
        resetFontScaleToRecommended()
    }

    fun unlockApp() {
        biometricLockManager.unlockApp()
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        biometricLockManager.setBiometricEnabled(enabled)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        setBiometricLockEnabled(enabled)
    }

    fun flushBatchSyncNow() {
        viewModelScope.launch {
            val patientUid = _authState.value.userId ?: "patient_alex"
            firebaseSyncService.batchManager.flushBatchSync(patientUid)
        }
    }

    fun purgeSingleIngestionArtifact(doseLogId: Long) {
        viewModelScope.launch {
            repository.purgeSingleDoseLogAiMetadata(doseLogId)
            val auditLog = repository.recordAuditLog(
                patientUid = _authState.value.userId ?: "patient_alex",
                patientName = _profile.value.name,
                actorUid = _authState.value.userId ?: "patient_self",
                actorEmail = _authState.value.userEmail ?: "patient@curetrack.org",
                actorName = _profile.value.name,
                operationType = AuditOperationType.AI_METADATA_PURGED,
                targetResource = "Dose Log Ingestion Artifact #$doseLogId",
                operationDetails = "Patient manually erased AI vision ingestion frames & summary for dose #$doseLogId under GDPR Art. 17."
            )
            firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
        }
    }

    fun purgeSingleDoseAiData(doseLogId: Long) {
        purgeSingleIngestionArtifact(doseLogId)
    }

    fun purgeAllAiMetadata() {
        purgeAiIngestionMetadata()
    }

    fun sendQuickAlert(
        patientName: String,
        medicationName: String,
        alertType: String,
        customMessage: String
    ) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            com.example.notifications.MedicationNotificationScheduler.triggerInstantTestAlert(
                context = app,
                medicationName = "$alertType: $medicationName",
                dosageAmount = customMessage
            )
            voiceGuidanceManager.speak("Guardian Alert: $alertType. $customMessage for $medicationName.")

            val auditLog = repository.recordAuditLog(
                patientUid = _authState.value.userId ?: "patient_alex",
                patientName = patientName,
                actorUid = _authState.value.userId ?: "angel_uid",
                actorEmail = _authState.value.userEmail ?: "angel@guardian.org",
                actorName = _authState.value.displayName ?: "Guardian Angel",
                operationType = AuditOperationType.REMINDER_SENT,
                targetResource = "Quick Emergency Alert ($medicationName)",
                operationDetails = "Angel sent Instant Quick Alert: '$alertType' - $customMessage"
            )
            firebaseSyncService.recordCloudSecurityAuditLog(auditLog)
            flushBatchSyncNow()
        }
    }

    fun applySmartReminderRecommendation(recommendation: com.example.ai.SmartReminderRecommendation) {
        viewModelScope.launch {
            val med = medications.value.firstOrNull { it.id == recommendation.medicationId } ?: return@launch
            updateMedication(
                medicationId = med.id,
                name = med.name,
                illness = med.illnessReason,
                dosage = med.dosageAmount,
                instructions = "${med.instructions} [Smart Optimal: ${recommendation.suggestedTime}]",
                timesPerDay = med.timesPerDay,
                totalDays = med.totalDays,
                colorHex = med.colorHex,
                formType = med.formType,
                initialSupply = med.initialSupply,
                remainingSupply = med.remainingSupply,
                unitsPerDose = med.unitsPerDose,
                isRefillRequired = med.isRefillRequired,
                refillReason = med.refillReason,
                lowSupplyThresholdUnits = med.lowSupplyThresholdUnits,
                pharmacyName = med.pharmacyName
            )
            voiceGuidanceManager.speak("Smart reminder schedule updated for ${med.name} to ${recommendation.suggestedTime}.")
        }
    }

    fun generateAdherenceReport(range: AdherenceReportRange): AdherenceReport {
        return repository.computeAdherenceReport(
            logs = doseLogs.value,
            meds = medications.value,
            range = range
        )
    }
}
