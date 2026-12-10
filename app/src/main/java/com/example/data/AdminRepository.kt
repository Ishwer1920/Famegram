package com.example.data

import com.example.core.OperationType
import com.example.core.PerformanceMonitor
import com.example.core.UserFacingErrorMapper
import com.example.core.handleFirestoreError
import com.example.engine.AdminSecurityEngine
import com.example.engine.AdminVerificationOutcome
import com.example.model.AdminAccessAttemptState
import com.example.model.AdminAnnouncementRecord
import com.example.model.AdminAuditLogEntry
import com.example.model.AdminPermission
import com.example.model.AdminRolePreset
import com.example.model.AdminSession
import com.example.model.AdminStatsTimeWindow
import com.example.model.AdminSystemStatistics
import com.example.model.AdminTeamMember
import com.example.model.AdminUserSummary
import com.example.model.AnnouncementAudienceTarget
import com.example.model.FcmDeviceTokenRecord
import com.example.model.FounderSecurityStatus
import com.example.model.GlobalAdminConfig
import com.example.model.NotificationDeliveryDiagnostic
import com.example.model.NotificationPriorityLevel
import com.example.model.RegisteredUserLookup
import com.example.model.TeamInviteOutcome
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.functions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await

/**
 * Firestore & Cloud Functions Zero-Trust Admin & Team RBAC Repository (FameGram 7.1).
 *
 * - Routes team RBAC mutations, dedicated admin login activation, session revocation,
 *   real backend system statistics, authoritative user suspension, and Emergency Founder
 *   Recovery through server-enforced Cloud Functions callables.
 * - Never fabricates email delivery success; reports honest backend `emailDeliveryStatus`.
 */
class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val functions: FirebaseFunctions = Firebase.functions
) {
    private fun globalConfigDoc() = db.collection("adminConfig").document("global")
    private fun securityConfigDoc() = db.collection("adminConfig").document("security")
    private fun sessionDoc(uid: String) = db.collection("adminSessions").document(uid)
    private fun attemptDoc(uid: String) = db.collection("adminAccessState").document(uid)
    private fun auditLogsCol() = db.collection("adminAuditLogs")
    private fun teamCol() = db.collection("adminTeam")
    private fun announcementsCol() = db.collection("adminAnnouncements")
    private fun diagnosticsCol() = db.collection("notificationDiagnostics")

    fun observeGlobalConfig(): Flow<GlobalAdminConfig> {
        if (auth.currentUser == null) return flowOf(GlobalAdminConfig())
        return globalConfigDoc().snapshots()
            .onStart { PerformanceMonitor.registerListener("adminConfig/global") }
            .onCompletion { PerformanceMonitor.unregisterListener("adminConfig/global") }
            .map { snap ->
                PerformanceMonitor.recordFirestoreRead()
                if (snap.exists()) {
                    snap.toObject(
                        GlobalAdminConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: GlobalAdminConfig()
                } else {
                    GlobalAdminConfig()
                }
            }
            .catch { emit(GlobalAdminConfig()) }
    }

    fun observeAdminSession(uid: String): Flow<AdminSession?> {
        if (auth.currentUser?.uid != uid || uid.isBlank()) return flowOf(null)
        return sessionDoc(uid).snapshots()
            .onStart { PerformanceMonitor.registerListener("adminSessions/$uid") }
            .onCompletion { PerformanceMonitor.unregisterListener("adminSessions/$uid") }
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(
                        AdminSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { emit(null) }
    }

    /**
     * Observes the current user's own `/adminTeam/{uid}` assignment (readable by the user
     * themselves per `firestore.rules`) so invited teammates see their invitation and
     * revoked teammates lose access immediately in real time.
     */
    fun observeOwnTeamAssignment(uid: String): Flow<AdminTeamMember?> {
        if (auth.currentUser?.uid != uid || uid.isBlank()) return flowOf(null)
        return teamCol().document(uid).snapshots()
            .onStart { PerformanceMonitor.registerListener("adminTeam/$uid") }
            .onCompletion { PerformanceMonitor.unregisterListener("adminTeam/$uid") }
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(
                        AdminTeamMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { emit(null) }
    }

    fun observeAuditLogs(limitCount: Long = 50L): Flow<List<AdminAuditLogEntry>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        return auditLogsCol()
            .orderBy("timestampEpochMs", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .onStart { PerformanceMonitor.registerListener("adminAuditLogs") }
            .onCompletion { PerformanceMonitor.unregisterListener("adminAuditLogs") }
            .map { snap ->
                PerformanceMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
                snap.toObjects(
                    AdminAuditLogEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { emit(emptyList()) }
    }

    fun observeTeamMembers(): Flow<List<AdminTeamMember>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        return teamCol()
            .orderBy("invitedAtEpochMs", Query.Direction.DESCENDING)
            .limit(60)
            .snapshots()
            .onStart { PerformanceMonitor.registerListener("adminTeam") }
            .onCompletion { PerformanceMonitor.unregisterListener("adminTeam") }
            .map { snap ->
                PerformanceMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
                snap.toObjects(
                    AdminTeamMember::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { emit(emptyList()) }
    }

    fun observeAnnouncements(limitCount: Long = 40L): Flow<List<AdminAnnouncementRecord>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        return announcementsCol()
            .orderBy("createdAtEpochMs", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .onStart { PerformanceMonitor.registerListener("adminAnnouncements") }
            .onCompletion { PerformanceMonitor.unregisterListener("adminAnnouncements") }
            .map { snap ->
                PerformanceMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
                snap.toObjects(
                    AdminAnnouncementRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { emit(emptyList()) }
    }

    fun observeNotificationDiagnostics(limitCount: Long = 50L): Flow<List<NotificationDeliveryDiagnostic>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        return diagnosticsCol()
            .orderBy("createdAtEpochMs", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .onStart { PerformanceMonitor.registerListener("notificationDiagnostics") }
            .onCompletion { PerformanceMonitor.unregisterListener("notificationDiagnostics") }
            .map { snap ->
                PerformanceMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
                snap.toObjects(
                    NotificationDeliveryDiagnostic::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { emit(emptyList()) }
    }

    suspend fun listActiveFcmTokensForUser(uid: String): Result<List<FcmDeviceTokenRecord>> {
        return try {
            val snap = db.collection("users").document(uid)
                .collection("fcmTokens")
                .limit(20)
                .get()
                .await()
            PerformanceMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
            val list = snap.documents.map { doc ->
                FcmDeviceTokenRecord(
                    id = doc.id,
                    userId = doc.getString("userId").orEmpty(),
                    token = doc.getString("token").orEmpty(),
                    platform = doc.getString("platform").orEmpty().ifBlank { "ANDROID" },
                    deviceModel = doc.getString("deviceModel").orEmpty(),
                    osVersion = doc.getString("osVersion").orEmpty(),
                    appVersion = doc.getString("appVersion").orEmpty(),
                    profileId = doc.getString("profileId").orEmpty(),
                    active = doc.getBoolean("active") ?: true,
                    lastRefreshedEpochMs = doc.getLong("lastRefreshedEpochMs") ?: 0L
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Phase 5.1: Authorized registered-user search by Gmail, display name, or username.
     * Enforced by `firestore.rules` (caller must hold `TEAM_INVITE`, `USERS_SEARCH`, or `CEO`).
     * Never exposes the entire user database; returns bounded, UID-verified matches for confirmation.
     */
    suspend fun searchRegisteredUsers(queryText: String, limitCount: Long = 20L): Result<List<RegisteredUserLookup>> {
        val clean = queryText.trim().lowercase().removePrefix("@")
        if (clean.length < 2) return Result.success(emptyList())
        PerformanceMonitor.beginTrace("admin_search_users")
        return try {
            val snap = db.collection("users").limit(80L).get().await()
            PerformanceMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
            val matches = snap.documents.mapNotNull { doc ->
                val email = (doc.getString("emailLower") ?: doc.getString("email")).orEmpty().trim().lowercase()
                val username = doc.getString("username").orEmpty()
                val displayName = doc.getString("displayName").orEmpty()
                val hits = email.contains(clean) ||
                    username.lowercase().contains(clean) ||
                    displayName.lowercase().contains(clean) ||
                    doc.id.lowercase() == clean
                if (!hits) return@mapNotNull null
                RegisteredUserLookup(
                    uid = doc.id,
                    email = email,
                    username = username,
                    displayName = displayName,
                    activeProfileId = doc.getString("activeProfileId").orEmpty().ifBlank { "primary" },
                    subscriptionTier = doc.getString("subscriptionTier").orEmpty().ifBlank { "FREE" },
                    suspended = doc.getBoolean("accountSuspended") ?: false
                )
            }
                .sortedWith(
                    compareByDescending<RegisteredUserLookup> { it.email == clean }
                        .thenByDescending { it.email.startsWith(clean) }
                        .thenByDescending { it.username.lowercase().startsWith(clean) }
                )
                .take(limitCount.toInt())
            PerformanceMonitor.endTrace("admin_search_users")
            Result.success(matches)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PerformanceMonitor.endTrace("admin_search_users")
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    /**
     * FameGram 7.1: Authoritative Cloud Function invite/update for team members.
     * - Enforces strict separation between `TEAM_INVITE` and `TEAM_EDIT_ROLES` server-side.
     * - Supports both registered users (with UID) and email-only dedicated admin invites (no creator profile required).
     * - Returns honest `emailDeliveryStatus` (`SENT`, `NOT_CONFIGURED`, `FAILED`) and one-time activation code.
     */
    suspend fun inviteOrUpdateTeamMember(
        targetUid: String,
        email: String,
        displayName: String,
        username: String = "",
        rolePreset: AdminRolePreset,
        customRoleName: String,
        permissions: List<String>,
        actorSession: AdminSession? = null,
        sendPasswordSetupEmail: Boolean = false,
        active: Boolean = true
    ): Result<TeamInviteOutcome> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        val cleanUid = targetUid.trim()
        val cleanEmail = AdminSecurityEngine.normalizeEmail(email)
        if (!cleanEmail.contains("@") || cleanEmail.length < 5) {
            return Result.failure(IllegalArgumentException("A valid Google email address is required."))
        }

        val actorIsFounder = AdminSecurityEngine.isAllowlistedAdminEmail(actor.email) || (actorSession?.isFounderCeo == true)
        if (rolePreset == AdminRolePreset.CEO && !actorIsFounder) {
            return Result.failure(SecurityException("Only the Founder CEO can assign CEO access."))
        }

        return try {
            runCatching { actor.getIdToken(true).await() }
            val payload = hashMapOf<String, Any>(
                "targetUid" to cleanUid,
                "email" to cleanEmail,
                "displayName" to displayName.trim().take(60),
                "username" to username.trim().take(40),
                "rolePreset" to rolePreset.id,
                "customRoleName" to customRoleName.trim().take(48),
                "permissions" to permissions.map { it.trim().uppercase() }.distinct().take(32),
                "sendPasswordSetupEmail" to sendPasswordSetupEmail,
                "active" to active
            )
            val callRes = functions.getHttpsCallable("inviteOrUpdateAdminTeamMember")
                .call(payload)
                .await()
            @Suppress("UNCHECKED_CAST")
            val data = callRes.getData() as? Map<String, Any?> ?: emptyMap()
            val status = data["status"]?.toString().orEmpty().ifBlank { "INVITED" }
            val deliveryStatus = data["emailDeliveryStatus"]?.toString().orEmpty().ifBlank { "NOT_CONFIGURED" }
            val deliveryNote = data["emailDeliveryNote"]?.toString().orEmpty()
            val activationCode = data["oneTimeActivationCode"]?.toString().orEmpty()
            val resolvedUid = data["uid"]?.toString().orEmpty().ifBlank { cleanUid }
            val resolvedEmail = data["email"]?.toString().orEmpty().ifBlank { cleanEmail }
            val roleLabel = customRoleName.trim().ifBlank { rolePreset.title }
            val summaryMsg = "Saved $resolvedEmail as $roleLabel ($status). Email: $deliveryStatus."
            Result.success(
                TeamInviteOutcome(
                    uid = resolvedUid,
                    email = resolvedEmail,
                    status = status,
                    emailDeliveryStatus = deliveryStatus,
                    emailDeliveryNote = deliveryNote,
                    oneTimeActivationCode = activationCode,
                    message = summaryMsg
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    /**
     * Dedicated Admin Login & Invitation Activation via server callable.
     * Allows authorized admins to open an active admin session via Google Sign-In
     * (and optional email-bound activation code) without requiring a public creator profile.
     */
    suspend fun activateDedicatedAdminLogin(activationCode: String = ""): Result<String> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Sign in with your Google admin account first."))
        return try {
            user.getIdToken(true).await()
            val res = functions.getHttpsCallable("activateAdminInvitation")
                .call(hashMapOf("activationCode" to activationCode.trim().uppercase()))
                .await()
            @Suppress("UNCHECKED_CAST")
            val data = res.getData() as? Map<String, Any?> ?: emptyMap()
            val msg = data["message"]?.toString().orEmpty().ifBlank { "Dedicated admin session activated." }
            Result.success(msg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    suspend fun revokeTeamMemberSessions(targetUid: String): Result<Unit> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        return try {
            runCatching { actor.getIdToken(true).await() }
            functions.getHttpsCallable("revokeAdminMemberSessions")
                .call(hashMapOf("targetUid" to targetUid.trim()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    /**
     * Lets an invited authenticated teammate accept their own UID-matched invitation.
     */
    suspend fun acceptOwnInvitation(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        return try {
            user.getIdToken(true).await()
            functions.getHttpsCallable("acceptAdminInvitation").call().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    suspend fun suspendTeamMember(memberId: String, email: String): Result<Unit> =
        mutateTeamMemberStatus(memberId = memberId, mode = "SUSPEND")

    suspend fun revokeTeamMember(memberId: String, email: String): Result<Unit> =
        mutateTeamMemberStatus(memberId = memberId, mode = "REVOKE")

    suspend fun reactivateTeamMember(memberId: String, email: String): Result<Unit> =
        mutateTeamMemberStatus(memberId = memberId, mode = "REACTIVATE")

    private suspend fun mutateTeamMemberStatus(memberId: String, mode: String): Result<Unit> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        return try {
            runCatching { actor.getIdToken(true).await() }
            functions.getHttpsCallable("revokeOrSuspendAdminMember")
                .call(hashMapOf("targetUid" to memberId.trim(), "mode" to mode))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    suspend fun publishAdminAnnouncement(
        title: String,
        body: String,
        category: String,
        priority: NotificationPriorityLevel,
        audienceTarget: AnnouncementAudienceTarget,
        targetValue: String,
        deepLinkDestination: String,
        expiresInHours: Long
    ): Result<String> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        val cleanTitle = title.trim().take(100)
        val cleanBody = body.trim().take(240)
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) {
            return Result.failure(IllegalArgumentException("Title and message are required."))
        }
        val nowMs = System.currentTimeMillis()
        val expiresAt = if (expiresInHours > 0L) nowMs + expiresInHours * 3_600_000L else 0L
        return try {
            val ref = announcementsCol().document()
            ref.set(
                mapOf(
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "message" to cleanBody,
                    "category" to category.uppercase().take(40),
                    "priority" to priority.name,
                    "audienceTarget" to audienceTarget.name,
                    "targetAudience" to audienceTarget.name,
                    "targetValue" to targetValue.trim().take(120),
                    "targetCommunityId" to if (audienceTarget == AnnouncementAudienceTarget.SELECTED_COMMUNITY) targetValue.trim().take(120) else "",
                    "targetUserId" to if (audienceTarget == AnnouncementAudienceTarget.SPECIFIC_USER) targetValue.trim().take(120) else "",
                    "deepLinkDestination" to deepLinkDestination.trim().ifBlank { "notifications" }.take(120),
                    "showInAppCenter" to true,
                    "sendPushNotification" to true,
                    "startAtEpochMs" to nowMs,
                    "expiresAtEpochMs" to expiresAt,
                    "createdByUid" to actor.uid,
                    "createdByEmail" to AdminSecurityEngine.normalizeEmail(actor.email),
                    "status" to "BACKEND_CREATED",
                    "deliveryStatus" to "BACKEND_CREATED",
                    "recipientCount" to 1L,
                    "fcmAcceptedCount" to 0L,
                    "fcmFailedCount" to 0L,
                    "lastErrorSummary" to "",
                    "createdAtEpochMs" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            PerformanceMonitor.recordFirestoreWrite()

            val directUid = if (audienceTarget == AnnouncementAudienceTarget.SPECIFIC_USER && targetValue.isNotBlank()) {
                targetValue.trim()
            } else {
                actor.uid
            }
            runCatching {
                db.collection("users").document(directUid)
                    .collection("notifications")
                    .document("ann_${ref.id}")
                    .set(
                        mapOf(
                            "userId" to directUid,
                            "eventId" to "ann_${ref.id}",
                            "type" to category.uppercase().take(40),
                            "priority" to priority.name,
                            "title" to cleanTitle,
                            "actorHandle" to "evokin_famegram",
                            "senderId" to actor.uid,
                            "message" to cleanBody,
                            "relatedPostId" to "",
                            "relatedConversationId" to "",
                            "relatedProfileId" to "",
                            "deepLinkDestination" to deepLinkDestination.trim().ifBlank { "notifications" }.take(120),
                            "deliveryStatus" to "BACKEND_CREATED",
                            "expiresAtEpochMs" to expiresAt,
                            "fcmErrorSummary" to "",
                            "groupedCount" to 1L,
                            "readFlag" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            appendAuditLog(
                action = "ADMIN_ANNOUNCEMENT_SENT",
                targetId = ref.id,
                summary = "[${priority.label}] \"$cleanTitle\" -> ${audienceTarget.label}"
            )
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "adminAnnouncements")
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    /**
     * Phase 4 Fix: Reliable, zero-trust admin session verification.
     * 1. Refreshes Firebase Auth ID token (`getIdToken(true)`) so token email/claims are fresh.
     * 2. Normalizes email (`trim().lowercase()`).
     * 3. Checks Founder CEO OR backend `/adminTeam/{uid}` assignment (including accepting `INVITED` invitations).
     * 4. Fetches server-managed verifier digest from `/adminConfig/security` when available.
     * 5. Evaluates passcode with constant-time digest comparison & rate limiting.
     * 6. Writes server-validated `/adminSessions/{uid}` with resolved role & granular permissions.
     */
    suspend fun verifyAndStartAdminSession(rawCredential: String): Result<AdminVerificationOutcome> {
        val user = auth.currentUser
            ?: return Result.success(
                AdminVerificationOutcome.Denied(
                    message = "Your session has expired. Please sign in again.",
                    remainingAttempts = 0
                )
            )
        PerformanceMonitor.beginTrace("admin_verify_session")

        // Step 1: Force-refresh Firebase Auth token so `request.auth.token.email` & custom claims are fresh
        val tokenRefreshResult = runCatching { user.getIdToken(true).await() }
        if (tokenRefreshResult.isFailure) {
            PerformanceMonitor.endTrace("admin_verify_session")
            return Result.success(
                AdminVerificationOutcome.Denied(
                    message = UserFacingErrorMapper.messageFor(tokenRefreshResult.exceptionOrNull(), "auth"),
                    remainingAttempts = 0
                )
            )
        }

        val uid = user.uid
        val tokenEmail = (tokenRefreshResult.getOrNull()?.claims?.get("email") as? String).orEmpty()
        val email = AdminSecurityEngine.normalizeEmail(tokenEmail.ifBlank { user.email })
        val nowMs = System.currentTimeMillis()

        return try {
            val attemptSnap = runCatching { attemptDoc(uid).get().await() }.getOrNull()
            val prevAttempt = attemptSnap?.takeIf { it.exists() }
                ?.toObject(AdminAccessAttemptState::class.java)
                ?: AdminAccessAttemptState(id = uid, uid = uid)

            // Step 2: Check backend `/adminTeam/{uid}` assignment (always readable by own UID per rules)
            val ownTeamSnap = runCatching { teamCol().document(uid).get().await() }.getOrNull()
            val teamMember = ownTeamSnap?.takeIf { it.exists() }
                ?.toObject(AdminTeamMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val isFounder = AdminSecurityEngine.isAllowlistedAdminEmail(email)
            val isEligibleTeam = AdminSecurityEngine.isTeamMemberEligible(teamMember, uid, email)

            // Step 3: If invited teammate is verifying for the first time, accept invitation before reading `/adminConfig/security`
            if (!isFounder && isEligibleTeam && teamMember?.status.equals("INVITED", ignoreCase = true)) {
                runCatching {
                    teamCol().document(uid).update(
                        mapOf(
                            "status" to "ACTIVE",
                            "active" to true,
                            "acceptedAtEpochMs" to nowMs,
                            "lastLoginEpochMs" to nowMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Step 4: Fetch server-managed salted hash if present (readable by Founder CEO & active team members)
            var salt = AdminSecurityEngine.DEFAULT_DIGEST_SALT
            var expectedDigest = AdminSecurityEngine.FALLBACK_VERIFIER_DIGEST
            if (isFounder || isEligibleTeam) {
                val secSnap = runCatching { securityConfigDoc().get().await() }.getOrNull()
                if (secSnap != null && secSnap.exists()) {
                    val remoteSalt = secSnap.getString("salt").orEmpty()
                    val remoteDigest = (secSnap.getString("passcodeHash") ?: secSnap.getString("verifierDigest")).orEmpty()
                    if (remoteSalt.isNotBlank() && remoteDigest.length == 64) {
                        salt = remoteSalt
                        expectedDigest = remoteDigest
                    }
                }
            }

            val outcome = AdminSecurityEngine.evaluateAttempt(
                email = email,
                rawPasscode = rawCredential,
                attemptState = prevAttempt,
                expectedDigest = expectedDigest,
                salt = salt,
                nowMs = nowMs,
                uid = uid,
                teamMember = teamMember
            )

            when (outcome) {
                is AdminVerificationOutcome.Approved -> {
                    runCatching {
                        attemptDoc(uid).set(
                            mapOf(
                                "uid" to uid,
                                "failedAttempts" to 0L,
                                "lockedUntilEpochMs" to 0L,
                                "lastAttemptEpochMs" to nowMs,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    if (!isFounder && teamMember != null) {
                        runCatching {
                            teamCol().document(uid).update(
                                mapOf(
                                    "lastLoginEpochMs" to nowMs,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                    sessionDoc(uid).set(
                        mapOf(
                            "uid" to uid,
                            "adminEmail" to email,
                            "role" to outcome.resolvedRole,
                            "permissions" to outcome.resolvedPermissions.toList(),
                            "isFounderCeo" to outcome.isFounderCeo,
                            "active" to true,
                            "issuedAtEpochMs" to nowMs,
                            "expiresAtEpochMs" to outcome.sessionExpiresAtEpochMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    PerformanceMonitor.recordFirestoreWrite()
                    appendAuditLog(
                        action = "ADMIN_LOGIN",
                        targetId = uid,
                        summary = "Verified ${outcome.resolvedRole} admin session opened (30m TTL)."
                    )
                    PerformanceMonitor.endTrace("admin_verify_session")
                    Result.success(outcome)
                }

                is AdminVerificationOutcome.Denied,
                is AdminVerificationOutcome.RateLimited -> {
                    val nextState = AdminSecurityEngine.nextAttemptStateAfterFailure(uid, prevAttempt, nowMs)
                    runCatching {
                        attemptDoc(uid).set(
                            mapOf(
                                "uid" to uid,
                                "failedAttempts" to nextState.failedAttempts,
                                "lockedUntilEpochMs" to nextState.lockedUntilEpochMs,
                                "lastAttemptEpochMs" to nowMs,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    PerformanceMonitor.endTrace("admin_verify_session")
                    Result.success(outcome)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PerformanceMonitor.endTrace("admin_verify_session")
            handleFirestoreError(e, OperationType.WRITE, "adminSessions/$uid")
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    suspend fun endAdminSession(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            sessionDoc(uid).set(
                mapOf(
                    "uid" to uid,
                    "adminEmail" to AdminSecurityEngine.normalizeEmail(auth.currentUser?.email),
                    "role" to "ADMIN",
                    "permissions" to emptyList<String>(),
                    "isFounderCeo" to false,
                    "active" to false,
                    "issuedAtEpochMs" to 0L,
                    "expiresAtEpochMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                action = "ADMIN_LOGOUT",
                targetId = uid,
                summary = "Administrator manually locked elevated session."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveGlobalConfig(
        config: GlobalAdminConfig,
        auditAction: String,
        auditSummary: String
    ): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        val nowMs = System.currentTimeMillis()
        return try {
            val payload = mapOf(
                "featureStates" to config.featureStates,
                "featureMessages" to config.featureMessages,
                "featureRollouts" to config.featureRollouts,
                "featureOrder" to config.featureOrder,
                "settingsSectionOrder" to config.settingsSectionOrder,
                "defaultLiveViewerCap" to config.defaultLiveViewerCap.coerceIn(1_000L, 100_000_000L),
                "liveGrowthScaleFactor" to config.liveGrowthScaleFactor.coerceIn(0.25, 3.0),
                "defaultDarkTheme" to config.defaultDarkTheme,
                "maintenanceAnnouncement" to config.maintenanceAnnouncement.trim().take(240),
                "promoSmallCoins" to config.promoSmallCoins.coerceIn(50L, 10_000L),
                "promoMediumCoins" to config.promoMediumCoins.coerceIn(50L, 10_000L),
                "promoLargeCoins" to config.promoLargeCoins.coerceIn(50L, 10_000L),
                "dailyLoginRewardCoins" to config.dailyLoginRewardCoins.coerceIn(5L, 2_000L),
                "firstPostRewardCoins" to config.firstPostRewardCoins.coerceIn(10L, 2_000L),
                "profileCompletionRewardCoins" to config.profileCompletionRewardCoins.coerceIn(10L, 2_000L),
                "notificationsEnabledGlobally" to config.notificationsEnabledGlobally,
                "navigationTabOrder" to config.navigationTabOrder.take(10),
                "hiddenUiSections" to config.hiddenUiSections.take(20),
                "updatedByEmail" to AdminSecurityEngine.normalizeEmail(user.email),
                "updatedAtEpochMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            globalConfigDoc().set(payload).await()
            PerformanceMonitor.recordFirestoreWrite()
            appendAuditLog(
                action = auditAction,
                targetId = "adminConfig/global",
                summary = auditSummary
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "adminConfig/global")
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    suspend fun listUsersForAdmin(limitCount: Long = 50L): Result<List<AdminUserSummary>> {
        PerformanceMonitor.beginTrace("admin_list_users")
        return try {
            val snap = db.collection("users").limit(limitCount).get().await()
            PerformanceMonitor.recordFirestoreRead(snap.size().coerceAtLeast(1))
            val users = snap.documents.map { doc ->
                val reported = (doc.get("reportedContentIds") as? List<*>)?.size ?: 0
                AdminUserSummary(
                    uid = doc.id,
                    email = (doc.getString("emailLower") ?: doc.getString("email")).orEmpty(),
                    username = doc.getString("username").orEmpty(),
                    displayName = doc.getString("displayName").orEmpty(),
                    subscriptionTier = doc.getString("subscriptionTier").orEmpty().ifBlank { "FREE" },
                    isPremium = doc.getBoolean("isPremium") ?: false,
                    sandboxUnlimited = doc.getBoolean("sandboxUnlimited") ?: false,
                    followerCount = doc.getLong("followerCount") ?: 0L,
                    reportedCount = reported,
                    suspended = doc.getBoolean("accountSuspended") ?: false,
                    suspensionReason = doc.getString("suspensionReason").orEmpty(),
                    suspensionExpiresAtEpochMs = doc.getLong("suspensionExpiresAtEpochMs") ?: 0L,
                    activeProfileId = doc.getString("activeProfileId").orEmpty().ifBlank { "primary" },
                    accountDeletionStatus = doc.getString("accountDeletionStatus").orEmpty()
                )
            }
            PerformanceMonitor.endTrace("admin_list_users")
            Result.success(users)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PerformanceMonitor.endTrace("admin_list_users")
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    /**
     * Authoritative Backend System Statistics (Firestore `.count()` aggregations, never capped at 50).
     */
    suspend fun fetchSystemStatistics(window: AdminStatsTimeWindow): Result<AdminSystemStatistics> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        return try {
            runCatching { actor.getIdToken(true).await() }
            val res = functions.getHttpsCallable("getAdminSystemStatistics")
                .call(hashMapOf("window" to window.id))
                .await()
            @Suppress("UNCHECKED_CAST")
            val data = res.getData() as? Map<String, Any?> ?: emptyMap()
            fun num(key: String): Long = (data[key] as? Number)?.toLong() ?: 0L
            Result.success(
                AdminSystemStatistics(
                    window = window,
                    lastSyncedAtEpochMs = num("lastSyncedAtEpochMs").takeIf { it > 0L } ?: System.currentTimeMillis(),
                    totalRegisteredUsers = num("totalRegisteredUsers"),
                    activeUsersInWindow = num("activeUsersInWindow"),
                    newRegistrationsInWindow = num("newRegistrationsInWindow"),
                    totalCreatorProfiles = num("totalCreatorProfiles"),
                    suspendedUsersCount = num("suspendedUsersCount"),
                    pendingDeletionsCount = num("pendingDeletionsCount"),
                    freeUsersCount = num("freeUsersCount"),
                    basicSubscribersCount = num("basicSubscribersCount"),
                    proSubscribersCount = num("proSubscribersCount"),
                    maxSubscribersCount = num("maxSubscribersCount"),
                    activeSandboxCount = num("activeSandboxCount"),
                    activeRedeemCodesCount = num("activeRedeemCodesCount"),
                    activeAdminTeamCount = num("activeAdminTeamCount"),
                    pendingInvitationsCount = num("pendingInvitationsCount"),
                    suspendedAdminTeamCount = num("suspendedAdminTeamCount"),
                    totalCommunitiesCount = num("totalCommunitiesCount"),
                    openModerationReportsCount = num("openModerationReportsCount"),
                    auditEventsInWindowCount = num("auditEventsInWindowCount"),
                    notificationFailuresInWindowCount = num("notificationFailuresInWindowCount"),
                    sourceLabel = data["sourceLabel"]?.toString().orEmpty().ifBlank { "Firestore Server Aggregation" }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    /**
     * Authoritative User Suspension & Restoration via Cloud Function:
     * Updates Firebase Auth `disabled`, revokes refresh tokens, sets custom claims,
     * writes Firestore `users/{uid}` and `enforcementBans/{emailHash}`, and logs immutable audit entry.
     */
    suspend fun setUserSuspended(
        targetUid: String,
        suspended: Boolean,
        reason: String,
        durationHours: Long = 0L
    ): Result<String> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        return try {
            runCatching { actor.getIdToken(true).await() }
            val res = functions.getHttpsCallable("adminSetUserSuspension")
                .call(
                    hashMapOf(
                        "targetUid" to targetUid.trim(),
                        "action" to if (suspended) "SUSPEND" else "RESTORE",
                        "suspended" to suspended,
                        "reason" to reason.trim().take(240),
                        "durationHours" to durationHours.coerceAtLeast(0L)
                    )
                )
                .await()
            @Suppress("UNCHECKED_CAST")
            val data = res.getData() as? Map<String, Any?> ?: emptyMap()
            val msg = data["message"]?.toString().orEmpty().ifBlank {
                if (suspended) "User suspended and sessions revoked." else "User account restored."
            }
            Result.success(msg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    // --- EMERGENCY FOUNDER RECOVERY SYSTEM (FAMEGRAM 7.1) ---

    suspend fun getFounderSecurityStatus(): Result<FounderSecurityStatus> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        return try {
            runCatching { actor.getIdToken(true).await() }
            val res = functions.getHttpsCallable("getFounderSecurityStatus").call().await()
            @Suppress("UNCHECKED_CAST")
            val data = res.getData() as? Map<String, Any?> ?: emptyMap()
            fun num(key: String): Long = (data[key] as? Number)?.toLong() ?: 0L
            Result.success(
                FounderSecurityStatus(
                    configured = data["configured"] as? Boolean ?: false,
                    primaryFounderUid = data["primaryFounderUid"]?.toString().orEmpty(),
                    primaryFounderEmail = data["primaryFounderEmail"]?.toString().orEmpty(),
                    backupOwnerUid = data["backupOwnerUid"]?.toString().orEmpty(),
                    backupOwnerEmail = data["backupOwnerEmail"]?.toString().orEmpty(),
                    activeRecoveryCodesCount = num("activeRecoveryCodesCount").toInt(),
                    usedRecoveryCodesCount = num("usedRecoveryCodesCount").toInt(),
                    revokedRecoveryCodesCount = num("revokedRecoveryCodesCount").toInt(),
                    lastCodeGeneratedAtEpochMs = num("lastCodeGeneratedAtEpochMs"),
                    lastRecoveryUsedAtEpochMs = num("lastRecoveryUsedAtEpochMs"),
                    isLockedOut = data["isLockedOut"] as? Boolean ?: false,
                    lockedUntilEpochMs = num("lockedUntilEpochMs")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    suspend fun configureFounderBackupOwner(
        backupOwnerEmail: String,
        clearBackup: Boolean = false
    ): Result<String> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        return try {
            runCatching { actor.getIdToken(true).await() }
            val res = functions.getHttpsCallable("configureFounderBackupOwner")
                .call(
                    hashMapOf(
                        "backupOwnerEmail" to AdminSecurityEngine.normalizeEmail(backupOwnerEmail),
                        "clearBackup" to clearBackup
                    )
                )
                .await()
            @Suppress("UNCHECKED_CAST")
            val data = res.getData() as? Map<String, Any?> ?: emptyMap()
            Result.success(data["message"]?.toString().orEmpty().ifBlank { "Backup owner updated." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    suspend fun generateFounderRecoveryCodes(): Result<Pair<List<String>, String>> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        return try {
            runCatching { actor.getIdToken(true).await() }
            val res = functions.getHttpsCallable("generateFounderRecoveryCodes").call().await()
            @Suppress("UNCHECKED_CAST")
            val data = res.getData() as? Map<String, Any?> ?: emptyMap()
            val codes = (data["codes"] as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
            val warning = data["warning"]?.toString().orEmpty()
                .ifBlank { "Save these one-time codes offline now. They will never be shown again." }
            Result.success(codes to warning)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    suspend fun revokeFounderRecoveryCodes(): Result<String> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        return try {
            runCatching { actor.getIdToken(true).await() }
            val res = functions.getHttpsCallable("revokeFounderRecoveryCodes").call().await()
            @Suppress("UNCHECKED_CAST")
            val data = res.getData() as? Map<String, Any?> ?: emptyMap()
            Result.success(data["message"]?.toString().orEmpty().ifBlank { "Active recovery codes revoked." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    suspend fun executeFounderRecovery(recoveryCode: String): Result<String> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Sign in with Google first to execute emergency Founder recovery."))
        return try {
            actor.getIdToken(true).await()
            val res = functions.getHttpsCallable("executeFounderRecovery")
                .call(hashMapOf("recoveryCode" to recoveryCode.trim().uppercase()))
                .await()
            @Suppress("UNCHECKED_CAST")
            val data = res.getData() as? Map<String, Any?> ?: emptyMap()
            Result.success(data["message"]?.toString().orEmpty().ifBlank { "Founder access restored." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    suspend fun revokeAllAdminSessions(): Result<String> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Your session has expired. Please sign in again."))
        return try {
            runCatching { actor.getIdToken(true).await() }
            val res = functions.getHttpsCallable("revokeAllAdminSessions").call().await()
            @Suppress("UNCHECKED_CAST")
            val data = res.getData() as? Map<String, Any?> ?: emptyMap()
            Result.success(data["message"]?.toString().orEmpty().ifBlank { "Other admin sessions revoked." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    suspend fun applyAuditedSubscriptionOverride(
        targetUid: String,
        tier: String,
        grantSandbox: Boolean,
        reason: String
    ): Result<Unit> {
        val cleanTier = tier.uppercase().takeIf { it in listOf("FREE", "BASIC", "PRO", "MAX") } ?: "FREE"
        val isPaid = cleanTier != "FREE"
        val expiresMs = if (isPaid) System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L else 0L
        return try {
            db.collection("users").document(targetUid).update(
                mapOf(
                    "subscriptionTier" to cleanTier,
                    "isPremium" to isPaid,
                    "premiumPurchaseState" to if (isPaid) "VERIFIED" else "NONE",
                    "premiumSubscriptionStatus" to if (isPaid) "ACTIVE" else "NONE",
                    "premiumSource" to if (isPaid) "ADMIN_OVERRIDE" else "NONE",
                    "premiumExpiresAtEpochMs" to expiresMs,
                    "sandboxUnlimited" to grantSandbox,
                    "sandboxPurchaseState" to if (grantSandbox) "VERIFIED" else "NONE",
                    "sandboxSubscriptionStatus" to if (grantSandbox) "ACTIVE" else "NONE",
                    "sandboxSource" to if (grantSandbox) "ADMIN_OVERRIDE" else "NONE",
                    "sandboxExpiresAtEpochMs" to if (grantSandbox) expiresMs else 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            PerformanceMonitor.recordFirestoreWrite()
            appendAuditLog(
                action = "SUBSCRIPTION_OVERRIDE",
                targetId = targetUid,
                summary = "Set tier=$cleanTier, sandbox=$grantSandbox (${reason.ifBlank { "Admin support override" }})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(IllegalStateException(UserFacingErrorMapper.messageFor(e, "admin")))
        }
    }

    suspend fun appendAuditLog(
        action: String,
        targetId: String,
        summary: String
    ) {
        val user = auth.currentUser ?: return
        runCatching {
            auditLogsCol().add(
                mapOf(
                    "adminUid" to user.uid,
                    "adminEmail" to AdminSecurityEngine.normalizeEmail(user.email),
                    "action" to action.take(60),
                    "targetId" to targetId.take(120),
                    "summary" to summary.take(300),
                    "timestampEpochMs" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }
}
