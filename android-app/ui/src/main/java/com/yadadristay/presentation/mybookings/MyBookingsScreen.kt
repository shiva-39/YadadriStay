package com.yadadristay.presentation.mybookings

import com.yadadristay.presentation.components.Str

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yadadristay.presentation.components.str
import com.yadadristay.presentation.components.*
import com.yadadristay.presentation.navigation.NavigationRoute
import com.yadadristay.presentation.mybookings.BookingFilter
import com.yadadristay.presentation.mybookings.BookingUiModel
import com.yadadristay.presentation.mybookings.MyBookingsViewModel
import com.yadadristay.domain.model.BookingStatus
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.KingBed
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.foundation.layout.PaddingValues

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun MyBookingsScreen(
    viewModel: MyBookingsViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingCancelId by remember { mutableStateOf<String?>(null) }

    pendingCancelId?.let { id ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingCancelId = null },
            title = { Text("Cancel this booking?") },
            text = { Text("This will cancel your reservation. Refunds, if applicable, follow the lodge's cancellation policy.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    pendingCancelId = null
                    viewModel.cancelBooking(id)
                }) { Text("Yes, cancel") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingCancelId = null }) { Text("Keep booking") }
            }
        )
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.bookings.isEmpty()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            item {
                TopAppBar(
                    modifier = Modifier.fillMaxWidth(),
                    title = {
                        Text(
                            text = str(LocalContext.current, Str.my_bookings),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    actions = {
                        IconButton(onClick = { onNavigate(NavigationRoute.Profile) }) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Profile",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            }

            // Filter Chips
            item {
                BookingFilterChips(
                    selectedFilter = uiState.selectedFilter,
                    onFilterClick = { viewModel.setFilter(it) }
                )
            }

            // Bookings List
            if (viewModel.filteredBookings.isEmpty() && !uiState.isLoading) {
                item {
                    EmptyState(
                        icon = Icons.Filled.BookmarkBorder,
                        title = "No bookings yet",
                        message = "Your reservations will appear here once you book a stay.",
                        actionText = "Find a stay",
                        onActionClick = { onNavigate(NavigationRoute.Home) },
                        modifier = Modifier.padding(top = 100.dp)
                    )
                }
            } else {
                item {
                    // A LazyColumn cannot be nested in another LazyColumn (unbounded height),
                    // so the cards are laid out in a plain Column and the outer list scrolls.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        viewModel.filteredBookings.forEach { booking ->
                            BookingCard(
                                booking = booking,
                                onClick = { onNavigate(routeForBooking(booking)) },
                                onCancelClick = { pendingCancelId = booking.id },
                                onReorderClick = { onNavigate(NavigationRoute.Home) },
                                onReviewClick = { onNavigate(NavigationRoute.WriteReview(bookingId = booking.id)) }
                            )
                        }
                        androidx.compose.foundation.layout.Spacer(
                            modifier = Modifier.height(80.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * An unpaid booking sends the user back to the payment screen. Every other status opens the
 * booking detail route.
 */
private fun routeForBooking(booking: BookingUiModel): NavigationRoute =
    when (booking.status) {
        BookingStatus.PENDING_PAYMENT, BookingStatus.PENDING_VERIFICATION ->
            NavigationRoute.Payment(bookingId = booking.id)
        else -> NavigationRoute.BookingDetail(bookingId = booking.id)
    }

@Composable
fun BookingFilterChips(
    selectedFilter: BookingFilter,
    onFilterClick: (BookingFilter) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(BookingFilter.values()) { filter ->
                FilterChip(
                    onClick = { onFilterClick(filter) },
                    modifier = Modifier.height(40.dp),
                    label = {
                        Text(
                            text = filter.displayName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    selected = (selectedFilter == filter)
                )
            }
        }
    }
}

@Composable
fun BookingCard(
    booking: BookingUiModel,
    onClick: () -> Unit,
    onCancelClick: (String) -> Unit,
    onReorderClick: () -> Unit,
    onReviewClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // The advance is still unpaid, so the main action returns to the payment screen.
    val actionLabel = if (booking.status == BookingStatus.PENDING_PAYMENT || booking.status == BookingStatus.PENDING_VERIFICATION) {
        str(LocalContext.current, Str.pay_now)
    } else {
        str(LocalContext.current, Str.view_booking_details)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        onClick = onClick
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Header with status
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = booking.lodgeName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = booking.location,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BookingStatusChip(status = booking.status)
                }
            }

            // Image placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Text(text = "🏨", fontSize = 48.sp)
                }
            }

            // Details
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Dates
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DateInfo(
                        label = str(LocalContext.current, Str.check_in),
                        date = booking.checkInDate,
                        icon = Icons.Filled.CalendarMonth
                    )
                    DateInfo(
                        label = str(LocalContext.current, Str.check_out),
                        date = booking.checkOutDate,
                        icon = Icons.Filled.CalendarMonth
                    )
                }

                // Room info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    InfoItem(
                        icon = Icons.Filled.KingBed,
                        value = "${booking.rooms} ${if (booking.rooms == 1) "Room" else "Rooms"}",
                        modifier = Modifier.weight(1f)
                    )
                    InfoItem(
                        icon = Icons.Filled.Person,
                        value = "${booking.guests} ${if (booking.guests == 1) "Guest" else "Guests"}",
                        modifier = Modifier.weight(1f)
                    )
                    InfoItem(
                        icon = Icons.Filled.AttachMoney,
                        value = "₹${booking.totalAmount}",
                        modifier = Modifier.weight(1f)
                    )
                }

                DividerItem()

                // Actions based on status
                when (booking.status) {
                    BookingStatus.PENDING, BookingStatus.PENDING_PAYMENT, BookingStatus.PENDING_VERIFICATION, BookingStatus.CONFIRMED -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            YadadriButton(
                                text = actionLabel,
                                onClick = onClick,
                                icon = Icons.Filled.Visibility,
                                modifier = Modifier.weight(1f)
                            )
                            YadadriOutlinedButton(
                                text = "Cancel booking",
                                onClick = { onCancelClick(booking.id) },
                                icon = Icons.Filled.Cancel,
                                modifier = Modifier.fillMaxWidth(0.5f),
                                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            )
                        }
                    }
                    BookingStatus.CHECKED_IN -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            YadadriButton(
                                text = actionLabel,
                                onClick = onClick,
                                icon = Icons.Filled.Visibility,
                                modifier = Modifier.weight(1f)
                            )
                            YadadriOutlinedButton(
                                text = "Check-out",
                                onClick = { /* Handled by the lodge */ },
                                icon = Icons.Filled.Replay,
                                modifier = Modifier.fillMaxWidth(0.5f),
                                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                    BookingStatus.COMPLETED -> {
                        // Three buttons side by side squeezed the labels into a single
                        // character per line, so they stack full width instead.
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            YadadriButton(
                                text = actionLabel,
                                onClick = onClick,
                                icon = Icons.Filled.Visibility,
                                modifier = Modifier.fillMaxWidth()
                            )
                            YadadriOutlinedButton(
                                text = "Write review",
                                onClick = onReviewClick,
                                icon = Icons.Filled.RateReview,
                                modifier = Modifier.fillMaxWidth()
                            )
                            YadadriOutlinedButton(
                                text = "Book again",
                                onClick = onReorderClick,
                                icon = Icons.Filled.Replay,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    BookingStatus.CANCELLED -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            YadadriButton(
                                text = actionLabel,
                                onClick = onClick,
                                icon = Icons.Filled.Visibility,
                                modifier = Modifier.weight(1f)
                            )
                            YadadriOutlinedButton(
                                text = "Book again",
                                onClick = onReorderClick,
                                icon = Icons.Filled.Replay,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    BookingStatus.REFUNDED, BookingStatus.EXPIRED -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            YadadriButton(
                                text = actionLabel,
                                onClick = onClick,
                                icon = Icons.Filled.Visibility,
                                modifier = Modifier.weight(1f)
                            )
                            YadadriOutlinedButton(
                                text = "Book again",
                                onClick = onReorderClick,
                                icon = Icons.Filled.Replay,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    BookingStatus.NO_SHOW -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            YadadriButton(
                                text = actionLabel,
                                onClick = onClick,
                                icon = Icons.Filled.Visibility,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookingStatusChip(status: BookingStatus) {
    val (bgColor, textColor) = when (status) {
        BookingStatus.PENDING, BookingStatus.PENDING_PAYMENT, BookingStatus.PENDING_VERIFICATION -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        BookingStatus.COMPLETED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        BookingStatus.CANCELLED, BookingStatus.REFUNDED, BookingStatus.EXPIRED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        BookingStatus.NO_SHOW -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    Box(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .background(bgColor, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = status.value.replace("_", " ").replace("no show", "No Show").capitalize(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
fun DateInfo(
    label: String,
    date: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp).padding(end = 4.dp)
        )
        Column {
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = date,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}