package com.yadadristay.presentation.transport

import com.yadadristay.ui.theme.Brand
import androidx.compose.foundation.clickable
import com.yadadristay.presentation.components.Str
import com.yadadristay.presentation.components.str
import com.yadadristay.presentation.components.LoadingOverlay
import com.yadadristay.presentation.components.SectionHeader
import com.yadadristay.presentation.components.EmptyState
import com.yadadristay.presentation.components.YadadriButton
import com.yadadristay.presentation.components.YadadriOutlinedButton
import com.yadadristay.presentation.components.DividerItem
import com.yadadristay.presentation.components.LocationInfo
import com.yadadristay.presentation.components.InfoItem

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
import androidx.compose.material3.Divider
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
import com.yadadristay.presentation.components.rememberSyncTick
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
import com.yadadristay.presentation.navigation.NavigationRoute
import com.yadadristay.domain.model.TransportRequestUiModel
import com.yadadristay.domain.model.TransportStatus
import com.yadadristay.domain.model.VehicleType
import com.yadadristay.presentation.transport.TransportFilter
import com.yadadristay.presentation.transport.TransportViewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.AttachMoney
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun TransportScreen(
    viewModel: TransportViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val syncTick = rememberSyncTick()
    LaunchedEffect(syncTick) {
        if (syncTick > 0) viewModel.loadRequests()
    }
    val filteredRequests = viewModel.filteredRequests

    LoadingOverlay(isLoading = uiState.isLoading && uiState.requests.isEmpty()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            item {
                TopAppBar(
                    modifier = Modifier.fillMaxWidth(),
                    title = {
                        Text(
                            text = str(LocalContext.current, Str.profile_transport),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    actions = {
                        IconButton(onClick = { onNavigate(NavigationRoute.TransportBook) }) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Book Transport",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            }

            // Book New Transport Card
            item {
                BookTransportCard(onClick = { onNavigate(NavigationRoute.TransportBook) })
            }

            // Filter Chips
            item {
                TransportFilterChips(
                    selectedFilter = uiState.selectedFilter,
                    onFilterClick = { viewModel.setFilter(it) }
                )
            }

            // Transport Requests
            item {
                SectionHeader(
                    title = str(LocalContext.current, Str.profile_transport),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (filteredRequests.isEmpty() && !uiState.isLoading) {
                item {
                    EmptyState(
                        icon = Icons.Filled.DirectionsCar,
                        title = "No transport requests yet",
                        message = "Request a cab, auto or van for your temple trip and it will show up here.",
                        actionText = "Book transport",
                        onActionClick = { onNavigate(NavigationRoute.TransportBook) },
                        modifier = Modifier.padding(top = 100.dp)
                    )
                }
            } else {
                item {
                    // Nesting a LazyColumn inside another LazyColumn gives the inner list
                    // an unbounded max height and crashes on measure, so the cards are
                    // laid out in a plain Column and the outer list does the scrolling.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        filteredRequests.forEach { request ->
                            TransportCard(
                                request = request,
                                onClick = { onNavigate(NavigationRoute.TransportDetail(requestId = request.id)) },
                                onCancelClick = { viewModel.cancelRequest(request.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun BookTransportCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth().padding(16.dp)
) {
    // White card, 16dp radius, brand-tinted icon tile.
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(Brand.RadiusCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = str(LocalContext.current, Str.profile_book_transport),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brand.TextPrimary
                    )
                    Text(
                        text = "Book a ride to the temple or station",
                        fontSize = 14.sp,
                        color = Brand.TextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(Brand.PrimaryTint, RoundedCornerShape(Brand.RadiusInput)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsCar,
                        contentDescription = null,
                        tint = Brand.Primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Text(
                text = "Cabs, autos and buses around Yadagirigutta",
                fontSize = 13.sp,
                color = Brand.TextSecondary
            )
        }
    }
}


@Composable
fun TransportFilterChips(
    selectedFilter: TransportFilter,
    onFilterClick: (TransportFilter) -> Unit,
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
            items(TransportFilter.values()) { filter ->
                val isSelected = selectedFilter == filter
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .background(
                            if (isSelected) Brand.Primary else Brand.Surface,
                            RoundedCornerShape(Brand.RadiusPill)
                        )
                        .clickable { onFilterClick(filter) }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter.displayName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isSelected) Color.White else Brand.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun TransportCard(
    request: TransportRequestUiModel,
    onClick: () -> Unit,
    onCancelClick: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // White card, 16dp radius, hairline border.
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Brand.RadiusCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        onClick = onClick
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Header with status and vehicle type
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
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = request.vehicleType.icon,
                                fontSize = 20.sp
                            )
                            Text(
                                text = request.vehicleType.displayName,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Brand.TextPrimary
                            )
                        }
                        Text(
                            text = request.route,
                            fontSize = 13.sp,
                            color = Brand.TextSecondary
                        )
                    }
                    TransportStatusChip(status = request.status)
                }
            }

            // Details
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Pickup/Dropoff
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LocationInfo(
                        label = str(LocalContext.current, Str.pickup),
                        location = request.pickupLocation,
                        time = request.pickupTime,
                        icon = Icons.Filled.LocationOn,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LocationInfo(
                        label = str(LocalContext.current, Str.dropoff),
                        location = request.dropoffLocation,
                        time = request.dropoffTime,
                        icon = Icons.Filled.LocationOn,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                DividerItem()

                // Trip info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    InfoItem(
                        icon = Icons.Filled.Schedule,
                        value = request.duration
                    )
                    InfoItem(
                        icon = Icons.Filled.Straighten,
                        value = request.distance
                    )
                    InfoItem(
                        icon = Icons.Filled.AttachMoney,
                        value = "₹${request.fare}"
                    )
                }

                DividerItem()

                // Actions based on status
                when (request.status) {
                    TransportStatus.PENDING, TransportStatus.CONFIRMED -> {
                        YadadriOutlinedButton(
                            text = str(LocalContext.current, Str.cancel_ride),
                            onClick = { onCancelClick(request.id) },
                            icon = Icons.Filled.Cancel,
                            modifier = Modifier.fillMaxWidth(),
                            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        )
                    }
                    TransportStatus.ARRANGED, TransportStatus.IN_PROGRESS -> {
                        Text(
                            text = "The lodge will call you with the driver and vehicle details.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TransportStatus.COMPLETED, TransportStatus.CANCELLED -> {
                        YadadriButton(
                            text = str(LocalContext.current, Str.view_booking_details),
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

@Composable
fun TransportStatusChip(status: TransportStatus) {
    val (bgColor, textColor) = when (status) {
        TransportStatus.PENDING -> Color(0xFFFEF3C7) to Color(0xFF92400E)
        TransportStatus.CONFIRMED -> Color(0xFFDCFCE7) to Color(0xFF166534)
        TransportStatus.ARRANGED, TransportStatus.IN_PROGRESS -> Brand.PrimaryTint to Brand.Primary
        TransportStatus.COMPLETED -> Color(0xFFF1F5F9) to Brand.TextSecondary
        TransportStatus.CANCELLED -> Color(0xFFFEE2E2) to Color(0xFF991B1B)
    }

    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .background(bgColor, RoundedCornerShape(Brand.RadiusPill))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = status.displayName,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}