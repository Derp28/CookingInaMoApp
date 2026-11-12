package com.example.cookinginamoapp.data

data class User(
    val id: Long,
    val username: String,
    val passwordHash: String,
    val profileImageUri: String?
)