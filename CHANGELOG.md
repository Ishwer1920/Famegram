# FameGram Changelog

## v5.0.0 — Master Product Development Upgrade: Brand Intro, 6-Step Onboarding, 3 Monthly Premium Tiers, Separate Sandbox, AI Moderation, Live Superstar Scale & Story Top Viewers

### Animated Brand Intro & 6-Step Guided Onboarding (`AnimatedBrandIntroScreen.kt`, `OnboardingScreen.kt`)
- Added **Phase 1 Animated Brand Intro** (`AnimatedBrandIntroScreen`) featuring a custom Compose `Canvas` copper-gold lightning trace drawing the FameGram `F` monogram, crisp `Skip` control, and smooth automatic transition.
- Added **Phase 2 6-Step Guided Onboarding** (`OnboardingScreen`) with automatic Firestore step persistence & interrupted-session resume, DOB 13+ validation (`OnboardingValidator`), optional voluntary gender, 15 interest tags, content preferences, avatar + privacy toggle + live profile preview, and completion summary.

### Post-Onboarding Premium Intro, 3 Monthly-Only Premium Tiers & Strictly Separate Sandbox (`PremiumIntroAndSandboxScreens.kt`, `PremiumMembershipScreen.kt`, `PlayBillingManager.kt`)
- Added **Phase 3 Post-Onboarding Premium Intro Pop-Up** (`PremiumIntroPopup`) with exact title *"Make More of Your FameGram Experience"* and subtitle *"Unlock more ways to connect, create, discover and grow."*, **zero prices on first presentation**, and a gentle dismissible `CompactPremiumPromoBanner` with 24h frequency cap.
- Upgraded monetization to **3 Monthly-Only Premium Tiers** (INR, 1 month only, no yearly plans) with a central `TierEntitlements` matrix (`QuotaAndLoyaltyEngine`):
  - **Basic (`₹599/month`)** — `famegram_basic_monthly`
  - **Pro (`₹999/month`)** — `famegram_pro_monthly`
  - **Max (`₹1,999/month`)** — `famegram_max_monthly`
- Enforced **strict Sandbox separation**: **Sandbox Monthly (`₹99/month`, `famegram_sandbox_monthly`)** lives exclusively under **Settings → Sandbox** (`SandboxMembershipScreen`), is NEVER listed inside Basic/Pro/Max, and is NEVER granted by Premium plans. Every tier and Sandbox includes an independent *"Have an access code?"* option.

### Fixed Gemini AI Messaging & Per-Conversation 3-Strike Moderation (`AiChatRepository.kt`, `ModerationEngine.kt`, `DirectMessagesScreen.kt`)
- Fixed Gemini AI chat reliability with `gemini-2.5-flash` primary + `gemini-2.5-flash-lite` automatic fallback, strict alternating `user`/`model` history sanitization (`AiChatRepository.sanitizeHistory`), streaming with unary fallback, backoff retry, and guaranteed `try/catch/finally` state cleanup.
- Added **Per-Conversation 3-Strike AI Moderation** (`ModerationEngine`) with exact Warnings 1–3, educational/safety context protection, strict per-thread blocking (never disables unrelated chats; applies identically to **FameGram Admin AI**), and a **free Appeal/Review flow** persisted in `users/{userId}/moderationAppeals/{appealId}`.

### Final UI Direction, Transparent Discovery, Live Superstar Scale & Story Top Viewers
- Updated theme (`Color.kt`, `Theme.kt`) to the **Warm Copper/Terracotta (`#D9733F`) + Deep Matte Charcoal (`#0B0A0C`)** Final UI Direction, with `For You | Following | Communities` Home Feed tabs and transparent **Discovery Preferences** (women/men/all creators via voluntary metadata, priority tags, celebrity/new-creator boosts) in Explore.
- Upgraded **Live Stream Audience Simulation** (`LiveAudienceSimulationEngine`, `GoLiveScreen`) to scale stochastically up to **10M–50M+** concurrent simulated viewers for 1B-follower superstars (configurable cap default `100,000,000`, aggregate counts only), added **Slow Chat Mode** toggle + cooldown/pacing, and added **Five Quick Live Reactions** (`❤️ 🔥 😂 👏 😮`) with floating animations.
- Upgraded **Story Viewers** (`StoryTopViewerEngine`, `StoryViewerScreen`) to show full sorted viewers under `1M` followers and a dedicated **Top Viewers** section (default `35`, configurable `30–100`) at `>= 1M` followers while preserving separate total view counts.
- Updated & deployed `/firestore.rules` (refactored into shallow validators + `moderationAppeals` rules), updated `/functions/src/index.ts` for all 4 monthly Play subscriptions, and added `MasterUpgradeV5Test.kt`.

---

## v4.0.0 — Complete Editorial UI Redesign, Go Live Studio, Live Voice/Video Calling & Modern Creation Suite

### Editorial Charcoal & Glass Design System (`EditorialGlassComponents.kt`)
- Redesigned primary visual chrome with matte charcoal dark surfaces (`#0A0A0C` / `#131317`), translucent glass pills with hairline borders (`GlassPillSurface`, `GlassCircleButton`), crimson `LIVE` badge (`LiveBadgePill`), animated audio waveform (`LiveAudioWaveformIndicator`), and a floating circular bottom navigation bar (`FloatingEditorialBottomDock`) with a central luminous `+` orb opening the **6-mode Modern Create Menu (`ModernCreateMenuSheet`)**: Upload Image, Upload/Record Video, Create Reel, Create 24h Story, Go Live, and Schedule Post.
- Added reference-inspired **Creator Cred Circular Ring Gauge (`CreatorCredCircularGauge`)** to the Creator Dashboard Analytics tab and **Staggered Editorial Collage (`StaggeredEditorialCollage`)** + **Live Now** strip + **Trending Hashtags** + unified search to Explore.

### Go Live Studio (`GoLiveScreen.kt`, `CameraXPreview.kt`, `RealtimeSessionEngine.kt`)
- Integrated **Android CameraX (`1.5.0`)** with real front/rear camera preview, camera toggle, microphone toggle, and a clean editorial **camera-off circular avatar/emblem fallback** (`CameraOffAvatarCanvas`).
- Added Pre-Live setup (stream title, category, audience, cover photo picker, hardware toggles) and full-screen cinematic Live Studio (crimson `LIVE` badge, live timer, 2x3 multi-guest stage, Firestore-persisted live chat, viewer moderation/mute, heart reactions, share intent, and transparent WebRTC/SFU transport status).

### Live Voice & Video Calling & Call History (`LiveCallScreen.kt`)
- Added one-to-one **Voice & Video Call** triggers from DM Chat Rooms and Persona Profiles, with full-screen call overlay (`LiveCallScreen`) featuring animated top waveform, floating top-left PiP CameraX self-preview with live timer, camera-off avatar fallback, Accept/Decline/End, Mute, Camera On/Off, Flip Camera, and Speaker controls.
- Added persistent **Call History (`CallHistoryScreen`)** backed by Firestore (`users/{userId}/calls/{callId}`) with one-tap redial and incoming call preview.

### Upgraded Content Creation, Home Feed & Profile (`CreateContentScreen.kt`, `HomeFeedScreen.kt`, `ProfileScreen.kt`)
- Upgraded Create Studio to 5 tabs (**Photo**, **Video**, **Reel**, **24h Story**, **Schedule Post**) plus direct **Go Live** launch:
  - **Multi-Image Photo Carousel (1–5 photos)** + CameraX live shutter capture + aspect ratio crop (`4:5`, `1:1`, `16:9`), rotate, 5 filter presets (`ORIGINAL`, `NOIR`, `WARM`, `CINEMA`, `FADE`), Brightness/Contrast/Saturation sliders, Alt Text, and Audience controls.
  - **Video Post & Reels** with ExoPlayer preview and start/end trim sliders.
  - **24h Stories** with Mentions, Location, Interactive Poll, Question Prompt, Countdown Timer, Link Sticker, and Audience selector.
  - **Schedule Post** queued on the real-world timeline with `SCHEDULED` badge in Home Feed.
- Added **HorizontalPager multi-image carousel**, active Live Now strip, Go Live pill, and **Edit Own Post** dialog (`caption`, `location`, `altText`, `audience`, `hideComments`) to Home Feed; upgraded Profile to 4 tabs (**Posts**, **Reels & Videos**, **Tagged**, **Saved**) with a Go Live cover button.

### Upgraded Direct Messaging, Voice Notes & Group Chats (`DirectMessagesScreen.kt`, `GroupChatRoomScreen.kt`, `VoiceRecorderController.kt`)
- Added real **MediaRecorder / MediaPlayer Voice Messages** (`VoiceNoteController`) with live recording timer, cancel, preview, and inline audio playback inside both 1-on-1 DMs and Group Chats.
- Added **Copy** and **Forward** message actions, **Voice/Video Call** buttons, **Call History** button, and full **Group Chats** (`users/{userId}/groupChats/{groupId}`) with group creation, participant Add/Remove, and Admin controls.

### Upgraded Push Notifications (7 Channels + First-Run Onboarding)
- Added 2 new Android Notification Channels (`famegram_calls` and `famegram_live_activity`, bringing total to **7 channels**) synced with Cloud Functions (`/functions/src/index.ts`) and **14 granular toggles** in `NotificationSettingsScreen`.
- Added a non-nagging first-run **Notification Permission Onboarding Dialog** (*"Stay connected with FameGram..."* with Continue & Skip).
- Updated and deployed zero-trust `/firestore.rules` for `liveSessions` + `chat`, `calls`, and `groupChats` + `messages`.

---

## v3.0.0 — Ultimate Master Upgrade: Real-World Timeline, Push Notifications, Dual Play Billing & Collaborations

### Real-World Persistent Timeline & Multi-Day Gradual Engagement (`WorldClockEngine`)
- Replaced 25-second accelerated engagement rollouts with a **1:1 Real-World Persistent Timeline** (`1 real second = 1 simulated second`).
- Posts & Reels now start at `0` and grow naturally across **Initial Minutes (~3%) → 1h (~12%) → 6h (~36%) → 24h (~72%) → Days 2–3 (~89%) → Days 4–7 (~97%) → Long-Tail**, while Stories progress across their **24-hour** lifespan.
- Added deterministic **Offline Catch-Up** (running on app launch, `ON_RESUME`, and periodic `WorkManager` sync) with duplicate-replay prevention (`lastSimulatedEpochMs`), returning followers, offline AI persona messages, and collaboration triggers.
- Added **debug-only Timeline Speed Controls** (`1x / 10x / 60x` + `+1h / +6h / +24h` jump) in Settings (`BuildConfig.DEBUG` gated).

### Full Android Push Notification System (FCM + WorkManager + In-App Banners)
- Added **Firebase Cloud Messaging (`FameGramMessagingService`)** with automatic FCM token sync to `users/{userId}/fcmTokens/{tokenId}`.
- Created **5 Android Notification Channels** (`famegram_messages`, `famegram_social_activity`, `famegram_creator_opportunities`, `famegram_game_events`, `famegram_system_updates`) with sound, vibration, lock-screen privacy, notification grouping, and quiet hours enforcement.
- Added **Jetpack WorkManager (`WorldSyncWorker`)** for battery-aware background progression & notifications when the app is closed.
- Added **Notification Settings Screen** (`NotificationSettingsScreen.kt`) with Android 13+ `POST_NOTIFICATIONS` permission rationale & launcher, system settings deep-link, Test Notification trigger, Quiet Hours, Lock-Screen Privacy, and **12 granular category toggles**.
- Added **Animated Foreground In-App Notification Banner** (`InAppNotificationBus`) and **Deep-Link Intent Routing** (`MainActivity` `onCreate` & `onNewIntent`) to DM chat rooms, Home Feed, Collaborations, Creator Dashboard, and Notifications.
- Added **Firebase Cloud Functions TypeScript backend** (`/functions/src/index.ts`) for FCM dispatch, scheduled real-world simulation ticks, server-side access code redemption, and Google Play Billing verification.

### Dual Google Play Billing & Unified 3-Code Access System
- **FameGram Premium Monthly**: `famegram_premium_monthly` (`₹1,999 INR / month`, `BillingClient.ProductType.SUBS`).
- **Sandbox Mode Lifetime**: `famegram_sandbox_lifetime` (`₹99 INR lifetime`, `BillingClient.ProductType.INAPP`), strictly separate from Premium.
- **3 Access Codes** (debug builds unlock via Firestore for QA; release builds require backend Cloud Function validation):
  - `wasted` → Lifetime Premium + Lifetime Sandbox
  - `12345` → Sandbox for 1 year
  - `1234` → Premium for 1 month
- Fixed stale `"₹1,999 one-time lifetime"` UI copy in Settings.

### Expanded Celebrity Directory (12 Categories) & Collaborations / Creator Events
- Expanded `CelebrityCatalog` across all **12 categories** (`Bollywood`, `Hollywood`, `Punjabi Entertainment`, `Musicians`, `Athletes`, `Footballers`, `Cricket Players`, `YouTubers`, `Streamers`, `Models`, `Entrepreneurs`, `Influencers`) and wired them into Explore filters.
- Built `CollaborationsAndEventsScreen.kt` with Firestore persistence (`users/{userId}/collaborations/{collabId}`) supporting Accept, Negotiate, Reject, and Complete workflows for Joint Posts/Reels, Brand Launches, VIP Events, and Award Ceremonies.
- Updated `firestore.rules` for all new fields/subcollections and added `WorldClockAndNotificationsTest.kt`.

---

## v2.1.0 — Final Master Upgrade: Monthly Premium, Immersive Story Viewer & 10-Role AI Messaging

### FameGram Premium Monthly Subscription (`₹1,999/month`) & Dual Unlock System
- Upgraded Google Play Billing (`PlayBillingManager`) to **Monthly Recurring Subscription** (`BillingClient.ProductType.SUBS`, product ID `famegram_premium_monthly`, ₹1,999 INR / month) with offer token selection, subscription restoration, and zero-trust backend verification handoff (`purchases.subscriptionsv2.get`).
- Added **Option A Access Code Redemption** (`wasted` unlocks a 30-day Premium entitlement in debug builds with celebratory `PremiumUnlockedCelebrationDialog`; release builds route to backend validation).
- Added centralized `QuotaConfig` for all 5 rolling 24-hour free limits (`20 DMs`, `3 Posts`, `5 Stories`, `100 Likes`, `30 Comments`) and expiration-aware `hasActivePremiumEntitlement(...)` checks.
- Updated `firestore.rules` & `firebase-blueprint.json` with subscription status, source, expiration, and auto-renewing fields.

### Full-Screen Immersive Story Viewer & Owner-Only Viewers Panel
- Built `InteractiveStoryViewerScreen` (`StoryViewerScreen.kt`) with multi-account & multi-segment story decks (`StoryDeckNavigator`):
  - **Tap right / left** to advance or rewind segments and seamlessly transition between accounts.
  - **Long-press** to pause playback and release to resume.
  - **Double-tap** to like with animated heart burst and haptic feedback.
  - **Swipe left / right** to switch accounts and **swipe down** to close smoothly.
  - **Owner-Only Viewers Panel (Swipe Up)**: Top horizontal story thumbnail switcher with live view counts, total views/likes/Delete bar, and rich viewer rows showing heart badges, emoji reaction badges, online green dots, profile navigation, and direct **Message** buttons.
  - **Other Creators' Stories**: Quick Reactions bar (`😂 😮 😍 😢 👏 🔥`) with floating emoji burst animations and a `Send message` DM reply composer (Viewers Panel is strictly hidden on other accounts' stories).
- Upgraded progressive story rollouts to populate structured viewer records (`StoryViewerEntry`) with realistic likes, emoji reactions, and online status.

### All 10 AI Personality Roles & Upgraded Direct Messaging
- Expanded `ContactRole` and `CelebrityCatalog` to all **10 AI personality types** (`Stranger`, `Regular Follower`, `Fan`, `Friend`, `Best Friend`, `Influencer`, `Rival`, `Brand`, `Celebrity`, `VIP`) with distinct interests, communication styles, and resilient Gemini AI retry/timeout handling.
- Upgraded `DirectMessagesScreen.kt` with **swipe-right-to-reply**, long-press actions, **photo & video attachment picker** (`PickVisualMedia.ImageAndVideo`), **Full-Screen Media Viewer** with swipe-down-to-close, **Shared Media Gallery** sheet, **New Message** picker, **Message Requests** & 10-role filters, and duplicate-send guard.
- Added animated shimmer `FeedSkeletonLoadingView` and comprehensive JVM unit tests (`StoryAndSubscriptionTest.kt`).

---

## v2.0.0 — Complete Social Media Simulator & Play Store Production Upgrade

### Real Short-Video Reels & Video Stories (Media3 ExoPlayer)
- Replaced simulated Reels playback with real **Android Media3 ExoPlayer** (`ExoReelPlayer`) supporting real MP4 video streaming, lifecycle-aware auto-play/pause, mute/unmute toggle, thumbnail placeholder cover, buffering indicator, error/retry recovery, double-tap heart burst, watch-time & completion rate tracking, comments bottom sheet, share, save, and report.
- Added real **device video upload** (`ActivityResultContracts.PickVisualMedia.VideoOnly`) in the Create Studio for both Reels and Video Stories.
- Upgraded `StoryViewerScreen` with real ExoPlayer video story playback, mute control, and an interactive **Story Viewers** bottom sheet.

### Warm Obsidian & Amber-Gold Visual Refresh
- Refreshed FameGram's visual identity with Warm Obsidian dark surfaces (`#0B0A0D` / `#141218`), a custom bottom dock featuring a luminous **Amber-Gold glowing `+` Create Orb**, editorial rounded Home Feed cards (`Feed • Following • Reels` top switcher, `PullToRefreshBox`, suggested creators carousel, post insights sheet), and a sleek Profile header with customizable cover banner, overlapping centered avatar, and 4-column stats (`Followers`, `Following`, `Posts`, `Likes`).
- Added native Android 12+ SplashScreen API integration (`androidx.core:core-splashscreen`).

### FameGram Premium (`₹1,999` Lifetime) & Rolling 24-Hour Free Quotas
- Implemented **Rolling 24-Hour Free Quotas** (`QuotaAndLoyaltyEngine`): `20 DMs / 24h`, `3 Posts / 24h`, `5 Stories / 24h`, `100 Likes / 24h`, `30 Comments / 24h` with live reset countdown and upgrade modal (`QuotaLimitDialog`).
- Integrated real **Google Play Billing Library (`billing-ktx:7.1.1`)** via `PlayBillingManager` for one-time lifetime product `famegram_premium_lifetime` (`₹1,999` INR), including Restore Purchase, pending payment handling, and zero-trust Firestore handoff (`PENDING_VERIFICATION`).
- Deployed updated `firestore.rules` protecting `isPremium` from client-side tampering (`premiumEntitlementUnchanged()`).
- Preserved strict separation between **FameGram Premium** and **Sandbox Mode**.

### Advanced AI Direct Messaging & 6-Tier Loyalty Engine
- Upgraded DM Inbox & Chat Room with search, role/pinned/archived filters, coral sent bubbles, inline clock timestamps, `✓✓` read receipts, `Typing...` indicator, message reactions, reply-to, edit/unsend, photo attachments, and simulated voice notes.
- Added **6-Tier Loyalty & Relationship Engine** (`Stranger` → `Acquaintance` → `Friend` → `Close Friend` → `Best Friend` → `Inner Circle`), persistent chat memory summaries, and new **Best Friend** (`@maya.vibes`) & **Rival** (`@dev.dominates`) AI personas.

### Creator Analytics Pro, Safety & Play Store Compliance
- Upgraded `CreatorDashboardScreen` with an **AI Relationship & Loyalty Hub** tab, **Simulated Audience Demographics** (Age Groups + Top Regions), **Best Posting Window**, Impressions, Saves, Average Watch Time, and Completion Rate metrics.
- Added **Block Account**, **Report Content**, **Blocked Accounts Manager**, **Community Guidelines & AI Disclosure**, **Privacy Policy & Terms**, and **Delete Account & All Data** in Settings.
- Added unit tests (`QuotaAndLoyaltyTest.kt`) and `/docs/PLAY_STORE_RELEASE_GUIDE.md`.

---

## v1.0.0 — Initial Release
- Core FameGram influencer career simulator with Google Sign-In, Firestore persistence, progressive engagement rollouts, AI persona DMs, brand sponsorships, milestones, tasks, and Sandbox Follower Generator.
