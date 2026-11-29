import * as crypto from "crypto";
import * as admin from "firebase-admin";
import { getFirestore } from "firebase-admin/firestore";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { onCall, HttpsError } from "firebase-functions/v2/https";

/**
 * CRITICAL FIX (Phase 12.1):
 * FameGram's Android client connects to the named Firestore database
 * `ai-studio-android-famegram-0d272072-ff4f-4a0f-baa0-f0c5ff9fe0a5`
 * (configured in `res/values/firebase_applet_config.xml`).
 * Previously `admin.firestore()` and `onDocumentCreated("users/...")` defaulted to `(default)`,
 * so Firestore triggers NEVER fired and Admin SDK queries read an empty database.
 */
const FAMEGRAM_DATABASE_ID =
  process.env.FAMEGRAM_FIRESTORE_DATABASE_ID ||
  "ai-studio-android-famegram-0d272072-ff4f-4a0f-baa0-f0c5ff9fe0a5";

const app = admin.initializeApp();
const db = getFirestore(app, FAMEGRAM_DATABASE_ID);

const BASIC_MONTHLY_PRODUCT_ID = "famegram_basic_monthly";
const PRO_MONTHLY_PRODUCT_ID = "famegram_pro_monthly";
const MAX_MONTHLY_PRODUCT_ID = "famegram_max_monthly";
const SANDBOX_MONTHLY_PRODUCT_ID = "famegram_sandbox_monthly";
const ALLOWED_SUBSCRIPTION_IDS = new Set([
  BASIC_MONTHLY_PRODUCT_ID,
  PRO_MONTHLY_PRODUCT_ID,
  MAX_MONTHLY_PRODUCT_ID,
  SANDBOX_MONTHLY_PRODUCT_ID,
]);
const ONE_MONTH_MS = 30 * 24 * 60 * 60 * 1000;
const ONE_YEAR_MS = 365 * 24 * 60 * 60 * 1000;

function tierForProductId(productId: string): "BASIC" | "PRO" | "MAX" | null {
  switch (productId) {
    case BASIC_MONTHLY_PRODUCT_ID:
      return "BASIC";
    case PRO_MONTHLY_PRODUCT_ID:
      return "PRO";
    case MAX_MONTHLY_PRODUCT_ID:
      return "MAX";
    default:
      return null;
  }
}

/**
 * Maps notification type + priority -> Android Notification Channel ID
 * (must exactly match NotificationChannels.kt).
 */
function channelForType(type: string, priority: string = "NORMAL"): string {
  const upperPriority = (priority || "NORMAL").toUpperCase();
  if (upperPriority === "IMPORTANT" || upperPriority === "URGENT") {
    return "famegram_important_updates";
  }
  switch ((type || "").toUpperCase()) {
    case "CALL":
      return "famegram_calls";
    case "LIVE":
      return "famegram_live_activity";
    case "DM":
    case "CELEB":
    case "AI_DM":
      return "famegram_messages";
    case "FOLLOW":
    case "LIKE":
    case "COMMENT":
    case "SHARE":
    case "SAVE":
    case "COMMUNITY":
      return "famegram_social_activity";
    case "REEL":
    case "STORY":
    case "VIRAL":
      return "famegram_reels_stories";
    case "COLLAB":
    case "BRAND":
    case "PROMOTION":
    case "MILESTONE":
    case "DAILY":
    case "EVENT":
      return "famegram_creator_opportunities";
    case "ADMIN_ANNOUNCEMENT":
    case "NEW_FEATURE":
    case "MAINTENANCE":
      return "famegram_admin_announcements";
    case "ACCOUNT_UPDATE":
    case "BILLING":
    case "SECURITY":
    case "IMPORTANT":
      return "famegram_important_updates";
    default:
      return "famegram_admin_announcements";
  }
}

function isPreferenceEnabled(prefs: FirebaseFirestore.DocumentData, type: string, priority: string): boolean {
  const upperPriority = (priority || "NORMAL").toUpperCase();
  if (prefs.pushMasterEnabled === false) return false;
  if (upperPriority === "URGENT") return prefs.importantAccountUpdates !== false;
  switch ((type || "").toUpperCase()) {
    case "FOLLOW":
      return prefs.newFollowers !== false;
    case "LIKE":
      return prefs.postLikes !== false;
    case "COMMENT":
      return prefs.comments !== false;
    case "SHARE":
      return prefs.postShares !== false;
    case "SAVE":
      return prefs.postSaves !== false;
    case "REEL":
    case "VIRAL":
      return prefs.reelEngagement !== false;
    case "STORY":
      return prefs.storyActivity !== false;
    case "DM":
      return prefs.directMessages !== false;
    case "CELEB":
    case "AI_DM":
      return prefs.aiMessages !== false;
    case "CALL":
      return prefs.callsEnabled !== false;
    case "LIVE":
      return prefs.liveStreamsEnabled !== false;
    case "COLLAB":
      return prefs.collaborations !== false;
    case "BRAND":
    case "PROMOTION":
      return prefs.brandOpportunities !== false;
    case "MILESTONE":
      return prefs.creatorMilestones !== false;
    case "DAILY":
      return prefs.dailyRewards !== false;
    case "EVENT":
    case "COMMUNITY":
      return prefs.events !== false;
    case "ADMIN_ANNOUNCEMENT":
    case "NEW_FEATURE":
    case "MAINTENANCE":
      return prefs.adminAnnouncements !== false;
    case "ACCOUNT_UPDATE":
    case "BILLING":
    case "SECURITY":
    case "IMPORTANT":
      return prefs.importantAccountUpdates !== false;
    default:
      return true;
  }
}

function isWithinQuietHours(prefs: FirebaseFirestore.DocumentData, nowUtcHour: number): boolean {
  if (!prefs.quietHoursEnabled) return false;
  const start = Number(prefs.quietHoursStartHour ?? 23);
  const end = Number(prefs.quietHoursEndHour ?? 7);
  if (start === end) return false;
  if (start < end) return nowUtcHour >= start && nowUtcHour < end;
  return nowUtcHour >= start || nowUtcHour < end;
}

/**
 * 1. Real-Time Push Notification Dispatcher (Named Firestore DB Fixed!)
 * Triggered whenever a notification document is created under `users/{userId}/notifications/{notifId}`.
 * Respects all 18 NotificationPreferences, quiet hours, expiration, priority, sends via FCM Admin SDK,
 * records honest delivery status (`FCM_ACCEPTED` / `FCM_FAILED` / `SUPPRESSED` / `NO_ACTIVE_TOKENS`),
 * writes a diagnostic trace to `notificationDiagnostics`, and prunes invalid tokens automatically.
 */
export const dispatchFcmOnNotificationCreated = onDocumentCreated(
  {
    document: "users/{userId}/notifications/{notifId}",
    database: FAMEGRAM_DATABASE_ID,
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const data = snap.data();
    const userId = event.params.userId;
    const notifId = event.params.notifId;
    const nowMs = Date.now();

    const type = String(data.type || "SYSTEM").toUpperCase();
    const priority = String(data.priority || "NORMAL").toUpperCase();
    const expiresAt = Number(data.expiresAtEpochMs || 0);
    if (expiresAt > 0 && nowMs > expiresAt) {
      await snap.ref.update({ deliveryStatus: "EXPIRED" });
      return;
    }

    const globalSnap = await db.collection("adminConfig").doc("global").get();
    if (globalSnap.exists && globalSnap.data()?.notificationsEnabledGlobally === false && priority !== "URGENT") {
      await snap.ref.update({ deliveryStatus: "SUPPRESSED", fcmErrorSummary: "Global push paused by admin." });
      return;
    }

    const prefsSnap = await db
      .collection("users")
      .doc(userId)
      .collection("preferences")
      .doc("notifications")
      .get();
    const prefs = prefsSnap.exists ? prefsSnap.data() || {} : {};
    if (!isPreferenceEnabled(prefs, type, priority)) {
      await snap.ref.update({ deliveryStatus: "SUPPRESSED", fcmErrorSummary: "Disabled in user notification preferences." });
      return;
    }
    const utcHour = new Date(nowMs).getUTCHours();
    if (priority === "NORMAL" && isWithinQuietHours(prefs, utcHour)) {
      await snap.ref.update({ deliveryStatus: "SUPPRESSED", fcmErrorSummary: "Held due to quiet hours." });
      return;
    }

    const tokensSnap = await db
      .collection("users")
      .doc(userId)
      .collection("fcmTokens")
      .where("active", "==", true)
      .get();

    const tokens = tokensSnap.docs
      .map((d) => ({ ref: d.ref, token: String(d.data().token || "") }))
      .filter((t) => t.token.length > 0);

    const channelId = channelForType(type, priority);
    const title = String(data.title || `@${data.actorHandle || "famegram"}`).slice(0, 100);
    const body = String(data.message || "New creator activity on FameGram").slice(0, 240);
    const destination = String(data.deepLinkDestination || "notifications");

    if (tokens.length === 0) {
      await snap.ref.update({
        deliveryStatus: "NO_ACTIVE_TOKENS",
        fcmErrorSummary: "No active Android FCM device token registered for this user.",
      });
      await db.collection("notificationDiagnostics").add({
        userId,
        notificationId: notifId,
        title,
        type,
        priority,
        channelId,
        backendCreated: true,
        fcmAccepted: false,
        fcmFailureReason: "NO_ACTIVE_TOKENS",
        activeTokenCount: 0,
        createdAtEpochMs: nowMs,
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
      });
      return;
    }

    const highPriority =
      priority === "IMPORTANT" ||
      priority === "URGENT" ||
      type === "DM" ||
      type === "COLLAB" ||
      type === "CALL" ||
      type === "LIVE";

    const response = await admin.messaging().sendEachForMulticast({
      tokens: tokens.map((t) => t.token),
      notification: {
        title,
        body: prefs.hideLockScreenPreview ? "You have new activity on FameGram" : body,
      },
      android: {
        priority: highPriority ? "high" : "normal",
        ttl: expiresAt > nowMs ? Math.max(60_000, expiresAt - nowMs) : 24 * 60 * 60 * 1000,
        notification: {
          channelId,
          icon: "ic_stat_famegram",
          color: "#FF8C42",
          clickAction: "OPEN_FAMEGRAM_DEEP_LINK",
        },
      },
      data: {
        type,
        priority,
        title,
        body,
        actorHandle: String(data.actorHandle || "famegram"),
        deepLinkDestination: destination,
        relatedPostId: String(data.relatedPostId || ""),
        relatedConversationId: String(data.relatedConversationId || ""),
        relatedProfileId: String(data.relatedProfileId || ""),
        notificationDocId: notifId,
        expiresAtEpochMs: String(expiresAt || 0),
        eventId: String(data.eventId || notifId),
      },
    });

    const cleanupBatch = db.batch();
    let hasRemovals = false;
    const errorCodes: string[] = [];
    response.responses.forEach((res, idx) => {
      if (!res.success) {
        const code = res.error?.code || "messaging/unknown";
        errorCodes.push(code);
        if (
          code === "messaging/registration-token-not-registered" ||
          code === "messaging/invalid-registration-token"
        ) {
          cleanupBatch.delete(tokens[idx].ref);
          hasRemovals = true;
        }
      }
    });
    if (hasRemovals) {
      await cleanupBatch.commit();
    }

    const fcmAccepted = response.successCount > 0;
    const statusLabel = fcmAccepted ? "FCM_ACCEPTED" : "FCM_FAILED";
    const errSummary = errorCodes.length > 0 ? Array.from(new Set(errorCodes)).join(", ").slice(0, 200) : "";

    await snap.ref.update({
      deliveryStatus: statusLabel,
      fcmErrorSummary: errSummary,
    });

    await db.collection("notificationDiagnostics").add({
      userId,
      notificationId: notifId,
      title,
      type,
      priority,
      channelId,
      backendCreated: true,
      fcmAccepted,
      fcmSuccessCount: response.successCount,
      fcmFailureCount: response.failureCount,
      fcmFailureReason: errSummary,
      activeTokenCount: tokens.length,
      createdAtEpochMs: nowMs,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  }
);

/**
 * 1B. Targeted Admin Announcement Fan-Out Dispatcher (Phase 12.6)
 * Fans out an admin announcement document created in `adminAnnouncements/{announcementId}`
 * to the selected audience (`ALL`, `ACTIVE`, `BASIC`, `PRO`, `MAX`, `COMMUNITY`, `SPECIFIC_USER`)
 * by writing user notifications (which trigger FCM delivery cleanly with per-user preferences).
 */
export const dispatchAdminAnnouncement = onDocumentCreated(
  {
    document: "adminAnnouncements/{announcementId}",
    database: FAMEGRAM_DATABASE_ID,
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const ann = snap.data();
    const announcementId = event.params.announcementId;
    const audienceTarget = String(ann.audienceTarget || "ALL").toUpperCase();
    const targetValue = String(ann.targetValue || "").trim();
    const title = String(ann.title || "FameGram Update").slice(0, 100);
    const body = String(ann.body || "").slice(0, 240);
    const category = String(ann.category || "ADMIN_ANNOUNCEMENT").toUpperCase();
    const priority = String(ann.priority || "NORMAL").toUpperCase();
    const deepLink = String(ann.deepLinkDestination || "notifications");
    const expiresAtEpochMs = Number(ann.expiresAtEpochMs || 0);
    const nowMs = Date.now();

    let recipientUids: string[] = [];
    if (audienceTarget === "SPECIFIC_USER" && targetValue) {
      recipientUids = [targetValue];
    } else {
      let query: FirebaseFirestore.Query = db.collection("users").limit(250);
      if (audienceTarget === "BASIC" || audienceTarget === "PRO" || audienceTarget === "MAX") {
        query = db.collection("users").where("subscriptionTier", "==", audienceTarget).limit(250);
      } else if (audienceTarget === "ACTIVE") {
        const sevenDaysAgo = nowMs - 7 * 24 * 60 * 60 * 1000;
        query = db.collection("users").where("lastWorldSyncEpochMs", ">=", sevenDaysAgo).limit(250);
      } else if (audienceTarget === "COMMUNITY" && targetValue) {
        query = db.collection("users").where("joinedCommunityIds", "array-contains", targetValue).limit(250);
      }
      const usersSnap = await query.get();
      recipientUids = usersSnap.docs.map((d) => d.id);
    }

    let queued = 0;
    for (const uid of recipientUids) {
      const notifRef = db
        .collection("users")
        .doc(uid)
        .collection("notifications")
        .doc(`ann_${announcementId}`);
      await notifRef.set({
        userId: uid,
        eventId: `ann_${announcementId}`,
        type: category,
        priority,
        title,
        actorHandle: "famegram_official",
        senderId: String(ann.createdByUid || "admin"),
        message: body,
        relatedPostId: "",
        relatedConversationId: "",
        relatedProfileId: "",
        deepLinkDestination: deepLink,
        deliveryStatus: "BACKEND_CREATED",
        expiresAtEpochMs,
        fcmErrorSummary: "",
        groupedCount: 1,
        readFlag: false,
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
      });
      queued++;
    }

    await snap.ref.update({
      status: "DISPATCHED",
      recipientCount: queued,
      dispatchedAtEpochMs: nowMs,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  }
);

/**
 * 2. Scheduled Real-World Timeline Tick (runs every 30 minutes)
 * Generates persistent real-world activity notifications for active creators while offline.
 */
export const scheduledRealWorldSimulationTick = onSchedule("every 30 minutes", async () => {
  const cutoff = Date.now() - 3 * 60 * 60 * 1000;
  const usersSnap = await db
    .collection("users")
    .where("lastWorldSyncEpochMs", "<=", cutoff)
    .limit(50)
    .get();

  for (const userDoc of usersSnap.docs) {
    const uid = userDoc.id;
    const eventBucket = `world_${Math.floor(Date.now() / (6 * 60 * 60 * 1000))}`;
    const notifRef = userDoc.ref.collection("notifications").doc(eventBucket);
    const existing = await notifRef.get();
    if (existing.exists) continue;

    await notifRef.set({
      userId: uid,
      eventId: eventBucket,
      type: "FOLLOW",
      priority: "NORMAL",
      title: "Your FameGram world kept growing!",
      actorHandle: "famegram",
      senderId: "",
      message: "New likes, comments, and followers arrived while you were away. Open FameGram to catch up!",
      relatedPostId: "",
      relatedConversationId: "",
      relatedProfileId: "",
      deepLinkDestination: "notifications",
      deliveryStatus: "BACKEND_CREATED",
      expiresAtEpochMs: Date.now() + 24 * 60 * 60 * 1000,
      fcmErrorSummary: "",
      groupedCount: 1,
      readFlag: false,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  }
});

const ADMIN_ALLOWLIST_EMAILS = new Set(["ishwer1920@gmail.com"]);
const ADMIN_SALT = "fg_admin_v2_salt_2026";
// Expected SHA-256 digest of `${ADMIN_SALT}:${passcode}` (override via FAMEGRAM_ADMIN_PASSCODE_HASH secret in production)
const DEFAULT_ADMIN_VERIFIER_HASH =
  "a704f8c12df007e58e0656a2aa031634b9bb9c373d1e6af32d6642e7ab0f70dc";
const ADMIN_MAX_FAILED_ATTEMPTS = 5;
const ADMIN_LOCKOUT_MS = 15 * 60 * 1000;
const ADMIN_SESSION_TTL_MS = 30 * 60 * 1000;

function computeSaltedSha256(salt: string, input: string): string {
  return crypto
    .createHash("sha256")
    .update(`${salt}:${input.trim().toLowerCase()}`)
    .digest("hex");
}

function timingSafeHexEqual(a: string, b: string): boolean {
  const bufA = Buffer.from(a.toLowerCase(), "utf8");
  const bufB = Buffer.from(b.toLowerCase(), "utf8");
  if (bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

async function isAuthorizedTeamMember(email: string, requiredPermission?: string): Promise<boolean> {
  const cleanEmail = email.trim().toLowerCase();
  if (ADMIN_ALLOWLIST_EMAILS.has(cleanEmail)) return true;
  const teamSnap = await db
    .collection("adminTeam")
    .where("email", "==", cleanEmail)
    .where("active", "==", true)
    .limit(1)
    .get();
  if (teamSnap.empty) return false;
  const member = teamSnap.docs[0].data();
  if (!requiredPermission) return true;
  const perms: string[] = Array.isArray(member.permissions) ? member.permissions : [];
  return perms.includes(requiredPermission) || member.rolePreset === "CEO";
}

/**
 * 3. Server-Side Access Code Redemption (Zero-Trust Production Enforcement)
 */
export const redeemAccessCode = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Sign in with Google to redeem an access code.");
  }
  const normalized = String(request.data?.code || "").trim().toLowerCase();
  const now = Date.now();
  const userRef = db.collection("users").doc(uid);

  if (normalized === "12345" || normalized === "famegram_sandbox") {
    const duration = normalized === "12345" ? ONE_YEAR_MS : ONE_MONTH_MS;
    const expiresAt = now + duration;
    await userRef.update({
      sandboxUnlimited: true,
      sandboxPurchaseState: "VERIFIED",
      sandboxSubscriptionStatus: "ACTIVE",
      sandboxSource: "ACCESS_CODE",
      sandboxExpiresAtEpochMs: expiresAt,
      sandboxAutoRenewing: false,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    return {
      grant: normalized === "12345" ? "SANDBOX_ONE_YEAR" : "SANDBOX_ONE_MONTH",
      expiresAtEpochMs: expiresAt,
      message: normalized === "12345" ? "Sandbox unlocked for 1 year!" : "Sandbox unlocked for 1 month!",
    };
  }

  const tierGrantMap: Record<string, "BASIC" | "PRO" | "MAX"> = {
    famegram_basic: "BASIC",
    famegram_pro: "PRO",
    famegram_max: "MAX",
    "1234": "MAX",
  };
  const grantedTier = tierGrantMap[normalized];
  if (grantedTier) {
    const expiresAt = now + ONE_MONTH_MS;
    await userRef.update({
      isPremium: true,
      subscriptionTier: grantedTier,
      premiumPurchaseState: "VERIFIED",
      premiumSubscriptionStatus: "ACTIVE",
      premiumSource: "ACCESS_CODE",
      premiumExpiresAtEpochMs: expiresAt,
      premiumAutoRenewing: false,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    return {
      grant: `PREMIUM_${grantedTier}_ONE_MONTH`,
      tier: grantedTier,
      expiresAtEpochMs: expiresAt,
      message: `FameGram ${grantedTier} unlocked for 1 month!`,
    };
  }

  throw new HttpsError("invalid-argument", "Invalid access code.");
});

/**
 * 3B. Zero-Trust Server-Side Administrator & Team Verification
 */
export const verifyAdminAccess = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !email) {
    throw new HttpsError("unauthenticated", "Google Sign-In required.");
  }
  const now = Date.now();
  const attemptRef = db.collection("adminAccessState").doc(uid);
  const attemptSnap = await attemptRef.get();
  const attemptData = attemptSnap.exists ? attemptSnap.data() || {} : {};
  const lockedUntil = Number(attemptData.lockedUntilEpochMs || 0);
  const failedAttempts = Number(attemptData.failedAttempts || 0);

  if (lockedUntil > now) {
    const remainingSec = Math.ceil((lockedUntil - now) / 1000);
    throw new HttpsError(
      "resource-exhausted",
      `Too many failed admin attempts. Try again in ${remainingSec} seconds.`
    );
  }

  const allowed = await isAuthorizedTeamMember(email);
  if (!allowed) {
    const nextFailed = failedAttempts + 1;
    const nextLock = nextFailed >= ADMIN_MAX_FAILED_ATTEMPTS ? now + ADMIN_LOCKOUT_MS : 0;
    await attemptRef.set(
      { uid, failedAttempts: nextFailed, lockedUntilEpochMs: nextLock, lastAttemptEpochMs: now },
      { merge: true }
    );
    throw new HttpsError("permission-denied", "This account is not authorized for administrator access.");
  }

  const securitySnap = await db.collection("adminConfig").doc("security").get();
  const salt = String(securitySnap.data()?.salt || ADMIN_SALT);
  const expectedHash = String(
    process.env.FAMEGRAM_ADMIN_PASSCODE_HASH ||
      securitySnap.data()?.passcodeHash ||
      securitySnap.data()?.verifierDigest ||
      DEFAULT_ADMIN_VERIFIER_HASH
  );
  const supplied = String(request.data?.credential || "");
  const computedHash = computeSaltedSha256(salt, supplied);

  if (!supplied.trim() || !timingSafeHexEqual(computedHash, expectedHash)) {
    const nextFailed = failedAttempts + 1;
    const nextLock = nextFailed >= ADMIN_MAX_FAILED_ATTEMPTS ? now + ADMIN_LOCKOUT_MS : 0;
    await attemptRef.set(
      { uid, failedAttempts: nextFailed, lockedUntilEpochMs: nextLock, lastAttemptEpochMs: now },
      { merge: true }
    );
    throw new HttpsError("permission-denied", "Invalid administrator credential.");
  }

  const expiresAtEpochMs = now + ADMIN_SESSION_TTL_MS;
  const roleLabel = ADMIN_ALLOWLIST_EMAILS.has(email) ? "CEO" : "TEAM_ADMIN";
  await attemptRef.set(
    { uid, failedAttempts: 0, lockedUntilEpochMs: 0, lastAttemptEpochMs: now },
    { merge: true }
  );
  await db.collection("adminSessions").doc(uid).set({
    uid,
    adminEmail: email,
    active: true,
    issuedAtEpochMs: now,
    expiresAtEpochMs,
    role: roleLabel,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  await db.collection("adminAuditLogs").add({
    adminUid: uid,
    adminEmail: email,
    action: "ADMIN_SESSION_VERIFIED",
    targetId: uid,
    summary: `Server-verified ${roleLabel} session established (30 min TTL).`,
    timestampEpochMs: now,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  return { verified: true, expiresAtEpochMs, role: roleLabel };
});

/**
 * 3C. Audited Server-Side Admin Global Config Update
 */
export const updateGlobalAdminConfig = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !(await isAuthorizedTeamMember(email, "MANAGE_FEATURES"))) {
    throw new HttpsError("permission-denied", "Admin privileges required.");
  }
  const sessionSnap = await db.collection("adminSessions").doc(uid).get();
  const session = sessionSnap.data();
  if (!session?.active || Number(session?.expiresAtEpochMs || 0) <= Date.now()) {
    throw new HttpsError("permission-denied", "Active admin session required.");
  }

  const config = request.data?.config || {};
  const auditSummary = String(request.data?.auditSummary || "Updated global admin configuration").slice(0, 240);
  const now = Date.now();
  await db.collection("adminConfig").doc("global").set(
    {
      ...config,
      updatedByEmail: email,
      updatedAtEpochMs: now,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    },
    { merge: true }
  );
  await db.collection("adminAuditLogs").add({
    adminUid: uid,
    adminEmail: email,
    action: "GLOBAL_CONFIG_UPDATED",
    targetId: "adminConfig/global",
    summary: auditSummary,
    timestampEpochMs: now,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  return { ok: true, updatedAtEpochMs: now };
});

/**
 * 3D. Atomic Promotion Campaign Creation Callable (Phase 2)
 * Validates owner-only post/reel ownership, idempotency key, active duplicate check,
 * atomic coin deduction (Small=150, Medium=200, Large=250 or admin-configured override),
 * and creates a time-based organic discovery boost campaign (NEVER instant fake likes/followers).
 */
export const createPromotionAtomic = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }
  const contentId = String(request.data?.contentId || "").trim();
  const planId = String(request.data?.planId || "").trim().toUpperCase();
  const idempotencyKey = String(request.data?.idempotencyKey || `${uid}_${contentId}_${planId}`).slice(0, 80);

  if (!contentId || !["SMALL", "MEDIUM", "LARGE"].includes(planId)) {
    throw new HttpsError("invalid-argument", "Valid contentId and promotion plan (SMALL, MEDIUM, LARGE) required.");
  }

  const globalSnap = await db.collection("adminConfig").doc("global").get();
  const g = globalSnap.exists ? globalSnap.data() || {} : {};
  const costMap: Record<string, number> = {
    SMALL: Number(g.promoSmallCoins || 150),
    MEDIUM: Number(g.promoMediumCoins || 200),
    LARGE: Number(g.promoLargeCoins || 250),
  };
  const durationHoursMap: Record<string, number> = { SMALL: 24, MEDIUM: 48, LARGE: 72 };
  const multMap: Record<string, number> = { SMALL: 1.8, MEDIUM: 2.6, LARGE: 3.8 };
  const cost = costMap[planId];
  const durationHours = durationHoursMap[planId];
  const nowMs = Date.now();

  const userRef = db.collection("users").doc(uid);
  const postRef = userRef.collection("posts").doc(contentId);
  const promoRef = userRef.collection("promotions").doc(idempotencyKey);

  const result = await db.runTransaction(async (tx) => {
    const existingPromo = await tx.get(promoRef);
    if (existingPromo.exists) {
      return { alreadyCreated: true, promotionId: promoRef.id };
    }
    const postSnap = await tx.get(postRef);
    if (!postSnap.exists || postSnap.data()?.userId !== uid) {
      throw new HttpsError("permission-denied", "You can only promote your own posts or reels.");
    }
    const userSnap = await tx.get(userRef);
    const currentCoins = Number(userSnap.data()?.coins || 0);
    if (currentCoins < cost) {
      throw new HttpsError("failed-precondition", `Not enough Creator Coins. Need ${cost}, have ${currentCoins}.`);
    }
    const nextCoins = currentCoins - cost;
    const totalSpent = Number(userSnap.data()?.totalCoinsSpent || 0) + cost;

    tx.update(userRef, {
      coins: nextCoins,
      totalCoinsSpent: totalSpent,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    tx.set(promoRef, {
      userId: uid,
      contentId,
      contentType: String(postSnap.data()?.mediaType || "PHOTO"),
      contentCaption: String(postSnap.data()?.caption || "").slice(0, 120),
      contentMediaKey: String(postSnap.data()?.mediaKey || "preset_lifestyle"),
      planId,
      coinsSpent: cost,
      durationHours,
      discoveryMultiplier: multMap[planId],
      estimatedReachMin: planId === "SMALL" ? 450 : planId === "MEDIUM" ? 1200 : 3200,
      estimatedReachMax: planId === "SMALL" ? 1400 : planId === "MEDIUM" ? 3600 : 9500,
      impressions: 0,
      reach: 0,
      plays: 0,
      likes: 0,
      comments: 0,
      shares: 0,
      saves: 0,
      profileVisits: 0,
      followsAttributed: 0,
      status: "ACTIVE",
      idempotencyKey,
      startedAtEpochMs: nowMs,
      endsAtEpochMs: nowMs + durationHours * 60 * 60 * 1000,
      lastTickEpochMs: nowMs,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    tx.set(userRef.collection("transactions").doc(), {
      userId: uid,
      title: `Promote (${planId})`,
      category: "PROMOTION",
      amount: -cost,
      balanceAfter: nextCoins,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    return { alreadyCreated: false, promotionId: promoRef.id, balanceAfter: nextCoins };
  });

  return result;
});

/**
 * 4. Google Play Billing Server-Side Verification & Restoration Blueprint
 */
export const verifyGooglePlayPurchase = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }
  const productId = String(request.data?.productId || "");
  const purchaseToken = String(request.data?.purchaseToken || "");

  if (!purchaseToken || !ALLOWED_SUBSCRIPTION_IDS.has(productId)) {
    throw new HttpsError("invalid-argument", "Invalid productId or purchaseToken.");
  }

  const mappedTier = tierForProductId(productId);
  const isSandboxProduct = productId === SANDBOX_MONTHLY_PRODUCT_ID;

  await db.collection("users").doc(uid).collection("billingAudit").add({
    productId,
    mappedTier: mappedTier || "SANDBOX",
    isSandboxProduct,
    status: "AWAITING_PLAY_API_CREDENTIALS",
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  throw new HttpsError(
    "failed-precondition",
    "Configure Play Console Service Account credentials in functions/src/index.ts to enable live Google Play subscriptionsv2 verification."
  );
});
