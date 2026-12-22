package com.yadadristay.presentation.profile

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.presentation.components.DividerItem
import com.yadadristay.presentation.components.ScreenTopBar
import com.yadadristay.presentation.components.YadadriButton
import com.yadadristay.presentation.components.YadadriOutlinedButton
import com.yadadristay.presentation.components.YadadriTextField
import com.yadadristay.ui.theme.Brand

/**
 * Shared shell for the account screens: fixed header, scrollable body.
 * The body is a plain Column so it can never hit the nested-scroll crash.
 */
@Composable
private fun FormScreen(
    title: String,
    content: @Composable (Modifier) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenTopBar(title = title)
        content(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        )
    }
}

@Composable
private fun FormCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Brand.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) { content() }
    }
}

/** Pops the screen once the view model reports the action completed. */
@Composable
private fun FinishOn(completed: Boolean) {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    LaunchedEffect(completed) {
        if (completed) dispatcher?.onBackPressed()
    }
}

@Composable
fun EditProfileScreen(
    viewModel: EditProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    FinishOn(uiState.saved)

    // Remember the loaded values so Save only enables when something changed.
    var initialName by remember { mutableStateOf<String?>(null) }
    var initialEmail by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(uiState.fullName, uiState.email) {
        if (initialName == null && uiState.fullName.isNotBlank()) {
            initialName = uiState.fullName
            initialEmail = uiState.email
        }
    }
    val hasChanges = initialName != null &&
        (uiState.fullName.trim() != initialName || uiState.email.trim() != initialEmail)

    FormScreen(title = "Edit Profile") { modifier ->
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Avatar with initial
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(Brand.AvatarSize)
                    .background(Brand.PrimaryTint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = uiState.fullName.trim().firstOrNull()?.uppercase() ?: "Y",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Brand.Primary
                )
            }

            FormCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    YadadriTextField(
                        label = "Full name",
                        value = uiState.fullName,
                        onValueChange = { viewModel.setFullName(it) },
                        placeholder = "Your name"
                    )
                    YadadriTextField(
                        label = "Email",
                        value = uiState.email,
                        onValueChange = { viewModel.setEmail(it) },
                        placeholder = "you@example.com",
                        leadingIcon = Icons.Filled.Email,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                    YadadriTextField(
                        label = "Phone (cannot be changed)",
                        value = uiState.phone,
                        onValueChange = {},
                        placeholder = "Phone",
                        leadingIcon = Icons.Filled.Phone,
                        trailingIcon = Icons.Filled.Lock
                    )
                }
            }

            uiState.errorMessage?.let {
                Text(text = it, color = Brand.Destructive, fontSize = 13.sp)
            }

            YadadriButton(
                text = "Save changes",
                onClick = { viewModel.save() },
                modifier = Modifier.fillMaxWidth(),
                isLoading = uiState.isSaving,
                enabled = uiState.fullName.isNotBlank() && hasChanges
            )
        }
    }
}

@Composable
fun ChangePasswordScreen(
    viewModel: ChangePasswordViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    FinishOn(uiState.changed)

    FormScreen(title = "Change Password") { modifier ->
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            FormCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    YadadriTextField(
                        label = "Current password",
                        value = uiState.currentPassword,
                        onValueChange = { viewModel.setCurrentPassword(it) },
                        placeholder = "Current password",
                        leadingIcon = Icons.Filled.Lock,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    YadadriTextField(
                        label = "New password",
                        value = uiState.newPassword,
                        onValueChange = { viewModel.setNewPassword(it) },
                        placeholder = "At least 8 characters",
                        leadingIcon = Icons.Filled.Lock,
                        visualTransformation = PasswordVisualTransformation()
                    )

                    // Live password rules
                    val rules = listOf(
                        "Minimum 8 characters" to (uiState.newPassword.length >= 8),
                        "1 uppercase letter" to uiState.newPassword.any { it.isUpperCase() },
                        "1 number" to uiState.newPassword.any { it.isDigit() }
                    )
                    Column(
                        modifier = Modifier.padding(start = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rules.forEach { (label, ok) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (ok) Brand.Success else Brand.TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (ok) FontWeight.Medium else FontWeight.Normal,
                                    color = if (ok) Brand.Success else Brand.TextSecondary
                                )
                            }
                        }
                    }

                    YadadriTextField(
                        label = "Confirm new password",
                        value = uiState.confirmPassword,
                        onValueChange = { viewModel.setConfirmPassword(it) },
                        placeholder = "Repeat new password",
                        leadingIcon = Icons.Filled.Lock,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = uiState.confirmPassword.isNotBlank() &&
                            uiState.confirmPassword != uiState.newPassword,
                        errorText = "Passwords do not match"
                    )
                }
            }

            uiState.errorMessage?.let {
                Text(text = it, color = Brand.Destructive, fontSize = 13.sp)
            }

            YadadriButton(
                text = "Update password",
                onClick = { viewModel.submit() },
                modifier = Modifier.fillMaxWidth(),
                isLoading = uiState.isSaving
            )
        }
    }
}

@Composable
fun HelpSupportScreen() {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf<Int?>(null) }

    FormScreen(title = "Help & Support") { modifier ->
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Quick action card
            FormCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(Brand.PrimaryTint, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = null,
                                tint = Brand.Primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Need urgent help?",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Brand.TextPrimary
                            )
                            Text(
                                text = "Reach the YadadriStay team directly.",
                                fontSize = 12.sp,
                                color = Brand.TextSecondary
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        YadadriButton(
                            text = "Call",
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:9876543210")))
                            },
                            icon = Icons.Filled.Call,
                            modifier = Modifier.weight(1f)
                        )
                        YadadriOutlinedButton(
                            text = "Email",
                            onClick = {
                                context.startActivity(
                                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@yadadristay.com"))
                                        .apply { putExtra(Intent.EXTRA_SUBJECT, "YadadriStay support") }
                                )
                            },
                            icon = Icons.Filled.Email,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "9876543210 · support@yadadristay.com",
                        fontSize = 12.sp,
                        color = Brand.TextSecondary
                    )
                }
            }

            Text(
                text = "Common questions",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Brand.TextPrimary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            FormCard {
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    HelpTopic(
                        question = "How do I confirm my payment?",
                        answer = "Open the booking from My Bookings and tap Pay now, or open the booking and tap Complete payment. The secure payment page opens with the advance amount filled in. The booking is confirmed automatically after the payment.",
                        expanded = expanded == 0,
                        onToggle = { expanded = if (expanded == 0) null else 0 }
                    )
                    DividerItem(modifier = Modifier.fillMaxWidth())
                    HelpTopic(
                        question = "Can I cancel a booking?",
                        answer = "Open My Bookings and tap Cancel on the booking. Cancellation is only possible before check-in; refunds follow the lodge's policy.",
                        expanded = expanded == 1,
                        onToggle = { expanded = if (expanded == 1) null else 1 }
                    )
                    DividerItem(modifier = Modifier.fillMaxWidth())
                    HelpTopic(
                        question = "Can I book transport?",
                        answer = "Open Profile → Transport → Book Transport, choose a vehicle and enter your pickup, destination and time.",
                        expanded = expanded == 2,
                        onToggle = { expanded = if (expanded == 2) null else 2 }
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpTopic(
    question: String,
    answer: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = question,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Brand.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = Brand.TextSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(if (expanded) 180f else 0f)
            )
        }
        if (expanded) {
            Text(
                text = answer,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = Brand.TextSecondary
            )
        }
    }
}

@Composable
fun TermsPrivacyScreen() {
    var tab by remember { mutableStateOf(0) }

    FormScreen(title = "Terms & Privacy") { modifier ->
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                modifier = Modifier
                    .background(Brand.PrimaryTint, RoundedCornerShape(Brand.RadiusPill))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Last updated December 2026",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Brand.Primary
                )
            }

            // Segmented tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brand.InputFill, RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                listOf("Terms of Service", "Privacy Policy").forEachIndexed { index, label ->
                    val selected = tab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (selected) Brand.Primary else Color.Transparent,
                                RoundedCornerShape(9.dp)
                            )
                            .clickable { tab = index }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else Brand.TextSecondary
                        )
                    }
                }
            }

            if (tab == 0) {
                LegalSection(
                    title = "Terms of Service",
                    points = listOf(
                        "YadadriStay lists lodges and transport services around the Yadadri Lakshmi Narasimha Swamy Temple. Bookings are made directly with the listed lodge.",
                        "Room rates and taxes are shown before you confirm a booking. The advance is 10% of the room charges and is non-refundable.",
                        "A booking stays pending payment until the advance is paid. The room is held for the booking while payment is pending.",
                        "Cancellation and refunds follow the cancellation policy shown on the lodge page. Service charges already collected are non-refundable.",
                        "Misuse of the platform, false payment references or abusive behaviour towards lodge staff may lead to the account being suspended."
                    )
                )
            } else {
                LegalSection(
                    title = "Privacy Policy",
                    points = listOf(
                        "We collect your name, phone number, email address and booking details so lodges can confirm and service your stay.",
                        "Payment references and screenshots you upload are shared only with the lodge handling your booking.",
                        "We do not sell personal data. Data is retained for accounting and legal requirements and then deleted.",
                        "You can request correction of your profile details from Edit Profile, or contact support to have your account removed.",
                        "Location data, if you allow it, is used only to show lodges near the temple."
                    )
                )
            }
        }
    }
}

@Composable
private fun LegalSection(title: String, points: List<String>) {
    FormCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Brand.TextPrimary
            )
            points.forEach { point ->
                Text(
                    text = "• $point",
                    fontSize = 13.sp,
                    lineHeight = 21.sp,
                    color = Brand.TextSecondary
                )
            }
        }
    }
}
