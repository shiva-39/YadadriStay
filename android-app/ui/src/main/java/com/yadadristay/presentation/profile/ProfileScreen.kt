package com.yadadristay.presentation.profile

import com.yadadristay.presentation.components.Str

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yadadristay.presentation.components.str
import com.yadadristay.presentation.components.*
import com.yadadristay.presentation.navigation.NavigationRoute
import com.yadadristay.presentation.profile.ProfileUiModel
import com.yadadristay.presentation.profile.ProfileStatsUiModel
import com.yadadristay.presentation.profile.ProfileViewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Logout
import com.yadadristay.ui.theme.Brand
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(uiState.loggedOut) {
        if (uiState.loggedOut) onNavigate(NavigationRoute.Auth)
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.profile == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            item {
                TopAppBar(
                    modifier = Modifier.fillMaxWidth(),
                    title = {
                        Text(
                            text = str(LocalContext.current, Str.profile),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    actions = {
                        IconButton(onClick = { onNavigate(NavigationRoute.EditProfile) }) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit Profile",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            }

            if (uiState.profile != null) {
                item {
                    ProfileContent(
                        profile = uiState.profile!!,
                        stats = uiState.stats,
                        onSettingsClick = { onNavigate(NavigationRoute.Settings) },
                        onMyBookingsClick = { onNavigate(NavigationRoute.MyBookings) },
                        onFavoritesClick = { onNavigate(NavigationRoute.Favorites) },
                        onTransportClick = { onNavigate(NavigationRoute.Transport) },
                        onHelpClick = { onNavigate(NavigationRoute.HelpSupport) },
                        onTermsClick = { onNavigate(NavigationRoute.TermsPrivacy) },
                        onLogoutClick = { viewModel.logout() }
                    )
                }
            } else if (!uiState.isLoading) {
                item {
                    ErrorState(
                        message = uiState.errorMessage ?: str(LocalContext.current, Str.failed_to_load_profile),
                        onRetry = { viewModel.loadProfile() },
                        modifier = Modifier.fillMaxSize().padding(top = 100.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileContent(
    profile: ProfileUiModel,
    stats: ProfileStatsUiModel,
    onSettingsClick: () -> Unit,
    onMyBookingsClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onTransportClick: () -> Unit,
    onHelpClick: () -> Unit,
    onTermsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 100.dp)
    ) {
        // Profile Header
        ProfileHeader(profile = profile)

        // Stats Row
        ProfileStatsRow(stats = stats)

        // Menu Items
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProfileMenuItem(
                icon = Icons.Filled.Bookmark,
                title = str(LocalContext.current, Str.my_bookings),
                subtitle = str(LocalContext.current, Str.view_manage_bookings),
                onClick = onMyBookingsClick
            )
            ProfileMenuItem(
                icon = Icons.Filled.Favorite,
                title = str(LocalContext.current, Str.my_favorites),
                subtitle = str(LocalContext.current, Str.saved_lodges),
                onClick = onFavoritesClick
            )
            ProfileMenuItem(
                icon = Icons.Filled.DirectionsBus,
                title = str(LocalContext.current, Str.profile_transport),
                subtitle = str(LocalContext.current, Str.profile_book_transport),
                onClick = onTransportClick
            )

            DividerItem()

            ProfileMenuItem(
                icon = Icons.Filled.Settings,
                title = str(LocalContext.current, Str.settings),
                subtitle = str(LocalContext.current, Str.app_preferences),
                onClick = onSettingsClick
            )
            ProfileMenuItem(
                icon = Icons.Filled.Help,
                title = str(LocalContext.current, Str.help_support),
                subtitle = str(LocalContext.current, Str.contact_us),
                onClick = onHelpClick
            )
            ProfileMenuItem(
                icon = Icons.Filled.Article,
                title = str(LocalContext.current, Str.terms_privacy),
                subtitle = str(LocalContext.current, Str.read_terms_privacy),
                onClick = onTermsClick
            )

            DividerItem()

            // Logout
            YadadriOutlinedButton(
                text = str(LocalContext.current, Str.logout),
                onClick = onLogoutClick,
                icon = Icons.Filled.Logout,
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            )
        }
    }
}

@Composable
fun ProfileHeader(
    profile: ProfileUiModel,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // Account header: 76dp avatar with white ring and soft shadow.
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(Brand.RadiusCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(Brand.AvatarSize)
                    .background(Brand.PrimaryTint, androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profile.name.firstOrNull()?.uppercase() ?: "U",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Brand.Primary
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = profile.name,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Brand.TextPrimary
                )
                if (profile.email.isNotBlank()) {
                    Text(
                        text = profile.email,
                        fontSize = 14.sp,
                        color = Brand.TextSecondary
                    )
                }
                Text(
                    text = profile.phone,
                    fontSize = 14.sp,
                    color = Brand.TextSecondary
                )
            }

        }
    }
}

@Composable
fun ProfileStatsRow(
    stats: ProfileStatsUiModel,
    modifier: Modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatItem(
            icon = Icons.Filled.Hotel,
            label = str(LocalContext.current, Str.stays),
            value = "${stats.totalStays}",
            modifier = Modifier.weight(1f)
        )
        StatItem(
            icon = Icons.Filled.Favorite,
            label = str(LocalContext.current, Str.favorites),
            value = "${stats.totalFavorites}",
            modifier = Modifier.weight(1f)
        )
        StatItem(
            icon = Icons.Filled.RateReview,
            label = str(LocalContext.current, Str.profile_reviews),
            value = "${stats.totalReviews}",
            modifier = Modifier.weight(1f)
        )
        StatItem(
            icon = Icons.Filled.Star,
            label = str(LocalContext.current, Str.avg_rating),
            value = String.format("%.1f", stats.averageRating),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun StatItem(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Column(
        modifier = modifier
            .background(Brand.Surface, RoundedCornerShape(Brand.RadiusInput)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier.padding(top = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Brand.Primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Brand.TextPrimary
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = Brand.TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(bottom = 12.dp))
    }
}

@Composable
fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // Grouped white card: 16dp radius, 36dp tinted icon badge, right chevron.
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(Brand.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(Brand.PrimaryTint, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Brand.Primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Brand.TextPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = Brand.TextSecondary
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = Brand.TextSecondary
            )
        }
    }
}