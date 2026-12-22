package com.yadadristay.presentation.booking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KingBed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Note
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.presentation.components.rememberSyncTick
import com.yadadristay.domain.model.BookingStatus
import com.yadadristay.presentation.components.BackButton
import com.yadadristay.presentation.components.DividerItem
import com.yadadristay.presentation.components.ErrorState
import com.yadadristay.presentation.components.LoadingOverlay
import com.yadadristay.presentation.components.YadadriButton
import com.yadadristay.presentation.mybookings.BookingStatusChip
import com.yadadristay.presentation.navigation.NavigationRoute
import com.yadadristay.ui.theme.Brand

/**
 * Read-only view of one booking: what was booked, what it costs, what is paid and what is not.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun BookingDetailScreen(
    bookingId: String,
    viewModel: BookingDetailViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val syncTick = rememberSyncTick()

    LaunchedEffect(bookingId, syncTick) {
        viewModel.loadBooking(bookingId)
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.booking == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                navigationIcon = { BackButton() },
                title = {
                    Text(
                        text = "Booking Details",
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
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item { BookingHeaderCard(booking = booking) }

                    item { BookingStayCard(booking = booking) }

                    item { BookingPriceCard(booking = booking) }

                    item { BookingPaymentCard(booking = booking) }

                    booking.specialRequests?.let { requests ->
                        item {
                            DetailCard(title = "Special requests") {
                                DetailRow(
                                    icon = Icons.Filled.Note,
                                    label = "Your note",
                                    value = requests
                                )
                            }
                        }
                    }

                    if (booking.status == BookingStatus.CANCELLED) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(Brand.RadiusCard),
                                colors = CardDefaults.cardColors(containerColor = Brand.Destructive.copy(alpha = 0.1f)),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Destructive.copy(alpha = 0.25f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "This booking was cancelled",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Brand.Destructive
                                    )
                                    booking.cancellationReason?.takeIf { it.isNotBlank() }?.let { reason ->
                                        Text(
                                            text = reason,
                                            fontSize = 13.sp,
                                            color = Brand.Destructive
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (booking.needsPayment) {
                        item {
                            YadadriButton(
                                text = "Complete payment",
                                onClick = { onNavigate(NavigationRoute.Payment(bookingId = booking.bookingId)) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else if (!uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    ErrorState(
                        message = uiState.errorMessage ?: "Could not load this booking",
                        onRetry = { viewModel.loadBooking(bookingId) },
                        modifier = Modifier.padding(top = 80.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailCard(
    title: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier,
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
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Brand.TextPrimary
            )
            content()
        }
    }
}

@Composable
private fun BookingHeaderCard(booking: BookingDetailUiModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Brand.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = Brand.PrimaryTint),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Primary.copy(alpha = 0.2f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Booking",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Brand.TextSecondary
                )
                BookingStatusChip(status = booking.status)
            }
            Text(
                text = booking.bookingReference,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = Brand.Primary
            )
            Text(
                text = "Booked on ${booking.bookedOn}",
                fontSize = 12.sp,
                color = Brand.TextSecondary
            )
        }
    }
}

@Composable
private fun BookingStayCard(booking: BookingDetailUiModel) {
    DetailCard(title = "Your stay") {
        DetailRow(icon = Icons.Filled.LocationOn, label = "Lodge", value = booking.lodgeName)
        if (booking.lodgeAddress.isNotBlank()) {
            // DetailRow holds the value on one line; a full address needs its own column.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = null,
                    tint = Brand.Primary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                )
                Column(modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)) {
                    Text(
                        text = "Address",
                        fontSize = 12.sp,
                        color = Brand.TextSecondary
                    )
                    Text(
                        text = booking.lodgeAddress,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Brand.TextPrimary
                    )
                }
            }
        }
        DetailRow(icon = Icons.Filled.KingBed, label = "Room type", value = booking.roomType)
        DetailRow(
            icon = Icons.Filled.CalendarMonth,
            label = "Check-in",
            value = booking.checkInDate
        )
        DetailRow(
            icon = Icons.Filled.CalendarMonth,
            label = "Check-out",
            value = "${booking.checkOutDate} · ${booking.nights} ${if (booking.nights == 1) "night" else "nights"}"
        )
        DetailRow(
            icon = Icons.Filled.Person,
            label = "Guests and rooms",
            value = "${booking.guests} ${if (booking.guests == 1) "guest" else "guests"} · " +
                "${booking.rooms} ${if (booking.rooms == 1) "room" else "rooms"}"
        )
    }
}

@Composable
private fun BookingPriceCard(booking: BookingDetailUiModel) {
    DetailCard(title = "Price") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PriceRow(label = "Room charges", value = booking.roomCharges)
            if (booking.taxAmount > 0) PriceRow(label = "Tax", value = booking.taxAmount)
            if (booking.serviceCharge > 0) PriceRow(label = "Service charge", value = booking.serviceCharge)
            DividerItem(modifier = Modifier.fillMaxWidth())
            PriceRow(label = "Total", value = booking.totalAmount, bold = true)
            // The API reports the advance amount that is due, not the amount already paid.
            PriceRow(label = "Advance", value = booking.advancePaid)
            PriceRow(label = "Balance at lodge", value = booking.balanceAmount)
        }
    }
}

@Composable
private fun BookingPaymentCard(booking: BookingDetailUiModel) {
    // Local copy: the property lives in another module, so it cannot be smart cast.
    val method = booking.paymentMethod

    DetailCard(title = "Payment") {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (method.isNullOrBlank()) {
                DetailRow(
                    icon = Icons.Filled.Payments,
                    label = "Status",
                    value = if (booking.needsPayment) "Advance not paid yet" else "No payment recorded"
                )
            } else {
                DetailRow(
                    icon = Icons.Filled.Payments,
                    label = "Method",
                    value = method.replace('_', ' ')
                )
                DetailRow(
                    icon = Icons.Filled.Receipt,
                    label = "Status",
                    value = (booking.paymentStatus ?: "unknown").replace('_', ' ')
                )
                booking.paidAt?.let { paidAt ->
                    DetailRow(icon = Icons.Filled.Receipt, label = "Paid on", value = paidAt)
                }
            }
        }
    }
}

@Composable
private fun PriceRow(label: String, value: Int, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = if (bold) 16.sp else 14.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) Brand.TextPrimary else Brand.TextSecondary
        )
        Text(
            text = "₹$value",
            fontSize = if (bold) 16.sp else 14.sp,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (bold) Brand.Primary else Brand.TextPrimary
        )
    }
}
