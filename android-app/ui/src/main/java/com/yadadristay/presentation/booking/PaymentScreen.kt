package com.yadadristay.presentation.booking

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.yadadristay.ui.theme.Brand

/**
 * Advance payment screen.
 *
 * The app asks the server for a gateway order, opens the checkout with that order,
 * confirms the signed result, and then polls the booking until the server reports
 * the payment as paid or failed. Razorpay Checkout collects the payment details.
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
                text = "Pay securely with Razorpay",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "The secure payment page opens next. Choose an available option (UPI or wallet). " +
                    "The advance amount is already filled in.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (statusMessage != null) {
                PaymentStatusRow(statusMessage)
            }

            PaymentMethodCards()

            if (errorMessage != null) {
                PaymentErrorCard(title = "Payment failed", message = errorMessage)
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
                text = "The payment is confirmed automatically after Razorpay verifies it.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
    }
}

@Composable
private fun PaymentStatusRow(statusMessage: String) {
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

@Composable
private fun PaymentErrorCard(title: String, message: String) {
    // Calm failure card: say clearly what happened, and what to do next.
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Brand.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEE2E2)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF991B1B)
            )
            Text(
                text = message,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = Color(0xFF7F1D1D)
            )
        }
    }
}

@Composable
fun AmountSummaryCard(
    amount: Int,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(Brand.RadiusCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = str(LocalContext.current, Str.amount_to_pay),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Brand.TextSecondary
            )
            Text(
                text = "₹$amount",
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Brand.TextPrimary
            )
            Text(
                text = "Advance payment for this booking",
                fontSize = 12.sp,
                color = Brand.TextSecondary
            )
        }
    }
}

@Composable
fun NonRefundableAdvanceNote(modifier: Modifier = Modifier.fillMaxWidth()) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(Brand.RadiusInput),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7))
    ) {
        Text(
            text = "You are paying an advance reservation amount. This advance is non-refundable.",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF92400E),
            modifier = Modifier.padding(16.dp)
        )
    }
}

/** Method groups offered by the checkout. Cards and net banking are not allowed for advances. */
@Composable
fun PaymentMethodCards(modifier: Modifier = Modifier.fillMaxWidth()) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PaymentMethodRow(
            icon = Icons.Filled.QrCode2,
            title = "UPI",
            subtitle = "GPay, PhonePe, Paytm or any UPI app",
            badge = null
        )
        PaymentMethodRow(
            icon = Icons.Filled.AccountBalanceWallet,
            title = "Wallets",
            subtitle = "PhonePe wallet, Amazon Pay and more",
            badge = null
        )
        Text(
            text = "Cards and net banking are not available for the advance amount. " +
                "The payment page shows the options active for your account.",
            fontSize = 12.sp,
            color = Brand.TextSecondary
        )
    }
}

@Composable
private fun PaymentMethodRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Brand.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(Brand.PrimaryTint, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Brand.Primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Brand.TextPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = Brand.TextSecondary
                )
            }
            if (badge != null) {
                Text(
                    text = badge,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Brand.Success
                )
            }
        }
    }
}

@Composable
fun SecurityNotice(modifier: Modifier = Modifier.fillMaxWidth()) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(Brand.RadiusCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.PrimaryTint),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = null,
                tint = Brand.Primary,
                modifier = Modifier.size(24.dp)
            )
            Column(
                modifier = Modifier.padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = str(LocalContext.current, Str.secure_payment),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Brand.TextPrimary
                )
                Text(
                    text = "Your payment is handled by the payment gateway. The app never sees your bank details.",
                    fontSize = 12.sp,
                    color = Brand.TextSecondary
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
