package com.careerpathexplorer.navigation

/**
 * Every destination in the app, defined once so routes cannot drift apart.
 * The quiz shows its "calculating" state inside the quiz screen, so it has no route.
 */
object Routes {
    // Build and Firebase diagnostics, reachable from Profile.
    const val DIAGNOSTICS = "diagnostics"

    // Entry and authentication
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"

    // Bottom-navigation tabs
    const val HOME = "home"
    const val CAREERS = "careers"
    const val FAVOURITES = "favourites"
    const val CHAT = "chat"
    const val PROFILE = "profile"

    // Quiz flow
    const val QUIZ_INTRO = "quiz/intro"
    const val QUIZ = "quiz"
    const val RESULTS = "results"

    // Career detail and comparison
    const val ARG_CAREER_ID = "careerId"
    const val ARG_CAREER_A = "careerA"
    const val ARG_CAREER_B = "careerB"
    const val CAREER_DETAILS = "career/{$ARG_CAREER_ID}"
    const val COMPARE = "compare?$ARG_CAREER_A={$ARG_CAREER_A}&$ARG_CAREER_B={$ARG_CAREER_B}"

    fun careerDetails(careerId: String) = "career/$careerId"

    fun compare(careerA: String? = null, careerB: String? = null): String = buildString {
        append("compare")
        val params = listOfNotNull(
            careerA?.let { "$ARG_CAREER_A=$it" },
            careerB?.let { "$ARG_CAREER_B=$it" },
        )
        if (params.isNotEmpty()) append("?").append(params.joinToString("&"))
    }
}
