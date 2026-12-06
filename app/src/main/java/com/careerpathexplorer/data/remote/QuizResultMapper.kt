package com.careerpathexplorer.data.remote

import com.careerpathexplorer.domain.models.QuizResult

/** What is read back from a stored quiz result document. */
data class StoredQuizResult(
    val answers: Map<String, String>,
    val completedAtMillis: Long,
)

/**
 * Maps quiz results to and from Firestore documents at users/{uid}/quizResults/{id}.
 *
 * The ANSWERS are the source of truth. The ranked matches are recalculated from them
 * when read back, so stored results always agree with the scoring rules.
 * A small summary (top matches, strengths) is stored too, so the data is readable in
 * the Firebase console and usable by later features without recalculating.
 */
object QuizResultMapper {

    /** Bump when ScoringEngine changes in a way that changes results. */
    const val ALGORITHM_VERSION = 1L
    const val MAX_STORED_MATCHES = 5

    /** Fields allowed by the security rules, excluding the server timestamp added by the repository. */
    fun toFirestore(result: QuizResult): Map<String, Any> = mapOf(
        "answers" to result.answers,
        "topMatches" to result.matches.take(MAX_STORED_MATCHES).map {
            mapOf("careerId" to it.career.id, "percent" to it.percent.toLong())
        },
        "strengths" to result.strengths.map { it.name },
        "answeredCount" to result.answeredCount.toLong(),
        "totalQuestions" to result.totalQuestions.toLong(),
        "completedAtMillis" to result.completedAtMillis,
        "algorithmVersion" to ALGORITHM_VERSION,
    )

    /** Returns null when the document is missing required fields. */
    fun fromFirestore(data: Map<String, Any?>): StoredQuizResult? {
        val rawAnswers = data["answers"] as? Map<*, *> ?: return null
        val answers = rawAnswers.entries
            .mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }
            .toMap()
        if (answers.isEmpty()) return null
        val completedAt = (data["completedAtMillis"] as? Number)?.toLong() ?: return null
        return StoredQuizResult(answers = answers, completedAtMillis = completedAt)
    }
}
