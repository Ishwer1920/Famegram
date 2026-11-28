# FameGram — Google Play Store Release & Production Setup Guide

This guide documents every technical, backend, notification, real-time media, and Google Play Console step required to ship **FameGram v4.0.0** (`com.aistudio.famegram.vkqmxz`) to **Google Play Internal / Closed Testing** and **Production**.

---

## 1. Release Artifacts & Versioning

- **Package Name (`applicationId`)**: `com.aistudio.famegram.vkqmxz`
- **Version**: `versionCode = 4`, `versionName = "4.0.0"`
- **Target / Compile SDK**: Android API 36 (`minSdk = 24`)
- **Build Commands**:
  - Debug APK (for direct phone testing): `gradle :app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
  - Debug AAB: `gradle :app:bundleDebug` → `app/build/outputs/bundle/debug/app-debug.aab`
  - Release AAB (requires upload keystore env vars `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`): `gradle :app:bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`

---

## 2. Dual Google Play Billing Setup (Strictly Separate Products)

FameGram uses the official **Google Play Billing Library (`billing-ktx:7.1.1`)** in `PlayBillingManager.kt` with two completely independent products:

### Product A: FameGram Premium Monthly (`SUBS` — ₹1,999 INR / month)
1. Upload a signed `.aab` to **Internal testing** first.
2. In Play Console, go to **Monetize with Play → Products → Subscriptions → Create subscription**:
   - **Product ID**: `famegram_premium_monthly` *(matches `QuotaAndLoyaltyEngine.PREMIUM_PRODUCT_ID`)*
   - **Name**: `FameGram Premium Monthly`
   - **Base Plan**: Monthly recurring (`P1M`), auto-renewing, **₹1,999 INR / month**.
   - **Benefits**: `Unlimited AI Direct Messages, Posts, Stories, Likes, Comments, Premium Creator Badge, and Full Analytics.`
3. Activate the base plan and subscription.

### Product B: FameGram Sandbox Lifetime (`INAPP` — ₹99 INR one-time)
1. In Play Console, go to **Monetize with Play → Products → One-time products (In-app products) → Create product**:
   - **Product ID**: `famegram_sandbox_lifetime` *(matches `QuotaAndLoyaltyEngine.SANDBOX_PRODUCT_ID`)*
   - **Name**: `FameGram Sandbox Mode (Lifetime)`
   - **Price**: **₹99 INR** one-time purchase.
   - **Description**: `Unlock unlimited Sandbox Follower Generator and creator testing tools forever.`
2. Activate the product. *(Premium NEVER unlocks Sandbox, and Sandbox NEVER unlocks Premium.)*

### Zero-Trust Server-Side Verification & 3 Access Codes
- The Android client **never** grants Play Billing entitlements locally; it writes `PENDING_VERIFICATION` + `purchaseToken` and waits for backend verification.
- Reference Cloud Functions are ready in `/functions/src/index.ts`:
  - `verifyGooglePlayPurchase` — validates `famegram_premium_monthly` (`purchases.subscriptionsv2.get`) and `famegram_sandbox_lifetime` (`purchases.products.get`), then writes verified entitlements using Firebase Admin SDK.
  - `redeemAccessCode` — validates the 3 access codes (`wasted` → Lifetime Premium + Lifetime Sandbox, `12345` → 1-year Sandbox, `1234` → 1-month Premium) securely on the server for release builds.
- **CRITICAL BEFORE PRODUCTION LAUNCH**: Remove the `devAccessCodeEntitlementUnlock()` branch in `firestore.rules` (leaving only `entitlementsUnchanged()`) and redeploy rules once `/functions` is deployed.

---

## 3. Firebase Cloud Messaging (FCM) & Cloud Functions Deployment

FameGram v4.0.0 includes full Android Push Notifications (`FameGramMessagingService`, **7 Android Notification Channels** including `famegram_calls` and `famegram_live_activity`, WorkManager `WorldSyncWorker`, first-run non-nagging onboarding dialog, foreground animated banners, and deep-link navigation).

### Deploy Backend Functions (`/functions`)
1. Install dependencies & compile TypeScript:
   ```bash
   cd functions && npm install && npm run build
   ```
2. Deploy to your Firebase project:
   ```bash
   firebase deploy --only functions,firestore:rules
   ```
3. Deployed functions:
   - `dispatchFcmOnNotificationCreated`: triggers on `users/{userId}/notifications/{notificationId}` writes, checks user's `preferences/notifications` (master toggle, quiet hours, 14 category switches, lock-screen privacy), and pushes FCM messages with high priority for DMs, Calls, Live Streams, and Collaborations.
   - `scheduledRealWorldSimulationTick`: runs every 30 minutes to progress active posts/stories on the server for offline users and queue grouped catch-up notifications.
   - `redeemAccessCode` & `verifyGooglePlayPurchase`: callable functions for production monetization & code redemption.

### Real-Time Cross-Device Live Streaming & WebRTC Calling (Optional External Infrastructure)
- Local **CameraX** front/rear preview & shutter capture, camera-off avatar fallback, `MediaRecorder`/`MediaPlayer` voice notes, and **Firestore real-time signaling/chat/call-history/group-chats** work immediately on device with zero extra keys.
- To relay live audio/video streams between **two separate physical devices** in production, configure your TURN/ICE server or managed SFU endpoint (e.g., LiveKit, Agora, or Coturn) in the **AI Studio Secrets panel** using the placeholders declared in `.env.example`:
  - `WEBRTC_ICE_SERVER_URL`
  - `LIVE_STREAM_SFU_ENDPOINT`

### Android 13+ Notification, Camera & Audio Permissions
- `POST_NOTIFICATIONS` is requested via a single non-nagging first-run onboarding prompt (Continue / Skip) and can be managed anytime in **Settings → Push Notifications** (`NotificationSettingsScreen`).
- `CAMERA` and `RECORD_AUDIO` are declared with optional `<uses-feature android:required="false" />` and requested strictly on-demand when entering **Go Live**, **Camera Capture**, **Voice/Video Calls**, or **Voice Notes**.

---

## 4. Firebase & App Check Verification

- **Firestore Database**: `ai-studio-android-famegram-0d272072-ff4f-4a0f-baa0-f0c5ff9fe0a5`
- **Authentication**: Google Sign-In via Jetpack `CredentialManager`. Add Play App Signing **SHA-1** and **SHA-256** fingerprints from Play Console (**Setup → App signing**) into **Firebase Console → Project Settings → Android App**.
- **Firebase App Check**: Register **Play Integrity** in Firebase App Check using your Play Console SHA-256 fingerprint before production launch.

---

## 5. Google Play Policy & Data Safety Checklist

| Play Console Section | Recommended Declaration / Status |
|---|---|
| **Data Safety — Personal Info** | Name, Email address, User IDs collected via Google Sign-In for account management & cloud sync. Encrypted in transit. |
| **Data Safety — User Content** | User-created captions, comments, simulated posts/stories, collaborations, and AI chat messages stored privately under user's Firebase UID. |
| **Data Safety — Device IDs** | Firebase Cloud Messaging (FCM) registration token stored under `users/{userId}/fcmTokens` solely for delivering user-configurable creator notifications. |
| **Account Deletion** | Implemented in-app under **Settings → Account Control → Delete Account & All Data** (erases profile, posts, stories, DMs, notifications, collaborations, FCM tokens, preferences + Firebase Auth account). |
| **Media Permissions** | Zero broad storage permissions (`READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` are NOT declared). Uses Android Photo Picker (`PickVisualMedia`). |
| **Notifications Permission** | `POST_NOTIFICATIONS` (Android 13+) requested with clear user consent and 12 granular category controls + Quiet Hours. |
| **User-Generated Content & AI Safety** | In-app Report Content, Block Account, Blocked Accounts Manager, Community Guidelines, and persistent Fictional AI Simulation disclosures. |
| **Store Listing Assets** | Original FameGram branding only; no third-party trademarks or logos. |

---

## 6. Device QA Verification Checklist

1. **Real-World Timeline**: Publish a post & story → verify counts start at `0` and grow gradually (no instant 25-second dump). In debug builds, verify **Settings → Timeline Speed (`1x`/`10x`/`60x` and `+1h`/`+6h`/`+24h`)** and close/reopen offline catch-up without duplicate increments.
2. **Push Notifications**: Open **Settings → Push Notifications** → grant `POST_NOTIFICATIONS` → send a Test Notification → verify foreground animated banner + background system tray notification + deep-link tap navigation + Quiet Hours + 12 category toggles.
3. **Dual Billing & 3 Codes**: Verify `famegram_premium_monthly` (₹1,999/mo SUBS) and `famegram_sandbox_lifetime` (₹99 lifetime INAPP) remain separate; test `wasted`, `12345`, and `1234` in debug build.
4. **Collaborations & Directory**: Open **Explore** (test all 12 celebrity categories) and **Creator Dashboard → Collabs** (create, accept, negotiate, complete a collaboration).
5. **Core Features**: Verify ExoPlayer Reels & Video Stories, Immersive Story Viewer & Owner Viewers Panel, 10-role AI Direct Messages, and Account Deletion.
