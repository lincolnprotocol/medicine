package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole {
    PATIENT,
    ANGEL
}

enum class AgeTier(val label: String, val ageBracketText: String, val description: String) {
    CHILDREN(
        label = "Children (0-17)",
        ageBracketText = "0 to 17 years old",
        description = "Gamified interface with stars & guardian verification"
    ),
    ADULT(
        label = "Adults (18-59)",
        ageBracketText = "18 to 59 years old",
        description = "Full acute adherence calendar & clinical precision stats"
    ),
    SENIOR(
        label = "Seniors (60+)",
        ageBracketText = "60 years and above",
        description = "High-contrast palette, large fonts & enlarged touch targets"
    );

    companion object {
        val JUNIOR: AgeTier = CHILDREN

        fun fromAge(age: Int): AgeTier {
            return when {
                age in 0..17 -> CHILDREN
                age in 18..59 -> ADULT
                else -> SENIOR
            }
        }
    }
}

enum class DoseStatus {
    PENDING,
    WINDOW_OPEN,
    TAKEN_AI_VERIFIED,
    TAKEN_TRUST_SLIDER,
    MISSED,
    REJECTED_BY_ANGEL
}

enum class VerificationMethod {
    AI_CAMERA,
    TRUST_SLIDER_HOLD,
    TRUST_TAP_HOLD,
    TRUST_DUAL_STEP,
    MANUAL
}

enum class TrustInteractionMode(val label: String, val description: String) {
    SLIDE_AND_HOLD("Slide & Hold (3s)", "Drag thumb to right limit, hold 3s to lock in"),
    TAP_AND_HOLD("Haptic Tap & Hold", "Press and hold center capsule for 3s countdown"),
    DUAL_STEP_CONFIRM("Two-Factor Gesture", "Tap to prime, then swipe to confirm instant dose")
}

enum class AdherenceReportRange(val label: String) {
    WEEKLY("Last 7 Days (Weekly)"),
    MONTHLY("Last 30 Days (Monthly)"),
    FULL_COURSE("Complete Acute Regimen")
}

data class AdherenceReport(
    val title: String,
    val dateRangeText: String,
    val totalScheduledDoses: Int,
    val totalTakenDoses: Int,
    val aiVerifiedCount: Int,
    val trustSliderCount: Int,
    val missedCount: Int,
    val pendingCount: Int,
    val adherencePercentage: Int,
    val clinicalSummary: String,
    val activeMedications: List<String>,
    val generatedAtMillis: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: String, // "user", "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isGroundingUsed: Boolean = false,
    val sources: List<String> = emptyList(),
    val isError: Boolean = false
)

@Entity(tableName = "medications")
data class Medication(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userEmail: String = "",
    val name: String,
    val dosage: String = "",
    val dosageAmount: String = dosage,  // e.g. "1 tablet (625mg)", "2 capsules (500mg)"
    val frequency: String = "Twice daily", // e.g. "Once daily", "Twice daily", "Every 8 hours"
    val prescriptionPhotoUri: String? = null, // URI of prescription or medication bottle image
    val illnessReason: String = "Medical Condition", // e.g. "Acute Strep Pharyngitis", "Type 2 Diabetes"
    val instructions: String = "Take as prescribed",  // e.g. "Take with food and large glass of water"
    val timesPerDay: Int = 2,      // e.g. 2, 3
    val totalDays: Int = 7,        // Acute course length (e.g. 7 days) or supply period
    val currentDay: Int = 1,
    val startDateMillis: Long = System.currentTimeMillis(),
    val isAcuteCompleted: Boolean = false,
    val colorHex: String = "#00A896",
    val formType: String = "TABLET", // TABLET, CAPSULE, LIQUID, DROPS, INHALER
    val initialSupply: Int = 30, // Total tablets/capsules/units dispensed initially
    val remainingSupply: Int = 30, // Current remaining tablet/unit count
    val unitsPerDose: Int = 1, // Units consumed per dose
    val isRefillRequired: Boolean = false, // True for chronic diseases (Diabetes/Hypertension) or doctor-ordered refill
    val refillReason: String = "Acute course (No refill required)", // Reason / disease context
    val lowSupplyThresholdUnits: Int = 6, // Low supply trigger threshold
    val pharmacyName: String = "Guardian / Watsons / Polyclinic Pharmacy"
) {
    val effectiveDosage: String
        get() = dosage.ifBlank { dosageAmount }

    val unitsConsumedPerDay: Int
        get() = (timesPerDay * unitsPerDose).coerceAtLeast(1)

    val remainingDaysOfSupply: Int
        get() = (remainingSupply / unitsConsumedPerDay).coerceAtLeast(0)

    val isLowSupply: Boolean
        get() = isRefillRequired && remainingSupply <= lowSupplyThresholdUnits
}

@Entity(tableName = "dose_logs")
data class DoseLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userEmail: String = "",
    val medicationId: Long,
    val medicationName: String,
    val dosageAmount: String,
    val scheduledTimeMillis: Long,
    val takenTimeMillis: Long? = null,
    val status: DoseStatus = DoseStatus.PENDING,
    val verificationMethod: VerificationMethod? = null,
    val aiConfidenceScore: Float? = null, // e.g. 0.96
    val aiSummary: String? = null,
    val isAngelApproved: Boolean = false,
    val angelNotes: String? = null,
    val capturedImageResId: Int? = null,
    val isHonorSystemTrustSlider: Boolean = false
)

@Entity(tableName = "angel_notifications")
data class AngelNotification(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userEmail: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val notificationType: String, // "DOSE_WINDOW_OPEN", "DOSE_MISSED_URGENT", "AI_PENDING_APPROVAL", "TRUST_SLIDER_LOGGED", "COURSE_CURED"
    val title: String,
    val message: String,
    val patientName: String,
    val doseLogId: Long? = null,
    val medicationName: String? = null,
    val isRead: Boolean = false,
    val isUrgent: Boolean = false
)

data class PatientProfile(
    val id: String = "pat-01",
    val name: String = "Alex Tan",
    val age: Int = 28,
    val birthYear: Int = 1998,
    val ageTier: AgeTier = AgeTier.ADULT,
    val inviteCode: String = "CT-8821",
    val linkedAngelNames: List<String> = listOf("Dr. Sarah (Mom)", "Marcus (Friend)"),
    val isMinorVerified: Boolean = false,
    val singpassHolderName: String? = null,
    val pdpaConsentSigned: Boolean = true
)
