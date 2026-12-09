package com.yadadristay.presentation.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yadadristay.domain.repository.Notification
import com.yadadristay.domain.usecase.notification.GetNotificationsUseCase
import com.yadadristay.domain.usecase.notification.MarkAllNotificationsReadUseCase
import com.yadadristay.domain.usecase.notification.MarkNotificationReadUseCase
import com.yadadristay.domain.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val getNotificationsUseCase: GetNotificationsUseCase,
    private val markNotificationReadUseCase: MarkNotificationReadUseCase,
    private val markAllReadUseCase: MarkAllNotificationsReadUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState

    init {
        load()
    }

    fun load() {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            val result = getNotificationsUseCase()
            _uiState.value = _uiState.value.copy(isLoading = false)
            when (result) {
                is Result.Success -> _uiState.value = _uiState.value.copy(
                    notifications = result.data.items,
                    errorMessage = null
                )
                is Result.Error -> _uiState.value = _uiState.value.copy(
                    errorMessage = result.exception.message ?: "Could not load notifications"
                )
            }
        }
    }

    fun markRead(notification: Notification) {
        if (notification.isRead) return
        viewModelScope.launch {
            val result = markNotificationReadUseCase(notification.id)
            when (result) {
                is Result.Success -> _uiState.value = _uiState.value.copy(
                    notifications = _uiState.value.notifications.map {
                        if (it.id == notification.id) it.copy(isRead = true) else it
                    }
                )
                // On failure the row stays unread; the content is still shown.
                is Result.Error -> Unit
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            val result = markAllReadUseCase()
            when (result) {
                is Result.Success -> _uiState.value = _uiState.value.copy(
                    notifications = _uiState.value.notifications.map { it.copy(isRead = true) }
                )
                is Result.Error -> _uiState.value = _uiState.value.copy(
                    errorMessage = "Could not mark all notifications as read"
                )
            }
        }
    }
}

data class NotificationsUiState(
    val notifications: List<Notification> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val unreadCount: Int get() = notifications.count { !it.isRead }
}
