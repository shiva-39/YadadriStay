package com.yadadristay.presentation.booking

import com.yadadristay.presentation.components.Str

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import com.yadadristay.presentation.components.str
import com.yadadristay.presentation.components.*
import com.yadadristay.presentation.navigation.NavigationRoute
import com.yadadristay.presentation.booking.RoomSelectionViewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KingBed
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Home
import com.yadadristay.presentation.booking.RoomCategoryUiModel
import com.yadadristay.presentation.booking.RoomUiModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun RoomSelectionScreen(
    lodgeId: String,
    roomCategoryId: String,
    viewModel: RoomSelectionViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showCheckInPicker by remember { mutableStateOf(false) }
    var showCheckOutPicker by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(lodgeId, roomCategoryId) {
        viewModel.loadRoomCategory(lodgeId, roomCategoryId)
    }

    if (showCheckInPicker) {
        StayDatePickerDialog(
            initialDate = uiState.checkInDate,
            onDismiss = { showCheckInPicker = false },
            onConfirm = { picked ->
                showCheckInPicker = false
                val checkOut = uiState.checkOutDate
                // Check-out always has to be after check-in.
                val nextDay = shiftDate(picked, 1)
                viewModel.updateDates(
                    picked,
                    if (checkOut != null && checkOut > picked) checkOut else nextDay
                )
            }
        )
    }

    if (showCheckOutPicker) {
        StayDatePickerDialog(
            initialDate = uiState.checkOutDate,
            onDismiss = { showCheckOutPicker = false },
            onConfirm = { picked ->
                showCheckOutPicker = false
                val checkIn = uiState.checkInDate ?: picked
                viewModel.updateDates(checkIn, if (picked > checkIn) picked else shiftDate(checkIn, 1))
            }
        )
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.roomCategory == null) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                navigationIcon = {
                    com.yadadristay.presentation.components.BackButton()
                },
                title = {
                    val titleText = uiState.roomCategory?.name ?: str(LocalContext.current, Str.select_room)
                    Text(
                        text = titleText,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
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
                    onDateChange = { checkIn, checkOut ->
                        viewModel.updateDates(checkIn, checkOut)
                    },
                    onCheckInClick = { showCheckInPicker = true },
                    onCheckOutClick = { showCheckOutPicker = true },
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
                    onRetry = { viewModel.loadRoomCategory(lodgeId, roomCategoryId) },
                    modifier = Modifier.fillMaxSize().padding(top = 100.dp)
                )
            }
        }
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
    onDateChange: (String, String) -> Unit,
    onCheckInClick: () -> Unit,
    onCheckOutClick: () -> Unit,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Room Category Info
        item {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Category header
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
                            text = roomCategory.name,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = roomCategory.description,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "₹${roomCategory.pricePerNight}/night",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (roomCategory.originalPrice != null && roomCategory.originalPrice!! > roomCategory.pricePerNight) {
                            Text(
                                text = "₹${roomCategory.originalPrice}",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                            Text(
                                text = "${roomCategory.discountPercent}% OFF",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                DividerItem()

                // Dates selector
                DateRangeSelector(
                    checkInDate = checkInDate,
                    checkOutDate = checkOutDate,
                    onCheckInClick = onCheckInClick,
                    onCheckOutClick = onCheckOutClick
                )

                DividerItem()

                // Capacity & Amenities
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        value = roomCategory.bedType,
                        modifier = Modifier.weight(1f)
                    )
                    InfoChip(
                        icon = Icons.Filled.Wifi,
                        label = "WiFi",
                        value = if (roomCategory.hasWifi) "Included" else "Not available",
                        modifier = Modifier.weight(1f)
                    )
                }

                DividerItem()

                // Available Rooms
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Available rooms",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (availableRooms.isEmpty()) {
                    EmptyState(
                        icon = Icons.Filled.Home,
                        title = str(LocalContext.current, Str.no_rooms_available),
                        message = str(LocalContext.current, Str.try_different_dates),
                        modifier = Modifier.padding(top = 50.dp)
                    )
                } else {
                    availableRooms.forEach { room ->
                        RoomSelectionCard(
                            room = room,
                            isSelected = selectedRooms.contains(room),
                            onToggle = { onRoomToggle(room) }
                        )
                    }
                }
            }
        }

        // Bottom Summary Bar
        item {
            BottomSummaryBar(
                selectedCount = selectedRooms.size,
                pricePerNight = roomCategory.pricePerNight,
                nights = calculateNights(checkInDate, checkOutDate),
                onClick = {
                    if (selectedRooms.isNotEmpty()) onContinueClick()
                },
                enabled = selectedRooms.isNotEmpty()
            )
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
        horizontalArrangement = Arrangement.spacedBy(12.dp)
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
            .padding(12.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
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
        onClick = onToggle
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Room number
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = room.number,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Room ${room.number}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!room.isAvailable) {
                        Text(
                            text = str(LocalContext.current, Str.not_available),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Text(
                    text = room.floorDescription,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    room.features.take(3).forEach { feature ->
                        // Use a simple Box instead of Chip
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(16.dp))
                        ) {
                            Text(
                                text = feature,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Selection checkbox
            Checkbox(
                checked = isSelected,
                onCheckedChange = { _ -> onToggle() },
                colors = androidx.compose.material3.CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
fun BottomSummaryBar(
    selectedCount: Int,
    pricePerNight: Int,
    nights: Int,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val totalPrice = pricePerNight * nights * selectedCount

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
                        text = "Selected rooms",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$nights ${if (nights == 1) "night" else "nights"} · $selectedCount ${if (selectedCount == 1) "room" else "rooms"}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = str(LocalContext.current, Str.total_price),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "₹$totalPrice",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            YadadriButton(
                text = str(LocalContext.current, Str.continue_to_booking),
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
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
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = value,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
    }
}

/** Calendar date shifted by [days], as `yyyy-MM-dd`. */
private fun shiftDate(date: String, days: Int): String {
    return try {
        val format = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val parsed = format.parse(date)
        if (parsed == null) date else format.format(java.util.Date(parsed.time + days * 86_400_000L))
    } catch (e: Exception) {
        date
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StayDatePickerDialog(
    initialDate: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val format = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US) }
    val initialMillis = remember(initialDate) {
        runCatching { format.parse(initialDate ?: "")?.time }.getOrNull()
    }
    val state = androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) onConfirm(format.format(java.util.Date(millis)))
                }
            ) { Text("OK") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        androidx.compose.material3.DatePicker(state = state)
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

fun calculateNightsUnused(checkIn: String?, checkOut: String?): Int {
    // Simplified - return 1 for now
    return 1
}