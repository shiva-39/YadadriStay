package com.yadadristay.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yadadristay.domain.usecase.user.ChangePasswordUseCase
import com.yadadristay.domain.usecase.user.GetProfileUseCase
import com.yadadristay.domain.usecase.user.UpdateProfileUseCase
import com.yadadristay.domain.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val getProfileUseCase: GetProfileUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState

    init {
        when (val result = getProfileUseCase()) {
            is Result.Success -> _uiState.value = _uiState.value.copy(
                fullName = result.data.fullName,
                email = result.data.email ?: "",
                phone = result.data.phone
            )
            is Result.Error -> Unit
        }
    }

    fun setFullName(value: String) { _uiState.value = _uiState.value.copy(fullName = value, errorMessage = null) }
    fun setEmail(value: String) { _uiState.value = _uiState.value.copy(email = value, errorMessage = null) }

    fun save() {
        val state = _uiState.value
        if (state.fullName.isBlank()) {
            _uiState.value = state.copy(errorMessage = "Name cannot be empty")
            return
        }
        if (state.email.isNotBlank() && !state.email.contains("@")) {
            _uiState.value = state.copy(errorMessage = "Enter a valid email address")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null)
            val result = updateProfileUseCase(
                state.fullName.trim(),
                state.email.trim().ifBlank { null }
            )
            _uiState.value = _uiState.value.copy(isSaving = false)
            when (result) {
                is Result.Success -> _uiState.value = _uiState.value.copy(saved = true)
                is Result.Error -> _uiState.value = _uiState.value.copy(errorMessage = result.exception.message)
            }
        }
    }
}

data class EditProfileUiState(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class ChangePasswordViewModel @Inject constructor(
    private val changePasswordUseCase: ChangePasswordUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChangePasswordUiState())
    val uiState: StateFlow<ChangePasswordUiState> = _uiState

    fun setCurrentPassword(value: String) { _uiState.value = _uiState.value.copy(currentPassword = value, errorMessage = null) }
    fun setNewPassword(value: String) { _uiState.value = _uiState.value.copy(newPassword = value, errorMessage = null) }
    fun setConfirmPassword(value: String) { _uiState.value = _uiState.value.copy(confirmPassword = value, errorMessage = null) }

    fun submit() {
        val state = _uiState.value
        val validationError = when {
            state.currentPassword.isBlank() -> "Enter your current password"
            state.newPassword.length < 8 -> "New password must be at least 8 characters"
            state.newPassword != state.confirmPassword -> "New passwords do not match"
            else -> null
        }
        if (validationError != null) {
            _uiState.value = state.copy(errorMessage = validationError)
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null)
            val result = changePasswordUseCase(state.currentPassword, state.newPassword)
            _uiState.value = _uiState.value.copy(isSaving = false)
            when (result) {
                is Result.Success -> _uiState.value = _uiState.value.copy(changed = true)
                is Result.Error -> _uiState.value = _uiState.value.copy(errorMessage = result.exception.message)
            }
        }
    }
}

data class ChangePasswordUiState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val isSaving: Boolean = false,
    val changed: Boolean = false,
    val errorMessage: String? = null
)
