package com.careerpathexplorer.presentation.comparison

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.data.repositories.CareerRepository
import com.careerpathexplorer.data.repositories.ResultsRepository
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.CareerMatch
import com.careerpathexplorer.domain.validation.ComparisonRules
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

enum class Slot { A, B }

data class CompareUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val careers: List<Career> = emptyList(),
    val careerAId: String? = null,
    val careerBId: String? = null,
    val matches: Map<String, CareerMatch> = emptyMap(),
    val pickingSlot: Slot? = null,
    val selectionError: String? = null,
) {
    val careerA: Career? get() = careers.firstOrNull { it.id == careerAId }
    val careerB: Career? get() = careers.firstOrNull { it.id == careerBId }
    val canCompare: Boolean get() = careerA != null && careerB != null && ComparisonRules.validate(careerAId, careerBId) == null
}

@HiltViewModel
class CompareViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val careerRepository: CareerRepository,
    results: ResultsRepository,
) : ViewModel() {

    private val local = MutableStateFlow(
        CompareUiState(
            careerAId = savedStateHandle.get<String>(Routes.ARG_CAREER_A),
            careerBId = savedStateHandle.get<String>(Routes.ARG_CAREER_B),
        )
    )

    val state: StateFlow<CompareUiState> = combine(local, results.latestResult) { base, result ->
        base.copy(matches = result?.matches?.associateBy { it.career.id }.orEmpty())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), local.value)

    init { load() }

    fun load() {
        local.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            careerRepository.getCareers()
                .onSuccess { list -> local.update { it.copy(isLoading = false, careers = list) } }
                .onFailure { e -> local.update { it.copy(isLoading = false, error = e.toUserMessage()) } }
        }
    }

    fun openPicker(slot: Slot) = local.update { it.copy(pickingSlot = slot, selectionError = null) }
    fun closePicker() = local.update { it.copy(pickingSlot = null) }

    /** Rejects picking the career already in the other slot. */
    fun pick(careerId: String) {
        val s = local.value
        val slot = s.pickingSlot ?: return
        val other = if (slot == Slot.A) s.careerBId else s.careerAId
        if (careerId == other) {
            local.update { it.copy(selectionError = ComparisonRules.validate(careerId, other)) }
            return
        }
        local.update {
            when (slot) {
                Slot.A -> it.copy(careerAId = careerId, pickingSlot = null, selectionError = null)
                Slot.B -> it.copy(careerBId = careerId, pickingSlot = null, selectionError = null)
            }
        }
    }

    fun swap() = local.update { it.copy(careerAId = it.careerBId, careerBId = it.careerAId) }
}
