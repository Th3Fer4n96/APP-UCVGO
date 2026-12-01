package com.asisqr.ucv.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import retrofit2.HttpException
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.IOException

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class RefreshRequest(
    @SerialName("refresh_token") val refreshToken: String
)

@Serializable
data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    val user: SupabaseUser
)

@Serializable
data class SupabaseUser(
    val id: String,
    val email: String? = null
)

@Serializable
data class SupabaseError(
    val code: String? = null,
    val message: String? = null,
    val hint: String? = null,
    val error: String? = null,
    @SerialName("error_description") val errorDescription: String? = null
)

fun parseSupabaseError(e: Throwable, defaultMsg: String): String {
    if (e is HttpException) {
        try {
            val errorBody = e.response()?.errorBody()?.string()
            if (!errorBody.isNullOrBlank()) {
                val json = Json { ignoreUnknownKeys = true }
                val err = json.decodeFromString<SupabaseError>(errorBody)
                val msg = err.message ?: err.error ?: err.errorDescription ?: err.hint ?: err.code
                if (!msg.isNullOrBlank()) {
                    return msg
                }
            }
        } catch (ex: Exception) {
            // fallback
        }
        return when (e.code()) {
            400, 401, 422 -> "Código o contraseña incorrectos"
            413 -> "La imagen excede el tamaño permitido"
            else -> "Error en el servidor (${e.code()})"
        }
    } else if (e is IOException) {
        return "No se pudo conectar con el servidor"
    }
    return e.localizedMessage ?: defaultMsg
}

@Serializable
data class CareerRelationDto(
    val id: String,
    val name: String
)

@Serializable
data class ProfileDto(
    val id: String,
    val code: String,
    @SerialName("first_names") val firstNames: String,
    @SerialName("last_names") val lastNames: String,
    val role: String,
    val active: Boolean,
    val email: String? = null,
    @SerialName("avatar_updated_at") val avatarUpdatedAt: String? = null,
    @SerialName("career_id") val careerId: String? = null,
    val career: CareerRelationDto? = null
)

@Serializable
data class StudentDto(
    @SerialName("profile_id") val profileId: String,
    @SerialName("career_id") val careerId: String? = null,
    @SerialName("curriculum_id") val curriculumId: String? = null,
    val cycle: Int? = null,
    val status: String
)

@Serializable
data class CareerDto(
    val id: String,
    @SerialName("faculty_id") val facultyId: String,
    val name: String
)

@Serializable
data class FacultyDto(
    val id: String,
    val name: String
)

@Serializable
data class EnrollmentDto(
    val id: String,
    @SerialName("student_id") val studentId: String,
    @SerialName("section_id") val sectionId: String,
    @SerialName("offering_id") val offeringId: String,
    val status: String,
    @SerialName("enrolled_at") val enrolledAt: String,
    val sections: SectionDto? = null
)

@Serializable
data class SectionDto(
    val id: String,
    @SerialName("offering_id") val offeringId: String,
    val name: String,
    val capacity: Int? = null,
    @SerialName("archived_at") val archivedAt: String? = null,
    @SerialName("course_offerings") val courseOfferings: CourseOfferingDto? = null
)

@Serializable
data class SectionCourseOfferingDto(
    val courses: CourseDto? = null
)

@Serializable
data class SectionCourseDto(
    val id: String,
    @SerialName("course_offerings") val courseOfferings: SectionCourseOfferingDto? = null
)

@Serializable
data class CourseOfferingDto(
    val id: String,
    @SerialName("course_id") val courseId: String,
    @SerialName("period_id") val periodId: String,
    val courses: CourseDto? = null,
    val periods: PeriodDto? = null
)

@Serializable
data class CourseDto(
    val id: String,
    val code: String,
    val name: String,
    val credits: Int? = null,
    @SerialName("archived_at") val archivedAt: String? = null
)

@Serializable
data class PeriodDto(
    val id: String,
    val name: String,
    @SerialName("starts_on") val startsOn: String,
    @SerialName("ends_on") val endsOn: String,
    val status: String,
    @SerialName("archived_at") val archivedAt: String? = null
)

@Serializable
data class ScheduleDto(
    val id: String,
    @SerialName("section_id") val sectionId: String,
    val weekday: Int,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    val room: String? = null,
    val kind: String = "teoria",
    @SerialName("archived_at") val archivedAt: String? = null
)

@Serializable
data class TeachingAssignmentDto(
    val id: String,
    @SerialName("section_id") val sectionId: String,
    @SerialName("teacher_id") val teacherId: String
)

@Serializable
data class TeacherNameDto(
    val id: String,
    @SerialName("first_names") val firstNames: String,
    @SerialName("last_names") val lastNames: String
)

@Serializable
data class ClassSessionDto(
    val id: String,
    @SerialName("section_id") val sectionId: String,
    @SerialName("week_id") val weekId: String? = null,
    @SerialName("unit_id") val unitId: String? = null,
    @SerialName("session_date") val sessionDate: String,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    val topic: String? = null,
    val status: String,
    val kind: String = "teoria",
    @SerialName("archived_at") val archivedAt: String? = null
)

@Serializable
data class AttendanceRecordDto(
    val id: String,
    @SerialName("class_session_id") val classSessionId: String,
    @SerialName("student_id") val studentId: String,
    val status: String,
    val method: String,
    val justification: String? = null,
    @SerialName("modified_by") val modifiedBy: String? = null,
    @SerialName("modified_at") val modifiedAt: String? = null,
    @SerialName("registered_at") val registeredAt: String,
    @SerialName("class_sessions") val classSessions: ClassSessionDto? = null
)

@Serializable
data class ProfileNameDto(
    val id: String,
    val code: String,
    @SerialName("first_names") val firstNames: String,
    @SerialName("last_names") val lastNames: String
)

@Serializable
data class AttendanceRecordCheckDto(
    val status: String,
    val method: String? = null,
    @SerialName("registered_at") val registeredAt: String? = null
)

@Serializable
data class SubmitAttendanceRequest(
    @SerialName("p_sid") val pSid: String,
    @SerialName("p_token") val pToken: String
)

@Serializable
data class AttendanceRequestDto(
    val id: String,
    val status: String,
    @SerialName("requested_at") val requestedAt: String,
    @SerialName("resolved_at") val resolvedAt: String? = null
)

@Serializable
data class SignUrlRequest(
    val expiresIn: Int
)

@Serializable
data class SignUrlResponse(
    @SerialName("signedURL") val signedURL: String
)

@Serializable
data class AvatarRpcResponse(
    val code: String
)

@Serializable
data class DeviceTokenRequest(
    @SerialName("p_token") val pToken: String
)

@Serializable
data class DeviceTokenResponse(
    val code: String
)

@Serializable
data class StudentSectionBlockDto(
    val id: String,
    @SerialName("student_id") val studentId: String,
    @SerialName("section_id") val sectionId: String,
    @SerialName("blocked_at") val blockedAt: String? = null,
    @SerialName("unblocked_at") val unblockedAt: String? = null
)

interface SupabaseApi {
    @POST("auth/v1/token?grant_type=password")
    suspend fun login(
        @Header("apikey") apiKey: String,
        @Body request: LoginRequest
    ): TokenResponse

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshToken(
        @Header("apikey") apiKey: String,
        @Body request: RefreshRequest
    ): TokenResponse

    @GET("rest/v1/profiles")
    suspend fun getProfile(
        @Query("select") select: String = "id,code,first_names,last_names,role,active,email,avatar_updated_at,career_id,career:careers(id,name)",
        @Query(value = "id", encoded = true) idEq: String
    ): List<ProfileDto>

    @GET("rest/v1/profiles")
    suspend fun getProfilesByIds(
        @Query("select") select: String = "id,code,first_names,last_names",
        @Query(value = "id", encoded = true) idIn: String
    ): List<ProfileNameDto>

    @GET("rest/v1/students")
    suspend fun getStudent(
        @Query("select") select: String = "profile_id,career_id,curriculum_id,cycle,status",
        @Query(value = "profile_id", encoded = true) profileIdEq: String
    ): List<StudentDto>

    @GET("rest/v1/careers")
    suspend fun getCareers(
        @Query("select") select: String = "id,faculty_id,name",
        @Query(value = "id", encoded = true) idEq: String
    ): List<CareerDto>

    @GET("rest/v1/faculties")
    suspend fun getFaculties(
        @Query("select") select: String = "id,name",
        @Query(value = "id", encoded = true) idEq: String
    ): List<FacultyDto>

    @GET("rest/v1/enrollments")
    suspend fun getEnrollments(
        @Query("select") select: String = "id,student_id,section_id,offering_id,status,enrolled_at,sections!inner(id,offering_id,name,capacity,archived_at,course_offerings!inner(id,course_id,period_id,courses!inner(id,code,name,credits,archived_at),periods!inner(id,name,starts_on,ends_on,status,archived_at)))",
        @Query(value = "student_id", encoded = true) studentIdEq: String,
        @Query(value = "status", encoded = true) statusEq: String = "eq.activa",
        @Query(value = "sections.archived_at", encoded = true) sectionsArchivedIsNull: String = "is.null",
        @Query(value = "sections.course_offerings.courses.archived_at", encoded = true) coursesArchivedIsNull: String = "is.null",
        @Query(value = "sections.course_offerings.periods.archived_at", encoded = true) periodsArchivedIsNull: String = "is.null"
    ): List<EnrollmentDto>

    @GET("rest/v1/schedules")
    suspend fun getSchedules(
        @Query("select") select: String = "id,section_id,weekday,starts_at,ends_at,room,kind,archived_at",
        @Query(value = "section_id", encoded = true) sectionIdIn: String,
        @Query(value = "archived_at", encoded = true) archivedAtIsNull: String = "is.null"
    ): List<ScheduleDto>

    @GET("rest/v1/teaching_assignments")
    suspend fun getTeachingAssignments(
        @Query("select") select: String = "id,section_id,teacher_id",
        @Query(value = "section_id", encoded = true) sectionIdIn: String
    ): List<TeachingAssignmentDto>

    @GET("rest/v1/teacher_names")
    suspend fun getTeacherNames(
        @Query("select") select: String = "id,first_names,last_names",
        @Query(value = "id", encoded = true) idIn: String
    ): List<TeacherNameDto>

    @GET("rest/v1/class_sessions")
    suspend fun getClassSessions(
        @Query("select") select: String = "id,section_id,week_id,unit_id,session_date,starts_at,ends_at,topic,status,kind,archived_at",
        @Query(value = "section_id", encoded = true) sectionIdIn: String,
        @Query(value = "archived_at", encoded = true) archivedAtIsNull: String = "is.null"
    ): List<ClassSessionDto>

    @GET("rest/v1/attendance_records")
    suspend fun getAttendanceRecords(
        @Query("select") select: String = "id,class_session_id,student_id,status,method,justification,modified_by,modified_at,registered_at,class_sessions!inner(id,section_id,week_id,unit_id,session_date,starts_at,ends_at,topic,status,kind,archived_at)",
        @Query(value = "student_id", encoded = true) studentIdEq: String,
        @Query(value = "class_sessions.archived_at", encoded = true) sessionArchivedIsNull: String = "is.null"
    ): List<AttendanceRecordDto>

    @GET("rest/v1/attendance_records")
    suspend fun checkAttendanceRecord(
        @Query("select") select: String = "status,method,registered_at",
        @Query(value = "class_session_id", encoded = true) sessionIdEq: String,
        @Query(value = "student_id", encoded = true) studentIdEq: String
    ): List<AttendanceRecordCheckDto>

    @POST("rest/v1/rpc/submit_attendance_request")
    suspend fun submitAttendanceRequest(
        @Body request: SubmitAttendanceRequest
    ): ResponseBody

    @GET("rest/v1/attendance_requests")
    suspend fun getAttendanceRequests(
        @Query("select") select: String = "id,status,requested_at,resolved_at",
        @Query(value = "attendance_session_id", encoded = true) sessionIdEq: String,
        @Query(value = "student_id", encoded = true) studentIdEq: String
    ): List<AttendanceRequestDto>

    @POST("storage/v1/object/sign/avatars/{userId}/avatar.jpg")
    suspend fun signAvatarUrl(
        @Header("apikey") apiKey: String,
        @Path("userId") userId: String,
        @Body request: SignUrlRequest = SignUrlRequest(3600)
    ): SignUrlResponse

    @POST("storage/v1/object/avatars/{userId}/avatar.jpg")
    suspend fun uploadAvatar(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Header("Content-Type") contentType: String = "image/jpeg",
        @Header("x-upsert") upsert: String = "true",
        @Path("userId", encoded = true) userId: String,
        @Body body: okhttp3.RequestBody
    ): ResponseBody

    @DELETE("storage/v1/object/avatars/{userId}/avatar.jpg")
    suspend fun deleteAvatar(
        @Header("apikey") apiKey: String,
        @Path("userId") userId: String
    ): ResponseBody

    @POST("rest/v1/rpc/set_my_avatar")
    suspend fun setMyAvatar(
        @Body body: Map<String, String> = emptyMap()
    ): AvatarRpcResponse

    @POST("rest/v1/rpc/clear_my_avatar")
    suspend fun clearMyAvatar(
        @Body body: Map<String, String> = emptyMap()
    ): AvatarRpcResponse

    @POST("rest/v1/rpc/register_device_token")
    suspend fun registerDeviceToken(
        @Body request: DeviceTokenRequest
    ): DeviceTokenResponse

    @POST("rest/v1/rpc/remove_device_token")
    suspend fun removeDeviceToken(
        @Body request: DeviceTokenRequest
    ): DeviceTokenResponse

    @GET("rest/v1/notifications")
    suspend fun getNotifications(
        @Query("select") select: String = "id,kind,title,body,ref_type,ref_id,read_at,created_at",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 30
    ): List<NotificationDto>

    @PATCH("rest/v1/notifications")
    suspend fun markNotificationRead(
        @Query(value = "id", encoded = true) idFilter: String,
        @Body body: NotificationReadUpdate,
        @Header("Prefer") prefer: String = "return=minimal"
    ): retrofit2.Response<Unit>

    @DELETE("rest/v1/notifications")
    suspend fun deleteNotification(
        @Query(value = "id", encoded = true) idFilter: String,
        @Header("Prefer") prefer: String = "return=minimal"
    ): retrofit2.Response<Unit>

    @DELETE("rest/v1/notifications")
    suspend fun deleteAllNotifications(
        @Query(value = "user_id", encoded = true) userIdFilter: String,
        @Header("Prefer") prefer: String = "return=minimal"
    ): retrofit2.Response<Unit>

    @GET("rest/v1/sections")
    suspend fun getSectionsWithCourses(
        @Query("select") select: String = "id,course_offerings(courses(name))",
        @Query(value = "id", encoded = true) idIn: String
    ): List<SectionCourseDto>

    @GET("rest/v1/student_section_blocks")
    suspend fun getStudentBlocks(
        @Query("select") select: String = "id,student_id,section_id,blocked_at,unblocked_at",
        @Query(value = "student_id", encoded = true) studentIdEq: String,
        @Query(value = "unblocked_at", encoded = true) unblockedAtIsNull: String = "is.null"
    ): List<StudentSectionBlockDto>
}
