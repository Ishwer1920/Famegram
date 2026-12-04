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

const FOUNDER_CEO_EMAILS = new Set(["ishwer1920@gmail.com"]);
const VALID_ADMIN_ROLES = new Set([
  "CEO",
  "SUPER_ADMIN",
  "ADMIN",
  "MODERATOR",
  "SUPPORT",
  "CUSTOM",
]);

interface ResolvedAdminAccess {
  authorized: boolean;
  isFounderCeo: boolean;
  role: string;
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
  if (FOUNDER_CEO_EMAILS.has(cleanEmail)) {
    return {
      authorized: true,
      isFounderCeo: true,
      role: "CEO",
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
      role: "NONE",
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
      role: String(member.rolePreset || "NONE"),
      permissions: [],
      status,
      teamDocRef: docSnap.ref,
    };
  }
  const role = String(member.rolePreset || "ADMIN").toUpperCase();
  const perms: string[] = Array.isArray(member.permissions)
    ? member.permissions.map((p: unknown) => String(p).toUpperCase())
    : [];
  if (!requiredPermissions || requiredPermissions.length === 0) {
    return {
      authorized: true,
      isFounderCeo: false,
      role,
      permissions: perms,
      status,
      teamDocRef: docSnap.ref,
    };
  }
  const hasPerm =
    role === "CEO" ||
    role === "SUPER_ADMIN" ||
    perms.includes("ALL") ||
    requiredPermissions.some((req) => perms.includes(req.toUpperCase()));
  return {
    authorized: hasPerm,
    isFounderCeo: false,
    role,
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
 * 7. Invite or Update Admin Team Member (UID-Verified, Zero Plaintext Passwords, CEO-Protected)
 */
export const inviteOrUpdateAdminTeamMember = onCall(async (request) => {
  const actorUid = request.auth?.uid;
  const actorEmail = String(request.auth?.token?.email || "").trim().toLowerCase();
  if (!actorUid || !actorEmail) {
    throw new HttpsError("unauthenticated", "Sign in required.");
  }
  const actorAccess = await resolveAdminAccess(actorUid, actorEmail, ["TEAM_INVITE", "TEAM_EDIT_ROLES"]);
  if (!actorAccess.authorized) {
    throw new HttpsError("permission-denied", "You don't have permission to access this section.");
  }

  const targetUid = String(request.data?.targetUid || "").trim();
  const targetEmailInput = String(request.data?.email || "").trim().toLowerCase();
  const rolePreset = String(request.data?.rolePreset || "ADMIN").trim().toUpperCase();
  const customRoleName = String(request.data?.customRoleName || "").trim().slice(0, 48);
  const permissions: string[] = Array.isArray(request.data?.permissions)
    ? request.data.permissions.map((p: unknown) => String(p).trim().toUpperCase()).filter(Boolean)
    : [];
  const generatePasswordSetupLink = Boolean(request.data?.generatePasswordSetupLink);

  if (!VALID_ADMIN_ROLES.has(rolePreset)) {
    throw new HttpsError("invalid-argument", "Invalid admin role.");
  }
  if (rolePreset === "CEO" && !actorAccess.isFounderCeo) {
    throw new HttpsError("permission-denied", "Only the Founder CEO can assign the CEO role.");
  }

  // Resolve and verify registered Firebase Auth account
  let authUser: admin.auth.UserRecord;
  try {
    authUser = targetUid
      ? await admin.auth().getUser(targetUid)
      : await admin.auth().getUserByEmail(targetEmailInput);
  } catch {
    throw new HttpsError("not-found", "Target user must be an existing registered FameGram account.");
  }

  const verifiedUid = authUser.uid;
  const verifiedEmail = (authUser.email || targetEmailInput).trim().toLowerCase();
  if (!verifiedEmail) {
    throw new HttpsError("invalid-argument", "Target account has no verified email address.");
  }
  if (FOUNDER_CEO_EMAILS.has(verifiedEmail) && !actorAccess.isFounderCeo) {
    throw new HttpsError("permission-denied", "Cannot modify the Founder CEO account.");
  }

  const teamRef = db.collection("adminTeam").doc(verifiedUid);
  const existingSnap = await teamRef.get();
  if (existingSnap.exists && String(existingSnap.data()?.rolePreset || "") === "CEO" && !actorAccess.isFounderCeo) {
    throw new HttpsError("permission-denied", "Only the Founder CEO can modify a CEO record.");
  }

  const nowMs = Date.now();
  const prevStatus = existingSnap.exists ? String(existingSnap.data()?.status || "INVITED") : "INVITED";
  const nextStatus = prevStatus === "ACTIVE" ? "ACTIVE" : "INVITED";
  const displayName = String(request.data?.displayName || authUser.displayName || "Admin Teammate").slice(0, 60);
  const username = String(request.data?.username || "").slice(0, 40);

  await teamRef.set(
    {
      uid: verifiedUid,
      email: verifiedEmail,
      displayName,
      username,
      rolePreset,
      customRoleName,
      permissions,
      active: true,
      status: nextStatus,
      addedByEmail: actorEmail,
      invitedByUid: actorUid,
      createdAtEpochMs: existingSnap.exists
        ? Number(existingSnap.data()?.createdAtEpochMs || nowMs)
        : nowMs,
      updatedAtEpochMs: nowMs,
      revokedByEmail: "",
    },
    { merge: true }
  );

  let passwordSetupLinkGenerated = false;
  if (generatePasswordSetupLink) {
    try {
      await admin.auth().generatePasswordResetLink(verifiedEmail);
      passwordSetupLinkGenerated = true;
    } catch {
      // Account may be Google-only; Google Sign-In works directly without a separate password
    }
  }

  await db.collection("adminAuditLogs").add({
    adminUid: actorUid,
    actorUid,
    adminEmail: actorEmail,
    action: existingSnap.exists ? "TEAM_MEMBER_UPDATED" : "TEAM_MEMBER_INVITED",
    targetId: verifiedUid,
    summary: `${existingSnap.exists ? "Updated" : "Invited"} ${verifiedEmail} as ${customRoleName || rolePreset} (${permissions.length} permissions).`,
    timestampEpochMs: nowMs,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  return {
    ok: true,
    uid: verifiedUid,
    email: verifiedEmail,
    status: nextStatus,
    passwordSetupLinkGenerated,
  };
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

  const nowMs = Date.now();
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

