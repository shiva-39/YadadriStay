package com.yadadristay.presentation.profile

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.presentation.components.ScreenTopBar
import com.yadadristay.presentation.components.YadadriButton
import com.yadadristay.presentation.components.YadadriTextField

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

    FormScreen(title = "Edit Profile") { modifier ->
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            YadadriTextField(
                label = "Phone (cannot be changed)",
                value = uiState.phone,
                onValueChange = {},
                placeholder = "Phone"
            )

            uiState.errorMessage?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }

            YadadriButton(
                text = "Save changes",
                onClick = { viewModel.save() },
                modifier = Modifier.fillMaxWidth(),
                isLoading = uiState.isSaving,
                enabled = uiState.fullName.isNotBlank()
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
            YadadriTextField(
                label = "Current password",
                value = uiState.currentPassword,
                onValueChange = { viewModel.setCurrentPassword(it) },
                placeholder = "Current password",
                visualTransformation = PasswordVisualTransformation()
            )
            YadadriTextField(
                label = "New password",
                value = uiState.newPassword,
                onValueChange = { viewModel.setNewPassword(it) },
                placeholder = "At least 8 characters",
                visualTransformation = PasswordVisualTransformation()
            )
            YadadriTextField(
                label = "Confirm new password",
                value = uiState.confirmPassword,
                onValueChange = { viewModel.setConfirmPassword(it) },
                placeholder = "Repeat new password",
                visualTransformation = PasswordVisualTransformation(),
                isError = uiState.confirmPassword.isNotBlank() &&
                    uiState.confirmPassword != uiState.newPassword,
                errorText = "Passwords do not match"
            )

            uiState.errorMessage?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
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

    FormScreen(title = "Help & Support") { modifier ->
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = "Need help with a booking? Reach the YadadriStay team directly.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ContactRow(
                icon = Icons.Filled.Phone,
                value = "9876543210",
                actionLabel = "Call",
                onAction = {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:9876543210")))
                }
            )
            ContactRow(
                icon = Icons.Filled.Email,
                value = "support@yadadristay.com",
                actionLabel = "Email",
                onAction = {
                    context.startActivity(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@yadadristay.com"))
                            .apply { putExtra(Intent.EXTRA_SUBJECT, "YadadriStay support") }
                    )
                }
            )

            Divider()

            Text(text = "Common questions", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            HelpTopic(
                "How do I confirm my payment?",
                "Open the booking from My Bookings, pay the advance to the UPI ID shown and submit the UTR. The lodge verifies it and the booking moves to confirmed."
            )
            HelpTopic(
                "Can I cancel a booking?",
                "Open My Bookings and use Cancel booking. Cancellation is only possible before check-in; refunds follow the lodge's policy."
            )
            HelpTopic(
                "Can I book transport?",
                "Open Profile → Transport → Book Transport, choose a vehicle and enter your pickup, destination and time."
            )
        }
    }
}

@Composable
private fun ContactRow(
    icon: ImageVector,
    value: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(text = value, fontSize = 16.sp, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction) { Text(actionLabel) }
    }
}

@Composable
private fun HelpTopic(question: String, answer: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = question,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(text = answer, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun TermsPrivacyScreen() {
    FormScreen(title = "Terms & Privacy") { modifier ->
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            LegalSection(
                "Terms of Service",
                listOf(
                    "YadadriStay lists lodges and transport services around the Yadadri Lakshmi Narasimha Swamy Temple. Bookings are made directly with the listed lodge.",
                    "Room rates, taxes and service charges are shown before you confirm a booking. The advance amount is a percentage of the total and is fixed by the lodge.",
                    "A booking stays pending until the lodge verifies the advance payment. Unverified bookings may be released.",
                    "Cancellation and refunds follow the cancellation policy shown on the lodge page. Service charges already collected are non-refundable.",
                    "Misuse of the platform, false payment references or abusive behaviour towards lodge staff may lead to the account being suspended."
                )
            )

            LegalSection(
                "Privacy Policy",
                listOf(
                    "We collect your name, phone number, email address and booking details so lodges can confirm and service your stay.",
                    "Payment references and screenshots you upload are shared only with the lodge handling your booking.",
                    "We do not sell personal data. Data is retained for accounting and legal requirements and then deleted.",
                    "You can request correction of your profile details from Edit Profile, or contact support to have your account removed.",
                    "Location data, if you allow it, is used only to show lodges near the temple."
                )
            )

            Text(
                text = "Last updated December 2026",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegalSection(title: String, points: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        points.forEach { point ->
            Text(text = "• $point", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
