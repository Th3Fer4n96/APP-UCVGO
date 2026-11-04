package com.asisqr.ucv.ui.schedule

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.asisqr.ucv.data.remote.EnrollmentDto
import com.asisqr.ucv.data.repository.StudentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class ScheduleItem(
    val scheduleId: String,
    val sectionId: String,
    val courseName: String,
    val courseCode: String,
    val sectionName: String,
    val weekday: Int,
    val startsAt: String,
    val endsAt: String,
    val room: String?,
    val teacherName: String?,
    val kind: String
)

data class ScheduleUiState(
    val isLoading: Boolean = true,
    val selectedDayOfWeek: Int = 1,
    val scheduleItems: List<ScheduleItem> = emptyList(),
    val enrollments: List<EnrollmentDto> = emptyList(),
    val errorMessage: String? = null
)

class ScheduleViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StudentRepository(application)

    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    init {
        val currentDay = LocalDate.now(ZoneId.of("America/Lima")).dayOfWeek.value
        _uiState.update { it.copy(selectedDayOfWeek = if (currentDay in 1..7) currentDay else 1) }
        loadSchedules()
    }

    fun selectDay(weekday: Int) {
        _uiState.update { it.copy(selectedDayOfWeek = weekday) }
    }

    fun loadSchedules() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val enrollments = repository.getActiveEnrollments()
                val sectionIds = enrollments.map { it.sectionId }.distinct()

                val rawSchedules = repository.getSchedulesForSections(sectionIds)
                val teachingMap = repository.getTeachingAssignmentsForSections(sectionIds)

                val items = mutableListOf<ScheduleItem>()
                for (schedule in rawSchedules) {
                    val enrollment = enrollments.find { it.sectionId == schedule.sectionId }
                    val course = enrollment?.sections?.courseOfferings?.courses
                    val section = enrollment?.sections
                    val teacher = teachingMap[schedule.sectionId]
                    val teacherName = if (teacher != null) "${teacher.firstNames} ${teacher.lastNames}" else null

                    items.add(
                        ScheduleItem(
                            scheduleId = schedule.id,
                            sectionId = schedule.sectionId,
                            courseName = course?.name ?: "Curso",
                            courseCode = course?.code ?: "",
                            sectionName = section?.name ?: "",
                            weekday = schedule.weekday,
                            startsAt = schedule.startsAt,
                            endsAt = schedule.endsAt,
                            room = schedule.room,
                            teacherName = teacherName,
                            kind = schedule.kind
                        )
                    )
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        scheduleItems = items,
                        enrollments = enrollments
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Error al cargar horarios"
                    )
                }
            }
        }
    }
}
