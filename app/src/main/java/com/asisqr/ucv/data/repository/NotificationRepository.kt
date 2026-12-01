package com.asisqr.ucv.data.repository

import android.content.Context
import com.asisqr.ucv.data.remote.NotificationDto
import com.asisqr.ucv.data.remote.NotificationReadUpdate
import com.asisqr.ucv.data.remote.RetrofitClient
import retrofit2.HttpException
import java.time.ZonedDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class NotificationItem(
    val dto: NotificationDto,
    val courseName: String? = null,
    val realFaltas: Int? = null
)

class NotificationRepository(context: Context) {
    private val sessionManager = SessionManager(context)
    private val api = RetrofitClient.getInstance(context)

    suspend fun getNotifications(): List<NotificationItem> {
        return try {
            val dtos = api.getNotifications()
            val userId = sessionManager.userId

            val attendanceRecords = if (!userId.isNullOrBlank()) {
                try { api.getAttendanceRecords(studentIdEq = "eq.$userId") } catch (e: Exception) { emptyList() }
            } else {
                emptyList()
            }

            val sectionIds = dtos.filter { it.refType == "section" && !it.refId.isNullOrBlank() }
                .map { it.refId!! }
                .distinct()

            val courseMap = mutableMapOf<String, String>()
            if (sectionIds.isNotEmpty()) {
                try {
                    val inQuery = "in.(" + sectionIds.joinToString(",") + ")"
                    val sections = api.getSectionsWithCourses(idIn = inQuery)
                    for (sec in sections) {
                        val cName = sec.courseOfferings?.courses?.name
                        if (cName != null) {
                            courseMap[sec.id] = cName
                        }
                    }
                } catch (e: Exception) {}
            }

            val items = mutableListOf<NotificationItem>()
            for (dto in dtos) {
                val sectionId = if (dto.refType == "section") dto.refId else null
                val courseName = if (sectionId != null) courseMap[sectionId] else null

                if (dto.kind == "riesgo_asistencia" && sectionId != null) {
                    val realFaltas = attendanceRecords.count { 
                        it.classSessions?.sectionId == sectionId && it.status.lowercase() == "falta" 
                    }

                    // If student no longer has risk (faltas < 2), retire/filter out from active list
                    if (realFaltas < 2) {
                        continue
                    }

                    val updatedBody = "Tienes $realFaltas faltas registradas en este curso. Al acumular 3 faltas quedarás inhabilitado."
                    val updatedDto = dto.copy(body = updatedBody)

                    items.add(NotificationItem(dto = updatedDto, courseName = courseName, realFaltas = realFaltas))
                } else {
                    items.add(NotificationItem(dto = dto, courseName = courseName, realFaltas = null))
                }
            }
            items
        } catch (e: HttpException) {
            emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun markRead(id: String): Boolean {
        return try {
            val nowStr = ZonedDateTime.now(ZoneId.of("America/Lima"))
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            val response = api.markNotificationRead("eq.$id", NotificationReadUpdate(nowStr))
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    suspend fun markUnread(id: String): Boolean {
        return try {
            val response = api.markNotificationRead("eq.$id", NotificationReadUpdate(null))
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    suspend fun deleteNotification(id: String): Boolean {
        return try {
            val response = api.deleteNotification("eq.$id")
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    suspend fun deleteAllNotifications(): Boolean {
        val userId = sessionManager.userId ?: return false
        return try {
            val response = api.deleteAllNotifications("eq.$userId")
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }
}
