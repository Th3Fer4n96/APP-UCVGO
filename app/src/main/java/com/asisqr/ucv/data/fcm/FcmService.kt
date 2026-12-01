package com.asisqr.ucv.data.fcm

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.asisqr.ucv.MainActivity
import com.asisqr.ucv.R
import com.asisqr.ucv.data.repository.SessionManager
import com.asisqr.ucv.data.repository.StudentRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FcmService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val sessionManager = SessionManager(applicationContext)
        sessionManager.fcmToken = token

        val userId = sessionManager.userId
        if (!userId.isNullOrBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = StudentRepository(applicationContext)
                    val profile = repo.getProfile()
                    if (profile?.role?.lowercase() == "alumno") {
                        repo.registerDeviceToken(token)
                    }
                } catch (e: Exception) {}
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "UCVGO"
        val body = message.notification?.body ?: message.data["body"] ?: "Tu profesor abrió la asistencia."
        val type = message.data["type"] ?: "attendance_open"
        val sessionId = message.data["class_session_id"] ?: ""
        val course = message.data["course"] ?: ""
        val kind = message.data["kind"] ?: ""

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("type", type)
            putExtra("class_session_id", sessionId)
            putExtra("course", course)
            putExtra("kind", kind)
            putExtra("open_qr", true)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            System.currentTimeMillis().toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, "asistencia")
            .setSmallIcon(R.drawable.ucvgo_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        try {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                NotificationManagerCompat.from(this).notify(System.currentTimeMillis().toInt(), notification)
            }
        } catch (e: Exception) {}
    }
}
