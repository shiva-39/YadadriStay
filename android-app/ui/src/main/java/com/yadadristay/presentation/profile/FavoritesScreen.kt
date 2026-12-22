package com.yadadristay.presentation.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.presentation.components.rememberSyncTick
import com.yadadristay.presentation.components.EmptyState
import com.yadadristay.presentation.components.ErrorState
import com.yadadristay.presentation.components.LodgeCard
import com.yadadristay.presentation.components.LoadingOverlay
import com.yadadristay.presentation.components.ScreenTopBar
import com.yadadristay.presentation.navigation.NavigationRoute

@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val syncTick = rememberSyncTick()

    LaunchedEffect(syncTick) {
        if (syncTick > 0) viewModel.loadFavorites()
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.lodges.isEmpty()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item {
                ScreenTopBar(title = "My Favorites")
            }

            when {
                uiState.errorMessage != null && uiState.lodges.isEmpty() -> item {
                    Column(modifier = Modifier.padding(top = 60.dp)) {
                        ErrorState(
                            message = uiState.errorMessage ?: "Could not load your favourites",
                            onRetry = { viewModel.loadFavorites() }
                        )
                    }
                }

                uiState.lodges.isEmpty() && !uiState.isLoading -> item {
                    EmptyState(
                        icon = Icons.Filled.FavoriteBorder,
                        title = "No saved lodges yet",
                        message = "Tap the heart on a lodge to save it here for your next temple visit.",
                        actionText = "Find a stay",
                        onActionClick = { onNavigate(NavigationRoute.Home) },
                        modifier = Modifier.padding(top = 60.dp)
                    )
                }

                else -> items(uiState.lodges, key = { it.id }) { lodge ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LodgeCard(
                            lodge = lodge,
                            onClick = { onNavigate(NavigationRoute.LodgeDetail(lodgeId = lodge.id)) },
                            onFavoriteClick = { viewModel.removeFavorite(lodge.id) }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}
