package com.careerpathexplorer.data.remote

import com.careerpathexplorer.domain.assistant.ChatMessage
import com.careerpathexplorer.domain.assistant.ChatRole
import com.careerpathexplorer.utils.FirebaseNotConfiguredException
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withTimeout

interface AssistantService {
    /**
     * Sends [question] with the recent [history] and the grounding [systemInstruction].
     * Returns the assistant's answer text.
     */
    suspend fun reply(history: List<ChatMessage>, question: String, systemInstruction: String): Result<String>
}

/**
 * Gemini through Firebase AI Logic (Gemini Developer API backend).
 *
 * Security: there is no API key in the app. Requests go to Firebase, which holds the key
 * server-side and rejects anything without a valid App Check token (see AppCheckSetup).
 *
 * Models are tried in order; the next one is used only if a model name is not available
 * (models are renamed and retired over time). Change [MODELS] to switch.
 */
@Singleton
class FirebaseAssistantService @Inject constructor(
    private val status: FirebaseStatus,
) : AssistantService {

    override suspend fun reply(
        history: List<ChatMessage>,
        question: String,
        systemInstruction: String,
    ): Result<String> = runCatching {
        if (!status.isConfigured) throw FirebaseNotConfiguredException()
        val previous = history.map { it.toContent() }
        var lastError: Throwable? = null
        for (modelName in MODELS) {
            try {
                return@runCatching ask(modelName, previous, question, systemInstruction)
            } catch (e: Throwable) {
                if (!isModelUnavailable(e)) throw e
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("No AI model is available.")
    }

    private suspend fun ask(modelName: String, history: List<Content>, question: String, instruction: String): String {
        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.3f      // factual, consistent answers
                maxOutputTokens = 800
            },
            systemInstruction = content { text(instruction) },
        )
        val response = withTimeout(TIMEOUT_MS) { model.startChat(history).sendMessage(question.trim()) }
        return response.text?.trim()?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("The assistant returned an empty answer. Please try asking another way.")
    }

    private fun ChatMessage.toContent(): Content =
        content(role = if (role == ChatRole.USER) "user" else "model") { text(this@toContent.text) }

    private fun isModelUnavailable(e: Throwable): Boolean {
        val msg = (e.message ?: "").lowercase()
        return ("model" in msg && ("not found" in msg || "not supported" in msg || "is not available" in msg)) ||
            "404" in msg
    }

    companion object {
        /** Current recommended models for Firebase AI Logic (December 2026). */
        val MODELS = listOf("gemini-3.5-flash-lite", "gemini-3.8-flash")
        private const val TIMEOUT_MS = 45_000L
    }
}
