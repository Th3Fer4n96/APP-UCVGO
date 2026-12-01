package com.asisqr.ucv

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            "asistencia",
            "Asistencia",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notificaciones de apertura de asistencia"
        }
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager?.createNotificationChannel(channel)
    }
}
