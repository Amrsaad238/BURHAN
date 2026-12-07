package com.burhan.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object AuthProvider {
    const val PASSWORD = "password"
    const val GOOGLE = "google"
}

@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class UserEntity(
    @PrimaryKey val id: String,
    val email: String,
    val displayName: String,
    val passwordHash: String?,
    val passwordSalt: String?,
    val provider: String,
    val googleSubject: String?,
    val createdAt: Long,
)
