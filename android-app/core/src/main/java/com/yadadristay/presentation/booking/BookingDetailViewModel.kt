package com.yadadristay.presentation.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yadadristay.domain.model.BookingDetail
import com.yadadristay.domain.model.BookingStatus
import com.yadadristay.domain.usecase.booking.GetBookingDetailUseCase
import com.yadadristay.domain.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Loads one booking for the read-only booking detail screen.
 */
@HiltViewModel
class BookingDetailViewModel @Inject constructor(
    private val getBookingDetailUseCase: GetBookingDetailUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookingDetailUiState())
    val uiState: StateFlow<BookingDetailUiState> = _uiState

    fun loadBooking(bookingId: String) {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

        viewModelScope.launch {
            val result = getBookingDetailUseCase(bookingId)

            _uiState.value = _uiState.value.copy(isLoading = false)

            when (result) {
                is Result.Success -> {
                    _uiState.value = _uiState.value.copy(booking = toUiModel(result.data))
                }
                is Result.Error -> {
                    _uiState.value = _uiState.value.copy(errorMessage = result.exception.message)
                }
            }
        }
    }

    private fun toUiModel(detail: BookingDetail): BookingDetailUiModel = BookingDetailUiModel(
        bookingId = detail.id,
        bookingReference = detail.bookingNumber,
        lodgeName = detail.lodgeName,
        lodgeAddress = detail.lodgeAddress,
        roomType = detail.roomCategoryName,
        checkInDate = detail.checkIn,
        checkOutDate = detail.checkOut,
        nights = detail.nights,
        guests = detail.guests,
        rooms = detail.roomsBooked,
        status = detail.status,
        roomCharges = detail.pricing.basePrice.toInt(),
        taxAmount = detail.pricing.taxAmount.toInt(),
        serviceCharge = detail.pricing.serviceChargeAmount.toInt(),
        totalAmount = detail.pricing.totalAmount.toInt(),
        advancePaid = detail.pricing.advancePaid.toInt(),
        balanceAmount = detail.pricing.balanceAmount.toInt(),
        paymentMethod = detail.payment?.paymentMethod,
        paymentStatus = detail.payment?.status,
        paidAt = detail.payment?.paidAt,
        specialRequests = detail.specialRequests?.takeIf { it.isNotBlank() },
        bookedOn = detail.createdAt,
        cancelledAt = detail.cancelledAt,
        cancellationReason = detail.cancellationReason
    )
}

data class BookingDetailUiState(
    val booking: BookingDetailUiModel? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class BookingDetailUiModel(
    val bookingId: String,
    val bookingReference: String,
    val lodgeName: String,
    val lodgeAddress: String,
    val roomType: String,
    val checkInDate: String,
    val checkOutDate: String,
    val nights: Int,
    val guests: Int,
    val rooms: Int,
    val status: BookingStatus,
    val roomCharges: Int,
    val taxAmount: Int,
    val serviceCharge: Int,
    val totalAmount: Int,
    val advancePaid: Int,
    val balanceAmount: Int,
    val paymentMethod: String?,
    val paymentStatus: String?,
    val paidAt: String?,
    val specialRequests: String?,
    val bookedOn: String,
    val cancelledAt: String?,
    val cancellationReason: String?
) {
    /** The advance is not paid yet, so the user can still complete the payment. */
    val needsPayment: Boolean
        get() = status == BookingStatus.PENDING_PAYMENT || status == BookingStatus.PENDING_VERIFICATION
}
