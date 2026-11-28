import * as admin from "firebase-admin";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { onCall, HttpsError } from "firebase-functions/v2/https";

admin.initializeApp();
const db = admin.firestore();

const PREMIUM_MONTHLY_PRODUCT_ID = "famegram_premium_monthly";
const SANDBOX_LIFETIME_PRODUCT_ID = "famegram_sandbox_lifetime";
const ONE_MONTH_MS = 30 * 24 * 60 * 60 * 1000;
const ONE_YEAR_MS = 365 * 24 * 60 * 60 * 1000;

/**
 * Maps notification type -> Android Notification Channel ID (must match NotificationChannels.kt).
 */
function channelForType(type: string): string {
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
    case "REEL":
    case "STORY":
    case "VIRAL":
      return "famegram_social_activity";
    case "COLLAB":
    case "BRAND":
      return "famegram_creator_opportunities";
    case "MILESTONE":
    case "DAILY":
    case "EVENT":
      return "famegram_game_events";
    default:
      return "famegram_system_updates";
  }
}

/**
 * 1. Real-Time Push Notification Dispatcher
 * Triggered whenever a notification document is created under `users/{userId}/notifications/{notifId}`.
 * Respects NotificationPreferences, sends via FCM Admin SDK to all active Android tokens,
 * and cleans up unregistered/invalid tokens automatically.
 */
export const dispatchFcmOnNotificationCreated = onDocumentCreated(
  "users/{userId}/notifications/{notifId}",
  async (event) => {
    const snap = event.data;
    if (!snap) return;
    const data = snap.data();
    const userId = event.params.userId;

    const prefsSnap = await db
      .collection("users")
      .doc(userId)
      .collection("preferences")
      .doc("notifications")
      .get();
    const prefs = prefsSnap.exists ? prefsSnap.data() || {} : {};
    if (prefs.pushMasterEnabled === false) {
      await snap.ref.update({ deliveryStatus: "SUPPRESSED" });
      return;
    }

    const tokensSnap = await db
      .collection("users")
      .doc(userId)
      .collection("fcmTokens")
      .where("active", "==", true)
      .get();
    if (tokensSnap.empty) return;

    const tokens = tokensSnap.docs
      .map((d) => ({ ref: d.ref, token: String(d.data().token || "") }))
      .filter((t) => t.token.length > 0);
    if (tokens.length === 0) return;

    const type = String(data.type || "SYSTEM").toUpperCase();
    const title = String(data.title || `@${data.actorHandle || "famegram"}`);
    const body = String(data.message || "New creator activity on FameGram");
    const destination = String(data.deepLinkDestination || "notifications");

    const response = await admin.messaging().sendEachForMulticast({
      tokens: tokens.map((t) => t.token),
      notification: {
        title,
        body: prefs.hideLockScreenPreview ? "You have new activity on FameGram" : body,
      },
      android: {
        priority:
          type === "DM" || type === "COLLAB" || type === "CALL" || type === "LIVE"
            ? "high"
            : "normal",
        notification: {
          channelId: channelForType(type),
        },
      },
      data: {
        type,
        title,
        body,
        actorHandle: String(data.actorHandle || "famegram"),
        deepLinkDestination: destination,
        relatedPostId: String(data.relatedPostId || ""),
        relatedConversationId: String(data.relatedConversationId || ""),
        relatedProfileId: String(data.relatedProfileId || ""),
        eventId: String(data.eventId || event.params.notifId),
      },
    });

    // Clean up stale / invalid FCM tokens
    const cleanupBatch = db.batch();
    let hasRemovals = false;
    response.responses.forEach((res, idx) => {
      if (!res.success) {
        const code = res.error?.code || "";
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
    await snap.ref.update({ deliveryStatus: "DELIVERED" });
  }
);

/**
 * 2. Scheduled Real-World Timeline Tick (runs every 30 minutes)
 * Generates persistent real-world activity notifications for active creators while offline,
 * ensuring the world stays alive even when the app is completely closed.
 */
export const scheduledRealWorldSimulationTick = onSchedule("every 30 minutes", async () => {
  const cutoff = Date.now() - 3 * 60 * 60 * 1000; // Creators inactive for 3+ hours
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
      title: "Your FameGram world kept growing!",
      actorHandle: "famegram",
      senderId: "",
      message: "New likes, comments, and followers arrived while you were away. Open FameGram to catch up!",
      relatedPostId: "",
      relatedConversationId: "",
      relatedProfileId: "",
      deepLinkDestination: "notifications",
      deliveryStatus: "PENDING",
      groupedCount: 1,
      readFlag: false,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  }
});

/**
 * 3. Server-Side Access Code Redemption (Zero-Trust Production Enforcement)
 * Supports the 3 official FameGram access codes:
 * - `wasted` -> Lifetime Premium + Lifetime Sandbox
 * - `12345`  -> Sandbox for 1 year
 * - `1234`   -> Premium for 1 month
 */
export const redeemAccessCode = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Sign in with Google to redeem an access code.");
  }
  const normalized = String(request.data?.code || "").trim().toLowerCase();
  const now = Date.now();
  const userRef = db.collection("users").doc(uid);

  if (normalized === "wasted") {
    await userRef.update({
      isPremium: true,
      premiumPurchaseState: "VERIFIED",
      premiumSubscriptionStatus: "ACTIVE",
      premiumSource: "ACCESS_CODE",
      premiumExpiresAtEpochMs: 0, // Lifetime
      premiumAutoRenewing: false,
      sandboxUnlimited: true,
      sandboxPurchaseState: "VERIFIED",
      sandboxSource: "ACCESS_CODE",
      sandboxExpiresAtEpochMs: 0, // Lifetime
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    return { grant: "LIFETIME_ALL", message: "Lifetime Premium & Lifetime Sandbox unlocked!" };
  }

  if (normalized === "12345") {
    const expiresAt = now + ONE_YEAR_MS;
    await userRef.update({
      sandboxUnlimited: true,
      sandboxPurchaseState: "VERIFIED",
      sandboxSource: "ACCESS_CODE",
      sandboxExpiresAtEpochMs: expiresAt,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    return { grant: "SANDBOX_ONE_YEAR", expiresAtEpochMs: expiresAt, message: "Sandbox unlocked for 1 year!" };
  }

  if (normalized === "1234") {
    const expiresAt = now + ONE_MONTH_MS;
    await userRef.update({
      isPremium: true,
      premiumPurchaseState: "VERIFIED",
      premiumSubscriptionStatus: "ACTIVE",
      premiumSource: "ACCESS_CODE",
      premiumExpiresAtEpochMs: expiresAt,
      premiumAutoRenewing: false,
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    return { grant: "PREMIUM_ONE_MONTH", expiresAtEpochMs: expiresAt, message: "FameGram Premium unlocked for 1 month!" };
  }

  throw new HttpsError("invalid-argument", "Invalid access code.");
});

/**
 * 4. Google Play Billing Server-Side Verification Blueprint
 * Validates BOTH:
 * - `famegram_premium_monthly` (₹1,999 INR / month Subscription via `purchases.subscriptionsv2.get`)
 * - `famegram_sandbox_lifetime` (₹99 INR Lifetime One-Time In-App Product via `purchases.products.get`)
 *
 * Configure `PLAY_PACKAGE_NAME` and Google Play Service Account credentials in Cloud Functions Secrets
 * before calling in production.
 */
export const verifyGooglePlayPurchase = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }
  const productId = String(request.data?.productId || "");
  const purchaseToken = String(request.data?.purchaseToken || "");

  if (!purchaseToken || (productId !== PREMIUM_MONTHLY_PRODUCT_ID && productId !== SANDBOX_LIFETIME_PRODUCT_ID)) {
    throw new HttpsError("invalid-argument", "Invalid productId or purchaseToken.");
  }

  // NOTE: Wire Google Play Android Publisher API (googleapis androidpublisher v3) with Play Console
  // service account credentials before enabling automatic verification in production.
  throw new HttpsError(
    "failed-precondition",
    "Configure Play Console Service Account credentials in functions/src/index.ts to enable live Google Play API verification."
  );
});
