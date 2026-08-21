package com.example.data.db

import androidx.room.*
import com.example.data.models.Medication
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicationDao {
    @Query("SELECT * FROM medications ORDER BY isAcuteCompleted ASC, id DESC")
    fun getAllMedications(): Flow<List<Medication>>

    @Query("SELECT * FROM medications WHERE LOWER(userEmail) = LOWER(:userEmail) ORDER BY isAcuteCompleted ASC, id DESC")
    fun getMedicationsForUser(userEmail: String): Flow<List<Medication>>

    @Query("SELECT * FROM medications WHERE id = :id")
    suspend fun getMedicationById(id: Long): Medication?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedication(medication: Medication): Long

    @Update
    suspend fun updateMedication(medication: Medication)

    @Delete
    suspend fun deleteMedication(medication: Medication)

    @Query("DELETE FROM medications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM medications WHERE LOWER(userEmail) = LOWER(:userEmail)")
    suspend fun deleteMedicationsForUser(userEmail: String)

    @Query("DELETE FROM medications")
    suspend fun clearAllMedications()
}
