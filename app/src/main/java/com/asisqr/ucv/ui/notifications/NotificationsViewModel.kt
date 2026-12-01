package com.asisqr.ucv.ui.notifications

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.asisqr.ucv.data.repository.NotificationItem
import com.asisqr.ucv.data.repository.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class NotificationsUiState(
    val items: List<NotificationItem> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
) {
    val unreadCount: Int
        get() = items.count { it.dto.readAt == null }
}

class NotificationsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NotificationRepository(application)

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null) }
            try {
                val list = repository.getNotifications()
                _uiState.update { it.copy(loading = false, items = list) }
            } catch (e: Exception) {
                _uiState.update { it.copy(loading = false, error = "No se pudieron cargar las notificaciones") }
            }
        }
    }

    fun markRead(id: String) {
        viewModelScope.launch {
            val nowStr = ZonedDateTime.now(ZoneId.of("America/Lima"))
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

            _uiState.update { state ->
                val updatedItems = state.items.map { item ->
                    if (item.dto.id == id && item.dto.readAt == null) {
                        item.copy(dto = item.dto.copy(readAt = nowStr))
                    } else {
                        item
                    }
                }
                state.copy(items = updatedItems)
            }

            repository.markRead(id)
        }
    }

    fun markUnread(id: String) {
        viewModelScope.launch {
            _uiState.update { state ->
                val updatedItems = state.items.map { item ->
                    if (item.dto.id == id) {
                        item.copy(dto = item.dto.copy(readAt = null))
                    } else {
                        item
                    }
                }
                state.copy(items = updatedItems)
            }

            repository.markUnread(id)
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(items = state.items.filter { it.dto.id != id })
            }
            repository.deleteNotification(id)
        }
    }

    fun deleteAllNotifications() {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(items = emptyList())
            }
            repository.deleteAllNotifications()
        }
    }
}
