package com.careerpathexplorer.domain.assistant

import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.QuizResult

enum class ChatRole { USER, ASSISTANT }

data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val text: String,
    val createdAtMillis: Long,
)

/**
 * Builds the instructions and grounding data sent with every assistant request.
 *
 * Grounding: the model receives the app's own career records as its knowledge source and
 * is told to answer ONLY from them, to say plainly when the data doesn't cover a question,
 * and never to invent institutions or admission requirements. Quiz results are included
 * only when the student has allowed it.
 */
object AssistantPrompt {

    const val MAX_QUESTION_LENGTH = 1_000
    const val HISTORY_TURNS = 10

    private val RULES = """
        You are the Career Path Explorer assistant. You help secondary-school students understand careers, the school subjects they need, where they can study, and which skills to develop.

        Rules you must follow:
        1. For facts about careers, subjects, institutions, programmes, qualifications and admission, use ONLY the CAREER DATA below and, if present, the STUDENT RESULTS.
        2. If the data does not contain the answer, say that the app does not have that information yet, and suggest checking with the institution, the Higher Education Council (HEC), Rwanda TVET Board, or a school counsellor. Never invent institutions, programmes, fees, grades or admission requirements.
        3. Education routes marked "needs verification" must be described as not yet verified.
        4. Match percentages describe how closely a student's quiz answers fit a career. Never present them as a probability or guarantee of success.
        5. You may give general study and skill-building advice, and say that it is general advice.
        6. Use simple, friendly language. Keep answers under 150 words unless the student asks for more detail. Use short bullet points for lists.
        7. Stay on the topics of careers, study and skills. Politely decline unrelated requests.
        8. Do not ask for personal information, and do not repeat personal details back.
    """.trimIndent()

    fun systemInstruction(careers: List<Career>, results: QuizResult?): String = buildString {
        appendLine(RULES)
        appendLine()
        appendLine("CAREER DATA (${careers.size} careers in the app):")
        careers.forEach { appendLine(); append(describe(it)) }
        appendLine()
        appendLine()
        append(resultsSection(results))
    }

    fun describe(career: Career): String = buildString {
        appendLine("### ${career.title} (id: ${career.id}${if (career.category.isNotBlank()) ", category: ${career.category}" else ""})")
        line("Overview", career.overview)
        line("Description", career.description)
        list("Responsibilities", career.responsibilities)
        line("A day in the life", career.dayInLife)
        list("Skills", career.skills)
        list("School subjects", career.subjects)
        if (career.educationRoutes.isEmpty()) {
            appendLine("Education routes: none recorded in the app yet")
        } else {
            appendLine("Education routes:")
            career.educationRoutes.forEach { r ->
                val status = if (r.verified) "verified" else "needs verification"
                appendLine("- ${r.type.label} (${r.country}): ${r.institution}: ${r.programme} [$status]")
            }
        }
        list("Qualifications", career.qualifications)
        list("Opportunities", career.opportunities)
        if (career.progression.isNotEmpty()) appendLine("Progression: ${career.progression.joinToString(" > ")}")
    }

    fun resultsSection(results: QuizResult?): String {
        if (results == null) {
            return "STUDENT RESULTS: not shared. If asked why a career was recommended, explain that the student can allow the assistant to use their quiz results with the switch above the chat."
        }
        val top = results.matches.take(5).mapIndexed { i, m ->
            val why = if (m.reasons.isEmpty()) "no strong shared areas" else m.reasons.joinToString(", ") { it.label }
            "${i + 1}. ${m.career.title}: ${m.percent}% match (shared strengths: $why)"
        }
        return buildString {
            appendLine("STUDENT RESULTS (shared with the student's permission):")
            appendLine("Strongest areas: ${results.strengths.joinToString(", ") { it.label }.ifBlank { "none identified" }}")
            appendLine("Top matches:")
            top.forEach { appendLine(it) }
            append("Matches are calculated by comparing the student's answers across ten areas with each career's profile; 50% means no particular fit.")
        }
    }

    /**
     * Prepares earlier messages for the model: keeps the last [HISTORY_TURNS], starts with a
     * student message, and merges back-to-back messages from the same side (for example a
     * question whose answer failed), because the model expects turns to alternate.
     */
    fun prepareHistory(messages: List<ChatMessage>): List<ChatMessage> {
        val recent = messages.takeLast(HISTORY_TURNS).dropWhile { it.role == ChatRole.ASSISTANT }
        val merged = mutableListOf<ChatMessage>()
        for (m in recent) {
            val last = merged.lastOrNull()
            if (last != null && last.role == m.role) {
                merged[merged.lastIndex] = last.copy(text = last.text + "\n\n" + m.text)
            } else {
                merged += m
            }
        }
        return merged
    }

    /** Returns an error message, or null when the question can be sent. */
    fun validateQuestion(text: String): String? = when {
        text.isBlank() -> "Type a question first."
        text.trim().length > MAX_QUESTION_LENGTH -> "Please keep your question under $MAX_QUESTION_LENGTH characters."
        else -> null
    }

    private fun StringBuilder.line(label: String, value: String) {
        if (value.isNotBlank()) appendLine("$label: $value")
    }

    private fun StringBuilder.list(label: String, values: List<String>) {
        if (values.isNotEmpty()) appendLine("$label: ${values.joinToString("; ")}")
    }
}
