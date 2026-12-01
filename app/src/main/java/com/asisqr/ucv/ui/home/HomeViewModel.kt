package com.asisqr.ucv.ui.home

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.asisqr.ucv.data.remote.AttendanceRecordDto
import com.asisqr.ucv.data.remote.ClassSessionDto
import com.asisqr.ucv.data.remote.EnrollmentDto
import com.asisqr.ucv.data.remote.ProfileDto
import com.asisqr.ucv.data.remote.ScheduleDto
import com.asisqr.ucv.data.repository.StudentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class DayClassInfo(
    val schedule: ScheduleDto,
    val courseName: String,
    val sectionName: String,
    val teacherName: String?,
    val session: ClassSessionDto?,
    val attendanceStatus: String
)

enum class CourseStatus {
    GREEN, YELLOW, RED
}

data class CourseStatusInfo(
    val sectionId: String,
    val courseName: String,
    val sectionName: String,
    val faltas: Int,
    val asistencias: Int,
    val status: CourseStatus,
    val message: String
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val profile: ProfileDto? = null,
    val avatarBitmap: Bitmap? = null,
    val enrollments: List<EnrollmentDto> = emptyList(),
    val periodName: String? = null,
    val selectedDate: LocalDate = LocalDate.now(ZoneId.of("America/Lima")),
    val weekDays: List<LocalDate> = emptyList(),
    val dayClasses: List<DayClassInfo> = emptyList(),
    val courseStatuses: List<CourseStatusInfo> = emptyList(),
    val errorMessage: String? = null
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StudentRepository(application)
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var allSchedules: List<ScheduleDto> = emptyList()
    private var allSessions: List<ClassSessionDto> = emptyList()
    private var allRecords: List<AttendanceRecordDto> = emptyList()
    private var courseMap: Map<String, Pair<String, String>> = emptyMap()
    private var teacherMap: Map<String, String> = emptyMap()

    init {
        val zoneId = ZoneId.of("America/Lima")
        val today = LocalDate.now(zoneId)
        val days = (-3..3).map { today.plusDays(it.toLong()) }
        _uiState.update { it.copy(selectedDate = today, weekDays = days) }
        loadData()
    }

    fun selectDate(date: LocalDate) {
        _uiState.update { it.copy(selectedDate = date) }
        updateDayClasses(date)
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val profile = repository.getProfile()
                val avatar = if (profile != null && !profile.id.isBlank()) {
                    repository.getAvatarBitmap(profile.id, profile.avatarUpdatedAt)
                } else null

                val enrollments = repository.getActiveEnrollments()
                val sectionIds = enrollments.map { it.sectionId }

                val periodName = enrollments.firstOrNull()?.sections?.courseOfferings?.periods?.name

                val schedules = repository.getSchedulesForSections(sectionIds)
                val teachingMap = repository.getTeachingAssignmentsForSections(sectionIds)
                val sessions = repository.getClassSessionsForSections(sectionIds)
                val records = repository.getAttendanceRecords()
                val activeBlocks = repository.getActiveStudentBlocks()

                allSchedules = schedules
                allSessions = sessions
                allRecords = records

                val cMap = mutableMapOf<String, Pair<String, String>>()
                val tMap = mutableMapOf<String, String>()
                for (enr in enrollments) {
                    val cName = enr.sections?.courseOfferings?.courses?.name ?: "Curso"
                    val sName = enr.sections?.name ?: ""
                    cMap[enr.sectionId] = Pair(cName, sName)
                    val t = teachingMap[enr.sectionId]
                    if (t != null) {
                        tMap[enr.sectionId] = "${t.firstNames} ${t.lastNames}"
                    }
                }
                courseMap = cMap
                teacherMap = tMap

                val statuses = enrollments.map { enr ->
                    val secId = enr.sectionId
                    val cName = cMap[secId]?.first ?: "Curso"
                    val sName = cMap[secId]?.second ?: ""
                    val secRecords = records.filter { it.classSessions?.sectionId == secId }
                    val faltas = secRecords.count { it.status.lowercase() == "falta" }
                    val asistencias = secRecords.count { it.status.lowercase() in listOf("presente", "tardanza", "justificado") }
                    val isBlocked = activeBlocks.any { it.sectionId == secId }

                    val (status, message) = when {
                        faltas >= 3 && isBlocked -> Pair(CourseStatus.RED, "ESTÁS INHABILITADO EN ESTE CURSO")
                        faltas == 2 -> Pair(CourseStatus.YELLOW, "¡ATENCIÓN! Tienes 2 faltas en este curso. Al acumular 3 faltas quedarás inhabilitado")
                        else -> Pair(CourseStatus.GREEN, "HABILITADO")
                    }

                    CourseStatusInfo(
                        sectionId = secId,
                        courseName = cName,
                        sectionName = sName,
                        faltas = faltas,
                        asistencias = asistencias,
                        status = status,
                        message = message
                    )
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        profile = profile,
                        avatarBitmap = avatar,
                        enrollments = enrollments,
                        periodName = periodName,
                        courseStatuses = statuses
                    )
                }

                updateDayClasses(_uiState.value.selectedDate)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Error al cargar datos"
                    )
                }
            }
        }
    }

    private fun updateDayClasses(date: LocalDate) {
        val weekday = date.dayOfWeek.value
        val dateStr = date.toString()

        val dayScheds = allSchedules.filter { it.weekday == weekday }
        val infos = dayScheds.map { sched ->
            val coursePair = courseMap[sched.sectionId] ?: Pair("Curso", "")
            val session = allSessions.find { it.sectionId == sched.sectionId && it.sessionDate == dateStr }
            val record = if (session != null) allRecords.find { it.classSessionId == session.id } else null

            val attendanceStatus = when (record?.status?.lowercase()) {
                "presente" -> "Presente"
                "tardanza" -> "Tardanza"
                "falta" -> "Falta"
                "justificado" -> "Justificado"
                else -> "Sin registrar"
            }

            DayClassInfo(
                schedule = sched,
                courseName = coursePair.first,
                sectionName = coursePair.second,
                teacherName = teacherMap[sched.sectionId],
                session = session,
                attendanceStatus = attendanceStatus
            )
        }.sortedBy { it.schedule.startsAt }

        _uiState.update { it.copy(dayClasses = infos) }
    }
}
