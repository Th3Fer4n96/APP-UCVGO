package com.asisqr.ucv.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.asisqr.ucv.BuildConfig
import com.asisqr.ucv.data.remote.AttendanceRecordCheckDto
import com.asisqr.ucv.data.remote.AttendanceRecordDto
import com.asisqr.ucv.data.remote.AttendanceRequestDto
import com.asisqr.ucv.data.remote.ClassSessionDto
import com.asisqr.ucv.data.remote.EnrollmentDto
import com.asisqr.ucv.data.remote.ProfileDto
import com.asisqr.ucv.data.remote.RetrofitClient
import com.asisqr.ucv.data.remote.ScheduleDto
import com.asisqr.ucv.data.remote.StudentDto
import com.asisqr.ucv.data.remote.SubmitAttendanceRequest
import com.asisqr.ucv.data.remote.TeacherNameDto
import com.asisqr.ucv.data.remote.parseSupabaseError
import com.asisqr.ucv.ui.profile.AvatarCache
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody

class StudentRepository(context: Context) {
    private val sessionManager = SessionManager(context)
    private val api = RetrofitClient.getInstance(context)

    suspend fun getProfile(): ProfileDto? {
        val userId = sessionManager.userId ?: return null
        return try {
            val list = api.getProfile(idEq = "eq.$userId")
            list.firstOrNull()
        } catch (e: Throwable) {
            throw Exception(parseSupabaseError(e, "Error al obtener perfil"))
        }
    }

    suspend fun getStudentInfo(): Triple<StudentDto?, String?, String?> {
        val userId = sessionManager.userId ?: return Triple(null, null, null)
        try {
            val students = api.getStudent(profileIdEq = "eq.$userId")
            val student = students.firstOrNull() ?: return Triple(null, null, null)

            var careerName: String? = null
            var facultyName: String? = null

            val careerId = student.careerId
            if (careerId != null) {
                val careers = api.getCareers(idEq = "eq.$careerId")
                val career = careers.firstOrNull()
                if (career != null) {
                    careerName = career.name
                    val facultyId = career.facultyId
                    val faculties = api.getFaculties(idEq = "eq.$facultyId")
                    facultyName = faculties.firstOrNull()?.name
                }
            }

            return Triple(student, careerName, facultyName)
        } catch (e: Throwable) {
            throw Exception(parseSupabaseError(e, "Error al obtener información académica"))
        }
    }

    suspend fun getActiveEnrollments(): List<EnrollmentDto> {
        val userId = sessionManager.userId ?: return emptyList()
        try {
            val list = api.getEnrollments(studentIdEq = "eq.$userId", statusEq = "eq.activa")
            return list.filter { enrollment ->
                val sec = enrollment.sections
                val course = sec?.courseOfferings?.courses
                val period = sec?.courseOfferings?.periods
                sec?.archivedAt == null && course?.archivedAt == null && period?.archivedAt == null
            }
        } catch (e: Throwable) {
            throw Exception(parseSupabaseError(e, "Error al obtener matrículas"))
        }
    }

    suspend fun getSchedulesForSections(sectionIds: List<String>): List<ScheduleDto> {
        if (sectionIds.isEmpty()) return emptyList()
        val inQuery = "in.(" + sectionIds.joinToString(",") + ")"
        try {
            return api.getSchedules(sectionIdIn = inQuery).filter { it.archivedAt == null }
        } catch (e: Throwable) {
            throw Exception(parseSupabaseError(e, "Error al obtener horarios"))
        }
    }

    suspend fun getTeachingAssignmentsForSections(sectionIds: List<String>): Map<String, TeacherNameDto?> {
        if (sectionIds.isEmpty()) return emptyMap()
        val inQuery = "in.(" + sectionIds.joinToString(",") + ")"
        try {
            val assignments = api.getTeachingAssignments(sectionIdIn = inQuery)
            val teacherIds = assignments.map { it.teacherId }.distinct()

            val teacherMap = mutableMapOf<String, TeacherNameDto>()
            if (teacherIds.isNotEmpty()) {
                val teacherInQuery = "in.(" + teacherIds.joinToString(",") + ")"
                val teachers = api.getTeacherNames(idIn = teacherInQuery)
                for (t in teachers) {
                    teacherMap[t.id] = t
                }
            }

            val sectionTeacherMap = mutableMapOf<String, TeacherNameDto?>()
            for (assignment in assignments) {
                sectionTeacherMap[assignment.sectionId] = teacherMap[assignment.teacherId]
            }
            return sectionTeacherMap
        } catch (e: Throwable) {
            throw Exception(parseSupabaseError(e, "Error al obtener docentes"))
        }
    }

    suspend fun getClassSessionsForSections(sectionIds: List<String>): List<ClassSessionDto> {
        if (sectionIds.isEmpty()) return emptyList()
        val inQuery = "in.(" + sectionIds.joinToString(",") + ")"
        try {
            return api.getClassSessions(sectionIdIn = inQuery).filter { it.archivedAt == null }
        } catch (e: Throwable) {
            throw Exception(parseSupabaseError(e, "Error al obtener sesiones de clase"))
        }
    }

    suspend fun getAttendanceRecords(): List<AttendanceRecordDto> {
        val userId = sessionManager.userId ?: return emptyList()
        try {
            return api.getAttendanceRecords(studentIdEq = "eq.$userId").filter { record ->
                record.classSessions?.archivedAt == null
            }
        } catch (e: Throwable) {
            throw Exception(parseSupabaseError(e, "Error al obtener registros de asistencia"))
        }
    }

    suspend fun checkAttendanceRecord(sessionId: String): AttendanceRecordCheckDto? {
        val userId = sessionManager.userId ?: return null
        try {
            val list = api.checkAttendanceRecord(sessionIdEq = "eq.$sessionId", studentIdEq = "eq.$userId")
            return list.firstOrNull()
        } catch (e: Exception) {
            return null
        }
    }

    suspend fun getAttendanceRecordForSession(sessionId: String): AttendanceRecordDto? {
        val userId = sessionManager.userId ?: return null
        try {
            val records = api.getAttendanceRecords(studentIdEq = "eq.$userId")
            return records.find { it.classSessionId == sessionId && it.classSessions?.archivedAt == null }
        } catch (e: Exception) {
            return null
        }
    }

    suspend fun submitAttendanceRequest(sid: String, token: String): String {
        try {
            val respBody = api.submitAttendanceRequest(SubmitAttendanceRequest(sid, token))
            val text = respBody.string().trim()
            return text.trim('"')
        } catch (e: Throwable) {
            throw Exception(parseSupabaseError(e, "No se pudo confirmar el envío"))
        }
    }

    suspend fun getAttendanceRequests(sessionId: String): List<AttendanceRequestDto> {
        val userId = sessionManager.userId ?: return emptyList()
        try {
            return api.getAttendanceRequests(sessionIdEq = "eq.$sessionId", studentIdEq = "eq.$userId")
        } catch (e: Throwable) {
            throw Exception(parseSupabaseError(e, "Error al consultar estado de la solicitud"))
        }
    }

    suspend fun uploadAvatar(userId: String, jpegBytes: ByteArray): Boolean {
        try {
            val apiKey = BuildConfig.SUPABASE_ANON_KEY
            val token = sessionManager.accessToken ?: ""
            val requestBody = jpegBytes.toRequestBody("image/jpeg".toMediaTypeOrNull())
            api.uploadAvatar(
                apiKey = apiKey,
                authorization = "Bearer $token",
                contentType = "image/jpeg",
                upsert = "true",
                userId = userId,
                body = requestBody
            )
            val res = api.setMyAvatar()
            return res.code == "success"
        } catch (e: Throwable) {
            throw Exception(parseSupabaseError(e, "No se pudo subir la foto"))
        }
    }

    suspend fun removeAvatar(userId: String): Boolean {
        try {
            val apiKey = BuildConfig.SUPABASE_ANON_KEY
            try {
                api.deleteAvatar(apiKey = apiKey, userId = userId)
            } catch (e: Exception) {}
            val res = api.clearMyAvatar()
            return res.code == "success"
        } catch (e: Throwable) {
            throw Exception(parseSupabaseError(e, "No se pudo quitar la foto"))
        }
    }

    suspend fun getAvatarBitmap(userId: String, updatedAt: String?): Bitmap? {
        if (updatedAt.isNullOrBlank()) return null
        if (AvatarCache.cachedUpdatedAt == updatedAt && AvatarCache.cachedBitmap != null) {
            return AvatarCache.cachedBitmap
        }
        try {
            val apiKey = BuildConfig.SUPABASE_ANON_KEY
            val signRes = api.signAvatarUrl(apiKey = apiKey, userId = userId)
            val signedUrlRel = signRes.signedURL
            val fullUrl = if (signedUrlRel.startsWith("http")) signedUrlRel else "${BuildConfig.SUPABASE_URL}/storage/v1${if (signedUrlRel.startsWith("/")) "" else "/"}$signedUrlRel"

            val client = okhttp3.OkHttpClient.Builder().build()
            val request = okhttp3.Request.Builder().url(fullUrl).get().build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val bytes = response.body?.bytes()
                if (bytes != null) {
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    AvatarCache.cachedUpdatedAt = updatedAt
                    AvatarCache.cachedBitmap = bmp
                    return bmp
                }
            }
        } catch (e: Exception) {}
        return null
    }
}
