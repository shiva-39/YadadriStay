package com.yadadristay.owner

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

private val BrandGreen = Color(0xFF2D493B)
private val BrandCoral = Color(0xFFFF7F50)
private val BrandBackground = Color(0xFFF7F5F0)
private val SuccessGreen = Color(0xFF2E7D32)

@Composable
fun OwnerRoot(vm: OwnerViewModel = hiltViewModel()) {
    val state by vm.state.collectAsState()

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = BrandGreen,
            onPrimary = Color.White,
            secondary = BrandCoral,
            background = BrandBackground,
            surface = Color.White
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when {
                state.checkingSession -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                !state.loggedIn -> LoginScreen(state, vm)
                else -> OwnerHome(state, vm)
            }
        }
    }
}

@Composable
private fun LoginScreen(state: OwnerUiState, vm: OwnerViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Yadadri Stay Owner", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
        Spacer(Modifier.height(6.dp))
        Text("Lodge owner login", fontSize = 14.sp, color = Color.Gray)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = state.phone,
            onValueChange = vm::onPhoneChange,
            label = { Text("Mobile number") },
            prefix = { Text("+91 ") },
            singleLine = true,
            enabled = !state.otpSent && !state.loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )

        if (state.otpSent) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.otp,
                onValueChange = vm::onOtpChange,
                label = { Text("6 digit OTP") },
                singleLine = true,
                enabled = !state.loading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth()
            )
        }

        state.info?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = SuccessGreen, fontSize = 13.sp)
        }
        state.devCode?.let {
            Spacer(Modifier.height(6.dp))
            Text("Development OTP: $it", color = BrandCoral, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        state.error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }

        Spacer(Modifier.height(20.dp))

        if (!state.otpSent) {
            Button(
                onClick = vm::sendOtp,
                enabled = !state.loading,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                if (state.loading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Send OTP")
                }
            }
        } else {
            Button(
                onClick = vm::verifyOtp,
                enabled = !state.loading && state.otp.length == 6,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                if (state.loading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Verify and log in")
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = vm::changeNumber, enabled = !state.loading) { Text("Change number") }
                if (state.resendIn > 0) {
                    Text("Resend in ${state.resendIn}s", fontSize = 12.sp, color = Color.Gray)
                } else {
                    TextButton(onClick = vm::sendOtp, enabled = !state.loading) { Text("Resend OTP") }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Only registered lodge owners can log in here.",
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}

@Composable
private fun OwnerHome(state: OwnerUiState, vm: OwnerViewModel) {
    var showAll by remember { mutableStateOf(false) }
    val today = LocalDate.now(ZoneId.of("Asia/Kolkata")).toString()
    val todayList = state.bookings.filter { it.isActiveToday(today) }
    val shownList = if (showAll) state.bookings else todayList

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }
        LaunchedEffect(Unit) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Yadadri Stay Owner", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
                Text(
                    "Hi, ${state.ownerName.ifBlank { "Owner" }}",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
            }
            TextButton(onClick = { vm.refreshBookings() }, enabled = !state.refreshing) {
                Text(if (state.refreshing) "..." else "Refresh")
            }
            TextButton(onClick = vm::logout) { Text("Logout") }
        }

        // New booking banner
        state.banner?.let { banner ->
            Surface(
                color = BrandCoral,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { vm.dismissMessage() }
            ) {
                Text(
                    banner,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        state.info?.let {
            Text(it, color = SuccessGreen, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }

        // Tabs
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!showAll) {
                Button(onClick = { showAll = false }) { Text("Today (${todayList.size})") }
                OutlinedButton(onClick = { showAll = true }) { Text("All (${state.bookings.size})") }
            } else {
                OutlinedButton(onClick = { showAll = false }) { Text("Today (${todayList.size})") }
                Button(onClick = { showAll = true }) { Text("All (${state.bookings.size})") }
            }
        }

        when {
            state.refreshing && state.bookings.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            shownList.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (showAll) "No bookings yet." else "No bookings for today.",
                    fontSize = 15.sp,
                    color = Color.Gray
                )
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(shownList, key = { it.id }) { booking ->
                    BookingCard(booking, state.actingOn, vm)
                }
            }
        }
    }
}

@Composable
private fun BookingCard(booking: OwnerBooking, actingOn: String?, vm: OwnerViewModel) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    booking.bookingNumber.ifBlank { booking.id },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(booking.status)
            }

            Text(
                booking.guestName + if (booking.guestPhone.isNotBlank()) " · ${booking.guestPhone}" else "",
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )

            val place = listOf(booking.lodge?.name.orEmpty(), booking.roomCategory?.name.orEmpty())
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (place.isNotBlank()) {
                Text(place, fontSize = 13.sp, color = Color.Gray)
            }

            Text(
                "Check-in ${booking.checkInDay}  →  Check-out ${booking.checkOutDay}",
                fontSize = 13.sp
            )
            Text(
                "${booking.rooms} room(s) · ${booking.nights} night(s) · ${booking.guests?.total ?: 0} guest(s)",
                fontSize = 13.sp
            )
            Text(
                "Total ₹${booking.pricing.totalAmount.roundToInt()} · Advance ₹${booking.pricing.advanceAmount.roundToInt()}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            booking.specialRequests?.takeIf { it.isNotBlank() }?.let {
                Text("Note: $it", fontSize = 12.sp, color = Color.Gray)
            }

            when (booking.status) {
                "confirmed" -> {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { vm.checkIn(booking.id) },
                        enabled = actingOn == null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (actingOn == booking.id) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Check in guest")
                        }
                    }
                }
                "checked_in" -> {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { vm.checkOut(booking.id) },
                        enabled = actingOn == null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (actingOn == booking.id) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Check out guest")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(status: String) {
    val label: String
    val color: Color
    when (status) {
        "confirmed" -> { label = "Confirmed"; color = SuccessGreen }
        "checked_in" -> { label = "Checked in"; color = Color(0xFF1565C0) }
        "checked_out", "completed" -> { label = "Completed"; color = Color(0xFF455A64) }
        "cancelled" -> { label = "Cancelled"; color = Color(0xFFC62828) }
        "pending_payment", "pending_verification", "pending" -> { label = "Payment pending"; color = Color(0xFFEF6C00) }
        else -> { label = status.replace('_', ' ').replaceFirstChar { it.uppercase() }; color = Color(0xFF616161) }
    }
    Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
        Text(
            label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
