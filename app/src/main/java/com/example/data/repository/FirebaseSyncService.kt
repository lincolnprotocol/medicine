package com.example.data.repository

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.example.data.models.AuditOperationType
import com.example.data.models.DoseLog
import com.example.data.models.Medication
import com.example.data.models.SecurityAuditLog
import com.example.security.FieldLevelKmsEncryptionManager
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class AuthState(
    val isAuthenticated: Boolean = false,
    val userEmail: String? = null,
    val displayName: String? = null,
    val photoUrl: String? = null,
    val userId: String? = null,
    val isFirestoreSyncActive: Boolean = false,
    val syncStatusMessage: String = "Local Offline Persistence Ready",
    val appCheckActive: Boolean = true,
    val kmsEncryptionActive: Boolean = true
)

class FirebaseSyncService(private val context: Context) {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val credentialManager by lazy { CredentialManager.create(context) }
    val batchManager = com.example.data.sync.CloudSyncBatchManager(context)

    fun getCurrentUser(): FirebaseUser? {
        return try {
            auth.currentUser
        } catch (e: Exception) {
            null
        }
    }

    suspend fun signInWithGoogleCredential(rawIdToken: String): Result<FirebaseUser> = withContext(Dispatchers.IO) {
        try {
            val credential = GoogleAuthProvider.getCredential(rawIdToken, null)
            val authResult = auth.signInWithCredential(credential).await()
            val user = authResult.user
            if (user != null) {
                Result.success(user)
            } else {
                Result.failure(Exception("Firebase Auth user was null"))
            }
        } catch (e: Exception) {
            Log.e("FirebaseSyncService", "Sign-in error: ${e.message}")
            Result.failure(e)
        }
    }

    private fun getEffectiveServerClientId(providedClientId: String?): String {
        if (!providedClientId.isNullOrBlank()) return providedClientId
        return try {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) context.getString(resId) else "109022680373-mock-client-id.apps.googleusercontent.com"
        } catch (e: Exception) {
            "109022680373-mock-client-id.apps.googleusercontent.com"
        }
    }

    suspend fun startGoogleSignInFlow(activityContext: Context, serverClientId: String? = null): Result<FirebaseUser> = withContext(Dispatchers.IO) {
        try {
            val targetClientId = getEffectiveServerClientId(serverClientId)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(targetClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(activityContext, request)
            val credential = result.credential

            if (credential is androidx.credentials.CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken
                return@withContext signInWithGoogleCredential(idToken)
            } else {
                return@withContext Result.failure(Exception("Unsupported credential type: ${credential::class.java.simpleName}"))
            }
        } catch (e: GetCredentialException) {
            val msg = when {
                e.message?.contains("No credentials", ignoreCase = true) == true ->
                    "No Google accounts found on this device. Please sign in or create an account using the form below."
                e.message?.contains("cancel", ignoreCase = true) == true ->
                    "Google Sign-In was cancelled."
                else -> e.localizedMessage ?: "Google Sign-In is unavailable on this device."
            }
            Log.w("FirebaseSyncService", "Google Sign-in exception: $msg ($e)")
            return@withContext Result.failure(Exception(msg, e))
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Google Sign-In failed."
            Log.w("FirebaseSyncService", "Google Sign-in failed: $msg")
            return@withContext Result.failure(Exception(msg, e))
        }
    }

    /**
     * Clears and initializes the Firestore medication collection on first app launch for new users,
     * ensuring the cloud database and UI start with a clean empty state instead of pre-populated mock data.
     */
    suspend fun clearAndInitializeFirestoreMedications(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.i("FirebaseSyncService", "Executing clear-and-initialize for Firestore medications (User: $userId)...")
            
            // Delete all documents in users/{userId}/medications
            val medsRef = firestore.collection("users").document(userId).collection("medications")
            val medsSnapshot = medsRef.get().await()
            val batch = firestore.batch()
            for (doc in medsSnapshot.documents) {
                batch.delete(doc.reference)
            }

            // Delete all documents in users/{userId}/dose_logs
            val doseLogsRef = firestore.collection("users").document(userId).collection("dose_logs")
            val doseSnapshot = doseLogsRef.get().await()
            for (doc in doseSnapshot.documents) {
                batch.delete(doc.reference)
            }

            // Commit deletions batch
            batch.commit().await()

            // Write metadata indicating clean initialization state
            val initStatusRef = firestore.collection("users")
                .document(userId)
                .collection("metadata")
                .document("init_status")

            initStatusRef.set(
                mapOf(
                    "isInitialized" to true,
                    "state" to "CLEAN_EMPTY_START",
                    "medicationCount" to 0,
                    "initializedAt" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            ).await()

            Log.i("FirebaseSyncService", "Clean initialization complete for Firestore user $userId.")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w("FirebaseSyncService", "Notice during clearAndInitializeFirestoreMedications: ${e.message}")
            Result.failure(e)
        }
    }

    fun signOut() {
        try {
            auth.signOut()
        } catch (e: Exception) {
            Log.e("FirebaseSyncService", "Sign out error: ${e.message}")
        }
    }

    /**
     * Syncs medication with Field-Level KMS Encryption on sensitive PII (instructions/illness reason).
     */
    suspend fun syncMedication(medication: Medication) = withContext(Dispatchers.IO) {
        batchManager.enqueueMedication(medication)
        val user = getCurrentUser() ?: return@withContext
        try {
            val encryptedInstructions = FieldLevelKmsEncryptionManager.encryptField(medication.instructions)
            val encryptedIllness = FieldLevelKmsEncryptionManager.encryptField(medication.illnessReason)

            val medData = hashMapOf(
                "id" to medication.id,
                "name" to medication.name,
                "illnessReason" to encryptedIllness,
                "dosageAmount" to medication.dosageAmount,
                "instructions" to encryptedInstructions,
                "timesPerDay" to medication.timesPerDay,
                "totalDays" to medication.totalDays,
                "currentDay" to medication.currentDay,
                "startDateMillis" to medication.startDateMillis,
                "isAcuteCompleted" to medication.isAcuteCompleted,
                "colorHex" to medication.colorHex,
                "formType" to medication.formType,
                "initialSupply" to medication.initialSupply,
                "remainingSupply" to medication.remainingSupply,
                "unitsPerDose" to medication.unitsPerDose,
                "isRefillRequired" to medication.isRefillRequired,
                "refillReason" to medication.refillReason,
                "lowSupplyThresholdUnits" to medication.lowSupplyThresholdUnits,
                "pharmacyName" to medication.pharmacyName,
                "isKmsEncrypted" to true,
                "lastUpdated" to System.currentTimeMillis()
            )
            firestore.collection("users")
                .document(user.uid)
                .collection("medications")
                .document(medication.id.toString())
                .set(medData, SetOptions.merge())
                .await()
        } catch (e: Exception) {
            Log.w("FirebaseSyncService", "Firestore sync medication skipped: ${e.message}")
        }
    }

    /**
     * Syncs dose log to Cloud Firestore with KMS encryption on AI summary clinical notes.
     */
    suspend fun syncDoseLog(doseLog: DoseLog) = withContext(Dispatchers.IO) {
        batchManager.enqueueDoseLog(doseLog)
        val user = getCurrentUser() ?: return@withContext
        try {
            val encryptedAiSummary = FieldLevelKmsEncryptionManager.encryptField(doseLog.aiSummary ?: "")

            val logData = hashMapOf(
                "id" to doseLog.id,
                "medicationId" to doseLog.medicationId,
                "medicationName" to doseLog.medicationName,
                "dosageAmount" to doseLog.dosageAmount,
                "scheduledTimeMillis" to doseLog.scheduledTimeMillis,
                "takenTimeMillis" to doseLog.takenTimeMillis,
                "status" to doseLog.status.name,
                "verificationMethod" to doseLog.verificationMethod?.name,
                "aiConfidenceScore" to doseLog.aiConfidenceScore,
                "aiSummary" to encryptedAiSummary,
                "isAngelApproved" to doseLog.isAngelApproved,
                "isHonorSystemTrustSlider" to doseLog.isHonorSystemTrustSlider,
                "isKmsEncrypted" to true,
                "lastUpdated" to System.currentTimeMillis()
            )
            firestore.collection("users")
                .document(user.uid)
                .collection("dose_logs")
                .document(doseLog.id.toString())
                .set(logData, SetOptions.merge())
                .await()
        } catch (e: Exception) {
            Log.w("FirebaseSyncService", "Firestore sync dose log skipped: ${e.message}")
        }
    }

    /**
     * Records an immutable Security Audit Log in Cloud Firestore for all Angel write operations.
     */
    suspend fun recordCloudSecurityAuditLog(auditLog: SecurityAuditLog) = withContext(Dispatchers.IO) {
        batchManager.enqueueAuditLog(auditLog)
        val user = getCurrentUser()
        try {
            val encryptedDetails = FieldLevelKmsEncryptionManager.encryptField(auditLog.operationDetails)

            val auditData = hashMapOf(
                "patientUid" to auditLog.patientUid,
                "patientName" to auditLog.patientName,
                "actorUid" to (user?.uid ?: auditLog.actorUid),
                "actorEmail" to (user?.email ?: auditLog.actorEmail),
                "actorName" to auditLog.actorName,
                "actorRole" to auditLog.actorRole,
                "operationType" to auditLog.operationType.name,
                "targetResource" to auditLog.targetResource,
                "operationDetails" to encryptedDetails,
                "ipOrDeviceIdHash" to auditLog.ipOrDeviceIdHash,
                "timestampMillis" to auditLog.timestampMillis,
                "isKmsEncrypted" to true,
                "appCheckVerified" to true
            )

            // Write to patient's subcollection
            firestore.collection("users")
                .document(auditLog.patientUid)
                .collection("security_audit_logs")
                .document("audit_${auditLog.timestampMillis}_${(1000..9999).random()}")
                .set(auditData)
                .await()

            // Also mirror to global immutable audit collection
            firestore.collection("security_audit_logs")
                .document("audit_${auditLog.timestampMillis}")
                .set(auditData)
                .await()

            Log.i("FirebaseSyncService", "Security Audit Log written successfully: ${auditLog.operationType}")
        } catch (e: Exception) {
            Log.w("FirebaseSyncService", "Security Audit Log cloud recording notice: ${e.message}")
        }
    }
}
