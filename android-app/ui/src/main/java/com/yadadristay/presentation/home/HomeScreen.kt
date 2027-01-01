package com.yadadristay.presentation.home

import com.yadadristay.presentation.components.Str

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import com.yadadristay.presentation.components.str
import com.yadadristay.presentation.components.*
import com.yadadristay.ui.theme.Brand
import com.yadadristay.presentation.navigation.NavigationRoute
import com.yadadristay.presentation.home.HomeViewModel
import com.yadadristay.presentation.common.CategoryUiModel
import com.yadadristay.presentation.common.LodgeUiModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.WarningAmber

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = androidx.hilt.navigation.compose.hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val syncTick = rememberSyncTick()

    LaunchedEffect(syncTick) {
        if (syncTick > 0) viewModel.refresh()
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.lodges.isEmpty()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                // Brand hero header
                HomeHeader(
                    onProfile = { onNavigate(NavigationRoute.Profile) },
                    onFavorites = { onNavigate(NavigationRoute.Favorites) },
                    onNotifications = { onNavigate(NavigationRoute.Notifications) }
                )
            }

            item {
                HomeHero()
            }

            item {
                // Search Bar
                SearchBar(
                    checkInDate = uiState.checkInDate,
                    checkOutDate = uiState.checkOutDate,
                    guests = uiState.guests,
                    onCheckInClick = { viewModel.showDatePicker(true) },
                    onCheckOutClick = { viewModel.showDatePicker(false) },
                    onGuestsClick = { viewModel.showGuestPicker() },
                    onSearchClick = { viewModel.search() },
                    onLocationClick = { onNavigate(NavigationRoute.Search) }
                )
            }

            uiState.errorMessage?.let { message ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFECACA)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = Color(0xFFB91C1C),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Couldn't load lodges",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB91C1C)
                                )
                            }
                            Text(
                                text = message,
                                fontSize = 13.sp,
                                color = Color(0xFF7F1D1D)
                            )
                            YadadriButton(
                                text = "Retry",
                                onClick = { viewModel.refresh() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Quick Filters
            if (uiState.categories.isNotEmpty()) {
                item {
                    CategoryChips(
                        categories = uiState.categories,
                        selectedCategory = uiState.selectedCategory,
                        onCategoryClick = { viewModel.selectCategory(it) }
                    )
                }
            }

            item {
                // Nearby Lodges
                SectionHeader(
                    title = str(LocalContext.current, Str.nearby_lodges),
                    actionText = str(LocalContext.current, Str.view_all),
                    onActionClick = { onNavigate(NavigationRoute.Search) }
                )
            }

            if (uiState.lodges.isEmpty() && !uiState.isLoading) {
                item {
                    EmptyState(
                        icon = Icons.Filled.Home,
                        title = str(LocalContext.current, Str.no_lodges_found),
                        message = str(LocalContext.current, Str.no_lodges_nearby),
                        actionText = str(LocalContext.current, Str.search_lodges),
                        onActionClick = { onNavigate(NavigationRoute.Search) }
                    )
                }
            } else {
                items(uiState.lodges) { lodge ->
                    LodgeCard(
                        lodge = lodge,
                        onClick = {
                            onNavigate(
                                NavigationRoute.LodgeDetail(
                                    lodgeId = lodge.id,
                                    checkIn = uiState.checkInDate.orEmpty(),
                                    checkOut = uiState.checkOutDate.orEmpty()
                                )
                            )
                        },
                        onFavoriteClick = { viewModel.toggleFavorite(lodge) }
                    )
                }
            }

            // Popular Categories
            if (uiState.categories.isNotEmpty()) {
                item {
                    SectionHeader(title = str(LocalContext.current, Str.popular_categories))
                }
                item {
                    CategoryGrid(categories = uiState.categories, onCategoryClick = { onNavigate(NavigationRoute.Search) })
                }
            }
        }
    }

    // Overlays sit above the loaded content.
    if (uiState.datePickerFor != null) {
        StayDatePickerSheet(
            initialCheckIn = uiState.checkInDate,
            initialCheckOut = uiState.checkOutDate,
            onDismiss = { viewModel.dismissDatePicker() },
            onConfirm = { checkIn, checkOut ->
                viewModel.setCheckInDate(checkIn)
                viewModel.setCheckOutDate(checkOut)
                viewModel.dismissDatePicker()
            }
        )
    }

    if (uiState.guestPickerVisible) {
        GuestCountDialog(
            initialGuests = uiState.guests,
            onDismiss = { viewModel.dismissGuestPicker() },
            onConfirm = { count ->
                viewModel.setGuests(count)
                viewModel.dismissGuestPicker()
            }
        )
    }
}

@Composable
private fun HomeHeader(
    onProfile: () -> Unit,
    onFavorites: () -> Unit,
    onNotifications: () -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(listOf(Brand.Primary, Color(0xFF3F6150), Brand.PrimaryDark))
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Brand.Surface),
                contentAlignment = Alignment.Center
            ) {
                TempleMark(
                    modifier = Modifier.size(25.dp),
                    color = Brand.Primary,
                    doorColor = Brand.Surface
                )
            }
            Column {
                Text(
                    text = str(context, Str.app_name),
                    fontSize = 23.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = (-0.02f).sp,
                    color = Brand.Surface,
                    maxLines = 1
                )
                Text(
                    text = "Stays near Yadadri Temple",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Brand.Accent,
                    maxLines = 1
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HeaderIconButton(
                icon = Icons.Filled.Person,
                description = "Profile",
                onClick = onProfile,
                highlighted = true
            )
            HeaderIconButton(
                icon = Icons.Filled.FavoriteBorder,
                description = "Favorites",
                onClick = onFavorites
            )
            HeaderIconButton(
                icon = Icons.Filled.Notifications,
                description = "Notifications",
                onClick = onNotifications
            )
        }
    }
}

@Composable
private fun HomeHero() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "TEMPLE STAYS, MADE SIMPLE",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            color = Brand.Accent
        )
        Text(
            text = buildAnnotatedString {
                append("Stay close to the ")
                withStyle(SpanStyle(color = Brand.Accent, fontStyle = FontStyle.Italic)) {
                    append("sacred temple.")
                }
            },
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Normal,
            fontSize = 38.sp,
            lineHeight = 40.sp,
            letterSpacing = (-1.1).sp,
            color = Brand.TextPrimary
        )
        Text(
            text = "Verified lodges, clear prices and simple online payments near Yadadri Temple.",
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = Brand.TextSecondary,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 0.dp)
        ) {
            item {
                BentoFeatureCard(
                    background = Brand.Primary,
                    contentColor = Brand.Surface,
                    tag = "NEAR THE TEMPLE",
                    title = "Walk to darshan.",
                    subtitle = "Handpicked stays close to the temple gate.",
                    icon = Icons.Filled.LocationOn,
                    iconBackground = Brand.Accent,
                    iconTint = Brand.PrimaryDark
                )
            }
            item {
                BentoFeatureCard(
                    background = Brand.Surface,
                    contentColor = Brand.TextPrimary,
                    tag = "LIVE ROOMS",
                    tagColor = Brand.Accent,
                    title = "Real availability.",
                    subtitle = "Pick dates and see rooms that are free.",
                    icon = Icons.Filled.CalendarMonth,
                    iconBackground = Brand.Accent,
                    iconTint = Brand.Surface,
                    borderColor = Brand.Divider
                )
            }
            item {
                BentoFeatureCard(
                    background = Brand.Primary,
                    contentColor = Brand.Surface,
                    tag = "ALWAYS HERE",
                    title = "24/7 support.",
                    subtitle = "Help whenever you need it.",
                    icon = Icons.Filled.Favorite,
                    iconBackground = Brand.Accent,
                    iconTint = Brand.PrimaryDark
                )
            }
        }
    }
}

@Composable
private fun BentoFeatureCard(
    background: Color,
    contentColor: Color,
    tag: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBackground: Color,
    iconTint: Color,
    tagColor: Color = Brand.Accent,
    borderColor: Color? = null
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .width(214.dp)
            .height(156.dp)
            .clip(shape)
            .background(background)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(13.dp)).background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = tag,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = tagColor
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Normal,
                fontSize = 22.sp,
                lineHeight = 24.sp,
                color = contentColor
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = contentColor.copy(alpha = 0.72f),
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeaderIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    highlighted: Boolean = false
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (highlighted) Brand.Accent else Brand.Surface.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (highlighted) Brand.PrimaryDark else Brand.Surface,
            modifier = Modifier.size(19.dp)
        )
    }
}

/** "2026-12-08" -> "8 Dec" so the compact date tiles don't truncate. */
private fun shortDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "Select date"
    val parts = iso.split("-")
    if (parts.size != 3) return iso
    val month = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        .getOrNull((parts[1].toIntOrNull() ?: 0) - 1) ?: return iso
    return "${parts[2].trimStart('0')} $month"
}

@Composable
private fun GuestCountDialog(
    initialGuests: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var count by remember { mutableStateOf(initialGuests.coerceAtLeast(1)) }
    com.yadadristay.presentation.designsystem.BottomSheetModal(onDismiss = onDismiss) { modifier ->
        Column(
            modifier = modifier.padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = str(LocalContext.current, Str.guests),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Brand.TextPrimary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brand.InputFill, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Brand.Surface, RoundedCornerShape(12.dp))
                        .clickable { if (count > 1) count-- },
                    contentAlignment = Alignment.Center
                ) {
                    Text("-", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Brand.Primary)
                }
                Text(
                    text = "$count",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Brand.TextPrimary
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Brand.Surface, RoundedCornerShape(12.dp))
                        .clickable { if (count < 20) count++ },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Brand.Primary)
                }
            }
            com.yadadristay.presentation.designsystem.PrimaryButton(
                text = "Apply",
                onClick = { onConfirm(count) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun SearchBar(
    checkInDate: String?,
    checkOutDate: String?,
    guests: Int,
    onCheckInClick: () -> Unit,
    onCheckOutClick: () -> Unit,
    onGuestsClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLocationClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // Floating white search card: 20dp radius, hairline border, soft shadow.
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable(onClick = onLocationClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Location field
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = Brand.Accent,
                        modifier = Modifier.size(24.dp).padding(end = 8.dp)
                    )
                    Column {
                        Text(
                            text = str(LocalContext.current, Str.where_to),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = str(LocalContext.current, Str.yadadri_telangana),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            DividerItem()

            // Dates and Guests Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DateField(
                    label = str(LocalContext.current, Str.check_in),
                    value = shortDate(checkInDate),
                    onClick = onCheckInClick,
                    icon = Icons.Filled.CalendarMonth,
                    modifier = Modifier.weight(1f)
                )
                DateField(
                    label = str(LocalContext.current, Str.check_out),
                    value = shortDate(checkOutDate),
                    onClick = onCheckOutClick,
                    icon = Icons.Filled.CalendarMonth,
                    modifier = Modifier.weight(1f)
                )
                GuestField(
                    value = guests,
                    onClick = onGuestsClick,
                    icon = Icons.Filled.Person,
                    modifier = Modifier.weight(0.8f)
                )
            }

            // Search Button
            YadadriButton(
                text = str(LocalContext.current, Str.search),
                onClick = onSearchClick,
                icon = Icons.Filled.Search,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun DateField(
    label: String,
    value: String,
    onClick: () -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = value,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
    }
}

@Composable
fun GuestField(
    value: Int,
    onClick: () -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = str(LocalContext.current, Str.guests),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "$value",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
    }
}

@Composable
fun CategoryChips(
    categories: List<CategoryUiModel>,
    selectedCategory: String?,
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 0.dp)
        ) {
            items(categories) { category ->
                val selected = selectedCategory == category.id
                val chipShape = RoundedCornerShape(Brand.RadiusPill)
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(chipShape)
                        .background(if (selected) Brand.Primary else Brand.Surface)
                        .border(1.dp, if (selected) Brand.Primary else Brand.Divider, chipShape)
                        .clickable { onCategoryClick(category.id) }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = category.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Brand.Surface else Brand.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryGrid(
    categories: List<CategoryUiModel>,
    onCategoryClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
) {
    LazyHorizontalGrid(
        rows = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 0.dp),
        // A horizontal lazy grid inside a scrolling parent needs a bounded height.
        modifier = modifier.height(180.dp)
    ) {
        items(categories.size) { index ->
            CategoryCard(category = categories[index], onClick = onCategoryClick)
        }
    }
}

@Composable
fun CategoryCard(
    category: CategoryUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    Card(
        modifier = modifier
            .aspectRatio(1f),
        shape = RoundedCornerShape(Brand.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Brand.PrimaryTint, RoundedCornerShape(Brand.RadiusPill)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = category.icon,
                        fontSize = 22.sp
                    )
                }
                Text(
                    text = category.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Brand.TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun LodgeList(
    lodges: List<LodgeUiModel>,
    onLodgeClick: (LodgeUiModel) -> Unit,
    onFavoriteClick: (LodgeUiModel) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        items(lodges) { lodge ->
            LodgeCard(
                lodge = lodge,
                onClick = { onLodgeClick(lodge) },
                onFavoriteClick = { onFavoriteClick(lodge) }
            )
        }
    }
}

@Composable
fun LodgeCard(
    lodge: LodgeUiModel,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // White card, 16dp radius, hairline border, 16:10 photo with overlay badges.
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Brand.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = onClick
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
                if (lodge.imageUrl.isNotBlank()) {
                    coil.compose.AsyncImage(
                        model = lodge.imageUrl,
                        contentDescription = lodge.name,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Brand.PrimaryTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Hotel,
                            contentDescription = null,
                            tint = Brand.Primary.copy(alpha = 0.45f),
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }

                // Frosted wishlist heart, top-right.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(36.dp)
                        .background(Color(0x6620352B), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = onFavoriteClick, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (lodge.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (lodge.isFavorite) Brand.Accent else Brand.Surface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Star rating pill, top-left.
                if (lodge.rating > 0) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .background(Brand.Surface.copy(alpha = 0.94f), RoundedCornerShape(Brand.RadiusPill))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Brand.Amber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = String.format("%.1f", lodge.rating),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Brand.TextPrimary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = lodge.name,
                        fontSize = 20.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Normal,
                        color = Brand.TextPrimary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "₹" + lodge.pricePerNight.toString(),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Brand.TextPrimary
                            )
                            Text(
                                text = "/night",
                                fontSize = 12.sp,
                                color = Brand.TextSecondary
                            )
                        }
                        // Reserve with a 10% advance before arrival.
                        Text(
                            text = "10% advance",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Brand.Accent
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = Brand.Accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = lodge.location,
                        fontSize = 13.sp,
                        color = Brand.TextSecondary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }

                // Up to 3 amenity chips.
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    lodge.amenities.take(3).forEach { amenity ->
                        Box(
                            modifier = Modifier
                                .background(Brand.PrimaryTint, RoundedCornerShape(Brand.RadiusPill))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = amenity,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Brand.Primary
                            )
                        }
                    }
                }
            }
        }
    }
}
