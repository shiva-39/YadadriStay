package com.yadadristay.presentation.notifications

import com.yadadristay.ui.theme.Brand
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.presentation.components.rememberSyncTick
import com.yadadristay.domain.repository.Notification
import com.yadadristay.presentation.components.EmptyState
import com.yadadristay.presentation.components.ErrorState
import com.yadadristay.presentation.components.LoadingOverlay
import com.yadadristay.presentation.components.ScreenTopBar

@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val syncTick = rememberSyncTick()

    LaunchedEffect(syncTick) {
        if (syncTick > 0) viewModel.load()
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.notifications.isEmpty()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            item { ScreenTopBar(title = "Notifications") }

            if (uiState.unreadCount > 0) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${uiState.unreadCount} unread",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { viewModel.markAllRead() }) {
                            Icon(
                                imageVector = Icons.Filled.DoneAll,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(text = "  Mark all as read")
                        }
                    }
                }
            }

            uiState.errorMessage?.let { message ->
                item {
                    ErrorState(
                        message = message,
                        onRetry = { viewModel.load() },
                        modifier = Modifier.padding(top = 80.dp)
                    )
                }
            }

            if (uiState.errorMessage == null && uiState.notifications.isEmpty() && !uiState.isLoading) {
                item {
                    EmptyState(
                        icon = Icons.Filled.NotificationsNone,
                        title = "No notifications yet",
                        message = "Booking updates from the lodge will appear here.",
                        modifier = Modifier.padding(top = 80.dp)
                    )
                }
            }

            items(uiState.notifications, key = { it.id }) { notification ->
                NotificationCard(
                    notification = notification,
                    onClick = { viewModel.markRead(notification) }
                )
            }

            item { Box(modifier = Modifier.size(24.dp)) }
        }
    }
}

@Composable
private fun NotificationCard(
    notification: Notification,
    onClick: () -> Unit
) {
    // Unread rows sit on a brand-tinted card; read rows are white. Both keep the hairline.
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(Brand.RadiusCard),
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead) Brand.Surface else Brand.PrimaryTint
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!notification.isRead) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(8.dp)
                        .background(Brand.Primary, CircleShape)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = notification.title,
                    fontSize = 15.sp,
                    fontWeight = if (notification.isRead) FontWeight.Medium else FontWeight.Bold,
                    color = Brand.TextPrimary
                )
                Text(
                    text = notification.message,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = Brand.TextSecondary
                )
                if (notification.createdAt.isNotBlank()) {
                    Text(
                        text = notification.createdAt.take(10),
                        fontSize = 11.sp,
                        color = Brand.TextSecondary
                    )
                }
            }
        }
    }
}
