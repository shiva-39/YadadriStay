package com.yadadristay.presentation.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yadadristay.domain.model.BookingDetail
import com.yadadristay.domain.model.Policies
import com.yadadristay.domain.usecase.booking.GetBookingDetailUseCase
import com.yadadristay.domain.usecase.lodge.GetLodgeDetailUseCase
import com.yadadristay.domain.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BookingConfirmationViewModel @Inject constructor(
    private val getBookingDetailUseCase: GetBookingDetailUseCase,
    private val getLodgeDetailUseCase: GetLodgeDetailUseCase,
    private val getProfileUseCase: com.yadadristay.domain.usecase.user.GetProfileUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookingConfirmationUiState())
    val uiState: StateFlow<BookingConfirmationUiState> = _uiState

    fun loadBooking(bookingId: String) {
        _uiState.value = _uiState.value.copy(isLoading = true)

        viewModelScope.launch {
            val result = getBookingDetailUseCase(bookingId)

            _uiState.value = _uiState.value.copy(isLoading = false)

            when (result) {
                is Result.Success -> {
                    val detail = result.data
                    // The stay times come from the lodge policy, not a fixed guess.
                    val policies = when (val lodgeResult = getLodgeDetailUseCase(detail.lodgeId)) {
                        is Result.Success -> lodgeResult.data.policies
                        is Result.Error -> null
                    }
                    _uiState.value = _uiState.value.copy(booking = toConfirmationUiModel(detail, policies))
                }
                is Result.Error -> {
                    _uiState.value = _uiState.value.copy(errorMessage = result.exception.message)
                }
            }
        }
    }

    private fun toConfirmationUiModel(detail: BookingDetail, policies: Policies?): BookingConfirmationUiModel = BookingConfirmationUiModel(
        status = detail.status,
        bookingReference = detail.bookingNumber,
        lodgeName = detail.lodgeName,
        roomType = detail.roomCategoryName,
        checkInDate = detail.checkIn,
        checkInTime = formatPolicyTime(policies?.checkInTime, "12:00 PM"),
        checkOutDate = detail.checkOut,
        checkOutTime = formatPolicyTime(policies?.checkOutTime, "11:00 AM"),
        numberOfGuests = detail.guests,
        numberOfRooms = detail.roomsBooked,
        advancePaid = detail.pricing.advancePaid.toInt(),
        totalAmount = detail.pricing.totalAmount.toInt(),
        // Show the signed-in customer's real address instead of a placeholder.
        confirmationEmail = when (val profile = getProfileUseCase()) {
            is Result.Success -> profile.data.email.orEmpty()
            is Result.Error -> ""
        }
    )

    /** "14:00" -> "2:00 PM"; returns the fallback when the policy time is missing. */
    private fun formatPolicyTime(raw: String?, fallback: String): String {
        if (raw.isNullOrBlank()) return fallback
        val match = Regex("^(\\d{1,2}):(\\d{2})").find(raw.trim()) ?: return fallback
        val hour24 = match.groupValues[1].toIntOrNull() ?: return fallback
        val minute = match.groupValues[2]
        val suffix = if (hour24 >= 12) "PM" else "AM"
        val hour12 = if (hour24 % 12 == 0) 12 else hour24 % 12
        return "$hour12:$minute $suffix"
    }
}

data class BookingConfirmationUiState(
    val booking: BookingConfirmationUiModel? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class BookingConfirmationUiModel(
    val status: com.yadadristay.domain.model.BookingStatus,
    val bookingReference: String,
    val lodgeName: String,
    val roomType: String,
    val checkInDate: String,
    val checkInTime: String,
    val checkOutDate: String,
    val checkOutTime: String,
    val numberOfGuests: Int,
    val numberOfRooms: Int,
    val advancePaid: Int,
    val totalAmount: Int,
    val confirmationEmail: String
)