import * as crypto from "crypto";
import * as admin from "firebase-admin";
import { getFirestore } from "firebase-admin/firestore";
import { onCall, HttpsError } from "firebase-functions/v2/https";
import { onMessagePublished } from "firebase-functions/v2/pubsub";
import { google } from "googleapis";

/**
 * Production Google Play Billing v2 verification & Real-Time Developer Notifications (RTDN)
 * for FameGram (`com.aistudio.famegram.vkqmxz`).
 *
 * Supported monthly subscription SKUs:
 * - `famegram_basic_monthly`   (₹599/mo  -> BASIC, up to 2 communities)
 * - `famegram_pro_monthly`     (₹999/mo  -> PRO, unlimited communities)
 * - `famegram_max_monthly`     (₹1,999/mo -> MAX, unlimited communities)
 * - `famegram_sandbox_monthly` (₹99/mo   -> SANDBOX add-on)
 *
 * Deployment notes (manual `firebase deploy --only functions`):
 * 1. Set secret/env `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` (service account with Play Developer API access).
 * 2. Configure Google Play Console -> Monetization setup -> Real-time developer notifications
 *    to publish to Pub/Sub topic `play-billing-rtdn` (or set `PLAY_RTDN_TOPIC`).
 */

const FAMEGRAM_DATABASE_ID =
  process.env.FAMEGRAM_FIRESTORE_DATABASE_ID ||
  "ai-studio-android-famegram-0d272072-ff4f-4a0f-baa0-f0c5ff9fe0a5";

const FAMEGRAM_PACKAGE_NAME =
  process.env.FAMEGRAM_PACKAGE_NAME || "com.aistudio.famegram.vkqmxz";

const PLAY_RTDN_TOPIC = process.env.PLAY_RTDN_TOPIC || "play-billing-rtdn";

export const BASIC_MONTHLY_PRODUCT_ID = "famegram_basic_monthly";
export const PRO_MONTHLY_PRODUCT_ID = "famegram_pro_monthly";
export const MAX_MONTHLY_PRODUCT_ID = "famegram_max_monthly";
export const SANDBOX_MONTHLY_PRODUCT_ID = "famegram_sandbox_monthly";

const ALLOWED_SUBSCRIPTION_IDS = new Set([
  BASIC_MONTHLY_PRODUCT_ID,
  PRO_MONTHLY_PRODUCT_ID,
  MAX_MONTHLY_PRODUCT_ID,
  SANDBOX_MONTHLY_PRODUCT_ID,
]);

type PaidTier = "BASIC" | "PRO" | "MAX";
type MappedSubStatus = "ACTIVE" | "GRACE_PERIOD" | "CANCELLED" | "ON_HOLD" | "REVOKED" | "EXPIRED";

function getDb() {
  const app = admin.apps.length > 0 ? admin.app() : admin.initializeApp();
  return getFirestore(app, FAMEGRAM_DATABASE_ID);
}

function sha256Hex(value: string): string {
  return crypto.createHash("sha256").update(value).digest("hex");
}

function tierForProductId(productId: string): PaidTier | null {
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

function maxCommunitiesForTier(tier: PaidTier | "FREE"): number {
  switch (tier) {
    case "BASIC":
      return 2;
    case "PRO":
    case "MAX":
      return -1; // Unlimited communities
    case "FREE":
    default:
      return 1;
  }
}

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
  status: MappedSubStatus;
} {
  switch (playState) {
    case "SUBSCRIPTION_STATE_ACTIVE":
      return { entitled: true, status: "ACTIVE" };
    case "SUBSCRIPTION_STATE_IN_GRACE_PERIOD":
      return { entitled: true, status: "GRACE_PERIOD" };
    case "SUBSCRIPTION_STATE_CANCELED":
      return { entitled: true, status: "CANCELLED" }; // Entitled until expiryTime passes
    case "SUBSCRIPTION_STATE_ON_HOLD":
      return { entitled: false, status: "ON_HOLD" };
    case "SUBSCRIPTION_STATE_PAUSED":
    case "SUBSCRIPTION_STATE_EXPIRED":
    default:
      return { entitled: false, status: "EXPIRED" };
  }
}

const RTDN_NOTIFICATION_NAMES: Record<number, string> = {
  1: "SUBSCRIPTION_RECOVERED",
  2: "SUBSCRIPTION_RENEWED",
  3: "SUBSCRIPTION_CANCELED",
  4: "SUBSCRIPTION_PURCHASED",
  5: "SUBSCRIPTION_ON_HOLD",
  6: "SUBSCRIPTION_IN_GRACE_PERIOD",
  7: "SUBSCRIPTION_RESTARTED",
  12: "SUBSCRIPTION_REVOKED",
  13: "SUBSCRIPTION_EXPIRED",
};

interface SyncEntitlementParams {
  uid: string;
  productId: string;
  purchaseToken: string;
  playState: string;
  mappedStatus: MappedSubStatus;
  isCurrentlyActive: boolean;
  expiresAtEpochMs: number;
  autoRenewing: boolean;
  triggerSource: "VERIFY_CALLABLE" | "RTDN_WEBHOOK";
  rtdnEventName?: string;
}

/**
 * Atomically updates `purchaseTokens/{tokenHash}`, `users/{uid}` entitlement fields,
 * and `users/{uid}/billingAudit` via Admin SDK.
 *
 * CRITICAL DATA-SAFETY INVARIANT:
 * Never deletes or modifies user communities, creator profiles, posts, stories, reels,
 * chats, followers, or coins when a subscription expires, goes on hold, or is revoked.
 */
async function syncVerifiedSubscriptionToFirestore(params: SyncEntitlementParams): Promise<void> {
  const db = getDb();
  const tokenHash = sha256Hex(params.purchaseToken);
  const mappedTier = tierForProductId(params.productId);
  const isSandboxProduct = params.productId === SANDBOX_MONTHLY_PRODUCT_ID;
  const nowMs = Date.now();

  const tokenRef = db.collection("purchaseTokens").doc(tokenHash);
  const userRef = db.collection("users").doc(params.uid);
  const auditRef = userRef.collection("billingAudit").doc();

  await db.runTransaction(async (tx) => {
    const tokenSnap = await tx.get(tokenRef);
    const existingOwnerUid = String(tokenSnap.data()?.ownerUid || tokenSnap.data()?.uid || "");
    if (tokenSnap.exists && existingOwnerUid && existingOwnerUid !== params.uid) {
      throw new HttpsError(
        "permission-denied",
        "This Google Play purchase token is already bound to another FameGram account."
      );
    }

    const userSnap = await tx.get(userRef);
    const currentUserData = userSnap.exists ? userSnap.data() || {} : {};
    const existingSandboxActive = Boolean(currentUserData.sandboxUnlimited);
    const existingTierRaw = String(currentUserData.subscriptionTier || "FREE").toUpperCase();
    const existingTier: PaidTier | "FREE" =
      existingTierRaw === "BASIC" || existingTierRaw === "PRO" || existingTierRaw === "MAX"
        ? existingTierRaw
        : "FREE";

    tx.set(
      tokenRef,
      {
        uid: params.uid,
        ownerUid: params.uid,
        productId: params.productId,
        tier: isSandboxProduct ? "SANDBOX" : mappedTier || "FREE",
        playState: params.playState,
        status: params.mappedStatus,
        active: params.isCurrentlyActive,
        expiresAtEpochMs: params.expiresAtEpochMs,
        autoRenewing: params.autoRenewing,
        lastTriggerSource: params.triggerSource,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      },
      { merge: true }
    );

    if (isSandboxProduct) {
      const nextEntitlements = {
        tier: existingTier,
        active: Boolean(currentUserData.isPremium),
        maxCommunities: maxCommunitiesForTier(existingTier),
        sandboxUnlimited: params.isCurrentlyActive,
        sandboxStatus: params.mappedStatus,
        sandboxExpiresAtEpochMs: params.expiresAtEpochMs,
        updatedAtEpochMs: nowMs,
      };
      tx.set(
        userRef,
        {
          sandboxUnlimited: params.isCurrentlyActive,
          sandboxPurchaseState: params.isCurrentlyActive ? "VERIFIED" : "NONE",
          sandboxSubscriptionStatus: params.mappedStatus,
          sandboxSource: "PLAY_SUBSCRIPTION",
          sandboxExpiresAtEpochMs: params.expiresAtEpochMs,
          sandboxAutoRenewing: params.autoRenewing,
          entitlements: nextEntitlements,
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
    } else if (mappedTier) {
      const effectiveTier: PaidTier | "FREE" = params.isCurrentlyActive ? mappedTier : "FREE";
      const nextEntitlements = {
        tier: effectiveTier,
        active: params.isCurrentlyActive,
        maxCommunities: maxCommunitiesForTier(effectiveTier),
        sandboxUnlimited: existingSandboxActive,
        subscriptionStatus: params.mappedStatus,
        expiresAtEpochMs: params.expiresAtEpochMs,
        autoRenewing: params.autoRenewing,
        updatedAtEpochMs: nowMs,
      };
      tx.set(
        userRef,
        {
          isPremium: params.isCurrentlyActive,
          subscriptionTier: effectiveTier,
          premiumPurchaseState: params.isCurrentlyActive ? "VERIFIED" : "NONE",
          premiumSubscriptionStatus: params.mappedStatus,
          premiumSource: "PLAY_SUBSCRIPTION",
          premiumExpiresAtEpochMs: params.expiresAtEpochMs,
          premiumAutoRenewing: params.autoRenewing,
          entitlements: nextEntitlements,
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
    }

    tx.set(auditRef, {
      productId: params.productId,
      mappedTier: isSandboxProduct ? "SANDBOX" : mappedTier || "FREE",
      isSandboxProduct,
      playState: params.playState,
      status: params.mappedStatus,
      active: params.isCurrentlyActive,
      expiresAtEpochMs: params.expiresAtEpochMs,
      autoRenewing: params.autoRenewing,
      triggerSource: params.triggerSource,
      rtdnEventName: params.rtdnEventName || "",
      tokenHashPrefix: tokenHash.slice(0, 12),
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  });
}

/**
 * (a) HTTPS Callable: `verifyPlaySubscription`
 * Verifies a Google Play subscription purchase token against
 * `androidpublisher.purchases.subscriptionsv2.get` for `com.aistudio.famegram.vkqmxz`,
 * checks `SUBSCRIPTION_STATE_ACTIVE` / `SUBSCRIPTION_STATE_IN_GRACE_PERIOD`,
 * acknowledges unacknowledged active purchases, stores `purchaseTokens/{tokenHash}` -> `uid`,
 * and updates `users/{uid}` entitlements transactionally.
 */
export const verifyPlaySubscription = onCall(async (request) => {
  const authUid = request.auth?.uid;
  if (!authUid) {
    throw new HttpsError("unauthenticated", "Authentication required to verify subscriptions.");
  }

  const requestedUid = String(request.data?.uid || authUid).trim();
  if (requestedUid !== authUid) {
    throw new HttpsError("permission-denied", "Authenticated user does not match target uid.");
  }

  const productId = String(request.data?.productId || "").trim();
  const rawToken = String(request.data?.purchaseToken || "").trim();
  const purchaseToken = rawToken.includes("|") ? rawToken.split("|").slice(1).join("|").trim() : rawToken;

  if (!purchaseToken || !ALLOWED_SUBSCRIPTION_IDS.has(productId)) {
    throw new HttpsError(
      "invalid-argument",
      "Valid purchaseToken and FameGram subscription productId are required."
    );
  }

  const db = getDb();
  const mappedTier = tierForProductId(productId);
  const isSandboxProduct = productId === SANDBOX_MONTHLY_PRODUCT_ID;
  const tokenHash = sha256Hex(purchaseToken);
  const nowMs = Date.now();

  const androidPublisher = buildAndroidPublisherClient();
  if (!androidPublisher) {
    await db.collection("users").doc(authUid).collection("billingAudit").add({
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
    await db.collection("users").doc(authUid).collection("billingAudit").add({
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
    throw new HttpsError(
      "permission-denied",
      "Purchase token does not match the requested FameGram subscription."
    );
  }

  const playState = String(subResponse?.subscriptionState || "SUBSCRIPTION_STATE_UNSPECIFIED");
  const expiryIso = String(matchedItem.expiryTime || "");
  const expiresAtEpochMs = expiryIso ? Date.parse(expiryIso) : 0;
  const autoRenewing = Boolean(matchedItem.autoRenewingPlan?.autoRenewEnabled);
  const { entitled: stateEntitled, status: mappedStatus } = mapPlaySubscriptionState(playState);
  const isCurrentlyActive = stateEntitled && expiresAtEpochMs > nowMs;

  // Acknowledge active unacknowledged purchases on the server so Google Play never auto-refunds
  if (isCurrentlyActive && subResponse?.acknowledgementState === "ACKNOWLEDGEMENT_STATE_PENDING") {
    try {
      await androidPublisher.purchases.subscriptions.acknowledge({
        packageName: FAMEGRAM_PACKAGE_NAME,
        subscriptionId: productId,
        token: purchaseToken,
        requestBody: {},
      });
    } catch {
      // Non-fatal: Android client also calls acknowledgePurchase after verification
    }
  }

  const verifiedEmailLower =
    request.auth?.token?.email_verified === true && typeof request.auth?.token?.email === "string"
      ? request.auth.token.email.trim().toLowerCase()
      : "";

  await syncVerifiedSubscriptionToFirestore({
    uid: authUid,
    userEmailLower: verifiedEmailLower,
    productId,
    purchaseToken,
    playState,
    mappedStatus: isCurrentlyActive ? mappedStatus : mappedStatus === "ON_HOLD" ? "ON_HOLD" : "EXPIRED",
    isCurrentlyActive,
    expiresAtEpochMs,
    autoRenewing,
    triggerSource: "VERIFY_CALLABLE",
  });

  return {
    verified: true,
    active: isCurrentlyActive,
    productId,
    tier: isSandboxProduct ? "SANDBOX" : isCurrentlyActive ? mappedTier || "FREE" : "FREE",
    maxCommunities: isSandboxProduct ? undefined : maxCommunitiesForTier(isCurrentlyActive ? mappedTier || "FREE" : "FREE"),
    status: isCurrentlyActive ? mappedStatus : mappedStatus === "ON_HOLD" ? "ON_HOLD" : "EXPIRED",
    expiresAtEpochMs,
    autoRenewing,
  };
});

/**
 * (b) Pub/Sub Listener: `handlePlayRtdnWebhook`
 * Processes Google Play Real-Time Developer Notifications:
 * - SUBSCRIPTION_RENEWED (2)
 * - SUBSCRIPTION_CANCELED (3)
 * - SUBSCRIPTION_EXPIRED (13)
 * - SUBSCRIPTION_REVOKED (12)
 * - SUBSCRIPTION_ON_HOLD (5)
 * - SUBSCRIPTION_RECOVERED (1)
 * - Plus PURCHASED (4), IN_GRACE_PERIOD (6), RESTARTED (7)
 *
 * Updates `users/{uid}` subscription entitlements in real time without ever deleting
 * existing communities, creator profiles, posts, stories, or user content.
 */
export const handlePlayRtdnWebhook = onMessagePublished(PLAY_RTDN_TOPIC, async (event) => {
  const messageData = event.data.message.data;
  if (!messageData) {
    return;
  }

  let payload: {
    packageName?: string;
    eventTimeMillis?: string;
    subscriptionNotification?: {
      version?: string;
      notificationType?: number;
      purchaseToken?: string;
      subscriptionId?: string;
    };
  };

  try {
    const decoded = Buffer.from(messageData, "base64").toString("utf8");
    payload = JSON.parse(decoded);
  } catch {
    return;
  }

  if (payload.packageName !== FAMEGRAM_PACKAGE_NAME) {
    return;
  }

  const subNotif = payload.subscriptionNotification;
  if (!subNotif?.purchaseToken || !subNotif?.subscriptionId) {
    return;
  }

  const purchaseToken = String(subNotif.purchaseToken).trim();
  const productId = String(subNotif.subscriptionId).trim();
  const notificationType = Number(subNotif.notificationType || 0);
  const rtdnEventName = RTDN_NOTIFICATION_NAMES[notificationType] || `UNKNOWN_${notificationType}`;

  if (!ALLOWED_SUBSCRIPTION_IDS.has(productId)) {
    return;
  }

  const db = getDb();
  const tokenHash = sha256Hex(purchaseToken);
  const tokenSnap = await db.collection("purchaseTokens").doc(tokenHash).get();
  let targetUid = String(tokenSnap.data()?.ownerUid || tokenSnap.data()?.uid || "").trim();

  const androidPublisher = buildAndroidPublisherClient();
  const nowMs = Date.now();

  let playState = "SUBSCRIPTION_STATE_UNSPECIFIED";
  let expiresAtEpochMs = Number(tokenSnap.data()?.expiresAtEpochMs || 0);
  let autoRenewing = Boolean(tokenSnap.data()?.autoRenewing);
  let mappedStatus: MappedSubStatus = "EXPIRED";
  let isCurrentlyActive = false;

  if (androidPublisher) {
    try {
      const res = await androidPublisher.purchases.subscriptionsv2.get({
        packageName: FAMEGRAM_PACKAGE_NAME,
        token: purchaseToken,
      });
      const subData = res.data;
      if (!targetUid) {
        targetUid = String(subData?.externalAccountIdentifiers?.obfuscatedExternalAccountId || "").trim();
      }
      const lineItems = Array.isArray(subData?.lineItems) ? subData.lineItems : [];
      const matchedItem = lineItems.find((item) => item.productId === productId) || lineItems[0];

      playState = String(subData?.subscriptionState || "SUBSCRIPTION_STATE_UNSPECIFIED");
      const expiryIso = String(matchedItem?.expiryTime || "");
      expiresAtEpochMs = expiryIso ? Date.parse(expiryIso) : expiresAtEpochMs;
      autoRenewing = Boolean(matchedItem?.autoRenewingPlan?.autoRenewEnabled);

      const mapped = mapPlaySubscriptionState(playState);
      mappedStatus = mapped.status;
      isCurrentlyActive = mapped.entitled && expiresAtEpochMs > nowMs;

      // Explicitly force REVOKED when notificationType == 12 (SUBSCRIPTION_REVOKED)
      if (notificationType === 12) {
        mappedStatus = "REVOKED";
        isCurrentlyActive = false;
      } else if (notificationType === 5 && !isCurrentlyActive) {
        mappedStatus = "ON_HOLD";
        isCurrentlyActive = false;
      } else if (notificationType === 13) {
        mappedStatus = "EXPIRED";
        isCurrentlyActive = false;
      }

      // Acknowledge delayed UPI/prepaid renewals if Google Play reports pending acknowledgement
      if (isCurrentlyActive && subData?.acknowledgementState === "ACKNOWLEDGEMENT_STATE_PENDING") {
        try {
          await androidPublisher.purchases.subscriptions.acknowledge({
            packageName: FAMEGRAM_PACKAGE_NAME,
            subscriptionId: productId,
            token: purchaseToken,
            requestBody: {},
          });
        } catch {
          // Non-fatal
        }
      }
    } catch {
      // Fallback safely for terminal revocation/expiration/hold events if Play API is transiently unreachable
      if (notificationType === 12) {
        playState = "SUBSCRIPTION_STATE_EXPIRED";
        mappedStatus = "REVOKED";
        isCurrentlyActive = false;
      } else if (notificationType === 13) {
        playState = "SUBSCRIPTION_STATE_EXPIRED";
        mappedStatus = "EXPIRED";
        isCurrentlyActive = false;
      } else if (notificationType === 5) {
        playState = "SUBSCRIPTION_STATE_ON_HOLD";
        mappedStatus = "ON_HOLD";
        isCurrentlyActive = false;
      } else {
        // Re-throw on transient errors for active/renewal notifications so Pub/Sub retries
        throw new Error(`Transient Play API error handling RTDN ${rtdnEventName}`);
      }
    }
  } else {
    // No Play credentials configured yet: cannot verify renewals safely
    return;
  }

  if (!targetUid) {
    return;
  }

  await syncVerifiedSubscriptionToFirestore({
    uid: targetUid,
    productId,
    purchaseToken,
    playState,
    mappedStatus,
    isCurrentlyActive,
    expiresAtEpochMs,
    autoRenewing,
    triggerSource: "RTDN_WEBHOOK",
    rtdnEventName,
  });
});
