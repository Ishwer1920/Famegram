import * as crypto from "crypto";
import * as admin from "firebase-admin";
import { FieldPath, getFirestore } from "firebase-admin/firestore";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { onCall, HttpsError } from "firebase-functions/v2/https";
import { google } from "googleapis";

/**
 * FameGram connects to the named Firestore database configured in
 * `app/src/main/res/values/firebase_applet_config.xml`.
 */
const FAMEGRAM_DATABASE_ID =
  process.env.FAMEGRAM_FIRESTORE_DATABASE_ID ||
  "ai-studio-android-famegram-0d272072-ff4f-4a0f-baa0-f0c5ff9fe0a5";

const FAMEGRAM_PACKAGE_NAME =
  process.env.FAMEGRAM_PACKAGE_NAME || "com.aistudio.famegram.vkqmxz";

const app = admin.apps.length > 0 ? admin.app() : admin.initializeApp();
const db = getFirestore(app, FAMEGRAM_DATABASE_ID);

export { verifyPlaySubscription, handlePlayRtdnWebhook } from "./billing";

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
const DEFAULT_TIMEZONE_ID = "Asia/Kolkata";

const ALREADY_HANDLED_DELIVERY_STATUSES = new Set([
  "LOCAL_DISPLAYED",
  "DELIVERED",
  "DISPLAYED",
  "OPENED",
  "SUPPRESSED",
  "EXPIRED",
  "FCM_ACCEPTED",
]);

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

function sha256Hex(value: string): string {
  return crypto.createHash("sha256").update(value).digest("hex");
}

function redactTokenPrefix(token: string): string {
  return sha256Hex(token).slice(0, 12);
}

/**
 * Resolves the user's current local hour (0..23) in their configured IANA timezone
 * (falling back safely to Asia/Kolkata if invalid or omitted).
 */
function resolveLocalHourForTimezone(nowMs: number, timezoneId?: string): { hour: number; timezone: string } {
  const candidate = (timezoneId || "").trim() || DEFAULT_TIMEZONE_ID;
  const tryZone = (tz: string): number | null => {
    try {
      const parts = new Intl.DateTimeFormat("en-US", {
        timeZone: tz,
        hour: "numeric",
        hourCycle: "h23",
      }).formatToParts(new Date(nowMs));
      const hourPart = parts.find((p) => p.type === "hour")?.value;
      const parsed = Number(hourPart);
      return Number.isFinite(parsed) ? parsed % 24 : null;
    } catch {
      return null;
    }
  };
  const resolved = tryZone(candidate);
  if (resolved !== null) {
    return { hour: resolved, timezone: candidate };
  }
  const fallback = tryZone(DEFAULT_TIMEZONE_ID);
  return {
    hour: fallback !== null ? fallback : new Date(nowMs).getUTCHours(),
    timezone: fallback !== null ? DEFAULT_TIMEZONE_ID : "UTC",
  };
}

/**
 * Maps notification type + priority -> Android Notification Channel ID
 * (synchronized 1:1 with NotificationChannels.kt).
 */
function channelForType(type: string, priority: string = "NORMAL"): string {
  const upperPriority = (priority || "NORMAL").toUpperCase();
  const upperType = (type || "").toUpperCase();
  if (
    upperPriority === "IMPORTANT" ||
    upperPriority === "URGENT" ||
    upperPriority === "CRITICAL" ||
    upperType === "SECURITY" ||
    upperType === "ACCOUNT_UPDATE" ||
    upperType === "ACCOUNT_STATUS" ||
    upperType === "BILLING" ||
    upperType === "SUBSCRIPTION" ||
    upperType === "UPDATE" ||
    upperType === "IMPORTANT_UPDATE" ||
    upperType === "IMPORTANT"
  ) {
    return "famegram_important_updates";
  }
  switch (upperType) {
    case "CALL":
    case "MISSED_CALL":
      return "famegram_calls";
    case "LIVE":
    case "LIVE_INVITE":
      return "famegram_live_activity";
    case "DM":
    case "CELEB":
    case "AI_DM":
    case "GROUP_DM":
      return "famegram_messages";
    case "FOLLOW":
    case "LIKE":
    case "COMMENT":
    case "MENTION":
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
    case "ANNOUNCEMENT":
    case "ADMIN_ANNOUNCEMENT":
    case "ADMIN":
    case "NEW_FEATURE":
    case "MAINTENANCE":
    case "COMMUNITY_GUIDELINE":
    case "SYSTEM":
      return "famegram_admin_announcements";
    default:
      return "famegram_admin_announcements";
  }
}

function isPreferenceEnabled(prefs: FirebaseFirestore.DocumentData, type: string, priority: string): boolean {
  const upperPriority = (priority || "NORMAL").toUpperCase();
  const upperType = (type || "").toUpperCase();
  const isUrgentSecurity =
    upperPriority === "URGENT" ||
    upperPriority === "CRITICAL" ||
    upperType === "SECURITY";
  if (isUrgentSecurity) return true;
  if (prefs.pushMasterEnabled === false) return false;
  switch (upperType) {
    case "FOLLOW":
      return prefs.newFollowers !== false;
    case "LIKE":
      return prefs.postLikes !== false;
    case "COMMENT":
    case "MENTION":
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
    case "GROUP_DM":
      return prefs.directMessages !== false;
    case "CELEB":
    case "AI_DM":
      return prefs.aiMessages !== false;
    case "CALL":
    case "MISSED_CALL":
      return prefs.callsEnabled !== false;
    case "LIVE":
    case "LIVE_INVITE":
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
    case "SYSTEM":
      return prefs.events !== false;
    case "ANNOUNCEMENT":
    case "ADMIN_ANNOUNCEMENT":
    case "ADMIN":
    case "NEW_FEATURE":
    case "MAINTENANCE":
    case "COMMUNITY_GUIDELINE":
      return prefs.adminAnnouncements !== false;
    case "ACCOUNT_UPDATE":
    case "ACCOUNT_STATUS":
    case "BILLING":
    case "SUBSCRIPTION":
    case "UPDATE":
    case "IMPORTANT_UPDATE":
    case "IMPORTANT":
      return prefs.importantAccountUpdates !== false;
    default:
      return true;
  }
}

function isWithinQuietHours(prefs: FirebaseFirestore.DocumentData, localHour: number): boolean {
  if (!prefs.quietHoursEnabled) return false;
  const start = Number(prefs.quietHoursStartHour ?? 23);
  const end = Number(prefs.quietHoursEndHour ?? 7);
  if (start === end) return false;
  if (start < end) return localHour >= start && localHour < end;
  return localHour >= start || localHour < end;
}

/**
 * 1. Real-Time Push Notification Dispatcher (Named Firestore DB + Duplicate Guard + Timezone Quiet Hours)
 * Triggered whenever a notification document is created under `users/{userId}/notifications/{notifId}`.
 * Skips notifications already rendered locally by WorldSyncWorker (`LOCAL_DISPLAYED`) to prevent duplicates.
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

    const initialStatus = String(data.deliveryStatus || "BACKEND_CREATED").toUpperCase();
    if (ALREADY_HANDLED_DELIVERY_STATUSES.has(initialStatus)) {
      return;
    }

    const type = String(data.type || "SYSTEM").toUpperCase();
    const priority = String(data.priority || "NORMAL").toUpperCase();
    const isUrgentSecurity =
      priority === "URGENT" || priority === "CRITICAL" || type === "SECURITY";

    const expiresAt = Number(data.expiresAtEpochMs || 0);
    if (expiresAt > 0 && nowMs > expiresAt) {
      await snap.ref.update({ deliveryStatus: "EXPIRED" });
      return;
    }

    const globalSnap = await db.collection("adminConfig").doc("global").get();
    if (globalSnap.exists && globalSnap.data()?.notificationsEnabledGlobally === false && !isUrgentSecurity) {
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

    const tokensSnap = await db
      .collection("users")
      .doc(userId)
      .collection("fcmTokens")
      .where("active", "==", true)
      .get();

    const tokens = tokensSnap.docs
      .map((d) => ({
        ref: d.ref,
        token: String(d.data().token || ""),
        timezoneId: String(d.data().timezoneId || ""),
      }))
      .filter((t) => t.token.length > 0);

    const effectiveTimezone =
      String(prefs.timezoneId || "").trim() ||
      tokens.find((t) => t.timezoneId.trim().length > 0)?.timezoneId ||
      DEFAULT_TIMEZONE_ID;
    const { hour: localHour, timezone: resolvedTz } = resolveLocalHourForTimezone(nowMs, effectiveTimezone);

    if (!isUrgentSecurity && priority === "NORMAL" && isWithinQuietHours(prefs, localHour)) {
      await snap.ref.update({
        deliveryStatus: "SUPPRESSED",
        fcmErrorSummary: `Held due to quiet hours (${resolvedTz}).`,
      });
      return;
    }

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
        timezone: resolvedTz,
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
      isUrgentSecurity ||
      priority === "IMPORTANT" ||
      priority === "HIGH" ||
      type === "DM" ||
      type === "GROUP_DM" ||
      type === "AI_DM" ||
      type === "CELEB" ||
      type === "COLLAB" ||
      type === "CALL" ||
      type === "MISSED_CALL" ||
      type === "LIVE" ||
      type === "LIVE_INVITE";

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
    const tokenPrefixes: string[] = [];
    response.responses.forEach((res, idx) => {
      tokenPrefixes.push(redactTokenPrefix(tokens[idx].token));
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
      timezone: resolvedTz,
      tokenHashPrefixes: tokenPrefixes.slice(0, 10),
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
 * 1B. Paginated Targeted Admin Announcement Fan-Out Dispatcher
 * Fans out an admin announcement document across ALL matching users using cursor pagination
 * (page size 400 + chunked WriteBatch) and skips already-created notification documents so
 * direct preview records are never overwritten or duplicated.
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
    const category = String(ann.category || "ANNOUNCEMENT").toUpperCase();
    const priority = String(ann.priority || "NORMAL").toUpperCase();
    const deepLink = String(ann.deepLinkDestination || "notifications");
    const expiresAtEpochMs = Number(ann.expiresAtEpochMs || 0);
    const nowMs = Date.now();
    const notifDocId = `ann_${announcementId}`;

    const writeRecipients = async (uids: string[]): Promise<number> => {
      let createdCount = 0;
      const CHUNK_SIZE = 200;
      for (let i = 0; i < uids.length; i += CHUNK_SIZE) {
        const chunk = uids.slice(i, i + CHUNK_SIZE);
        const refs = chunk.map((uid) =>
          db.collection("users").doc(uid).collection("notifications").doc(notifDocId)
        );
        const existingSnaps = refs.length > 0 ? await db.getAll(...refs) : [];
        const batch = db.batch();
        let batchWrites = 0;
        existingSnaps.forEach((existingSnap, idx) => {
          if (existingSnap.exists) return; // Never overwrite existing doc / deliveryStatus
          const uid = chunk[idx];
          batch.set(refs[idx], {
            userId: uid,
            eventId: notifDocId,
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
          batchWrites++;
          createdCount++;
        });
        if (batchWrites > 0) {
          await batch.commit();
        }
      }
      return createdCount;
    };

    let queued = 0;
    if (audienceTarget === "SPECIFIC_USER" && targetValue) {
      queued = await writeRecipients([targetValue]);
    } else {
      const PAGE_SIZE = 400;
      let baseQuery: FirebaseFirestore.Query = db.collection("users");
      if (audienceTarget === "BASIC" || audienceTarget === "PRO" || audienceTarget === "MAX") {
        baseQuery = baseQuery.where("subscriptionTier", "==", audienceTarget);
      } else if (audienceTarget === "PREMIUM_USERS") {
        baseQuery = baseQuery.where("isPremium", "==", true);
      } else if (audienceTarget === "FREE_USERS") {
        baseQuery = baseQuery.where("isPremium", "==", false);
      } else if (audienceTarget === "SANDBOX_USERS") {
        baseQuery = baseQuery.where("sandboxUnlimited", "==", true);
      } else if (audienceTarget === "ACTIVE") {
        const sevenDaysAgo = nowMs - 7 * 24 * 60 * 60 * 1000;
        baseQuery = baseQuery.where("lastWorldSyncEpochMs", ">=", sevenDaysAgo);
      } else if (audienceTarget === "COMMUNITY" && targetValue) {
        baseQuery = baseQuery.where("joinedCommunityIds", "array-contains", targetValue);
      } else if (audienceTarget === "REGION" && targetValue) {
        baseQuery = baseQuery.where("countryRegion", "==", targetValue);
      }

      let lastDoc: FirebaseFirestore.QueryDocumentSnapshot | null = null;
      let pageCount = 0;
      const MAX_PAGES = 50; // Up to 20,000 users per announcement fan-out
      while (pageCount < MAX_PAGES) {
        let pageQuery = baseQuery.orderBy(FieldPath.documentId()).limit(PAGE_SIZE);
        if (lastDoc) {
          pageQuery = pageQuery.startAfter(lastDoc);
        }
        const pageSnap = await pageQuery.get();
        if (pageSnap.empty) break;
        const pageUids = pageSnap.docs.map((d) => d.id);
        queued += await writeRecipients(pageUids);
        lastDoc = pageSnap.docs[pageSnap.docs.length - 1];
        pageCount++;
        if (pageSnap.size < PAGE_SIZE) break;
      }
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
 * 2. Paginated Scheduled Real-World Timeline Tick (runs every 30 minutes)
 * Uses a persisted cursor in `systemJobs/worldSyncCursor` so large user bases are scanned fairly
 * without starving users beyond the first page.
 */
export const scheduledRealWorldSimulationTick = onSchedule("every 30 minutes", async () => {
  const nowMs = Date.now();
  const cutoff = nowMs - 3 * 60 * 60 * 1000;
  const cursorRef = db.collection("systemJobs").doc("worldSyncCursor");
  const cursorSnap = await cursorRef.get();
  const lastProcessedUid = String(cursorSnap.data()?.lastUid || "").trim();

  const PAGE_SIZE = 200;
  let query: FirebaseFirestore.Query = db
    .collection("users")
    .orderBy(FieldPath.documentId())
    .limit(PAGE_SIZE);
  if (lastProcessedUid.length > 0) {
    query = query.startAfter(lastProcessedUid);
  }

  let usersSnap = await query.get();
  if (usersSnap.empty && lastProcessedUid.length > 0) {
    // Reached end of users collection; wrap around from the start
    usersSnap = await db.collection("users").orderBy(FieldPath.documentId()).limit(PAGE_SIZE).get();
  }
  if (usersSnap.empty) {
    await cursorRef.set({ lastUid: "", updatedAtEpochMs: nowMs }, { merge: true });
    return;
  }

  const eventBucket = `world_${Math.floor(nowMs / (6 * 60 * 60 * 1000))}`;
  const eligibleDocs = usersSnap.docs.filter((d) => {
    const syncMs = Number(d.data()?.lastWorldSyncEpochMs || 0);
    return syncMs > 0 && syncMs <= cutoff && d.data()?.accountSuspended !== true;
  });

  if (eligibleDocs.length > 0) {
    const notifRefs = eligibleDocs.map((d) => d.ref.collection("notifications").doc(eventBucket));
    const existingSnaps = await db.getAll(...notifRefs);
    const batch = db.batch();
    let batchCount = 0;

    existingSnaps.forEach((existingSnap, idx) => {
      if (existingSnap.exists) return;
      const uid = eligibleDocs[idx].id;
      batch.set(notifRefs[idx], {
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
        expiresAtEpochMs: nowMs + 24 * 60 * 60 * 1000,
        fcmErrorSummary: "",
        groupedCount: 1,
        readFlag: false,
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
      });
      batchCount++;
    });

    if (batchCount > 0) {
      await batch.commit();
    }
  }

  const nextCursorUid =
    usersSnap.size < PAGE_SIZE ? "" : usersSnap.docs[usersSnap.docs.length - 1].id;
  await cursorRef.set(
    {
      lastUid: nextCursorUid,
      lastScannedCount: usersSnap.size,
      lastEligibleCount: eligibleDocs.length,
      updatedAtEpochMs: nowMs,
    },
    { merge: true }
  );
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

// Legacy bootstrap email preserved strictly as fallback until founderSecurity/primary UID is verified
const FOUNDER_CEO_EMAILS = new Set(["ishwer1920@gmail.com"]);

const ROLE_RANK: Record<string, number> = {
  CEO: 100,
  FOUNDER_CEO: 100,
  SUPER_ADMIN: 80,
  ADMIN: 60,
  DEVELOPER: 50,
  MODERATOR: 40,
  SUPPORT: 35,
  SUPPORT_MANAGER: 35,
  ANALYTICS_MANAGER: 35,
  CUSTOM: 20,
};

const VALID_ADMIN_ROLES = new Set(Object.keys(ROLE_RANK));

const ROLE_DEFAULT_PERMISSIONS: Record<string, string[]> = {
  SUPER_ADMIN: [
    "DASHBOARD_VIEW", "ANALYTICS_VIEW", "USERS_VIEW", "USERS_SEARCH", "USERS_SUSPEND",
    "USERS_RESTORE", "USERS_REPORTS", "CONTENT_VIEW", "CONTENT_MODERATE", "CONTENT_REMOVE",
    "CONTENT_STORIES_REELS", "COMMUNITIES_VIEW", "COMMUNITIES_MODERATE", "COMMUNITIES_REPORTS",
    "SUBSCRIPTIONS_VIEW", "SUBSCRIPTIONS_TRANSACTIONS", "SUBSCRIPTIONS_SUPPORT", "REDEEM_CODES_MANAGE",
    "AI_VIEW", "AI_SETTINGS", "AI_METRICS", "TEAM_VIEW", "TEAM_INVITE", "TEAM_EDIT_ROLES",
    "TEAM_ASSIGN_PERMS", "TEAM_REVOKE", "SYSTEM_HEALTH", "AUDIT_LOGS", "ANNOUNCEMENTS_SEND",
  ],
  ADMIN: [
    "DASHBOARD_VIEW", "ANALYTICS_VIEW", "USERS_VIEW", "USERS_SEARCH", "CONTENT_VIEW",
    "CONTENT_MODERATE", "COMMUNITIES_VIEW", "AI_VIEW", "AI_METRICS",
  ],
  DEVELOPER: [
    "DASHBOARD_VIEW", "ANALYTICS_VIEW", "AI_VIEW", "AI_SETTINGS", "AI_METRICS",
    "SYSTEM_HEALTH", "AUDIT_LOGS", "SYSTEM_SETTINGS",
  ],
  MODERATOR: [
    "DASHBOARD_VIEW", "USERS_VIEW", "USERS_SEARCH", "USERS_REPORTS", "CONTENT_VIEW",
    "CONTENT_MODERATE", "CONTENT_REMOVE", "CONTENT_STORIES_REELS",
    "COMMUNITIES_VIEW", "COMMUNITIES_MODERATE", "COMMUNITIES_REPORTS",
  ],
  SUPPORT: [
    "DASHBOARD_VIEW", "USERS_VIEW", "USERS_SEARCH", "USERS_REPORTS",
    "SUBSCRIPTIONS_VIEW", "SUBSCRIPTIONS_SUPPORT",
  ],
  SUPPORT_MANAGER: [
    "DASHBOARD_VIEW", "USERS_VIEW", "USERS_SEARCH", "USERS_REPORTS",
    "SUBSCRIPTIONS_VIEW", "SUBSCRIPTIONS_SUPPORT",
  ],
  ANALYTICS_MANAGER: [
    "DASHBOARD_VIEW", "ANALYTICS_VIEW", "AI_METRICS", "SUBSCRIPTIONS_VIEW", "SYSTEM_HEALTH",
  ],
  CUSTOM: ["DASHBOARD_VIEW"],
};

function normalizeAdminPermissionsServer(rawPerms: unknown): Set<string> {
  const out = new Set<string>();
  if (!Array.isArray(rawPerms)) return out;
  for (const item of rawPerms) {
    const norm = String(item || "").trim().toUpperCase();
    if (!norm) continue;
    switch (norm) {
      case "ALL":
        out.add("ALL");
        break;
      case "TEAM_ASSIGN_PERMS":
      case "TEAM_EDIT_ROLES":
        // Unified canonical permission pair (strictly separate from TEAM_INVITE)
        out.add("TEAM_EDIT_ROLES");
        out.add("TEAM_ASSIGN_PERMS");
        break;
      case "TEAM_MANAGE":
        out.add("TEAM_VIEW");
        out.add("TEAM_INVITE");
        out.add("TEAM_EDIT_ROLES");
        out.add("TEAM_ASSIGN_PERMS");
        out.add("TEAM_REVOKE");
        break;
      case "SYSTEM_CONFIG":
      case "SYSTEM_SETTINGS":
        out.add("SYSTEM_SETTINGS");
        out.add("SYSTEM_CONFIG");
        break;
      case "AUDIT_VIEW":
      case "AUDIT_LOGS":
        out.add("AUDIT_LOGS");
        out.add("AUDIT_VIEW");
        break;
      case "ANNOUNCEMENTS":
      case "ANNOUNCEMENTS_SEND":
        out.add("ANNOUNCEMENTS_SEND");
        break;
      case "USERS":
        out.add("USERS_VIEW");
        out.add("USERS_SEARCH");
        out.add("USERS_SUSPEND");
        out.add("USERS_RESTORE");
        out.add("USERS_REPORTS");
        break;
      default:
        out.add(norm);
        break;
    }
  }
  return out;
}

interface FounderSecurityDoc {
  primaryFounderUid?: string;
  primaryFounderEmail?: string;
  backupOwnerUid?: string;
  backupOwnerEmail?: string;
}

async function getFounderSecurityConfig(): Promise<FounderSecurityDoc | null> {
  try {
    const snap = await db.collection("founderSecurity").doc("primary").get();
    return snap.exists ? ((snap.data() as FounderSecurityDoc) || null) : null;
  } catch {
    return null;
  }
}

async function isFounderOrBackupOwner(uid: string, email: string): Promise<{ isFounder: boolean; isBackupOwner: boolean }> {
  const cleanEmail = email.trim().toLowerCase();
  const cfg = await getFounderSecurityConfig();
  if (cfg) {
    const matchPrimary = (cfg.primaryFounderUid && cfg.primaryFounderUid === uid) ||
      (!cfg.primaryFounderUid && cfg.primaryFounderEmail?.toLowerCase() === cleanEmail);
    const matchBackup = Boolean(
      (cfg.backupOwnerUid && cfg.backupOwnerUid === uid) ||
      (!cfg.backupOwnerUid && cfg.backupOwnerEmail && cfg.backupOwnerEmail.toLowerCase() === cleanEmail)
    );
    if (matchPrimary) return { isFounder: true, isBackupOwner: false };
    if (matchBackup) return { isFounder: false, isBackupOwner: true };
  }
  if (FOUNDER_CEO_EMAILS.has(cleanEmail)) {
    return { isFounder: true, isBackupOwner: false };
  }
  return { isFounder: false, isBackupOwner: false };
}

interface ResolvedAdminAccess {
  authorized: boolean;
  isFounderCeo: boolean;
  isBackupOwner: boolean;
  role: string;
  rank: number;
  permissions: string[];
  status: string;
  teamDocRef: FirebaseFirestore.DocumentReference | null;
}

async function resolveAdminAccess(
  uid: string,
  email: string,
  requiredPermissions?: string[]
): Promise<ResolvedAdminAccess> {
  const cleanEmail = email.trim().toLowerCase();
  const ownership = await isFounderOrBackupOwner(uid, cleanEmail);
  if (ownership.isFounder) {
    return {
      authorized: true,
      isFounderCeo: true,
      isBackupOwner: false,
      role: "CEO",
      rank: 100,
      permissions: ["ALL"],
      status: "ACTIVE",
      teamDocRef: null,
    };
  }

  const byUidRef = db.collection("adminTeam").doc(uid);
  const byUidSnap = await byUidRef.get();
  let docSnap: FirebaseFirestore.DocumentSnapshot | null = byUidSnap.exists ? byUidSnap : null;
  if (!docSnap && cleanEmail) {
    const legacySnap = await db
      .collection("adminTeam")
      .where("email", "==", cleanEmail)
      .where("active", "==", true)
      .limit(1)
      .get();
    if (!legacySnap.empty) {
      docSnap = legacySnap.docs[0];
    }
  }
  if (!docSnap || !docSnap.exists) {
    return {
      authorized: false,
      isFounderCeo: false,
      isBackupOwner: ownership.isBackupOwner,
      role: "NONE",
      rank: 0,
      permissions: [],
      status: "NONE",
      teamDocRef: null,
    };
  }
  const member = docSnap.data() || {};
  const memberEmail = String(member.email || "").trim().toLowerCase();
  const status = String(member.status || (member.active ? "ACTIVE" : "REVOKED")).toUpperCase();
  const eligible =
    member.active === true &&
    (status === "ACTIVE" || status === "INVITED") &&
    (!memberEmail || memberEmail === cleanEmail);
  if (!eligible) {
    return {
      authorized: false,
      isFounderCeo: false,
      isBackupOwner: ownership.isBackupOwner,
      role: String(member.rolePreset || "NONE"),
      rank: 0,
      permissions: [],
      status,
      teamDocRef: docSnap.ref,
    };
  }
  const role = String(member.rolePreset || "ADMIN").toUpperCase();
  const rank = ROLE_RANK[role] ?? 20;
  const normalizedPerms = normalizeAdminPermissionsServer(member.permissions);
  const perms = Array.from(normalizedPerms);
  if (!requiredPermissions || requiredPermissions.length === 0) {
    return {
      authorized: true,
      isFounderCeo: false,
      isBackupOwner: ownership.isBackupOwner,
      role,
      rank,
      permissions: perms,
      status,
      teamDocRef: docSnap.ref,
    };
  }
  const normalizedRequired = normalizeAdminPermissionsServer(requiredPermissions);
  const hasPerm =
    role === "CEO" ||
    role === "FOUNDER_CEO" ||
    normalizedPerms.has("ALL") ||
    Array.from(normalizedRequired).some((req) => normalizedPerms.has(req));
  return {
    authorized: hasPerm,
    isFounderCeo: false,
    isBackupOwner: ownership.isBackupOwner,
    role,
    rank,
    permissions: perms,
    status,
    teamDocRef: docSnap.ref,
  };
}

async function isAuthorizedTeamMember(
  uid: string,
  email: string,
  requiredPermissions?: string[]
): Promise<boolean> {
  const res = await resolveAdminAccess(uid, email, requiredPermissions);
  return res.authorized;
}

/**
 * 3. Server-Side Access Code Redemption (FameGram 7.1 — Zero-Trust Server-Managed Registry)
 *
 * Replaces all hardcoded codes with atomic Firestore transactions against `redeemCodes/{code}`
 * and `redeemCodes/{code}/redemptions/{uid}` plus `users/{uid}/redeemedCodes/{code}`.
 * Never consumes a code if entitlement write fails. Preserves higher existing tiers and longer expiry.
 */
const TIER_RANK: Record<string, number> = { FREE: 0, BASIC: 1, PRO: 2, MAX: 3 };
const INACTIVE_SUB_STATUSES = new Set(["EXPIRED", "ON_HOLD", "PAUSED", "REVOKED", "CANCELLED"]);

function hasActiveSandboxOnUserDoc(userData: FirebaseFirestore.DocumentData | undefined, nowMs: number): boolean {
  if (!userData || userData.sandboxUnlimited !== true) return false;
  const status = String(userData.sandboxSubscriptionStatus || "").trim().toUpperCase();
  if (INACTIVE_SUB_STATUSES.has(status)) return false;
  const expiry = Number(userData.sandboxExpiresAtEpochMs || 0);
  return expiry === 0 || expiry > nowMs;
}

function normalizeRedeemCodeServer(raw: unknown): string {
  return String(raw || "").trim().toUpperCase().replace(/[^A-Z0-9_-]/g, "").slice(0, 48);
}

export const redeemAccessCode = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Sign in with Google to redeem an access code.");
  }
  const normalizedCode = normalizeRedeemCodeServer(request.data?.code);
  if (normalizedCode.length < 4) {
    throw new HttpsError("invalid-argument", "Enter a valid access code (at least 4 characters).");
  }

  const now = Date.now();
  const userRef = db.collection("users").doc(uid);
  const codeRef = db.collection("redeemCodes").doc(normalizedCode);
  const userRedemptionRef = codeRef.collection("redemptions").doc(uid);
  const userLedgerRef = userRef.collection("redeemedCodes").doc(normalizedCode);

  const outcome = await db.runTransaction(async (tx) => {
    const [userSnap, codeSnap, redemptionSnap] = await Promise.all([
      tx.get(userRef),
      tx.get(codeRef),
      tx.get(userRedemptionRef),
    ]);

    if (!userSnap.exists) {
      throw new HttpsError("failed-precondition", "User account profile is not initialized yet. Please retry.");
    }
    const userData = userSnap.data() || {};
    if (userData.accountSuspended === true) {
      throw new HttpsError("permission-denied", "Suspended accounts cannot redeem access codes.");
    }

    if (!codeSnap.exists) {
      throw new HttpsError("not-found", "Invalid access code. Please check the code and try again.");
    }
    const codeData = codeSnap.data() || {};
    const status = String(codeData.status || "ACTIVE").trim().toUpperCase();
    const isActive = codeData.active !== false && status === "ACTIVE";
    if (!isActive) {
      throw new HttpsError("failed-precondition", "This access code has been disabled or revoked.");
    }

    const startsAt = Number(codeData.startsAtEpochMs || 0);
    if (startsAt > 0 && now < startsAt) {
      throw new HttpsError("failed-precondition", "This access code is not active yet.");
    }
    const codeExpiresAt = Number(codeData.expiresAtEpochMs || 0);
    if (codeExpiresAt > 0 && now >= codeExpiresAt) {
      throw new HttpsError("failed-precondition", "This access code has expired.");
    }

    const perUserLimit = Math.max(1, Number(codeData.perUserLimit || 1));
    const userPriorCount = redemptionSnap.exists ? Number(redemptionSnap.data()?.count || 1) : 0;
    if (userPriorCount >= perUserLimit) {
      // Idempotent / already-redeemed message without consuming again
      throw new HttpsError("already-exists", "You have already redeemed this access code on this account.");
    }

    const maxRedemptions = Number(codeData.maxRedemptions || 0);
    const usedCount = Number(codeData.usedCount || 0);
    if (maxRedemptions > 0 && usedCount >= maxRedemptions) {
      throw new HttpsError("resource-exhausted", "This access code has reached its redemption limit.");
    }

    const grantType = String(codeData.grantType || "").trim().toUpperCase();
    const durationDays = Math.max(1, Math.min(3650, Number(codeData.durationDays || 30)));
    const durationMs = durationDays * 24 * 60 * 60 * 1000;

    let grantedTier: "BASIC" | "PRO" | "MAX" | null = null;
    let grantsSandbox = false;
    switch (grantType) {
      case "BASIC":
        grantedTier = "BASIC";
        break;
      case "PRO":
        grantedTier = "PRO";
        break;
      case "MAX":
        grantedTier = "MAX";
        break;
      case "SANDBOX":
        grantsSandbox = true;
        break;
      case "PRO_SANDBOX_BUNDLE":
        grantedTier = "PRO";
        grantsSandbox = true;
        break;
      case "MAX_SANDBOX_BUNDLE":
        grantedTier = "MAX";
        grantsSandbox = true;
        break;
      default:
        throw new HttpsError("internal", "Access code configuration is invalid. Contact support.");
    }

    const userUpdates: Record<string, unknown> = {
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    };

    let finalTier: string | null = null;
    let finalPremiumExpiry = 0;
    let finalSandboxExpiry = 0;

    if (grantedTier) {
      const existingTier = String(userData.subscriptionTier || "FREE").trim().toUpperCase();
      const existingExpiry = Number(userData.premiumExpiresAtEpochMs || 0);
      const existingActive = userData.isPremium === true &&
        !INACTIVE_SUB_STATUSES.has(String(userData.premiumSubscriptionStatus || "").toUpperCase()) &&
        (existingExpiry === 0 || existingExpiry > now);

      const nextRank = TIER_RANK[grantedTier] || 0;
      const prevRank = existingActive ? (TIER_RANK[existingTier] || 0) : 0;
      const effectiveTier = prevRank > nextRank ? existingTier : grantedTier;
      const baseExpiry = existingActive && existingExpiry > now ? existingExpiry : now;
      finalPremiumExpiry = Math.max(baseExpiry, now) + durationMs;
      finalTier = effectiveTier;

      userUpdates.isPremium = true;
      userUpdates.subscriptionTier = effectiveTier;
      userUpdates.premiumPurchaseState = "VERIFIED";
      userUpdates.premiumSubscriptionStatus = "ACTIVE";
      userUpdates.premiumSource = "REDEEM_CODE";
      userUpdates.premiumExpiresAtEpochMs = finalPremiumExpiry;
      userUpdates.premiumAutoRenewing = false;
    }

    if (grantsSandbox) {
      const existingSandboxExpiry = Number(userData.sandboxExpiresAtEpochMs || 0);
      const sandboxActive = hasActiveSandboxOnUserDoc(userData, now);
      const baseSandbox = sandboxActive && existingSandboxExpiry > now ? existingSandboxExpiry : now;
      finalSandboxExpiry = Math.max(baseSandbox, now) + durationMs;

      userUpdates.sandboxUnlimited = true;
      userUpdates.sandboxPurchaseState = "VERIFIED";
      userUpdates.sandboxSubscriptionStatus = "ACTIVE";
      userUpdates.sandboxSource = "REDEEM_CODE";
      userUpdates.sandboxExpiresAtEpochMs = finalSandboxExpiry;
      userUpdates.sandboxAutoRenewing = false;
    }

    // Atomic writes: entitlement update + code usage increment + per-user ledger
    tx.update(userRef, userUpdates);
    tx.update(codeRef, {
      usedCount: usedCount + 1,
      lastRedeemedAtEpochMs: now,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    tx.set(userRedemptionRef, {
      uid,
      code: normalizedCode,
      count: userPriorCount + 1,
      grantType,
      grantedTier: finalTier,
      grantsSandbox,
      premiumExpiresAtEpochMs: finalPremiumExpiry,
      sandboxExpiresAtEpochMs: finalSandboxExpiry,
      redeemedAtEpochMs: now,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    }, { merge: true });
    tx.set(userLedgerRef, {
      code: normalizedCode,
      grantType,
      grantedTier: finalTier,
      grantsSandbox,
      premiumExpiresAtEpochMs: finalPremiumExpiry,
      sandboxExpiresAtEpochMs: finalSandboxExpiry,
      redeemedAtEpochMs: now,
      active: true,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    }, { merge: true });

    const verifiedEmailLower =
      request.auth?.token?.email_verified === true && typeof request.auth?.token?.email === "string"
        ? request.auth.token.email.trim().toLowerCase()
        : "";
    if (verifiedEmailLower) {
      const emailHash = sha256Hex(verifiedEmailLower);
      const emailSubRef = db.collection("emailSubscriptions").doc(emailHash);
      const emailUpdates: Record<string, unknown> = {
        emailHash,
        lastUid: uid,
        updatedAtEpochMs: now,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      };
      if (finalTier) {
        emailUpdates.isPremium = true;
        emailUpdates.subscriptionTier = finalTier;
        emailUpdates.premiumStatus = "ACTIVE";
        emailUpdates.premiumSource = "REDEEM_CODE";
        emailUpdates.premiumExpiresAtEpochMs = finalPremiumExpiry;
        emailUpdates.premiumAutoRenewing = false;
      }
      if (grantsSandbox) {
        emailUpdates.sandboxUnlimited = true;
        emailUpdates.sandboxStatus = "ACTIVE";
        emailUpdates.sandboxSource = "REDEEM_CODE";
        emailUpdates.sandboxExpiresAtEpochMs = finalSandboxExpiry;
        emailUpdates.sandboxAutoRenewing = false;
      }
      tx.set(emailSubRef, emailUpdates, { merge: true });
    }

    const labelParts: string[] = [];
    if (finalTier) labelParts.push(`FameGram ${finalTier}`);
    if (grantsSandbox) labelParts.push("Unlimited Sandbox");
    return {
      code: normalizedCode,
      grantType,
      grant: grantType,
      tier: finalTier,
      grantsSandbox,
      expiresAtEpochMs: finalPremiumExpiry || finalSandboxExpiry,
      sandboxExpiresAtEpochMs: finalSandboxExpiry,
      alreadyRedeemed: false,
      message: `${labelParts.join(" + ")} unlocked for ${durationDays} days!`,
    };
  });

  return outcome;
});

/**
 * 3A-2. Reconcile & restore active redeemed and verified-Gmail monthly subscriptions
 * for the signed-in user (restores ONLY subscription entitlements after uninstall/reinstall,
 * never restoring cleared career progression).
 */
export const syncAndRestoreRedeemedEntitlements = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Sign in to sync redeemed entitlements.");
  }
  const now = Date.now();
  const userRef = db.collection("users").doc(uid);
  const verifiedEmailLower =
    request.auth?.token?.email_verified === true && typeof request.auth?.token?.email === "string"
      ? request.auth.token.email.trim().toLowerCase()
      : "";
  const emailSubRef = verifiedEmailLower
    ? db.collection("emailSubscriptions").doc(sha256Hex(verifiedEmailLower))
    : null;

  const [userSnap, ledgerSnap, emailSubSnap] = await Promise.all([
    userRef.get(),
    userRef.collection("redeemedCodes").where("active", "==", true).limit(50).get(),
    emailSubRef ? emailSubRef.get() : Promise.resolve(null),
  ]);
  if (!userSnap.exists) {
    throw new HttpsError("not-found", "User profile not found.");
  }
  const userData = userSnap.data() || {};
  let bestTier = String(userData.subscriptionTier || "FREE").toUpperCase();
  let bestTierRank = userData.isPremium === true && Number(userData.premiumExpiresAtEpochMs || 0) > now
    ? (TIER_RANK[bestTier] || 0)
    : 0;
  let bestPremiumExpiry = bestTierRank > 0 ? Number(userData.premiumExpiresAtEpochMs || 0) : 0;
  let bestPremiumSource = String(userData.premiumSource || "REDEEM_CODE");
  let bestPremiumAutoRenewing = Boolean(userData.premiumAutoRenewing);
  let bestSandboxExpiry = hasActiveSandboxOnUserDoc(userData, now)
    ? Number(userData.sandboxExpiresAtEpochMs || 0)
    : 0;
  let bestSandboxSource = String(userData.sandboxSource || "REDEEM_CODE");
  let bestSandboxAutoRenewing = Boolean(userData.sandboxAutoRenewing);
  let restoredAny = false;

  for (const docSnap of ledgerSnap.docs) {
    const row = docSnap.data();
    const rowTier = String(row.grantedTier || "").toUpperCase();
    const rowPremExp = Number(row.premiumExpiresAtEpochMs || 0);
    if (rowTier && rowPremExp > now) {
      const rank = TIER_RANK[rowTier] || 0;
      if (rank > bestTierRank || (rank === bestTierRank && rowPremExp > bestPremiumExpiry)) {
        bestTier = rowTier;
        bestTierRank = rank;
        bestPremiumExpiry = rowPremExp;
        bestPremiumSource = "REDEEM_CODE";
        restoredAny = true;
      }
    }
    const rowSandboxExp = Number(row.sandboxExpiresAtEpochMs || 0);
    if (row.grantsSandbox === true && rowSandboxExp > now && rowSandboxExp > bestSandboxExpiry) {
      bestSandboxExpiry = rowSandboxExp;
      bestSandboxSource = "REDEEM_CODE";
      restoredAny = true;
    }
  }

  // Verified Gmail subscription continuity across uninstall / re-created accounts
  if (emailSubSnap && emailSubSnap.exists) {
    const sub = emailSubSnap.data() || {};
    const emailTier = String(sub.subscriptionTier || "").toUpperCase();
    const emailPremExp = Number(sub.premiumExpiresAtEpochMs || 0);
    const emailPremStatus = String(sub.premiumStatus || "ACTIVE").toUpperCase();
    const emailPremAuto = Boolean(sub.premiumAutoRenewing);
    const emailPremStillActive =
      sub.isPremium === true &&
      !INACTIVE_SUB_STATUSES.has(emailPremStatus) &&
      (emailPremExp > now || (emailPremAuto && emailPremExp === 0));

    if (emailPremStillActive && emailTier) {
      const rank = TIER_RANK[emailTier] || 0;
      if (rank > bestTierRank || (rank === bestTierRank && emailPremExp > bestPremiumExpiry)) {
        bestTier = emailTier;
        bestTierRank = rank;
        bestPremiumExpiry = emailPremExp > 0 ? emailPremExp : now + ONE_MONTH_MS;
        bestPremiumSource = String(sub.premiumSource || "PLAY_SUBSCRIPTION");
        bestPremiumAutoRenewing = emailPremAuto;
        restoredAny = true;
      }
    }

    const emailSandboxExp = Number(sub.sandboxExpiresAtEpochMs || 0);
    const emailSandboxStatus = String(sub.sandboxStatus || "ACTIVE").toUpperCase();
    const emailSandboxAuto = Boolean(sub.sandboxAutoRenewing);
    const emailSandboxActive =
      sub.sandboxUnlimited === true &&
      !INACTIVE_SUB_STATUSES.has(emailSandboxStatus) &&
      (emailSandboxExp > now || (emailSandboxAuto && emailSandboxExp === 0));

    if (emailSandboxActive && emailSandboxExp > bestSandboxExpiry) {
      bestSandboxExpiry = emailSandboxExp > 0 ? emailSandboxExp : now + ONE_MONTH_MS;
      bestSandboxSource = String(sub.sandboxSource || "PLAY_SUBSCRIPTION");
      bestSandboxAutoRenewing = emailSandboxAuto;
      restoredAny = true;
    }
  }

  const updates: Record<string, unknown> = {
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  };
  if (bestTierRank > 0 && bestPremiumExpiry > now) {
    updates.isPremium = true;
    updates.subscriptionTier = bestTier;
    updates.premiumPurchaseState = "VERIFIED";
    updates.premiumSubscriptionStatus = "ACTIVE";
    updates.premiumSource = bestPremiumSource;
    updates.premiumExpiresAtEpochMs = bestPremiumExpiry;
    updates.premiumAutoRenewing = bestPremiumAutoRenewing;
  }
  if (bestSandboxExpiry > now) {
    updates.sandboxUnlimited = true;
    updates.sandboxPurchaseState = "VERIFIED";
    updates.sandboxSubscriptionStatus = "ACTIVE";
    updates.sandboxSource = bestSandboxSource;
    updates.sandboxExpiresAtEpochMs = bestSandboxExpiry;
    updates.sandboxAutoRenewing = bestSandboxAutoRenewing;
  }
  if (restoredAny) {
    await userRef.update(updates);
  }
  return {
    restored: restoredAny,
    activeTier: bestTierRank > 0 ? bestTier : "FREE",
    sandboxActive: bestSandboxExpiry > now,
    autoRenewing: bestPremiumAutoRenewing || bestSandboxAutoRenewing,
    message: restoredAny
      ? "Active Gmail subscriptions and entitlements restored."
      : "Your entitlements are already up to date.",
  };
});

/**
 * 3A-3. Admin-only Redeem Code Management (Create / Update / Disable / Revoke)
 */
export const adminUpsertRedeemCode = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !email) {
    throw new HttpsError("unauthenticated", "Admin sign-in required.");
  }
  const allowed = await isAuthorizedTeamMember(uid, email, ["REDEEM_CODES_MANAGE", "SYSTEM_SETTINGS"]);
  if (!allowed) {
    throw new HttpsError("permission-denied", "Missing REDEEM_CODES_MANAGE permission.");
  }
  const code = normalizeRedeemCodeServer(request.data?.code);
  if (code.length < 4) {
    throw new HttpsError("invalid-argument", "Code must be at least 4 alphanumeric characters.");
  }
  const grantType = String(request.data?.grantType || "PRO").trim().toUpperCase();
  const validGrants = new Set(["BASIC", "PRO", "MAX", "SANDBOX", "PRO_SANDBOX_BUNDLE", "MAX_SANDBOX_BUNDLE"]);
  if (!validGrants.has(grantType)) {
    throw new HttpsError("invalid-argument", "Unsupported grantType.");
  }
  const durationDays = Math.max(1, Math.min(3650, Number(request.data?.durationDays || 30)));
  const maxRedemptions = Math.max(0, Math.min(1_000_000, Number(request.data?.maxRedemptions || 100)));
  const perUserLimit = Math.max(1, Math.min(10, Number(request.data?.perUserLimit || 1)));
  const active = request.data?.active !== false;
  const status = active ? "ACTIVE" : String(request.data?.status || "DISABLED").toUpperCase();
  const startsAtEpochMs = Math.max(0, Number(request.data?.startsAtEpochMs || 0));
  const expiresAtEpochMs = Math.max(0, Number(request.data?.expiresAtEpochMs || 0));
  const note = String(request.data?.note || "").trim().slice(0, 200);

  const codeRef = db.collection("redeemCodes").doc(code);
  const existing = await codeRef.get();
  await codeRef.set({
    code,
    grantType,
    durationDays,
    maxRedemptions,
    perUserLimit,
    active,
    status,
    startsAtEpochMs,
    expiresAtEpochMs,
    note,
    usedCount: existing.exists ? Number(existing.data()?.usedCount || 0) : 0,
    updatedByUid: uid,
    updatedByEmail: email,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    ...(existing.exists ? {} : { createdAt: admin.firestore.FieldValue.serverTimestamp(), createdByUid: uid }),
  }, { merge: true });

  await db.collection("adminAuditLogs").add({
    adminUid: uid,
    adminEmail: email,
    action: existing.exists ? "UPDATE_REDEEM_CODE" : "CREATE_REDEEM_CODE",
    targetId: code,
    details: `grant=${grantType}, days=${durationDays}, max=${maxRedemptions}, active=${active}`,
    timestampEpochMs: Date.now(),
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  return { success: true, code, status };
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

  const access = await resolveAdminAccess(uid, email);
  if (!access.authorized) {
    const nextFailed = failedAttempts + 1;
    const nextLock = nextFailed >= ADMIN_MAX_FAILED_ATTEMPTS ? now + ADMIN_LOCKOUT_MS : 0;
    await attemptRef.set(
      { uid, failedAttempts: nextFailed, lockedUntilEpochMs: nextLock, lastAttemptEpochMs: now },
      { merge: true }
    );
    throw new HttpsError(
      "permission-denied",
      access.status === "SUSPENDED" || access.status === "REVOKED"
        ? "Your admin access has been suspended or revoked."
        : "You don't have permission to access this section."
    );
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
  const roleLabel = access.isFounderCeo ? "CEO" : access.role;
  await attemptRef.set(
    { uid, failedAttempts: 0, lockedUntilEpochMs: 0, lastAttemptEpochMs: now },
    { merge: true }
  );
  if (access.teamDocRef) {
    await access.teamDocRef.set(
      {
        uid,
        status: "ACTIVE",
        acceptedAtEpochMs: access.status === "INVITED" ? now : undefined,
        lastLoginEpochMs: now,
        updatedAtEpochMs: now,
      },
      { merge: true }
    );
  }
  await db.collection("adminSessions").doc(uid).set({
    uid,
    adminEmail: email,
    active: true,
    isFounderCeo: access.isFounderCeo,
    permissions: access.permissions,
    issuedAtEpochMs: now,
    expiresAtEpochMs,
    role: roleLabel,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  await db.collection("adminAuditLogs").add({
    adminUid: uid,
    actorUid: uid,
    adminEmail: email,
    action: "ADMIN_SESSION_VERIFIED",
    targetId: uid,
    summary: `Server-verified ${roleLabel} session established (30 min TTL).`,
    timestampEpochMs: now,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  return {
    verified: true,
    expiresAtEpochMs,
    role: roleLabel,
    permissions: access.permissions,
    isFounderCeo: access.isFounderCeo,
  };
});

/**
 * 3C. Audited Server-Side Admin Global Config Update
 * Accepts canonical `"SYSTEM_CONFIG"`, `"AI_CONTROL_ACTIVITY"`, `"FEATURES"`, or `"MANAGE_FEATURES"`.
 */
export const updateGlobalAdminConfig = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (
    !uid ||
    !(await isAuthorizedTeamMember(uid, email, [
      "SYSTEM_CONFIG",
      "AI_CONTROL_ACTIVITY",
      "FEATURES",
      "MANAGE_FEATURES",
    ]))
  ) {
    throw new HttpsError("permission-denied", "You don't have permission to access this section.");
  }
  const sessionSnap = await db.collection("adminSessions").doc(uid).get();
  const session = sessionSnap.data();
  if (!session?.active || Number(session?.expiresAtEpochMs || 0) <= Date.now()) {
    throw new HttpsError("permission-denied", "Your session has expired. Please sign in again.");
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
 * 3D. Atomic Promotion Campaign Creation Callable
 * Validates owner-only post/reel ownership, idempotency key, atomic coin deduction
 * (Small=150, Medium=200, Large=250 or admin-configured override), and creates a
 * time-based organic discovery boost campaign.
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
    const userData = userSnap.data() || {};
    if (userData.accountSuspended === true) {
      throw new HttpsError("permission-denied", "Suspended accounts cannot launch promotions.");
    }
    const currentCoins = Math.max(0, Number(userData.coins || 0));
    const hasActiveSandbox = hasActiveSandboxOnUserDoc(userData, nowMs);
    const effectiveCost = hasActiveSandbox ? 0 : cost;
    if (!hasActiveSandbox && currentCoins < effectiveCost) {
      throw new HttpsError("failed-precondition", `Not enough Creator Coins. Need ${cost}, have ${currentCoins}.`);
    }
    // Active Sandbox preserves finite wallet balance completely without mutating or setting Long.MAX_VALUE
    const nextCoins = hasActiveSandbox ? currentCoins : Math.max(0, currentCoins - effectiveCost);
    const totalSpent = Number(userData.totalCoinsSpent || 0) + effectiveCost;

    if (effectiveCost > 0) {
      tx.update(userRef, {
        coins: nextCoins,
        totalCoinsSpent: totalSpent,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    }
    tx.set(promoRef, {
      userId: uid,
      contentId,
      contentType: String(postSnap.data()?.mediaType || "PHOTO"),
      contentCaption: String(postSnap.data()?.caption || "").slice(0, 120),
      contentMediaKey: String(postSnap.data()?.mediaKey || "preset_lifestyle"),
      planId,
      coinsSpent: effectiveCost,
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
      title: hasActiveSandbox ? `Promote (${planId}) • Sandbox` : `Promote (${planId})`,
      category: "PROMOTION",
      amount: -effectiveCost,
      balanceAfter: nextCoins,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    return { alreadyCreated: false, promotionId: promoRef.id, balanceAfter: nextCoins, coveredBySandbox: hasActiveSandbox };
  });

  return result;
});

/**
 * Builds an authenticated Google Play Developer API v3 client using either
 * `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` (inline JSON or file path) or ADC if configured.
 */
function buildAndroidPublisherClient() {
  const rawJson = (process.env.GOOGLE_PLAY_SERVICE_ACCOUNT_JSON || "").trim();
  if (!rawJson && !process.env.GOOGLE_APPLICATION_CREDENTIALS) {
    return null;
  }
  const scopes = ["https://www.googleapis.com/auth/androidpublisher"];
  const auth = rawJson.startsWith("{")
    ? new google.auth.GoogleAuth({
        credentials: JSON.parse(rawJson),
        scopes,
      })
    : new google.auth.GoogleAuth({
        keyFile: rawJson || process.env.GOOGLE_APPLICATION_CREDENTIALS,
        scopes,
      });
  return google.androidpublisher({ version: "v3", auth });
}

function mapPlaySubscriptionState(playState: string): {
  entitled: boolean;
  status: "ACTIVE" | "GRACE_PERIOD" | "CANCELLED" | "EXPIRED";
} {
  switch (playState) {
    case "SUBSCRIPTION_STATE_ACTIVE":
      return { entitled: true, status: "ACTIVE" };
    case "SUBSCRIPTION_STATE_IN_GRACE_PERIOD":
      return { entitled: true, status: "GRACE_PERIOD" };
    case "SUBSCRIPTION_STATE_CANCELED":
      return { entitled: true, status: "CANCELLED" }; // Active until expiryTime
    case "SUBSCRIPTION_STATE_ON_HOLD":
    case "SUBSCRIPTION_STATE_PAUSED":
    case "SUBSCRIPTION_STATE_EXPIRED":
    default:
      return { entitled: false, status: "EXPIRED" };
  }
}

/**
 * 4. Google Play Billing Server-Side Verification & Anti-Fraud Token Binding
 * Verifies Google Play monthly subscriptions (`famegram_basic_monthly`, `famegram_pro_monthly`,
 * `famegram_max_monthly`, `famegram_sandbox_monthly`) directly against Google Play Developer API
 * `purchases.subscriptionsv2.get`, binds each purchase token to a single UID in `purchaseTokens/{sha256}`,
 * acknowledges unacknowledged active subscriptions, and transactionally writes verified entitlements.
 */
export const verifyGooglePlayPurchase = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }

  const productId = String(request.data?.productId || "").trim();
  const rawToken = String(request.data?.purchaseToken || "").trim();
  // Support both raw purchaseToken and legacy "TIER|token" formatting cleanly
  const purchaseToken = rawToken.includes("|") ? rawToken.split("|").slice(1).join("|").trim() : rawToken;

  if (!purchaseToken || !ALLOWED_SUBSCRIPTION_IDS.has(productId)) {
    throw new HttpsError("invalid-argument", "Invalid productId or purchaseToken.");
  }

  const mappedTier = tierForProductId(productId);
  const isSandboxProduct = productId === SANDBOX_MONTHLY_PRODUCT_ID;
  const tokenHash = sha256Hex(purchaseToken);
  const nowMs = Date.now();

  const androidPublisher = buildAndroidPublisherClient();
  if (!androidPublisher) {
    await db.collection("users").doc(uid).collection("billingAudit").add({
      productId,
      mappedTier: mappedTier || "SANDBOX",
      isSandboxProduct,
      tokenHashPrefix: tokenHash.slice(0, 12),
      status: "AWAITING_PLAY_API_CREDENTIALS",
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    throw new HttpsError(
      "failed-precondition",
      "GOOGLE_PLAY_SERVICE_ACCOUNT_JSON is not configured in the Cloud Functions environment."
    );
  }

  let subResponse;
  try {
    const res = await androidPublisher.purchases.subscriptionsv2.get({
      packageName: FAMEGRAM_PACKAGE_NAME,
      token: purchaseToken,
    });
    subResponse = res.data;
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : "Play Developer API verification failed";
    await db.collection("users").doc(uid).collection("billingAudit").add({
      productId,
      mappedTier: mappedTier || "SANDBOX",
      isSandboxProduct,
      tokenHashPrefix: tokenHash.slice(0, 12),
      status: "PLAY_API_ERROR",
      errorSummary: msg.slice(0, 200),
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    throw new HttpsError("unavailable", "Unable to verify subscription with Google Play right now.");
  }

  const lineItems = Array.isArray(subResponse?.lineItems) ? subResponse.lineItems : [];
  const matchedItem = lineItems.find((item) => item.productId === productId) || lineItems[0];
  if (!matchedItem || matchedItem.productId !== productId) {
    throw new HttpsError("permission-denied", "Purchase token does not match the requested FameGram subscription.");
  }

  const playState = String(subResponse?.subscriptionState || "SUBSCRIPTION_STATE_UNSPECIFIED");
  const expiryIso = String(matchedItem.expiryTime || "");
  const expiresAtEpochMs = expiryIso ? Date.parse(expiryIso) : 0;
  const autoRenewing = Boolean(matchedItem.autoRenewingPlan?.autoRenewEnabled);
  const { entitled: stateEntitled, status: mappedStatus } = mapPlaySubscriptionState(playState);
  const isCurrentlyActive = stateEntitled && expiresAtEpochMs > nowMs;

  // Acknowledge active unacknowledged purchases on the server so Google Play doesn't auto-refund after 3 days
  if (isCurrentlyActive && subResponse?.acknowledgementState === "ACKNOWLEDGEMENT_STATE_PENDING") {
    try {
      await androidPublisher.purchases.subscriptions.acknowledge({
        packageName: FAMEGRAM_PACKAGE_NAME,
        subscriptionId: productId,
        token: purchaseToken,
        requestBody: {},
      });
    } catch {
      // Non-fatal; client also acknowledges after purchase
    }
  }

  const tokenRef = db.collection("purchaseTokens").doc(tokenHash);
  const userRef = db.collection("users").doc(uid);
  const auditRef = userRef.collection("billingAudit").doc();

  await db.runTransaction(async (tx) => {
    const tokenSnap = await tx.get(tokenRef);
    const existingOwnerUid = String(tokenSnap.data()?.ownerUid || "");
    if (tokenSnap.exists && existingOwnerUid && existingOwnerUid !== uid) {
      throw new HttpsError(
        "permission-denied",
        "This Google Play purchase token is already bound to another FameGram account."
      );
    }

    tx.set(
      tokenRef,
      {
        ownerUid: uid,
        productId,
        playState,
        expiresAtEpochMs,
        autoRenewing,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      },
      { merge: true }
    );

    if (isSandboxProduct) {
      tx.update(userRef, {
        sandboxUnlimited: isCurrentlyActive,
        sandboxPurchaseState: isCurrentlyActive ? "VERIFIED" : "NONE",
        sandboxSubscriptionStatus: isCurrentlyActive ? mappedStatus : "EXPIRED",
        sandboxSource: "PLAY_SUBSCRIPTION",
        sandboxExpiresAtEpochMs: expiresAtEpochMs,
        sandboxAutoRenewing: autoRenewing,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    } else if (mappedTier) {
      tx.update(userRef, {
        isPremium: isCurrentlyActive,
        subscriptionTier: isCurrentlyActive ? mappedTier : "FREE",
        premiumPurchaseState: isCurrentlyActive ? "VERIFIED" : "NONE",
        premiumSubscriptionStatus: isCurrentlyActive ? mappedStatus : "EXPIRED",
        premiumSource: "PLAY_SUBSCRIPTION",
        premiumExpiresAtEpochMs: expiresAtEpochMs,
        premiumAutoRenewing: autoRenewing,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    }

    tx.set(auditRef, {
      productId,
      mappedTier: mappedTier || "SANDBOX",
      isSandboxProduct,
      playState,
      status: isCurrentlyActive ? "VERIFIED_ACTIVE" : "VERIFIED_EXPIRED",
      expiresAtEpochMs,
      autoRenewing,
      tokenHashPrefix: tokenHash.slice(0, 12),
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  });

  return {
    verified: true,
    active: isCurrentlyActive,
    productId,
    tier: isSandboxProduct ? "SANDBOX" : mappedTier || "FREE",
    status: isCurrentlyActive ? mappedStatus : "EXPIRED",
    expiresAtEpochMs,
    autoRenewing,
  };
});

/**
 * 5. Server-Side Blue Tick Verification Evaluation (Follower Tiers + Rare Gift)
 */
interface VerificationTierRule {
  label: string;
  minFollowers: number;
  maxFollowers: number | null;
  eligible: boolean;
  approvalChancePct: number;
  giftChancePct: number;
}

const VERIFICATION_TIERS: VerificationTierRule[] = [
  { label: "Under 1K Followers", minFollowers: 0, maxFollowers: 999, eligible: false, approvalChancePct: 0, giftChancePct: 0 },
  { label: "1K – 2,999 Followers", minFollowers: 1000, maxFollowers: 2999, eligible: true, approvalChancePct: 2, giftChancePct: 0.25 },
  { label: "3K – 99,999 Followers", minFollowers: 3000, maxFollowers: 99999, eligible: true, approvalChancePct: 5, giftChancePct: 0.5 },
  { label: "100K – 999,999 Followers", minFollowers: 100000, maxFollowers: 999999, eligible: true, approvalChancePct: 20, giftChancePct: 1.0 },
  { label: "1M+ Followers", minFollowers: 1000000, maxFollowers: null, eligible: true, approvalChancePct: 50, giftChancePct: 2.0 },
];

function resolveVerificationTier(followers: number): VerificationTierRule {
  const safe = Math.max(0, followers);
  return (
    VERIFICATION_TIERS.find(
      (t) => safe >= t.minFollowers && (t.maxFollowers === null || safe <= t.maxFollowers)
    ) || VERIFICATION_TIERS[0]
  );
}

async function processVerificationDoc(appId: string, data: FirebaseFirestore.DocumentData) {
  if (data.status !== "PENDING") return;
  const userId = String(data.userId || "").trim();
  const profileId = String(data.profileId || "primary").trim() || "primary";
  if (!userId) return;

  const profileSnap = await db.collection("users").doc(userId).collection("profiles").doc(profileId).get();
  const userSnap = await db.collection("users").doc(userId).get();
  const serverFollowers = Number(
    profileSnap.exists ? profileSnap.data()?.followerCount ?? 0 : userSnap.data()?.followerCount ?? 0
  );
  const tier = resolveVerificationTier(serverFollowers);

  let status = "REJECTED";
  let isVerified = false;
  let isGiftGrant = false;
  let statusReason = "Requires at least 1,000 followers to apply for Blue Tick verification.";

  if (tier.eligible) {
    const giftRoll = Math.random() * 100;
    const roll = Math.random() * 100;
    if (giftRoll < tier.giftChancePct) {
      status = "GIFTED";
      isVerified = true;
      isGiftGrant = true;
      statusReason = `Rare Verification Gift unlocked! FameGram Editorial awarded @${data.username || "creator"} a Blue Tick.`;
    } else if (roll < tier.approvalChancePct) {
      status = "APPROVED";
      isVerified = true;
      statusReason = `Approved under ${tier.label} (${tier.approvalChancePct}% review tier).`;
    } else {
      statusReason = `Not approved in this review cycle (${tier.label}: ${tier.approvalChancePct}% approval odds).`;
    }
  }

  const nowMs = Date.now();
  await db.collection("verificationApplications").doc(appId).set(
    {
      status,
      isGiftGrant,
      statusReason,
      followerCountAtApply: serverFollowers,
      tierLabel: tier.label,
      approvalChancePercent: tier.approvalChancePct,
      reviewedAtEpochMs: nowMs,
    },
    { merge: true }
  );

  if (isVerified) {
    const batch = db.batch();
    const slotRef = db.collection("users").doc(userId).collection("profiles").doc(profileId);
    if (profileSnap.exists) {
      batch.set(slotRef, { verifiedBadge: true, updatedAt: admin.firestore.FieldValue.serverTimestamp() }, { merge: true });
    }
    const activePid = String(userSnap.data()?.activeProfileId || "primary");
    if (activePid === profileId) {
      batch.set(
        db.collection("users").doc(userId),
        { verifiedBadge: true, updatedAt: admin.firestore.FieldValue.serverTimestamp() },
        { merge: true }
      );
    }
    const pubRef = db.collection("public_profiles").doc(`${userId}_${profileId}`);
    batch.set(pubRef, { verifiedBadge: true, updatedAtEpochMs: nowMs }, { merge: true });
    await batch.commit();
  }
}

export const onVerificationApplicationCreated = onDocumentCreated(
  { document: "verificationApplications/{appId}", database: FAMEGRAM_DATABASE_ID },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    await processVerificationDoc(event.params.appId, snap.data());
  }
);

export const evaluateVerificationApplication = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Sign in to apply for verification.");
  }
  const appId = String(request.data?.applicationId || "").trim();
  if (!appId) {
    throw new HttpsError("invalid-argument", "Missing applicationId.");
  }
  const docSnap = await db.collection("verificationApplications").doc(appId).get();
  if (!docSnap.exists) {
    throw new HttpsError("not-found", "Application not found.");
  }
  const data = docSnap.data()!;
  if (data.userId !== uid) {
    throw new HttpsError("permission-denied", "Cannot evaluate another user's application.");
  }
  await processVerificationDoc(appId, data);
  const updated = await db.collection("verificationApplications").doc(appId).get();
  return updated.data();
});

/**
 * 6. Authorized Registered-User Search for Admin Team Selection (Phase 5)
 */
export const searchRegisteredUsersForAdmin = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !(await isAuthorizedTeamMember(uid, email, ["TEAM_VIEW", "TEAM_INVITE", "USERS_VIEW"]))) {
    throw new HttpsError("permission-denied", "You don't have permission to access this section.");
  }
  const q = String(request.data?.query || "").trim().toLowerCase();
  const results: Array<{
    uid: string;
    email: string;
    displayName: string;
    username: string;
    existingAdminRole: string;
  }> = [];
  const seenUids = new Set<string>();

  if (q.includes("@") && q.includes(".")) {
    try {
      const authUser = await admin.auth().getUserByEmail(q);
      const userSnap = await db.collection("users").doc(authUser.uid).get();
      const teamSnap = await db.collection("adminTeam").doc(authUser.uid).get();
      const userData = userSnap.data() || {};
      const teamData = teamSnap.exists ? teamSnap.data() || {} : {};
      seenUids.add(authUser.uid);
      results.push({
        uid: authUser.uid,
        email: (authUser.email || q).toLowerCase(),
        displayName: String(userData.displayName || authUser.displayName || "Creator"),
        username: String(userData.username || ""),
        existingAdminRole: teamData.active ? String(teamData.rolePreset || "") : "",
      });
    } catch {
      // Fall through to Firestore user scan
    }
  }

  const usersSnap = await db.collection("users").limit(120).get();
  const teamSnap = await db.collection("adminTeam").get();
  const activeRoleByUid = new Map<string, string>();
  teamSnap.docs.forEach((doc) => {
    const d = doc.data();
    if (d.active === true) {
      activeRoleByUid.set(doc.id, String(d.rolePreset || ""));
    }
  });

  for (const doc of usersSnap.docs) {
    if (seenUids.has(doc.id)) continue;
    const d = doc.data() || {};
    const userEmail = String(d.emailLower || d.email || "").toLowerCase();
    const displayName = String(d.displayName || "Creator");
    const username = String(d.username || "");
    if (
      !q ||
      userEmail.includes(q) ||
      username.toLowerCase().includes(q) ||
      displayName.toLowerCase().includes(q) ||
      doc.id.toLowerCase().includes(q)
    ) {
      seenUids.add(doc.id);
      results.push({
        uid: doc.id,
        email: userEmail,
        displayName,
        username,
        existingAdminRole: activeRoleByUid.get(doc.id) || "",
      });
    }
    if (results.length >= 25) break;
  }

  return { users: results };
});

/**
 * Helper to dispatch real admin invitation emails ONLY when an email delivery webhook
 * (`ADMIN_EMAIL_WEBHOOK_URL`) is explicitly configured via environment variables.
 * Never falsely reports "SENT" when unconfigured.
 */
async function trySendAdminEmailViaWebhook(payload: {
  toEmail: string;
  subject: string;
  roleTitle: string;
  invitedByEmail: string;
  activationCode: string;
  passwordResetLink?: string;
}): Promise<{ status: "SENT" | "NOT_CONFIGURED" | "FAILED"; note: string }> {
  const webhookUrl = (process.env.ADMIN_EMAIL_WEBHOOK_URL || "").trim();
  if (!webhookUrl) {
    return {
      status: "NOT_CONFIGURED",
      note: "Automated email delivery is not configured on this server. Share the one-time activation code securely or have the teammate sign in with their verified Google account in Team / Admin Login.",
    };
  }
  try {
    const authToken = (process.env.ADMIN_EMAIL_WEBHOOK_TOKEN || "").trim();
    const headers: Record<string, string> = { "Content-Type": "application/json" };
    if (authToken) headers.Authorization = `Bearer ${authToken}`;
    const res = await fetch(webhookUrl, {
      method: "POST",
      headers,
      body: JSON.stringify(payload),
    });
    if (!res.ok) {
      return {
        status: "FAILED",
        note: `Email provider rejected dispatch (HTTP ${res.status}). Share the activation code securely or retry.`,
      };
    }
    return {
      status: "SENT",
      note: `Invitation email dispatched to ${payload.toEmail}.`,
    };
  } catch {
    return {
      status: "FAILED",
      note: "Email provider could not be reached. Share the one-time activation code securely.",
    };
  }
}

/**
 * 7. Invite or Update Admin Team Member (FameGram 7.1 — Strict RBAC, No Privilege Escalation, Honest Email Status)
 *
 * Security invariants:
 * - Strictly separates `TEAM_INVITE` (creating a new invite at a strictly lower role preset)
 *   from `TEAM_EDIT_ROLES` / `TEAM_ASSIGN_PERMS` (editing an existing member or assigning custom permissions).
 * - Non-Founder admins can NEVER invite/modify CEO or any equal/higher-ranked role, nor grant permissions they lack.
 * - Supports email-bound invitations even before the teammate has created a public creator profile.
 * - Generates a salted hashed one-time invitation code (`adminInvitations/{hash}`) with 72h expiry;
 *   never stores plaintext passwords and never falsely claims an email was sent.
 */
export const inviteOrUpdateAdminTeamMember = onCall(async (request) => {
  const actorUid = request.auth?.uid;
  const actorEmail = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!actorUid || !actorEmail) {
    throw new HttpsError("unauthenticated", "Sign in required.");
  }
  const actorAccess = await resolveAdminAccess(actorUid, actorEmail);
  if (!actorAccess.authorized) {
    throw new HttpsError("permission-denied", "You don't have permission to access this section.");
  }
  const actorPermSet = normalizeAdminPermissionsServer(actorAccess.permissions);
  const canInvite = actorAccess.isFounderCeo || actorPermSet.has("ALL") || actorPermSet.has("TEAM_INVITE");
  const canEditRoles = actorAccess.isFounderCeo || actorPermSet.has("ALL") ||
    actorPermSet.has("TEAM_EDIT_ROLES") || actorPermSet.has("TEAM_ASSIGN_PERMS");

  const targetUid = String(request.data?.targetUid || "").trim();
  const targetEmailInput = String(request.data?.email || "").trim().toLowerCase();
  const rolePreset = String(request.data?.rolePreset || "ADMIN").trim().toUpperCase();
  const customRoleName = String(request.data?.customRoleName || "").trim().slice(0, 48);
  const rawPermissions: string[] = Array.isArray(request.data?.permissions)
    ? request.data.permissions.map((p: unknown) => String(p).trim().toUpperCase()).filter(Boolean)
    : [];
  const sendPasswordSetupEmail = Boolean(request.data?.generatePasswordSetupLink || request.data?.sendPasswordSetupEmail);

  if (!VALID_ADMIN_ROLES.has(rolePreset)) {
    throw new HttpsError("invalid-argument", "Invalid admin role.");
  }
  if ((rolePreset === "CEO" || rolePreset === "FOUNDER_CEO") && !actorAccess.isFounderCeo) {
    throw new HttpsError("permission-denied", "Only the Founder CEO can assign the CEO role.");
  }
  const targetRank = ROLE_RANK[rolePreset] ?? 20;
  if (!actorAccess.isFounderCeo && targetRank >= actorAccess.rank) {
    throw new HttpsError("permission-denied", "Cannot assign a role equal to or higher than your own rank.");
  }

  // Resolve Firebase Auth account (or email-bound pre-profile invitation if permitted)
  let authUser: admin.auth.UserRecord | null = null;
  try {
    authUser = targetUid
      ? await admin.auth().getUser(targetUid)
      : (targetEmailInput ? await admin.auth().getUserByEmail(targetEmailInput) : null);
  } catch {
    authUser = null;
  }

  const verifiedUid = authUser?.uid || (targetUid || `pending_${sha256Hex(targetEmailInput).slice(0, 20)}`);
  const verifiedEmail = (authUser?.email || targetEmailInput).trim().toLowerCase();
  if (!verifiedEmail || !verifiedEmail.includes("@")) {
    throw new HttpsError("invalid-argument", "A valid email address is required for admin invitations.");
  }

  const targetOwnership = await isFounderOrBackupOwner(verifiedUid, verifiedEmail);
  if ((targetOwnership.isFounder || targetOwnership.isBackupOwner) && !actorAccess.isFounderCeo) {
    throw new HttpsError("permission-denied", "Founder and Backup Owner records are protected.");
  }

  const teamRef = db.collection("adminTeam").doc(verifiedUid);
  const existingSnap = await teamRef.get();
  const isUpdate = existingSnap.exists;

  // Strict separation: updating an existing member or custom permissions requires TEAM_EDIT_ROLES / TEAM_ASSIGN_PERMS
  if (isUpdate) {
    if (!canEditRoles) {
      throw new HttpsError(
        "permission-denied",
        "Editing existing admin roles or permissions requires TEAM_EDIT_ROLES (invite-only admins cannot escalate or edit roles)."
      );
    }
    const existingRole = String(existingSnap.data()?.rolePreset || "ADMIN").toUpperCase();
    const existingRank = ROLE_RANK[existingRole] ?? 20;
    if ((existingRole === "CEO" || existingRole === "FOUNDER_CEO") && !actorAccess.isFounderCeo) {
      throw new HttpsError("permission-denied", "Only the Founder CEO can modify a CEO record.");
    }
    if (!actorAccess.isFounderCeo && existingRank >= actorAccess.rank) {
      throw new HttpsError("permission-denied", "Cannot modify an admin with equal or higher privilege rank.");
    }
  } else {
    if (!canInvite && !canEditRoles) {
      throw new HttpsError("permission-denied", "Missing TEAM_INVITE permission.");
    }
  }

  // Determine effective permissions cleanly; invite-only admins strictly get the role's preset permissions
  let effectivePerms: string[];
  if (rolePreset === "CEO" || rolePreset === "FOUNDER_CEO") {
    effectivePerms = ["ALL"];
  } else if (!canEditRoles) {
    // Invite-only admin cannot craft custom elevated permission lists
    effectivePerms = ROLE_DEFAULT_PERMISSIONS[rolePreset] || ["DASHBOARD_VIEW"];
  } else {
    const normalized = Array.from(normalizeAdminPermissionsServer(rawPermissions));
    effectivePerms = normalized.length > 0
      ? normalized
      : (ROLE_DEFAULT_PERMISSIONS[rolePreset] || ["DASHBOARD_VIEW"]);
  }

  // Prevent privilege escalation: non-Founder cannot grant permissions they do not hold themselves
  if (!actorAccess.isFounderCeo) {
    if (effectivePerms.includes("FOUNDER_RECOVERY_MANAGE") || effectivePerms.includes("ALL")) {
      throw new HttpsError("permission-denied", "Cannot grant Founder-level permissions.");
    }
    if (!actorPermSet.has("ALL")) {
      const escalated = effectivePerms.filter((p) => !actorPermSet.has(p));
      if (escalated.length > 0) {
        throw new HttpsError(
          "permission-denied",
          `Cannot grant permissions you do not hold: ${escalated.slice(0, 5).join(", ")}.`
        );
      }
    }
  }

  const nowMs = Date.now();
  const prevStatus = existingSnap.exists ? String(existingSnap.data()?.status || "INVITED") : "INVITED";
  const nextStatus = prevStatus === "ACTIVE" ? "ACTIVE" : "INVITED";
  const displayName = String(request.data?.displayName || authUser?.displayName || verifiedEmail.split("@")[0]).slice(0, 60);
  const username = String(request.data?.username || "").slice(0, 40);

  // Generate high-entropy one-time invitation activation code (72h TTL) for new/pending invitations
  let oneTimeActivationCode = "";
  let passwordResetLink: string | undefined;
  if (!isUpdate || nextStatus === "INVITED") {
    const rawHex = crypto.randomBytes(8).toString("hex").toUpperCase();
    oneTimeActivationCode = `ADM-${rawHex.slice(0, 4)}-${rawHex.slice(4, 8)}-${rawHex.slice(8, 12)}`;
    const codeHash = sha256Hex(oneTimeActivationCode);
    await db.collection("adminInvitations").doc(codeHash).set({
      codeHash,
      targetUid: verifiedUid,
      email: verifiedEmail,
      rolePreset,
      invitedByUid: actorUid,
      invitedByEmail: actorEmail,
      used: false,
      expiresAtEpochMs: nowMs + 72 * 60 * 60 * 1000,
      createdAtEpochMs: nowMs,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  }

  if (sendPasswordSetupEmail && authUser) {
    try {
      passwordResetLink = await admin.auth().generatePasswordResetLink(verifiedEmail);
    } catch {
      passwordResetLink = undefined;
    }
  }

  const emailDispatch = await trySendAdminEmailViaWebhook({
    toEmail: verifiedEmail,
    subject: `FameGram Admin Invitation (${customRoleName || rolePreset})`,
    roleTitle: customRoleName || rolePreset,
    invitedByEmail: actorEmail,
    activationCode: oneTimeActivationCode,
    passwordResetLink,
  });

  await teamRef.set(
    {
      uid: verifiedUid,
      email: verifiedEmail,
      displayName,
      username,
      rolePreset,
      roleId: rolePreset,
      roleTitle: customRoleName || rolePreset,
      customRole: rolePreset === "CUSTOM" || customRoleName.length > 0,
      customRoleName,
      permissions: effectivePerms,
      active: true,
      status: nextStatus,
      emailDeliveryStatus: emailDispatch.status,
      addedByEmail: actorEmail,
      invitedByUid: actorUid,
      invitedByEmail: actorEmail,
      invitedAtEpochMs: existingSnap.exists
        ? Number(existingSnap.data()?.invitedAtEpochMs || existingSnap.data()?.createdAtEpochMs || nowMs)
        : nowMs,
      createdAtEpochMs: existingSnap.exists
        ? Number(existingSnap.data()?.createdAtEpochMs || nowMs)
        : nowMs,
      updatedAtEpochMs: nowMs,
      revokedByEmail: "",
    },
    { merge: true }
  );

  await db.collection("adminAuditLogs").add({
    adminUid: actorUid,
    actorUid,
    adminEmail: actorEmail,
    action: isUpdate ? "TEAM_MEMBER_UPDATED" : "TEAM_MEMBER_INVITED",
    targetId: verifiedUid,
    summary: `${isUpdate ? "Updated" : "Invited"} ${verifiedEmail} as ${customRoleName || rolePreset} (${effectivePerms.length} perms, email=${emailDispatch.status}).`,
    timestampEpochMs: nowMs,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  return {
    ok: true,
    uid: verifiedUid,
    email: verifiedEmail,
    status: nextStatus,
    emailDeliveryStatus: emailDispatch.status,
    emailDeliveryNote: emailDispatch.note,
    oneTimeActivationCode,
    passwordSetupLinkGenerated: Boolean(passwordResetLink && emailDispatch.status === "SENT"),
  };
});

/**
 * 7B. Dedicated Admin Login & Email-Bound Invitation Activation (No Public Creator Profile Required)
 */
export const activateAdminInvitation = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !email) {
    throw new HttpsError("unauthenticated", "Sign in with your verified Google admin email first.");
  }
  const nowMs = Date.now();
  const rawCode = String(request.data?.activationCode || "").trim().toUpperCase().replace(/\s+/g, "");

  // Allow either code-verified activation OR matching active/invited adminTeam record by UID/email
  let matchedTeamDoc: FirebaseFirestore.DocumentSnapshot | null = null;

  if (rawCode) {
    const hash = sha256Hex(rawCode);
    const invRef = db.collection("adminInvitations").doc(hash);
    const invSnap = await invRef.get();
    if (!invSnap.exists) {
      throw new HttpsError("invalid-argument", "Invalid admin invitation code.");
    }
    const inv = invSnap.data() || {};
    if (inv.used === true) {
      throw new HttpsError("failed-precondition", "This invitation code has already been used.");
    }
    if (Number(inv.expiresAtEpochMs || 0) > 0 && Number(inv.expiresAtEpochMs) < nowMs) {
      throw new HttpsError("failed-precondition", "This invitation code has expired. Request a new invitation.");
    }
    if (String(inv.email || "").trim().toLowerCase() !== email) {
      throw new HttpsError("permission-denied", "This invitation code is bound to a different email address.");
    }
    const oldDocId = String(inv.targetUid || "");
    const oldSnap = oldDocId ? await db.collection("adminTeam").doc(oldDocId).get() : null;
    if (oldSnap && oldSnap.exists && oldDocId !== uid) {
      // Migrate pre-profile email-bound record onto the teammate's real Firebase Auth UID
      await db.collection("adminTeam").doc(uid).set({
        ...(oldSnap.data() || {}),
        uid,
        email,
        status: "ACTIVE",
        active: true,
        acceptedAtEpochMs: nowMs,
        lastLoginEpochMs: nowMs,
        updatedAtEpochMs: nowMs,
      }, { merge: true });
      await oldSnap.ref.delete().catch(() => undefined);
    }
    await invRef.update({ used: true, usedByUid: uid, usedAtEpochMs: nowMs });
  }

  const ownership = await isFounderOrBackupOwner(uid, email);
  if (ownership.isFounder) {
    await db.collection("adminSessions").doc(uid).set({
      uid,
      adminEmail: email,
      role: "CEO",
      permissions: ["ALL"],
      isFounderCeo: true,
      active: true,
      issuedAtEpochMs: nowMs,
      expiresAtEpochMs: nowMs + 30 * 60 * 1000,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    return {
      authorized: true,
      role: "CEO",
      isFounderCeo: true,
      permissions: ["ALL"],
      expiresAtEpochMs: nowMs + 30 * 60 * 1000,
      message: "Founder CEO admin session verified.",
    };
  }

  const byUidSnap = await db.collection("adminTeam").doc(uid).get();
  if (byUidSnap.exists) {
    matchedTeamDoc = byUidSnap;
  } else {
    const byEmailSnap = await db.collection("adminTeam")
      .where("email", "==", email)
      .where("active", "==", true)
      .limit(1)
      .get();
    if (!byEmailSnap.empty) {
      const legacy = byEmailSnap.docs[0];
      await db.collection("adminTeam").doc(uid).set({
        ...(legacy.data() || {}),
        uid,
        email,
        status: "ACTIVE",
        active: true,
        acceptedAtEpochMs: nowMs,
        lastLoginEpochMs: nowMs,
        updatedAtEpochMs: nowMs,
      }, { merge: true });
      if (legacy.id !== uid) {
        await legacy.ref.delete().catch(() => undefined);
      }
      matchedTeamDoc = await db.collection("adminTeam").doc(uid).get();
    }
  }

  if (!matchedTeamDoc || !matchedTeamDoc.exists) {
    throw new HttpsError("permission-denied", "No active admin assignment or invitation found for this email.");
  }
  const data = matchedTeamDoc.data() || {};
  const st = String(data.status || "").toUpperCase();
  if (data.active !== true || (st !== "ACTIVE" && st !== "INVITED")) {
    throw new HttpsError("permission-denied", `Admin access is ${st || "inactive"}.`);
  }

  const role = String(data.rolePreset || "ADMIN").toUpperCase();
  const perms = Array.from(normalizeAdminPermissionsServer(data.permissions));
  await db.collection("adminTeam").doc(uid).set({
    status: "ACTIVE",
    active: true,
    acceptedAtEpochMs: Number(data.acceptedAtEpochMs || nowMs),
    lastLoginEpochMs: nowMs,
    updatedAtEpochMs: nowMs,
  }, { merge: true });

  const expiresAtEpochMs = nowMs + 30 * 60 * 1000;
  await db.collection("adminSessions").doc(uid).set({
    uid,
    adminEmail: email,
    role,
    permissions: perms,
    isFounderCeo: false,
    active: true,
    issuedAtEpochMs: nowMs,
    expiresAtEpochMs,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  await db.collection("adminAuditLogs").add({
    adminUid: uid,
    actorUid: uid,
    adminEmail: email,
    action: "ADMIN_DEDICATED_LOGIN",
    targetId: uid,
    summary: `${email} verified dedicated admin session (${role}).`,
    timestampEpochMs: nowMs,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  return {
    authorized: true,
    role,
    isFounderCeo: false,
    permissions: perms,
    expiresAtEpochMs,
    message: `Dedicated ${role} session active.`,
  };
});

/**
 * 7C. Revoke Admin Member Sessions & Refresh Tokens
 */
export const revokeAdminMemberSessions = onCall(async (request) => {
  const actorUid = request.auth?.uid;
  const actorEmail = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!actorUid || !actorEmail) throw new HttpsError("unauthenticated", "Sign in required.");
  const actorAccess = await resolveAdminAccess(actorUid, actorEmail, ["TEAM_REVOKE"]);
  if (!actorAccess.authorized) {
    throw new HttpsError("permission-denied", "Missing TEAM_REVOKE permission.");
  }
  const targetUid = String(request.data?.targetUid || "").trim();
  if (!targetUid) throw new HttpsError("invalid-argument", "targetUid is required.");
  const targetSnap = await db.collection("adminTeam").doc(targetUid).get();
  const targetEmail = String(targetSnap.data()?.email || "").trim().toLowerCase();
  const targetOwnership = await isFounderOrBackupOwner(targetUid, targetEmail);
  if ((targetOwnership.isFounder || targetOwnership.isBackupOwner) && !actorAccess.isFounderCeo) {
    throw new HttpsError("permission-denied", "Cannot revoke Founder or Backup Owner sessions.");
  }
  await db.collection("adminSessions").doc(targetUid).delete().catch(() => undefined);
  await admin.auth().revokeRefreshTokens(targetUid).catch(() => undefined);
  await db.collection("adminAuditLogs").add({
    adminUid: actorUid,
    actorUid,
    adminEmail: actorEmail,
    action: "ADMIN_SESSIONS_REVOKED",
    targetId: targetUid,
    summary: `Revoked active admin sessions & tokens for ${targetEmail || targetUid}.`,
    timestampEpochMs: Date.now(),
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  return { ok: true };
});

/**
 * 8. Accept Own Pending Admin Invitation
 */
export const acceptAdminInvitation = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !email) {
    throw new HttpsError("unauthenticated", "Sign in required.");
  }
  const teamRef = db.collection("adminTeam").doc(uid);
  const snap = await teamRef.get();
  if (!snap.exists) {
    throw new HttpsError("permission-denied", "No pending admin invitation found for this account.");
  }
  const data = snap.data() || {};
  if (data.active !== true || String(data.email || "").trim().toLowerCase() !== email) {
    throw new HttpsError("permission-denied", "Admin invitation is no longer active.");
  }
  const nowMs = Date.now();
  await teamRef.set(
    {
      status: "ACTIVE",
      acceptedAtEpochMs: nowMs,
      updatedAtEpochMs: nowMs,
    },
    { merge: true }
  );
  await db.collection("adminAuditLogs").add({
    adminUid: uid,
    actorUid: uid,
    adminEmail: email,
    action: "TEAM_INVITATION_ACCEPTED",
    targetId: uid,
    summary: `${email} accepted ${String(data.rolePreset || "ADMIN")} invitation.`,
    timestampEpochMs: nowMs,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  return { ok: true, status: "ACTIVE" };
});

/**
 * 9. Suspend, Revoke, or Reactivate Admin Team Member
 */
export const revokeOrSuspendAdminMember = onCall(async (request) => {
  const actorUid = request.auth?.uid;
  const actorEmail = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!actorUid || !actorEmail) {
    throw new HttpsError("unauthenticated", "Sign in required.");
  }
  const actorAccess = await resolveAdminAccess(actorUid, actorEmail, ["TEAM_REVOKE"]);
  if (!actorAccess.authorized) {
    throw new HttpsError("permission-denied", "You don't have permission to access this section.");
  }
  const targetUid = String(request.data?.targetUid || "").trim();
  const mode = String(request.data?.mode || "REVOKE").trim().toUpperCase(); // REVOKE | SUSPEND | REACTIVATE
  if (!targetUid || !["REVOKE", "SUSPEND", "REACTIVATE"].includes(mode)) {
    throw new HttpsError("invalid-argument", "Valid targetUid and mode (REVOKE, SUSPEND, REACTIVATE) required.");
  }
  const teamRef = db.collection("adminTeam").doc(targetUid);
  const snap = await teamRef.get();
  if (!snap.exists) {
    throw new HttpsError("not-found", "Team member record not found.");
  }
  const targetData = snap.data() || {};
  const targetEmail = String(targetData.email || "").trim().toLowerCase();
  if (FOUNDER_CEO_EMAILS.has(targetEmail) || (String(targetData.rolePreset || "") === "CEO" && !actorAccess.isFounderCeo)) {
    throw new HttpsError("permission-denied", "Cannot suspend or revoke the Founder CEO.");
  }
  const nowMs = Date.now();
  const isReactivate = mode === "REACTIVATE";
  await teamRef.set(
    {
      active: isReactivate,
      status: isReactivate ? "ACTIVE" : mode === "SUSPEND" ? "SUSPENDED" : "REVOKED",
      revokedByEmail: isReactivate ? "" : actorEmail,
      updatedAtEpochMs: nowMs,
    },
    { merge: true }
  );
  if (!isReactivate) {
    await db.collection("adminSessions").doc(targetUid).delete().catch(() => undefined);
  }
  await db.collection("adminAuditLogs").add({
    adminUid: actorUid,
    actorUid,
    adminEmail: actorEmail,
    action: isReactivate ? "TEAM_MEMBER_REACTIVATED" : mode === "SUSPEND" ? "TEAM_MEMBER_SUSPENDED" : "TEAM_MEMBER_REVOKED",
    targetId: targetUid,
    summary: `${mode} applied to ${targetEmail} by ${actorEmail}.`,
    timestampEpochMs: nowMs,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  return { ok: true, mode };
});

/**
 * 10. Fast & Complete Account Deletion Orchestrator (Phase 7 — Idempotent, Paginated, Retryable)
 */
const USER_DELETABLE_SUBCOLLECTIONS = [
  "chats",
  "groupChats",
  "liveSessions",
  "profiles",
  "posts",
  "stories",
  "followers",
  "sponsorships",
  "collaborations",
  "transactions",
  "notifications",
  "fcmTokens",
  "preferences",
  "calls",
  "moderationAppeals",
  "promotions",
  "aiCharacterMemory",
  "redeemedCodes",
];

async function deleteCollectionPaginated(
  colRef: FirebaseFirestore.CollectionReference,
  nestedSubcollection?: string
): Promise<number> {
  let deleted = 0;
  while (true) {
    const snap = await colRef.limit(150).get();
    if (snap.empty) break;
    if (nestedSubcollection) {
      for (const doc of snap.docs) {
        await deleteCollectionPaginated(doc.ref.collection(nestedSubcollection));
      }
    }
    const batch = db.batch();
    snap.docs.forEach((doc) => batch.delete(doc.ref));
    await batch.commit();
    deleted += snap.size;
    if (snap.size < 150) break;
  }
  return deleted;
}

async function executeAccountDeletionWorkflow(uid: string, email: string): Promise<void> {
  const reqRef = db.collection("accountDeletionRequests").doc(uid);
  const userRef = db.collection("users").doc(uid);
  const nowMs = Date.now();

  try {
    await reqRef.set(
      {
        uid,
        status: "CLEANING_DATA",
        updatedAtEpochMs: nowMs,
        errorMessage: "",
      },
      { merge: true }
    );

    // 1. Paginated deletion of all user subcollections (preserving billingAudit for legal/billing integrity)
    for (const sub of USER_DELETABLE_SUBCOLLECTIONS) {
      const nested =
        sub === "chats" || sub === "groupChats"
          ? "messages"
          : sub === "liveSessions"
          ? "chat"
          : undefined;
      await deleteCollectionPaginated(userRef.collection(sub), nested);
    }

    // 2. Delete user-owned public_profiles, verificationApplications, account_archives, admin sessions
    const pubSnap = await db.collection("public_profiles").where("ownerUserId", "==", uid).get();
    if (!pubSnap.empty) {
      const batch = db.batch();
      pubSnap.docs.forEach((d) => batch.delete(d.ref));
      await batch.commit();
    }

    const verSnap = await db.collection("verificationApplications").where("userId", "==", uid).get();
    if (!verSnap.empty) {
      const batch = db.batch();
      verSnap.docs.forEach((d) => batch.delete(d.ref));
      await batch.commit();
    }

    if (email) {
      const emailHash = sha256Hex(email.trim().toLowerCase());
      await db.collection("account_archives").doc(emailHash).delete().catch(() => undefined);
    }

    // 3. Remove user membership from shared communities WITHOUT destroying other users' shared communities
    const memberCommunities = await db
      .collection("communities")
      .where("memberUids", "array-contains", uid)
      .limit(200)
      .get();
    for (const cDoc of memberCommunities.docs) {
      const data = cDoc.data() || {};
      const members: string[] = Array.isArray(data.memberUids) ? data.memberUids : [];
      const nextMembers = members.filter((m) => m !== uid);
      if (data.ownerUid === uid && nextMembers.length === 0) {
        await deleteCollectionPaginated(cDoc.ref.collection("posts"));
        await cDoc.ref.delete();
      } else {
        await cDoc.ref.update({
          memberUids: nextMembers,
          memberCount: Math.max(0, nextMembers.length),
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
      }
    }

    await db.collection("adminSessions").doc(uid).delete().catch(() => undefined);
    await db.collection("adminAccessState").doc(uid).delete().catch(() => undefined);
    await userRef.delete().catch(() => undefined);

    // 4. Clean any Storage media under users/{uid}/ if a default bucket is configured
    await reqRef.set(
      { status: "CLEANING_MEDIA", updatedAtEpochMs: Date.now() },
      { merge: true }
    );
    try {
      const bucket = admin.storage().bucket();
      if (bucket && bucket.name) {
        await bucket.deleteFiles({ prefix: `users/${uid}/` }).catch(() => undefined);
      }
    } catch {
      // Storage bucket optional in this environment
    }

    // 5. Remove Firebase Auth account
    await reqRef.set(
      { status: "AUTHENTICATION_REMOVAL", updatedAtEpochMs: Date.now() },
      { merge: true }
    );
    await admin.auth().deleteUser(uid).catch((err: { code?: string }) => {
      if (err?.code !== "auth/user-not-found") {
        throw err;
      }
    });

    await reqRef.set(
      {
        status: "COMPLETED",
        completedAtEpochMs: Date.now(),
        updatedAtEpochMs: Date.now(),
        errorMessage: "",
      },
      { merge: true }
    );
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : "Account deletion cleanup error";
    await reqRef.set(
      {
        status: "FAILED_REQUIRES_RETRY",
        errorMessage: msg.slice(0, 240),
        updatedAtEpochMs: Date.now(),
      },
      { merge: true }
    );
  }
}

export const requestAccountDeletion = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid) {
    throw new HttpsError("unauthenticated", "Your session has expired. Please sign in again.");
  }
  const nowMs = Date.now();
  // Enforcement ban & suspension guard: suspended accounts cannot self-delete to evade a ban
  const userSnap = await db.collection("users").doc(uid).get();
  if (userSnap.exists && userSnap.data()?.accountSuspended === true) {
    throw new HttpsError(
      "permission-denied",
      "Suspended accounts cannot be self-deleted while an enforcement action is active."
    );
  }
  if (email) {
    const banSnap = await db.collection("enforcementBans").doc(sha256Hex(email)).get();
    if (banSnap.exists) {
      const banData = banSnap.data() || {};
      const banActive = banData.active === true &&
        (Number(banData.expiresAtEpochMs || 0) === 0 || Number(banData.expiresAtEpochMs || 0) > nowMs);
      if (banActive) {
        throw new HttpsError(
          "permission-denied",
          "Accounts with an active enforcement suspension cannot be deleted to bypass moderation."
        );
      }
    }
  }

  const backupCreated = Boolean(request.data?.backupCreated);
  const reqRef = db.collection("accountDeletionRequests").doc(uid);
  const existing = await reqRef.get();
  const currentStatus = String(existing.data()?.status || "");
  if (
    currentStatus === "DELETION_PENDING" ||
    currentStatus === "CLEANING_DATA" ||
    currentStatus === "CLEANING_MEDIA" ||
    currentStatus === "AUTHENTICATION_REMOVAL"
  ) {
    return { status: currentStatus, message: "Your account deletion is being processed." };
  }

  await reqRef.set(
    {
      uid,
      emailHash: email ? sha256Hex(email) : "",
      status: "DELETION_PENDING",
      backupCreated,
      requestedAtEpochMs: existing.exists
        ? Number(existing.data()?.requestedAtEpochMs || nowMs)
        : nowMs,
      updatedAtEpochMs: nowMs,
      errorMessage: "",
    },
    { merge: true }
  );

  await db
    .collection("users")
    .doc(uid)
    .set(
      {
        accountDeletionStatus: "DELETION_PENDING",
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      },
      { merge: true }
    )
    .catch(() => undefined);

  await executeAccountDeletionWorkflow(uid, email);
  const finalSnap = await reqRef.get();
  return {
    status: String(finalSnap.data()?.status || "COMPLETED"),
    message: "Your account deletion is being processed.",
  };
});

export const onAccountDeletionRequested = onDocumentCreated(
  {
    document: "accountDeletionRequests/{uid}",
    database: FAMEGRAM_DATABASE_ID,
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const data = snap.data() || {};
    const status = String(data.status || "");
    if (status !== "DELETION_PENDING") return;
    const uid = event.params.uid;
    let email = "";
    try {
      const userRecord = await admin.auth().getUser(uid);
      email = String(userRecord.email || "").trim().toLowerCase();
    } catch {
      email = "";
    }
    await executeAccountDeletionWorkflow(uid, email);
  }
);

/**
 * 10B. Check Account Enforcement / Suspension Status (Blocks Suspension Re-Registration Bypass)
 */
export const checkAccountEnforcementStatus = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid) {
    throw new HttpsError("unauthenticated", "Sign in required.");
  }
  const nowMs = Date.now();
  const userSnap = await db.collection("users").doc(uid).get();
  const userData = userSnap.exists ? userSnap.data() || {} : {};
  let suspended = userData.accountSuspended === true;
  let reason = String(userData.suspensionReason || "");
  let expiresAtEpochMs = Number(userData.suspensionExpiresAtEpochMs || 0);

  // Auto-expire elapsed temporary suspension cleanly
  if (suspended && expiresAtEpochMs > 0 && expiresAtEpochMs <= nowMs) {
    await db.collection("users").doc(uid).set({
      accountSuspended: false,
      suspensionReason: "",
      suspensionExpiresAtEpochMs: 0,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    }, { merge: true }).catch(() => undefined);
    if (email) {
      await db.collection("enforcementBans").doc(sha256Hex(email)).set({
        active: false,
        restoredAtEpochMs: nowMs,
      }, { merge: true }).catch(() => undefined);
    }
    suspended = false;
    reason = "";
    expiresAtEpochMs = 0;
  }

  if (!suspended && email) {
    const banSnap = await db.collection("enforcementBans").doc(sha256Hex(email)).get();
    if (banSnap.exists) {
      const ban = banSnap.data() || {};
      const banExpiry = Number(ban.expiresAtEpochMs || 0);
      if (ban.active === true && (banExpiry === 0 || banExpiry > nowMs)) {
        suspended = true;
        reason = String(ban.reason || "Suspended by FameGram administration.");
        expiresAtEpochMs = banExpiry;
        // Propagate enforcement ban onto the newly created UID to prevent bypass
        if (userSnap.exists) {
          await db.collection("users").doc(uid).set({
            accountSuspended: true,
            suspensionReason: reason,
            suspensionExpiresAtEpochMs: banExpiry,
            updatedAt: admin.firestore.FieldValue.serverTimestamp(),
          }, { merge: true }).catch(() => undefined);
        }
      }
    }
  }

  return {
    isSuspended: suspended,
    reason,
    expiresAtEpochMs,
    isPermanent: suspended && expiresAtEpochMs <= 0,
  };
});

/**
 * 11. Real Backend Admin System Statistics (FameGram 7.1)
 *
 * Uses Firestore `.count()` aggregations and explicit time-window queries across
 * real registered collections (NEVER samples first 50 docs, NEVER counts simulated
 * AI personas as real registered creators).
 */
export const getAdminSystemStatistics = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !email) throw new HttpsError("unauthenticated", "Admin sign-in required.");
  const access = await resolveAdminAccess(uid, email, ["DASHBOARD_VIEW", "ANALYTICS_VIEW"]);
  if (!access.authorized) {
    throw new HttpsError("permission-denied", "Missing DASHBOARD_VIEW or ANALYTICS_VIEW permission.");
  }

  const windowRaw = String(request.data?.window || "ALL_TIME").trim().toUpperCase();
  const nowMs = Date.now();
  const DAY_MS = 24 * 60 * 60 * 1000;
  const windowStartMs = windowRaw === "TODAY"
    ? nowMs - DAY_MS
    : windowRaw === "LAST_7_DAYS"
    ? nowMs - 7 * DAY_MS
    : windowRaw === "LAST_30_DAYS"
    ? nowMs - 30 * DAY_MS
    : 0;
  const windowStartTs = windowStartMs > 0
    ? admin.firestore.Timestamp.fromMillis(windowStartMs)
    : null;

  const usersCol = db.collection("users");
  const safeCount = async (q: FirebaseFirestore.Query): Promise<number> => {
    try {
      const agg = await q.count().get();
      return Number(agg.data().count || 0);
    } catch {
      return 0;
    }
  };

  const [
    totalRegisteredUsers,
    suspendedUsersCount,
    basicSubscribersCount,
    proSubscribersCount,
    maxSubscribersCount,
    activeSandboxCount,
    activeUsersInWindow,
    newRegistrationsInWindow,
    totalCreatorProfiles,
    pendingDeletionsCount,
    activeRedeemCodesCount,
    activeAdminTeamCount,
    pendingInvitationsCount,
    suspendedAdminTeamCount,
    totalCommunitiesCount,
    openModerationReportsCount,
    auditEventsInWindowCount,
    notificationFailuresInWindowCount,
  ] = await Promise.all([
    safeCount(usersCol),
    safeCount(usersCol.where("accountSuspended", "==", true)),
    safeCount(usersCol.where("isPremium", "==", true).where("subscriptionTier", "==", "BASIC")),
    safeCount(usersCol.where("isPremium", "==", true).where("subscriptionTier", "==", "PRO")),
    safeCount(usersCol.where("isPremium", "==", true).where("subscriptionTier", "==", "MAX")),
    safeCount(usersCol.where("sandboxUnlimited", "==", true)),
    windowStartMs > 0
      ? safeCount(usersCol.where("lastWorldSyncEpochMs", ">=", windowStartMs))
      : safeCount(usersCol),
    windowStartTs
      ? safeCount(usersCol.where("createdAt", ">=", windowStartTs))
      : safeCount(usersCol),
    safeCount(db.collection("public_profiles")),
    safeCount(db.collection("accountDeletionRequests").where("status", "in", ["DELETION_PENDING", "CLEANING_DATA", "CLEANING_MEDIA", "FAILED_REQUIRES_RETRY"])),
    safeCount(db.collection("redeemCodes").where("active", "==", true)),
    safeCount(db.collection("adminTeam").where("active", "==", true).where("status", "==", "ACTIVE")),
    safeCount(db.collection("adminTeam").where("status", "==", "INVITED")),
    safeCount(db.collection("adminTeam").where("status", "==", "SUSPENDED")),
    safeCount(db.collection("communities")),
    safeCount(db.collection("moderationReports").where("status", "==", "OPEN")),
    windowStartMs > 0
      ? safeCount(db.collection("adminAuditLogs").where("timestampEpochMs", ">=", windowStartMs))
      : safeCount(db.collection("adminAuditLogs")),
    windowStartMs > 0
      ? safeCount(db.collection("notificationDiagnostics").where("status", "==", "FAILED").where("createdAtEpochMs", ">=", windowStartMs))
      : safeCount(db.collection("notificationDiagnostics").where("status", "==", "FAILED")),
  ]);

  const paidTotal = basicSubscribersCount + proSubscribersCount + maxSubscribersCount;
  const freeUsersCount = Math.max(0, totalRegisteredUsers - paidTotal);

  return {
    window: windowRaw,
    lastSyncedAtEpochMs: nowMs,
    totalRegisteredUsers,
    activeUsersInWindow,
    newRegistrationsInWindow,
    totalCreatorProfiles,
    suspendedUsersCount,
    pendingDeletionsCount,
    freeUsersCount,
    basicSubscribersCount,
    proSubscribersCount,
    maxSubscribersCount,
    activeSandboxCount,
    activeRedeemCodesCount,
    activeAdminTeamCount,
    pendingInvitationsCount,
    suspendedAdminTeamCount,
    totalCommunitiesCount,
    openModerationReportsCount,
    auditEventsInWindowCount,
    notificationFailuresInWindowCount,
    sourceLabel: "Firestore Server Aggregation (.count)",
  };
});

/**
 * 12. Authoritative User Suspension & Restoration (FameGram 7.1 — Auth + Claims + Firestore + Enforcement Ban)
 *
 * Replaces insecure client direct Firestore writes:
 * - Verifies USERS_SUSPEND / USERS_RESTORE permission.
 * - Protects Founder CEO, Backup Owner, and equal/higher-rank admins.
 * - Disables/re-enables Firebase Auth account, revokes refresh tokens, sets custom claims (`suspended`),
 *   writes authoritative Firestore `users/{uid}` + `enforcementBans/{emailHash}`, invalidates admin sessions,
 *   and logs immutable `adminAuditLogs`.
 */
export const adminSetUserSuspension = onCall(async (request) => {
  const actorUid = request.auth?.uid;
  const actorEmail = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!actorUid || !actorEmail) throw new HttpsError("unauthenticated", "Admin sign-in required.");

  const targetUid = String(request.data?.targetUid || "").trim();
  const actionRaw = String(request.data?.action || (request.data?.suspended ? "SUSPEND" : "RESTORE"))
    .trim()
    .toUpperCase();
  const isSuspend = actionRaw === "SUSPEND";
  const reason = String(request.data?.reason || "").trim().slice(0, 240);
  const durationHours = Math.max(0, Math.min(24 * 365 * 5, Number(request.data?.durationHours || 0)));

  if (!targetUid) throw new HttpsError("invalid-argument", "targetUid is required.");
  if (isSuspend && reason.length < 3) {
    throw new HttpsError("invalid-argument", "A suspension reason (at least 3 characters) is required.");
  }

  const requiredPerm = isSuspend ? ["USERS_SUSPEND"] : ["USERS_RESTORE"];
  const actorAccess = await resolveAdminAccess(actorUid, actorEmail, requiredPerm);
  if (!actorAccess.authorized) {
    throw new HttpsError("permission-denied", `Missing ${requiredPerm[0]} permission.`);
  }
  if (targetUid === actorUid && isSuspend) {
    throw new HttpsError("failed-precondition", "You cannot suspend your own administrator account.");
  }

  // Load target user & check Founder/admin protection
  const userRef = db.collection("users").doc(targetUid);
  const [userSnap, targetTeamSnap] = await Promise.all([
    userRef.get(),
    db.collection("adminTeam").doc(targetUid).get(),
  ]);
  let authUser: admin.auth.UserRecord | null = null;
  try {
    authUser = await admin.auth().getUser(targetUid);
  } catch {
    authUser = null;
  }

  const targetEmail = String(
    authUser?.email || userSnap.data()?.emailLower || userSnap.data()?.email || targetTeamSnap.data()?.email || ""
  ).trim().toLowerCase();

  const targetOwnership = await isFounderOrBackupOwner(targetUid, targetEmail);
  if (targetOwnership.isFounder || targetOwnership.isBackupOwner) {
    throw new HttpsError("permission-denied", "Founder CEO and Backup Owner accounts cannot be suspended.");
  }
  if (targetTeamSnap.exists && targetTeamSnap.data()?.active === true) {
    const targetRole = String(targetTeamSnap.data()?.rolePreset || "ADMIN").toUpperCase();
    const targetRank = ROLE_RANK[targetRole] ?? 20;
    if (!actorAccess.isFounderCeo && targetRank >= actorAccess.rank) {
      throw new HttpsError("permission-denied", "Cannot suspend an administrator of equal or higher rank.");
    }
  }

  const nowMs = Date.now();
  const expiresAtEpochMs = isSuspend && durationHours > 0 ? nowMs + durationHours * 60 * 60 * 1000 : 0;

  // 1. Update Firebase Auth user state, custom claims, and revoke refresh tokens immediately
  if (authUser) {
    const existingClaims = authUser.customClaims || {};
    await admin.auth().updateUser(targetUid, { disabled: isSuspend });
    await admin.auth().setCustomUserClaims(targetUid, {
      ...existingClaims,
      suspended: isSuspend,
      suspensionExpiresAtEpochMs: expiresAtEpochMs,
    });
    if (isSuspend) {
      await admin.auth().revokeRefreshTokens(targetUid);
    }
  }

  // 2. Authoritative Firestore user update
  if (userSnap.exists) {
    await userRef.set({
      accountSuspended: isSuspend,
      suspensionReason: isSuspend ? reason : "",
      suspendedAtEpochMs: isSuspend ? nowMs : 0,
      suspensionExpiresAtEpochMs: isSuspend ? expiresAtEpochMs : 0,
      suspendedByUid: isSuspend ? actorUid : "",
      restoredAtEpochMs: isSuspend ? 0 : nowMs,
      restoredByUid: isSuspend ? "" : actorUid,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    }, { merge: true });
  }

  // 3. Enforcement ban record keyed by email hash to block re-registration bypass
  if (targetEmail) {
    const emailHash = sha256Hex(targetEmail);
    await db.collection("enforcementBans").doc(emailHash).set({
      emailHash,
      targetUid,
      active: isSuspend,
      reason: isSuspend ? reason : "",
      expiresAtEpochMs: isSuspend ? expiresAtEpochMs : 0,
      updatedByUid: actorUid,
      updatedAtEpochMs: nowMs,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    }, { merge: true });
  }

  // 4. Invalidate any active admin session for suspended user
  if (isSuspend) {
    await db.collection("adminSessions").doc(targetUid).delete().catch(() => undefined);
  }

  // 5. Immutable audit log
  const durationLabel = !isSuspend
    ? "restored"
    : durationHours > 0
    ? `${durationHours}h temporary`
    : "permanent";
  await db.collection("adminAuditLogs").add({
    adminUid: actorUid,
    actorUid,
    adminEmail: actorEmail,
    action: isSuspend ? "USER_SUSPENDED_AUTHORITATIVE" : "USER_RESTORED_AUTHORITATIVE",
    targetId: targetUid,
    summary: isSuspend
      ? `Suspended ${targetEmail || targetUid} (${durationLabel}): ${reason}`
      : `Restored ${targetEmail || targetUid} (${reason || "Enforcement lifted"})`,
    timestampEpochMs: nowMs,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  return {
    ok: true,
    targetUid,
    suspended: isSuspend,
    expiresAtEpochMs,
    authSynced: Boolean(authUser),
    message: isSuspend
      ? `User suspended (${durationLabel}) and active sessions revoked.`
      : "User account and authentication restored.",
  };
});

/**
 * 13. Emergency Founder Recovery System (FameGram 7.1 — Zero Hardcoded Master Password)
 *
 * Uses `founderSecurity/primary` (server-only), UID-bound primary & backup owners,
 * `crypto.randomBytes` + `crypto.scryptSync` salted hashed one-time recovery codes,
 * constant-time comparison, rate limiting, and immutable audit logging.
 */
interface HashedRecoveryCodeEntry {
  id: string;
  salt: string;
  hash: string;
  usedAtEpochMs: number;
  revokedAtEpochMs: number;
}

function hashRecoveryCodeScrypt(rawCode: string, saltHex: string): string {
  const normalized = rawCode.trim().toUpperCase().replace(/\s+/g, "");
  return crypto.scryptSync(normalized, saltHex, 32).toString("hex");
}

function generateOneTimeRecoveryCode(): string {
  const bytes = crypto.randomBytes(10).toString("hex").toUpperCase();
  return `FG71-${bytes.slice(0, 5)}-${bytes.slice(5, 10)}-${bytes.slice(10, 15)}-${bytes.slice(15, 20)}`;
}

export const getFounderSecurityStatus = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !email) throw new HttpsError("unauthenticated", "Sign in required.");
  const ownership = await isFounderOrBackupOwner(uid, email);
  if (!ownership.isFounder && !ownership.isBackupOwner) {
    throw new HttpsError("permission-denied", "Founder Security Center is restricted to the Founder CEO and verified Backup Owner.");
  }

  const ref = db.collection("founderSecurity").doc("primary");
  let snap = await ref.get();
  if (!snap.exists && ownership.isFounder) {
    // Safely initialize UID-bound founderSecurity/primary on first verified Founder visit
    await ref.set({
      primaryFounderUid: uid,
      primaryFounderEmail: email,
      backupOwnerUid: "",
      backupOwnerEmail: "",
      recoveryCodes: [],
      failedAttempts: 0,
      lockedUntilEpochMs: 0,
      lastCodeGeneratedAtEpochMs: 0,
      lastRecoveryUsedAtEpochMs: 0,
      createdAtEpochMs: Date.now(),
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    snap = await ref.get();
  }
  const d = snap.data() || {};
  const codes: HashedRecoveryCodeEntry[] = Array.isArray(d.recoveryCodes) ? d.recoveryCodes : [];
  const activeCount = codes.filter((c) => !c.usedAtEpochMs && !c.revokedAtEpochMs).length;
  const usedCount = codes.filter((c) => Boolean(c.usedAtEpochMs)).length;
  const revokedCount = codes.filter((c) => Boolean(c.revokedAtEpochMs) && !c.usedAtEpochMs).length;
  const lockedUntil = Number(d.lockedUntilEpochMs || 0);

  return {
    configured: snap.exists,
    primaryFounderUid: String(d.primaryFounderUid || uid),
    primaryFounderEmail: String(d.primaryFounderEmail || email),
    backupOwnerUid: String(d.backupOwnerUid || ""),
    backupOwnerEmail: String(d.backupOwnerEmail || ""),
    activeRecoveryCodesCount: activeCount,
    usedRecoveryCodesCount: usedCount,
    revokedRecoveryCodesCount: revokedCount,
    lastCodeGeneratedAtEpochMs: Number(d.lastCodeGeneratedAtEpochMs || 0),
    lastRecoveryUsedAtEpochMs: Number(d.lastRecoveryUsedAtEpochMs || 0),
    isLockedOut: lockedUntil > Date.now(),
    lockedUntilEpochMs: lockedUntil,
  };
});

export const configureFounderBackupOwner = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !email) throw new HttpsError("unauthenticated", "Sign in required.");
  const ownership = await isFounderOrBackupOwner(uid, email);
  if (!ownership.isFounder) {
    throw new HttpsError("permission-denied", "Only the primary Founder CEO can configure the verified Backup Owner.");
  }
  const backupEmail = String(request.data?.backupOwnerEmail || "").trim().toLowerCase();
  const clearBackup = Boolean(request.data?.clearBackup);
  const ref = db.collection("founderSecurity").doc("primary");
  const nowMs = Date.now();

  if (clearBackup) {
    await ref.set({
      primaryFounderUid: uid,
      primaryFounderEmail: email,
      backupOwnerUid: "",
      backupOwnerEmail: "",
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    }, { merge: true });
    await db.collection("adminAuditLogs").add({
      adminUid: uid,
      actorUid: uid,
      adminEmail: email,
      action: "FOUNDER_BACKUP_OWNER_REMOVED",
      targetId: "founderSecurity/primary",
      summary: "Primary Founder removed backup owner assignment.",
      timestampEpochMs: nowMs,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    return { ok: true, message: "Backup owner cleared." };
  }

  if (!backupEmail || !backupEmail.includes("@") || backupEmail === email) {
    throw new HttpsError("invalid-argument", "Enter a different, valid registered email for the Backup Owner.");
  }

  let backupAuthUser: admin.auth.UserRecord;
  try {
    backupAuthUser = await admin.auth().getUserByEmail(backupEmail);
  } catch {
    throw new HttpsError("not-found", "Backup Owner email must be a verified registered Firebase Auth account.");
  }

  await ref.set({
    primaryFounderUid: uid,
    primaryFounderEmail: email,
    backupOwnerUid: backupAuthUser.uid,
    backupOwnerEmail: backupEmail,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  }, { merge: true });

  await db.collection("adminAuditLogs").add({
    adminUid: uid,
    actorUid: uid,
    adminEmail: email,
    action: "FOUNDER_BACKUP_OWNER_SET",
    targetId: backupAuthUser.uid,
    summary: `Configured verified Backup Owner: ${backupEmail}.`,
    timestampEpochMs: nowMs,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  return { ok: true, backupOwnerUid: backupAuthUser.uid, backupOwnerEmail: backupEmail, message: `Backup Owner set to ${backupEmail}.` };
});

export const generateFounderRecoveryCodes = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !email) throw new HttpsError("unauthenticated", "Sign in required.");
  const ownership = await isFounderOrBackupOwner(uid, email);
  if (!ownership.isFounder) {
    throw new HttpsError("permission-denied", "Only the primary Founder CEO can generate emergency recovery codes.");
  }
  const nowMs = Date.now();
  const count = 8;
  const plaintextCodes: string[] = [];
  const hashedEntries: HashedRecoveryCodeEntry[] = [];

  for (let i = 0; i < count; i++) {
    const code = generateOneTimeRecoveryCode();
    const salt = crypto.randomBytes(16).toString("hex");
    const hash = hashRecoveryCodeScrypt(code, salt);
    plaintextCodes.push(code);
    hashedEntries.push({
      id: `rc_${nowMs}_${i}`,
      salt,
      hash,
      usedAtEpochMs: 0,
      revokedAtEpochMs: 0,
    });
  }

  // Replace existing active codes so regenerated sets automatically invalidate older unused codes
  await db.collection("founderSecurity").doc("primary").set({
    primaryFounderUid: uid,
    primaryFounderEmail: email,
    recoveryCodes: hashedEntries,
    failedAttempts: 0,
    lockedUntilEpochMs: 0,
    lastCodeGeneratedAtEpochMs: nowMs,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  }, { merge: true });

  await db.collection("adminAuditLogs").add({
    adminUid: uid,
    actorUid: uid,
    adminEmail: email,
    action: "FOUNDER_RECOVERY_CODES_GENERATED",
    targetId: "founderSecurity/primary",
    summary: `Generated ${count} new scrypt-hashed one-time Founder recovery codes (previous codes invalidated).`,
    timestampEpochMs: nowMs,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  // Plaintext codes are returned ONCE in this response and NEVER persisted in plaintext
  return {
    codes: plaintextCodes,
    generatedAtEpochMs: nowMs,
    warning: "Store these one-time recovery codes offline right now. They will never be shown again.",
  };
});

export const revokeFounderRecoveryCodes = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !email) throw new HttpsError("unauthenticated", "Sign in required.");
  const ownership = await isFounderOrBackupOwner(uid, email);
  if (!ownership.isFounder) {
    throw new HttpsError("permission-denied", "Only the primary Founder CEO can revoke recovery codes.");
  }
  const nowMs = Date.now();
  const ref = db.collection("founderSecurity").doc("primary");
  const snap = await ref.get();
  const prev: HashedRecoveryCodeEntry[] = Array.isArray(snap.data()?.recoveryCodes) ? snap.data()?.recoveryCodes : [];
  const revoked = prev.map((c) => (c.usedAtEpochMs || c.revokedAtEpochMs ? c : { ...c, revokedAtEpochMs: nowMs }));
  await ref.set({
    recoveryCodes: revoked,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  }, { merge: true });
  await db.collection("adminAuditLogs").add({
    adminUid: uid,
    actorUid: uid,
    adminEmail: email,
    action: "FOUNDER_RECOVERY_CODES_REVOKED",
    targetId: "founderSecurity/primary",
    summary: "Revoked all active Founder emergency recovery codes.",
    timestampEpochMs: nowMs,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  return { ok: true, message: "All active emergency recovery codes have been revoked." };
});

export const executeFounderRecovery = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !email) throw new HttpsError("unauthenticated", "Sign in with Google before executing Founder recovery.");

  const rawCode = String(request.data?.recoveryCode || "").trim().toUpperCase().replace(/\s+/g, "");
  if (rawCode.length < 12) {
    throw new HttpsError("invalid-argument", "Enter a valid one-time Founder recovery code.");
  }

  const nowMs = Date.now();
  const ref = db.collection("founderSecurity").doc("primary");

  const result = await db.runTransaction(async (tx) => {
    const snap = await tx.get(ref);
    if (!snap.exists) {
      throw new HttpsError("failed-precondition", "Founder recovery codes have not been initialized.");
    }
    const d = snap.data() || {};
    const lockedUntil = Number(d.lockedUntilEpochMs || 0);
    if (lockedUntil > nowMs) {
      const remMins = Math.ceil((lockedUntil - nowMs) / 60000);
      throw new HttpsError("resource-exhausted", `Founder recovery temporarily locked. Retry in ${remMins} minute(s).`);
    }

    // Require caller to be either primary Founder or configured Backup Owner
    const primaryEmail = String(d.primaryFounderEmail || "").toLowerCase();
    const backupEmail = String(d.backupOwnerEmail || "").toLowerCase();
    const isAuthorizedClaimant =
      d.primaryFounderUid === uid ||
      d.backupOwnerUid === uid ||
      (primaryEmail && primaryEmail === email) ||
      (backupEmail && backupEmail === email);
    if (!isAuthorizedClaimant) {
      throw new HttpsError("permission-denied", "Only the registered Primary Founder or Backup Owner may execute emergency recovery.");
    }

    const codes: HashedRecoveryCodeEntry[] = Array.isArray(d.recoveryCodes) ? [...d.recoveryCodes] : [];
    let matchedIndex = -1;
    for (let i = 0; i < codes.length; i++) {
      const entry = codes[i];
      if (entry.usedAtEpochMs || entry.revokedAtEpochMs) continue;
      const candidateHash = hashRecoveryCodeScrypt(rawCode, entry.salt);
      if (timingSafeHexEqual(candidateHash, entry.hash)) {
        matchedIndex = i;
        break;
      }
    }

    if (matchedIndex < 0) {
      const nextFails = Number(d.failedAttempts || 0) + 1;
      const nextLock = nextFails >= 5 ? nowMs + 30 * 60 * 1000 : 0;
      tx.set(ref, {
        failedAttempts: nextFails,
        lockedUntilEpochMs: nextLock,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      }, { merge: true });
      throw new HttpsError("permission-denied", "Invalid or already used recovery code.");
    }

    // Consume one-time code atomically & re-bind Founder ownership to recovered UID
    codes[matchedIndex] = { ...codes[matchedIndex], usedAtEpochMs: nowMs };
    tx.set(ref, {
      primaryFounderUid: uid,
      primaryFounderEmail: email,
      recoveryCodes: codes,
      failedAttempts: 0,
      lockedUntilEpochMs: 0,
      lastRecoveryUsedAtEpochMs: nowMs,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    }, { merge: true });

    const expiresAtEpochMs = nowMs + 30 * 60 * 1000;
    tx.set(db.collection("adminSessions").doc(uid), {
      uid,
      adminEmail: email,
      role: "CEO",
      permissions: ["ALL"],
      isFounderCeo: true,
      active: true,
      issuedAtEpochMs: nowMs,
      expiresAtEpochMs,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });

    return { expiresAtEpochMs, codeId: codes[matchedIndex].id };
  });

  // Revoke any other potentially compromised admin sessions & lift accidental suspension on recovered founder
  const otherSessions = await db.collection("adminSessions").limit(100).get();
  const batch = db.batch();
  otherSessions.docs.forEach((docSnap) => {
    if (docSnap.id !== uid) batch.delete(docSnap.ref);
  });
  await batch.commit().catch(() => undefined);
  await db.collection("users").doc(uid).set({
    accountSuspended: false,
    suspensionReason: "",
    suspensionExpiresAtEpochMs: 0,
  }, { merge: true }).catch(() => undefined);

  await db.collection("adminAuditLogs").add({
    adminUid: uid,
    actorUid: uid,
    adminEmail: email,
    action: "FOUNDER_EMERGENCY_RECOVERY_EXECUTED",
    targetId: result.codeId,
    summary: `Emergency Founder recovery completed by ${email}; all other admin sessions revoked.`,
    timestampEpochMs: nowMs,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  return {
    ok: true,
    expiresAtEpochMs: result.expiresAtEpochMs,
    message: "Founder CEO access restored and all other admin sessions revoked.",
  };
});

export const revokeAllAdminSessions = onCall(async (request) => {
  const uid = request.auth?.uid;
  const email = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!uid || !email) throw new HttpsError("unauthenticated", "Sign in required.");
  const ownership = await isFounderOrBackupOwner(uid, email);
  if (!ownership.isFounder) {
    throw new HttpsError("permission-denied", "Only the Founder CEO can revoke all admin sessions.");
  }
  const snap = await db.collection("adminSessions").limit(200).get();
  const batch = db.batch();
  let revokedCount = 0;
  snap.docs.forEach((docSnap) => {
    if (docSnap.id !== uid) {
      batch.delete(docSnap.ref);
      revokedCount++;
    }
  });
  await batch.commit();
  await db.collection("adminAuditLogs").add({
    adminUid: uid,
    actorUid: uid,
    adminEmail: email,
    action: "FOUNDER_REVOKED_ALL_ADMIN_SESSIONS",
    targetId: "adminSessions",
    summary: `Founder revoked ${revokedCount} active admin session(s).`,
    timestampEpochMs: Date.now(),
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  return { ok: true, revokedCount, message: `Revoked ${revokedCount} active admin session(s).` };
});

