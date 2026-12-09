package com.yadadristay.presentation.transport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yadadristay.domain.model.TransportRequest
import com.yadadristay.domain.usecase.transport.CreateTransportRequestUseCase
import com.yadadristay.domain.usecase.user.GetProfileUseCase
import com.yadadristay.domain.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

/**
 * The backend only accepts the vehicle values `auto`, `car`, `van` and `any`
 * (see the TransportRequest model), so the picker offers exactly those and
 * keeps the label separate from the value that is sent.
 */
data class VehicleOption(val label: String, val apiValue: String, val icon: String)

@HiltViewModel
class TransportBookingViewModel @Inject constructor(
    private val createTransportRequestUseCase: CreateTransportRequestUseCase,
    private val getProfileUseCase: GetProfileUseCase
) : ViewModel() {

    val vehicleOptions = listOf(
        VehicleOption("Auto", "auto", "🛺"),
        VehicleOption("Car", "car", "🚗"),
        VehicleOption("Van", "van", "🚐"),
        VehicleOption("Any", "any", "🚕")
    )

    private val _uiState = MutableStateFlow(
        TransportBookingUiState(
            contactPhone = when (val profile = getProfileUseCase()) {
                is Result.Success -> profile.data.phone
                is Result.Error -> ""
            },
            travelDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(
                Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 1) }.time
            )
        )
    )
    val uiState: StateFlow<TransportBookingUiState> = _uiState

    fun selectVehicle(option: VehicleOption) { _uiState.value = _uiState.value.copy(vehicle = option) }
    fun setPickup(value: String) { _uiState.value = _uiState.value.copy(pickup = value, errorMessage = null) }
    fun setDestination(value: String) { _uiState.value = _uiState.value.copy(destination = value, errorMessage = null) }
    fun setTravelDate(value: String) { _uiState.value = _uiState.value.copy(travelDate = value, errorMessage = null) }
    fun setTravelTime(value: String) { _uiState.value = _uiState.value.copy(travelTime = value, errorMessage = null) }
    fun setPassengers(value: Int) { _uiState.value = _uiState.value.copy(passengers = value.coerceIn(1, 12)) }
    fun setContactPhone(value: String) { _uiState.value = _uiState.value.copy(contactPhone = value, errorMessage = null) }
    fun setNotes(value: String) { _uiState.value = _uiState.value.copy(notes = value) }

    fun submit() {
        val state = _uiState.value
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { isLenient = false }
        val validationError = when {
            state.pickup.isBlank() -> "Enter a pickup location"
            state.destination.isBlank() -> "Enter a destination"
            state.contactPhone.length < 10 -> "Enter a contact number"
            !state.travelTime.matches(Regex("^([01]?\\d|2[0-3]):[0-5]\\d$")) -> "Use a 24-hour time like 10:30"
            runCatching { dateFormat.parse("${state.travelDate} ${state.travelTime}") }.getOrNull() == null ->
                "Use a date like 2026-12-06"
            else -> null
        }
        if (validationError != null) {
            _uiState.value = state.copy(errorMessage = validationError)
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, errorMessage = null)
            val result = createTransportRequestUseCase(
                TransportRequest(
                    vehicleType = state.vehicle.apiValue,
                    passengers = state.passengers,
                    pickupLocation = state.pickup.trim(),
                    destination = state.destination.trim(),
                    travelTime = "${state.travelDate.trim()}T${state.travelTime.trim()}:00",
                    contactPhone = state.contactPhone.trim(),
                    specialInstructions = state.notes.trim().ifBlank { null }
                )
            )
            _uiState.value = _uiState.value.copy(isSubmitting = false)
            when (result) {
                is Result.Success -> _uiState.value = _uiState.value.copy(
                    createdReference = result.data.requestId.ifBlank { "submitted" }
                )
                is Result.Error -> _uiState.value = _uiState.value.copy(errorMessage = result.exception.message)
            }
        }
    }
}

data class TransportBookingUiState(
    val vehicle: VehicleOption = VehicleOption("Auto", "auto", "🛺"),
    val pickup: String = "Yadadri Temple",
    val destination: String = "Yadagirigutta Bus Stand",
    val passengers: Int = 2,
    val travelDate: String = "",
    val travelTime: String = "10:00",
    val contactPhone: String = "",
    val notes: String = "",
    val isSubmitting: Boolean = false,
    val createdReference: String? = null,
    val errorMessage: String? = null
)
