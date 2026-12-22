package com.yadadristay.presentation.auth

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.domain.repository.AuthState
import com.yadadristay.presentation.components.Str
import com.yadadristay.presentation.components.TempleMark
import com.yadadristay.presentation.components.YadadriButton
import com.yadadristay.presentation.components.str
import com.yadadristay.ui.theme.Brand
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplashScreen(
    onNavigateToOnboarding: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val authViewModel: AuthViewModel = hiltViewModel()
    val authState by authViewModel.authState.collectAsStateWithLifecycle(AuthState.Loading)
    var hasNavigated by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(80)
        visible = true
    }

    // Observe auth state and navigate accordingly after minimum splash duration
    LaunchedEffect(authState) {
        if (!hasNavigated) {
            // Minimum splash duration
            delay(1500)
            hasNavigated = true
            when (authState) {
                is AuthState.Authenticated -> {
                    android.util.Log.d("YadadriStay", "SplashScreen: User authenticated, navigating to home")
                    onNavigateToHome()
                }
                is AuthState.Unauthenticated, AuthState.Loading -> {
                    android.util.Log.d("YadadriStay", "SplashScreen: User unauthenticated/loading, navigating to onboarding")
                    onNavigateToOnboarding()
                }
            }
        }
    }

    val logoScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.82f,
        animationSpec = tween(durationMillis = 650),
        label = "splashLogoScale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 700),
        label = "splashAlpha"
    )

    // Splash: deep brand gradient, soft glow circles, animated logo and a slim loader bar.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Brand.Primary, Color(0xFF3F6150), Brand.PrimaryDark))
            ),
        contentAlignment = Alignment.Center
    ) {
        // Decorative glow circles
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 90.dp, end = 40.dp)
                .size(220.dp)
                .background(Color.White.copy(alpha = 0.05f), CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 150.dp)
                .size(160.dp)
                .background(Brand.Accent.copy(alpha = 0.16f), CircleShape)
        )

        Column(
            modifier = Modifier
                .scale(logoScale)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Elevated white squircle logo with temple mark
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .shadow(18.dp, RoundedCornerShape(26.dp))
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                TempleMark(
                    modifier = Modifier.size(56.dp),
                    color = Brand.Primary,
                    doorColor = Color.White
                )
            }
            Text(
                text = str(LocalContext.current, Str.app_name),
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.02f).sp,
                color = Color.White
            )
            Text(
                text = str(LocalContext.current, Str.app_tagline),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }

        // Bottom loading area
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .height(4.dp)
                        .background(
                            Brush.horizontalGradient(listOf(Brand.Surface, Brand.Accent)),
                            RoundedCornerShape(2.dp)
                        )
                )
            }
            Text(
                text = "Stays near Yadadri Temple",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp,
                color = Color.White.copy(alpha = 0.62f * contentAlpha)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    onSkip: () -> Unit
) {
    val context = LocalContext.current
    val title1 = str(context, Str.onboarding_title_1)
    val desc1 = str(context, Str.onboarding_desc_1)
    val title2 = str(context, Str.onboarding_title_2)
    val desc2 = str(context, Str.onboarding_desc_2)
    val title3 = str(context, Str.onboarding_title_3)
    val desc3 = str(context, Str.onboarding_desc_3)
    val pages = listOf(
        OnboardingPage(
            icon = Icons.Filled.Hotel,
            title = title1,
            description = desc1
        ),
        OnboardingPage(
            icon = Icons.Filled.Search,
            title = title2,
            description = desc2
        ),
        OnboardingPage(
            icon = Icons.Filled.Payments,
            title = title3,
            description = desc3
        )
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val coroutineScope = rememberCoroutineScope()
    // Read the pager as the source of truth so the dots and the button stay in sync when the
    // user swipes, not only when they tap Next.
    val currentPage = pagerState.currentPage
    val isLastPage = currentPage == pages.size - 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthBackgroundBrush),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Top bar: mini brand mark on the left, Skip pill on the right.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brand.Primary),
                    contentAlignment = Alignment.Center
                ) {
                    TempleMark(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        doorColor = Brand.Primary
                    )
                }
                Text(
                    text = str(context, Str.app_name),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Brand.TextPrimary,
                    letterSpacing = (-0.01f).sp
                )
            }
            TextButton(
                onClick = onSkip,
                modifier = Modifier
                    .clip(RoundedCornerShape(Brand.RadiusPill))
                    .background(Brand.Surface)
                    .border(1.dp, Brand.Divider, RoundedCornerShape(Brand.RadiusPill))
            ) {
                Text(
                    text = str(context, Str.onboarding_skip),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Brand.TextSecondary
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { page ->
            val pageData = pages[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Illustration card with layered shapes and a brand icon tile.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .shadow(16.dp, RoundedCornerShape(28.dp))
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(listOf(Brand.Surface, Color(0xFFFFE5D8)))
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    // Soft rings behind the icon
                    Box(
                        modifier = Modifier
                            .size(190.dp)
                            .background(Brand.Primary.copy(alpha = 0.06f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(138.dp)
                            .background(Brand.Primary.copy(alpha = 0.08f), CircleShape)
                    )
                    // Brand icon tile
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .shadow(12.dp, RoundedCornerShape(26.dp))
                            .clip(RoundedCornerShape(26.dp))
                            .background(BrandHeroBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = pageData.icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                    // Small accent dots
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(24.dp)
                            .size(12.dp)
                            .background(Brand.Accent, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(28.dp)
                            .size(18.dp)
                            .background(Brand.Primary.copy(alpha = 0.18f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 42.dp, end = 36.dp)
                            .size(8.dp)
                            .background(Brand.Amber.copy(alpha = 0.55f), CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(30.dp))

                Text(
                    text = pageData.title,
                    fontSize = Brand.TextDisplayHero,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = (-0.02f).sp,
                    lineHeight = 34.sp,
                    color = Brand.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = pageData.description,
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    color = Brand.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        // Animated expanding pill pagination indicator.
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            pages.forEachIndexed { index, _ ->
                val width by animateDpAsState(
                    targetValue = if (index == currentPage) 26.dp else 8.dp,
                    animationSpec = tween(durationMillis = 220),
                    label = "dotWidth"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(width = width, height = 8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (index == currentPage) Brand.Primary else Brand.TextSecondary.copy(alpha = 0.28f)
                        )
                )
            }
        }

        // Bottom primary action.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 26.dp)
        ) {
            YadadriButton(
                text = if (isLastPage) {
                    str(context, Str.onboarding_get_started)
                } else {
                    str(context, Str.onboarding_next)
                },
                onClick = {
                    if (isLastPage) {
                        onFinish()
                    } else {
                        coroutineScope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                    }
                },
                icon = if (isLastPage) Icons.Filled.ArrowForward else null,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val description: String
)
