package com.yadadristay.presentation.booking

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
import androidx.compose.material3.MaterialTheme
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
import com.yadadristay.domain.model.BookingStatus
import com.yadadristay.presentation.components.BackButton
import com.yadadristay.presentation.components.DividerItem
import com.yadadristay.presentation.components.ErrorState
import com.yadadristay.presentation.components.LoadingOverlay
import com.yadadristay.presentation.components.YadadriButton
import com.yadadristay.presentation.mybookings.BookingStatusChip
import com.yadadristay.presentation.navigation.NavigationRoute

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

    LaunchedEffect(bookingId) {
        viewModel.loadBooking(bookingId)
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.booking == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            item {
                TopAppBar(
                    modifier = Modifier.fillMaxWidth(),
                    navigationIcon = { BackButton() },
                    title = {
                        Text(
                            text = "Booking Details",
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

            val booking = uiState.booking
            if (booking != null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        BookingHeaderCard(booking = booking)

                        BookingStayCard(booking = booking)

                        BookingPriceCard(booking = booking)

                        BookingPaymentCard(booking = booking)

                        booking.specialRequests?.let { requests ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Special requests",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    DetailRow(
                                        icon = Icons.Filled.Note,
                                        label = "Your note",
                                        value = requests
                                    )
                                }
                            }
                        }

                        if (booking.status == BookingStatus.CANCELLED) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "This booking was cancelled",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    booking.cancellationReason?.takeIf { it.isNotBlank() }?.let { reason ->
                                        Text(
                                            text = reason,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (booking.needsPayment) {
                            YadadriButton(
                                text = "Complete payment",
                                onClick = { onNavigate(NavigationRoute.Payment(bookingId = booking.bookingId)) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else if (!uiState.isLoading) {
                item {
                    ErrorState(
                        message = uiState.errorMessage ?: "Could not load this booking",
                        onRetry = { viewModel.loadBooking(bookingId) },
                        modifier = Modifier.fillMaxSize().padding(top = 100.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BookingHeaderCard(booking: BookingDetailUiModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Booking",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
                BookingStatusChip(status = booking.status)
            }
            Text(
                text = booking.bookingReference,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "Booked on ${booking.bookedOn}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun BookingStayCard(booking: BookingDetailUiModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Your stay",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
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
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp).padding(end = 12.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Address",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = booking.lodgeAddress,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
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
}

@Composable
private fun BookingPriceCard(booking: BookingDetailUiModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Price",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            PriceRow(label = "Room charges", value = booking.roomCharges)
            if (booking.taxAmount > 0) PriceRow(label = "Tax", value = booking.taxAmount)
            if (booking.serviceCharge > 0) PriceRow(label = "Service charge", value = booking.serviceCharge)
            DividerItem()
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

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Payment",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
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
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "₹$value",
            fontSize = if (bold) 16.sp else 14.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
