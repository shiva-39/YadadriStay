package com.yadadristay.presentation.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yadadristay.domain.model.PaymentOptions
import com.yadadristay.domain.usecase.booking.GetPaymentOptionsUseCase
import com.yadadristay.domain.usecase.booking.InitiatePaymentUseCase
import com.yadadristay.domain.usecase.booking.PaymentMethod
import com.yadadristay.domain.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val getPaymentOptionsUseCase: GetPaymentOptionsUseCase,
    private val initiatePaymentUseCase: InitiatePaymentUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState: StateFlow<PaymentUiState> = _uiState

    fun loadPaymentOptions(bookingId: String) {
        // Keep the booking id: it is required to submit the payment afterwards.
        _uiState.value = _uiState.value.copy(bookingId = bookingId, isLoading = true, errorMessage = null)

        viewModelScope.launch {
            val result = getPaymentOptionsUseCase(bookingId)

            _uiState.value = _uiState.value.copy(isLoading = false)

            when (result) {
                is Result.Success -> {
                    _uiState.value = _uiState.value.copy(
                        paymentOptions = toPaymentOptionsUiModel(result.data),
                        upiQRCode = result.data.qrCodeUrl,
                        upiId = _uiState.value.upiId.ifBlank { result.data.upiId }
                    )
                }
                is Result.Error -> {
                    _uiState.value = _uiState.value.copy(errorMessage = result.exception.message)
                }
            }
        }
    }

    fun selectPaymentMethod(method: com.yadadristay.presentation.booking.PaymentMethod) {
        _uiState.value = _uiState.value.copy(selectedPaymentMethod = method, errorMessage = null)
    }

    fun onUpiIdChange(value: String) {
        _uiState.value = _uiState.value.copy(upiId = value, errorMessage = null)
    }

    fun onTransactionRefChange(value: String) {
        _uiState.value = _uiState.value.copy(transactionRef = value, errorMessage = null)
    }

    fun onScreenshotSelected(path: String) {
        _uiState.value = _uiState.value.copy(screenshotPath = path, errorMessage = null)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun initiatePayment() {
        val state = _uiState.value
        val options = state.paymentOptions ?: return
        val bookingId = state.bookingId ?: return

        // The API rejects a payment without the payer's UPI details and proof.
        if (state.upiId.isBlank()) {
            _uiState.value = state.copy(errorMessage = "Enter the UPI ID you paid from")
            return
        }
        if (state.transactionRef.isBlank()) {
            _uiState.value = state.copy(errorMessage = "Enter the UPI transaction reference")
            return
        }
        if (state.screenshotPath.isNullOrBlank()) {
            _uiState.value = state.copy(errorMessage = "Attach the payment screenshot")
            return
        }

        _uiState.value = state.copy(isProcessing = true, errorMessage = null)

        viewModelScope.launch {
            val domainMethod = toDomainPaymentMethod(state.selectedPaymentMethod)
            val result = initiatePaymentUseCase(
                bookingId = bookingId,
                paymentMethod = domainMethod,
                amount = options.advanceAmount.toDouble(),
                upiId = state.upiId,
                transactionId = state.transactionRef,
                screenshot = state.screenshotPath
            )

            _uiState.value = _uiState.value.copy(isProcessing = false)

            when (result) {
                is Result.Success -> {
                    _uiState.value = _uiState.value.copy(
                        paymentSubmitted = true,
                        successMessage = "Payment submitted. It will be verified by the lodge owner."
                    )
                }
                is Result.Error -> {
                    _uiState.value = _uiState.value.copy(errorMessage = result.exception.message)
                }
            }
        }
    }

    private fun toDomainPaymentMethod(ui: com.yadadristay.presentation.booking.PaymentMethod): PaymentMethod = when (ui) {
        com.yadadristay.presentation.booking.PaymentMethod.UPI -> PaymentMethod.UPI
        com.yadadristay.presentation.booking.PaymentMethod.CARD -> PaymentMethod.CARD
        com.yadadristay.presentation.booking.PaymentMethod.NET_BANKING -> PaymentMethod.NET_BANKING
        com.yadadristay.presentation.booking.PaymentMethod.WALLET -> PaymentMethod.WALLET
    }

    private fun toPaymentOptionsUiModel(options: PaymentOptions): PaymentOptionsUiModel = PaymentOptionsUiModel(
        totalAmount = options.totalAmount,
        advanceAmount = options.advanceAmount,
        upiId = options.upiId,
        qrCodeUrl = options.qrCodeUrl,
        upiApps = options.upiApps.map { UpiAppUiModel(it.name, it.icon) }
    )
}

data class PaymentUiState(
    val paymentOptions: PaymentOptionsUiModel? = null,
    val selectedPaymentMethod: com.yadadristay.presentation.booking.PaymentMethod = com.yadadristay.presentation.booking.PaymentMethod.UPI,
    val upiQRCode: String? = null,
    val isLoading: Boolean = false,
    val isProcessing: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val paymentSubmitted: Boolean = false,
    val bookingId: String? = null,
    val upiId: String = "",
    val transactionRef: String = "",
    val screenshotPath: String? = null
)

data class PaymentOptionsUiModel(
    val totalAmount: Int,
    val advanceAmount: Int = 0,
    val upiId: String = "",
    val qrCodeUrl: String = "",
    val upiApps: List<UpiAppUiModel> = listOf(
        UpiAppUiModel("GPay", "🇮🇳"),
        UpiAppUiModel("PhonePe", "📱"),
        UpiAppUiModel("Paytm", "💰"),
        UpiAppUiModel("BHIM", "🏺")
    )
)

data class UpiAppUiModel(
    val name: String,
    val icon: String
)

enum class PaymentMethod {
    UPI,
    CARD,
    NET_BANKING,
    WALLET;

    val displayName: String
        get() = when (this) {
            UPI -> "UPI"
            CARD -> "Card"
            NET_BANKING -> "Net Banking"
            WALLET -> "Wallet"
        }
}
