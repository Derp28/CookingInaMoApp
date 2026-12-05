package com.example.cookinginamoapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class UserDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "users.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL COLLATE NOCASE UNIQUE,
                password_hash TEXT NOT NULL,
                profile_image_uri TEXT,
                totp_secret TEXT,
                totp_enabled INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        if (oldVersion < 2) {
            db.execSQL(
                "ALTER TABLE users ADD COLUMN totp_secret TEXT"
            )

            db.execSQL(
                """
                ALTER TABLE users
                ADD COLUMN totp_enabled INTEGER NOT NULL DEFAULT 0
                """.trimIndent()
            )
        }
    }

    // Register a new user.
    fun registerUser(
        username: String,
        passwordHash: String,
        profileImageUri: String?
    ): Long {
        val values = ContentValues().apply {
            put("username", username)
            put("password_hash", passwordHash)
            put("profile_image_uri", profileImageUri)
            putNull("totp_secret")
            put("totp_enabled", 0)
        }

        return writableDatabase.insertOrThrow(
            "users",
            null,
            values
        )
    }

    // Retrieve a user using their username.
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
            return cursorToUser(it)
        }
    }

    // Retrieve a user using their ID.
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
            return cursorToUser(it)
        }
    }

    // Convert a database row into a User object.
    private fun cursorToUser(
        cursor: android.database.Cursor
    ): User {
        return User(
            id = cursor.getLong(
                cursor.getColumnIndexOrThrow("id")
            ),
            username = cursor.getString(
                cursor.getColumnIndexOrThrow("username")
            ),
            passwordHash = cursor.getString(
                cursor.getColumnIndexOrThrow("password_hash")
            ),
            profileImageUri = cursor.getString(
                cursor.getColumnIndexOrThrow("profile_image_uri")
            ),
            totpSecretEncrypted = cursor.getString(
                cursor.getColumnIndexOrThrow("totp_secret")
            ),
            totpEnabled = cursor.getInt(
                cursor.getColumnIndexOrThrow("totp_enabled")
            ) == 1
        )
    }

    // Save an encrypted TOTP secret before verification.
    // TOTP remains disabled until the user verifies a code.
    fun saveTotpSecret(
        userId: Long,
        encryptedSecret: String
    ): Boolean {
        val values = ContentValues().apply {
            put("totp_secret", encryptedSecret)
            put("totp_enabled", 0)
        }

        return writableDatabase.update(
            "users",
            values,
            "id = ?",
            arrayOf(userId.toString())
        ) == 1
    }

    // Enable TOTP only if an encrypted secret has been saved.
    // Call this only after successful code verification.
    fun enableTotp(userId: Long): Boolean {
        val values = ContentValues().apply {
            put("totp_enabled", 1)
        }

        return writableDatabase.update(
            "users",
            values,
            "id = ? AND totp_secret IS NOT NULL",
            arrayOf(userId.toString())
        ) == 1
    }

    // Disable TOTP and clear its stored secret.
    fun disableTotp(userId: Long): Boolean {
        val values = ContentValues().apply {
            putNull("totp_secret")
            put("totp_enabled", 0)
        }

        return writableDatabase.update(
            "users",
            values,
            "id = ?",
            arrayOf(userId.toString())
        ) == 1
    }

    // Existing password authentication.
    fun authenticate(
        username: String,
        password: String
    ): User? {
        val user = getUserByUsername(username) ?: return null

        return if (
            PasswordUtils.verifyPassword(
                password,
                user.passwordHash
            )
        ) {
            user
        } else {
            null
        }
    }

    fun updatePasswordHash(
        userId: Long,
        newPasswordHash: String
    ): Boolean {

        val values = android.content.ContentValues().apply {
            put("password_hash", newPasswordHash)
        }

        val rowsUpdated = writableDatabase.update(
            "users",
            values,
            "id = ?",
            arrayOf(userId.toString())
        )

        return rowsUpdated > 0
    }
}
