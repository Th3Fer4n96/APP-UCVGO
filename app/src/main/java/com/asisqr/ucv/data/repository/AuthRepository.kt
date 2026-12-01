package com.asisqr.ucv.data.repository

import android.content.Context
import com.asisqr.ucv.BuildConfig
import com.asisqr.ucv.data.remote.DeviceTokenRequest
import com.asisqr.ucv.data.remote.LoginRequest
import com.asisqr.ucv.data.remote.RetrofitClient
import com.asisqr.ucv.data.remote.parseSupabaseError
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AuthRepository(private val context: Context) {
    private val sessionManager = SessionManager(context)
    private val api = RetrofitClient.getInstance(context)

    suspend fun login(code: String, pass: String) {
        val url = BuildConfig.SUPABASE_URL
        val apiKey = BuildConfig.SUPABASE_ANON_KEY

        if (url.isBlank() || url.contains("your-project") || apiKey.isBlank() || apiKey.contains("your-anon-key")) {
            throw Exception("Configuración de Supabase incompleta")
        }

        val email = "$code@asisqr.local"

        val tokenResponse = try {
            api.login(apiKey, LoginRequest(email, pass))
        } catch (e: Throwable) {
            throw Exception(parseSupabaseError(e, "Código o contraseña incorrectos"))
        }

        val userId = tokenResponse.user.id
        sessionManager.accessToken = tokenResponse.accessToken
        sessionManager.refreshToken = tokenResponse.refreshToken
        sessionManager.userId = userId

        val profiles = try {
            api.getProfile(idEq = "eq.$userId")
        } catch (e: Throwable) {
            sessionManager.clearSession()
            throw Exception(parseSupabaseError(e, "No se pudo verificar el perfil del usuario"))
        }

        val profile = profiles.firstOrNull()
        if (profile == null) {
            sessionManager.clearSession()
            throw Exception("No se encontró el perfil de usuario")
        }

        if (profile.role != "alumno" || !profile.active) {
            sessionManager.clearSession()
            throw Exception("Esta app es solo para alumnos")
        }

        try {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                sessionManager.fcmToken = token
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        api.registerDeviceToken(DeviceTokenRequest(token))
                    } catch (e: Exception) {}
                }
            }
        } catch (e: Exception) {}
    }

    suspend fun logout() {
        val token = sessionManager.fcmToken
        if (!token.isNullOrBlank()) {
            try {
                api.removeDeviceToken(DeviceTokenRequest(token))
            } catch (e: Exception) {}
        }
        try {
            FirebaseMessaging.getInstance().deleteToken()
        } catch (e: Exception) {}
        sessionManager.clearSession()
    }

    fun isLoggedIn(): Boolean {
        return sessionManager.isLoggedIn
    }

    fun getUserId(): String? {
        return sessionManager.userId
    }
}
