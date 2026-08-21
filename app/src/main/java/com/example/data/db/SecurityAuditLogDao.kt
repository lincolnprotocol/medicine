package com.example.data.db

import androidx.room.*
import com.example.data.models.SecurityAuditLog
import kotlinx.coroutines.flow.Flow

@Dao
interface SecurityAuditLogDao {
    @Query("SELECT * FROM security_audit_logs ORDER BY timestampMillis DESC")
    fun getAllAuditLogs(): Flow<List<SecurityAuditLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: SecurityAuditLog): Long

    @Query("DELETE FROM security_audit_logs")
    suspend fun purgeAllLogs()
}
