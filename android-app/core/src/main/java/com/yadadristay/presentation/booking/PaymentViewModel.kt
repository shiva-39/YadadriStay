package com.yadadristay.presentation.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yadadristay.domain.model.PaymentOptions
import com.yadadristay.domain.usecase.booking.ConfirmGatewayPaymentUseCase
import com.yadadristay.domain.usecase.booking.CreateGatewayOrderUseCase
import com.yadadristay.domain.usecase.booking.GetGatewayStatusUseCase
import com.yadadristay.domain.usecase.booking.GetPaymentOptionsUseCase
import com.yadadristay.domain.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Drives the gateway payment:
 * 1. create the order on the server,
 * 2. open the checkout,
 * 3. confirm the signed result,
 * 4. poll the booking until the server says paid or failed.
 */
@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val getPaymentOptionsUseCase: GetPaymentOptionsUseCase,
    private val createGatewayOrderUseCase: CreateGatewayOrderUseCase,
    private val confirmGatewayPaymentUseCase: ConfirmGatewayPaymentUseCase,
    private val getGatewayStatusUseCase: GetGatewayStatusUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState: StateFlow<PaymentUiState> = _uiState

    fun loadPaymentOptions(bookingId: String) {
        _uiState.value = _uiState.value.copy(bookingId = bookingId, isLoading = true, errorMessage = null)

        viewModelScope.launch {
            val result = getPaymentOptionsUseCase(bookingId)
            _uiState.value = _uiState.value.copy(isLoading = false)

            when (result) {
                is Result.Success -> {
                    _uiState.value = _uiState.value.copy(
                        paymentOptions = toPaymentOptionsUiModel(result.data),
                        upiId = result.data.upiId
                    )
                    // A payment may already be complete, for example after a webhook.
                    // Only a paid result matters here; an unpaid booking is not a failure.
                    refreshStatus(attempts = 1, delayMs = 0, quiet = true)
                }
                is Result.Error -> {
                    _uiState.value = _uiState.value.copy(errorMessage = result.exception.message)
                }
            }
        }
    }

    /** Creates the order and hands the checkout details to the screen. */
    fun startGatewayPayment() {
        val state = _uiState.value
        val bookingId = state.bookingId ?: return
        if (state.isProcessing) return

        _uiState.value = state.copy(
            isProcessing = true,
            errorMessage = null,
            statusMessage = "Creating your payment order..."
        )

        viewModelScope.launch {
            when (val result = createGatewayOrderUseCase(bookingId)) {
                is Result.Success -> {
                    val order = result.data
                    if (order.keyId.isBlank() || order.orderId.isBlank()) {
                        _uiState.value = _uiState.value.copy(
                            isProcessing = false,
                            statusMessage = null,
                            errorMessage = "The payment gateway is not ready yet. Please try again later."
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isProcessing = false,
                            statusMessage = null,
                            checkout = GatewayCheckoutUiModel(
                                keyId = order.keyId,
                                orderId = order.orderId,
                                amountPaise = order.amountPaise,
                                currency = order.currency,
                                customerName = order.customerName,
                                customerContact = order.customerContact,
                                description = "Advance for booking"
                            )
                        )
                    }
                }
                is Result.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        statusMessage = null,
                        errorMessage = result.exception.message
                            ?: "The payment gateway is not active. Please try again later."
                    )
                }
            }
        }
    }

    /** The screen has opened the checkout, so the request is used up. */
    fun onCheckoutOpened() {
        _uiState.value = _uiState.value.copy(checkout = null)
    }

    /** The checkout returned a signed result: confirm it on the server. */
    fun onCheckoutSuccess(paymentId: String?, orderId: String?, signature: String?) {
        val bookingId = _uiState.value.bookingId

        if (paymentId.isNullOrBlank() || orderId.isNullOrBlank() || signature.isNullOrBlank()) {
            // No signed result: ask the server for the truth instead of guessing.
            _uiState.value = _uiState.value.copy(
                isProcessing = true,
                errorMessage = null,
                statusMessage = "Checking your payment..."
            )
            viewModelScope.launch { refreshStatus(attempts = 8) }
            return
        }

        _uiState.value = _uiState.value.copy(
            isProcessing = true,
            errorMessage = null,
            statusMessage = "Checking your payment..."
        )

        viewModelScope.launch {
            if (bookingId == null) {
                _uiState.value = _uiState.value.copy(isProcessing = false, statusMessage = null)
                return@launch
            }
            when (val result = confirmGatewayPaymentUseCase(orderId, paymentId, signature)) {
                is Result.Success -> {
                    if (result.data.paid) {
                        markPaid()
                    } else {
                        refreshStatus(attempts = 8)
                    }
                }
                is Result.Error -> {
                    // The webhook may still confirm it, so check the booking before failing.
                    refreshStatus(attempts = 8, fallbackMessage = result.exception.message)
                }
            }
        }
    }

    /** The checkout closed with an error or the customer left it. */
    fun onCheckoutFailed(description: String?) {
        _uiState.value = _uiState.value.copy(
            isProcessing = true,
            statusMessage = "Checking your payment..."
        )
        viewModelScope.launch {
            refreshStatus(
                attempts = 6,
                fallbackMessage = description?.takeIf { it.isNotBlank() }
                    ?: "Payment was not completed. No money was taken. Please try again."
            )
        }
    }

    /** Waits for the server to report the final state, then shows success or failure. */
    private suspend fun refreshStatus(
        attempts: Int = 8,
        delayMs: Long = 2_000L,
        fallbackMessage: String? = null,
        quiet: Boolean = false
    ) {
        val bookingId = _uiState.value.bookingId ?: run {
            _uiState.value = _uiState.value.copy(isProcessing = false, statusMessage = null)
            return
        }

        repeat(attempts.coerceAtLeast(1)) { attempt ->
            when (val result = getGatewayStatusUseCase(bookingId)) {
                is Result.Success -> {
                    val status = result.data
                    if (status.paid) {
                        markPaid()
                        return
                    }
                    if (status.gatewayStatus == "failed") {
                        if (!quiet) {
                            fail(status.failureReason ?: fallbackMessage ?: "Payment failed. Please try again.")
                        } else {
                            _uiState.value = _uiState.value.copy(isProcessing = false, statusMessage = null)
                        }
                        return
                    }
                }
                is Result.Error -> {
                    // Keep polling: the network may be slow right after the checkout.
                }
            }
            if (attempt < attempts - 1 && delayMs > 0) delay(delayMs)
        }

        if (quiet) {
            // Just checking: no payment attempt was made, so nothing to report.
            _uiState.value = _uiState.value.copy(isProcessing = false, statusMessage = null)
            return
        }
        fail(fallbackMessage ?: "Payment was not completed. No money was taken. Please try again.")
    }

    private fun markPaid() {
        _uiState.value = _uiState.value.copy(
            isProcessing = false,
            statusMessage = null,
            errorMessage = null,
            paymentSubmitted = true
        )
    }

    private fun fail(message: String) {
        _uiState.value = _uiState.value.copy(
            isProcessing = false,
            statusMessage = null,
            errorMessage = message
        )
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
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
    val isLoading: Boolean = false,
    val isProcessing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val paymentSubmitted: Boolean = false,
    val bookingId: String? = null,
    val upiId: String = "",
    /** Set for one moment: the screen opens the checkout and then clears it. */
    val checkout: GatewayCheckoutUiModel? = null
)

data class GatewayCheckoutUiModel(
    val keyId: String,
    val orderId: String,
    val amountPaise: Int,
    val currency: String = "INR",
    val customerName: String = "",
    val customerContact: String = "",
    val description: String = ""
)

data class PaymentOptionsUiModel(
    val totalAmount: Int,
    val advanceAmount: Int = 0,
    val upiId: String = "",
    val qrCodeUrl: String = "",
    val upiApps: List<UpiAppUiModel> = emptyList()
)

data class UpiAppUiModel(
    val name: String,
    val icon: String
)
