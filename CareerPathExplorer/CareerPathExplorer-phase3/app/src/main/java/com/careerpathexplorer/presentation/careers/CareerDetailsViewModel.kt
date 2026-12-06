package com.careerpathexplorer.presentation.careers

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.data.repositories.CareerRepository
import com.careerpathexplorer.data.repositories.FavouritesRepository
import com.careerpathexplorer.data.repositories.ResultsRepository
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.CareerMatch
import com.careerpathexplorer.navigation.Routes
import com.careerpathexplorer.utils.toUserMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CareerDetailsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val career: Career? = null,
    val match: CareerMatch? = null,
    val isFavourite: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class CareerDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val careerRepository: CareerRepository,
    results: ResultsRepository,
    private val favourites: FavouritesRepository,
) : ViewModel() {

    private val careerId: String = savedStateHandle.get<String>(Routes.ARG_CAREER_ID).orEmpty()
    private val local = MutableStateFlow(CareerDetailsUiState())

    val state: StateFlow<CareerDetailsUiState> =
        combine(local, results.latestResult, favourites.favouriteIds) { base, result, favs ->
            base.copy(
                match = result?.matches?.firstOrNull { it.career.id == careerId },
                isFavourite = careerId in favs,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CareerDetailsUiState())

    init { load() }

    fun load() {
        local.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            careerRepository.getCareer(careerId)
                .onSuccess { career ->
                    local.update {
                        it.copy(isLoading = false, career = career, error = if (career == null) "This career could not be found." else null)
                    }
                }
                .onFailure { e -> local.update { it.copy(isLoading = false, error = e.toUserMessage()) } }
        }
    }

    fun toggleFavourite() {
        val isFavourite = state.value.isFavourite
        viewModelScope.launch {
            val outcome = if (isFavourite) favourites.remove(careerId) else favourites.add(careerId)
            outcome
                .onSuccess { local.update { it.copy(message = if (isFavourite) "Removed from favourites" else "Saved to favourites") } }
                .onFailure { e -> local.update { it.copy(message = e.toUserMessage()) } }
        }
    }

    fun messageShown() = local.update { it.copy(message = null) }
}
