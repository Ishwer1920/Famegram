# FameGram — Google Play Store Release & Production Setup Guide

This guide documents every technical, backend, notification, real-time media, and Google Play Console step required to ship **FameGram v5.2.0** (`versionCode = 6`, `com.aistudio.famegram.vkqmxz`) to **Google Play Internal / Closed Testing** and **Production**.

---

## 1. Release Artifacts, R8 ProGuard & Versioning

- **Package Name (`applicationId`)**: `com.aistudio.famegram.vkqmxz`
- **Version**: `5.2.0` (`versionCode = 6`)
- **Target / Compile SDK**: Android API 36 (`minSdk = 24`)
- **R8 / ProGuard**: Production keep rules for Firestore models (`com.example.model.**`), Firebase SDKs, Play Billing, Credential Manager, WorkManager, FCM, Media3, and CameraX are configured in `app/proguard-rules.pro`.
- **Build Commands** (use `gradle`, never `./gradlew`):
  - Debug APK (for direct device testing): `gradle :app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
  - Debug AAB: `gradle :app:bundleDebug` → `app/build/outputs/bundle/debug/app-debug.aab`
  - Release AAB (requires upload keystore env vars `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`): `gradle :app:bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`

---

## 2. Google Play Billing Setup (4 Strictly Separate 1-Month Subscriptions)

FameGram uses the official **Google Play Billing Library (`billing-ktx:7.1.1`)** in `PlayBillingManager.kt` with **four independent 1-month recurring subscriptions (`ProductType.SUBS`, base plan `P1M`)**:

### Premium Plans (3 Monthly Tiers — NEVER grant Sandbox)
1. **Basic (`₹599 INR / month`)** — Product ID: `famegram_basic_monthly`
2. **Pro (`₹999 INR / month`)** — Product ID: `famegram_pro_monthly`
3. **Max (`₹1,999 INR / month`)** — Product ID: `famegram_max_monthly`

### Strictly Separate Sandbox Membership (Settings → Sandbox ONLY — NEVER grants Premium)
4. **Sandbox Monthly (`₹99 INR / month`)** — Product ID: `famegram_sandbox_monthly`

Create and activate all 4 subscriptions in **Play Console → Monetize with Play → Products → Subscriptions** after uploading your signed `.aab` to Internal Testing.

### Zero-Trust Server-Side Verification & Anti-Fraud Token Binding
- The Android client **never** grants Play Billing entitlements locally; it writes `PENDING_VERIFICATION` + `purchaseToken` and waits for backend verification.
- `/functions/src/index.ts` implements real Google Play Developer API (`googleapis` `androidpublisher` v3 `purchases.subscriptionsv2.get`) verification in `verifyGooglePlayPurchase`:
  - Verifies package `com.aistudio.famegram.vkqmxz` and matches the requested monthly SKU (`famegram_basic_monthly`, `famegram_pro_monthly`, `famegram_max_monthly`, `famegram_sandbox_monthly`).
  - Evaluates subscription state (`ACTIVE`, `IN_GRACE_PERIOD`, `CANCELED`, `ON_HOLD`, `PAUSED`, `EXPIRED`) and `expiryTime`.
  - Binds each purchase token hash (`purchaseTokens/{sha256}`) to a single UID to prevent cross-account token replay.
  - Acknowledges unacknowledged active subscriptions server-side and transactionally writes `users/{uid}` entitlements + `users/{uid}/billingAudit`.
- **Required Server Configuration**:
  1. Create a Google Cloud Service Account with **Google Play Android Developer API** access and grant it *View financial data* + *Manage orders and subscriptions* in **Play Console → Users and permissions**.
  2. Configure the service account JSON as `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` in Firebase Functions environment/secrets before deploying.
- **CRITICAL BEFORE PRODUCTION LAUNCH**: Remove the dev access-code update branch in `firestore.rules` and redeploy rules once `/functions` is deployed.

---

## 3. Firebase Cloud Messaging (FCM) & Cloud Functions Deployment

FameGram includes full Android Push Notifications (`FameGramMessagingService`, **8 Android Notification Channels**, WorkManager `WorldSyncWorker` with `LOCAL_DISPLAYED` deduplication, first-run non-nagging onboarding dialog, foreground animated banners, `OPEN_FAMEGRAM_DEEP_LINK` intent-filter, timezone-aware Quiet Hours, and deep-link navigation with open-status tracking):

1. `famegram_messages` — Direct Messages (HIGH)
2. `famegram_calls` — Calls (HIGH)
3. `famegram_social_activity` — Social Activity (DEFAULT)
4. `famegram_reels_stories` — Reels and Stories (DEFAULT)
5. `famegram_creator_opportunities` — Creator Opportunities (HIGH)
6. `famegram_live_activity` — Live Events (HIGH)
7. `famegram_admin_announcements` — Admin Announcements (DEFAULT)
8. `famegram_important_updates` — Important Account Updates (HIGH)

### Deploy Backend Functions (`/functions`)
1. Install dependencies & compile TypeScript (`functions/tsconfig.json` included):
   ```bash
   cd functions && npm install && npm run build
   ```
2. Deploy to Firebase project `gen-lang-client-0077519599`:
   ```bash
   firebase deploy --only functions,firestore:rules
   ```
3. Deployed functions (all bound to named Firestore DB `ai-studio-android-famegram-0d272072-ff4f-4a0f-baa0-f0c5ff9fe0a5`):
   - `dispatchFcmOnNotificationCreated`: triggers on `users/{userId}/notifications/{notifId}`, skips already-displayed local alerts (`LOCAL_DISPLAYED`), checks all **18 user notification categories** + user-timezone Quiet Hours + lock-screen preview privacy, pushes via FCM Admin SDK with `OPEN_FAMEGRAM_DEEP_LINK`, logs token-redacted diagnostics to `notificationDiagnostics`, and prunes invalid tokens.
   - `dispatchAdminAnnouncement`: cursor-paginated fan-out across all matching users (page size 400 + chunked `WriteBatch`) without overwriting existing documents.
   - `scheduledRealWorldSimulationTick`: runs every 30 minutes with cursor pagination (`systemJobs/worldSyncCursor`) so large user bases are scanned fairly without starving users.
   - `verifyGooglePlayPurchase`, `redeemAccessCode`, `verifyAdminAccess`, `updateGlobalAdminConfig`, and `createPromotionAtomic`.

### Real-Time Cross-Device Live Streaming & WebRTC Calling (Optional External Infrastructure)
- Local **CameraX** front/rear preview & shutter capture, camera-off avatar fallback, `MediaRecorder`/`MediaPlayer` voice notes, and **Firestore real-time signaling/chat/call-history/group-chats** work immediately on device with zero extra keys.
- To relay live audio/video streams between **two separate physical devices** in production, configure your TURN/ICE server or managed SFU endpoint in the **AI Studio Secrets panel** using the placeholders declared in `.env.example`:
  - `WEBRTC_ICE_SERVER_URL`
  - `LIVE_STREAM_SFU_ENDPOINT`

### Android 13+ Notification, Camera & Audio Permissions
- `POST_NOTIFICATIONS` is requested via a single non-nagging first-run onboarding prompt (Continue / Skip) and can be managed anytime in **Settings → Push Notifications** (`NotificationSettingsScreen`).
- `CAMERA` and `RECORD_AUDIO` are declared with optional `<uses-feature android:required="false" />` and requested strictly on-demand when entering **Go Live**, **Camera Capture**, **Voice/Video Calls**, or **Voice Notes**.

---

## 4. Firebase, Google Sign-In & App Check Verification

- **Firebase Project**: `gen-lang-client-0077519599`
- **Firestore Database**: `ai-studio-android-famegram-0d272072-ff4f-4a0f-baa0-f0c5ff9fe0a5`
- **Authentication**: Google Sign-In via Jetpack `CredentialManager` (`GetSignInWithGoogleOption` full multi-account picker). Add Play App Signing **SHA-1** and **SHA-256** fingerprints from Play Console (**Setup → App signing**) into **Firebase Console → Project Settings → Android App**, and re-download `google-services.json` if new OAuth clients are generated.
- **Firebase App Check**: Register **Play Integrity** in Firebase App Check using your Play Console SHA-256 fingerprint before production launch.

---

## 5. Google Play Policy & Data Safety Checklist

| Play Console Section | Status / Implementation |
|---|---|
| **Data Safety — Personal Info** | Name, Email address, and Firebase UID collected via Google Sign-In for account management & cloud sync. Encrypted in transit. |
| **Data Safety — User Content** | User-created posts, reels, stories, collaborations, communities, promotions, and AI chat messages stored in Cloud Firestore with owner-scoped security rules. |
| **Data Safety — Device IDs** | FCM registration token + IANA timezone stored under `users/{userId}/fcmTokens` solely for user-configurable notifications; deactivated before sign-out. |
| **Backup & Data Extraction** | `backup_rules.xml` & `data_extraction_rules.xml` explicitly exclude guest session and Firebase Auth/AppCheck/FCM SharedPreferences. |
| **Account Deletion** | Implemented in-app under **Settings → Account Control → Surrender (Delete Account & All Data)** with Google reauthentication, warning confirmation, full Firestore subcollection + Auth deletion, and clean game restart. |
| **Media Permissions** | Zero broad storage permissions (`READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` are NOT declared). Uses zero-permission Android Photo Picker (`PickVisualMedia`). |
| **Notifications Permission** | `POST_NOTIFICATIONS` (Android 13+) requested with clear rationale, **8 Android channels**, **18 granular category switches**, Quiet Hours (user timezone), and Lock-Screen Privacy toggle. |
| **User-Generated Content & AI Safety** | In-app Report Content, Block/Restrict Account, 3-strike per-conversation AI moderation with free Appeal flow, Community Guidelines, and persistent Fictional AI Simulation disclosures. |
| **Store Listing Assets** | Original FameGram branding only; no third-party trademarks or logos. |

---

## 6. Physical Device QA Verification Checklist

1. **Multi-Account Google Sign-In & Guest Upgrade**: Sign in with two different Gmail accounts, test Switch Account, Guest Mode → Link Google Account upgrade, and Surrender (Delete Account) full reset.
2. **Real Push Notifications (Physical Device + Deployed Cloud Functions)**:
   - Grant `POST_NOTIFICATIONS` and verify FCM token appears in `users/{uid}/fcmTokens/tok_<hex>` with `active: true` and your `timezoneId`.
   - Test **foreground** (in-app animated banner), **background**, **closed app**, **locked screen** (with Hide Preview toggle), **notification tap deep-link routing** (`OPEN_FAMEGRAM_DEEP_LINK`), and **sign-out token deactivation** (`active: false`).
   - Verify Quiet Hours suppresses normal notifications during your local quiet window while allowing `URGENT`/`CRITICAL` security alerts.
3. **Google Play Billing (Internal Testing Track)**: Test all 4 monthly subscriptions (`famegram_basic_monthly` ₹599, `famegram_pro_monthly` ₹999, `famegram_max_monthly` ₹1,999, `famegram_sandbox_monthly` ₹99), Restore Subscriptions after reinstall/account recreation on the same Play account, and verify strict Premium vs Sandbox separation.
4. **Media, Reels, Stories, Live & Calls**: Scroll rapidly through Reels, background/resume app (verify only the active Reel plays), test Discovery Reel Share sheet, double-tap Story reactions, Go Live CameraX + Slow Chat + Quick Reactions, and Voice/Video Calls with permission toggling.
5. **Admin Dashboard & RBAC**: Sign in with `ishwer1920@gmail.com`, verify 2-step Admin credential unlock, test Global Feature Controls, Targeted Announcement fan-out, and Notification Diagnostics viewer.
