package com.careerpathexplorer.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.data.repositories.AuthRepository
import com.careerpathexplorer.data.repositories.FavouritesRepository
import com.careerpathexplorer.data.repositories.ResultsRepository
import com.careerpathexplorer.domain.models.CareerMatch
import com.careerpathexplorer.domain.models.Dimension
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val firstName: String = "",
    val topMatches: List<CareerMatch> = emptyList(),
    val strengths: List<Dimension> = emptyList(),
    val favouriteCount: Int = 0,
) {
    val hasResults: Boolean get() = topMatches.isNotEmpty()
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    auth: AuthRepository,
    results: ResultsRepository,
    favourites: FavouritesRepository,
) : ViewModel() {
    val state: StateFlow<HomeUiState> = combine(auth.currentUser, results.latestResult, favourites.favouriteIds) { user, result, favs ->
        HomeUiState(
            firstName = user?.name?.trim()?.substringBefore(' ').orEmpty(),
            topMatches = result?.matches?.take(3).orEmpty(),
            strengths = result?.strengths.orEmpty(),
            favouriteCount = favs.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
