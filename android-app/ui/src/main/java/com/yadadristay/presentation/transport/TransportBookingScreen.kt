package com.yadadristay.presentation.transport

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.presentation.components.EmptyState
import com.yadadristay.presentation.components.YadadriButton
import com.yadadristay.presentation.components.ScreenTopBar
import com.yadadristay.presentation.components.YadadriTextField
import com.yadadristay.presentation.navigation.NavigationRoute

@Composable
fun TransportBookingScreen(
    viewModel: TransportBookingViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = "Book Transport")

        if (uiState.createdReference != null) {
            // Success and form are two branches of one stable if/else: an early
            // return inside a composable lambda leaves Compose's group stack
            // unbalanced and crashes with IndexOutOfBoundsException on recompose.
            EmptyState(
                icon = Icons.Filled.CheckCircle,
                title = "Transport requested",
                message = "Reference ${uiState.createdReference}. The team will call you on ${uiState.contactPhone} to confirm the vehicle.",
                actionText = "Back to transport",
                onActionClick = { onNavigate(NavigationRoute.Transport) },
                modifier = Modifier.padding(top = 40.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Vehicle",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    viewModel.vehicleOptions.forEach { option ->
                        val selected = option.apiValue == uiState.vehicle.apiValue
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { viewModel.selectVehicle(option) }
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = option.icon, fontSize = 22.sp)
                            Text(
                                text = option.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                YadadriTextField(
                    label = "Pickup",
                    value = uiState.pickup,
                    onValueChange = { viewModel.setPickup(it) },
                    placeholder = "Pickup location"
                )
                YadadriTextField(
                    label = "Destination",
                    value = uiState.destination,
                    onValueChange = { viewModel.setDestination(it) },
                    placeholder = "Destination"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Passengers", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.setPassengers(uiState.passengers - 1) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "Fewer passengers")
                        }
                        Text(text = "${uiState.passengers}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { viewModel.setPassengers(uiState.passengers + 1) }) {
                            Icon(Icons.Filled.Add, contentDescription = "More passengers")
                        }
                    }
                }

                YadadriTextField(
                    label = "Date (YYYY-MM-DD)",
                    value = uiState.travelDate,
                    onValueChange = { viewModel.setTravelDate(it) },
                    placeholder = "2026-12-06"
                )
                YadadriTextField(
                    label = "Pickup time (24-hour)",
                    value = uiState.travelTime,
                    onValueChange = { viewModel.setTravelTime(it) },
                    placeholder = "10:30"
                )
                YadadriTextField(
                    label = "Contact number",
                    value = uiState.contactPhone,
                    onValueChange = { viewModel.setContactPhone(it) },
                    placeholder = "10-digit mobile number",
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone
                    )
                )
                YadadriTextField(
                    label = "Notes (optional)",
                    value = uiState.notes,
                    onValueChange = { viewModel.setNotes(it) },
                    placeholder = "Luggage, wheelchair, etc."
                )

                uiState.errorMessage?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }

                YadadriButton(
                    text = "Request transport",
                    onClick = { viewModel.submit() },
                    modifier = Modifier.fillMaxWidth(),
                    isLoading = uiState.isSubmitting,
                    enabled = !uiState.isSubmitting
                )
            }
        }
    }
}
