package com.yadadristay.presentation.reviews

import com.yadadristay.presentation.components.Str

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yadadristay.presentation.components.str
import com.yadadristay.presentation.components.*
import com.yadadristay.presentation.navigation.NavigationRoute
import com.yadadristay.presentation.reviews.BookingForReviewUiModel
import com.yadadristay.presentation.reviews.WriteReviewViewModel
import com.yadadristay.ui.theme.Brand
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Note
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun WriteReviewScreen(
    bookingId: String,
    viewModel: WriteReviewViewModel = hiltViewModel(),
    onNavigate: (NavigationRoute) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(bookingId) {
        viewModel.loadBooking(bookingId)
    }

    val backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    androidx.compose.runtime.LaunchedEffect(uiState.submitted) {
        if (uiState.submitted) backDispatcher?.onBackPressed()
    }

    LoadingOverlay(isLoading = uiState.isLoading && uiState.booking == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                navigationIcon = { BackButton() },
                title = {
                    Text(
                        text = str(LocalContext.current, Str.write_review),
                        fontWeight = FontWeight.Bold,
                        color = Brand.TextPrimary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Brand.Surface,
                    titleContentColor = Brand.TextPrimary
                )
            )

            val booking = uiState.booking
            if (booking != null) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    item {
                        WriteReviewContent(
                            booking = booking,
                            overallRating = uiState.overallRating,
                            categoryRatings = uiState.categoryRatings,
                            reviewText = uiState.reviewText,
                            images = uiState.images,
                            onOverallRatingChange = { viewModel.setOverallRating(it) },
                            onCategoryRatingChange = { category, rating -> viewModel.setCategoryRating(category, rating) },
                            onReviewTextChange = { viewModel.setReviewText(it) },
                            onAddImageClick = { viewModel.addImage() },
                            onRemoveImageClick = { viewModel.removeImage(it) },
                            onSubmitClick = { viewModel.submitReview() },
                            isSubmitting = uiState.isSubmitting
                        )
                    }
                }
            } else if (!uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    ErrorState(
                        message = uiState.errorMessage ?: str(LocalContext.current, Str.failed_to_load_booking_for_review),
                        onRetry = { viewModel.loadBooking(bookingId) },
                        modifier = Modifier.padding(top = 80.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun WriteReviewContent(
    booking: BookingForReviewUiModel,
    overallRating: Int,
    categoryRatings: Map<String, Int>,
    reviewText: String,
    images: List<String>,
    onOverallRatingChange: (Int) -> Unit,
    onCategoryRatingChange: (String, Int) -> Unit,
    onReviewTextChange: (String) -> Unit,
    onAddImageClick: () -> Unit,
    onRemoveImageClick: (String) -> Unit,
    onSubmitClick: () -> Unit,
    isSubmitting: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    var reviewTextInput by remember { mutableStateOf(reviewText) }
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp)
    ) {
        BookingInfoCard(booking = booking)

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Overall rating
            Text(
                text = str(context, Str.how_was_your_stay),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Brand.TextPrimary
            )

            LargeRatingBar(
                rating = overallRating,
                onRatingChange = onOverallRatingChange
            )

            // Category ratings
            Text(
                text = str(context, Str.rate_categories),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Brand.TextPrimary
            )

            CategoryRatingsInput(
                ratings = categoryRatings,
                onRatingChange = onCategoryRatingChange
            )

            // Review text
            Text(
                text = str(context, Str.write_your_review),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Brand.TextPrimary
            )

            YadadriTextField(
                label = "Your review",
                value = reviewTextInput,
                onValueChange = { reviewTextInput = it; onReviewTextChange(it) },
                placeholder = str(context, Str.share_experience),
                leadingIcon = Icons.Filled.Note,
                singleLine = false,
                modifier = Modifier.fillMaxWidth()
            )

            // Photos
            Text(
                text = str(context, Str.add_photos),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Brand.TextPrimary
            )

            PhotoPicker(
                images = images,
                onAddClick = onAddImageClick,
                onRemoveClick = onRemoveImageClick
            )

            // Submit
            YadadriButton(
                text = str(context, Str.submit_review),
                onClick = onSubmitClick,
                isLoading = isSubmitting,
                enabled = overallRating > 0 && reviewTextInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun BookingInfoCard(
    booking: BookingForReviewUiModel,
    modifier: Modifier = Modifier.fillMaxWidth().padding(16.dp)
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(Brand.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(Brand.PrimaryTint, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Hotel,
                    contentDescription = null,
                    tint = Brand.Primary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = booking.lodgeName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Brand.TextPrimary
                )
                Text(
                    text = "${booking.checkInDate} - ${booking.checkOutDate} · ${booking.roomType}",
                    fontSize = 13.sp,
                    color = Brand.TextSecondary
                )
                Text(
                    text = booking.bookingReference,
                    fontSize = 12.sp,
                    color = Brand.TextSecondary
                )
            }
        }
    }
}

@Composable
fun LargeRatingBar(
    rating: Int,
    onRatingChange: (Int) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        (1..5).forEach { star ->
            IconButton(onClick = { onRatingChange(star) }) {
                Icon(
                    imageVector = if (star <= rating) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = "$star stars",
                    tint = if (star <= rating) Brand.Amber else Brand.TextSecondary.copy(alpha = 0.5f),
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Composable
fun CategoryRatingsInput(
    ratings: Map<String, Int>,
    onRatingChange: (String, Int) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val categories = listOf("Cleanliness", "Service", "Location", "Value", "Amenities")

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(Brand.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = Brand.Surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brand.Divider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            categories.forEach { category ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = category,
                        fontSize = 14.sp,
                        color = Brand.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        (1..5).forEach { star ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable { onRatingChange(category, star) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (star <= (ratings[category] ?: 0))
                                        Icons.Filled.Star else Icons.Filled.StarBorder,
                                    contentDescription = null,
                                    tint = if (star <= (ratings[category] ?: 0))
                                        Brand.Amber else Brand.TextSecondary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhotoPicker(
    images: List<String>,
    onAddClick: () -> Unit,
    onRemoveClick: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            images.forEach { image ->
                ImagePreview(
                    imageUrl = image,
                    onRemove = { onRemoveClick(image) }
                )
            }

            if (images.size < 5) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(Brand.PrimaryTint, RoundedCornerShape(12.dp))
                        .clickable(onClick = onAddClick),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddAPhoto,
                            contentDescription = null,
                            tint = Brand.Primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = str(LocalContext.current, Str.add_photo),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Brand.Primary
                        )
                    }
                }
            }
        }

        if (images.isEmpty()) {
            Text(
                text = str(LocalContext.current, Str.no_photos_added),
                fontSize = 12.sp,
                color = Brand.TextSecondary
            )
        }
    }
}

@Composable
fun ImagePreview(
    imageUrl: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier.size(80.dp)
) {
    Box(
        modifier = modifier
            .background(Brand.InputFill, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.TopEnd
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.PhotoCamera,
                contentDescription = null,
                tint = Brand.TextSecondary,
                modifier = Modifier.size(26.dp)
            )
        }

        Box(
            modifier = Modifier
                .padding(4.dp)
                .size(22.dp)
                .background(Color(0xCC0F172A), CircleShape)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remove",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
