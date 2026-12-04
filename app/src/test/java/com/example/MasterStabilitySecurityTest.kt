package com.example

import com.example.core.PerformanceMonitor
import com.example.core.UserFacingErrorMapper
import com.example.engine.AdminSecurityEngine
import com.example.engine.ProfileIsolationEngine
import com.example.model.AccountDeletionStatus
import com.example.model.AccountDeletionUiState
import com.example.model.AdminAccessAttemptState
import com.example.model.AdminPermission
import com.example.model.AdminRolePreset
import com.example.model.AdminSession
import com.example.model.AdminTeamMember
import com.example.model.BrandSponsorship
import com.example.model.ChatThread
import com.example.model.CoinTransaction
import com.example.model.CollaborationInvite
import com.example.model.CreatorPost
import com.example.model.CreatorProfileSlot
import com.example.model.ModerationAppeal
import com.example.model.PlayerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Comprehensive JVM unit tests covering:
 * - Admin Access Denied fix, 6 canonical RBAC roles, granular 8-category permissions,
 *   invitation acceptance, expiry, suspension/revocation, and Founder CEO protection.
 * - Strict multi-account isolation under a single Firebase UID across all collections.
 * - Account deletion 8-state lifecycle & retry semantics.
 * - PerformanceMonitor & UserFacingErrorMapper contracts.
 */
class MasterStabilitySecurityTest {

    @Before
    fun resetTelemetry() {
        PerformanceMonitor.resetForTest()
    }

    // --- 1. ADMIN SECURITY & RBAC TESTS ---

    @Test
    fun founderCeo_emailNormalizationAndPasscode_grantsFullPermissions() {
        val now = 1_750_000_000_000L
        val testSecret = "unit_test_admin_secret_2026"
        val expectedDigest = AdminSecurityEngine.computeSaltedDigest(testSecret)
        val eval = AdminSecurityEngine.evaluateAttempt(
            email = "  ISHWER1920@GMAIL.COM  ",
            rawPasscode = testSecret,
            attemptState = AdminAccessAttemptState(uid = "founder_uid"),
            expectedDigest = expectedDigest,
            nowMs = now,
            uid = "founder_uid",
            teamMember = null
        )
        assertTrue(eval is com.example.engine.AdminVerificationOutcome.Approved)
        val approved = eval as com.example.engine.AdminVerificationOutcome.Approved
        assertEquals(AdminRolePreset.CEO.id, approved.resolvedRole)
        assertTrue(approved.isFounderCeo)
        assertTrue(approved.resolvedPermissions.contains(AdminPermission.TEAM_REVOKE.key))
        assertTrue(approved.resolvedPermissions.contains(AdminPermission.SYSTEM_SETTINGS.key))
    }

    @Test
    fun invitedTeamMember_withMatchingUidAndEmail_canAuthenticateAndReceiveGranularPermissions() {
        val now = 1_750_000_000_000L
        val testSecret = "unit_test_admin_secret_2026"
        val expectedDigest = AdminSecurityEngine.computeSaltedDigest(testSecret)
        val moderator = AdminTeamMember(
            id = "mod_uid_1",
            uid = "mod_uid_1",
            email = "moderator@example.com",
            displayName = "Alex Mod",
            rolePreset = AdminRolePreset.MODERATOR.id,
            permissions = AdminRolePreset.MODERATOR.defaultPermissions.toList(),
            active = true,
            status = "INVITED"
        )
        val eval = AdminSecurityEngine.evaluateAttempt(
            email = "Moderator@Example.com",
            rawPasscode = testSecret,
            attemptState = AdminAccessAttemptState(uid = "mod_uid_1"),
            expectedDigest = expectedDigest,
            nowMs = now,
            uid = "mod_uid_1",
            teamMember = moderator
        )
        assertTrue(eval is com.example.engine.AdminVerificationOutcome.Approved)
        val approved = eval as com.example.engine.AdminVerificationOutcome.Approved
        assertEquals(AdminRolePreset.MODERATOR.id, approved.resolvedRole)
        assertFalse(approved.isFounderCeo)
        assertTrue(approved.acceptedInvitation)
        assertTrue(approved.resolvedPermissions.contains(AdminPermission.CONTENT_REMOVE.key))
        assertFalse(approved.resolvedPermissions.contains(AdminPermission.TEAM_INVITE.key))
        assertFalse(approved.resolvedPermissions.contains(AdminPermission.SUBSCRIPTIONS_SUPPORT.key))
    }

    @Test
    fun suspendedOrRevokedAdmin_immediatelyDeniedAndSessionInvalidated() {
        val now = 1_750_000_000_000L
        val testSecret = "unit_test_admin_secret_2026"
        val expectedDigest = AdminSecurityEngine.computeSaltedDigest(testSecret)
        val suspended = AdminTeamMember(
            id = "admin_uid_2",
            uid = "admin_uid_2",
            email = "ops@example.com",
            rolePreset = AdminRolePreset.ADMIN.id,
            permissions = AdminRolePreset.ADMIN.defaultPermissions.toList(),
            active = false,
            status = "SUSPENDED"
        )
        val eval = AdminSecurityEngine.evaluateAttempt(
            email = "ops@example.com",
            rawPasscode = testSecret,
            attemptState = AdminAccessAttemptState(uid = "admin_uid_2"),
            expectedDigest = expectedDigest,
            nowMs = now,
            uid = "admin_uid_2",
            teamMember = suspended
        )
        assertTrue(eval is com.example.engine.AdminVerificationOutcome.Denied)

        val liveSession = AdminSession(
            uid = "admin_uid_2",
            adminEmail = "ops@example.com",
            active = true,
            issuedAtEpochMs = now - 60_000L,
            expiresAtEpochMs = now + 600_000L,
            role = AdminRolePreset.ADMIN.id,
            permissions = AdminRolePreset.ADMIN.defaultPermissions.toList(),
            isFounderCeo = false
        )
        assertFalse(AdminSecurityEngine.isSessionActive(liveSession, nowMs = now, teamMember = suspended))
        val expiredCeoSession = liveSession.copy(
            adminEmail = "ishwer1920@gmail.com",
            isFounderCeo = true,
            expiresAtEpochMs = now - 1_000L
        )
        assertFalse(AdminSecurityEngine.isSessionActive(expiredCeoSession, nowMs = now))
    }

    @Test
    fun ceoRoleProtection_nonFounderCannotPromoteToCeoOrModifyCeo() {
        val now = System.currentTimeMillis()
        val superAdmin = AdminSession(
            uid = "super_1",
            adminEmail = "super@example.com",
            active = true,
            issuedAtEpochMs = now - 60_000L,
            expiresAtEpochMs = now + 600_000L,
            role = AdminRolePreset.SUPER_ADMIN.id,
            permissions = AdminRolePreset.SUPER_ADMIN.defaultPermissions.toList(),
            isFounderCeo = false
        )
        assertFalse(
            AdminSecurityEngine.canAssignOrModifyRole(
                actorSession = superAdmin,
                targetRole = AdminRolePreset.CEO
            )
        )
        assertFalse(
            AdminSecurityEngine.canAssignOrModifyRole(
                actorSession = superAdmin,
                targetRole = AdminRolePreset.ADMIN,
                existingTargetRole = AdminRolePreset.CEO
            )
        )
        assertTrue(
            AdminSecurityEngine.canAssignOrModifyRole(
                actorSession = superAdmin,
                targetRole = AdminRolePreset.MODERATOR
            )
        )

        val founderSession = superAdmin.copy(
            adminEmail = "ishwer1920@gmail.com",
            role = AdminRolePreset.CEO.id,
            isFounderCeo = true
        )
        assertTrue(
            AdminSecurityEngine.canAssignOrModifyRole(
                actorSession = founderSession,
                targetRole = AdminRolePreset.CEO
            )
        )
    }

    @Test
    fun customRoleAndLegacyPermissions_expandAccuratelyWithoutEscalation() {
        val customPerms = listOf(
            AdminPermission.DASHBOARD_VIEW.key,
            AdminPermission.AI_VIEW.key,
            AdminPermission.AI_SETTINGS.key
        )
        val session = AdminSession(
            uid = "custom_uid",
            adminEmail = "ai-curator@example.com",
            active = true,
            role = AdminRolePreset.CUSTOM.id,
            permissions = customPerms,
            isFounderCeo = false
        )
        assertTrue(session.hasPermission(AdminPermission.AI_SETTINGS))
        assertFalse(session.hasPermission(AdminPermission.USERS_SUSPEND))
        assertFalse(session.hasPermission(AdminPermission.TEAM_REVOKE))

        val legacyExpanded = AdminPermission.expandLegacyPermissions(listOf("COMMUNITIES"))
        assertTrue(AdminPermission.COMMUNITIES_MODERATE.key in legacyExpanded)
        assertFalse(AdminPermission.TEAM_INVITE.key in legacyExpanded)
    }

    // --- 2. STRICT MULTI-ACCOUNT ISOLATION TESTS ---

    @Test
    fun multiAccountIsolation_twoProfilesUnderSameUid_zeroCrossProfileLeakage() {
        val primaryId = ProfileIsolationEngine.PRIMARY_PROFILE_ID
        val secondId = "prof_second_1750000"

        val freshSlot = ProfileIsolationEngine.createFreshProfileSlot(
            profileId = secondId,
            ownerUid = "uid_same",
            username = "alt_creator",
            displayName = "Alt Persona",
            bio = "Fresh start",
            category = "Tech"
        )
        assertEquals(0L, freshSlot.followerCount)
        assertEquals(0L, freshSlot.coins)
        assertTrue(freshSlot.followingIds.isEmpty())
        assertTrue(freshSlot.blockedAccountIds.isEmpty())
        assertTrue(freshSlot.restrictedAccountIds.isEmpty())
        assertFalse(freshSlot.verifiedBadge)

        val allPosts = listOf(
            CreatorPost(id = "p1", profileId = primaryId, caption = "Primary Post"),
            CreatorPost(id = "p2", profileId = "", caption = "Legacy Primary Post"),
            CreatorPost(id = "p3", profileId = secondId, caption = "Alt Post")
        )
        val allChats = listOf(
            ChatThread(id = "c1", profileId = primaryId, contactName = "Primary Fan"),
            ChatThread(id = "c2", profileId = secondId, contactName = "Alt Fan")
        )
        val allTx = listOf(
            CoinTransaction(id = "t1", profileId = primaryId, amount = 500L),
            CoinTransaction(id = "t2", profileId = secondId, amount = 50L)
        )
        val allDeals = listOf(
            BrandSponsorship(id = "d1", profileId = primaryId, brandName = "AlphaBrand"),
            BrandSponsorship(id = "d2", profileId = secondId, brandName = "BetaBrand")
        )
        val allCollabs = listOf(
            CollaborationInvite(id = "col1", profileId = primaryId, title = "Primary Collab"),
            CollaborationInvite(id = "col2", profileId = secondId, title = "Alt Collab")
        )
        val allAppeals = listOf(
            ModerationAppeal(id = "a1", profileId = primaryId, contactId = "c1"),
            ModerationAppeal(id = "a2", profileId = secondId, contactId = "c2")
        )

        assertEquals(listOf("p3"), allPosts.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, secondId) }.map { it.id })
        assertEquals(listOf("c2"), allChats.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, secondId) }.map { it.id })
        assertEquals(listOf("t2"), allTx.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, secondId) }.map { it.id })
        assertEquals(listOf("d2"), allDeals.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, secondId) }.map { it.id })
        assertEquals(listOf("col2"), allCollabs.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, secondId) }.map { it.id })
        assertEquals(listOf("a2"), allAppeals.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, secondId) }.map { it.id })

        val snapshot = ProfileIsolationEngine.snapshotToSlot(
            profile = PlayerProfile(
                userId = "uid_same",
                username = "main_creator",
                restrictedAccountIds = listOf("troll_1"),
                blockedAccountIds = listOf("spam_2")
            ),
            ownerUid = "uid_same",
            slotId = primaryId,
            isPrimary = true
        )
        assertEquals(listOf("troll_1"), snapshot.restrictedAccountIds)
        assertEquals(listOf("spam_2"), snapshot.blockedAccountIds)
    }

    @Test
    fun migrationPlanner_preservesAmbiguousRecordsWithoutDeleting() {
        val profiles = listOf(
            CreatorProfileSlot(id = "primary", isPrimary = true, createdAtEpochMs = 1_000L),
            CreatorProfileSlot(id = "prof_2", isPrimary = false, createdAtEpochMs = 5_000L)
        )
        val plan = ProfileIsolationEngine.buildSafeMigrationPlan(
            records = listOf(
                ProfileIsolationEngine.LegacyRecordInput("r1", "posts", "prof_2", 6_000L),
                ProfileIsolationEngine.LegacyRecordInput("r2", "posts", "", 2_000L),
                ProfileIsolationEngine.LegacyRecordInput("r3", "posts", "", 8_000L)
            ),
            profiles = profiles
        )
        assertEquals(1, plan.alreadyScopedCount)
        assertEquals(1, plan.assignedToPrimaryCount)
        assertEquals(1, plan.ambiguousCount)
    }

    // --- 3. ACCOUNT DELETION LIFECYCLE TESTS ---

    @Test
    fun accountDeletionStateMachine_tracksInProgressLockoutAndRetryStates() {
        val idle = AccountDeletionUiState()
        assertFalse(idle.isInProgress)

        val inProgressStates = listOf(
            AccountDeletionStatus.REQUESTED,
            AccountDeletionStatus.BACKUP_PENDING,
            AccountDeletionStatus.DELETION_PENDING,
            AccountDeletionStatus.CLEANING_DATA,
            AccountDeletionStatus.CLEANING_MEDIA,
            AccountDeletionStatus.AUTHENTICATION_REMOVAL
        )
        inProgressStates.forEach { stage ->
            assertTrue("Expected $stage to report isInProgress=true", AccountDeletionUiState(status = stage).isInProgress)
        }

        val failed = AccountDeletionUiState(
            status = AccountDeletionStatus.FAILED_REQUIRES_RETRY,
            backupRequested = true,
            lastError = "Connection problem. Please try again.",
            canRetry = true
        )
        assertFalse(failed.isInProgress)
        assertTrue(failed.canRetry)
        assertTrue(failed.backupRequested)

        val completed = AccountDeletionUiState(status = AccountDeletionStatus.COMPLETED)
        assertFalse(completed.isInProgress)
    }

    // --- 4. PERFORMANCE MONITOR & USER-FACING ERROR MAPPER TESTS ---

    @Test
    fun userFacingErrorMapper_returnsCleanExactMessagesWithoutRawExceptions() {
        assertEquals(
            "You don't have permission to access this section.",
            UserFacingErrorMapper.messageFor(IllegalStateException("PERMISSION_DENIED: Missing or insufficient permissions"))
        )
        assertEquals(
            "Connection problem. Please try again.",
            UserFacingErrorMapper.messageFor(RuntimeException("Unable to resolve host firestore.googleapis.com"))
        )
        assertEquals(
            "Your session has expired. Please sign in again.",
            UserFacingErrorMapper.messageFor(RuntimeException("UNAUTHENTICATED: Firebase ID token has expired"))
        )
        assertEquals(
            "Your media could not be uploaded. Your post has not been published.",
            UserFacingErrorMapper.messageFor(RuntimeException("upload failed 500"), contextHint = "media upload")
        )
        assertEquals(
            "This service is temporarily unavailable.",
            UserFacingErrorMapper.messageFor(RuntimeException("503 service unavailable"))
        )
        assertEquals(
            "Your account deletion is being processed.",
            UserFacingErrorMapper.messageFor(RuntimeException("DELETION_PENDING"))
        )
    }

    @Test
    fun performanceMonitor_tracksListenersReadsWritesVideoStartupAndSlowOps() {
        PerformanceMonitor.markAppStart(1000L)
        PerformanceMonitor.markFirstFrameRendered(1450L)
        PerformanceMonitor.registerListener("admin_audit_logs")
        PerformanceMonitor.registerListener("admin_team")
        PerformanceMonitor.unregisterListener("admin_team")
        PerformanceMonitor.recordFirestoreRead(3)
        PerformanceMonitor.recordFirestoreWrite(2)
        PerformanceMonitor.recordVideoStartup(180L)
        PerformanceMonitor.recordVideoStartup(220L)
        PerformanceMonitor.recordDuration("heavy_query", 900L)

        val snap = PerformanceMonitor.snapshot()
        assertEquals(450L, snap.coldStartMs)
        assertEquals(1, snap.activeListenersCount)
        assertEquals(3L, snap.firestoreReadsCount)
        assertEquals(2L, snap.firestoreWritesCount)
        assertEquals(200L, snap.avgVideoStartupMs)
        assertEquals(1, snap.slowOperationsCount)
    }
}
