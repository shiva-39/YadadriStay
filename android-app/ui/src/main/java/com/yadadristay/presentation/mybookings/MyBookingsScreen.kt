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
import androidx.compose.runtime.LaunchedEffect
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
import com.yadadristay.ui.theme.Brand
import com.yadadristay.presentation.mybookings.BookingFilter
import com.yadadristay.presentation.mybookings.BookingUiModel
import com.yadadristay.presentation.mybookings.MyBookingsViewModel
import com.yadadristay.domain.model.BookingStatus
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Hotel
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
    val syncTick = rememberSyncTick()

    LaunchedEffect(syncTick) {
        if (syncTick > 0) viewModel.loadBookings()
    }

    val errorMessage = uiState.errorMessage
    var pendingCancelId by remember { mutableStateOf<String?>(null) }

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

            // A failed load or cancel is shown, never hidden.
            if (errorMessage != null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(Brand.RadiusCard),
                        colors = CardDefaults.cardColors(containerColor = Brand.Destructive.copy(alpha = 0.08f)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Destructive.copy(alpha = 0.25f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                fontSize = 13.sp,
                                color = Brand.Destructive
                            )
                            YadadriOutlinedButton(
                                text = "Try again",
                                onClick = { viewModel.loadBookings() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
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

    pendingCancelId?.let { id ->
        // Bottom sheet instead of an OS alert: clear copy, neutral Keep, crimson Confirm.
        com.yadadristay.presentation.designsystem.BottomSheetModal(
            onDismiss = { pendingCancelId = null }
        ) { modifier ->
            Column(
                modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Cancel this booking?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Brand.TextPrimary
                )
                Text(
                    text = "This will cancel your reservation. The advance is non-refundable.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = Brand.TextSecondary
                )
                com.yadadristay.presentation.designsystem.PrimaryButton(
                    text = "Confirm Cancellation",
                    onClick = {
                        pendingCancelId = null
                        viewModel.cancelBooking(id)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = Brand.Destructive
                )
                androidx.compose.material3.Button(
                    onClick = { pendingCancelId = null },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(Brand.RadiusInput),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = Brand.InputFill,
                        contentColor = Brand.TextPrimary
                    )
                ) {
                    Text("Keep booking", fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
        // Short label so both card buttons sit on one line.
        "Details"
    }

    // Trip card: white, 16dp radius, hairline border, soft shadow.
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Brand.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Brand.TextPrimary
                        )
                        Text(
                            text = booking.location,
                            fontSize = 13.sp,
                            color = Brand.TextSecondary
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
                        .background(Brand.PrimaryTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Hotel,
                        contentDescription = null,
                        tint = Brand.Primary.copy(alpha = 0.55f),
                        modifier = Modifier.size(48.dp)
                    )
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
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.weight(1f)
                            )
                            YadadriOutlinedButton(
                                text = "Cancel",
                                onClick = { onCancelClick(booking.id) },
                                icon = Icons.Filled.Cancel,
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.fillMaxWidth(0.5f),
                                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            )
                        }
                    }
                    BookingStatus.CHECKED_IN -> {
                        // Check-out is done by the lodge, so the card only opens the booking.
                        YadadriButton(
                            text = actionLabel,
                            onClick = onClick,
                            icon = Icons.Filled.Visibility,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    BookingStatus.COMPLETED -> {
                        // Three buttons side by side squeezed the labels into a single
                        // character per line, so they stack full width instead.
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            YadadriButton(
                                text = actionLabel,
                                onClick = onClick,
                                icon = Icons.Filled.Visibility,
                                contentPadding = PaddingValues(horizontal = 10.dp),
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
                                contentPadding = PaddingValues(horizontal = 10.dp),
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
                                contentPadding = PaddingValues(horizontal = 10.dp),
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
                                contentPadding = PaddingValues(horizontal = 10.dp),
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
    // Soft-tinted status pills: amber pending, green confirmed, slate completed, red cancelled.
    val (bgColor, textColor) = when (status) {
        BookingStatus.PENDING, BookingStatus.PENDING_PAYMENT, BookingStatus.PENDING_VERIFICATION ->
            Color(0xFFFEF3C7) to Color(0xFF92400E)
        BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN ->
            Color(0xFFDCFCE7) to Color(0xFF166534)
        BookingStatus.COMPLETED ->
            Color(0xFFF1F5F9) to Brand.TextSecondary
        BookingStatus.CANCELLED, BookingStatus.REFUNDED, BookingStatus.EXPIRED, BookingStatus.NO_SHOW ->
            Color(0xFFFEE2E2) to Color(0xFF991B1B)
    }

    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .background(bgColor, RoundedCornerShape(Brand.RadiusPill))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = status.value.replace("_", " ").replace("no show", "No Show").capitalize(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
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
            tint = Brand.Primary,
            modifier = Modifier.size(16.dp).padding(end = 4.dp)
        )
        Column {
            Text(
                text = label,
                fontSize = 11.sp,
                color = Brand.TextSecondary
            )
            Text(
                text = date,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Brand.TextPrimary
            )
        }
    }
}