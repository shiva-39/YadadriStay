package com.yadadristay.presentation.profile

import com.yadadristay.ui.theme.Brand
import androidx.compose.ui.graphics.Color
import com.yadadristay.presentation.components.Str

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yadadristay.presentation.components.DividerItem
import com.yadadristay.presentation.components.ScreenTopBar
import com.yadadristay.presentation.components.str
import com.yadadristay.presentation.navigation.NavigationRoute

@Composable
fun SettingsScreen(
    onNavigate: (NavigationRoute) -> Unit
) {
    val shareContext = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        item {
            ScreenTopBar(title = str(LocalContext.current, Str.settings))
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .padding(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsSection(
                    title = str(LocalContext.current, Str.account),
                    items = listOf(
                        SettingsItem(
                            icon = Icons.Filled.Person,
                            title = str(LocalContext.current, Str.edit_profile),
                            subtitle = str(LocalContext.current, Str.update_personal_info),
                            onClick = { onNavigate(NavigationRoute.EditProfile) }
                        )
                    )
                )

                SettingsSection(
                    title = str(LocalContext.current, Str.data_privacy),
                    items = listOf(
                        SettingsItem(
                            icon = Icons.Filled.PrivacyTip,
                            title = str(LocalContext.current, Str.privacy_policy),
                            subtitle = str(LocalContext.current, Str.read_privacy_policy),
                            onClick = { onNavigate(NavigationRoute.TermsPrivacy) }
                        ),
                        SettingsItem(
                            icon = Icons.Filled.Gavel,
                            title = str(LocalContext.current, Str.terms_of_service),
                            subtitle = str(LocalContext.current, Str.read_terms),
                            onClick = { onNavigate(NavigationRoute.TermsPrivacy) }
                        )
                    )
                )

                SettingsSection(
                    title = str(LocalContext.current, Str.about),
                    items = listOf(
                        SettingsItem(
                            icon = Icons.Filled.Info,
                            title = str(LocalContext.current, Str.app_version),
                            subtitle = "1.0.0",
                            onClick = {}
                        ),
                        SettingsItem(
                            icon = Icons.Filled.Share,
                            title = str(LocalContext.current, Str.share_app),
                            subtitle = str(LocalContext.current, Str.invite_friends),
                            onClick = {
                                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        android.content.Intent.EXTRA_TEXT,
                                        "Find stays near the Yadadri temple on YadadriStay"
                                    )
                                }
                                shareContext.startActivity(
                                    android.content.Intent.createChooser(send, "Share YadadriStay")
                                )
                            }
                        ),
                        SettingsItem(
                            icon = Icons.Filled.Help,
                            title = str(LocalContext.current, Str.help_feedback),
                            subtitle = str(LocalContext.current, Str.send_feedback),
                            onClick = { onNavigate(NavigationRoute.HelpSupport) }
                        )
                    )
                )
            }
        }
    }
}

data class SettingsItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit,
    val trailing: (@Composable () -> Unit)? = null,
    val isDestructive: Boolean = false
)

@Composable
fun SettingsSection(
    title: String,
    items: List<SettingsItem>,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    // Grouped white card with a hairline border and a small muted section title.
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Brand.TextSecondary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Brand.RadiusCard),
            colors = CardDefaults.cardColors(containerColor = Brand.Surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                items.forEachIndexed { index, item ->
                    SettingsItemRow(
                        item = item,
                        isFirst = index == 0,
                        isLast = index == items.size - 1
                    )
                    if (index < items.size - 1) {
                        DividerItem()
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsItemRow(
    item: SettingsItem,
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val shape = when {
        isFirst && isLast -> RoundedCornerShape(16.dp)
        isFirst -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
        isLast -> RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
        else -> RoundedCornerShape(0.dp)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brand.Surface, shape)
            .clickable(onClick = item.onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (item.isDestructive) Color(0xFFFEE2E2) else Brand.PrimaryTint,
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (item.isDestructive) Brand.Destructive else Brand.Primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.padding(start = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (item.isDestructive) Brand.Destructive else Brand.TextPrimary
                    )
                    Text(
                        text = item.subtitle,
                        fontSize = 12.sp,
                        color = Brand.TextSecondary
                    )
                }
            }

            item.trailing?.invoke()

            if (item.trailing == null) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = Brand.TextSecondary
                )
            }
        }
    }
}
