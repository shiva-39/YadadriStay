package com.yadadristay.owner

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
        var showAddLodge by remember { mutableStateOf(false) }
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when {
                state.checkingSession -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                !state.loggedIn -> when {
                    state.registeredForApproval -> PendingApprovalScreen(state, vm)
                    else -> LoginScreen(state, vm)
                }
                showAddLodge -> AddLodgeScreen(state, vm, onClose = { showAddLodge = false })
                else -> OwnerHome(state, vm, onAddLodge = { showAddLodge = true })
            }
        }
    }
}

@Composable
private fun LoginScreen(state: OwnerUiState, vm: OwnerViewModel) {
    val isRegister = state.authMode == "register"
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Yadadri Stay Owner", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
        Spacer(Modifier.height(6.dp))
        Text(if (isRegister) "New lodge owner sign up" else "Lodge owner login", fontSize = 14.sp, color = Color.Gray)
        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!isRegister) {
                Button(onClick = { vm.switchAuthMode("login") }, enabled = !state.loading) { Text("Log in") }
                OutlinedButton(onClick = { vm.switchAuthMode("register") }, enabled = !state.loading) { Text("Sign up") }
            } else {
                OutlinedButton(onClick = { vm.switchAuthMode("login") }, enabled = !state.loading) { Text("Log in") }
                Button(onClick = { vm.switchAuthMode("register") }, enabled = !state.loading) { Text("Sign up") }
            }
        }
        Spacer(Modifier.height(20.dp))

        if (isRegister) {
            OutlinedTextField(
                value = state.fullName,
                onValueChange = vm::onFullNameChange,
                label = { Text("Full name") },
                singleLine = true,
                enabled = !state.otpSent && !state.loading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
        }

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
        state.authNotice?.let {
            Spacer(Modifier.height(10.dp))
            Surface(color = Color(0xFFFFF3E0), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(it, color = Color(0xFF8D4E00), fontSize = 13.sp, modifier = Modifier.padding(12.dp))
            }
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
                    Text(if (isRegister) "Verify and create account" else "Verify and log in")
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
            if (isRegister) {
                "New lodge owner accounts go to the admin for approval. You can log in after the admin approves your account."
            } else {
                "Only approved lodge owners and the platform admin can log in. New here? Tap Sign up."
            },
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}

@Composable
private fun PendingApprovalScreen(state: OwnerUiState, vm: OwnerViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Request sent for approval", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
        Spacer(Modifier.height(12.dp))
        Text(
            "Your lodge owner account for +91 ${state.phone} is sent to the admin for approval.",
            fontSize = 14.sp,
            color = Color(0xFF424242)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "After the admin approves your account, log in with your mobile number and OTP.",
            fontSize = 13.sp,
            color = Color.Gray
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = vm::backToLogin, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text("Back to login")
        }
    }
}

@Composable
private fun OwnerHome(state: OwnerUiState, vm: OwnerViewModel, onAddLodge: () -> Unit) {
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

        // Owner dashboard summary
        val stats = state.stats
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OwnerStatTile("Rooms occupied today", "${stats.occupiedRooms}", Modifier.weight(1f))
                OwnerStatTile("Rooms available today", "${stats.availableRooms}", Modifier.weight(1f))
                OwnerStatTile("Arrivals today", "${stats.todaysArrivals}", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OwnerStatTile("Upcoming 7 days", "${stats.upcomingReservations}", Modifier.weight(1f))
                OwnerStatTile("Total bookings", "${stats.onlineBookingCount}", Modifier.weight(1f))
                OwnerStatTile("Total rooms", "${stats.totalRooms}", Modifier.weight(1f))
            }
        }

        // Add lodge action
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            OutlinedButton(onClick = onAddLodge) { Text("Add lodge") }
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
private fun AddLodgeScreen(state: OwnerUiState, vm: OwnerViewModel, onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var street by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Yadagirigutta") }
    var pincode by remember { mutableStateOf("508115") }
    var phone by remember { mutableStateOf(state.phone) }
    var description by remember { mutableStateOf("") }
    var roomName by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var totalRooms by remember { mutableStateOf("1") }
    var googleMapsLink by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> imageUri = uri }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Add lodge", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
            TextButton(onClick = onClose, enabled = !state.addingLodge) { Text("Back") }
        }
        Text(
            "Add your lodge, one room type and a photo. The admin will review it.",
            fontSize = 13.sp,
            color = Color.Gray
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Lodge name") },
            singleLine = true,
            enabled = !state.addingLodge,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = street,
            onValueChange = { street = it },
            label = { Text("Street address") },
            singleLine = true,
            enabled = !state.addingLodge,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("City") },
                singleLine = true,
                enabled = !state.addingLodge,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = pincode,
                onValueChange = { pincode = it.filter { c -> c.isDigit() }.take(6) },
                label = { Text("Pincode") },
                singleLine = true,
                enabled = !state.addingLodge,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
            label = { Text("Contact phone") },
            singleLine = true,
            enabled = !state.addingLodge,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description (optional)") },
            enabled = !state.addingLodge,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = googleMapsLink,
            onValueChange = { googleMapsLink = it },
            label = { Text("Google Maps link") },
            enabled = !state.addingLodge,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text("First room type", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
        OutlinedTextField(
            value = roomName,
            onValueChange = { roomName = it },
            label = { Text("Room name") },
            singleLine = true,
            enabled = !state.addingLodge,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = price,
                onValueChange = { price = it.filter { c -> c.isDigit() || c == '.' }.take(7) },
                label = { Text("Price per night (₹)") },
                singleLine = true,
                enabled = !state.addingLodge,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = totalRooms,
                onValueChange = { totalRooms = it.filter { c -> c.isDigit() }.take(3) },
                label = { Text("Total rooms") },
                singleLine = true,
                enabled = !state.addingLodge,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedButton(
            onClick = { photoPicker.launch("image/*") },
            enabled = !state.addingLodge,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(if (imageUri == null) "Choose lodge photo" else "Photo selected · Change")
        }

        state.info?.let { Text(it, color = SuccessGreen, fontSize = 13.sp) }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }

        Button(
            onClick = {
                vm.createLodge(
                    name = name,
                    street = street,
                    city = city,
                    pincode = pincode,
                    phone = phone,
                    description = description,
                    googleMapsLink = googleMapsLink,
                    roomName = roomName,
                    roomPrice = price,
                    totalRooms = totalRooms,
                    imageUri = imageUri?.toString()
                )
            },
            enabled = !state.addingLodge,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            if (state.addingLodge) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Text("Submit for approval")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun OwnerStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
            Text(label, fontSize = 10.sp, color = Color.Gray, lineHeight = 12.sp)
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
        "pending_payment", "pending" -> { label = "Payment pending"; color = Color(0xFFEF6C00) }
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
