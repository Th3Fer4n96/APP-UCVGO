package com.asisqr.ucv.ui.course

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.asisqr.ucv.data.remote.AttendanceRecordDto
import com.asisqr.ucv.data.remote.EnrollmentDto
import com.asisqr.ucv.data.remote.ScheduleDto
import com.asisqr.ucv.data.repository.StudentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CourseDetailUiState(
    val isLoading: Boolean = true,
    val enrollment: EnrollmentDto? = null,
    val teacherName: String? = null,
    val schedules: List<ScheduleDto> = emptyList(),
    val attendanceRecords: List<AttendanceRecordDto> = emptyList(),
    val errorMessage: String? = null
)

class CourseDetailViewModel(application: Application, private val sectionId: String) : AndroidViewModel(application) {
    private val repository = StudentRepository(application)

    private val _uiState = MutableStateFlow(CourseDetailUiState())
    val uiState: StateFlow<CourseDetailUiState> = _uiState.asStateFlow()

    init {
        loadCourseDetail()
    }

    fun loadCourseDetail() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val enrollments = repository.getActiveEnrollments()
                val enrollment = enrollments.find { it.sectionId == sectionId }

                val schedules = repository.getSchedulesForSections(listOf(sectionId))
                val teachingMap = repository.getTeachingAssignmentsForSections(listOf(sectionId))
                val teacher = teachingMap[sectionId]
                val teacherName = if (teacher != null) "${teacher.firstNames} ${teacher.lastNames}" else null

                val allAttendance = repository.getAttendanceRecords()
                val sectionAttendance = allAttendance.filter { record ->
                    record.classSessions?.sectionId == sectionId
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        enrollment = enrollment,
                        teacherName = teacherName,
                        schedules = schedules,
                        attendanceRecords = sectionAttendance
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Error al cargar detalle del curso"
                    )
                }
            }
        }
    }
}
