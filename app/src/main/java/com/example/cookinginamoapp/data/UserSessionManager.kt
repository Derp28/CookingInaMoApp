package com.example.cookinginamoapp.data

import android.content.Context

class UserSessionManager(context: Context) {

    private val preferences = context.getSharedPreferences(
        "user_session",
        Context.MODE_PRIVATE
    )

    fun rememberUser(userId: Long) {
        preferences.edit()
            .putBoolean("remember_me", true)
            .putLong("remembered_user_id", userId)
            .apply()
    }

    fun clearRememberedUser() {
        preferences.edit()
            .clear()
            .apply()
    }

    fun getRememberedUserId(): Long? {
        if (!preferences.getBoolean("remember_me", false)) {
            return null
        }

        if (!preferences.contains("remembered_user_id")) {
            return null
        }

        return preferences.getLong("remembered_user_id", -1L)
            .takeIf { it > 0L }
    }
}