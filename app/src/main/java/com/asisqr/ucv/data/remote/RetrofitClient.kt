package com.asisqr.ucv.data.remote

import android.content.Context
import com.asisqr.ucv.BuildConfig
import com.asisqr.ucv.data.repository.SessionManager
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private var apiInstance: SupabaseApi? = null

    fun getInstance(context: Context): SupabaseApi {
        if (apiInstance == null) {
            synchronized(this) {
                if (apiInstance == null) {
                    val sessionManager = SessionManager(context.applicationContext)
                    val logging = HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.HEADERS
                    }
                    val client = OkHttpClient.Builder()
                        .connectTimeout(30, TimeUnit.SECONDS)
                        .readTimeout(30, TimeUnit.SECONDS)
                        .addInterceptor(SupabaseAuthInterceptor(sessionManager))
                        .addInterceptor(logging)
                        .build()

                    val json = Json {
                        ignoreUnknownKeys = true
                        coerceInputValues = true
                    }
                    val contentType = "application/json".toMediaType()

                    val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/') + "/"

                    val retrofit = Retrofit.Builder()
                        .baseUrl(baseUrl)
                        .client(client)
                        .addConverterFactory(json.asConverterFactory(contentType))
                        .build()

                    apiInstance = retrofit.create(SupabaseApi::class.java)
                }
            }
        }
        return apiInstance!!
    }
}
