package com.yadadristay.presentation.booking

import com.yadadristay.presentation.components.Str

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import com.yadadristay.presentation.components.str
import com.yadadristay.presentation.components.*
import com.yadadristay.presentation.navigation.NavigationRoute
import com.yadadristay.presentation.booking.PaymentViewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import com.yadadristay.presentation.booking.PaymentMethod
import com.yadadristay.presentation.booking.PaymentOptionsUiModel
import com.yadadristay.presentation.booking.UpiAppUiModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun PaymentScreen(
    bookingId: String,
    viewModel: PaymentViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Lets the customer attach a screenshot of their UPI payment as proof.
    val pickScreenshot = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val copied = copyPaymentScreenshot(context, uri)
            if (copied != null) viewModel.onScreenshotSelected(copied)
        }
    }

    LaunchedEffect(bookingId) {
        viewModel.loadPaymentOptions(bookingId)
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
                    navigationIcon = {
                        com.yadadristay.presentation.components.BackButton()
                    },
                    title = {
                        Text(
                            text = str(LocalContext.current, Str.payment),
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

            if (uiState.paymentOptions != null) {
                item {
                                                        PaymentContent(
                                        paymentOptions = uiState.paymentOptions!!,
                                        selectedMethod = uiState.selectedPaymentMethod,
                                        upiQRCode = uiState.upiQRCode,
                                        isProcessing = uiState.isProcessing,
                                        upiId = uiState.upiId,
                                        transactionRef = uiState.transactionRef,
                                        screenshotFileName = uiState.screenshotPath?.let { File(it).name },
                                        errorMessage = uiState.errorMessage,
                                        onUpiIdChange = { viewModel.onUpiIdChange(it) },
                                        onTransactionRefChange = { viewModel.onTransactionRefChange(it) },
                                        onAttachScreenshot = { pickScreenshot.launch("image/*") },
                                        onMethodSelect = { viewModel.selectPaymentMethod(it) },
                                        onPayClick = { viewModel.initiatePayment() },
                                        onPaymentComplete = { onNavigate(NavigationRoute.BookingConfirmation(bookingId = bookingId)) }
                                    )
                }
            } else if (!uiState.isLoading) {
                item {
                    ErrorState(
                        message = uiState.errorMessage ?: str(LocalContext.current, Str.failed_to_load_payment),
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
    selectedMethod: PaymentMethod,
    upiQRCode: String?,
    isProcessing: Boolean,
    upiId: String,
    transactionRef: String,
    screenshotFileName: String?,
    errorMessage: String?,
    onUpiIdChange: (String) -> Unit,
    onTransactionRefChange: (String) -> Unit,
    onAttachScreenshot: () -> Unit,
    onMethodSelect: (PaymentMethod) -> Unit,
    onPayClick: () -> Unit,
    onPaymentComplete: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Amount Summary
        AmountSummaryCard(amount = paymentOptions.advanceAmount.takeIf { it > 0 } ?: paymentOptions.totalAmount)

        DividerItem()

        // Payment Methods
        Text(
            text = str(LocalContext.current, Str.select_payment_method),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PaymentMethodOption(
                method = PaymentMethod.UPI,
                title = str(LocalContext.current, Str.upi_payment),
                subtitle = str(LocalContext.current, Str.pay_via_upi_apps),
                icon = "📱",
                isSelected = selectedMethod == PaymentMethod.UPI,
                onClick = { onMethodSelect(PaymentMethod.UPI) }
            )

            PaymentMethodOption(
                method = PaymentMethod.WALLET,
                title = str(LocalContext.current, Str.wallet),
                subtitle = str(LocalContext.current, Str.paytm_phonepe_gpay),
                icon = "👛",
                isSelected = selectedMethod == PaymentMethod.WALLET,
                onClick = { onMethodSelect(PaymentMethod.WALLET) }
            )
        }

        DividerItem()

        // UPI QR Code Section (shown when UPI is selected)
        if (selectedMethod == PaymentMethod.UPI && upiQRCode != null) {
            UpiQRSection(
                qrCodeData = upiQRCode,
                amount = paymentOptions.advanceAmount.takeIf { it > 0 } ?: paymentOptions.totalAmount,
                upiId = paymentOptions.upiId,
                upiApps = paymentOptions.upiApps
            )

            DividerItem()
        }

        // Payment proof - required by the API before a payment is accepted
        PaymentProofSection(
            upiId = upiId,
            transactionRef = transactionRef,
            screenshotFileName = screenshotFileName,
            onUpiIdChange = onUpiIdChange,
            onTransactionRefChange = onTransactionRefChange,
            onAttachScreenshot = onAttachScreenshot
        )

        if (errorMessage != null) {
            Text(
                text = "Payment failed: $errorMessage",
                color = MaterialTheme.colorScheme.error,
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Security Notice
        SecurityNotice()

        // Bottom Pay Button
        BottomPayBar(
            amount = paymentOptions.advanceAmount.takeIf { it > 0 } ?: paymentOptions.totalAmount,
            selectedMethod = selectedMethod,
            onClick = onPayClick,
            isProcessing = isProcessing
        )
    }
}

/**
 * Copies the picked screenshot into the app cache so it can be uploaded even after
 * the gallery grant is released.
 */
private fun copyPaymentScreenshot(context: android.content.Context, uri: android.net.Uri): String? {
    return try {
        val stream = context.contentResolver.openInputStream(uri) ?: return null
        val extension = context.contentResolver.getType(uri)?.substringAfterLast('/') ?: "jpg"
        val target = File(context.cacheDir, "payment_${System.currentTimeMillis()}.$extension")
        stream.use { source -> target.outputStream().use { sink -> source.copyTo(sink) } }
        target.absolutePath
    } catch (e: Exception) {
        null
    }
}

@Composable
fun PaymentProofSection(
    upiId: String,
    transactionRef: String,
    screenshotFileName: String?,
    onUpiIdChange: (String) -> Unit,
    onTransactionRefChange: (String) -> Unit,
    onAttachScreenshot: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Payment details",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Pay the advance amount to the lodge UPI ID, then enter the details below so the owner can verify your payment.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        YadadriTextField(
            label = "Your UPI ID",
            value = upiId,
            onValueChange = onUpiIdChange,
            placeholder = "name@bank"
        )

        YadadriTextField(
            label = "UPI transaction / UTR reference",
            value = transactionRef,
            onValueChange = onTransactionRefChange,
            placeholder = "12 digit reference"
        )

        OutlinedButton(
            onClick = onAttachScreenshot,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = screenshotFileName ?: "Attach payment screenshot",
                maxLines = 1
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
                text = str(LocalContext.current, Str.inclusive_of_taxes),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun PaymentMethodOption(
    method: PaymentMethod,
    title: String,
    subtitle: String,
    icon: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 4.dp else 2.dp
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else
                MaterialTheme.colorScheme.surface
        ),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Radio button
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .border(
                        width = 2.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                    )
                }
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Icon
            Text(text = icon, fontSize = 28.sp)

            // Checkmark when selected
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp).padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
fun UpiQRSection(
    qrCodeData: String,
    amount: Int,
    upiId: String,
    upiApps: List<UpiAppUiModel>,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val context = LocalContext.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = str(LocalContext.current, Str.scan_to_pay),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // QR Code Placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // QR Code visual placeholder
                    Box(
                        modifier = Modifier
                            .size(180.dp)
                            .background(Color.White, RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (upiId.isBlank()) {
                            // No payee UPI ID yet: do not show a QR code that no app can pay.
                            Text(
                                text = "The lodge has not set a UPI ID yet. Ask the lodge for the payment details.",
                                fontSize = 13.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            androidx.compose.foundation.Image(
                                bitmap = rememberQrBitmap(upiIntentUri(upiId, amount, "Advance booking")),
                                contentDescription = "UPI QR code",
                                modifier = Modifier.size(160.dp)
                            )
                        }
                    }

                    Text(
                        text = str(LocalContext.current, Str.scan_with_upi_app),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // UPI Apps
            Text(
                text = str(LocalContext.current, Str.or_pay_with),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                upiApps.forEach { app ->
                    UpiAppButton(
                        app = app,
                        // Opens the chosen UPI app with the advance amount already filled in.
                        onClick = { openUpiApp(context, app.name, upiId, amount) }
                    )
                }
            }

            // Manual UPI ID
            TextButton(onClick = { /* Copy UPI ID */ }) {
                Text(
                    text = str(LocalContext.current, Str.copy_upi_id),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// Helper function for QR code finder patterns inside Canvas - DrawScope extension
fun DrawScope.drawFinderPattern(x: Int, y: Int, blockSize: Float) {
    val size = 7 * blockSize
    drawRect(
        color = Color.Black,
        topLeft = Offset(x * blockSize, y * blockSize),
        size = Size(size, size)
    )
    drawRect(
        color = Color.White,
        topLeft = Offset((x + 1) * blockSize, (y + 1) * blockSize),
        size = Size(5 * blockSize, 5 * blockSize)
    )
    drawRect(
        color = Color.Black,
        topLeft = Offset((x + 2) * blockSize, (y + 2) * blockSize),
        size = Size(3 * blockSize, 3 * blockSize)
    )
}

@Composable
fun UpiAppButton(
    app: UpiAppUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier
            .width(120.dp)
            .height(100.dp),
        shape = RoundedCornerShape(12.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = app.icon, fontSize = 32.sp)
            Text(
                text = app.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun CardDetailsForm(
    onPayClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    var cardNumber by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf("") }
    var cvv by remember { mutableStateOf("") }
    var cardHolderName by remember { mutableStateOf("") }
    var saveCard by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = str(LocalContext.current, Str.card_details),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        YadadriTextField(
            label = str(LocalContext.current, Str.card_number),
            value = cardNumber,
            onValueChange = { cardNumber = it },
            placeholder = "XXXX XXXX XXXX XXXX",
            leadingIcon = Icons.Filled.CreditCard,
            keyboardOptions = KeyboardOptions.Default.copy(
                keyboardType = KeyboardType.Number
            ),
            visualTransformation = VisualTransformation.None
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            YadadriTextField(
                label = str(LocalContext.current, Str.expiry_date),
                value = expiryDate,
                onValueChange = { expiryDate = it },
                placeholder = "MM/YY",
                leadingIcon = Icons.Filled.CalendarMonth,
                keyboardOptions = KeyboardOptions.Default.copy(
                    keyboardType = KeyboardType.Number
                ),
                modifier = Modifier.fillMaxWidth(0.5f)
            )
            YadadriTextField(
                label = str(LocalContext.current, Str.cvv),
                value = cvv,
                onValueChange = { cvv = it },
                placeholder = "CVV",
                leadingIcon = Icons.Filled.Lock,
                keyboardOptions = KeyboardOptions.Default.copy(
                    keyboardType = KeyboardType.Number
                ),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.width(100.dp)
            )
        }

        YadadriTextField(
            label = str(LocalContext.current, Str.card_holder_name),
            value = cardHolderName,
            onValueChange = { cardHolderName = it },
            placeholder = str(LocalContext.current, Str.enter_card_holder_name),
            leadingIcon = Icons.Filled.Person
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = saveCard,
                    onCheckedChange = { saveCard = it },
                    colors = androidx.compose.material3.CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary
                    )
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = str(LocalContext.current, Str.save_card),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun SecurityNotice(
    modifier: Modifier = Modifier.fillMaxWidth()
) {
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
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = str(LocalContext.current, Str.secure_payment),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = str(LocalContext.current, Str.payment_security_details),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun BottomPayBar(
    amount: Int,
    selectedMethod: PaymentMethod,
    onClick: () -> Unit,
    isProcessing: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = str(LocalContext.current, Str.total_amount),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "₹$amount",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = selectedMethod.displayName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            YadadriButton(
                text = if (isProcessing) str(LocalContext.current, Str.processing) else str(LocalContext.current, Str.pay_now),
                onClick = onClick,
                isLoading = isProcessing,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Builds the standard UPI payment link with the amount and payee already filled in. */
private fun upiIntentUri(upiId: String, amount: Int, note: String): String {
    return "upi://pay?pa=" + android.net.Uri.encode(upiId) +
        "&pn=" + android.net.Uri.encode("Yadadri Stay") +
        "&am=" + amount +
        "&cu=INR" +
        "&tn=" + android.net.Uri.encode(note)
}

/**
 * Opens the chosen UPI app straight on its payment screen. If that app is not
 * installed, Android falls back to any app that handles the generic UPI link.
 */
private fun openUpiApp(context: android.content.Context, appName: String, upiId: String, amount: Int) {
    if (upiId.isBlank()) {
        android.widget.Toast.makeText(
            context,
            "The lodge has not set a UPI ID yet, so the UPI app cannot be opened.",
            android.widget.Toast.LENGTH_LONG
        ).show()
        return
    }
    if (amount <= 0) return

    val link = upiIntentUri(upiId, amount, "Advance booking")
    val packageName = when (appName.lowercase()) {
        "gpay", "google pay" -> "com.google.android.apps.nbu.paisa.user"
        "phonepe" -> "com.phonepe.app"
        "paytm" -> "net.one97.paytm"
        "bhim" -> "in.org.npci.upiapp"
        else -> null
    }

    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(link))
    if (packageName != null) intent.setPackage(packageName)

    val opened = runCatching { context.startActivity(intent) }.isSuccess || runCatching {
        context.startActivity(
            android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse(link)
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.isSuccess

    // No UPI app on the phone: say so instead of doing nothing.
    if (!opened) {
        android.widget.Toast.makeText(
            context,
            "No UPI app found on this phone. Scan the QR code, or copy the UPI ID and pay from any UPI app.",
            android.widget.Toast.LENGTH_LONG
        ).show()
    }
}

/** Draws the UPI payment link as a real QR code the customer can scan. */
@Composable
private fun rememberQrBitmap(payload: String): androidx.compose.ui.graphics.ImageBitmap {
    return androidx.compose.runtime.remember(payload) {
        val size = 512
        val matrix = com.google.zxing.qrcode.QRCodeWriter().encode(
            payload,
            com.google.zxing.BarcodeFormat.QR_CODE,
            size,
            size
        )
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                pixels[y * size + x] = if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }
        }
        android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
            .apply { setPixels(pixels, 0, size, 0, 0, size, size) }
            .asImageBitmap()
    }
}