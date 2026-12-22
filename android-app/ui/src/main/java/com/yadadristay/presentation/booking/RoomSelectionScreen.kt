package com.yadadristay.presentation.booking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KingBed
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.presentation.components.rememberSyncTick
import com.yadadristay.presentation.auth.BrandHeroBrush
import com.yadadristay.presentation.components.BackButton
import com.yadadristay.presentation.components.EmptyState
import com.yadadristay.presentation.components.ErrorState
import com.yadadristay.presentation.components.LoadingOverlay
import com.yadadristay.presentation.components.StayDatePickerSheet
import com.yadadristay.presentation.components.Str
import com.yadadristay.presentation.components.YadadriButton
import com.yadadristay.presentation.components.str
import com.yadadristay.presentation.navigation.NavigationRoute
import com.yadadristay.ui.theme.Brand

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomSelectionScreen(
    lodgeId: String,
    roomCategoryId: String,
    checkIn: String = "",
    checkOut: String = "",
    viewModel: RoomSelectionViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val syncTick = rememberSyncTick()
    var showCheckInPicker by remember { mutableStateOf(false) }
    var showCheckOutPicker by remember { mutableStateOf(false) }

    LaunchedEffect(lodgeId, roomCategoryId, checkIn, checkOut, syncTick) {
        viewModel.loadRoomCategory(lodgeId, roomCategoryId, checkIn, checkOut)
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.roomCategory == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brand.Background)
        ) {
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                navigationIcon = {
                    BackButton(tint = Brand.TextPrimary)
                },
                title = {
                    val titleText = uiState.roomCategory?.name
                        ?: str(LocalContext.current, Str.select_room)
                    Text(
                        text = titleText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.01f).sp,
                        color = Brand.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Brand.Surface,
                    titleContentColor = Brand.TextPrimary
                )
            )

            if (uiState.roomCategory != null) {
                RoomSelectionContent(
                    roomCategory = uiState.roomCategory!!,
                    availableRooms = uiState.availableRooms,
                    selectedRooms = uiState.selectedRooms,
                    checkInDate = uiState.checkInDate,
                    checkOutDate = uiState.checkOutDate,
                    onRoomToggle = { viewModel.toggleRoomSelection(it) },
                    onCheckInClick = { showCheckInPicker = true },
                    onCheckOutClick = { showCheckOutPicker = true },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    onContinueClick = {
                        val state = uiState
                        if (state.checkInDate != null && state.checkOutDate != null && state.selectedRooms.isNotEmpty()) {
                            onNavigate(NavigationRoute.Booking(
                                lodgeId = lodgeId,
                                roomCategoryId = roomCategoryId,
                                checkIn = state.checkInDate!!,
                                checkOut = state.checkOutDate!!,
                                guests = (state.roomCategory?.capacity ?: 1) * state.selectedRooms.size,
                                rooms = state.selectedRooms.size
                            ))
                        }
                    }
                )
            } else if (!uiState.isLoading) {
                ErrorState(
                    message = uiState.errorMessage ?: str(LocalContext.current, Str.failed_to_load_rooms),
                    onRetry = { viewModel.loadRoomCategory(lodgeId, roomCategoryId, checkIn, checkOut) },
                    modifier = Modifier.fillMaxSize().padding(top = 100.dp)
                )
            }
        }
    }

    // Overlay sits above the loaded content.
    if (showCheckInPicker || showCheckOutPicker) {
        StayDatePickerSheet(
            initialCheckIn = uiState.checkInDate,
            initialCheckOut = uiState.checkOutDate,
            onDismiss = {
                showCheckInPicker = false
                showCheckOutPicker = false
            },
            onConfirm = { checkIn, checkOut ->
                showCheckInPicker = false
                showCheckOutPicker = false
                viewModel.updateDates(checkIn, checkOut)
            }
        )
    }
}

@Composable
fun RoomSelectionContent(
    roomCategory: RoomCategoryUiModel,
    availableRooms: List<RoomUiModel>,
    selectedRooms: List<RoomUiModel>,
    checkInDate: String?,
    checkOutDate: String?,
    onRoomToggle: (RoomUiModel) -> Unit,
    onCheckInClick: () -> Unit,
    onCheckOutClick: () -> Unit,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // Scrollable list on top, sticky summary bar docked at the bottom of the screen.
    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp)
        ) {
            // Category summary card
            item {
                CategorySummaryCard(
                    roomCategory = roomCategory,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // Stay dates card
            item {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brand.Surface)
                        .border(1.dp, Brand.Divider, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Stay dates",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brand.TextPrimary
                    )
                    DateRangeSelector(
                        checkInDate = checkInDate,
                        checkOutDate = checkOutDate,
                        onCheckInClick = onCheckInClick,
                        onCheckOutClick = onCheckOutClick
                    )
                }
            }

            // Capacity & amenities
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoChip(
                        icon = Icons.Filled.Person,
                        label = str(LocalContext.current, Str.capacity),
                        value = "${roomCategory.capacity} ${str(LocalContext.current, Str.guests)}",
                        modifier = Modifier.weight(1f)
                    )
                    InfoChip(
                        icon = Icons.Filled.KingBed,
                        label = str(LocalContext.current, Str.bed_type),
                        value = roomCategory.bedType.replaceFirstChar { it.uppercase() },
                        modifier = Modifier.weight(1f)
                    )
                    InfoChip(
                        icon = Icons.Filled.Wifi,
                        label = "WiFi",
                        value = if (roomCategory.hasWifi) "Included" else "Not available",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Available rooms heading
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Available rooms",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.01f).sp,
                        color = Brand.TextPrimary
                    )
                    if (availableRooms.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .background(Brand.PrimaryTint, RoundedCornerShape(Brand.RadiusPill))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${availableRooms.size} rooms",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Brand.Primary
                            )
                        }
                    }
                }
            }

            if (availableRooms.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.Home,
                        title = str(LocalContext.current, Str.no_rooms_available),
                        message = str(LocalContext.current, Str.try_different_dates),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                    )
                }
            } else {
                items(availableRooms) { room ->
                    RoomSelectionCard(
                        room = room,
                        isSelected = selectedRooms.contains(room),
                        onToggle = { onRoomToggle(room) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }

        BottomSummaryBar(
            selectedCount = selectedRooms.size,
            totalPrice = calculateRoomCharges(
                checkInDate,
                checkOutDate,
                roomCategory.pricePerNight,
                roomCategory.weekendPrice,
                selectedRooms.size
            ),
            nights = calculateNights(checkInDate, checkOutDate),
            onClick = {
                if (selectedRooms.isNotEmpty()) onContinueClick()
            },
            enabled = selectedRooms.isNotEmpty()
        )
    }
}

/** White summary card at the top of Room Selection, in the brand palette. */
@Composable
private fun CategorySummaryCard(
    roomCategory: RoomCategoryUiModel,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = roomCategory.name,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.02f).sp,
                    lineHeight = 26.sp,
                    color = Brand.TextPrimary,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                if (roomCategory.availableCount > 0) {
                    Box(
                        modifier = Modifier
                            .background(Brand.PrimaryTint, RoundedCornerShape(Brand.RadiusPill))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${roomCategory.availableCount} left",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Brand.Primary,
                            maxLines = 1
                        )
                    }
                }
            }

            if (roomCategory.description.isNotBlank()) {
                Text(
                    text = roomCategory.description,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = Brand.TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = Brand.Divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "₹${roomCategory.pricePerNight}",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.02f).sp,
                            color = Brand.TextPrimary
                        )
                        Text(
                            text = "/night",
                            fontSize = 12.sp,
                            color = Brand.TextSecondary,
                            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
                        )
                    }
                    if (roomCategory.weekendPrice > roomCategory.pricePerNight) {
                        Text(
                            text = "Weekend (Sat/Sun): ₹${roomCategory.weekendPrice.toInt()}/night",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Brand.TextSecondary
                        )
                    }
                    if (roomCategory.originalPrice != null &&
                        roomCategory.originalPrice!! > roomCategory.pricePerNight
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "₹${roomCategory.originalPrice}",
                                fontSize = 12.5.sp,
                                color = Brand.TextSecondary,
                                textDecoration = TextDecoration.LineThrough
                            )
                            Box(
                                modifier = Modifier
                                    .background(
                                        Brand.Destructive.copy(alpha = 0.10f),
                                        RoundedCornerShape(Brand.RadiusPill)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${roomCategory.discountPercent}% OFF",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Brand.Destructive
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DateRangeSelector(
    checkInDate: String?,
    checkOutDate: String?,
    onCheckInClick: () -> Unit,
    onCheckOutClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RoomDateField(
            label = str(LocalContext.current, Str.check_in),
            value = checkInDate ?: "Select date",
            onClick = onCheckInClick,
            icon = Icons.Filled.CalendarMonth,
            modifier = Modifier.weight(1f)
        )
        RoomDateField(
            label = str(LocalContext.current, Str.check_out),
            value = checkOutDate ?: "Select date",
            onClick = onCheckOutClick,
            icon = Icons.Filled.CalendarMonth,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun InfoChip(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Column(
        modifier = modifier
            .height(96.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brand.Surface)
            .border(1.dp, Brand.Divider, RoundedCornerShape(16.dp))
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(Brand.PrimaryTint, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Brand.Primary,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = Brand.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Brand.TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RoomSelectionCard(
    room: RoomUiModel,
    isSelected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // Selected room: brand border and soft brand tint; unselected: white with hairline border.
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) Brand.Primary else Brand.Divider
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 2.dp else 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Brand.PrimaryTint else Brand.Surface
        ),
        onClick = onToggle
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Room number tile
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .then(
                        if (isSelected) Modifier.background(BrandHeroBrush)
                        else Modifier.background(Brand.PrimaryTint)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = room.number,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isSelected) Color.White else Brand.Primary,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Room ${room.number}",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Brand.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    if (!room.isAvailable) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brand.Destructive.copy(alpha = 0.10f),
                                    RoundedCornerShape(Brand.RadiusPill)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = str(LocalContext.current, Str.not_available),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Brand.Destructive,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (room.floorDescription.isNotBlank()) {
                    Text(
                        text = room.floorDescription,
                        fontSize = 12.5.sp,
                        color = Brand.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (room.features.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        room.features.take(2).forEach { feature ->
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isSelected) Brand.Surface else Brand.PrimaryTint,
                                        RoundedCornerShape(Brand.RadiusPill)
                                    )
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = feature,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Brand.Primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Round select marker: brand ring, filled with a tick when picked.
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Brand.Primary else Brand.Surface)
                    .border(
                        width = if (isSelected) 0.dp else 1.5.dp,
                        color = Brand.Divider,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BottomSummaryBar(
    selectedCount: Int,
    totalPrice: Int,
    nights: Int,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth()
) {

    // White sticky bar with a hairline on top: total on the left, primary CTA on the right.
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp)
            ) {
                Text(
                    text = "$nights ${if (nights == 1) "night" else "nights"} · $selectedCount ${if (selectedCount == 1) "room" else "rooms"}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Brand.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "Room charges",
                        fontSize = 11.5.sp,
                        color = Brand.TextSecondary,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "₹$totalPrice",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brand.TextPrimary,
                        maxLines = 1
                    )
                }
            }
            YadadriButton(
                text = str(LocalContext.current, Str.continue_to_booking),
                onClick = onClick,
                enabled = enabled,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
fun RoomDateField(
    label: String,
    value: String,
    onClick: () -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Brand.TextSecondary,
            maxLines = 1,
            modifier = Modifier.padding(start = 4.dp, bottom = 5.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brand.InputFill)
                .border(1.dp, Brand.Divider, RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(Brand.PrimaryTint, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Brand.Primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Brand.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
        }
    }
}

/** Room cost for the stay: Saturday and Sunday nights use the weekend price, like the server. */
fun calculateRoomCharges(
    checkIn: String?,
    checkOut: String?,
    pricePerNight: Int,
    weekendPrice: Double,
    rooms: Int
): Int {
    val nights = calculateNights(checkIn, checkOut)
    if (checkIn.isNullOrBlank() || rooms <= 0) return pricePerNight * nights * rooms.coerceAtLeast(0)
    return try {
        val start = java.time.LocalDate.parse(checkIn.take(10))
        val sum = (0 until nights).sumOf { offset ->
            val day = start.plusDays(offset.toLong()).dayOfWeek
            val isWeekend = day == java.time.DayOfWeek.SATURDAY || day == java.time.DayOfWeek.SUNDAY
            if (isWeekend && weekendPrice > 0) weekendPrice.toInt() else pricePerNight
        }
        sum * rooms
    } catch (e: Exception) {
        pricePerNight * nights * rooms
    }
}

fun calculateNights(checkIn: String?, checkOut: String?): Int {
    if (checkIn.isNullOrBlank() || checkOut.isNullOrBlank()) return 1
    return try {
        val format = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val inDate = format.parse(checkIn) ?: return 1
        val outDate = format.parse(checkOut) ?: return 1
        val nights = ((outDate.time - inDate.time) / 86_400_000L).toInt()
        if (nights > 0) nights else 1
    } catch (e: Exception) {
        1
    }
}
