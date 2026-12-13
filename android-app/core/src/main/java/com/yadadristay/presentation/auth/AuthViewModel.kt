package com.yadadristay.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yadadristay.domain.repository.AuthRepository
import com.yadadristay.domain.repository.AuthState
import com.yadadristay.domain.repository.NotRegisteredException
import com.yadadristay.domain.usecase.auth.SendOtpUseCase
import com.yadadristay.domain.usecase.auth.VerifyOtpUseCase
import com.yadadristay.domain.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Login and registration for customers: a mobile number and a 6 digit OTP.
 * No password is needed.
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val sendOtpUseCase: SendOtpUseCase,
    private val verifyOtpUseCase: VerifyOtpUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState

    val authState = authRepository.observeAuthState()
        .distinctUntilChanged()

    fun onPhoneChange(value: String) {
        val digits = value.filter { it.isDigit() }.take(10)
        _uiState.value = _uiState.value.copy(
            phone = digits,
            phoneError = null,
            errorMessage = null,
            isNotRegistered = false
        )
    }

    fun onOtpChange(value: String) {
        _uiState.value = _uiState.value.copy(
            otp = value.filter { it.isDigit() }.take(6),
            otpError = null,
            errorMessage = null
        )
    }

    fun onFullNameChange(value: String) {
        _uiState.value = _uiState.value.copy(fullName = value, fullNameError = null, errorMessage = null)
    }

    /** Sends the code. purpose is "login" or "register". */
    fun sendOtp(purpose: String = _uiState.value.purpose) {
        val phone = _uiState.value.phone
        if (phone.length != 10) {
            _uiState.value = _uiState.value.copy(phoneError = "Enter your 10 digit mobile number")
            return
        }
        if (purpose == "register" && _uiState.value.fullName.trim().length < 2) {
            _uiState.value = _uiState.value.copy(fullNameError = "Enter your full name")
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, purpose = purpose, errorMessage = null)

        viewModelScope.launch {
            when (val result = sendOtpUseCase(phone, purpose)) {
                is Result.Success -> {
                    setState {
                        copy(
                            isLoading = false,
                            step = AuthStep.Otp,
                            otp = "",
                            isNotRegistered = false,
                            infoMessage = if (result.data.smsSent) {
                                "OTP sent to +91 $phone"
                            } else {
                                "Development mode: the OTP is shown below."
                            },
                            devCode = result.data.devCode,
                            resendInSeconds = result.data.resendAfterSeconds
                        )
                    }
                    startResendTimer()
                }
                is Result.Error -> {
                    val notRegistered = result.exception is NotRegisteredException
                    setState {
                        copy(
                            isLoading = false,
                            isNotRegistered = notRegistered,
                            errorMessage = if (notRegistered) result.exception.message
                            else result.exception.message ?: "Could not send the OTP. Please try again."
                        )
                    }
                }
            }
        }
    }

    fun verifyOtp() {
        val state = _uiState.value
        if (state.otp.length != 6) {
            _uiState.value = state.copy(otpError = "Enter the 6 digit OTP")
            return
        }

        _uiState.value = state.copy(isLoading = true, errorMessage = null)

        viewModelScope.launch {
            val result = verifyOtpUseCase(
                phone = state.phone,
                otp = state.otp,
                purpose = state.purpose,
                fullName = state.fullName.takeIf { state.purpose == "register" }
            )
            when (result) {
                is Result.Success -> setState {
                    copy(isLoading = false, infoMessage = null, devCode = null)
                }
                is Result.Error -> {
                    val notRegistered = result.exception is NotRegisteredException
                    setState {
                        copy(
                            isLoading = false,
                            otpError = result.exception.message,
                            isNotRegistered = notRegistered
                        )
                    }
                }
            }
        }
    }

    /** Clears the "number not registered" message so the user can act on it. */
    fun dismissNotRegistered() {
        _uiState.value = _uiState.value.copy(isNotRegistered = false)
    }

    /** Back to the mobile number step, for example to correct the number. */
    fun changeNumber() {
        _uiState.value = _uiState.value.copy(
            step = AuthStep.Phone,
            otp = "",
            otpError = null,
            errorMessage = null,
            infoMessage = null,
            devCode = null,
            resendInSeconds = 0
        )
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    private fun startResendTimer() {
        viewModelScope.launch {
            while (_uiState.value.resendInSeconds > 0) {
                delay(1000)
                setState { copy(resendInSeconds = (resendInSeconds - 1).coerceAtLeast(0)) }
            }
        }
    }

    private inline fun setState(block: AuthUiState.() -> AuthUiState) {
        _uiState.value = _uiState.value.block()
    }
}

enum class AuthStep { Phone, Otp }

data class AuthUiState(
    var phone: String = "",
    var phoneError: String? = null,
    var otp: String = "",
    var otpError: String? = null,
    var fullName: String = "",
    var fullNameError: String? = null,
    var step: AuthStep = AuthStep.Phone,
    var purpose: String = "login",
    var isNotRegistered: Boolean = false,
    var isLoading: Boolean = false,
    var errorMessage: String? = null,
    var infoMessage: String? = null,
    var resendInSeconds: Int = 0,
    var devCode: String? = null
) {
    val canSendOtp: Boolean
        get() = phone.length == 10 && !isLoading

    val canVerify: Boolean
        get() = otp.length == 6 && !isLoading && (purpose != "register" || fullName.trim().length >= 2)
}
