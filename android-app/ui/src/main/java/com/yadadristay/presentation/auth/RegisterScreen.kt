package com.yadadristay.presentation.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.domain.repository.AuthState
import com.yadadristay.presentation.components.BackButton
import com.yadadristay.presentation.components.YadadriButton
import com.yadadristay.presentation.components.YadadriTextField

/**
 * Login with a mobile number and an OTP. No password is asked for.
 */
@Composable
fun AuthScreen(
    viewModel: AuthViewModel = hiltViewModel(),
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle(AuthState.Loading)

    androidx.compose.runtime.LaunchedEffect(authState) {
        if (authState is AuthState.Authenticated) onLoginSuccess()
    }

    if (uiState.isNotRegistered) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissNotRegistered() },
            title = { Text("Mobile number not registered") },
            text = {
                Text(
                    uiState.errorMessage
                        ?: "This mobile number is not registered. Please register first."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.dismissNotRegistered()
                    onNavigateToRegister()
                }) { Text("Register") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissNotRegistered() }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(vertical = 16.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "🕉️", fontSize = 48.sp)
                    Text(
                        text = "Welcome back",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Log in with your mobile number",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (uiState.step == AuthStep.Phone) {
                    YadadriTextField(
                        label = "Mobile number",
                        value = uiState.phone,
                        onValueChange = viewModel::onPhoneChange,
                        placeholder = "10 digit mobile number",
                        leadingIcon = Icons.Filled.Phone,
                        keyboardOptions = KeyboardOptions.Default.copy(
                            keyboardType = KeyboardType.Phone
                        ),
                        isError = uiState.phoneError != null,
                        errorText = uiState.phoneError
                    )

                    YadadriButton(
                        text = "Send OTP",
                        onClick = { viewModel.sendOtp("login") },
                        isLoading = uiState.isLoading,
                        enabled = uiState.canSendOtp
                    )
                } else {
                    Text(
                        text = uiState.infoMessage ?: "OTP sent to +91 ${uiState.phone}",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    YadadriTextField(
                        label = "OTP",
                        value = uiState.otp,
                        onValueChange = viewModel::onOtpChange,
                        placeholder = "6 digit OTP",
                        keyboardOptions = KeyboardOptions.Default.copy(
                            keyboardType = KeyboardType.Number
                        ),
                        isError = uiState.otpError != null,
                        errorText = uiState.otpError
                    )

                    uiState.devCode?.let { code ->
                        Text(
                            text = "Test code: $code",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    YadadriButton(
                        text = "Verify and log in",
                        onClick = { viewModel.verifyOtp() },
                        isLoading = uiState.isLoading,
                        enabled = uiState.canVerify
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { viewModel.changeNumber() }) {
                            Text("Change number")
                        }
                        TextButton(
                            onClick = { viewModel.sendOtp("login") },
                            enabled = uiState.resendInSeconds == 0 && !uiState.isLoading
                        ) {
                            Text(
                                if (uiState.resendInSeconds > 0) {
                                    "Resend in ${uiState.resendInSeconds}s"
                                } else {
                                    "Resend OTP"
                                }
                            )
                        }
                    }
                }

                uiState.errorMessage
                    ?.takeIf { !uiState.isNotRegistered }
                    ?.let { message ->
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 13.sp
                        )
                    }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "New here?",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onNavigateToRegister) {
                        Text("Register", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

/**
 * Registration for a customer: full name, mobile number and an OTP.
 */
@Composable
fun RegisterScreen(
    viewModel: AuthViewModel = hiltViewModel(),
    onRegisterSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle(AuthState.Loading)

    androidx.compose.runtime.LaunchedEffect(authState) {
        if (authState is AuthState.Authenticated) onRegisterSuccess()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(top = 48.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterStart
        ) {
            BackButton()
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(vertical = 16.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "🕉️", fontSize = 48.sp)
                    Text(
                        text = "Create account",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Your mobile number is verified with an OTP. No password is needed.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (uiState.step == AuthStep.Phone) {
                    YadadriTextField(
                        label = "Full name",
                        value = uiState.fullName,
                        onValueChange = viewModel::onFullNameChange,
                        placeholder = "Your name",
                        leadingIcon = Icons.Filled.Person,
                        isError = uiState.fullNameError != null,
                        errorText = uiState.fullNameError
                    )

                    YadadriTextField(
                        label = "Mobile number",
                        value = uiState.phone,
                        onValueChange = viewModel::onPhoneChange,
                        placeholder = "10 digit mobile number",
                        leadingIcon = Icons.Filled.Phone,
                        keyboardOptions = KeyboardOptions.Default.copy(
                            keyboardType = KeyboardType.Phone
                        ),
                        isError = uiState.phoneError != null,
                        errorText = uiState.phoneError
                    )

                    YadadriButton(
                        text = "Send OTP",
                        onClick = { viewModel.sendOtp("register") },
                        isLoading = uiState.isLoading,
                        enabled = uiState.canSendOtp
                    )
                } else {
                    Text(
                        text = uiState.infoMessage ?: "OTP sent to +91 ${uiState.phone}",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    YadadriTextField(
                        label = "OTP",
                        value = uiState.otp,
                        onValueChange = viewModel::onOtpChange,
                        placeholder = "6 digit OTP",
                        keyboardOptions = KeyboardOptions.Default.copy(
                            keyboardType = KeyboardType.Number
                        ),
                        isError = uiState.otpError != null,
                        errorText = uiState.otpError
                    )

                    uiState.devCode?.let { code ->
                        Text(
                            text = "Test code: $code",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    YadadriButton(
                        text = "Create account",
                        onClick = { viewModel.verifyOtp() },
                        isLoading = uiState.isLoading,
                        enabled = uiState.canVerify
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { viewModel.changeNumber() }) {
                            Text("Change number")
                        }
                        TextButton(
                            onClick = { viewModel.sendOtp("register") },
                            enabled = uiState.resendInSeconds == 0 && !uiState.isLoading
                        ) {
                            Text(
                                if (uiState.resendInSeconds > 0) {
                                    "Resend in ${uiState.resendInSeconds}s"
                                } else {
                                    "Resend OTP"
                                }
                            )
                        }
                    }
                }

                uiState.errorMessage?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Already have an account?",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onNavigateToLogin) {
                        Text("Log in", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
