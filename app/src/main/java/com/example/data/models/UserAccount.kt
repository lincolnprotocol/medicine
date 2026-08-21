package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_accounts")
data class UserAccount(
    @PrimaryKey
    val email: String, // Normalized lowercase email
    val name: String,
    val age: Int,
    val role: UserRole = UserRole.PATIENT,
    val passwordHash: String,
    val salt: String,
    val inviteCode: String = "CT-${(1000..9999).random()}",
    val createdAtMillis: Long = System.currentTimeMillis()
)
