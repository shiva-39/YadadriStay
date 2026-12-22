package com.yadadristay.presentation.booking

import com.yadadristay.presentation.components.Str

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.presentation.components.rememberSyncTick
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yadadristay.presentation.components.str
import com.yadadristay.presentation.components.*
import com.yadadristay.presentation.navigation.NavigationRoute
import com.yadadristay.domain.model.BookingStatus
import com.yadadristay.presentation.booking.BookingConfirmationViewModel
import com.yadadristay.presentation.booking.BookingConfirmationUiModel
import com.yadadristay.ui.theme.Brand
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Visibility

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun BookingConfirmationScreen(
    bookingId: String,
    viewModel: BookingConfirmationViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val syncTick = rememberSyncTick()

    androidx.compose.runtime.LaunchedEffect(bookingId, syncTick) {
        viewModel.loadBooking(bookingId)
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.booking == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            val currentStatus = uiState.booking?.status
            val screenTitle = when (currentStatus) {
                BookingStatus.PENDING_VERIFICATION -> "Payment Submitted"
                BookingStatus.PENDING_PAYMENT -> "Booking Created"
                else -> str(LocalContext.current, Str.booking_confirmed_title)
            }
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                navigationIcon = { BackButton(tint = Brand.TextPrimary) },
                title = {
                    Text(
                        text = screenTitle,
                        fontWeight = FontWeight.Bold,
                        color = Brand.TextPrimary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Brand.Surface,
                    titleContentColor = Brand.TextPrimary
                )
            )

            val booking = uiState.booking
            if (booking != null) {
                BookingConfirmationContent(
                    booking = booking,
                    onViewDetailsClick = { onNavigate(NavigationRoute.BookingDetail(bookingId = bookingId)) },
                    onGoHomeClick = { onNavigate(NavigationRoute.Home) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else if (!uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val errorMsg = uiState.errorMessage ?: str(LocalContext.current, Str.failed_to_load_booking_confirmation)
                    ErrorState(
                        message = errorMsg,
                        onRetry = { viewModel.loadBooking(bookingId) },
                        modifier = Modifier.padding(top = 80.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BookingConfirmationContent(
    booking: BookingConfirmationUiModel,
    onViewDetailsClick: () -> Unit,
    onGoHomeClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val context = LocalContext.current
    val pendingVerification = booking.status == BookingStatus.PENDING_VERIFICATION
    val pendingPayment = booking.status == BookingStatus.PENDING_PAYMENT
    val headerTitle = when {
        pendingVerification -> "Payment Submitted for Verification"
        pendingPayment -> "Booking Created"
        else -> str(context, Str.booking_confirmed_title)
    }
    val headerMessage = when {
        pendingVerification -> "The admin will verify your advance payment and confirm your booking. Save this reference."
        pendingPayment -> "Pay the advance to confirm your booking. Save this reference."
        else -> str(context, Str.booking_confirmed_message)
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Success header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .background(Brand.PrimaryTint, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Brand.Primary,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Text(
                    text = headerTitle,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Brand.TextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = headerMessage,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = Brand.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Booking reference
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Brand.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = Brand.PrimaryTint),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = str(context, Str.booking_reference),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Brand.TextSecondary
                    )
                    Text(
                        text = booking.bookingReference,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brand.Primary,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = str(context, Str.save_this_reference),
                        fontSize = 12.sp,
                        color = Brand.TextSecondary
                    )
                }
            }
        }

        // Booking details
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Brand.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = Brand.Surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = str(context, Str.booking_details),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brand.TextPrimary
                    )

                    DetailRow(
                        icon = Icons.Filled.LocationOn,
                        label = "Lodge",
                        value = booking.lodgeName
                    )
                    DetailRow(
                        icon = Icons.Filled.Home,
                        label = "Room type",
                        value = booking.roomType
                    )
                    DetailRow(
                        icon = Icons.Filled.CalendarMonth,
                        label = str(context, Str.check_in),
                        value = "${booking.checkInDate}\n${booking.checkInTime}"
                    )
                    DetailRow(
                        icon = Icons.Filled.CalendarMonth,
                        label = str(context, Str.check_out),
                        value = "${booking.checkOutDate}\n${booking.checkOutTime}"
                    )
                    DetailRow(
                        icon = Icons.Filled.Person,
                        label = str(context, Str.guests),
                        value = "${booking.numberOfGuests} ${if (booking.numberOfGuests == 1) "Guest" else "Guests"} · ${booking.numberOfRooms} ${if (booking.numberOfRooms == 1) "Room" else "Rooms"}"
                    )
                    DetailRow(
                        icon = Icons.Filled.Payments,
                        label = if (pendingVerification) "Advance submitted" else if (pendingPayment) "Advance due" else "Advance paid",
                        value = "₹${booking.advancePaid}",
                        valueColor = Brand.Primary
                    )
                    DetailRow(
                        icon = Icons.Filled.Receipt,
                        label = "Total booking amount",
                        value = "₹${booking.totalAmount}"
                    )
                    if (booking.confirmationEmail.isNotBlank()) {
                        DetailRow(
                            icon = Icons.Filled.Email,
                            label = "Confirmation sent to",
                            value = booking.confirmationEmail
                        )
                    }
                }
            }
        }

        // Next steps
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Brand.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = Brand.Surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = str(context, Str.next_steps),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brand.TextPrimary
                    )

                    NextStepItem(
                        step = 1,
                        title = str(context, Str.receive_confirmation),
                        description = str(context, Str.confirmation_email_sms)
                    )
                    NextStepItem(
                        step = 2,
                        title = str(context, Str.check_in),
                        description = str(context, Str.show_booking_reference)
                    )
                    NextStepItem(
                        step = 3,
                        title = str(context, Str.enjoy_stay),
                        description = str(context, Str.contact_host_if_needed)
                    )
                }
            }
        }

        // Actions
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                YadadriButton(
                    text = str(context, Str.view_booking_details),
                    onClick = onViewDetailsClick,
                    icon = Icons.Filled.Visibility,
                    modifier = Modifier.fillMaxWidth()
                )
                YadadriOutlinedButton(
                    text = str(context, Str.go_to_home),
                    onClick = onGoHomeClick,
                    icon = Icons.Filled.Home,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun DetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = Brand.TextPrimary,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Brand.Primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                color = Brand.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
fun NextStepItem(
    step: Int,
    title: String,
    description: String,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(Brand.PrimaryTint, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$step",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Brand.Primary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Brand.TextPrimary
            )
            Text(
                text = description,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = Brand.TextSecondary
            )
        }
    }
}
