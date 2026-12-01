package com.asisqr.ucv.ui.attendance

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.asisqr.ucv.data.remote.AttendanceRecordDto
import com.asisqr.ucv.data.remote.EnrollmentDto
import com.asisqr.ucv.data.repository.StudentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KindAttendanceMetrics(
    val presentCount: Int,
    val tardyCount: Int,
    val absentCount: Int,
    val justifiedCount: Int,
    val closedSessionsCount: Int,
    val percentage: Float?
)

data class CourseAttendanceSummary(
    val sectionId: String,
    val courseName: String,
    val sectionName: String,
    val theory: KindAttendanceMetrics,
    val practice: KindAttendanceMetrics
)

data class CourseAttendanceGroup(
    val sectionId: String,
    val courseName: String,
    val sectionName: String,
    val records: List<AttendanceRecordDto>
)

data class AttendanceUiState(
    val isLoading: Boolean = true,
    val enrollments: List<EnrollmentDto> = emptyList(),
    val attendanceRecords: List<AttendanceRecordDto> = emptyList(),
    val summaries: List<CourseAttendanceSummary> = emptyList(),
    val attendanceGroups: List<CourseAttendanceGroup> = emptyList(),
    val selectedCourseFilter: String? = null,
    val selectedStatusFilter: String? = null,
    val selectedKindFilter: String? = null,
    val errorMessage: String? = null
)

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StudentRepository(application)

    private val _uiState = MutableStateFlow(AttendanceUiState())
    val uiState: StateFlow<AttendanceUiState> = _uiState.asStateFlow()

    init {
        loadAttendanceData()
    }

    fun setCourseFilter(sectionId: String?) {
        _uiState.update { it.copy(selectedCourseFilter = sectionId) }
    }

    fun setStatusFilter(status: String?) {
        _uiState.update { it.copy(selectedStatusFilter = status) }
    }

    fun setKindFilter(kind: String?) {
        _uiState.update { it.copy(selectedKindFilter = kind) }
    }

    fun loadAttendanceData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val enrollments = repository.getActiveEnrollments()
                val sectionIds = enrollments.map { it.sectionId }
                val sessions = repository.getClassSessionsForSections(sectionIds)
                val records = repository.getAttendanceRecords()

                val summaries = mutableListOf<CourseAttendanceSummary>()
                val groups = mutableListOf<CourseAttendanceGroup>()

                for (enrollment in enrollments) {
                    val secId = enrollment.sectionId
                    val courseName = enrollment.sections?.courseOfferings?.courses?.name ?: "Curso"
                    val sectionName = enrollment.sections?.name ?: ""

                    val secSessions = sessions.filter { it.sectionId == secId }
                    val secRecords = records.filter { it.classSessions?.sectionId == secId }.sortedByDescending { it.registeredAt }

                    groups.add(
                        CourseAttendanceGroup(
                            sectionId = secId,
                            courseName = courseName,
                            sectionName = sectionName,
                            records = secRecords
                        )
                    )

                    // Theory
                    val theorySessions = secSessions.filter { it.kind.lowercase() == "teoria" }
                    val theoryClosed = theorySessions.filter { it.status == "cerrada" }.size
                    val theoryRecords = secRecords.filter { it.classSessions?.kind?.lowercase() == "teoria" }
                    val tPresent = theoryRecords.count { it.status == "presente" }
                    val tTardy = theoryRecords.count { it.status == "tardanza" }
                    val tAbsent = theoryRecords.count { it.status == "falta" }
                    val tJustified = theoryRecords.count { it.status == "justificado" }
                    val tPercentage = if (theoryClosed > 0) (tPresent.toFloat() / theoryClosed.toFloat()) * 100f else null

                    // Practice
                    val practiceSessions = secSessions.filter { it.kind.lowercase() == "practica" }
                    val practiceClosed = practiceSessions.filter { it.status == "cerrada" }.size
                    val practiceRecords = secRecords.filter { it.classSessions?.kind?.lowercase() == "practica" }
                    val pPresent = practiceRecords.count { it.status == "presente" }
                    val pTardy = practiceRecords.count { it.status == "tardanza" }
                    val pAbsent = practiceRecords.count { it.status == "falta" }
                    val pJustified = practiceRecords.count { it.status == "justificado" }
                    val pPercentage = if (practiceClosed > 0) (pPresent.toFloat() / practiceClosed.toFloat()) * 100f else null

                    summaries.add(
                        CourseAttendanceSummary(
                            sectionId = secId,
                            courseName = courseName,
                            sectionName = sectionName,
                            theory = KindAttendanceMetrics(tPresent, tTardy, tAbsent, tJustified, theoryClosed, tPercentage),
                            practice = KindAttendanceMetrics(pPresent, pTardy, pAbsent, pJustified, practiceClosed, pPercentage)
                        )
                    )
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        enrollments = enrollments,
                        attendanceRecords = records,
                        summaries = summaries,
                        attendanceGroups = groups
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Error al cargar asistencia"
                    )
                }
            }
        }
    }
}
