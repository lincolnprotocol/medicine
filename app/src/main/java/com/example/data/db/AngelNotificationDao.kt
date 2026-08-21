package com.example.data.db

import androidx.room.*
import com.example.data.models.AngelNotification
import kotlinx.coroutines.flow.Flow

@Dao
interface AngelNotificationDao {
    @Query("SELECT * FROM angel_notifications ORDER BY timestamp DESC")
    fun getAllNotifications(): Flow<List<AngelNotification>>

    @Query("SELECT * FROM angel_notifications WHERE LOWER(userEmail) = LOWER(:userEmail) ORDER BY timestamp DESC")
    fun getNotificationsForUser(userEmail: String): Flow<List<AngelNotification>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AngelNotification): Long

    @Update
    suspend fun updateNotification(notification: AngelNotification)

    @Query("UPDATE angel_notifications SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("DELETE FROM angel_notifications WHERE id = :id")
    suspend fun deleteNotification(id: Long)

    @Query("DELETE FROM angel_notifications WHERE LOWER(userEmail) = LOWER(:userEmail)")
    suspend fun deleteNotificationsForUser(userEmail: String)

    @Query("DELETE FROM angel_notifications")
    suspend fun clearAllNotifications()
}
