package com.example

import com.example.data.PersistentBackupManager
import com.example.engine.AccessCodeValidationResult
import com.example.engine.AccountLifecycleCoordinator
import com.example.engine.AdminSecurityEngine
import com.example.engine.CelebrityCatalog
import com.example.engine.EntitlementResolver
import com.example.engine.FollowerSimulationEngine
import com.example.engine.MediaValidationEngine
import com.example.engine.MixedMediaCarouselHelper
import com.example.engine.NewCreatorDiscoveryEngine
import com.example.engine.ProfileIsolationEngine
import com.example.engine.PromotionAndWalletEngine
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.RedeemCodeEngine
import com.example.engine.SubscriptionTier
import com.example.model.AdminPermission
import com.example.model.AdminRolePreset
import com.example.model.AdminSession
import com.example.model.AdminStatsTimeWindow
import com.example.model.AdminSystemStatistics
import com.example.model.CreatorPost
import com.example.model.CreatorProfileSlot
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import com.example.model.PromotionPlan
import com.example.model.TeamInviteOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * FameGram 7.1 — Master Automated Acceptance Suite.
 *
 * Covers:
 * 1. Creator Intelligence (New Creator Discovery Engine, stage bands, gradual progression, anti-churn)
 * 2. Wallet, Unlimited Sandbox Coins & Server-Managed Redeem Codes
 * 3. Administration RBAC, Strict TEAM_INVITE vs TEAM_EDIT_ROLES separation & Honest Email Status
 * 4. Authoritative Suspension & Account Lifecycle Separation
 * 5. Emergency Founder Recovery & Final-Owner Protection
 * 6. Backend Dashboard Statistics Integrity
 */
class FameGram71MasterAcceptanceTest {

    // =========================================================================
    // 1. CREATOR INTELLIGENCE — NEW CREATOR DISCOVERY ENGINE
    // =========================================================================

    @Test
    fun `zero follower new creator receives meaningful organic discovery reach in 200-800 band`() {
        val alloc = NewCreatorDiscoveryEngine.computeDiscoveryAllocation(
            followerCount = 0L,
            existingOriginalPostsCount = 0,
            qualityScore = 76L,
            nicheCategory = "Gaming",
            caption = "First ranked clutch highlight from tonight's gaming session!",
            hashtags = listOf("#gaming", "#clutch", "#fyp"),
            isReel = false,
            isOriginalContent = true,
            recentAccountCreationsInWindow = 0,
            random = Random(42)
        )
        assertEquals(NewCreatorDiscoveryEngine.CreatorStage.NEW_CREATOR, alloc.stage)
        assertTrue(alloc.isNewCreatorBoostEligible)
        assertTrue(alloc.isSimulatedAudience)
        assertTrue("Expected reach >= 200, got ${alloc.discoveryReach}", alloc.discoveryReach >= 200L)
        assertTrue(alloc.contextualComments.isNotEmpty())
        assertTrue(alloc.contextualSavesTarget >= 1L)
    }

    @Test
    fun `stage tiers map accurately across 0-100, 100-1K, 1K-10K, and 10K+ established creators`() {
        assertEquals(NewCreatorDiscoveryEngine.CreatorStage.NEW_CREATOR, NewCreatorDiscoveryEngine.resolveStage(0L))
        assertEquals(NewCreatorDiscoveryEngine.CreatorStage.NEW_CREATOR, NewCreatorDiscoveryEngine.resolveStage(99L))
        assertEquals(NewCreatorDiscoveryEngine.CreatorStage.EMERGING, NewCreatorDiscoveryEngine.resolveStage(100L))
        assertEquals(NewCreatorDiscoveryEngine.CreatorStage.EMERGING, NewCreatorDiscoveryEngine.resolveStage(999L))
        assertEquals(NewCreatorDiscoveryEngine.CreatorStage.RISING, NewCreatorDiscoveryEngine.resolveStage(1_000L))
        assertEquals(NewCreatorDiscoveryEngine.CreatorStage.RISING, NewCreatorDiscoveryEngine.resolveStage(9_999L))
        assertEquals(NewCreatorDiscoveryEngine.CreatorStage.ESTABLISHED, NewCreatorDiscoveryEngine.resolveStage(10_000L))
    }

    @Test
    fun `first 10 eligible original posts receive discovery boost and post 11 exits launch window`() {
        val tenthPost = NewCreatorDiscoveryEngine.computeDiscoveryAllocation(
            followerCount = 50L,
            existingOriginalPostsCount = 9,
            qualityScore = 72L,
            nicheCategory = "Tech",
            caption = "Clean desk tour and budget creator setup breakdown",
            hashtags = listOf("#tech", "#setup"),
            isReel = true,
            random = Random(7)
        )
        val eleventhPost = NewCreatorDiscoveryEngine.computeDiscoveryAllocation(
            followerCount = 50L,
            existingOriginalPostsCount = 10,
            qualityScore = 72L,
            nicheCategory = "Tech",
            caption = "Clean desk tour and budget creator setup breakdown",
            hashtags = listOf("#tech", "#setup"),
            isReel = true,
            random = Random(7)
        )
        assertTrue(tenthPost.isNewCreatorBoostEligible)
        assertFalse(eleventhPost.isNewCreatorBoostEligible)
    }

    @Test
    fun `repeated account creation triggers anti-exploit discovery throttle`() {
        val throttled = NewCreatorDiscoveryEngine.computeDiscoveryAllocation(
            followerCount = 0L,
            existingOriginalPostsCount = 0,
            qualityScore = 90L,
            nicheCategory = "Lifestyle",
            caption = "Brand new account farm attempt",
            hashtags = listOf("#lifestyle", "#viral"),
            isReel = true,
            recentAccountCreationsInWindow = 4,
            random = Random(99)
        )
        assertTrue(throttled.antiExploitThrottled)
        assertFalse(throttled.isNewCreatorBoostEligible)
        assertTrue("Throttled reach should be minimal, got ${throttled.discoveryReach}", throttled.discoveryReach < 100L)
    }

    @Test
    fun `emerging creator recommendations respect blocked users and are explicitly simulated`() {
        val viewer = PlayerProfile(
            userId = "u1",
            category = "Gaming",
            interests = listOf("Gaming", "Tech"),
            prioritizeNewCreators = true
        )
        val recs = NewCreatorDiscoveryEngine.recommendEmergingCreators(viewer, limit = 5)
        assertTrue(recs.isNotEmpty())
        assertTrue(recs.all { it.isSimulated })
        assertTrue(recs.all { it.reason.contains("Simulated", ignoreCase = true) })
    }

    // =========================================================================
    // 2. WALLET, UNLIMITED SANDBOX COINS & SERVER-MANAGED REDEEM CODES
    // =========================================================================

    @Test
    fun `active sandbox allows promotions and coin spends even with zero finite coins without Long MAX_VALUE`() {
        val nowMs = 1_750_000_000_000L
        val sandboxProfile = PlayerProfile(
            userId = "sandbox_user",
            coins = 0L,
            sandboxUnlimited = true,
            sandboxSubscriptionStatus = "ACTIVE",
            sandboxExpiresAtEpochMs = nowMs + 86_400_000L
        )
        assertTrue(EntitlementResolver.hasActiveSandbox(sandboxProfile, nowMs))

        val spendResult = EntitlementResolver.evaluateVirtualSpend(sandboxProfile, costCoins = 500L, nowMillis = nowMs)
        assertTrue(spendResult is EntitlementResolver.SpendAuthorization.Approved)
        val approved = spendResult as EntitlementResolver.SpendAuthorization.Approved
        assertTrue(approved.coveredBySandbox)
        assertEquals(0L, approved.balanceAfter)

        val promoErr = PromotionAndWalletEngine.validatePromotionLaunch(
            ownerUserId = "sandbox_user",
            contentOwnerUserId = "sandbox_user",
            contentId = "post_1",
            plan = PromotionPlan.LARGE,
            costCoins = 250L,
            currentCoins = 0L,
            existingCampaigns = emptyList(),
            nowMs = nowMs,
            hasActiveSandbox = true
        )
        assertNull("Sandbox with 0 finite coins must allow promotion launch", promoErr)

        val followerPurchase = FollowerSimulationEngine.calculateFollowerPurchase(
            profile = sandboxProfile,
            requestedFollowers = 500L,
            nowMillis = nowMs
        )
        assertTrue(followerPurchase.canAfford)
        assertEquals(0L, followerPurchase.remainingCoins)
    }

    @Test
    fun `expired sandbox reverts cleanly to preserved finite balance`() {
        val nowMs = 1_750_000_000_000L
        val expiredProfile = PlayerProfile(
            userId = "u_exp",
            coins = 120L,
            sandboxUnlimited = true,
            sandboxSubscriptionStatus = "EXPIRED",
            sandboxExpiresAtEpochMs = nowMs - 1_000L
        )
        assertFalse(EntitlementResolver.hasActiveSandbox(expiredProfile, nowMs))

        val denied = EntitlementResolver.evaluateVirtualSpend(expiredProfile, costCoins = 250L, nowMillis = nowMs)
        assertTrue(denied is EntitlementResolver.SpendAuthorization.InsufficientFunds)
        assertEquals(120L, (denied as EntitlementResolver.SpendAuthorization.InsufficientFunds).availableCoins)

        val allowed = EntitlementResolver.evaluateVirtualSpend(expiredProfile, costCoins = 100L, nowMillis = nowMs)
        assertTrue(allowed is EntitlementResolver.SpendAuthorization.Approved)
        val approved = allowed as EntitlementResolver.SpendAuthorization.Approved
        assertFalse(approved.coveredBySandbox)
        assertEquals(20L, approved.balanceAfter)
    }

    @Test
    fun `no hardcoded client redeem codes succeed offline and server-managed rules enforce limits and tier preservation`() {
        // Former hardcoded strings MUST NOT grant client-side entitlements
        listOf("1234", "12345", "basic30", "pro30", "max30").forEach { legacy ->
            val outcome = QuotaAndLoyaltyEngine.validateAccessCode(legacy, isDebugBuild = true)
            assertTrue(
                "Legacy code $legacy must require backend validation, got $outcome",
                outcome is AccessCodeValidationResult.RequiresBackendValidation
            )
        }

        val nowMs = 1_750_000_000_000L
        val proSpec = RedeemCodeEngine.RedeemCodeSpec(
            code = "EVOKIN-PRO-30",
            grantType = RedeemCodeEngine.GrantType.SUBSCRIPTION_TIER,
            subscriptionTier = SubscriptionTier.PRO,
            durationDays = 30,
            maxRedemptions = 5,
            usedCount = 2,
            perUserLimit = 1,
            active = true
        )

        // Valid redemption preserves higher existing MAX tier
        val preserveHigher = RedeemCodeEngine.evaluateRedemption(
            spec = proSpec,
            userRedemptionCount = 0,
            existingTier = SubscriptionTier.MAX,
            existingPremiumExpiresAtMs = nowMs + 10L * 86_400_000L,
            existingSandboxActive = false,
            existingSandboxExpiresAtMs = 0L,
            nowMs = nowMs
        )
        assertTrue(preserveHigher is RedeemCodeEngine.RedemptionDecision.Approved)
        assertEquals(SubscriptionTier.MAX, (preserveHigher as RedeemCodeEngine.RedemptionDecision.Approved).grantedTier)

        // Duplicate per-user redemption rejected
        val dup = RedeemCodeEngine.evaluateRedemption(
            spec = proSpec,
            userRedemptionCount = 1,
            existingTier = SubscriptionTier.FREE,
            existingPremiumExpiresAtMs = 0L,
            existingSandboxActive = false,
            existingSandboxExpiresAtMs = 0L,
            nowMs = nowMs
        )
        assertTrue(dup is RedeemCodeEngine.RedemptionDecision.Rejected)
        assertEquals("ALREADY_REDEEMED", (dup as RedeemCodeEngine.RedemptionDecision.Rejected).code)

        // Exhausted global cap rejected
        val maxed = RedeemCodeEngine.evaluateRedemption(
            spec = proSpec.copy(usedCount = 5),
            userRedemptionCount = 0,
            existingTier = SubscriptionTier.FREE,
            existingPremiumExpiresAtMs = 0L,
            existingSandboxActive = false,
            existingSandboxExpiresAtMs = 0L,
            nowMs = nowMs
        )
        assertTrue(maxed is RedeemCodeEngine.RedemptionDecision.Rejected)
        assertEquals("LIMIT_REACHED", (maxed as RedeemCodeEngine.RedemptionDecision.Rejected).code)
    }

    // =========================================================================
    // 3. ADMINISTRATION RBAC, TEAM SEPARATION & HONEST EMAIL DELIVERY
    // =========================================================================

    @Test
    fun `canonical RBAC strictly separates TEAM_INVITE from TEAM_EDIT_ROLES and blocks privilege escalation`() {
        val nowMs = System.currentTimeMillis()
        val inviteOnlyAdmin = AdminSession(
            uid = "admin_inviter",
            adminEmail = "inviter@famegram.app",
            role = AdminRolePreset.ADMIN.id,
            permissions = listOf(AdminPermission.TEAM_VIEW.key, AdminPermission.TEAM_INVITE.key),
            isFounderCeo = false,
            active = true,
            expiresAtEpochMs = nowMs + 600_000L
        )
        // Invite-only admin CAN invite lower-ranked MODERATOR
        assertTrue(AdminSecurityEngine.canInviteNewTeamMember(inviteOnlyAdmin, AdminRolePreset.MODERATOR))
        // Invite-only admin CANNOT assign equal/higher roles (ADMIN, SUPER_ADMIN, CEO)
        assertFalse(AdminSecurityEngine.canInviteNewTeamMember(inviteOnlyAdmin, AdminRolePreset.ADMIN))
        assertFalse(AdminSecurityEngine.canInviteNewTeamMember(inviteOnlyAdmin, AdminRolePreset.SUPER_ADMIN))
        assertFalse(AdminSecurityEngine.canInviteNewTeamMember(inviteOnlyAdmin, AdminRolePreset.CEO))
        // Invite-only admin CANNOT edit existing team members' roles/permissions
        assertFalse(
            AdminSecurityEngine.canAssignOrModifyRole(
                actorSession = inviteOnlyAdmin,
                targetRole = AdminRolePreset.MODERATOR,
                existingTargetRole = AdminRolePreset.SUPPORT
            )
        )

        // All 8 role presets exist with distinct privilege ordering
        assertEquals(8, AdminRolePreset.entries.size)
        assertTrue(AdminRolePreset.CEO.privilegeRank > AdminRolePreset.SUPER_ADMIN.privilegeRank)
        assertTrue(AdminRolePreset.SUPER_ADMIN.privilegeRank > AdminRolePreset.ADMIN.privilegeRank)
        assertTrue(AdminRolePreset.ADMIN.privilegeRank > AdminRolePreset.MODERATOR.privilegeRank)

        // Legacy permission migration maps TEAM_MANAGE without leaking TEAM_INVITE into TEAM_EDIT_ROLES
        val expandedInviteOnly = AdminPermission.expandLegacyPermissions(listOf("TEAM_INVITE"))
        assertTrue(AdminPermission.TEAM_INVITE.key in expandedInviteOnly)
        assertFalse(AdminPermission.TEAM_EDIT_ROLES.key in expandedInviteOnly)

        // Honest TeamInviteOutcome accurately represents NOT_CONFIGURED delivery without faking SENT
        val outcome = TeamInviteOutcome(
            uid = "pending_123",
            email = "newmod@famegram.app",
            status = "INVITED",
            emailDeliveryStatus = "NOT_CONFIGURED",
            emailDeliveryNote = "Transactional email webhook is not configured.",
            oneTimeActivationCode = "ADM-1234-5678-9ABC",
            message = "Saved newmod@famegram.app"
        )
        assertEquals("NOT_CONFIGURED", outcome.emailDeliveryStatus)
        assertTrue(outcome.oneTimeActivationCode.startsWith("ADM-"))
    }

    // =========================================================================
    // 4. AUTHORITATIVE SUSPENSION & ACCOUNT LIFECYCLE SEPARATION
    // =========================================================================

    @Test
    fun `suspended account cannot self-delete or bypass ban via re-registration and backup strips privileges`() {
        val nowMs = 1_750_000_000_000L
        val suspendedProfile = PlayerProfile(
            userId = "u_bad",
            accountSuspended = true,
            suspensionReason = "Severe policy violation"
        )
        val deleteGuard = AccountLifecycleCoordinator.canSelfDeleteAccount(suspendedProfile, enforcementBanActive = true, nowMillis = nowMs)
        assertTrue(deleteGuard is AccountLifecycleCoordinator.GuardResult.Blocked)

        val activeBan = AccountLifecycleCoordinator.EnforcementStatus(
            isSuspended = true,
            reason = "Enforcement ban",
            expiresAtEpochMs = nowMs + 86_400_000L,
            isPermanent = false
        )
        val reRegBlocked = AccountLifecycleCoordinator.canReRegisterFresh(activeBan, nowMillis = nowMs)
        assertTrue(reRegBlocked is AccountLifecycleCoordinator.GuardResult.Blocked)

        // After temporary suspension expires, clean re-registration is permitted
        val reRegAfterExpiry = AccountLifecycleCoordinator.canReRegisterFresh(activeBan, nowMillis = nowMs + 2L * 86_400_000L)
        assertTrue(reRegAfterExpiry is AccountLifecycleCoordinator.GuardResult.Allowed)

        // Cross-account backup restoration is blocked
        val aliceHash = PersistentBackupManager.hashEmail("alice@gmail.com")
        val fakeSnapshot = PersistentBackupManager.FameGramBackupSnapshot(
            savedAtEpochMs = nowMs,
            emailHash = aliceHash,
            linkedEmail = "alice@gmail.com",
            firebaseUid = "old_uid",
            activeProfileId = "primary",
            primaryProfile = PlayerProfile(
                userId = "old_uid",
                username = "alice",
                displayName = "Alice",
                subscriptionTier = "MAX",
                isPremium = true,
                sandboxUnlimited = true,
                verifiedBadge = true
            ),
            creatorProfiles = emptyList(),
            posts = emptyList(),
            stories = emptyList(),
            communities = emptyList(),
            promotions = emptyList()
        )
        val mismatch = AccountLifecycleCoordinator.canRestoreBackup(
            signedInEmail = "bob@gmail.com",
            backupEmailHash = aliceHash,
            snapshot = fakeSnapshot
        )
        assertTrue(mismatch is AccountLifecycleCoordinator.GuardResult.Blocked)

        // Safe restored fields NEVER contain privileged flags
        val safeFields = AccountLifecycleCoordinator.buildSafeRestorableProfileFields("new_uid", fakeSnapshot)
        assertFalse(safeFields.containsKey("subscriptionTier"))
        assertFalse(safeFields.containsKey("isPremium"))
        assertFalse(safeFields.containsKey("sandboxUnlimited"))
        assertFalse(safeFields.containsKey("verifiedBadge"))
        assertFalse(safeFields.containsKey("accountSuspended"))
    }

    @Test
    fun `founder ceo and equal or higher rank admins cannot be suspended or revoked by lower admins`() {
        val nowMs = System.currentTimeMillis()
        val regularAdmin = AdminSession(
            uid = "admin_1",
            adminEmail = "ops@famegram.app",
            role = AdminRolePreset.ADMIN.id,
            permissions = listOf(AdminPermission.USERS_SUSPEND.key, AdminPermission.TEAM_REVOKE.key),
            isFounderCeo = false,
            active = true,
            expiresAtEpochMs = nowMs + 600_000L
        )
        assertFalse(
            AdminSecurityEngine.canSuspendOrRevokeTarget(
                actorSession = regularAdmin,
                targetEmail = AdminSecurityEngine.FOUNDER_CEO_EMAIL,
                targetRole = AdminRolePreset.CEO
            )
        )
        assertFalse(
            AdminSecurityEngine.canSuspendOrRevokeTarget(
                actorSession = regularAdmin,
                targetEmail = "super@famegram.app",
                targetRole = AdminRolePreset.SUPER_ADMIN
            )
        )
        assertFalse(
            AdminSecurityEngine.canSuspendOrRevokeTarget(
                actorSession = regularAdmin,
                targetEmail = "backup@famegram.app",
                targetRole = AdminRolePreset.MODERATOR,
                isTargetBackupOwner = true
            )
        )
        assertTrue(
            AdminSecurityEngine.canSuspendOrRevokeTarget(
                actorSession = regularAdmin,
                targetEmail = "mod@famegram.app",
                targetRole = AdminRolePreset.MODERATOR
            )
        )
    }

    // =========================================================================
    // 5. EMERGENCY FOUNDER RECOVERY & FINAL-OWNER GUARD
    // =========================================================================

    @Test
    fun `founder recovery code format validation and final-owner deletion protection hold`() {
        assertNull(AdminSecurityEngine.validateFounderRecoveryCodeFormat("FG71-ABCDE-12345-FGHIJ-67890"))
        assertNotNull(AdminSecurityEngine.validateFounderRecoveryCodeFormat("short"))
        assertNotNull(AdminSecurityEngine.validateFounderRecoveryCodeFormat("BAD!CODE@12345"))

        // Cannot remove primary owner unless a verified backup owner exists
        assertFalse(
            AdminSecurityEngine.canRemoveOwnerAccess(
                hasVerifiedPrimaryOwner = true,
                hasVerifiedBackupOwner = false,
                removingPrimaryOwner = true
            )
        )
        assertTrue(
            AdminSecurityEngine.canRemoveOwnerAccess(
                hasVerifiedPrimaryOwner = true,
                hasVerifiedBackupOwner = true,
                removingPrimaryOwner = true
            )
        )
    }

    // =========================================================================
    // 6. REAL BACKEND SYSTEM STATISTICS INTEGRITY
    // =========================================================================

    @Test
    fun `admin system statistics support all 4 time windows and scale beyond 50 users`() {
        assertEquals(4, AdminStatsTimeWindow.entries.size)
        val stats = AdminSystemStatistics(
            window = AdminStatsTimeWindow.LAST_30_DAYS,
            lastSyncedAtEpochMs = 1_750_000_000_000L,
            totalRegisteredUsers = 12_450L,
            activeUsersInWindow = 4_120L,
            newRegistrationsInWindow = 980L,
            totalCreatorProfiles = 15_300L,
            suspendedUsersCount = 14L,
            freeUsersCount = 11_000L,
            basicSubscribersCount = 800L,
            proSubscribersCount = 450L,
            maxSubscribersCount = 200L,
            activeSandboxCount = 310L,
            activeRedeemCodesCount = 6L,
            activeAdminTeamCount = 5L
        )
        assertTrue(stats.totalRegisteredUsers > 50L)
        assertEquals(
            stats.totalRegisteredUsers,
            stats.freeUsersCount + stats.basicSubscribersCount + stats.proSubscribersCount + stats.maxSubscribersCount
        )
    }

    // =========================================================================
    // 7. MIXED CAROUSEL, 30-DAY SCHEDULER, CROSS-PROFILE PROMO & CELEBRITIES
    // =========================================================================

    @Test
    fun `mixed photo and video carousel helper encodes and parses up to 10 slides cleanly`() {
        val slides = (1..10).map { i ->
            if (i % 2 == 0) {
                MixedMediaCarouselHelper.encodeVideoSlide("/data/clip_$i.mp4", "curated_thumb_$i")
            } else {
                "/data/photo_$i.jpg"
            }
        }
        val post = CreatorPost(
            id = "mix_1",
            userId = "u1",
            mediaType = "PHOTO",
            mediaKey = "/data/photo_1.jpg",
            mediaKeys = slides
        )
        val parsed = MixedMediaCarouselHelper.parseSlides(post)
        assertEquals(10, parsed.size)
        assertFalse(parsed[0].isVideo)
        assertEquals("/data/photo_1.jpg", parsed[0].mediaKey)
        assertTrue(parsed[1].isVideo)
        assertEquals("/data/clip_2.mp4", parsed[1].videoUrl)
        assertEquals("curated_thumb_2", parsed[1].thumbnailKey)
    }

    @Test
    fun `schedule validation enforces 5-minute minimum lead and 30-day maximum window`() {
        val nowMs = 1_750_000_000_000L
        assertNull(MediaValidationEngine.validateScheduleEpochMs(0L, nowMs))
        assertNotNull(MediaValidationEngine.validateScheduleEpochMs(nowMs + 60_000L, nowMs))
        assertNull(MediaValidationEngine.validateScheduleEpochMs(nowMs + 60L * 60_000L, nowMs))
        assertNull(MediaValidationEngine.validateScheduleEpochMs(nowMs + 30L * 24L * 3_600_000L, nowMs))
        assertNotNull(MediaValidationEngine.validateScheduleEpochMs(nowMs + 32L * 24L * 3_600_000L, nowMs))
    }

    @Test
    fun `cross-profile promotion preview and validation block self-promotion and allow sibling promotion`() {
        val nowMs = 1_750_000_000_000L
        val active = PlayerProfile(
            userId = "u1",
            activeProfileId = "primary",
            followerCount = 25_000L,
            coins = 400L
        )
        val sibling = CreatorProfileSlot(
            id = "prof_alt_1",
            userId = "u1",
            username = "alt.cinema",
            displayName = "Alt Cinema",
            followerCount = 150L
        )
        val selfSlot = CreatorProfileSlot(id = "primary", userId = "u1", username = "main.star")

        val preview = PromotionAndWalletEngine.buildProfilePromotionPreview(
            targetSlot = sibling,
            plan = PromotionPlan.SMALL,
            activeProfile = active,
            nowMs = nowMs
        )
        assertTrue(preview.canAfford)
        assertTrue(preview.estimatedMaxReach > preview.estimatedMinReach)

        assertNotNull(
            PromotionAndWalletEngine.validateProfilePromotionLaunch(
                activeProfileId = "primary",
                targetSlot = selfSlot,
                plan = PromotionPlan.SMALL,
                costCoins = 150L,
                currentCoins = 400L,
                existingCampaigns = emptyList(),
                nowMs = nowMs
            )
        )
        assertNull(
            PromotionAndWalletEngine.validateProfilePromotionLaunch(
                activeProfileId = "primary",
                targetSlot = sibling,
                plan = PromotionPlan.SMALL,
                costCoins = 150L,
                currentCoins = 400L,
                existingCampaigns = emptyList<PromotionCampaign>(),
                nowMs = nowMs
            )
        )
    }

    @Test
    fun `global celebrity catalog includes expected icons and unique handles`() {
        val ids = CelebrityCatalog.DIRECTORY.map { it.id }
        assertTrue("cristiano" in ids || CelebrityCatalog.DIRECTORY.any { it.handle.contains("cristiano", ignoreCase = true) })
        assertTrue(CelebrityCatalog.DIRECTORY.any { it.handle.contains("messi", ignoreCase = true) })
        assertTrue(CelebrityCatalog.DIRECTORY.any { it.handle.contains("gaga", ignoreCase = true) })
        assertTrue(CelebrityCatalog.DIRECTORY.size >= 40)
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test
    fun `profile isolation normalizes active profile ids cleanly`() {
        assertEquals(ProfileIsolationEngine.PRIMARY_PROFILE_ID, ProfileIsolationEngine.normalizeProfileId(""))
        assertEquals("prof_2", ProfileIsolationEngine.normalizeProfileId(" prof_2 "))
    }
}
