package com.careerpathexplorer.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.data.local.QuizProgressStore
import com.careerpathexplorer.data.local.quizProgressKey
import com.careerpathexplorer.data.repositories.AuthRepository
import com.careerpathexplorer.data.repositories.FavouritesRepository
import com.careerpathexplorer.data.repositories.ResultsRepository
import com.careerpathexplorer.domain.models.CareerMatch
import com.careerpathexplorer.domain.models.Dimension
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val firstName: String = "",
    val topMatches: List<CareerMatch> = emptyList(),
    val strengths: List<Dimension> = emptyList(),
    val favouriteCount: Int = 0,
    /** Answers in an unfinished quiz, or 0 when there is none. */
    val quizAnsweredSoFar: Int = 0,
) {
    val hasResults: Boolean get() = topMatches.isNotEmpty()
    val hasQuizInProgress: Boolean get() = quizAnsweredSoFar > 0
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    auth: AuthRepository,
    results: ResultsRepository,
    favourites: FavouritesRepository,
    progressStore: QuizProgressStore,
) : ViewModel() {

    private val inProgress = auth.currentUser.flatMapLatest { user ->
        progressStore.observe(quizProgressKey(user?.uid)).map { it?.answers?.size ?: 0 }
    }

    val state: StateFlow<HomeUiState> =
        combine(auth.currentUser, results.latestResult, favourites.favouriteIds, inProgress) { user, result, favs, answered ->
            HomeUiState(
                firstName = user?.name?.trim()?.substringBefore(' ').orEmpty(),
                topMatches = result?.matches?.take(3).orEmpty(),
                strengths = result?.strengths.orEmpty(),
                favouriteCount = favs.size,
                quizAnsweredSoFar = answered,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
