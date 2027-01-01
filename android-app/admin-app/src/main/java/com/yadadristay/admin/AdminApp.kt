package com.yadadristay.admin

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val BrandGreen = Color(0xFF2D493B)
private val BrandCoral = Color(0xFFFF7F50)
private val BrandBackground = Color(0xFFF7F5F0)
private val SuccessGreen = Color(0xFF2E7D32)
private val InfoBlue = Color(0xFF1565C0)
private val WarnOrange = Color(0xFFEF6C00)
private val ErrorRed = Color(0xFFC62828)
private val MutedGrey = Color(0xFF616161)

@Composable
fun AdminRoot(vm: AdminViewModel = hiltViewModel()) {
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

                !state.loggedIn -> AdminLogin(state, vm)
                else -> AdminHome(state, vm)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Login
// ---------------------------------------------------------------------------

@Composable
private fun AdminLogin(state: AdminUiState, vm: AdminViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Yadadri Stay Admin", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
        Spacer(Modifier.height(6.dp))
        Text("Super admin login", fontSize = 14.sp, color = Color.Gray)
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
            "Only the single Yadadri Stay platform admin can log in here. There is no admin sign up.",
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}

// ---------------------------------------------------------------------------
// Home shell
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminHome(state: AdminUiState, vm: AdminViewModel) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Yadadri Stay Admin", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
                Text(
                    "Hi, ${state.adminName.ifBlank { "Admin" }}",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
            }
            TextButton(onClick = vm::refresh, enabled = !state.refreshing) {
                Text(if (state.refreshing) "..." else "Refresh")
            }
            TextButton(onClick = vm::logout) { Text("Logout") }
        }

        state.info?.let {
            Text(it, color = SuccessGreen, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp))
        }
        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp))
        }

        val tabs = listOf("Home", "Owners", "Lodges", "Payments", "Users", "Settings")
        ScrollableTabRow(
            selectedTabIndex = state.tab,
            containerColor = Color.White,
            edgePadding = 4.dp
        ) {
            tabs.forEachIndexed { index, label ->
                Tab(
                    selected = state.tab == index,
                    onClick = { vm.selectTab(index) },
                    text = {
                        Text(
                            label,
                            fontSize = 13.sp,
                            fontWeight = if (state.tab == index) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (state.tab) {
                AdminViewModel.TAB_HOME -> DashboardTab(state, vm)
                AdminViewModel.TAB_OWNERS -> OwnersTab(state, vm)
                AdminViewModel.TAB_LODGES -> LodgesTab(state, vm)
                AdminViewModel.TAB_PAYMENTS -> PaymentsTab(state, vm)
                AdminViewModel.TAB_USERS -> UsersTab(state, vm)
                AdminViewModel.TAB_SETTINGS -> SettingsTab(state, vm)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Dashboard tab
// ---------------------------------------------------------------------------

@Composable
private fun DashboardTab(state: AdminUiState, vm: AdminViewModel) {
    val s = state.dashboard
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionTitle("Overview") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Total lodges", "${s.lodges.total}", Modifier.weight(1f))
                StatTile("Pending lodges", "${s.lodges.pending}", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Total owners", "${s.users.lodgeOwners}", Modifier.weight(1f))
                StatTile("Total customers", "${s.users.customers}", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Owner approvals pending", "${s.users.pendingLodgeOwners}", Modifier.weight(1f))
                StatTile("Approved lodges", "${s.lodges.approved}", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Total bookings", "${s.bookings.total}", Modifier.weight(1f))
                StatTile("Failed payments", "${s.payments.failed}", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Total revenue", "₹${s.payments.totalRevenue.roundToInt()}", Modifier.weight(1f))
                StatTile("Pending settlements", "${s.settlements.pending}", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Open complaints", "${s.complaints.open}", Modifier.weight(1f))
                StatTile("Pending reviews", "${s.reviews.pending}", Modifier.weight(1f))
            }
        }
        item { SectionTitle("Recent bookings") }
        if (state.recentBookings.isEmpty()) {
            item { EmptyText("No bookings yet.") }
        } else {
            items(state.recentBookings, key = { it.id }) { booking ->
                RecentBookingCard(booking)
            }
        }
        item { SectionTitle("Quick actions") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.selectTab(AdminViewModel.TAB_OWNERS) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Review lodge owners (${s.users.pendingLodgeOwners} pending)")
                }
                OutlinedButton(onClick = { vm.selectTab(AdminViewModel.TAB_LODGES) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Review lodges (${s.lodges.pending} pending)")
                }
                OutlinedButton(onClick = { vm.selectTab(AdminViewModel.TAB_PAYMENTS) }, modifier = Modifier.fillMaxWidth()) {
                    Text("View payments (${s.payments.failed} failed)")
                }
                OutlinedButton(onClick = { vm.selectTab(AdminViewModel.TAB_USERS) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Manage users")
                }
                OutlinedButton(onClick = { vm.selectTab(AdminViewModel.TAB_SETTINGS) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Platform settings")
                }
            }
        }
    }
}

@Composable
private fun RecentBookingCard(booking: AdminRecentBooking) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "#${booking.bookingNumber.ifBlank { booking.id }}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(booking.status, recentBookingLabel(booking.status), recentBookingColor(booking.status))
            }
            val guest = booking.customer?.fullName?.takeIf { it.isNotBlank() } ?: "Guest"
            Text("Guest: $guest", fontSize = 13.sp)
            Text(
                "Lodge: ${booking.lodge?.name?.ifBlank { "-" } ?: "-"}",
                fontSize = 13.sp,
                color = Color.Gray
            )
            Text(
                "Room: ${booking.roomCategory?.name?.ifBlank { "-" } ?: "-"} · ${booking.rooms} room(s)",
                fontSize = 13.sp,
                color = BrandGreen,
                fontWeight = FontWeight.Medium
            )
            Text(
                "${prettyDate(booking.checkInDate)} to ${prettyDate(booking.checkOutDate)}",
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

private fun recentBookingLabel(status: String): String = when (status) {
    "confirmed" -> "Confirmed"
    "checked_in" -> "Checked in"
    "completed" -> "Completed"
    "pending_payment", "pending" -> "Payment pending"
    "cancelled" -> "Cancelled"
    else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private fun recentBookingColor(status: String): Color = when (status) {
    "confirmed" -> SuccessGreen
    "checked_in" -> InfoBlue
    "pending_payment", "pending" -> WarnOrange
    "cancelled" -> ErrorRed
    else -> MutedGrey
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Text(label, fontSize = 12.sp, color = Color.Gray)
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
        }
    }
}

// ---------------------------------------------------------------------------
// Owners tab (lodge owner approvals)
// ---------------------------------------------------------------------------

@Composable
private fun OwnersTab(state: AdminUiState, vm: AdminViewModel) {
    var approveTarget by remember { mutableStateOf<AdminOwner?>(null) }
    var rejectTarget by remember { mutableStateOf<AdminOwner?>(null) }
    var suspendTarget by remember { mutableStateOf<AdminOwner?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        val filters = listOf(
            "" to "All",
            "pending" to "Pending",
            "approved" to "Approved",
            "rejected" to "Rejected",
            "suspended" to "Suspended"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { (value, label) ->
                if (state.ownerFilter == value) {
                    Button(onClick = { vm.setOwnerFilter(value) }, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                        Text(label, fontSize = 12.sp)
                    }
                } else {
                    OutlinedButton(onClick = { vm.setOwnerFilter(value) }, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                        Text(label, fontSize = 12.sp)
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                state.refreshing && state.owners.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                state.owners.isEmpty() -> EmptyText("No lodge owners found.")

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.owners, key = { it.id }) { owner ->
                        OwnerCard(
                            owner = owner,
                            actingOn = state.actingOn,
                            onApprove = {
                                if (owner.verificationStatus == "pending") {
                                    approveTarget = owner
                                } else {
                                    vm.approveOwner(owner.id, "")
                                }
                            },
                            onReject = { rejectTarget = owner },
                            onSuspend = { suspendTarget = owner }
                        )
                    }
                }
            }
        }
    }

    approveTarget?.let { owner ->
        ReasonDialog(
            title = "Approve ${owner.fullName.ifBlank { owner.phone }}?",
            label = "Notes (optional)",
            confirmText = "Approve",
            required = false,
            danger = false,
            onDismiss = { approveTarget = null },
            onConfirm = { notes -> vm.approveOwner(owner.id, notes) }
        )
    }

    rejectTarget?.let { owner ->
        ReasonDialog(
            title = "Reject ${owner.fullName.ifBlank { owner.phone }}?",
            label = "Rejection reason (required)",
            confirmText = "Reject",
            required = true,
            danger = true,
            onDismiss = { rejectTarget = null },
            onConfirm = { reason -> vm.rejectOwner(owner.id, reason) }
        )
    }

    suspendTarget?.let { owner ->
        ReasonDialog(
            title = "Suspend ${owner.fullName.ifBlank { owner.phone }}?",
            label = "Suspend reason (required)",
            confirmText = "Suspend",
            required = true,
            danger = true,
            onDismiss = { suspendTarget = null },
            onConfirm = { reason -> vm.suspendOwner(owner.id, reason) }
        )
    }
}

@Composable
private fun OwnerCard(
    owner: AdminOwner,
    actingOn: String?,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onSuspend: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    owner.fullName.ifBlank { owner.phone },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusChip(owner.verificationStatus, ownerStatusLabel(owner.verificationStatus), ownerStatusColor(owner.verificationStatus))
            }

            val contact = listOfNotNull(
                owner.phone.takeIf { it.isNotBlank() }?.let { "+91 $it" },
                owner.email?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (contact.isNotBlank()) {
                Text(contact, fontSize = 13.sp, color = Color.Gray)
            }
            if (!owner.businessName.isNullOrBlank()) {
                Text("Business: ${owner.businessName}", fontSize = 13.sp)
            }
            Text(
                "${owner.lodgeCount} lodge(s) · Requested ${prettyDate(owner.createdAt)}",
                fontSize = 12.sp,
                color = Color.Gray
            )
            owner.verificationNotes?.takeIf { it.isNotBlank() }?.let {
                Text("Note: $it", fontSize = 12.sp, color = MutedGrey)
            }

            val busy = actingOn != null
            when (owner.verificationStatus) {
                "pending" -> {
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onApprove, enabled = !busy, modifier = Modifier.weight(1f)) {
                            if (actingOn == owner.id) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Approve")
                            }
                        }
                        OutlinedButton(onClick = onReject, enabled = !busy, modifier = Modifier.weight(1f)) {
                            Text("Reject")
                        }
                    }
                }
                "approved" -> {
                    Spacer(Modifier.height(2.dp))
                    OutlinedButton(onClick = onSuspend, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        if (actingOn == owner.id) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = BrandGreen, strokeWidth = 2.dp)
                        } else {
                            Text("Suspend owner")
                        }
                    }
                }
                "rejected", "suspended" -> {
                    Spacer(Modifier.height(2.dp))
                    Button(onClick = onApprove, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        if (actingOn == owner.id) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Approve owner")
                        }
                    }
                }
            }
        }
    }
}

private fun ownerStatusLabel(status: String): String = when (status) {
    "pending" -> "Pending approval"
    "approved" -> "Approved"
    "rejected" -> "Rejected"
    "suspended" -> "Suspended"
    else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private fun ownerStatusColor(status: String): Color = when (status) {
    "approved" -> SuccessGreen
    "pending" -> WarnOrange
    "rejected", "suspended" -> ErrorRed
    else -> MutedGrey
}

// ---------------------------------------------------------------------------
// Lodges tab
// ---------------------------------------------------------------------------

@Composable
private fun LodgesTab(state: AdminUiState, vm: AdminViewModel) {
    var rejectTarget by remember { mutableStateOf<AdminLodge?>(null) }
    var suspendTarget by remember { mutableStateOf<AdminLodge?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        val filters = listOf(
            "" to "All",
            "pending_approval" to "Pending",
            "approved" to "Approved",
            "rejected" to "Rejected",
            "suspended" to "Suspended"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { (value, label) ->
                if (state.lodgeFilter == value) {
                    Button(onClick = { vm.setLodgeFilter(value) }, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                        Text(label, fontSize = 12.sp)
                    }
                } else {
                    OutlinedButton(onClick = { vm.setLodgeFilter(value) }, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                        Text(label, fontSize = 12.sp)
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                state.refreshing && state.lodges.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                state.lodges.isEmpty() -> EmptyText("No lodges found.")

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.lodges, key = { it.id }) { lodge ->
                        LodgeCard(
                            lodge = lodge,
                            actingOn = state.actingOn,
                            onApprove = { vm.approveLodge(lodge.id) },
                            onReject = { rejectTarget = lodge },
                            onSuspend = { suspendTarget = lodge }
                        )
                    }
                }
            }
        }
    }

    rejectTarget?.let { lodge ->
        ReasonDialog(
            title = "Reject ${lodge.name}",
            label = "Rejection reason (required)",
            confirmText = "Reject",
            required = true,
            danger = true,
            onDismiss = { rejectTarget = null },
            onConfirm = { reason -> vm.rejectLodge(lodge.id, reason) }
        )
    }

    suspendTarget?.let { lodge ->
        ConfirmDialog(
            title = "Suspend ${lodge.name}?",
            message = "The lodge will be hidden from customers until you activate it again.",
            confirmText = "Suspend",
            danger = true,
            onDismiss = { suspendTarget = null },
            onConfirm = { vm.suspendLodge(lodge.id) }
        )
    }
}

@Composable
private fun LodgeCard(
    lodge: AdminLodge,
    actingOn: String?,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onSuspend: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    lodge.name.ifBlank { lodge.id },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(lodge.status, lodge.statusLabel(), lodge.statusColor())
            }

            val place = listOfNotNull(
                lodge.address?.city?.takeIf { it.isNotBlank() },
                lodge.address?.state?.takeIf { it.isNotBlank() }
            ).joinToString(", ")
            val distance = lodge.address?.distanceFromTemple
            val placeLine = listOfNotNull(
                place.takeIf { it.isNotBlank() },
                distance?.let { "${it.roundToInt()} km from temple" }
            ).joinToString(" · ")
            if (placeLine.isNotBlank()) {
                Text(placeLine, fontSize = 13.sp, color = Color.Gray)
            }

            lodge.owner?.let { owner ->
                val ownerLine = listOfNotNull(
                    owner.fullName.takeIf { it.isNotBlank() },
                    owner.phone.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (ownerLine.isNotBlank()) {
                    Text("Owner: $ownerLine", fontSize = 13.sp)
                }
            }

            if (lodge.roomCategories.isNotEmpty()) {
                Text(
                    "Rooms: " + lodge.roomCategories.joinToString(", ") { "${it.name} (${it.totalRooms})" },
                    fontSize = 12.sp,
                    color = BrandGreen,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                "${lodge.roomCount} room(s) · ${lodge.bookingCount} booking(s) · Submitted ${prettyDate(lodge.createdAt)}",
                fontSize = 12.sp,
                color = Color.Gray
            )
            lodge.rejectionReason?.takeIf { it.isNotBlank() }?.let {
                Text("Rejection reason: $it", fontSize = 12.sp, color = ErrorRed)
            }

            val busy = actingOn != null
            when (lodge.status) {
                "pending_approval" -> {
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onApprove, enabled = !busy, modifier = Modifier.weight(1f)) {
                            if (actingOn == lodge.id) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Approve")
                            }
                        }
                        OutlinedButton(onClick = onReject, enabled = !busy, modifier = Modifier.weight(1f)) {
                            Text("Reject")
                        }
                    }
                }
                "approved" -> {
                    Spacer(Modifier.height(2.dp))
                    OutlinedButton(onClick = onSuspend, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        if (actingOn == lodge.id) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = BrandGreen, strokeWidth = 2.dp)
                        } else {
                            Text("Suspend lodge")
                        }
                    }
                }
                "rejected", "suspended", "deactivated" -> {
                    Spacer(Modifier.height(2.dp))
                    Button(onClick = onApprove, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        if (actingOn == lodge.id) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Activate lodge")
                        }
                    }
                }
            }
        }
    }
}

private fun AdminLodge.statusLabel(): String = when (status) {
    "pending_approval" -> "Pending approval"
    "approved" -> "Approved"
    "rejected" -> "Rejected"
    "suspended" -> "Suspended"
    "deactivated" -> "Deactivated"
    "draft" -> "Draft"
    else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private fun AdminLodge.statusColor(): Color = when (status) {
    "approved" -> SuccessGreen
    "pending_approval" -> WarnOrange
    "rejected", "suspended" -> ErrorRed
    else -> MutedGrey
}

// ---------------------------------------------------------------------------
// Payments tab
// ---------------------------------------------------------------------------

@Composable
private fun PaymentsTab(state: AdminUiState, vm: AdminViewModel) {
    when {
        state.refreshing && state.payments.isEmpty() -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) { CircularProgressIndicator() }

        state.payments.isEmpty() -> EmptyText("No payments yet.")

        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.payments, key = { it.id }) { payment ->
                PaymentCard(payment = payment)
            }
        }
    }
}

@Composable
private fun PaymentCard(payment: AdminPayment) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        payment.customer?.fullName?.takeIf { it.isNotBlank() } ?: "Unknown guest",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    payment.customer?.phone?.takeIf { it.isNotBlank() }?.let {
                        Text(it, fontSize = 13.sp, color = Color.Gray)
                    }
                }
                Text("₹${payment.amount.roundToInt()}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = BrandGreen)
            }

            payment.lodge?.name?.takeIf { it.isNotBlank() }?.let {
                Text(it, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }

            payment.booking?.let { booking ->
                val stay = listOfNotNull(
                    booking.bookingNumber.takeIf { it.isNotBlank() }?.let { "#$it" },
                    formatStay(booking.checkInDate, booking.checkOutDate).takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (stay.isNotBlank()) {
                    Text(stay, fontSize = 13.sp)
                }
            }

            Text(
                "Status: ${payment.status.replace('_', ' ')}",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (payment.status == "verified") BrandGreen else WarnOrange
            )
            Text(
                "Razorpay Order ID: ${payment.gateway?.orderId?.takeIf { it.isNotBlank() } ?: "N/A"}",
                fontSize = 12.sp,
                color = Color.Gray
            )
            Text(
                "Razorpay Payment ID: ${payment.gateway?.paymentId?.takeIf { it.isNotBlank() } ?: "N/A"}",
                fontSize = 12.sp,
                color = Color.Gray
            )
            payment.gateway?.status?.takeIf { it.isNotBlank() }?.let {
                Text("Gateway: $it", fontSize = 12.sp, color = Color.Gray)
            }
            payment.gateway?.failureReason?.takeIf { it.isNotBlank() }?.let {
                Text(it, fontSize = 12.sp, color = ErrorRed)
            }
            Text(
                "Created ${prettyDate(payment.createdAt)}",
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

private fun formatStay(checkIn: String, checkOut: String): String {
    val from = prettyDate(checkIn)
    val to = prettyDate(checkOut)
    return when {
        from.isNotBlank() && to.isNotBlank() -> "$from to $to"
        from.isNotBlank() -> from
        else -> ""
    }
}

// ---------------------------------------------------------------------------
// Users tab
// ---------------------------------------------------------------------------

@Composable
private fun UsersTab(state: AdminUiState, vm: AdminViewModel) {
    var roleTarget by remember { mutableStateOf<AdminUser?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.userSearch,
                onValueChange = vm::onUserSearchChange,
                label = { Text("Name or phone") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { vm.loadUsers() }, enabled = !state.refreshing) { Text("Search") }
        }

        val filters = listOf("" to "All", "customer" to "Customers", "lodge_owner" to "Owners")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { (value, label) ->
                if (state.userRoleFilter == value) {
                    Button(onClick = { vm.setUserRoleFilter(value) }, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                        Text(label, fontSize = 12.sp)
                    }
                } else {
                    OutlinedButton(onClick = { vm.setUserRoleFilter(value) }, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                        Text(label, fontSize = 12.sp)
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                state.refreshing && state.users.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                state.users.isEmpty() -> EmptyText("No users found.")

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.users, key = { it.id }) { user ->
                        UserCard(
                            user = user,
                            actingOn = state.actingOn,
                            onToggleActive = { vm.setUserActive(user.id, !user.isActive) },
                            onChangeRole = { roleTarget = user }
                        )
                    }
                }
            }
        }
    }

    roleTarget?.let { user ->
        val makeOwner = user.role != "lodge_owner"
        ConfirmDialog(
            title = if (makeOwner) "Make lodge owner?" else "Change to customer?",
            message = if (makeOwner) {
                "${user.fullName.ifBlank { user.phone }} becomes a lodge owner and waits for approval in the Owners tab. Approve the owner before they can use the Owner app."
            } else {
                "${user.fullName.ifBlank { user.phone }} will use the Yadadri Stay customer app and cannot log in to the owner app."
            },
            confirmText = if (makeOwner) "Make owner" else "Make customer",
            danger = false,
            onDismiss = { roleTarget = null },
            onConfirm = { vm.setUserRole(user.id, if (makeOwner) "lodge_owner" else "customer") }
        )
    }
}

@Composable
private fun UserCard(
    user: AdminUser,
    actingOn: String?,
    onToggleActive: () -> Unit,
    onChangeRole: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    user.fullName.ifBlank { "Unnamed user" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val owner = user.role == "lodge_owner"
                StatusChip(
                    user.role,
                    if (owner) "Lodge owner" else "Customer",
                    if (owner) BrandGreen else InfoBlue
                )
            }

            val contact = listOfNotNull(
                user.phone.takeIf { it.isNotBlank() },
                user.email?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (contact.isNotBlank()) {
                Text(contact, fontSize = 13.sp, color = Color.Gray)
            }

            if (user.role == "lodge_owner") {
                Text(
                    "${user.lodgeCount} lodge(s) · ${user.totalBookings} booking(s)${if (user.businessName.isNullOrBlank()) "" else " · ${user.businessName}"}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                user.verificationStatus?.takeIf { it.isNotBlank() }?.let { status ->
                    Text(
                        "Owner status: ${ownerStatusLabel(status)}",
                        fontSize = 12.sp,
                        color = ownerStatusColor(status),
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Text(
                    "${user.totalBookings} booking(s) · Spent ₹${user.totalSpent.roundToInt()}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Text(
                "Joined ${prettyDate(user.createdAt)} · ${if (user.isActive) "Active" else "Inactive"}",
                fontSize = 12.sp,
                color = if (user.isActive) SuccessGreen else ErrorRed
            )

            Spacer(Modifier.height(2.dp))
            val busy = actingOn != null
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (user.isActive) {
                    OutlinedButton(onClick = onToggleActive, enabled = !busy, modifier = Modifier.weight(1f)) {
                        if (actingOn == user.id) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = BrandGreen, strokeWidth = 2.dp)
                        } else {
                            Text("Deactivate", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                } else {
                    Button(onClick = onToggleActive, enabled = !busy, modifier = Modifier.weight(1f)) {
                        if (actingOn == user.id) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Activate", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
                OutlinedButton(onClick = onChangeRole, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Text(
                        if (user.role == "lodge_owner") "Make customer" else "Make owner",
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Settings tab
// ---------------------------------------------------------------------------

@Composable
private fun SettingsTab(state: AdminUiState, vm: AdminViewModel) {
    val busy = state.loading || state.actingOn != null
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle("Platform Settings")
        Text(
            "Customers pay online through Razorpay checkout only.",
            fontSize = 13.sp,
            color = Color.Gray
        )
        OutlinedTextField(
            value = state.settingsBusinessName,
            onValueChange = vm::onSettingsBusinessNameChange,
            label = { Text("Business name") },
            singleLine = true,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = vm::saveSettings,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            if (state.loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Text("Save settings")
            }
        }
        Text(
            "Razorpay keys, commissions, advance percentage and other settings are changed in the Admin web.",
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}

// ---------------------------------------------------------------------------
// Small shared pieces
// ---------------------------------------------------------------------------

@Composable
private fun SectionTitle(title: String) {
    Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = BrandGreen)
}

@Composable
private fun EmptyText(message: String) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, fontSize = 15.sp, color = Color.Gray)
    }
}

@Composable
private fun StatusChip(raw: String, label: String, color: Color) {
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

@Composable
private fun ReasonDialog(
    title: String,
    label: String,
    confirmText: String,
    required: Boolean,
    danger: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var showRequired by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        showRequired = false
                    },
                    label = { Text(label) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (showRequired) {
                    Text("This field is required.", color = ErrorRed, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (required && text.isBlank()) {
                    showRequired = true
                } else {
                    val value = text.trim()
                    onDismiss()
                    onConfirm(value)
                }
            }) {
                Text(confirmText, color = if (danger) ErrorRed else BrandGreen, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    danger: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp) },
        text = { Text(message, fontSize = 14.sp) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onConfirm()
            }) {
                Text(confirmText, color = if (danger) ErrorRed else BrandGreen, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun prettyDate(value: String?): String {
    if (value.isNullOrBlank()) return ""
    return runCatching {
        LocalDate.parse(value.take(10)).format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
    }.getOrDefault(value.take(10))
}
