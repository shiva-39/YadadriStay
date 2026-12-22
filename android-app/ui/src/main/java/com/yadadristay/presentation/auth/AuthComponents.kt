package com.yadadristay.presentation.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yadadristay.presentation.components.TempleMark
import com.yadadristay.presentation.components.YadadriButton
import com.yadadristay.ui.theme.Brand

/** Shared soft background gradient for the auth flow. */
val AuthBackgroundBrush = Brush.verticalGradient(
    listOf(Color(0xFFF8F1E5), Brand.Background)
)

/** Brand gradient used on hero headers. */
val BrandHeroBrush = Brush.linearGradient(
    listOf(Brand.Primary, Color(0xFF3F6150), Brand.PrimaryDark)
)

/**
 * White squircle with the temple mark. Used on splash and auth headers.
 */
@Composable
fun TempleLogoBadge(
    modifier: Modifier = Modifier,
    size: Int = 64,
    corner: Int = 20
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .shadow(10.dp, RoundedCornerShape(corner.dp))
            .clip(RoundedCornerShape(corner.dp))
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        TempleMark(
            modifier = Modifier.size((size * 0.56f).dp),
            color = Brand.Primary,
            doorColor = Color.White
        )
    }
}

/**
 * Brand hero band with curved bottom corners, decorative circles and title text.
 */
@Composable
fun AuthHero(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .background(BrandHeroBrush)
    ) {
        // Soft decorative glow circles
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 16.dp, end = 18.dp)
                .size(150.dp)
                .background(Brand.Accent.copy(alpha = 0.18f), CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 8.dp)
                .size(96.dp)
                .background(Color.White.copy(alpha = 0.05f), CircleShape)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 44.dp, bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TempleLogoBadge(size = 66, corner = 20)
            Text(
                text = title,
                fontSize = 28.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.02f).sp,
                color = Brand.Surface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = subtitle,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Soft red banner for form errors. */
@Composable
fun AuthErrorBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brand.Destructive.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = Brand.Destructive,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            color = Brand.Destructive,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * The whole OTP step: code boxes, resend row and the verify button.
 * Shared by login and register.
 */
@Composable
fun OtpStepSection(
    phone: String,
    otp: String,
    otpError: String?,
    infoMessage: String?,
    devCode: String?,
    resendInSeconds: Int,
    isLoading: Boolean,
    canVerify: Boolean,
    verifyText: String,
    onOtpChange: (String) -> Unit,
    onVerify: () -> Unit,
    onChangeNumber: () -> Unit,
    onResend: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "Enter the 6-digit code",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Brand.TextPrimary
            )
            Text(
                text = "Sent to +91 $phone",
                fontSize = 13.sp,
                color = Brand.TextSecondary
            )
        }
        TextButton(onClick = onChangeNumber) {
            Text(
                text = "Change",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Brand.Primary
            )
        }
    }

    OtpBoxes(
        value = otp,
        onValueChange = onOtpChange,
        isError = otpError != null
    )

    otpError?.let { message ->
        Text(
            text = message,
            fontSize = 13.sp,
            color = Brand.Destructive
        )
    }

    infoMessage?.let { message ->
        Text(
            text = message,
            fontSize = 13.sp,
            color = Brand.TextSecondary
        )
    }

    devCode?.let { code ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brand.PrimaryTint, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Test code",
                fontSize = 13.sp,
                color = Brand.TextSecondary
            )
            Text(
                text = code,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp,
                color = Brand.Primary
            )
        }
    }

    YadadriButton(
        text = verifyText,
        onClick = onVerify,
        isLoading = isLoading,
        enabled = canVerify,
        modifier = Modifier.fillMaxWidth()
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Didn't get the code?",
            fontSize = 13.sp,
            color = Brand.TextSecondary
        )
        TextButton(
            onClick = onResend,
            enabled = resendInSeconds == 0 && !isLoading
        ) {
            Text(
                text = if (resendInSeconds > 0) {
                    "Resend in ${resendInSeconds}s"
                } else {
                    "Resend OTP"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (resendInSeconds > 0) Brand.TextSecondary else Brand.Primary
            )
        }
    }
}

/**
 * Six rounded boxes for the OTP, backed by one hidden text field.
 */
@Composable
fun OtpBoxes(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    length: Int = 6
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // The OTP step can appear after a state change. Wait for two frames so the
        // hidden field is attached and laid out, then focus it and open the keyboard.
        withFrameNanos { }
        withFrameNanos { }
        repeat(3) {
            runCatching { focusRequester.requestFocus() }
            withFrameNanos { }
            if (focused) {
                keyboard?.show()
                return@LaunchedEffect
            }
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        BasicTextField(
            value = value,
            onValueChange = { input -> onValueChange(input.filter { it.isDigit() }.take(length)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            keyboardActions = KeyboardActions(onDone = { keyboard?.hide() }),
            singleLine = true,
            cursorBrush = SolidColor(Color.Transparent),
            textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
            modifier = Modifier
                .matchParentSize()
                .focusRequester(focusRequester)
                .onFocusChanged { focused = it.isFocused }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (0 until length).forEach { index ->
                val char = value.getOrNull(index)?.toString().orEmpty()
                val active = focused && index == value.length.coerceAtMost(length - 1)
                val boxShape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(boxShape)
                        .background(Brand.InputFill)
                        .border(
                            width = if (active || char.isNotEmpty()) 1.5.dp else 1.dp,
                            color = when {
                                isError -> Brand.Destructive
                                active -> Brand.Primary
                                char.isNotEmpty() -> Brand.Primary.copy(alpha = 0.45f)
                                else -> Color.Transparent
                            },
                            shape = boxShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { runCatching { focusRequester.requestFocus() } },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = char,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brand.TextPrimary
                    )
                }
            }
        }
    }
}
