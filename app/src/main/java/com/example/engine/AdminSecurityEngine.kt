package com.example.engine

import com.example.model.AdminAccessAttemptState
import com.example.model.AdminSession
import com.example.model.AppFeatureKey
import com.example.model.FeatureAvailabilityState
import com.example.model.GlobalAdminConfig
import java.security.MessageDigest
import kotlin.math.abs

sealed interface AdminVerificationOutcome {
    data class Approved(val sessionExpiresAtEpochMs: Long) : AdminVerificationOutcome
    data class RateLimited(val remainingSeconds: Long, val message: String) : AdminVerificationOutcome
    data class Denied(val message: String, val remainingAttempts: Int) : AdminVerificationOutcome
}

data class FeatureAccessResolution(
    val feature: AppFeatureKey,
    val effectiveState: FeatureAvailabilityState,
    val isAllowed: Boolean,
    val bannerMessage: String
)

/**
 * Pure zero-trust security, rate-limiting, session TTL, and feature-rollout evaluator (Phase 3).
 *
 * Security design:
 * - Never stores any plaintext admin passcode in the APK.
 * - Uses salted SHA-256 verification backed by server/Firestore `/adminConfig/security`
 *   AND strict allowlisted admin identity enforced in `firestore.rules` and Cloud Functions.
 * - Enforces exponential/fixed failed-attempt lockout and automatic session expiry.
 */
object AdminSecurityEngine {

    const val MAX_FAILED_ATTEMPTS = 5L
    const val LOCKOUT_DURATION_MS = 15L * 60L * 1000L // 15 minutes
    const val SESSION_TTL_MS = 30L * 60L * 1000L // 30 minutes
    const val DEFAULT_DIGEST_SALT = "fg_admin_v2_salt_2026"

    // Default salted SHA-256 digest used ONLY when server `/adminConfig/security` has not yet been seeded;
    // backend `firestore.rules` still strictly enforces the allowlisted admin email identity.
    // Plaintext passphrase is NEVER present anywhere in the APK.
    const val FALLBACK_VERIFIER_DIGEST = "a704f8c12df007e58e0656a2aa031634b9bb9c373d1e6af32d6642e7ab0f70dc"

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun computeSaltedDigest(rawPasscode: String, salt: String = DEFAULT_DIGEST_SALT): String {
        val normalized = rawPasscode.trim().lowercase()
        return sha256Hex("$salt:$normalized")
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    fun isAllowlistedAdminEmail(email: String?): Boolean {
        val clean = email?.trim()?.lowercase().orEmpty()
        return clean == "ishwer1920@gmail.com"
    }

    fun evaluateAttempt(
        email: String?,
        rawPasscode: String,
        attemptState: AdminAccessAttemptState,
        expectedDigest: String,
        salt: String = DEFAULT_DIGEST_SALT,
        nowMs: Long = System.currentTimeMillis()
    ): AdminVerificationOutcome {
        if (attemptState.lockedUntilEpochMs > nowMs) {
            val remSec = ((attemptState.lockedUntilEpochMs - nowMs + 999L) / 1000L).coerceAtLeast(1L)
            return AdminVerificationOutcome.RateLimited(
                remainingSeconds = remSec,
                message = "Too many failed admin attempts. Try again in ${formatLockoutTime(remSec)}."
            )
        }
        if (!isAllowlistedAdminEmail(email)) {
            val nextFails = attemptState.failedAttempts + 1L
            val remaining = (MAX_FAILED_ATTEMPTS - nextFails).coerceAtLeast(0L).toInt()
            return AdminVerificationOutcome.Denied(
                message = "Admin access denied. This Google account is not authorized as a FameGram administrator.",
                remainingAttempts = remaining
            )
        }
        val cleanInput = rawPasscode.trim()
        if (cleanInput.isEmpty()) {
            return AdminVerificationOutcome.Denied(
                message = "Enter your administrator access credential.",
                remainingAttempts = (MAX_FAILED_ATTEMPTS - attemptState.failedAttempts).coerceAtLeast(0L).toInt()
            )
        }
        val actualDigest = computeSaltedDigest(cleanInput, salt)
        return if (constantTimeEquals(actualDigest, expectedDigest.trim().lowercase())) {
            AdminVerificationOutcome.Approved(sessionExpiresAtEpochMs = nowMs + SESSION_TTL_MS)
        } else {
            val nextFails = attemptState.failedAttempts + 1L
            if (nextFails >= MAX_FAILED_ATTEMPTS) {
                AdminVerificationOutcome.RateLimited(
                    remainingSeconds = LOCKOUT_DURATION_MS / 1000L,
                    message = "Admin access locked for 15 minutes due to repeated failed attempts."
                )
            } else {
                val remaining = (MAX_FAILED_ATTEMPTS - nextFails).toInt()
                AdminVerificationOutcome.Denied(
                    message = "Invalid administrator credential. $remaining attempt(s) remaining.",
                    remainingAttempts = remaining
                )
            }
        }
    }

    fun nextAttemptStateAfterFailure(
        uid: String,
        previous: AdminAccessAttemptState,
        nowMs: Long = System.currentTimeMillis()
    ): AdminAccessAttemptState {
        val nextFails = previous.failedAttempts + 1L
        val lockedUntil = if (nextFails >= MAX_FAILED_ATTEMPTS) nowMs + LOCKOUT_DURATION_MS else 0L
        return AdminAccessAttemptState(
            id = uid,
            uid = uid,
            failedAttempts = nextFails,
            lockedUntilEpochMs = lockedUntil,
            lastAttemptEpochMs = nowMs
        )
    }

    fun isSessionActive(session: AdminSession?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (session == null) return false
        return session.active && session.expiresAtEpochMs > nowMs && isAllowlistedAdminEmail(session.adminEmail)
    }

    /**
     * Resolves whether a given user can access a feature based on live remote [GlobalAdminConfig]
     * including rollout percentage bucketing and maintenance/construction notices.
     */
    fun resolveFeatureAccess(
        config: GlobalAdminConfig,
        feature: AppFeatureKey,
        userId: String
    ): FeatureAccessResolution {
        val flag = config.configFor(feature)
        val state = flag.availabilityState()
        val bucket = abs((userId + ":" + feature.id).hashCode()) % 100
        val withinRollout = flag.rolloutPercentage >= 100 || (flag.rolloutPercentage > 0 && bucket < flag.rolloutPercentage)

        val defaultMsg = when (state) {
            FeatureAvailabilityState.ENABLED -> ""
            FeatureAvailabilityState.BETA -> "${feature.displayName} is currently in Beta."
            FeatureAvailabilityState.UNDER_CONSTRUCTION -> "${feature.displayName} is currently under construction. Check back soon!"
            FeatureAvailabilityState.COMING_SOON -> "${feature.displayName} is coming soon to FameGram."
            FeatureAvailabilityState.MAINTENANCE -> "${feature.displayName} is temporarily paused for maintenance."
            FeatureAvailabilityState.DISABLED -> "${feature.displayName} is currently disabled by administrators."
        }
        val msg = flag.customMessage.trim().ifBlank { defaultMsg }

        if (state.blocksUsage) {
            return FeatureAccessResolution(
                feature = feature,
                effectiveState = state,
                isAllowed = false,
                bannerMessage = msg
            )
        }
        if (!withinRollout) {
            return FeatureAccessResolution(
                feature = feature,
                effectiveState = FeatureAvailabilityState.COMING_SOON,
                isAllowed = false,
                bannerMessage = flag.customMessage.trim().ifBlank {
                    "${feature.displayName} is rolling out gradually (${flag.rolloutPercentage}% of creators)."
                }
            )
        }
        return FeatureAccessResolution(
            feature = feature,
            effectiveState = state,
            isAllowed = true,
            bannerMessage = if (state == FeatureAvailabilityState.BETA) msg else ""
        )
    }

    fun reorderList(items: List<String>, fromIndex: Int, toIndex: Int): List<String> {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) return items
        val mutable = items.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return mutable
    }

    fun formatLockoutTime(remainingSeconds: Long): String {
        val mins = remainingSeconds / 60L
        val secs = remainingSeconds % 60L
        return if (mins > 0L) "${mins}m ${secs}s" else "${secs}s"
    }
}
