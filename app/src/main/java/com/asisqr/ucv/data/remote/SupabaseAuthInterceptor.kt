package com.asisqr.ucv.data.remote

import com.asisqr.ucv.BuildConfig
import com.asisqr.ucv.data.repository.SessionManager
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.util.concurrent.TimeUnit

class SupabaseAuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val url = originalRequest.url.toString()
        val apiKey = BuildConfig.SUPABASE_ANON_KEY

        val requestBuilder = originalRequest.newBuilder()
            .header("apikey", apiKey)

        if (url.contains("/rest/v1/") || url.contains("/storage/v1/")) {
            val token = sessionManager.accessToken
            if (!token.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }
        }

        val request = requestBuilder.build()
        val response = chain.proceed(request)

        if (response.code == 401 && (url.contains("/rest/v1/") || url.contains("/storage/v1/"))) {
            response.close()
            val refreshToken = sessionManager.refreshToken
            if (!refreshToken.isNullOrBlank()) {
                synchronized(this) {
                    try {
                        val refreshed = performSyncRefresh(refreshToken, apiKey)
                        if (refreshed != null) {
                            sessionManager.accessToken = refreshed.accessToken
                            sessionManager.refreshToken = refreshed.refreshToken

                            val newRequest = originalRequest.newBuilder()
                                .header("apikey", apiKey)
                                .header("Authorization", "Bearer ${refreshed.accessToken}")
                                .build()
                            return chain.proceed(newRequest)
                        } else {
                            sessionManager.clearSession()
                        }
                    } catch (e: Exception) {
                        sessionManager.clearSession()
                    }
                }
            } else {
                sessionManager.clearSession()
            }
        }

        return response
    }

    private fun performSyncRefresh(refreshToken: String, apiKey: String): TokenResponse? {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        val json = Json { ignoreUnknownKeys = true }
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val bodyText = json.encodeToString(RefreshRequest.serializer(), RefreshRequest(refreshToken))
        val requestBody = bodyText.toRequestBody(mediaType)

        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        val request = Request.Builder()
            .url("$baseUrl/auth/v1/token?grant_type=refresh_token")
            .header("apikey", apiKey)
            .header("Content-Type", "application/json")
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { resp ->
            if (resp.isSuccessful) {
                val responseString = resp.body?.string() ?: return null
                return json.decodeFromString<TokenResponse>(responseString)
            }
        }
        return null
    }
}
