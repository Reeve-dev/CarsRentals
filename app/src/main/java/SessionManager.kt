package com.example.carrentals.utils

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)

    fun saveLogin(userId: Int, username: String, email: String, profileImage: String?) {
        prefs.edit().apply {
            putBoolean("isLoggedIn", true)
            putInt("userId", userId)
            putString("username", username)
            putString("email", email)
            putString("profileImage", profileImage)
            apply()
        }
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean("isLoggedIn", false)

    fun getUserId(): Int = prefs.getInt("userId", -1)

    fun getUsername(): String? = prefs.getString("username", null)

    fun getEmail(): String? = prefs.getString("email", null)

    fun getProfileImage(): String? = prefs.getString("profileImage", null)

    fun logout() {
        prefs.edit().clear().apply()
    }
}
