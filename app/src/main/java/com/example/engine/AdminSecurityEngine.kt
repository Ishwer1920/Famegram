package com.example.engine

import com.example.model.AdminAccessAttemptState
import com.example.model.AdminPermission
import com.example.model.AdminRolePreset
import com.example.model.AdminSession
import com.example.model.AdminTeamMember
import com.example.model.AppFeatureKey
import com.example.model.FeatureAvailabilityState
import com.example.model.GlobalAdminConfig
import java.security.MessageDigest
import kotlin.math.abs

sealed interface AdminVerificationOutcome {
    data class Approved(
        val sessionExpiresAtEpochMs: Long,
        val resolvedRole: String = "CEO",
        val resolvedPermissions: Set<String> = AdminPermission.ALL_KEYS,
        val isFounderCeo: Boolean = true,
        val acceptedInvitation: Boolean = false
    ) : AdminVerificationOutcome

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
 * Pure zero-trust admin authentication, RBAC permission resolution, rate-limiting,
 * session TTL, and feature-rollout evaluator (Phases 4 & 5).
 *
 * Security design:
 * - Never stores any plaintext admin passcode in the APK.
 * - Uses salted SHA-256 verification backed by server `/adminConfig/security`
 *   AND strict server-verified identity enforced in `firestore.rules` & Cloud Functions.
 * - Supports BOTH Founder CEO (`ishwer1920@gmail.com`) AND backend-verified `/adminTeam/{uid}`
 *   teammates (CEO, SUPER_ADMIN, ADMIN, MODERATOR, SUPPORT, CUSTOM).
 * - Protects CEO role against unauthorized promotion or modification.
 * - Enforces failed-attempt lockout and automatic 30-minute session expiry.
 */
object AdminSecurityEngine {

    const val FOUNDER_CEO_EMAIL = "ishwer1920@gmail.com"
    const val MAX_FAILED_ATTEMPTS = 5L
    const val LOCKOUT_DURATION_MS = 15L * 60L * 1000L // 15 minutes
    const val SESSION_TTL_MS = 30L * 60L * 1000L // 30 minutes
    const val DEFAULT_DIGEST_SALT = "fg_admin_v2_salt_2026"

    // Default salted SHA-256 digest used ONLY when server `/adminConfig/security` has not yet been seeded;
    // backend `firestore.rules` still strictly enforces Founder CEO / active `/adminTeam/{uid}` identity.
    // Plaintext passphrase is NEVER present anywhere in the APK.
    const val FALLBACK_VERIFIER_DIGEST = "a704f8c12df007e58e0656a2aa031634b9bb9c373d1e6af32d6642e7ab0f70dc"

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun normalizeEmail(email: String?): String = email?.trim()?.lowercase().orEmpty()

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

    fun isAllowlistedAdminEmail(email: String?): Boolean =
        normalizeEmail(email) == FOUNDER_CEO_EMAIL

    /**
     * Checks whether a teammate assignment belongs to the authenticated user (UID + normalized email)
     * and is eligible for admin access (`ACTIVE` or pending `INVITED` awaiting acceptance).
     */
    fun isTeamMemberEligible(
        member: AdminTeamMember?,
        uid: String,
        email: String?
    ): Boolean {
        if (member == null || uid.isBlank()) return false
        val cleanEmail = normalizeEmail(email)
        val memberEmail = normalizeEmail(member.email)
        if (cleanEmail.isEmpty() || cleanEmail != memberEmail) return false
        if (member.uid.isNotBlank() && member.uid != uid) return false
        val st = member.status.trim().uppercase()
        return when (st) {
            "ACTIVE" -> member.active
            "INVITED" -> member.active
            else -> false // SUSPENDED, REVOKED, etc.
        }
    }

    /**
     * Strictly checks whether an actor may INVITE a new teammate with [targetRole].
     * - Requires `TEAM_INVITE`.
     * - Non-Founder admins can NEVER invite `CEO` or a role with equal/higher rank than their own.
     * - Invite-only admins cannot attach custom escalated permissions (enforced separately).
     */
    fun canInviteNewTeamMember(
        actorSession: AdminSession?,
        targetRole: AdminRolePreset
    ): Boolean {
        if (actorSession == null || !actorSession.isValidAt()) return false
        val actorIsFounder = actorSession.isFounderCeo || isAllowlistedAdminEmail(actorSession.adminEmail)
        if (actorIsFounder) return true
        if (targetRole == AdminRolePreset.CEO) return false
        if (!actorSession.hasPermission(AdminPermission.TEAM_INVITE)) return false
        val actorRank = AdminRolePreset.fromId(actorSession.role).privilegeRank
        return targetRole.privilegeRank < actorRank
    }

    /**
     * Strictly checks whether an actor may EDIT an existing teammate's role or custom permissions.
     * - Requires `TEAM_EDIT_ROLES` OR `TEAM_ASSIGN_PERMS` (`TEAM_INVITE` alone is NOT sufficient!).
     * - Non-Founder admins can NEVER modify `CEO` or promote/demote equal/higher-ranked roles.
     * - Also verifies requested permissions do not exceed the actor's own granted permissions.
     */
    fun canEditTeamMemberPermissions(
        actorSession: AdminSession?,
        targetRole: AdminRolePreset,
        existingTargetRole: AdminRolePreset? = null,
        requestedPermissions: Collection<String> = emptyList()
    ): Boolean {
        if (actorSession == null || !actorSession.isValidAt()) return false
        val actorIsFounder = actorSession.isFounderCeo || isAllowlistedAdminEmail(actorSession.adminEmail)
        if (actorIsFounder) return true
        if (targetRole == AdminRolePreset.CEO || existingTargetRole == AdminRolePreset.CEO) {
            return false
        }
        val hasEditPerm = actorSession.hasPermission(AdminPermission.TEAM_EDIT_ROLES) ||
            actorSession.hasPermission(AdminPermission.TEAM_ASSIGN_PERMS)
        if (!hasEditPerm) return false
        val actorRank = AdminRolePreset.fromId(actorSession.role).privilegeRank
        if (targetRole.privilegeRank >= actorRank) return false
        if (existingTargetRole != null && existingTargetRole.privilegeRank >= actorRank) return false
        if (requestedPermissions.isNotEmpty()) {
            val actorPerms = actorSession.effectivePermissions()
            val expandedReq = AdminPermission.expandLegacyPermissions(requestedPermissions)
            if (AdminPermission.FOUNDER_RECOVERY_MANAGE.key in expandedReq) return false
            if (!actorPerms.containsAll(expandedReq)) return false
        }
        return true
    }

    /**
     * Resolves whether an actor is allowed to assign or modify a target role.
     * Separates new invitations (`existingTargetRole == null`) from editing existing roles (`existingTargetRole != null`).
     */
    fun canAssignOrModifyRole(
        actorSession: AdminSession?,
        targetRole: AdminRolePreset,
        existingTargetRole: AdminRolePreset? = null
    ): Boolean {
        return if (existingTargetRole != null) {
            canEditTeamMemberPermissions(actorSession, targetRole, existingTargetRole)
        } else {
            canInviteNewTeamMember(actorSession, targetRole) ||
                canEditTeamMemberPermissions(actorSession, targetRole, null)
        }
    }

    /**
     * Protects Founder CEO and equal/higher-ranked admins from suspension or revocation by lower admins.
     */
    fun canSuspendOrRevokeTarget(
        actorSession: AdminSession?,
        targetEmail: String?,
        targetRole: AdminRolePreset?,
        isTargetBackupOwner: Boolean = false
    ): Boolean {
        if (actorSession == null || !actorSession.isValidAt()) return false
        if (isAllowlistedAdminEmail(targetEmail) || targetRole == AdminRolePreset.CEO) return false
        val actorIsFounder = actorSession.isFounderCeo || isAllowlistedAdminEmail(actorSession.adminEmail)
        if (isTargetBackupOwner && !actorIsFounder) return false
        if (actorIsFounder) return true
        if (targetRole != null) {
            val actorRank = AdminRolePreset.fromId(actorSession.role).privilegeRank
            if (targetRole.privilegeRank >= actorRank) return false
        }
        return true
    }

    /**
     * Validates high-entropy one-time Founder recovery code syntax (e.g. `FG71-XXXX-XXXX-XXXX`).
     */
    fun validateFounderRecoveryCodeFormat(rawCode: String): String? {
        val clean = rawCode.trim().uppercase().replace(" ", "")
        if (clean.length < 12) return "Enter your complete recovery code."
        if (!Regex("^[A-Z0-9-]{12,48}$").matches(clean)) {
            return "Recovery code contains invalid characters."
        }
        return null
    }

    /**
     * Prevents removing the final recoverable owner when no verified backup owner or recovery code remains.
     */
    fun canRemoveOwnerAccess(
        hasVerifiedPrimaryOwner: Boolean,
        hasVerifiedBackupOwner: Boolean,
        removingPrimaryOwner: Boolean
    ): Boolean {
        if (removingPrimaryOwner) return hasVerifiedBackupOwner
        return hasVerifiedPrimaryOwner
    }

    fun resolveEffectivePermissions(
        isFounderCeo: Boolean,
        teamMember: AdminTeamMember?
    ): Set<String> {
        if (isFounderCeo) return AdminPermission.ALL_KEYS
        if (teamMember == null) return emptySet()
        val preset = AdminRolePreset.fromId(teamMember.rolePreset.ifBlank { teamMember.roleId })
        if (preset == AdminRolePreset.CEO) return AdminPermission.ALL_KEYS
        val expanded = AdminPermission.expandLegacyPermissions(teamMember.permissions)
        return if (expanded.isNotEmpty()) expanded else preset.defaultPermissions
    }

    fun evaluateAttempt(
        email: String?,
        rawPasscode: String,
        attemptState: AdminAccessAttemptState,
        expectedDigest: String,
        salt: String = DEFAULT_DIGEST_SALT,
        nowMs: Long = System.currentTimeMillis(),
        uid: String = "",
        teamMember: AdminTeamMember? = null
    ): AdminVerificationOutcome {
        if (attemptState.lockedUntilEpochMs > nowMs) {
            val remSec = ((attemptState.lockedUntilEpochMs - nowMs + 999L) / 1000L).coerceAtLeast(1L)
            return AdminVerificationOutcome.RateLimited(
                remainingSeconds = remSec,
                message = "Too many failed admin attempts. Try again in ${formatLockoutTime(remSec)}."
            )
        }

        val isFounder = isAllowlistedAdminEmail(email)
        val memberStatus = teamMember?.status?.trim()?.uppercase().orEmpty()
        if (!isFounder) {
            if (teamMember != null && (memberStatus == "REVOKED" || !teamMember.active)) {
                return AdminVerificationOutcome.Denied(
                    message = "Your administrator access has been revoked. Contact the FameGram CEO.",
                    remainingAttempts = 0
                )
            }
            if (teamMember != null && memberStatus == "SUSPENDED") {
                return AdminVerificationOutcome.Denied(
                    message = "Your administrator access is currently suspended.",
                    remainingAttempts = 0
                )
            }
            if (!isTeamMemberEligible(teamMember, uid, email)) {
                val nextFails = attemptState.failedAttempts + 1L
                val remaining = (MAX_FAILED_ATTEMPTS - nextFails).coerceAtLeast(0L).toInt()
                return AdminVerificationOutcome.Denied(
                    message = "You don't have permission to access this section.",
                    remainingAttempts = remaining
                )
            }
        }

        val cleanInput = rawPasscode.trim()
        if (cleanInput.isEmpty()) {
            return AdminVerificationOutcome.Denied(
                message = "Enter your administrator access code.",
                remainingAttempts = (MAX_FAILED_ATTEMPTS - attemptState.failedAttempts).coerceAtLeast(0L).toInt()
            )
        }

        val actualDigest = computeSaltedDigest(cleanInput, salt)
        return if (constantTimeEquals(actualDigest, expectedDigest.trim().lowercase())) {
            val resolvedRole = if (isFounder) {
                AdminRolePreset.CEO.id
            } else {
                AdminRolePreset.fromId(teamMember?.rolePreset?.ifBlank { teamMember.roleId }).id
            }
            val resolvedPerms = resolveEffectivePermissions(isFounder, teamMember)
            AdminVerificationOutcome.Approved(
                sessionExpiresAtEpochMs = nowMs + SESSION_TTL_MS,
                resolvedRole = resolvedRole,
                resolvedPermissions = resolvedPerms,
                isFounderCeo = isFounder,
                acceptedInvitation = !isFounder && memberStatus == "INVITED"
            )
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
                    message = "Invalid administrator access code. $remaining attempt(s) remaining.",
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

    /**
     * Checks whether an [AdminSession] is valid and active at [nowMs].
     * Works for Founder CEO AND verified active teammates (and honors live revocation via [teamMember]).
     */
    fun isSessionActive(
        session: AdminSession?,
        nowMs: Long = System.currentTimeMillis(),
        teamMember: AdminTeamMember? = null
    ): Boolean {
        if (session == null) return false
        if (!session.active || session.expiresAtEpochMs <= nowMs) return false
        if (isAllowlistedAdminEmail(session.adminEmail)) return true
        // For non-founder teammates, verify the live team record isn't revoked/suspended when supplied
        if (teamMember != null) {
            return teamMember.active && teamMember.status.equals("ACTIVE", ignoreCase = true)
        }
        return session.uid.isNotBlank() && session.adminEmail.isNotBlank() &&
            session.role.uppercase() in setOf(
                "CEO", "FOUNDER_CEO", "SUPER_ADMIN", "ADMIN", "TEAM_ADMIN",
                "DEVELOPER", "MODERATOR", "SUPPORT", "SUPPORT_MANAGER",
                "ANALYTICS_MANAGER", "CUSTOM"
            )
    }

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
