package com.yadadristay.presentation.booking

import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.Color
import com.yadadristay.ui.theme.Brand
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yadadristay.presentation.components.str
import com.yadadristay.presentation.components.*
import com.yadadristay.presentation.navigation.NavigationRoute
import com.yadadristay.presentation.booking.BookingViewModel
import com.yadadristay.presentation.booking.BookingSummaryUiModel
import com.yadadristay.presentation.booking.GuestDetailUiModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KingBed
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Note
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Star
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun BookingScreen(
    lodgeId: String,
    roomCategoryId: String,
    checkIn: String,
    checkOut: String,
    guests: Int,
    rooms: Int,
    viewModel: BookingViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    // Initialize ViewModel with booking parameters
    androidx.compose.runtime.LaunchedEffect(lodgeId, roomCategoryId, checkIn, checkOut, guests, rooms) {
        viewModel.setBookingParams(lodgeId, roomCategoryId, checkIn, checkOut, guests, rooms)
        viewModel.loadBookingSummary()
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // The booking is created first; once the backend returns its id we can move on to payment.
    androidx.compose.runtime.LaunchedEffect(uiState.bookingId) {
        uiState.bookingId?.takeIf { it.isNotBlank() }?.let { id ->
            onNavigate(NavigationRoute.Payment(bookingId = id))
        }
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.bookingSummary == null) {
        // Plain Column: app bar on top, scrollable content below, docked confirm bar inside.
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                navigationIcon = {
                    com.yadadristay.presentation.components.BackButton()
                },
                title = {
                    Text(
                        text = str(LocalContext.current, Str.booking_details),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )

            if (uiState.bookingSummary != null) {
                BookingContent(
                    summary = uiState.bookingSummary!!,
                    guestDetails = uiState.guestDetails,
                    specialRequests = uiState.specialRequests,
                    termsAccepted = uiState.termsAccepted,
                    onGuestDetailsChange = { viewModel.updateGuestDetails(it) },
                    onSpecialRequestsChange = { viewModel.updateSpecialRequests(it) },
                    onAddGuest = { viewModel.addGuest() },
                    onRemoveGuest = { viewModel.removeGuest(it) },
                    onTermsChange = { viewModel.setTermsAccepted(it) },
                    errorMessage = uiState.errorMessage,
                    isSubmitting = uiState.isLoading,
                    onContinueClick = { viewModel.confirmBooking() },
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
            } else if (!uiState.isLoading) {
                val errorMsg = uiState.errorMessage ?: str(LocalContext.current, Str.failed_to_load_booking_details)
                ErrorState(
                    message = errorMsg,
                    onRetry = { viewModel.loadBookingSummary() },
                    modifier = Modifier.fillMaxSize().padding(top = 100.dp)
                )
            }
        }
    }
}

@Composable
fun BookingContent(
    summary: BookingSummaryUiModel,
    guestDetails: List<GuestDetailUiModel>,
    specialRequests: String,
    termsAccepted: Boolean,
    onGuestDetailsChange: (List<GuestDetailUiModel>) -> Unit,
    onSpecialRequestsChange: (String) -> Unit,
    onAddGuest: () -> Unit,
    onRemoveGuest: (Int) -> Unit,
    onTermsChange: (Boolean) -> Unit,
    onContinueClick: () -> Unit,
    errorMessage: String? = null,
    isSubmitting: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    var specialRequestsText by remember { mutableStateOf(specialRequests) }

    // List on top; the white confirm bar is docked right at the bottom of the screen.
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Slim 3-step progress bar: Guest Details -> Review -> Payment.
            item {
                BookingStepBar(current = 2)
            }

            // Booking Summary Card
            item {
                BookingSummaryCard(summary = summary)
            }

            item {
                DividerItem()
            }

            // No guest form: the lodge owner assigns the room. The app only collects the
            // advance and tells the owner to hold the room. Special requests go below.
            item {
                YadadriTextField(
                    label = str(LocalContext.current, Str.special_requests),
                    value = specialRequestsText,
                    onValueChange = { specialRequestsText = it; onSpecialRequestsChange(it) },
                    placeholder = str(LocalContext.current, Str.special_requests_hint),
                    leadingIcon = Icons.Filled.Note,
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Quick-tap request chips that add text to the box above.
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Early Check-in", "High Floor", "Airport Pickup").forEach { chip ->
                        Box(
                            modifier = Modifier
                                .background(Brand.PrimaryTint, RoundedCornerShape(Brand.RadiusPill))
                                .clickable {
                                    if (!specialRequestsText.contains(chip)) {
                                        val next = if (specialRequestsText.isBlank()) {
                                            chip
                                        } else {
                                            specialRequestsText.trimEnd().trimEnd(',') + ", " + chip
                                        }
                                        specialRequestsText = next
                                        onSpecialRequestsChange(next)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = chip,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Brand.Primary
                            )
                        }
                    }
                }
            }

            item {
                DividerItem()
            }

            // Advance notice in a soft amber card.
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Brand.RadiusInput),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = "You are paying an advance reservation amount. This advance is non-refundable.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = Color(0xFF92400E),
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Terms & Conditions
            item {
                TermsCheckbox(
                    isChecked = termsAccepted,
                    onCheckedChange = onTermsChange
                )
            }
        }

        errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // Bottom Confirm Bar
        BottomConfirmBar(
            totalAmount = summary.advanceAmount,
            onClick = onContinueClick,
            enabled = termsAccepted && !isSubmitting
        )
    }
}

@Composable
fun BookingSummaryCard(
    summary: BookingSummaryUiModel,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // White summary card, 16dp radius, hairline border.
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(Brand.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = summary.lodgeName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brand.TextPrimary
                    )
                    Text(
                        text = summary.roomCategoryName,
                        fontSize = 14.sp,
                        color = Brand.TextSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp).padding(end = 4.dp)
                        )
                        Text(
                            text = summary.lodgeLocation,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // Room image placeholder
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(Brand.PrimaryTint, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.KingBed,
                        contentDescription = null,
                        tint = Brand.Primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            DividerItem()

            // Dates and Guests
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryItem(
                    icon = Icons.Filled.CalendarMonth,
                    label = str(LocalContext.current, Str.check_in),
                    value = shortBookingDate(summary.checkInDate),
                    modifier = Modifier.weight(1f)
                )
                SummaryItem(
                    icon = Icons.Filled.CalendarMonth,
                    label = str(LocalContext.current, Str.check_out),
                    value = shortBookingDate(summary.checkOutDate),
                    modifier = Modifier.weight(1f)
                )
                SummaryItem(
                    icon = Icons.Filled.Person,
                    label = str(LocalContext.current, Str.guests),
                    value = "${summary.numberOfGuests}",
                    modifier = Modifier.weight(1f)
                )
                SummaryItem(
                    icon = Icons.Filled.Home,
                    label = "Rooms",
                    value = "${summary.numberOfRooms}",
                    modifier = Modifier.weight(1f)
                )
            }

            DividerItem()

            // Price Breakdown
            Text(
                text = str(LocalContext.current, Str.price_breakdown),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            PriceRow(
                label = "Room charges",
                value = "₹${summary.roomCharges}",
                isTotal = false
            )
            PriceRow(
                label = str(LocalContext.current, Str.taxes_fees),
                value = "₹${summary.taxesAndFees}",
                isTotal = false
            )
            if (summary.discount > 0) {
                PriceRow(
                    label = str(LocalContext.current, Str.discount),
                    value = "-₹${summary.discount}",
                    isTotal = false,
                    valueColor = MaterialTheme.colorScheme.error
                )
            }
            DividerItem()
            PriceRow(
                label = str(LocalContext.current, Str.total_amount),
                value = "₹${summary.totalAmount}",
                isTotal = true
            )
        }
    }
}

@Composable
fun SummaryItem(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(8.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        // One line each: four boxes share the width, so the text must stay short.
        Text(
            text = label,
            fontSize = 10.sp,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            fontSize = 13.sp,
            maxLines = 1,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun PriceRow(
    label: String,
    value: String,
    isTotal: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = if (isTotal) 16.sp else 14.sp,
            fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Normal,
            color = if (isTotal) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = if (isTotal) 18.sp else 14.sp,
            fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Medium,
            color = if (isTotal) MaterialTheme.colorScheme.primary else valueColor
        )
    }
}

@Composable
fun GuestDetailCard(
    guest: GuestDetailUiModel,
    index: Int,
    onChange: (GuestDetailUiModel) -> Unit,
    onRemove: () -> Unit,
    isPrimary: Boolean,
    canRemove: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isPrimary) {
                        Box(
                            modifier = Modifier.padding(end = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = str(LocalContext.current, Str.primary_guest),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = "Guest",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (canRemove) {
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove guest",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                YadadriTextField(
                    label = str(LocalContext.current, Str.full_name),
                    value = guest.fullName,
                    onValueChange = { onChange(guest.copy(fullName = it)) },
                    placeholder = str(LocalContext.current, Str.enter_full_name),
                    leadingIcon = Icons.Filled.Person,
                    isError = guest.fullNameError != null,
                    errorText = guest.fullNameError
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    YadadriTextField(
                        label = str(LocalContext.current, Str.email),
                        value = guest.email,
                        onValueChange = { onChange(guest.copy(email = it)) },
                        placeholder = str(LocalContext.current, Str.enter_email),
                        leadingIcon = Icons.Filled.Email,
                        keyboardOptions = KeyboardOptions.Default.copy(
                            keyboardType = KeyboardType.Email
                        ),
                        isError = guest.emailError != null,
                        errorText = guest.emailError,
                        modifier = Modifier.fillMaxWidth(0.5f)
                    )
                    YadadriTextField(
                        label = "Phone",
                        value = guest.phone,
                        onValueChange = { onChange(guest.copy(phone = it)) },
                        placeholder = str(LocalContext.current, Str.enter_phone),
                        leadingIcon = Icons.Filled.Phone,
                        keyboardOptions = KeyboardOptions.Default.copy(
                            keyboardType = KeyboardType.Phone
                        ),
                        isError = guest.phoneError != null,
                        errorText = guest.phoneError,
                        modifier = Modifier.fillMaxWidth(0.5f)
                    )
                }

                YadadriTextField(
                    label = "ID proof",
                    value = guest.idProof,
                    onValueChange = { onChange(guest.copy(idProof = it)) },
                    placeholder = str(LocalContext.current, Str.enter_id_proof),
                    leadingIcon = Icons.Filled.Person,
                    isError = guest.idProofError != null,
                    errorText = guest.idProofError
                )
            }
        }
    }
}

@Composable
fun TermsCheckbox(
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // The whole row is tappable (48dp tall), not only the small checkbox.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!isChecked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = androidx.compose.material3.CheckboxDefaults.colors(
                checkedColor = Brand.Primary,
                uncheckedColor = Brand.TextSecondary
            )
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = str(LocalContext.current, Str.terms_agreement),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = Brand.TextPrimary
        )
    }
}

@Composable
fun BookingStepBar(current: Int, modifier: Modifier = Modifier.fillMaxWidth()) {
    val steps = listOf("Stay", "Review", "Payment")
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, label ->
            val step = index + 1
            val active = step <= current
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(
                            if (active) Brand.Primary else Brand.Divider,
                            androidx.compose.foundation.shape.CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$step",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else Brand.TextSecondary
                    )
                }
                Text(
                    text = "  $label",
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) Brand.TextPrimary else Brand.TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun BottomConfirmBar(
    totalAmount: Int,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // White sticky bar with a hairline on top, trust line, amount on the left, CTA on the right.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Brand.Surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Brand.Divider)
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = Brand.Success,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "  SSL Encrypted · Instant Confirmation",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Brand.Success
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Advance to pay",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Brand.TextSecondary
                    )
                    Text(
                        text = "₹$totalAmount",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brand.TextPrimary
                    )
                }
                YadadriButton(
                    text = str(LocalContext.current, Str.proceed_to_payment) + " · ₹$totalAmount",
                    onClick = onClick,
                    enabled = enabled,
                    modifier = Modifier.width(230.dp)
                )
            }
        }
    }
}
/** "2026-12-02" -> "2 Dec" so four summary cells fit on a phone screen. */
private fun shortBookingDate(iso: String): String = try {
    java.time.LocalDate.parse(iso.take(10))
        .format(java.time.format.DateTimeFormatter.ofPattern("d MMM"))
} catch (e: Exception) {
    iso
}
