package com.careerpathexplorer.domain.models

import kotlinx.serialization.Serializable

/**
 * The ten dimensions every quiz answer and every career is described in.
 * Scoring compares the student's dimension profile with each career's profile.
 */
@Serializable
enum class Dimension(val label: String) {
    ANALYTICAL("Analytical thinking"),
    TECHNICAL("Technology"),
    CREATIVE("Creativity"),
    SOCIAL("Working with people"),
    COMMUNICATION("Communication"),
    LEADERSHIP("Leadership"),
    PRACTICAL("Hands-on work"),
    NATURE("Nature and outdoors"),
    ORGANISATION("Organisation and detail"),
    CARING("Helping and caring"),
}

@Serializable
enum class RouteType(val label: String) { UNIVERSITY("University"), TVET("TVET") }

/**
 * One place a student could study for a career.
 * [verified] stays false until someone checks the programme against an official source;
 * the UI then shows a "Needs verification" badge.
 */
@Serializable
data class EducationRoute(
    val country: String = "RW",
    val type: RouteType = RouteType.UNIVERSITY,
    val institution: String = "",
    val programme: String = "",
    val notes: String = "",
    val verified: Boolean = false,
    val sourceUrl: String? = null,
)

/** Every field has a default so incomplete records never crash the app. */
@Serializable
data class Career(
    val id: String,
    val title: String,
    val category: String = "",
    val overview: String = "",
    val description: String = "",
    val responsibilities: List<String> = emptyList(),
    val dayInLife: String = "",
    val skills: List<String> = emptyList(),
    val subjects: List<String> = emptyList(),
    val educationRoutes: List<EducationRoute> = emptyList(),
    val qualifications: List<String> = emptyList(),
    val opportunities: List<String> = emptyList(),
    val progression: List<String> = emptyList(),
    /** 0.0 to 1.0 per dimension: how much this career draws on it. */
    val profile: Map<Dimension, Double> = emptyMap(),
)

@Serializable
data class AnswerOption(
    val id: String,
    val text: String,
    /** Points this answer adds to each dimension. */
    val weights: Map<Dimension, Double> = emptyMap(),
)

@Serializable
data class Question(
    val id: String,
    val text: String,
    val category: String = "",
    val options: List<AnswerOption> = emptyList(),
)

/** One career's result for one student. */
data class CareerMatch(
    val career: Career,
    /** 0 to 100. 50 means no particular alignment; see ScoringEngine. */
    val percent: Int,
    /** Raw correlation in -1.0..1.0, used for exact tie-breaking. */
    val correlation: Double,
    /** Dimensions where both the student and the career score above their averages. */
    val reasons: List<Dimension>,
)

data class QuizResult(
    val matches: List<CareerMatch>,
    val profile: Map<Dimension, Double>,
    val strengths: List<Dimension>,
    val answers: Map<String, String>,
    val answeredCount: Int,
    val totalQuestions: Int,
    val completedAtMillis: Long,
)

data class AppUser(
    val uid: String,
    val name: String?,
    val email: String?,
)
