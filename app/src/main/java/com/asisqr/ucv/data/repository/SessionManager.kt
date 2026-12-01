package com.asisqr.ucv.data.repository

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SessionManager(context: Context) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences = EncryptedSharedPreferences.create(
        context,
        "secure_session_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    var accessToken: String?
        get() = sharedPreferences.getString("access_token", null)
        set(value) = sharedPreferences.edit().putString("access_token", value).apply()

    var refreshToken: String?
        get() = sharedPreferences.getString("refresh_token", null)
        set(value) = sharedPreferences.edit().putString("refresh_token", value).apply()

    var userId: String?
        get() = sharedPreferences.getString("user_id", null)
        set(value) = sharedPreferences.edit().putString("user_id", value).apply()

    var fcmToken: String?
        get() = sharedPreferences.getString("fcm_token", null)
        set(value) = sharedPreferences.edit().putString("fcm_token", value).apply()

    fun clearSession() {
        sharedPreferences.edit().clear().apply()
    }

    val isLoggedIn: Boolean
        get() = !accessToken.isNullOrBlank() && !userId.isNullOrBlank()
}
