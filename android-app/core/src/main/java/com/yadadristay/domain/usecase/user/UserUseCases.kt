package com.yadadristay.domain.usecase.user

import com.yadadristay.domain.model.LodgeSummary
import com.yadadristay.domain.model.UserProfile
import com.yadadristay.domain.model.ProfileStats
import com.yadadristay.domain.repository.AuthRepository
import com.yadadristay.domain.repository.BookingRepository
import com.yadadristay.domain.repository.ProfileRepository
import com.yadadristay.domain.util.Result
import javax.inject.Inject

class GetProfileUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Result<UserProfile> {
        return authRepository.getCurrentUser()
            ?.let { Result.success(it) }
            ?: Result.error(Exception("User not logged in"))
    }
}

class GetProfileStatsUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val bookingRepository: BookingRepository
) {
    operator suspend fun invoke(): Result<ProfileStats> {
        // The API does not keep counter fields on the user document, so the real
        // numbers come from the bookings list and the favourites list.
        val favoritesResult = profileRepository.getFavorites()
        val favoritesCount = when (favoritesResult) {
            is Result.Success -> favoritesResult.data.size
            is Result.Error -> 0
        }

        val bookingsResult = bookingRepository.getMyBookings(null, 1)
        val bookingsTotal = when (bookingsResult) {
            is Result.Success -> bookingsResult.data.total
            is Result.Error -> 0
        }

        return Result.success(ProfileStats(
            totalStays = bookingsTotal,
            totalFavorites = favoritesCount,
            totalReviews = 0,
            averageRating = 0f
        ))
    }
}

class GetFavoritesUseCase @Inject constructor(
    private val profileRepository: ProfileRepository
) {
    operator suspend fun invoke(): Result<List<LodgeSummary>> = profileRepository.getFavorites()
}

class UpdateProfileUseCase @Inject constructor(
    private val profileRepository: ProfileRepository
) {
    operator suspend fun invoke(fullName: String?, email: String?): Result<UserProfile> {
        return profileRepository.updateProfile(
            com.yadadristay.domain.repository.UpdateProfileRequest(
                fullName = fullName,
                email = email,
                avatar = null
            )
        )
    }
}

class ChangePasswordUseCase @Inject constructor(
    private val profileRepository: ProfileRepository
) {
    operator suspend fun invoke(currentPassword: String, newPassword: String): Result<Unit> {
        return profileRepository.changePassword(currentPassword, newPassword)
    }
}

