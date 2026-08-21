package com.example.data.db

import androidx.room.*
import com.example.data.models.DoseLog
import com.example.data.models.DoseStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface DoseLogDao {
    @Query("SELECT * FROM dose_logs ORDER BY scheduledTimeMillis ASC")
    fun getAllDoseLogs(): Flow<List<DoseLog>>

    @Query("SELECT * FROM dose_logs WHERE LOWER(userEmail) = LOWER(:userEmail) ORDER BY scheduledTimeMillis ASC")
    fun getDoseLogsForUser(userEmail: String): Flow<List<DoseLog>>

    @Query("SELECT * FROM dose_logs WHERE medicationId = :medicationId ORDER BY scheduledTimeMillis ASC")
    fun getDoseLogsForMedication(medicationId: Long): Flow<List<DoseLog>>

    @Query("SELECT * FROM dose_logs WHERE id = :id")
    suspend fun getDoseLogById(id: Long): DoseLog?

    @Query("SELECT * FROM dose_logs WHERE isAngelApproved = 0 AND status = :status ORDER BY scheduledTimeMillis DESC")
    fun getPendingAngelApprovals(status: DoseStatus = DoseStatus.TAKEN_AI_VERIFIED): Flow<List<DoseLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoseLog(doseLog: DoseLog): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(doseLogs: List<DoseLog>)

    @Update
    suspend fun updateDoseLog(doseLog: DoseLog)

    @Query("UPDATE dose_logs SET aiSummary = '[PDPA PURGED]', aiConfidenceScore = NULL WHERE aiSummary IS NOT NULL")
    suspend fun purgeAiIngestedMetadata()

    @Query("UPDATE dose_logs SET aiSummary = '[GDPR PURGED]', aiConfidenceScore = NULL WHERE id = :logId")
    suspend fun purgeSingleDoseLogAiMetadata(logId: Long)

    @Query("DELETE FROM dose_logs WHERE scheduledTimeMillis < :cutoffMillis AND (status = 'TAKEN_AI_VERIFIED' OR status = 'TAKEN_TRUST_SLIDER' OR status = 'MISSED')")
    suspend fun deleteHistoricalCompletedLogs(cutoffMillis: Long)

    @Query("DELETE FROM dose_logs WHERE medicationId = :medicationId")
    suspend fun deleteDoseLogsForMedication(medicationId: Long)

    @Query("DELETE FROM dose_logs WHERE LOWER(userEmail) = LOWER(:userEmail)")
    suspend fun deleteDoseLogsForUser(userEmail: String)

    @Query("DELETE FROM dose_logs")
    suspend fun clearAllDoseLogs()
}
