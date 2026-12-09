package com.yadadristay.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yadadristay.domain.model.LodgeSummary
import com.yadadristay.domain.usecase.lodge.ToggleFavoriteUseCase
import com.yadadristay.domain.usecase.user.GetFavoritesUseCase
import com.yadadristay.domain.util.Result
import com.yadadristay.presentation.common.LodgeUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val getFavoritesUseCase: GetFavoritesUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavoritesUiState())
    val uiState: StateFlow<FavoritesUiState> = _uiState

    init {
        loadFavorites()
    }

    fun loadFavorites() {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            val result = getFavoritesUseCase()
            _uiState.value = _uiState.value.copy(isLoading = false)
            when (result) {
                is Result.Success -> _uiState.value = _uiState.value.copy(
                    lodges = result.data.map { toLodgeUiModel(it) }
                )
                is Result.Error -> _uiState.value = _uiState.value.copy(
                    errorMessage = result.exception.message ?: "Could not load your favourites"
                )
            }
        }
    }

    fun removeFavorite(lodgeId: String) {
        viewModelScope.launch {
            val result = toggleFavoriteUseCase(lodgeId)
            when (result) {
                is Result.Success -> _uiState.value = _uiState.value.copy(
                    lodges = _uiState.value.lodges.filterNot { it.id == lodgeId }
                )
                is Result.Error -> _uiState.value = _uiState.value.copy(
                    errorMessage = result.exception.message ?: "Could not update favourites"
                )
            }
        }
    }

    private fun toLodgeUiModel(summary: LodgeSummary): LodgeUiModel = LodgeUiModel(
        id = summary.id,
        name = summary.name,
        location = "${summary.city}, ${summary.state}",
        pricePerNight = summary.minPrice.toInt(),
        rating = summary.averageRating.toFloat(),
        amenities = summary.facilities,
        imageUrl = summary.primaryImageUrl ?: "",
        isFavorite = true
    )
}

data class FavoritesUiState(
    val lodges: List<LodgeUiModel> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
