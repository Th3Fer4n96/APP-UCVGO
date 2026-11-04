package com.asisqr.ucv.ui.courses

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.asisqr.ucv.data.remote.EnrollmentDto
import com.asisqr.ucv.data.remote.TeacherNameDto
import com.asisqr.ucv.data.repository.StudentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CourseItemState(
    val enrollment: EnrollmentDto,
    val teacherName: TeacherNameDto?
)

data class CoursesUiState(
    val isLoading: Boolean = true,
    val courses: List<CourseItemState> = emptyList(),
    val searchQuery: String = "",
    val periodName: String? = null,
    val errorMessage: String? = null
)

class CoursesViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StudentRepository(application)
    private val _uiState = MutableStateFlow(CoursesUiState())
    val uiState: StateFlow<CoursesUiState> = _uiState.asStateFlow()

    private var allCourses: List<CourseItemState> = emptyList()

    init {
        loadCourses()
    }

    fun setSearchQuery(query: String) {
        _uiState.update { state ->
            val filtered = if (query.isBlank()) {
                allCourses
            } else {
                allCourses.filter { item ->
                    val cName = item.enrollment.sections?.courseOfferings?.courses?.name ?: ""
                    val tName = item.teacherName?.let { "${it.firstNames} ${it.lastNames}" } ?: ""
                    cName.contains(query, ignoreCase = true) || tName.contains(query, ignoreCase = true)
                }
            }
            state.copy(searchQuery = query, courses = filtered)
        }
    }

    fun loadCourses() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val enrollments = repository.getActiveEnrollments()
                val sectionIds = enrollments.map { it.sectionId }
                val teachingMap = repository.getTeachingAssignmentsForSections(sectionIds)
                val periodName = enrollments.firstOrNull()?.sections?.courseOfferings?.periods?.name

                val items = enrollments.map { enr ->
                    CourseItemState(
                        enrollment = enr,
                        teacherName = teachingMap[enr.sectionId]
                    )
                }
                allCourses = items
                _uiState.update { it.copy(isLoading = false, courses = items, periodName = periodName) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Error al cargar cursos") }
            }
        }
    }
}
