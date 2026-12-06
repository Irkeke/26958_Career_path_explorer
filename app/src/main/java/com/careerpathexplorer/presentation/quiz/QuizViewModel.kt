package com.careerpathexplorer.presentation.quiz

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.data.local.QuizProgress
import com.careerpathexplorer.data.local.QuizProgressStore
import com.careerpathexplorer.data.local.quizProgressKey
import com.careerpathexplorer.data.repositories.AuthRepository
import com.careerpathexplorer.data.repositories.CareerRepository
import com.careerpathexplorer.data.repositories.QuizRepository
import com.careerpathexplorer.data.repositories.ResultsRepository
import com.careerpathexplorer.di.DefaultDispatcher
import com.careerpathexplorer.domain.models.Question
import com.careerpathexplorer.domain.scoring.ScoringEngine
import com.careerpathexplorer.utils.toUserMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QuizUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val questions: List<Question> = emptyList(),
    val index: Int = 0,
    val answers: Map<String, String> = emptyMap(),
    val validationError: String? = null,
    val isCalculating: Boolean = false,
    val submitError: String? = null,
    val finished: Boolean = false,
) {
    val current: Question? get() = questions.getOrNull(index)
    val selectedOptionId: String? get() = current?.let { answers[it.id] }
    val isFirst: Boolean get() = index == 0
    val isLast: Boolean get() = index == questions.lastIndex
    val answeredCount: Int get() = answers.size
}

/**
 * Runs the quiz. Every change is saved twice: in SavedStateHandle (survives Android
 * killing the process) and in [QuizProgressStore] (survives the student closing the app).
 */
@HiltViewModel
class QuizViewModel @Inject constructor(
    private val quizRepository: QuizRepository,
    private val careerRepository: CareerRepository,
    private val resultsRepository: ResultsRepository,
    private val savedStateHandle: SavedStateHandle,
    @DefaultDispatcher private val compute: CoroutineDispatcher,
    auth: AuthRepository,
    private val progressStore: QuizProgressStore,
) : ViewModel() {

    private val progressKey = quizProgressKey(auth.currentUserOrNull()?.uid)
    private val _state = MutableStateFlow(QuizUiState())
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            quizRepository.getQuestions()
                .onSuccess { questions ->
                    val restored = restoreProgress()
                    // Drop answers that no longer match the current questions (e.g. after a data update).
                    val validAnswers = restored.answers.filter { (qId, optId) ->
                        questions.any { q -> q.id == qId && q.options.any { it.id == optId } }
                    }
                    _state.update {
                        it.copy(
                            isLoading = false,
                            questions = questions,
                            answers = validAnswers,
                            index = restored.index.coerceIn(0, (questions.size - 1).coerceAtLeast(0)),
                            loadError = if (questions.isEmpty()) "No quiz questions are available." else null,
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(isLoading = false, loadError = e.toUserMessage()) } }
        }
    }

    /** SavedStateHandle wins (same visit); otherwise the progress saved on the device. */
    private suspend fun restoreProgress(): QuizProgress {
        val saved = savedStateHandle.get<ArrayList<String>>(KEY_ANSWERS).orEmpty()
            .mapNotNull { entry -> entry.split('=').takeIf { it.size == 2 }?.let { it[0] to it[1] } }
            .toMap()
        if (saved.isNotEmpty()) return QuizProgress(saved, savedStateHandle.get<Int>(KEY_INDEX) ?: 0)
        return runCatching { progressStore.load(progressKey) }.getOrNull() ?: QuizProgress()
    }

    fun select(optionId: String) {
        val question = _state.value.current ?: return
        _state.update { it.copy(answers = it.answers + (question.id to optionId), validationError = null) }
        persist()
    }

    fun next() {
        val s = _state.value
        if (s.selectedOptionId == null) {
            _state.update { it.copy(validationError = "Please choose an answer to continue.") }
            return
        }
        if (s.isLast) submit() else {
            _state.update { it.copy(index = it.index + 1, validationError = null) }
            persist()
        }
    }

    fun back() {
        if (_state.value.isFirst) return
        _state.update { it.copy(index = it.index - 1, validationError = null) }
        persist()
    }

    private fun submit() {
        val s = _state.value
        val firstUnanswered = s.questions.indexOfFirst { it.id !in s.answers }
        if (firstUnanswered >= 0) {
            _state.update { it.copy(index = firstUnanswered, validationError = "Please answer this question before finishing.") }
            return
        }
        _state.update { it.copy(isCalculating = true, submitError = null) }
        viewModelScope.launch {
            val started = System.currentTimeMillis()
            val outcome = careerRepository.getCareers().mapCatching { careers ->
                withContext(compute) {
                    ScoringEngine.calculate(s.questions, s.answers, careers, completedAtMillis = System.currentTimeMillis())
                }
            }
            // Keep the "calculating" screen up briefly so the transition is readable.
            val elapsed = System.currentTimeMillis() - started
            if (elapsed < MIN_CALCULATING_MS) delay(MIN_CALCULATING_MS - elapsed)
            outcome
                .onSuccess { result ->
                    resultsRepository.save(result)
                    savedStateHandle.remove<ArrayList<String>>(KEY_ANSWERS)
                    savedStateHandle.remove<Int>(KEY_INDEX)
                    runCatching { progressStore.clear(progressKey) }
                    _state.update { it.copy(isCalculating = false, finished = true) }
                }
                .onFailure { e -> _state.update { it.copy(isCalculating = false, submitError = e.toUserMessage()) } }
        }
    }

    fun dismissSubmitError() = _state.update { it.copy(submitError = null) }

    private fun persist() {
        val s = _state.value
        savedStateHandle[KEY_ANSWERS] = ArrayList(s.answers.map { (q, o) -> "$q=$o" })
        savedStateHandle[KEY_INDEX] = s.index
        viewModelScope.launch { runCatching { progressStore.save(progressKey, QuizProgress(s.answers, s.index)) } }
    }

    private companion object {
        const val KEY_ANSWERS = "quiz_answers"
        const val KEY_INDEX = "quiz_index"
        const val MIN_CALCULATING_MS = 900L
    }
}

/** Lets the intro screen offer "Continue" or "Start over". */
@HiltViewModel
class QuizIntroViewModel @Inject constructor(
    auth: AuthRepository,
    private val progressStore: QuizProgressStore,
) : ViewModel() {
    private val progressKey = quizProgressKey(auth.currentUserOrNull()?.uid)

    val answeredSoFar: StateFlow<Int> = progressStore.observe(progressKey)
        .map { it?.answers?.size ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun startOver(then: () -> Unit) {
        viewModelScope.launch {
            runCatching { progressStore.clear(progressKey) }
            then()
        }
    }
}
