package com.yadadristay.presentation.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.domain.repository.AuthState
import com.yadadristay.presentation.components.YadadriButton
import com.yadadristay.presentation.components.YadadriTextField
import com.yadadristay.presentation.designsystem.BottomSheetModal
import com.yadadristay.presentation.designsystem.PrimaryButton
import com.yadadristay.ui.theme.Brand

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

    LaunchedEffect(authState) {
        if (authState is AuthState.Authenticated) onLoginSuccess()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthBackgroundBrush)
            .verticalScroll(rememberScrollState())
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AuthHero(
            title = "Welcome back",
            subtitle = "Log in with your mobile number to continue"
        )

        // Form card overlapping the hero
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .offset(y = (-34).dp),
            shape = RoundedCornerShape(24.dp),
            color = Brand.Surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = Brand.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "We text you a 6-digit code. No password needed.",
                            fontSize = 12.sp,
                            color = Brand.TextSecondary
                        )
                    }

                    YadadriButton(
                        text = "Send OTP",
                        onClick = { viewModel.sendOtp("login") },
                        isLoading = uiState.isLoading,
                        enabled = uiState.canSendOtp,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OtpStepSection(
                        phone = uiState.phone,
                        otp = uiState.otp,
                        otpError = uiState.otpError,
                        infoMessage = uiState.infoMessage,
                        devCode = uiState.devCode,
                        resendInSeconds = uiState.resendInSeconds,
                        isLoading = uiState.isLoading,
                        canVerify = uiState.canVerify,
                        verifyText = "Verify and log in",
                        onOtpChange = viewModel::onOtpChange,
                        onVerify = { viewModel.verifyOtp() },
                        onChangeNumber = { viewModel.changeNumber() },
                        onResend = { viewModel.sendOtp("login") }
                    )
                }

                uiState.errorMessage
                    ?.takeIf { !uiState.isNotRegistered }
                    ?.let { message -> AuthErrorBanner(message) }

                HorizontalDivider(color = Brand.Divider)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "New to YadadriStay?",
                        fontSize = 13.sp,
                        color = Brand.TextSecondary
                    )
                    TextButton(onClick = onNavigateToRegister) {
                        Text(
                            text = "Create account",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Brand.Primary
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    // Draw the sheet AFTER the screen content so it stays on top.
    if (uiState.isNotRegistered) {
        // Calm amber bottom sheet instead of an OS alert, with a one-tap path to sign up.
        BottomSheetModal(onDismiss = { viewModel.dismissNotRegistered() }) { modifier ->
            Column(
                modifier = modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color(0xFFFEF3C7), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFFB45309),
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = "Looks like you're new here!",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Brand.TextPrimary
                )
                Text(
                    text = uiState.errorMessage
                        ?: "This mobile number is not registered. Create an account in a few seconds with the same number.",
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = Brand.TextSecondary
                )
                PrimaryButton(
                    text = "Create account with this number",
                    onClick = {
                        viewModel.dismissNotRegistered()
                        onNavigateToRegister()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = { viewModel.dismissNotRegistered() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel", color = Brand.TextSecondary, fontWeight = FontWeight.Bold)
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
    val backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    LaunchedEffect(authState) {
        if (authState is AuthState.Authenticated) onRegisterSuccess()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthBackgroundBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuthHero(
                title = "Create account",
                subtitle = "Verify your mobile number with an OTP. No password is needed."
            )

            // Form card overlapping the hero
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .offset(y = (-34).dp),
                shape = RoundedCornerShape(24.dp),
                color = Brand.Surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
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

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = Brand.TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "We text you a 6-digit code to verify this number.",
                                fontSize = 12.sp,
                                color = Brand.TextSecondary
                            )
                        }

                        YadadriButton(
                            text = "Send OTP",
                            onClick = { viewModel.sendOtp("register") },
                            isLoading = uiState.isLoading,
                            enabled = uiState.canSendOtp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OtpStepSection(
                            phone = uiState.phone,
                            otp = uiState.otp,
                            otpError = uiState.otpError,
                            infoMessage = uiState.infoMessage,
                            devCode = uiState.devCode,
                            resendInSeconds = uiState.resendInSeconds,
                            isLoading = uiState.isLoading,
                            canVerify = uiState.canVerify,
                            verifyText = "Create account",
                            onOtpChange = viewModel::onOtpChange,
                            onVerify = { viewModel.verifyOtp() },
                            onChangeNumber = { viewModel.changeNumber() },
                            onResend = { viewModel.sendOtp("register") }
                        )
                    }

                    uiState.errorMessage?.let { message -> AuthErrorBanner(message) }

                    HorizontalDivider(color = Brand.Divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Already have an account?",
                            fontSize = 13.sp,
                            color = Brand.TextSecondary
                        )
                        TextButton(onClick = onNavigateToLogin) {
                            Text(
                                text = "Log in",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Brand.Primary
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Floating back button over the hero. Same size as the touch target, so nothing clips.
        Box(
            modifier = Modifier
                .padding(start = 16.dp, top = 28.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .clickable { backDispatcher?.onBackPressed() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
