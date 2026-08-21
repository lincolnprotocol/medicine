package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.models.AngelNotification
import com.example.data.models.DoseLog
import com.example.data.models.Medication
import com.example.data.models.SecurityAuditLog
import com.example.data.models.UserAccount

@Database(
    entities = [
        UserAccount::class,
        Medication::class,
        DoseLog::class,
        AngelNotification::class,
        SecurityAuditLog::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userAccountDao(): UserAccountDao
    abstract fun medicationDao(): MedicationDao
    abstract fun doseLogDao(): DoseLogDao
    abstract fun angelNotificationDao(): AngelNotificationDao
    abstract fun securityAuditLogDao(): SecurityAuditLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "curetrack_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
