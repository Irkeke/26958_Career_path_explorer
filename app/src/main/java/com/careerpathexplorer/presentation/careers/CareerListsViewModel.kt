package com.careerpathexplorer.presentation.careers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.data.repositories.CareerRepository
import com.careerpathexplorer.data.repositories.FavouritesRepository
import com.careerpathexplorer.data.repositories.ResultsRepository
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.CareerMatch
import com.careerpathexplorer.domain.models.Dimension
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

/** Everything the results, browse and favourites screens share. */
data class CareerListsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val careers: List<Career> = emptyList(),
    val matches: Map<String, CareerMatch> = emptyMap(),
    val rankedMatches: List<CareerMatch> = emptyList(),
    val strengths: List<Dimension> = emptyList(),
    val favouriteIds: Set<String> = emptySet(),
    val query: String = "",
    val category: String? = null,
    val message: String? = null,
) {
    val categories: List<String> get() = careers.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()

    /** Browse list: search + category filter, ordered by match when results exist. */
    val filteredCareers: List<Career>
        get() = careers
            .filter { category == null || it.category == category }
            .filter { c ->
                query.isBlank() || listOf(c.title, c.category, c.overview).any { it.contains(query.trim(), ignoreCase = true) } ||
                    c.skills.any { it.contains(query.trim(), ignoreCase = true) }
            }
            .sortedWith(compareByDescending<Career> { matches[it.id]?.percent ?: -1 }.thenBy { it.title })

    val favouriteCareers: List<Career> get() = careers.filter { it.id in favouriteIds }.sortedBy { it.title }
}

@HiltViewModel
class CareerListsViewModel @Inject constructor(
    private val careerRepository: CareerRepository,
    private val results: ResultsRepository,
    private val favourites: FavouritesRepository,
) : ViewModel() {

    private val local = MutableStateFlow(CareerListsUiState())

    val state: StateFlow<CareerListsUiState> =
        combine(local, results.latestResult, favourites.favouriteIds, results.syncError) { base, result, favs, syncError ->
            base.copy(
                matches = result?.matches?.associateBy { it.career.id }.orEmpty(),
                rankedMatches = result?.matches.orEmpty(),
                strengths = result?.strengths.orEmpty(),
                favouriteIds = favs,
                message = base.message ?: syncError,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CareerListsUiState())

    init { load() }

    fun load() {
        local.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            careerRepository.getCareers()
                .onSuccess { list -> local.update { it.copy(isLoading = false, careers = list) } }
                .onFailure { e -> local.update { it.copy(isLoading = false, error = e.toUserMessage()) } }
        }
    }

    fun onQuery(q: String) = local.update { it.copy(query = q) }
    fun onCategory(c: String?) = local.update { it.copy(category = if (it.category == c) null else c) }

    fun toggleFavourite(careerId: String) {
        val isFavourite = careerId in state.value.favouriteIds
        viewModelScope.launch {
            val outcome = if (isFavourite) favourites.remove(careerId) else favourites.add(careerId)
            outcome.onFailure { e -> local.update { it.copy(message = e.toUserMessage()) } }
        }
    }

    fun messageShown() {
        local.update { it.copy(message = null) }
        results.clearSyncError()
    }
}
