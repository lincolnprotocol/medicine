package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AuditOperationType {
    DOSE_APPROVED,
    DOSE_REJECTED,
    MEDICATION_ADDED,
    MEDICATION_ADJUSTED,
    MEDICATION_DELETED,
    REMINDER_SENT,
    PATIENT_LINKED,
    ANGEL_ACCESS_GRANTED,
    ANGEL_ACCESS_REVOKED,
    AI_METADATA_PURGED,
    HISTORICAL_LOGS_PURGED,
    MEDICATION_RESTOCKED,
    DATA_PURGE_REQUESTED
}

@Entity(tableName = "security_audit_logs")
data class SecurityAuditLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val patientUid: String,
    val patientName: String,
    val actorUid: String,
    val actorEmail: String,
    val actorName: String,
    val actorRole: String = "GUARDIAN_ANGEL",
    val operationType: AuditOperationType,
    val targetResource: String,
    val operationDetails: String,
    val ipOrDeviceIdHash: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isKmsEncrypted: Boolean = true,
    val appCheckVerified: Boolean = true
)
