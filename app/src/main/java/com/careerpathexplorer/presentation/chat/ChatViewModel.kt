package com.careerpathexplorer.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.data.local.AssistantSettings
import com.careerpathexplorer.data.remote.AssistantService
import com.careerpathexplorer.data.remote.NetworkMonitor
import com.careerpathexplorer.data.repositories.CareerRepository
import com.careerpathexplorer.data.repositories.ChatRepository
import com.careerpathexplorer.data.repositories.ResultsRepository
import com.careerpathexplorer.domain.assistant.AssistantPrompt
import com.careerpathexplorer.domain.assistant.ChatMessage
import com.careerpathexplorer.domain.assistant.ChatRole
import com.careerpathexplorer.utils.toUserMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val isSending: Boolean = false,
    val error: String? = null,
    /** The question to resend when the student taps "Try again". */
    val failedQuestion: String? = null,
    val shareResults: Boolean = false,
    val hasResults: Boolean = false,
    val isOnline: Boolean = true,
    val confirmClear: Boolean = false,
) {
    val canSend: Boolean get() = !isSending && input.isNotBlank()
}

private data class LocalState(
    val input: String = "",
    val isSending: Boolean = false,
    val error: String? = null,
    val failedQuestion: String? = null,
    val confirmClear: Boolean = false,
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chat: ChatRepository,
    private val assistant: AssistantService,
    private val careers: CareerRepository,
    private val results: ResultsRepository,
    private val settings: AssistantSettings,
    network: NetworkMonitor,
) : ViewModel() {

    private val local = MutableStateFlow(LocalState())

    val state: StateFlow<ChatUiState> = combine(
        local,
        chat.messages.onStart { emit(emptyList()) },
        settings.shareResultsWithAssistant.onStart { emit(false) },
        results.latestResult,
        network.isOnline.onStart { emit(true) },
    ) { l, messages, share, result, online ->
        ChatUiState(
            messages = messages,
            input = l.input,
            isSending = l.isSending,
            error = l.error,
            failedQuestion = l.failedQuestion,
            shareResults = share,
            hasResults = result != null,
            isOnline = online,
            confirmClear = l.confirmClear,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChatUiState())

    fun onInput(text: String) = local.update { it.copy(input = text.take(AssistantPrompt.MAX_QUESTION_LENGTH + 50), error = null) }

    fun setShareResults(allowed: Boolean) {
        viewModelScope.launch { settings.setShareResultsWithAssistant(allowed) }
    }

    /** Sends the typed question, or [suggestion] when a suggestion chip is tapped. */
    fun send(suggestion: String? = null) {
        val question = (suggestion ?: local.value.input).trim()
        AssistantPrompt.validateQuestion(question)?.let { msg ->
            local.update { it.copy(error = msg) }
            return
        }
        if (local.value.isSending) return
        if (!state.value.isOnline) {
            local.update { it.copy(error = "You're offline. Connect to the internet to ask the assistant.") }
            return
        }
        val history = state.value.messages
        chat.add(ChatRole.USER, question).onFailure { e ->
            local.update { it.copy(error = e.toUserMessage()) }
            return
        }
        local.update { it.copy(input = if (suggestion == null) "" else it.input) }
        ask(question, history)
    }

    /** Asks the last failed question again without adding it to the chat a second time. */
    fun retry() {
        val question = local.value.failedQuestion ?: return
        if (local.value.isSending) return
        val history = state.value.messages
        val withoutQuestion = if (history.lastOrNull()?.let { it.role == ChatRole.USER && it.text == question } == true) {
            history.dropLast(1)
        } else {
            history
        }
        ask(question, withoutQuestion)
    }

    private fun ask(question: String, history: List<ChatMessage>) {
        local.update { it.copy(isSending = true, error = null, failedQuestion = null) }
        viewModelScope.launch {
            val careerList = careers.getCareers().getOrDefault(emptyList())
            val shared = if (state.value.shareResults) results.latestResult.value else null
            val instruction = AssistantPrompt.systemInstruction(careerList, shared)
            assistant.reply(AssistantPrompt.prepareHistory(history), question, instruction)
                .onSuccess { answer ->
                    chat.add(ChatRole.ASSISTANT, answer)
                    local.update { it.copy(isSending = false) }
                }
                .onFailure { e ->
                    local.update { it.copy(isSending = false, error = e.toUserMessage(), failedQuestion = question) }
                }
        }
    }

    fun dismissError() = local.update { it.copy(error = null) }

    fun askToClear() = local.update { it.copy(confirmClear = true) }
    fun cancelClear() = local.update { it.copy(confirmClear = false) }

    fun clear() {
        local.update { it.copy(confirmClear = false) }
        viewModelScope.launch {
            chat.clear().onFailure { e -> local.update { it.copy(error = e.toUserMessage()) } }
        }
    }
}
