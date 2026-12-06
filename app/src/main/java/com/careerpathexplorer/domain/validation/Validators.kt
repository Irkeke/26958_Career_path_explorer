package com.careerpathexplorer.domain.validation

/** Form validation. Each function returns an error message, or null when the value is valid. */
object Validators {

    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    const val MIN_PASSWORD_LENGTH = 8

    fun fullName(value: String): String? = when {
        value.isBlank() -> "Full name is required"
        value.trim().length < 2 -> "Name is too short"
        else -> null
    }

    fun email(value: String): String? = when {
        value.isBlank() -> "Email is required"
        !EMAIL.matches(value.trim()) -> "Enter a valid email address"
        else -> null
    }

    /** Rules for new passwords (registration). */
    fun newPassword(value: String): String? = when {
        value.isEmpty() -> "Password is required"
        value.length < MIN_PASSWORD_LENGTH -> "Use at least $MIN_PASSWORD_LENGTH characters"
        value.none { it.isLetter() } || value.none { it.isDigit() } -> "Use at least one letter and one number"
        else -> null
    }

    /** Login only checks presence; the server decides whether it is correct. */
    fun loginPassword(value: String): String? = if (value.isEmpty()) "Password is required" else null

    fun confirmPassword(password: String, confirmation: String): String? = when {
        confirmation.isEmpty() -> "Confirm your password"
        password != confirmation -> "Passwords do not match"
        else -> null
    }
}

object ComparisonRules {
    /** Returns an error message, or null when the pair can be compared. */
    fun validate(careerA: String?, careerB: String?): String? = when {
        careerA.isNullOrBlank() || careerB.isNullOrBlank() -> "Choose two careers to compare"
        careerA == careerB -> "Choose two different careers"
        else -> null
    }
}
