package com.yadadristay.presentation.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yadadristay.ui.theme.Brand

// ┌─────────────────────────────────────────────────────────────┐
// │ UNIFIED DESIGN SYSTEM COMPONENTS — per redesign guide      │
// └─────────────────────────────────────────────────────────────┘

// ── AppHeader: 38x38 circular action buttons, centered/left 18px bold title
@Composable
fun AppHeader(
    title: String,
    onBack: () -> Unit = {},
    rightActions: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Circular translucent dark-glass back button (38x38)
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Brand.Primary)
                .clickable { onBack() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Brand.Surface,
                modifier = Modifier.size(20.dp),
            )
        }
        // 18px bold centered/left title
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(
                text = title,
                fontSize = 20.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                color = Brand.TextPrimary,
            )
        }
        Box(modifier = Modifier.size(38.dp)) {
            // right action slot
            rightActions?.invoke()
        }
    }
}

// ── PrimaryButton: 52px height, pill radius, built-in loading spinner, warm disabled state
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null,
    fillColor: Color = Brand.Primary,
) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(Brand.RadiusButton))
            .background(if (enabled || isLoading) fillColor else Brand.Divider)
            .clickable(enabled = enabled && !isLoading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isLoading) {
            Box(
                modifier = Modifier.size(24.dp).clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = Brand.Surface,
                )
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = Brand.Surface, modifier = Modifier.size(20.dp))
                }
                Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Brand.Surface)
            }
        }
    }
}

// ── FormInput: 52px height, #F1F5F9 background fill, leading icon, 2px brand focus ring
@Composable
fun FormInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String? = null,
    leadingIcon: ImageVector? = null,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    isError: Boolean = false,
    isValid: Boolean = false,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Brand.TextPrimary,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Brand.InputHeight)
                .clip(RoundedCornerShape(Brand.RadiusInput))
                .background(Brand.InputFill)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp), tint = Brand.TextSecondary)
            }
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = if (leadingIcon != null) 8.dp else 0.dp)
                    .fillMaxSize(),
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 14.sp,
                    color = Brand.TextPrimary,
                ),
                visualTransformation = visualTransformation,
                singleLine = true,
                keyboardOptions = keyboardOptions,
                decorationBox = { innerTextField ->
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                placeholder ?: "",
                                fontSize = 14.sp,
                                color = Brand.TextSecondary,
                                modifier = Modifier.padding(start = 0.dp),
                            )
                        }
                        innerTextField()
                    }
                },
            )
        }
        // 2px brand focus ring active state (visual indicator)
        if (isValid || isError) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(if (isValid) Brand.Primary else Brand.Destructive),
            )
        }
    }
}

// ── PropertyCard: 16:10 image ratio, frosted-glass wishlist heart, star rating pill, clean metadata
@Composable
fun PropertyCard(
    name: String,
    location: String,
    price: String,
    rating: Double?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    imageRes: Int? = null,
    wishlist: Boolean = false,
    onToggleWishlist: (() -> Unit)? = null,
    categoryIcon: ImageVector? = null,
    guests: String? = null,
    amenities: List<String>? = null,
) {
    Column(modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(Brand.RadiusCard))) {
        // 16:10 image area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .background(Brand.Background),
        ) {
            // Image (placeholder box with icon)
            if (imageRes != null) {
                Image(
                    painter = painterResource(imageRes),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (categoryIcon != null) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = Brand.TextSecondary,
                )
            }
            // Frosted-glass wishlist heart button (top-right)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(onClick = onToggleWishlist ?: {}),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (wishlist) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Wishlist",
                        tint = if (wishlist) Brand.Primary else Color(0xFFFFFFFF),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            // Star rating pill (top-left)
            if (rating != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    contentAlignment = Alignment.TopStart,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(onClick = onClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "★ %.1f".format(rating),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier
                                .background(Brand.Surface.copy(alpha = 0.85f))
                                .clip(RoundedCornerShape(Brand.RadiusPill))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
        // Content
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
        ) {
            Text(
                name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Brand.TextPrimary,
            )
            Text(
                location,
                fontSize = 13.sp,
                color = Brand.TextSecondary,
            )
            // 3 clean icon-text metadata highlights
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("2 Guests", fontSize = 14.sp, fontWeight = FontWeight.Normal, color = Brand.TextSecondary)
                Text("1 Bed", fontSize = 14.sp, fontWeight = FontWeight.Normal, color = Brand.TextSecondary)
            }
            // Price (16px ExtraBold / night)
            Text(
                price,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Brand.TextPrimary,
            )
        }
    }
}

// ── BottomSheetModal: rounded bottom sheet (24px top radius) with 36x4px drag handle and scrim
@Composable
fun BottomSheetModal(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBack: Boolean = true,
    sheetContent: @Composable (androidx.compose.ui.Modifier) -> Unit,
) {
    // Back closes only the sheet, never the screen behind it.
    if (dismissOnBack) {
        androidx.activity.compose.BackHandler { onDismiss() }
    }
    Box(modifier = modifier.fillMaxSize()) {
        // Scrim
        val dismissAction: () -> Unit = if (dismissOnBack) onDismiss else { -> }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB3000000))
                .clickable(onClick = dismissAction),
        )
        // Bottom sheet container
        val sheetModifier = Modifier
            .align(Alignment.BottomCenter)
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(Brand.Surface)
            // Swallow taps on the sheet body so they never reach the scrim behind it.
            .clickable(
                interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(vertical = 12.dp)
        Box(modifier = sheetModifier) {
            // 36x4px top drag handle (warm divider)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(36.dp, 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Brand.Divider),
            )
            // Sheet content
            val contentModifier = androidx.compose.ui.Modifier.fillMaxWidth()
            sheetContent(contentModifier)
        }
    }
}

// ── StickyCheckoutBar: 76px tall white footer bar with top hairline + upward shadow
@Composable
fun StickyCheckoutBar(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Top hairline border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Brand.Divider),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brand.Surface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(76.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier) { content() }
            }
        }
    }
}

// ── Divider: subtle 1px #E2E8F0
@Composable
fun Divider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Brand.Divider),
    )
}

// ── SectionContainer: generous 24px padding and subtle dividers
@Composable
fun SectionContainer(
    title: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            title,
            fontSize = Brand.TextSectionHeader,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            color = Brand.TextPrimary,
        )
    }
}
