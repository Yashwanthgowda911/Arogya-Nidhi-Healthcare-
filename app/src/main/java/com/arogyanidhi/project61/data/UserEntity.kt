package com.arogyanidhi.project61.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val username: String,
    val email: String,
    val password: String,
    val displayName: String = "",
    val profilePhotoUri: String? = null,
    val phoneNumber: String = "",
    val gender: String = "",
    val languageCode: String = "en"
)
