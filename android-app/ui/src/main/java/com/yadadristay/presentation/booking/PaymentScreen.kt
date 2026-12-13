package com.yadadristay.presentation.booking

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.presentation.components.BackButton
import com.yadadristay.presentation.components.DividerItem
import com.yadadristay.presentation.components.ErrorState
import com.yadadristay.presentation.components.LoadingOverlay
import com.yadadristay.presentation.components.Str
import com.yadadristay.presentation.components.YadadriButton
import com.yadadristay.presentation.components.str
import com.yadadristay.presentation.navigation.NavigationRoute

/**
 * Advance payment screen.
 *
 * The app asks the server for a gateway order, opens the checkout with that order,
 * confirms the signed result, and then polls the booking until the server reports
 * the payment as paid or failed. No screenshot or UTR entry is needed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    bookingId: String,
    viewModel: PaymentViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context.findActivity()

    LaunchedEffect(bookingId) {
        viewModel.loadPaymentOptions(bookingId)
    }

    // The checkout reports its result to the Activity, which forwards it here.
    DisposableEffect(Unit) {
        RazorpayCheckout.onSuccess = { result ->
            viewModel.onCheckoutSuccess(result.paymentId, result.orderId, result.signature)
        }
        RazorpayCheckout.onError = { message ->
            viewModel.onCheckoutFailed(message)
        }
        onDispose {
            RazorpayCheckout.onSuccess = null
            RazorpayCheckout.onError = null
        }
    }

    LaunchedEffect(uiState.checkout) {
        val checkout = uiState.checkout
        if (checkout != null) {
            viewModel.onCheckoutOpened()
            val opened = activity != null && RazorpayCheckout.start(activity, checkout)
            if (!opened) {
                viewModel.onCheckoutFailed("The payment screen could not open on this phone.")
            }
        }
    }

    LaunchedEffect(uiState.paymentSubmitted) {
        if (uiState.paymentSubmitted) {
            onNavigate(NavigationRoute.BookingConfirmation(bookingId = bookingId))
        }
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.paymentOptions == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                TopAppBar(
                    modifier = Modifier.fillMaxWidth(),
                    navigationIcon = { BackButton() },
                    title = {
                        Text(
                            text = str(context, Str.payment),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }

            val options = uiState.paymentOptions
            if (options != null) {
                item {
                    PaymentContent(
                        paymentOptions = options,
                        isProcessing = uiState.isProcessing,
                        statusMessage = uiState.statusMessage,
                        errorMessage = uiState.errorMessage,
                        onPayClick = { viewModel.startGatewayPayment() }
                    )
                }
            } else if (!uiState.isLoading) {
                item {
                    ErrorState(
                        message = uiState.errorMessage ?: str(context, Str.failed_to_load_payment),
                        onRetry = { viewModel.loadPaymentOptions(bookingId) },
                        modifier = Modifier.fillMaxSize().padding(top = 100.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentContent(
    paymentOptions: PaymentOptionsUiModel,
    isProcessing: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onPayClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val amount = paymentOptions.advanceAmount.takeIf { it > 0 } ?: paymentOptions.totalAmount

    Column(
        modifier = modifier.fillMaxWidth().padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AmountSummaryCard(amount = amount)

        NonRefundableAdvanceNote()

        DividerItem()

        Text(
            text = "Pay with UPI or a wallet",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "The secure payment page opens next. Choose GPay, PhonePe, Paytm or any UPI app. " +
                "The advance amount is already filled in.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (statusMessage != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "  $statusMessage",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (errorMessage != null) {
            Text(
                text = "Payment failed: $errorMessage",
                color = MaterialTheme.colorScheme.error,
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        SecurityNotice()

        YadadriButton(
            text = if (isProcessing) {
                str(LocalContext.current, Str.processing)
            } else {
                "Pay advance ₹$amount"
            },
            onClick = onPayClick,
            isLoading = isProcessing,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "The payment is confirmed automatically. You do not need to send a screenshot.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun AmountSummaryCard(
    amount: Int,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = str(LocalContext.current, Str.amount_to_pay),
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "₹$amount",
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "Advance payment for this booking",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun NonRefundableAdvanceNote(modifier: Modifier = Modifier.fillMaxWidth()) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
        )
    ) {
        Text(
            text = "You are paying an advance reservation amount. This advance is non-refundable.",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
fun SecurityNotice(modifier: Modifier = Modifier.fillMaxWidth()) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp).padding(end = 12.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = str(LocalContext.current, Str.secure_payment),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Your payment is handled by the payment gateway. The app never sees your bank details.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Unwraps the Compose context until the Activity that can host the checkout. */
private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}
