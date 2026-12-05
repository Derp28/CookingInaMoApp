package com.example.cookinginamoapp.data

data class User(
    val id: Long,
    val username: String,
    val passwordHash: String,
    val profileImageUri: String?,

    // Encrypted Google Authenticator secret
    val totpSecretEncrypted: String? = null,

    // Whether Google Authenticator has been successfully enabled
    val totpEnabled: Boolean = false
)
