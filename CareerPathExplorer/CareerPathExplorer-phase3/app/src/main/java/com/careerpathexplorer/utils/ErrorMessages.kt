package com.careerpathexplorer.utils

import com.google.firebase.FirebaseNetworkException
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
    else -> message?.takeIf { it.isNotBlank() } ?: "Something went wrong. Please try again."
}
