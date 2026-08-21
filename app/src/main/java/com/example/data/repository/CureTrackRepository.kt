package com.example.data.repository

import com.example.data.db.AngelNotificationDao
import com.example.data.db.DoseLogDao
import com.example.data.db.MedicationDao
import com.example.data.db.SecurityAuditLogDao
import com.example.data.db.UserAccountDao
import com.example.data.models.*
import com.example.security.FieldLevelKmsEncryptionManager
import com.example.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

sealed class AuthResult {
    data class Success(val user: UserAccount) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class CureTrackRepository(
    private val userAccountDao: UserAccountDao,
    private val medicationDao: MedicationDao,
    private val doseLogDao: DoseLogDao,
    private val notificationDao: AngelNotificationDao,
    private val securityAuditLogDao: SecurityAuditLogDao
) {
    val allMedications: Flow<List<Medication>> = medicationDao.getAllMedications()
    val allDoseLogs: Flow<List<DoseLog>> = doseLogDao.getAllDoseLogs()
    val allNotifications: Flow<List<AngelNotification>> = notificationDao.getAllNotifications()
    val allAuditLogs: Flow<List<SecurityAuditLog>> = securityAuditLogDao.getAllAuditLogs()

    fun getMedicationsForUser(userEmail: String): Flow<List<Medication>> =
        medicationDao.getMedicationsForUser(userEmail.trim().lowercase())

    fun getDoseLogsForUser(userEmail: String): Flow<List<DoseLog>> =
        doseLogDao.getDoseLogsForUser(userEmail.trim().lowercase())

    fun getNotificationsForUser(userEmail: String): Flow<List<AngelNotification>> =
        notificationDao.getNotificationsForUser(userEmail.trim().lowercase())

    suspend fun getUserByEmail(email: String): UserAccount? =
        userAccountDao.getUserByEmail(email.trim().lowercase())

    suspend fun registerUser(
        email: String,
        name: String,
        age: Int,
        role: UserRole,
        passwordPlain: String
    ): AuthResult {
        val normalizedEmail = email.trim().lowercase()
        if (normalizedEmail.isBlank() || !normalizedEmail.contains("@") || !normalizedEmail.contains(".")) {
            return AuthResult.Error("Please enter a valid email address.")
        }
        if (name.trim().isBlank()) {
            return AuthResult.Error("Please enter your name.")
        }
        if (passwordPlain.length < 6) {
            return AuthResult.Error("Password must be at least 6 characters long.")
        }

        val existing = userAccountDao.getUserByEmail(normalizedEmail)
        if (existing != null) {
            return AuthResult.Error("An account with $normalizedEmail already exists. Please sign in.")
        }

        val salt = PasswordHasher.generateSalt()
        val passwordHash = PasswordHasher.hashPassword(passwordPlain, salt)
        val user = UserAccount(
            email = normalizedEmail,
            name = name.trim(),
            age = age,
            role = role,
            passwordHash = passwordHash,
            salt = salt,
            inviteCode = "CT-${(1000..9999).random()}",
            createdAtMillis = System.currentTimeMillis()
        )
        userAccountDao.insertUser(user)
        return AuthResult.Success(user)
    }

    suspend fun loginUser(
        email: String,
        passwordPlain: String
    ): AuthResult {
        val normalizedEmail = email.trim().lowercase()
        if (normalizedEmail.isBlank()) {
            return AuthResult.Error("Please enter your email address.")
        }
        if (passwordPlain.isBlank()) {
            return AuthResult.Error("Please enter your password.")
        }

        val user = userAccountDao.getUserByEmail(normalizedEmail)
            ?: return AuthResult.Error("No account found for $normalizedEmail. Please create an account.")

        val isPasswordValid = PasswordHasher.verifyPassword(
            password = passwordPlain,
            salt = user.salt,
            expectedHash = user.passwordHash
        )

        return if (isPasswordValid) {
            AuthResult.Success(user)
        } else {
            AuthResult.Error("Incorrect password. Please try again.")
        }
    }

    suspend fun insertMedicationWithSchedule(
        userEmail: String = "",
        name: String,
        illnessReason: String,
        dosageAmount: String,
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
    ): Long {
        val normalizedEmail = userEmail.trim().lowercase()
        val freqText = frequency ?: when (timesPerDay) {
            1 -> "Once daily"
            2 -> "Twice daily"
            3 -> "Three times daily (Every 8h)"
            4 -> "Four times daily (Every 6h)"
            else -> "$timesPerDay times daily"
        }
        val med = Medication(
            userEmail = normalizedEmail,
            name = name,
            dosage = dosageAmount,
            dosageAmount = dosageAmount,
            frequency = freqText,
            prescriptionPhotoUri = prescriptionPhotoUri,
            illnessReason = illnessReason,
            instructions = instructions,
            timesPerDay = timesPerDay,
            totalDays = totalDays,
            currentDay = 1,
            startDateMillis = System.currentTimeMillis(),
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
        val medId = medicationDao.insertMedication(med)

        val doseLogs = mutableListOf<DoseLog>()
        val intervalHours = when (timesPerDay) {
            1 -> listOf(9)
            2 -> listOf(9, 21)
            3 -> listOf(8, 14, 20)
            4 -> listOf(8, 12, 16, 20)
            else -> listOf(9, 21)
        }

        for (day in 0 until totalDays) {
            for (hour in intervalHours) {
                val cal = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, day)
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                doseLogs.add(
                    DoseLog(
                        userEmail = normalizedEmail,
                        medicationId = medId,
                        medicationName = name,
                        dosageAmount = dosageAmount,
                        scheduledTimeMillis = cal.timeInMillis,
                        status = DoseStatus.PENDING
                    )
                )
            }
        }

        doseLogDao.insertAll(doseLogs)
        return medId
    }

    suspend fun updateMedicationAndReschedule(
        medicationId: Long,
        name: String,
        illnessReason: String,
        dosageAmount: String,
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
        val existing = medicationDao.getMedicationById(medicationId) ?: return
        val updated = existing.copy(
            name = name,
            illnessReason = illnessReason,
            dosageAmount = dosageAmount,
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
        medicationDao.updateMedication(updated)
    }

    suspend fun restockMedication(medicationId: Long, additionalUnits: Int): Medication? {
        val existing = medicationDao.getMedicationById(medicationId) ?: return null
        val updated = existing.copy(
            remainingSupply = existing.remainingSupply + additionalUnits,
            initialSupply = (existing.initialSupply + additionalUnits).coerceAtLeast(existing.remainingSupply + additionalUnits)
        )
        medicationDao.updateMedication(updated)
        return updated
    }

    private suspend fun handleSupplyDecrement(medicationId: Long) {
        val med = medicationDao.getMedicationById(medicationId) ?: return
        val newRemaining = (med.remainingSupply - med.unitsPerDose).coerceAtLeast(0)
        val updatedMed = med.copy(remainingSupply = newRemaining)
        medicationDao.updateMedication(updatedMed)

        // Only trigger 'Low Supply' pharmacy refill notification if refill is actually required
        // (i.e. chronic disease like diabetes, or doctor specifically prescribed recurring refills).
        // For normal acute conditions like throat infections, refills are not needed and this is suppressed.
        if (updatedMed.isRefillRequired && newRemaining <= updatedMed.lowSupplyThresholdUnits) {
            val daysLeft = updatedMed.remainingDaysOfSupply
            val unitLabel = if (updatedMed.formType == "TABLET") "tablets" else if (updatedMed.formType == "CAPSULE") "capsules" else "units"
            notificationDao.insertNotification(
                AngelNotification(
                    userEmail = updatedMed.userEmail,
                    notificationType = "LOW_SUPPLY_PHARMACY_CHECK",
                    title = "⚠️ Low Supply: ${updatedMed.name}",
                    message = "Only $newRemaining $unitLabel remaining (~$daysLeft days). Condition (${updatedMed.illnessReason}) requires continuous maintenance. Suggested: Pharmacy refill at ${updatedMed.pharmacyName}.",
                    patientName = "Patient",
                    medicationName = updatedMed.name,
                    isUrgent = true
                )
            )
        }
    }

    suspend fun deleteMedication(medicationId: Long) {
        medicationDao.deleteById(medicationId)
        doseLogDao.deleteDoseLogsForMedication(medicationId)
    }

    suspend fun recordAiVerifiedDose(
        doseLog: DoseLog,
        confidenceScore: Float,
        aiSummary: String
    ) {
        val updatedLog = doseLog.copy(
            takenTimeMillis = System.currentTimeMillis(),
            status = DoseStatus.TAKEN_AI_VERIFIED,
            verificationMethod = VerificationMethod.AI_CAMERA,
            aiConfidenceScore = confidenceScore,
            aiSummary = aiSummary,
            isAngelApproved = false,
            isHonorSystemTrustSlider = false
        )
        doseLogDao.updateDoseLog(updatedLog)

        handleSupplyDecrement(doseLog.medicationId)

        notificationDao.insertNotification(
            AngelNotification(
                userEmail = doseLog.userEmail,
                notificationType = "AI_PENDING_APPROVAL",
                title = "AI Ingestion Screening Complete",
                message = "${doseLog.medicationName} verified by Gemini AI ($confidenceScore score). Ready for guardian review.",
                patientName = "Patient",
                doseLogId = doseLog.id,
                medicationName = doseLog.medicationName,
                isUrgent = false
            )
        )
    }

    suspend fun recordRefinedTrustDose(doseLog: DoseLog, mode: TrustInteractionMode) {
        val method = when (mode) {
            TrustInteractionMode.TAP_AND_HOLD -> VerificationMethod.TRUST_TAP_HOLD
            TrustInteractionMode.DUAL_STEP_CONFIRM -> VerificationMethod.TRUST_DUAL_STEP
            TrustInteractionMode.SLIDE_AND_HOLD -> VerificationMethod.TRUST_SLIDER_HOLD
        }
        val summaryNote = when (mode) {
            TrustInteractionMode.TAP_AND_HOLD -> "Confirmed via 3s Haptic Tap & Hold (Off-Camera)"
            TrustInteractionMode.DUAL_STEP_CONFIRM -> "Confirmed via Two-Factor Tap & Swipe Gesture"
            TrustInteractionMode.SLIDE_AND_HOLD -> "Confirmed via 3s Slide & Hold (Off-Camera)"
        }

        val updatedLog = doseLog.copy(
            takenTimeMillis = System.currentTimeMillis(),
            status = DoseStatus.TAKEN_TRUST_SLIDER,
            verificationMethod = method,
            aiConfidenceScore = null,
            aiSummary = summaryNote,
            isAngelApproved = true,
            isHonorSystemTrustSlider = true
        )
        doseLogDao.updateDoseLog(updatedLog)

        handleSupplyDecrement(doseLog.medicationId)

        notificationDao.insertNotification(
            AngelNotification(
                userEmail = doseLog.userEmail,
                notificationType = "TRUST_SLIDER_LOGGED",
                title = "Honor-System Dose Logged",
                message = "Dose logged for ${doseLog.medicationName} using ${mode.label}.",
                patientName = "Patient",
                doseLogId = doseLog.id,
                medicationName = doseLog.medicationName,
                isUrgent = false
            )
        )
    }

    suspend fun recordAuditLog(
        patientUid: String,
        patientName: String,
        actorUid: String,
        actorEmail: String,
        actorName: String,
        operationType: AuditOperationType,
        targetResource: String,
        operationDetails: String
    ): SecurityAuditLog {
        val log = SecurityAuditLog(
            patientUid = patientUid,
            patientName = patientName,
            actorUid = actorUid,
            actorEmail = actorEmail,
            actorName = actorName,
            actorRole = "GUARDIAN_ANGEL",
            operationType = operationType,
            targetResource = targetResource,
            operationDetails = operationDetails,
            ipOrDeviceIdHash = FieldLevelKmsEncryptionManager.hashIdentifier("$actorEmail-$patientUid-${System.currentTimeMillis()}"),
            timestampMillis = System.currentTimeMillis(),
            isKmsEncrypted = true,
            appCheckVerified = true
        )
        securityAuditLogDao.insertAuditLog(log)
        return log
    }

    suspend fun approveDoseByAngel(doseLogId: Long, notes: String? = null) {
        val log = doseLogDao.getDoseLogById(doseLogId) ?: return
        val updated = log.copy(
            isAngelApproved = true,
            angelNotes = notes ?: "Approved by Guardian Angel"
        )
        doseLogDao.updateDoseLog(updated)
    }

    suspend fun rejectDoseByAngel(doseLogId: Long, reason: String) {
        val log = doseLogDao.getDoseLogById(doseLogId) ?: return
        val updated = log.copy(
            status = DoseStatus.REJECTED_BY_ANGEL,
            isAngelApproved = false,
            angelNotes = "Guardian request: $reason"
        )
        doseLogDao.updateDoseLog(updated)
    }

    suspend fun sendAngelReminder(medicationName: String, userEmail: String = "") {
        notificationDao.insertNotification(
            AngelNotification(
                userEmail = userEmail.trim().lowercase(),
                notificationType = "ANGEL_NUDGE",
                title = "Reminder from Care Circle",
                message = "Your care circle sent a reminder to take your scheduled dose of $medicationName.",
                patientName = "Patient",
                medicationName = medicationName,
                isUrgent = false
            )
        )
    }

    suspend fun triggerMissedDoseAlert(doseLog: DoseLog) {
        notificationDao.insertNotification(
            AngelNotification(
                userEmail = doseLog.userEmail,
                notificationType = "DOSE_MISSED_URGENT",
                title = "URGENT: Missed Medication Window",
                message = "Missed scheduled dose of ${doseLog.medicationName}.",
                patientName = "Patient",
                doseLogId = doseLog.id,
                medicationName = doseLog.medicationName,
                isUrgent = true
            )
        )
    }

    fun computeAdherenceReport(
        logs: List<DoseLog>,
        meds: List<Medication>,
        range: AdherenceReportRange
    ): AdherenceReport {
        val now = System.currentTimeMillis()
        val rangeCutoff = when (range) {
            AdherenceReportRange.WEEKLY -> now - (7L * 24 * 3600 * 1000)
            AdherenceReportRange.MONTHLY -> now - (30L * 24 * 3600 * 1000)
            AdherenceReportRange.FULL_COURSE -> 0L
        }

        val filteredLogs = if (rangeCutoff == 0L) logs else logs.filter { it.scheduledTimeMillis >= rangeCutoff }

        val totalScheduled = filteredLogs.size
        val aiVerified = filteredLogs.count { it.status == DoseStatus.TAKEN_AI_VERIFIED }
        val trustSlider = filteredLogs.count { it.status == DoseStatus.TAKEN_TRUST_SLIDER }
        val taken = aiVerified + trustSlider
        val missed = filteredLogs.count { it.status == DoseStatus.MISSED }
        val pending = filteredLogs.count { it.status == DoseStatus.PENDING || it.status == DoseStatus.WINDOW_OPEN }

        val percentage = if (totalScheduled > 0) {
            val validDenominator = (taken + missed).coerceAtLeast(1)
            ((taken.toFloat() / validDenominator.toFloat()) * 100).toInt().coerceIn(0, 100)
        } else 100

        val dateRangeText = when (range) {
            AdherenceReportRange.WEEKLY -> "Past 7-Day Performance"
            AdherenceReportRange.MONTHLY -> "Past 30-Day Performance"
            AdherenceReportRange.FULL_COURSE -> "Full Acute Treatment Period"
        }

        val clinicalNote = when {
            percentage >= 90 -> "Outstanding acute adherence (>90%). High antibiotic eradication efficacy with minimal risk of resistance."
            percentage >= 75 -> "Satisfactory adherence (${percentage}%). Ensure all evening doses are completed on schedule."
            else -> "Suboptimal adherence (${percentage}%). Increased risk of acute infection relapse. Guardian intervention recommended."
        }

        return AdherenceReport(
            title = "${range.label} Adherence Summary",
            dateRangeText = dateRangeText,
            totalScheduledDoses = totalScheduled,
            totalTakenDoses = taken,
            aiVerifiedCount = aiVerified,
            trustSliderCount = trustSlider,
            missedCount = missed,
            pendingCount = pending,
            adherencePercentage = percentage,
            clinicalSummary = clinicalNote,
            activeMedications = meds.map { "${it.name} (${it.dosageAmount})" }
        )
    }

    suspend fun purgeAiMetadataOnly() {
        doseLogDao.purgeAiIngestedMetadata()
    }

    suspend fun purgeSingleDoseLogAiMetadata(logId: Long) {
        doseLogDao.purgeSingleDoseLogAiMetadata(logId)
    }

    suspend fun purgeHistoricalLogsOnly(cutoffMillis: Long) {
        doseLogDao.deleteHistoricalCompletedLogs(cutoffMillis)
    }

    suspend fun clearUserMedicationsAndLogs(email: String) {
        val normalized = email.trim().lowercase()
        medicationDao.deleteMedicationsForUser(normalized)
        doseLogDao.deleteDoseLogsForUser(normalized)
        notificationDao.deleteNotificationsForUser(normalized)
    }

    suspend fun purgeAllDataForPdpa() {
        doseLogDao.clearAllDoseLogs()
        medicationDao.clearAllMedications()
        notificationDao.clearAllNotifications()
        securityAuditLogDao.purgeAllLogs()
    }

    suspend fun seedDemoRegimenForGuest(email: String = "guest.demo@haven.app", name: String = "Alex Tan") {
        val normalizedEmail = email.trim().lowercase()
        insertMedicationWithSchedule(
            userEmail = normalizedEmail,
            name = "Augmentin 625mg",
            illnessReason = "Acute Bacterial Pharyngitis (Throat Infection)",
            dosageAmount = "1 tablet (625mg)",
            instructions = "Take with food and full glass of water. Complete full 7 days to eliminate infection.",
            timesPerDay = 2,
            totalDays = 7,
            colorHex = "#6750A4",
            formType = "TABLET",
            initialSupply = 14,
            remainingSupply = 12,
            unitsPerDose = 1,
            isRefillRequired = false,
            refillReason = "Acute bacterial throat infection (Self-limiting, no refill needed)",
            lowSupplyThresholdUnits = 4,
            pharmacyName = "Polyclinic Pharmacy"
        )

        insertMedicationWithSchedule(
            userEmail = normalizedEmail,
            name = "Metformin 500mg",
            illnessReason = "Type 2 Diabetes (Chronic Maintenance)",
            dosageAmount = "1 tablet (500mg)",
            instructions = "Take with meals to regulate glycemic index.",
            timesPerDay = 2,
            totalDays = 30,
            colorHex = "#028090",
            formType = "TABLET",
            initialSupply = 60,
            remainingSupply = 5,
            unitsPerDose = 1,
            isRefillRequired = true,
            refillReason = "Chronic condition: Type 2 Diabetes (Continuous refill required)",
            lowSupplyThresholdUnits = 6,
            pharmacyName = "Guardian Pharmacy (Jurong Point)"
        )

        notificationDao.insertNotification(
            AngelNotification(
                userEmail = normalizedEmail,
                notificationType = "LOW_SUPPLY_PHARMACY_CHECK",
                title = "⚠️ Low Supply: Metformin 500mg",
                message = "$name has only 5 tablets remaining (~2 days). Suggested: Pharmacy check at Guardian Pharmacy to request refill.",
                patientName = name,
                medicationName = "Metformin 500mg",
                isUrgent = true
            )
        )
    }
}
