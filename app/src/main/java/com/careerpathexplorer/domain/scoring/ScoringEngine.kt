package com.careerpathexplorer.domain.scoring

import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.CareerMatch
import com.careerpathexplorer.domain.models.Dimension
import com.careerpathexplorer.domain.models.Question
import com.careerpathexplorer.domain.models.QuizResult
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

class InsufficientAnswersException(val answered: Int, val required: Int) :
    IllegalArgumentException("Answer at least $required questions to get results (answered $answered).")

/**
 * Converts quiz answers into ranked career matches.
 *
 * How it works:
 * 1. PROFILE. Every chosen answer adds its weights to ten dimensions
 *    (analytical, technical, creative, ...). Unanswered questions add nothing.
 * 2. SHAPE MATCH. For each career, compare the student's profile with the career's
 *    profile using the Pearson correlation. Correlation compares the *shape* of the two
 *    profiles (which dimensions are high, which are low) and ignores overall size, so a
 *    student who answered strongly everywhere is not automatically matched to everything.
 * 3. PERCENT. Correlation r (-1..1) maps to 0..100 as (r + 1) / 2 * 100.
 *    50% means no particular alignment, 100% means identical shape.
 * 4. REASONS. A dimension is a reason when both the student and the career are above
 *    their own average on it; reasons are ordered by how much they add to the match.
 * 5. RANKING. Highest percent first; exact ties broken by raw correlation, then title,
 *    so identical answers always give identical output.
 *
 * Because a career's score depends on all ten dimensions and at least [MIN_ANSWERED_FRACTION]
 * of the quiz must be answered, no recommendation can rest on a single answer.
 * The percentage describes fit with the student's answers. It is not a probability of success.
 */
object ScoringEngine {

    const val MIN_ANSWERED_FRACTION = 0.75
    private const val MAX_REASONS = 3
    private const val MAX_STRENGTHS = 3

    fun requiredAnswers(totalQuestions: Int): Int = ceil(totalQuestions * MIN_ANSWERED_FRACTION).toInt()

    /** Counts answers that point at a real option of a real question. */
    fun countValidAnswers(questions: List<Question>, answers: Map<String, String>): Int =
        questions.count { q -> answers[q.id]?.let { id -> q.options.any { it.id == id } } == true }

    fun buildProfile(questions: List<Question>, answers: Map<String, String>): Map<Dimension, Double> {
        val totals = Dimension.entries.associateWith { 0.0 }.toMutableMap()
        for (question in questions) {
            val optionId = answers[question.id] ?: continue
            val option = question.options.firstOrNull { it.id == optionId } ?: continue
            option.weights.forEach { (dimension, weight) ->
                totals[dimension] = totals.getValue(dimension) + weight
            }
        }
        return totals
    }

    fun match(profile: Map<Dimension, Double>, career: Career): CareerMatch {
        val dims = Dimension.entries
        val student = dims.map { profile[it] ?: 0.0 }
        val target = dims.map { career.profile[it] ?: 0.0 }
        val studentMean = student.average()
        val targetMean = target.average()
        val ds = student.map { it - studentMean }
        val dt = target.map { it - targetMean }

        val numerator = ds.indices.sumOf { ds[it] * dt[it] }
        val denominator = sqrt(ds.sumOf { it * it }) * sqrt(dt.sumOf { it * it })
        val correlation = if (denominator == 0.0) 0.0 else (numerator / denominator).coerceIn(-1.0, 1.0)
        val percent = ((correlation + 1.0) / 2.0 * 100.0).roundToInt().coerceIn(0, 100)

        val reasons = dims.indices
            .filter { ds[it] > 0.0 && dt[it] > 0.0 }
            .sortedWith(compareByDescending<Int> { ds[it] * dt[it] }.thenBy { it })
            .take(MAX_REASONS)
            .map { dims[it] }

        return CareerMatch(career = career, percent = percent, correlation = correlation, reasons = reasons)
    }

    fun rank(profile: Map<Dimension, Double>, careers: List<Career>): List<CareerMatch> =
        careers.map { match(profile, it) }.sortedWith(
            compareByDescending<CareerMatch> { it.percent }
                .thenByDescending { it.correlation }
                .thenBy { it.career.title }
                .thenBy { it.career.id }
        )

    fun strengths(profile: Map<Dimension, Double>): List<Dimension> =
        profile.entries
            .filter { it.value > 0.0 }
            .sortedWith(compareByDescending<Map.Entry<Dimension, Double>> { it.value }.thenBy { it.key.ordinal })
            .take(MAX_STRENGTHS)
            .map { it.key }

    /**
     * Full pipeline. Throws [InsufficientAnswersException] when too few questions are answered.
     */
    fun calculate(
        questions: List<Question>,
        answers: Map<String, String>,
        careers: List<Career>,
        completedAtMillis: Long,
    ): QuizResult {
        require(questions.isNotEmpty()) { "The quiz has no questions." }
        require(careers.isNotEmpty()) { "There are no careers to match against." }
        val answered = countValidAnswers(questions, answers)
        val required = requiredAnswers(questions.size)
        if (answered < required) throw InsufficientAnswersException(answered, required)

        val profile = buildProfile(questions, answers)
        return QuizResult(
            matches = rank(profile, careers),
            profile = profile,
            strengths = strengths(profile),
            answers = answers,
            answeredCount = answered,
            totalQuestions = questions.size,
            completedAtMillis = completedAtMillis,
        )
    }
}
