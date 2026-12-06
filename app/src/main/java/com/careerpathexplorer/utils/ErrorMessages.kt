package com.careerpathexplorer.utils

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServiceDisabledException
import kotlinx.coroutines.TimeoutCancellationException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

class FirebaseNotConfiguredException :
    IllegalStateException("Firebase is not set up in this build. Add google-services.json and rebuild.")

class NotSignedInException : IllegalStateException("Please sign in first.")

/** Turns exceptions into short messages a student can act on. */
fun Throwable.toUserMessage(): String = when (this) {
    is FirebaseNotConfiguredException, is NotSignedInException -> message.orEmpty()
    is FirebaseNetworkException -> "No internet connection. Check your connection and try again."
    is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a moment and try again."
    is FirebaseAuthWeakPasswordException -> "That password is too weak. Use at least 8 characters with letters and numbers."
    is FirebaseAuthUserCollisionException -> "An account with this email already exists. Try signing in."
    is FirebaseAuthInvalidUserException -> "We couldn't find an account with those details."
    is FirebaseAuthInvalidCredentialsException -> "The email or password is incorrect."
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "The database refused this request. Check that the Firestore security rules are published."
        FirebaseFirestoreException.Code.UNAVAILABLE -> "The database is unreachable. Check your connection."
        else -> "Something went wrong with the database. Please try again."
    }
    is QuotaExceededException -> "The assistant is busy right now (usage limit reached). Please try again in a minute."
    is APINotConfiguredException, is ServiceDisabledException ->
        "The AI assistant isn't switched on for this Firebase project yet. In the Firebase console, open AI Logic and click Get started (see docs/SETUP.md)."
    is PromptBlockedException, is ResponseStoppedException ->
        "The assistant couldn't answer that question. Please ask about careers, subjects or study routes."
    is RequestTimeoutException, is TimeoutCancellationException -> "The assistant took too long to answer. Please try again."
    is FirebaseAIException -> aiMessage()
    else -> message?.takeIf { it.isNotBlank() } ?: "Something went wrong. Please try again."
}

private fun Throwable.aiMessage(): String {
    val text = (message ?: "").lowercase()
    return when {
        "app check" in text || "appcheck" in text || "app_check" in text ->
            "This copy of the app isn't approved by App Check yet, so the assistant can't answer. Open Profile > App diagnostics for the fix."
        "network" in text || "unable to resolve host" in text -> "No internet connection. Check your connection and try again."
        else -> "The assistant is unavailable right now. Please try again later."
    }
}
