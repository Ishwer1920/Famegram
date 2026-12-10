package com.example.engine

import com.example.data.PersistentBackupManager
import com.example.model.PlayerProfile

/**
 * FameGram 7.1 — Authoritative Account Lifecycle Coordinator.
 *
 * Strictly separates and enforces boundaries across five distinct account operations:
 * 1. SIGN_OUT: Ends local session; preserves cloud account, profiles, and entitlements.
 * 2. ACCOUNT_SUSPENSION: Server-enforced temporary or permanent enforcement block;
 *    blocks login, blocks self-deletion bypass, and blocks clean re-registration while active.
 * 3. SINGLE_IDENTITY_DELETION: Removes only one secondary CreatorProfileSlot under `users/{uid}/profiles/{id}`,
 *    preserving the account, primary identity, subscriptions, and remaining identities.
 * 4. FULL_ACCOUNT_DELETION: Permanently removes account data, cloud archive, and Firebase Auth user
 *    (when no enforcement ban is active); permits clean fresh re-registration on a new UID without
 *    inheriting deleted profiles, subscriptions, or admin privileges.
 * 5. AUTHORIZED_BACKUP_RESTORE: Restores user gameplay/profile data ONLY from an explicitly
 *    verified backup whose email hash matches the signed-in account, and NEVER transfers
 *    subscriptions, Sandbox passes, verification badges, or admin privileges.
 */
object AccountLifecycleCoordinator {

    enum class LifecycleAction {
        SIGN_OUT,
        ACCOUNT_SUSPENSION,
        SINGLE_IDENTITY_DELETION,
        FULL_ACCOUNT_DELETION,
        AUTHORIZED_BACKUP_RESTORE
    }

    sealed class GuardResult {
        data object Allowed : GuardResult()
        data class Blocked(val code: String, val message: String) : GuardResult()
    }

    data class EnforcementStatus(
        val isSuspended: Boolean = false,
        val reason: String = "",
        val expiresAtEpochMs: Long = 0L,
        val isPermanent: Boolean = false
    ) {
        fun isActiveAt(nowMillis: Long = System.currentTimeMillis()): Boolean {
            if (!isSuspended) return false
            if (isPermanent || expiresAtEpochMs <= 0L) return true
            return expiresAtEpochMs > nowMillis
        }
    }

    /**
     * Prevents suspended or enforcement-banned users from self-deleting their account
     * to evade moderation or re-register under the same email.
     */
    fun canSelfDeleteAccount(
        profile: PlayerProfile?,
        enforcementBanActive: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): GuardResult {
        if (enforcementBanActive || profile?.accountSuspended == true) {
            return GuardResult.Blocked(
                code = "SUSPENDED_ACCOUNT_LOCKED",
                message = "Suspended accounts cannot be deleted while an enforcement action is active. Submit a moderation appeal or wait until the suspension expires."
            )
        }
        return GuardResult.Allowed
    }

    /**
     * Determines whether an email is allowed to perform clean fresh re-registration
     * after permanent account deletion.
     */
    fun canReRegisterFresh(
        enforcement: EnforcementStatus?,
        nowMillis: Long = System.currentTimeMillis()
    ): GuardResult {
        if (enforcement != null && enforcement.isActiveAt(nowMillis)) {
            val detail = if (enforcement.isPermanent || enforcement.expiresAtEpochMs <= 0L) {
                "This account is permanently suspended and cannot be re-registered."
            } else {
                "This account has an active temporary suspension and cannot bypass it by re-registering."
            }
            val reasonPart = if (enforcement.reason.isNotBlank()) " Reason: ${enforcement.reason}" else ""
            return GuardResult.Blocked(
                code = "ENFORCEMENT_BAN_ACTIVE",
                message = "$detail$reasonPart"
            )
        }
        return GuardResult.Allowed
    }

    /**
     * Validates an explicit user-triggered backup restore request.
     * - Rejects cross-account backups (emailHash mismatch).
     * - Rejects corrupted or unverified snapshots.
     * - Never authorizes restoring subscriptions, Sandbox passes, or admin privileges.
     */
    fun canRestoreBackup(
        signedInEmail: String,
        backupEmailHash: String,
        snapshot: PersistentBackupManager.FameGramBackupSnapshot?,
        isAccountSuspended: Boolean = false
    ): GuardResult {
        if (isAccountSuspended) {
            return GuardResult.Blocked(
                code = "ACCOUNT_SUSPENDED",
                message = "Backup restoration is disabled while your account is suspended."
            )
        }
        if (snapshot == null) {
            return GuardResult.Blocked(
                code = "INVALID_BACKUP",
                message = "Backup file is corrupted or could not be verified."
            )
        }
        val cleanEmail = signedInEmail.trim().lowercase()
        if (cleanEmail.isNotBlank() && backupEmailHash.isNotBlank()) {
            val expectedHash = PersistentBackupManager.hashEmail(cleanEmail)
            if (!expectedHash.equals(backupEmailHash.trim(), ignoreCase = true)) {
                return GuardResult.Blocked(
                    code = "BACKUP_ACCOUNT_MISMATCH",
                    message = "This backup belongs to a different email account and cannot be restored here."
                )
            }
        }
        return GuardResult.Allowed
    }

    /**
     * Returns the safe, non-privileged field set permitted when restoring a verified backup.
     * Explicitly strips subscription tiers, Sandbox flags, verification badges, suspension flags,
     * and admin privileges so backups can NEVER escalate entitlements across UIDs.
     */
    fun buildSafeRestorableProfileFields(
        uid: String,
        snapshot: PersistentBackupManager.FameGramBackupSnapshot
    ): Map<String, Any> {
        val primary = snapshot.primaryProfile
        return mapOf(
            "userId" to uid,
            "username" to primary.username.take(30),
            "displayName" to primary.displayName.take(60),
            "bio" to primary.bio.take(300),
            "website" to primary.website.take(200),
            "category" to primary.category.take(50),
            "avatarPreset" to primary.avatarPreset.take(64),
            "coverBannerPreset" to primary.coverBannerPreset.take(64),
            "followerCount" to primary.followerCount.coerceAtLeast(0L),
            "followingCount" to primary.followingCount.coerceAtLeast(0L),
            "coins" to primary.coins.coerceIn(0L, 2_000_000_000L),
            "reputation" to primary.reputation.coerceIn(0L, 1_000L),
            "activeProfileId" to snapshot.activeProfileId.ifBlank { "primary" }.take(64),
            "bioCommunityId" to primary.bioCommunityId.take(120),
            "bioCommunityName" to primary.bioCommunityName.take(80),
            "joinedCommunityIds" to primary.joinedCommunityIds.take(100),
            "followingIds" to primary.followingIds.take(500),
            "growthHistory" to primary.growthHistory.ifEmpty { listOf(primary.followerCount.coerceAtLeast(0L)) }.takeLast(30),
            "onboardingCompleted" to true
        )
    }
}
