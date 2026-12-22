package com.yadadristay.presentation.lodgedetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.presentation.components.rememberSyncTick
import com.yadadristay.presentation.auth.BrandHeroBrush
import com.yadadristay.presentation.components.*
import com.yadadristay.presentation.navigation.NavigationRoute
import com.yadadristay.ui.theme.Brand
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FreeBreakfast
import androidx.compose.material.icons.filled.Elevator
import androidx.compose.material.icons.filled.HotTub
import androidx.compose.material.icons.filled.KingBed
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RoomService
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Web
import androidx.compose.material.icons.filled.Wifi

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LodgeDetailScreen(
    lodgeId: String,
    checkIn: String = "",
    checkOut: String = "",
    viewModel: LodgeDetailViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val syncTick = rememberSyncTick()
    val context = LocalContext.current
    val backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    androidx.compose.runtime.LaunchedEffect(lodgeId, syncTick) {
        viewModel.loadLodge(lodgeId)
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.lodge == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            if (uiState.lodge != null) {
                val lodge = uiState.lodge!!

                // Immersive hero: photo runs behind the status bar with floating glass buttons.
                item {
                    LodgeHeaderImage(
                        images = lodge.images,
                        onBack = { backDispatcher?.onBackPressed() },
                        onFavorite = { viewModel.toggleFavorite() },
                        isFavorite = lodge.isFavorite,
                        onShare = { shareLodge(context, lodge) }
                    )
                }

                // White info card sits on the photo with rounded top corners.
                item {
                    LodgeInfoSection(
                        lodge = lodge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-24).dp)
                    )
                }

                // Room Categories
                if (uiState.roomCategories.isNotEmpty()) {
                    item {
                        SectionTitle(
                            text = "Rooms",
                            modifier = Modifier.padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 8.dp)
                        )
                    }
                    items(uiState.roomCategories) { category ->
                        RoomCategoryCard(
                            category = category,
                            onClick = {
                                onNavigate(
                                    NavigationRoute.RoomSelection(
                                        lodgeId = lodge.id,
                                        roomCategoryId = category.id,
                                        checkIn = checkIn,
                                        checkOut = checkOut
                                    )
                                )
                            }
                        )
                    }
                }

                // Reviews Preview
                if (lodge.recentReviews.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = str(LocalContext.current, Str.reviews),
                            actionText = str(LocalContext.current, Str.view_all),
                            onActionClick = { onNavigate(NavigationRoute.Reviews(lodgeId = lodge.id)) },
                            modifier = Modifier.padding(horizontal = 16.dp).padding(top = 18.dp)
                        )
                    }
                    items(lodge.recentReviews) { review ->
                        ReviewPreviewCard(review = review)
                    }
                }

                // Location & Contact
                item {
                    LocationContactSection(
                        lodge = lodge,
                        onMapClick = { openMap(context, lodge) },
                        onContactClick = { dialPhone(context, lodge.phone) },
                        onEmailClick = { sendEmail(context, lodge.email) },
                        onWebsiteClick = { openWebsite(context, lodge.website) }
                    )
                }

                // Description
                if (lodge.description.isNotBlank()) {
                    item {
                        DescriptionSection(description = lodge.description)
                    }
                }

                // Amenities sit at the bottom, after the stay and contact details.
                if (lodge.amenities.isNotEmpty()) {
                    item {
                        SectionTitle(
                            text = str(LocalContext.current, Str.amenities),
                            modifier = Modifier.padding(horizontal = 16.dp).padding(top = 18.dp, bottom = 4.dp)
                        )
                    }
                    item {
                        AmenitiesGrid(amenities = lodge.amenities)
                    }
                }

                // Bottom Book Bar
                item {
                    BottomBookBar(
                        pricePerNight = lodge.pricePerNight,
                        onClick = {
                            // Only navigate with a real category id: an empty one builds a
                            // "room-selection/<id>/" route that matches no destination.
                            uiState.roomCategories.firstOrNull()?.id
                                ?.takeIf { it.isNotBlank() }
                                ?.let { categoryId ->
                                    onNavigate(
                                        NavigationRoute.RoomSelection(
                                            lodgeId = lodge.id,
                                            roomCategoryId = categoryId,
                                            checkIn = checkIn,
                                            checkOut = checkOut
                                        )
                                    )
                                }
                        },
                        modifier = Modifier.padding(top = 20.dp)
                    )
                }
            } else if (!uiState.isLoading) {
                item {
                    ErrorState(
                        message = uiState.errorMessage ?: "Failed to load lodge details",
                        onRetry = { viewModel.loadLodge(lodgeId) },
                        modifier = Modifier.fillMaxSize().padding(top = 100.dp)
                    )
                }
            }
        }
    }
}

/** Bold section heading in the brand text colour. */
@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 18.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.01f).sp,
        color = Brand.TextPrimary,
        modifier = modifier
    )
}

@Composable
fun LodgeHeaderImage(
    images: List<String>,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onBack: (() -> Unit)? = null,
    onFavorite: (() -> Unit)? = null,
    isFavorite: Boolean = false,
    onShare: (() -> Unit)? = null
) {
    val imageUrl = images.firstOrNull() ?: ""
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp)
    ) {
        if (imageUrl.isNotBlank()) {
            coil.compose.AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BrandHeroBrush),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.KingBed,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
        }

        // Soft top scrim so the floating buttons stay readable on bright photos.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x66000000), Color.Transparent)
                    )
                )
        )

        // Floating dark-glass buttons (38dp circles) over the photo.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopStart)
                .padding(start = 16.dp, end = 16.dp, top = 40.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(icon = Icons.Filled.ArrowBack, description = "Back", onClick = { onBack?.invoke() })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassIconButton(icon = Icons.Filled.Share, description = "Share", onClick = { onShare?.invoke() })
                GlassIconButton(
                    icon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    description = "Favorite",
                    tint = if (isFavorite) Brand.Accent else Brand.Surface,
                    onClick = { onFavorite?.invoke() }
                )
            }
        }
    }
}

@Composable
private fun GlassIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color = Color.White
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .background(Color(0x99000000), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(38.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun LodgeInfoSection(
    lodge: LodgeDetailUiModel,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // White sheet that overlaps the hero photo with rounded top corners.
    Column(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            .background(Brand.Surface)
            .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = lodge.name,
            fontSize = 23.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.02f).sp,
            lineHeight = 28.sp,
            color = Brand.TextPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Location pill
            Row(
                modifier = Modifier
                    .weight(1f)
                    .background(Brand.InputFill, RoundedCornerShape(Brand.RadiusPill))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = Brand.Primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = lodge.location,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Brand.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Rating pill
            Row(
                modifier = Modifier
                    .background(Color(0xFFFEF3C7), RoundedCornerShape(Brand.RadiusPill))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = Brand.Amber,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = String.format("%.1f", lodge.rating),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF92400E)
                )
                if (lodge.reviewCount > 0) {
                    Text(
                        text = "(${lodge.reviewCount})",
                        fontSize = 12.sp,
                        color = Color(0xFF92400E).copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
fun AmenitiesGrid(
    amenities: List<String>,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
) {
    // A plain Column of Rows: a horizontal lazy grid needs a bounded height
    // inside a vertically scrolling parent and crashed without one.
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        amenities.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { amenity ->
                    AmenityCard(amenity = amenity, modifier = Modifier.weight(1f))
                }
                repeat(3 - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AmenityCard(amenity: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Brand.Surface)
            .height(86.dp)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(Brand.PrimaryTint, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = getAmenityIcon(amenity),
                contentDescription = null,
                tint = Brand.Primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = amenity,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = Brand.TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun getAmenityIcon(amenity: String): ImageVector {
    return when (amenity.lowercase()) {
        "wifi", "wi-fi", "free wifi", "internet" -> Icons.Filled.Wifi
        "parking", "free parking" -> Icons.Filled.LocalParking
        "pool", "swimming pool" -> Icons.Filled.Pool
        "ac", "air conditioning", "air conditioner" -> Icons.Filled.AcUnit
        "restaurant", "restaurant / dining", "dining" -> Icons.Filled.Restaurant
        "spa", "spa & wellness" -> Icons.Filled.Spa
        "gym", "fitness center" -> Icons.Filled.FitnessCenter
        "breakfast", "free breakfast" -> Icons.Filled.FreeBreakfast
        "hot water", "hot water facility", "geyser" -> Icons.Filled.HotTub
        "room service" -> Icons.Filled.RoomService
        "laundry", "laundry service" -> Icons.Filled.LocalLaundryService
        "cctv" -> Icons.Filled.Videocam
        "security", "24/7 security" -> Icons.Filled.Security
        "housekeeping", "daily housekeeping" -> Icons.Filled.CleaningServices
        "tv", "television" -> Icons.Filled.Tv
        "kitchen", "kitchenette" -> Icons.Filled.Kitchen
        "elevator", "lift" -> Icons.Filled.Elevator
        "power backup", "backup power", "generator" -> Icons.Filled.Power
        "drinking water", "water" -> Icons.Filled.WaterDrop
        else -> Icons.Filled.AutoAwesome
    }
}

@Composable
fun RoomCategoryCard(
    category: RoomCategoryUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category thumbnail with brand gradient and a bed icon.
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(BrandHeroBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.KingBed,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = category.name,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Brand.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (category.description.isNotBlank()) {
                    Text(
                        text = category.description,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = Brand.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Two chips at most, each on one line.
                    category.amenities.take(2).forEach { amenity ->
                        Box(
                            modifier = Modifier
                                .background(Brand.PrimaryTint, RoundedCornerShape(Brand.RadiusPill))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = amenity,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Brand.Primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "₹${category.pricePerNight}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Brand.TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "/night",
                        fontSize = 10.sp,
                        color = Brand.TextSecondary,
                        maxLines = 1
                    )
                }
                Text(
                    text = "10% advance",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFB45309),
                    maxLines = 1
                )
                if (category.originalPrice != null && category.originalPrice!! > category.pricePerNight) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "₹${category.originalPrice}",
                            fontSize = 11.sp,
                            color = Brand.TextSecondary,
                            textDecoration = TextDecoration.LineThrough
                        )
                        Box(
                            modifier = Modifier
                                .background(Brand.Destructive.copy(alpha = 0.10f), RoundedCornerShape(Brand.RadiusPill))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "${category.discountPercent}% OFF",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Brand.Destructive
                            )
                        }
                    }
                }
                if (category.availableCount > 0) {
                    Text(
                        text = "${category.availableCount} left",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Brand.Primary,
                        maxLines = 1
                    )
                }
            }

        }
    }
}

@Composable
fun ReviewPreviewCard(
    review: ReviewUiModel,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(Brand.PrimaryTint, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = review.userName.take(1).uppercase(),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Brand.Primary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = review.userName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Brand.TextPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            (1..5).forEach { star ->
                                Icon(
                                    imageVector = if (star <= review.rating) Icons.Filled.Star else Icons.Filled.StarBorder,
                                    contentDescription = null,
                                    tint = if (star <= review.rating) Brand.Amber else Brand.Divider,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = " · ${review.date}",
                                fontSize = 11.5.sp,
                                color = Brand.TextSecondary
                            )
                        }
                    }
                }
            }
            Text(
                text = review.comment,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = Brand.TextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LocationContactSection(
    lodge: LodgeDetailUiModel,
    onMapClick: () -> Unit,
    onContactClick: () -> Unit,
    onEmailClick: () -> Unit,
    onWebsiteClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
) {
    Column(
        modifier = modifier.padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle(text = str(LocalContext.current, Str.location_contact))

        // Map card in light brand tones
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Brand.PrimaryTint),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCCFBF1)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            onClick = onMapClick
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Brand.Surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Map,
                            contentDescription = null,
                            tint = Brand.Primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = str(LocalContext.current, Str.view_on_map),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Brand.Primary
                    )
                    Text(
                        text = lodge.address,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = Brand.TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            }
        }

        // Contact info
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ContactCard(
                icon = Icons.Filled.Phone,
                title = str(LocalContext.current, Str.call),
                subtitle = lodge.phone,
                onClick = onContactClick,
                modifier = Modifier.weight(1f)
            )
            ContactCard(
                icon = Icons.Filled.Email,
                title = str(LocalContext.current, Str.email),
                subtitle = lodge.email,
                onClick = onEmailClick,
                modifier = Modifier.weight(1f)
            )
            ContactCard(
                icon = Icons.Filled.Web,
                title = "Website",
                subtitle = lodge.website,
                onClick = onWebsiteClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ContactCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Card(
        modifier = modifier.height(92.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Brand.PrimaryTint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Brand.Primary,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Brand.TextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = Brand.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DescriptionSection(
    description: String,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
) {
    Column(
        modifier = modifier.padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SectionTitle(text = "About this lodge")
        Text(
            text = description,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            color = Brand.TextSecondary
        )
    }
}

@Composable
fun BottomBookBar(
    pricePerNight: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // Floating footer card: nightly price on the left, primary CTA on the right.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .shadow(14.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Brand.Surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = str(LocalContext.current, Str.starting_from),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Brand.TextSecondary
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "₹$pricePerNight",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.02f).sp,
                    color = Brand.TextPrimary
                )
                Text(
                    text = "/night",
                    fontSize = 11.sp,
                    color = Brand.TextSecondary,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
        YadadriButton(
            text = str(LocalContext.current, Str.book_now),
            onClick = onClick,
            icon = Icons.Filled.ArrowForward,
            modifier = Modifier.width(170.dp)
        )
    }
}

/**
 * Opens the phone's map app at the lodge address. A map app that is not installed
 * makes startActivity throw, so the call is guarded.
 */
private fun openMap(context: android.content.Context, lodge: LodgeDetailUiModel) {
    val label = listOf(lodge.name, lodge.address)
        .filter { it.isNotBlank() }
        .joinToString(", ")
    val uri = android.net.Uri.parse("geo:0,0?q=" + android.net.Uri.encode(label))
    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
    runCatching { context.startActivity(intent) }
}

/** Opens the dialer with the lodge phone number. */
private fun dialPhone(context: android.content.Context, phone: String) {
    if (phone.isBlank()) return
    val uri = android.net.Uri.parse("tel:$phone")
    val intent = android.content.Intent(android.content.Intent.ACTION_DIAL, uri)
    runCatching { context.startActivity(intent) }
}

/** Opens the mail app with the lodge email address. */
private fun sendEmail(context: android.content.Context, email: String) {
    if (email.isBlank()) return
    val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO)
    intent.data = android.net.Uri.parse("mailto:$email")
    runCatching { context.startActivity(intent) }
}

/** Opens the lodge website in the browser. */
private fun openWebsite(context: android.content.Context, website: String) {
    if (website.isBlank()) return
    val url = if (website.startsWith("http://") || website.startsWith("https://")) website else "https://$website"
    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
    runCatching { context.startActivity(intent) }
}

/** Opens the phone share sheet with the lodge name and address. */
private fun shareLodge(context: android.content.Context, lodge: LodgeDetailUiModel) {
    val text = listOf(lodge.name, lodge.address).filter { it.isNotBlank() }.joinToString(", ")
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(android.content.Intent.createChooser(intent, "Share lodge"))
    }
}
