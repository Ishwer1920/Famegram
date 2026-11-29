package com.example.ui.auth

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException

data class AuthErrorResolution(
    val userMessage: String,
    val diagnosticCode: String,
    val isCancellation: Boolean = false,
    val shouldOfferAccountSwitch: Boolean = false
)

/**
 * Structured Google Sign-In & Firebase Auth error mapper (Phase 1).
 * Never exposes tokens, emails, or internal stack traces in user-facing copy or diagnostics.
 */
object AuthErrorMapper {

    fun mapException(error: Throwable): AuthErrorResolution {
        return when (error) {
            is GetCredentialCancellationException -> AuthErrorResolution(
                userMessage = "Sign-in was cancelled. Tap Sign in with Google to choose any Gmail account.",
                diagnosticCode = "CREDENTIAL_CANCELLED",
                isCancellation = true
            )

            is NoCredentialException -> AuthErrorResolution(
                userMessage = "No eligible Google account was returned by Android Credential Manager. " +
                    "Verify a Google account is signed in on this device, Play Services is updated, " +
                    "and this APK's signing SHA-1/SHA-256 fingerprint is registered in Firebase.",
                diagnosticCode = "NO_CREDENTIAL_OR_SHA_MISMATCH",
                shouldOfferAccountSwitch = true
            )

            is GetCredentialException -> {
                val rawType = error.type
                val rawMsg = error.errorMessage?.toString().orEmpty()
                val lower = "$rawType $rawMsg".lowercase()
                when {
                    lower.contains("developer_error") || lower.contains("10:") || lower.contains("sha") || lower.contains("oauth") ->
                        AuthErrorResolution(
                            userMessage = "Google Sign-In configuration mismatch (OAuth/SHA-1). " +
                                "Ensure this build's keystore SHA-1 & SHA-256 are added in Firebase Console and OAuth consent is set to Production.",
                            diagnosticCode = "OAUTH_CONFIG_ERROR"
                        )
                    lower.contains("network") || lower.contains("timeout") ->
                        AuthErrorResolution(
                            userMessage = "Network error while contacting Google Sign-In. Check your internet connection and retry.",
                            diagnosticCode = "CREDENTIAL_NETWORK_ERROR"
                        )
                    lower.contains("access_blocked") || lower.contains("testing") || lower.contains("403") ->
                        AuthErrorResolution(
                            userMessage = "This Gmail account is blocked by the Google Cloud OAuth Consent Screen. " +
                                "Publish the OAuth Consent Screen to Production or add this Gmail as a test user.",
                            diagnosticCode = "OAUTH_CONSENT_RESTRICTED",
                            shouldOfferAccountSwitch = true
                        )
                    else ->
                        AuthErrorResolution(
                            userMessage = "Google Sign-In could not complete (${rawType.substringAfterLast('.')}). Please try again or switch accounts.",
                            diagnosticCode = "CREDENTIAL_ERROR_${rawType.substringAfterLast('.').uppercase()}",
                            shouldOfferAccountSwitch = true
                        )
                }
            }

            is FirebaseAuthUserCollisionException -> AuthErrorResolution(
                userMessage = "This Google account is already linked to another FameGram profile. Sign in directly with that account instead.",
                diagnosticCode = "FIREBASE_ACCOUNT_COLLISION",
                shouldOfferAccountSwitch = true
            )

            is FirebaseAuthInvalidCredentialsException -> AuthErrorResolution(
                userMessage = "Google authentication token expired or was rejected. Please tap Sign in with Google again.",
                diagnosticCode = "FIREBASE_INVALID_CREDENTIAL",
                shouldOfferAccountSwitch = true
            )

            is FirebaseAuthInvalidUserException -> AuthErrorResolution(
                userMessage = "This account is disabled or no longer exists. Choose another Google account or continue as Guest.",
                diagnosticCode = "FIREBASE_INVALID_USER",
                shouldOfferAccountSwitch = true
            )

            is FirebaseNetworkException -> AuthErrorResolution(
                userMessage = "Cannot reach FameGram servers. Check your internet connection and try again.",
                diagnosticCode = "FIREBASE_NETWORK_ERROR"
            )

            is FirebaseAuthException -> {
                val code = error.errorCode.ifBlank { "UNKNOWN" }
                AuthErrorResolution(
                    userMessage = "Authentication failed ($code). Please retry or select a different Google account.",
                    diagnosticCode = "FIREBASE_AUTH_$code",
                    shouldOfferAccountSwitch = true
                )
            }

            else -> {
                val msg = error.message.orEmpty()
                val lower = msg.lowercase()
                when {
                    lower.contains("default_web_client_id") -> AuthErrorResolution(
                        userMessage = "Google Sign-In Web Client ID is missing from this build configuration.",
                        diagnosticCode = "MISSING_WEB_CLIENT_ID"
                    )
                    lower.contains("play services") -> AuthErrorResolution(
                        userMessage = "Google Play Services is unavailable or outdated on this device. Update Google Play Services to sign in with Google.",
                        diagnosticCode = "PLAY_SERVICES_UNAVAILABLE"
                    )
                    else -> AuthErrorResolution(
                        userMessage = "Sign-in failed. Please try again or switch Google accounts.",
                        diagnosticCode = "AUTH_UNKNOWN_ERROR",
                        shouldOfferAccountSwitch = true
                    )
                }
            }
        }
    }

    fun isPlayServicesStatusUsable(connectionResultCode: Int): Boolean = connectionResultCode == 0
}
