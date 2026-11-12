package com.example.cookinginamoapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class UserDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "users.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL COLLATE NOCASE UNIQUE,
                password_hash TEXT NOT NULL,
                profile_image_uri TEXT
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        // Add database migrations here if the schema changes.
    }

    fun registerUser(
        username: String,
        passwordHash: String,
        profileImageUri: String?
    ): Long {
        val values = ContentValues().apply {
            put("username", username)
            put("password_hash", passwordHash)
            put("profile_image_uri", profileImageUri)
        }

        return writableDatabase.insertOrThrow(
            "users",
            null,
            values
        )
    }

    fun getUserByUsername(username: String): User? {
        val cursor = readableDatabase.query(
            "users",
            null,
            "username = ?",
            arrayOf(username),
            null,
            null,
            null
        )

        cursor.use {
            if (!it.moveToFirst()) return null

            return User(
                id = it.getLong(it.getColumnIndexOrThrow("id")),
                username = it.getString(
                    it.getColumnIndexOrThrow("username")
                ),
                passwordHash = it.getString(
                    it.getColumnIndexOrThrow("password_hash")
                ),
                profileImageUri = it.getString(
                    it.getColumnIndexOrThrow("profile_image_uri")
                )
            )
        }
    }

    fun getUserById(id: Long): User? {
        val cursor = readableDatabase.query(
            "users",
            null,
            "id = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        )

        cursor.use {
            if (!it.moveToFirst()) return null

            return User(
                id = it.getLong(it.getColumnIndexOrThrow("id")),
                username = it.getString(
                    it.getColumnIndexOrThrow("username")
                ),
                passwordHash = it.getString(
                    it.getColumnIndexOrThrow("password_hash")
                ),
                profileImageUri = it.getString(
                    it.getColumnIndexOrThrow("profile_image_uri")
                )
            )
        }
    }

    fun authenticate(username: String, password: String): User? {
        val user = getUserByUsername(username) ?: return null

        return if (
            PasswordUtils.verifyPassword(password, user.passwordHash)
        ) {
            user
        } else {
            null
        }
    }
}