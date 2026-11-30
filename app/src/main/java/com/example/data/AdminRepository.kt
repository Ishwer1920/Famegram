package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.engine.AdminSecurityEngine
import com.example.engine.AdminVerificationOutcome
import com.example.model.AdminAccessAttemptState
import com.example.model.AdminAnnouncementRecord
import com.example.model.AdminAuditLogEntry
import com.example.model.AdminRolePreset
import com.example.model.AdminSession
import com.example.model.AdminTeamMember
import com.example.model.AdminUserSummary
import com.example.model.AnnouncementAudienceTarget
import com.example.model.FcmDeviceTokenRecord
import com.example.model.GlobalAdminConfig
import com.example.model.NotificationDeliveryDiagnostic
import com.example.model.NotificationPriorityLevel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Firestore-backed Zero-Trust Admin & Team RBAC Repository.
 *
 * All privileged writes (`/adminConfig/global`, `/adminSessions/{uid}`, `/adminAuditLogs/{id}`,
 * `/adminTeam/{id}`, `/adminAnnouncements/{id}`, user moderation/overrides) are strictly gated by
 * `firestore.rules` allowing ONLY the verified allowlisted CEO (`ishwer1920@gmail.com`) and
 * backend-verified team roles.
 */
class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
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
            .map { snap ->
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
        if (auth.currentUser?.uid != uid) return flowOf(null)
        return sessionDoc(uid).snapshots()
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

    fun observeAuditLogs(limitCount: Long = 50L): Flow<List<AdminAuditLogEntry>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        return auditLogsCol()
            .orderBy("timestampEpochMs", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap ->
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
            .map { snap ->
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
            .map { snap ->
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
            .map { snap ->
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

    suspend fun inviteOrUpdateTeamMember(
        email: String,
        displayName: String,
        rolePreset: AdminRolePreset,
        customRoleName: String,
        permissions: List<String>,
        active: Boolean = true
    ): Result<Unit> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Admin must be signed in."))
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || cleanEmail.length < 5) {
            return Result.failure(IllegalArgumentException("Enter a valid Google email address."))
        }
        val docId = "tm_${cleanEmail.replace(Regex("[^a-z0-9]"), "_").take(50)}"
        val nowMs = System.currentTimeMillis()
        val resolvedTitle = customRoleName.trim().take(40).ifBlank { rolePreset.title }
        return try {
            teamCol().document(docId).set(
                mapOf(
                    "email" to cleanEmail,
                    "displayName" to displayName.trim().take(60).ifBlank { cleanEmail.substringBefore("@") },
                    // Preserves firestore.rules requirements (rolePreset + active) AND AdminTeamMember fields
                    "rolePreset" to rolePreset.name,
                    "customRoleName" to customRoleName.trim().take(40),
                    "active" to active,
                    "roleId" to rolePreset.id,
                    "roleTitle" to resolvedTitle,
                    "customRole" to customRoleName.isNotBlank(),
                    "status" to if (active) "ACTIVE" else "REVOKED",
                    "permissions" to permissions.distinct().take(20),
                    "invitedByEmail" to actor.email.orEmpty().lowercase(),
                    "invitedAtEpochMs" to nowMs,
                    "revokedAtEpochMs" to if (active) 0L else nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                action = "TEAM_MEMBER_UPSERT",
                targetId = cleanEmail,
                summary = "Assigned $resolvedTitle (${permissions.size} perms, status=${if (active) "ACTIVE" else "REVOKED"})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "adminTeam/$docId")
            Result.failure(e)
        }
    }

    suspend fun revokeTeamMember(memberId: String, email: String): Result<Unit> {
        val nowMs = System.currentTimeMillis()
        return try {
            teamCol().document(memberId).update(
                mapOf(
                    "active" to false,
                    "status" to "REVOKED",
                    "revokedAtEpochMs" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                action = "TEAM_MEMBER_REVOKE",
                targetId = email.ifBlank { memberId },
                summary = "Revoked team access for $email"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "adminTeam/$memberId")
            Result.failure(e)
        }
    }

    suspend fun reactivateTeamMember(memberId: String, email: String): Result<Unit> {
        return try {
            teamCol().document(memberId).update(
                mapOf(
                    "active" to true,
                    "status" to "ACTIVE",
                    "revokedAtEpochMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                action = "TEAM_MEMBER_REACTIVATE",
                targetId = email.ifBlank { memberId },
                summary = "Restored active team access for $email"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "adminTeam/$memberId")
            Result.failure(e)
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
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Admin must be signed in."))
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
                    // Writes both firestore.rules fields (body, audienceTarget, status) AND AdminAnnouncementRecord fields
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
                    "createdByEmail" to actor.email.orEmpty().lowercase(),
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

            // Also deliver immediately into target user's own notifications collection when targeting SPECIFIC_USER
            // or self-previewing so in-app activity feed & Home banner reflect it right away alongside Cloud Functions FCM fan-out.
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
            Result.failure(e)
        }
    }

    suspend fun verifyAndStartAdminSession(rawCredential: String): Result<AdminVerificationOutcome> {
        val user = auth.currentUser
            ?: return Result.success(
                AdminVerificationOutcome.Denied(
                    message = "Sign in with an authorized Google administrator account first.",
                    remainingAttempts = 0
                )
            )
        val uid = user.uid
        val email = user.email.orEmpty()
        val nowMs = System.currentTimeMillis()

        return try {
            val attemptSnap = runCatching { attemptDoc(uid).get().await() }.getOrNull()
            val prevAttempt = attemptSnap?.takeIf { it.exists() }
                ?.toObject(AdminAccessAttemptState::class.java)
                ?: AdminAccessAttemptState(id = uid, uid = uid)

            // Fetch server-managed salted hash if present (readable ONLY by allowlisted admin per rules)
            var salt = AdminSecurityEngine.DEFAULT_DIGEST_SALT
            var expectedDigest = AdminSecurityEngine.FALLBACK_VERIFIER_DIGEST
            if (AdminSecurityEngine.isAllowlistedAdminEmail(email)) {
                val secSnap = runCatching { securityConfigDoc().get().await() }.getOrNull()
                if (secSnap != null && secSnap.exists()) {
                    val remoteSalt = secSnap.getString("salt").orEmpty()
                    val remoteDigest = secSnap.getString("passcodeHash").orEmpty()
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
                nowMs = nowMs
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
                    sessionDoc(uid).set(
                        mapOf(
                            "uid" to uid,
                            "adminEmail" to email.trim().lowercase(),
                            "role" to "CEO",
                            "active" to true,
                            "issuedAtEpochMs" to nowMs,
                            "expiresAtEpochMs" to outcome.sessionExpiresAtEpochMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    appendAuditLog(
                        action = "ADMIN_LOGIN",
                        targetId = uid,
                        summary = "Verified CEO administrator session opened (30m TTL)."
                    )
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
                    Result.success(outcome)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "adminSessions/$uid")
            Result.failure(e)
        }
    }

    suspend fun endAdminSession(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            sessionDoc(uid).set(
                mapOf(
                    "uid" to uid,
                    "adminEmail" to auth.currentUser?.email.orEmpty().lowercase(),
                    "role" to "CEO",
                    "active" to false,
                    "issuedAtEpochMs" to 0L,
                    "expiresAtEpochMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                action = "ADMIN_LOGOUT",
                targetId = uid,
                summary = "Administrator manually ended elevated session."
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
            ?: return Result.failure(IllegalStateException("Admin must be signed in."))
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
                "updatedByEmail" to user.email.orEmpty().lowercase(),
                "updatedAtEpochMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            globalConfigDoc().set(payload).await()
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
            Result.failure(e)
        }
    }

    suspend fun listUsersForAdmin(limitCount: Long = 50L): Result<List<AdminUserSummary>> {
        return try {
            val snap = db.collection("users").limit(limitCount).get().await()
            val users = snap.documents.map { doc ->
                val reported = (doc.get("reportedContentIds") as? List<*>)?.size ?: 0
                AdminUserSummary(
                    uid = doc.id,
                    username = doc.getString("username").orEmpty(),
                    displayName = doc.getString("displayName").orEmpty(),
                    subscriptionTier = doc.getString("subscriptionTier").orEmpty().ifBlank { "FREE" },
                    isPremium = doc.getBoolean("isPremium") ?: false,
                    sandboxUnlimited = doc.getBoolean("sandboxUnlimited") ?: false,
                    followerCount = doc.getLong("followerCount") ?: 0L,
                    reportedCount = reported,
                    suspended = doc.getBoolean("accountSuspended") ?: false,
                    suspensionReason = doc.getString("suspensionReason").orEmpty(),
                    activeProfileId = doc.getString("activeProfileId").orEmpty().ifBlank { "primary" }
                )
            }
            Result.success(users)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(e)
        }
    }

    suspend fun setUserSuspended(
        targetUid: String,
        suspended: Boolean,
        reason: String
    ): Result<Unit> {
        return try {
            db.collection("users").document(targetUid).update(
                mapOf(
                    "accountSuspended" to suspended,
                    "suspensionReason" to if (suspended) reason.trim().take(200) else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                action = if (suspended) "USER_SUSPEND" else "USER_RESTORE",
                targetId = targetUid,
                summary = if (suspended) "Suspended user ($reason)" else "Restored suspended user account."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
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
            Result.failure(e)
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
                    "adminEmail" to user.email.orEmpty().lowercase(),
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
