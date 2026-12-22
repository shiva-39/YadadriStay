package com.yadadristay.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// ┌─────────────────────────────────────────────────────────────┐
// │ DESIGN TOKENS — Cream, forest green and coral design system │
// └─────────────────────────────────────────────────────────────┘

object Brand {
  // Colors
  val Primary = Color(0xFF2D493B)       // Forest Green — primary CTAs, active pills, dark cards
  val PrimaryTint = Color(0xFFEEF3EC)   // Soft sage tint — selected cards, unread badges
  val PrimaryDark = Color(0xFF20352B)   // Deep forest for overlays and splash

  val Accent = Color(0xFFFF7F50)        // Coral — sparing accent for highlights, badges, active dots
  val AccentSoft = Color(0xFFFFE5D8)    // Soft coral tint

  val Background = Color(0xFFF3EADB)    // Warm Cream canvas
  val Surface = Color(0xFFFFFBF4)       // Warm off-white elevated surfaces

  val TextPrimary = Color(0xFF2D493B)   // Forest Ink
  val TextSecondary = Color(0xFF5E6659) // Muted olive gray

  val Divider = Color(0xFFE6D8C4)       // Warm hairline borders & input borders
  val InputFill = Color(0xFFF3EADB)     // Warm neutral fill

  val Amber = Color(0xFFD97706)         // Star ratings
  val Success = Color(0xFF16A34A)       // Success / Free Cancellation
  val Destructive = Color(0xFFC7523C)   // Destructive / Logout / Cancel

  // Typography (sp)
  val TextDisplayHero = 28.sp   // Weight 800, LineHeight 1.2, Tracking -0.02em (display serif)
  val TextScreenTitle = 20.sp   // Weight 700, LineHeight 1.3
  val TextSectionHeader = 18.sp // Weight 700
  val TextCardTitle = 16.sp     // Weight 700, LineHeight 1.35
  val TextBody = 14.sp          // Weight 400, LineHeight 1.5
  val TextCaption = 12.sp       // Weight 500, LineHeight 1.4

  // Spatial grid (dp)
  val Space20 = 20.dp   // Screen horizontal padding
  val Space24 = 24.dp   // Screen horizontal padding (alt)
  val Space16 = 16.dp   // Vertical spacing between cards/sections
  val Space8 = 8.dp     // Base 8pt grid
  val Space4 = 4.dp

  // Corner radii (dp)
  val RadiusCard = 24.dp   // Cards & Modals (soft bento corners)
  val RadiusBottomSheetTop = 28.dp // Bottom sheets top radius
  val RadiusInput = 16.dp  // Inputs
  val RadiusButton = 9999.dp // Pill buttons
  val RadiusPill = 9999.dp // Pills & Search Bars

  // Component sizes (dp)
  val InputHeight = 52.dp
  val ButtonHeight = 54.dp
  val PillHeight = 52.dp
  val AvatarSize = 76.dp   // Circular avatar
  val IconButtonSize = 38.dp
  val CameraBadgeSize = 28.dp
  val ThumbnailSize = 84.dp

  // Elevation shadows
  val CardShadow = "0 2px 8px rgba(45, 73, 59, 0.06)"
  val FloatingShadow = "0 8px 24px rgba(45, 73, 59, 0.10)"
}

// Material3 color scheme mapped to tokens (for Material components that read colorScheme)
private val LightColorScheme = lightColorScheme(
    primary = Brand.Primary,
    primaryContainer = Brand.PrimaryTint,
    secondary = Brand.Primary,
    secondaryContainer = Brand.PrimaryTint,
    tertiary = Brand.Accent,
    tertiaryContainer = Brand.AccentSoft,
    surface = Brand.Surface,
    surfaceContainerHighest = Brand.InputFill,
    background = Brand.Background,
    onPrimary = Color(0xFFFFFBF4),
    onSecondary = Color(0xFFFFFBF4),
    onTertiary = Brand.PrimaryDark,
    onSurface = Brand.TextPrimary,
    onBackground = Brand.TextPrimary,
    error = Brand.Destructive,
    errorContainer = Brand.AccentSoft,
    onError = Color(0xFFFFFBF4),
    outline = Brand.Divider,
    outlineVariant = Brand.Divider,
    inverseSurface = Brand.PrimaryDark,
    inverseOnSurface = Color(0xFFF3EADB),
    surfaceDim = Brand.Surface,
    surfaceBright = Color(0xFFFFFBF4),
    surfaceContainerLow = Brand.Surface,
    surfaceContainer = Brand.Surface,
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFCBDCCB),
    primaryContainer = Brand.PrimaryDark,
    secondary = Color(0xFFB3C9B4),
    secondaryContainer = Brand.PrimaryDark,
    tertiary = Brand.Accent,
    tertiaryContainer = Color(0xFF7A3A21),
    surface = Color(0xFF20352B),
    surfaceContainerHighest = Color(0xFF2D493B),
    background = Color(0xFF18271F),
    onPrimary = Brand.PrimaryDark,
    onSecondary = Brand.PrimaryDark,
    onSurface = Color(0xFFF3EADB),
    onBackground = Color(0xFFF3EADB),
    error = Brand.Destructive,
    errorContainer = Color(0xFF5A2318),
    onError = Color(0xFFFFFBF4),
    outline = Color(0xFF435449),
    outlineVariant = Color(0xFF435449),
    inverseSurface = Brand.Background,
    inverseOnSurface = Brand.PrimaryDark,
    surfaceDim = Color(0xFF20352B),
    surfaceBright = Color(0xFF2D493B),
    surfaceContainerLow = Color(0xFF20352B),
    surfaceContainer = Color(0xFF20352B),
)

@Composable
fun YadadriStay(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}

// No colours in the text styles: a colour set here overrides the content colour that
// buttons and other surfaces pass down, so labels would ignore their surface colour.
private val Typography = androidx.compose.material3.Typography(
    displayLarge = androidx.compose.ui.text.TextStyle(
        fontSize = Brand.TextDisplayHero,
        fontWeight = FontWeight.Normal,
        lineHeight = 33.sp,
        letterSpacing = (-0.025f).em,
        fontFamily = FontFamily.Serif,
    ),
    displayMedium = androidx.compose.ui.text.TextStyle(
        fontSize = Brand.TextDisplayHero,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.025f).em,
        fontFamily = FontFamily.Serif,
    ),
    headlineLarge = androidx.compose.ui.text.TextStyle(
        fontSize = Brand.TextScreenTitle,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 26.sp,
        letterSpacing = (-0.02f).em,
        fontFamily = FontFamily.Serif,
    ),
    headlineMedium = androidx.compose.ui.text.TextStyle(
        fontSize = Brand.TextSectionHeader,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 24.sp,
        letterSpacing = (-0.015f).em,
        fontFamily = FontFamily.Serif,
    ),
    titleLarge = androidx.compose.ui.text.TextStyle(
        fontSize = Brand.TextCardTitle,
        fontWeight = FontWeight.Bold,
        lineHeight = 22.sp,
    ),
    bodyLarge = androidx.compose.ui.text.TextStyle(
        fontSize = Brand.TextBody,
        fontWeight = FontWeight.Normal,
        lineHeight = 21.sp,
    ),
    bodyMedium = androidx.compose.ui.text.TextStyle(
        fontSize = Brand.TextBody,
        fontWeight = FontWeight.Normal,
        lineHeight = 21.sp,
    ),
    labelLarge = androidx.compose.ui.text.TextStyle(
        fontSize = Brand.TextCaption,
        fontWeight = FontWeight.Medium,
        lineHeight = 17.sp,
    ),
    titleMedium = androidx.compose.ui.text.TextStyle(
        fontSize = Brand.TextSectionHeader,
        fontWeight = FontWeight.Bold,
        lineHeight = 23.sp,
    ),
    labelMedium = androidx.compose.ui.text.TextStyle(
        fontSize = Brand.TextBody,
        fontWeight = FontWeight.Normal,
        lineHeight = 21.sp,
    ),
)

private val Shapes = androidx.compose.material3.Shapes(
    small = RoundedCornerShape(Brand.RadiusInput),
    medium = RoundedCornerShape(Brand.RadiusCard),
    large = RoundedCornerShape(Brand.RadiusBottomSheetTop),
)
