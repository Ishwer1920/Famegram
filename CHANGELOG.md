# Changelog

## [7.1.0] — FameGram 7.1: Core Intelligence, Administration & Stability Update (versionCode 10)

### Objective 1 — Creator Intelligence, Wallet & Account Stability
- **New Creator Discovery Engine**: Added `NewCreatorDiscoveryEngine` integrated with `FollowerSimulationEngine`, `GameViewModel`, and `ExploreScreen`, giving new creators (0–100 / 100–1K / 1K–10K followers) balanced organic simulated discovery across their first 10 eligible original posts/reels with gradual engagement progression, emerging-creator recommendations in Explore, and anti-account-churn throttling.
- **Unlimited Sandbox Coins Repair**: Unified virtual coin spending under `EntitlementResolver`, allowing active Sandbox holders to spend virtual coins (promotions, followers, Creator Empire, community ads) even with `0` finite coins without storing `Long.MAX_VALUE`, preserving finite balances on expiration, and keeping Google Play Billing flows untouched.
- **Server-Managed Redeem Code Engine**: Removed hardcoded client/server redeem codes, implemented `RedeemCodeEngine` and atomic Firestore `redeemCodes/{normalizedCode}` transactions (`redeemAccessCode`, `syncAndRestoreRedeemedEntitlements`, `adminUpsertRedeemCode`) enforcing active windows, usage/per-user limits, idempotency, and higher-tier preservation.
- **Account Lifecycle Separation**: Added `AccountLifecycleCoordinator` separating Sign Out, Suspension, Single Identity Deletion, Full Account Deletion, and Authorized Backup Restore; blocked suspended/enforcement-banned accounts from self-deleting or bypassing bans via re-registration; stripped privileged fields on backup restore.

### Objective 2 — Administration, Monitoring & Secure Recovery
- **Admin Team RBAC Repair**: Unified canonical permission registry across Android, Cloud Functions, and `firestore.rules`, expanding to 8 ranked roles (`CEO`, `SUPER_ADMIN`, `ADMIN`, `DEVELOPER`, `MODERATOR`, `SUPPORT`, `ANALYTICS_MANAGER`, `CUSTOM`), strictly separating `TEAM_INVITE` from `TEAM_EDIT_ROLES`/`TEAM_ASSIGN_PERMS`, blocking privilege escalation, and adding per-member session revocation.
- **Dedicated Admin Login & Honest Email Delivery**: Added a dedicated `Team / Admin Sign-In` entry on `AuthScreen` (Google Sign-In via Credential Manager + `activateAdminInvitation` callable, no public creator profile required, zero password-auth calls) and honest backend `emailDeliveryStatus` (`SENT`, `NOT_CONFIGURED`, `FAILED`) reporting with 72h email-bound one-time activation codes.
- **Real Backend System Statistics**: Added `getAdminSystemStatistics` Cloud Function using Firestore `.count()` aggregations across `TODAY`, `LAST_7_DAYS`, `LAST_30_DAYS`, and `ALL_TIME` windows with sync timestamps, separating real registered accounts from simulated personas and scaling past 50 users.
- **Authoritative User Suspension & Restoration**: Added `adminSetUserSuspension` Cloud Function updating Firebase Auth `disabled`, revoking refresh tokens, setting custom claims, writing Firestore `users/{uid}` and `enforcementBans/{emailHash}`, protecting Founder CEO and equal/higher-rank admins, plus `isNotSuspended()` Firestore rules enforcement against stale ID tokens.
- **Emergency Founder Recovery System**: Added Founder-only Security Center (`FounderSecurityCenterSection`, UID-bound `founderSecurity/primary`, verified Backup Owner, Node `crypto.randomBytes` + `scryptSync` one-time recovery codes shown once on generation, rate-limited `executeFounderRecovery`, session kill-switch, and Firebase Console project-owner break-glass instructions).

## [7.0.0] — FameGram 7.0: Rise of the Creator Empire (versionCode 9)

### Phase 1 — Foundation, Stability & Critical Fixes
- **Profile Frames & Entitlements**: Unified `EntitlementResolver` parity across purchased subscriptions and valid Radium-code subscriptions, verified `firestore.rules` alignment, and rendered `AnimatedProfileAvatar` across Profile, Manage Profiles, and quick account switcher surfaces.
- **Deterministic Navigation & State Preservation**: Added duplicate-destination suppression, `PreservedNavigationStates` for Home Feed, Communities Hub, Direct Messages, and Explore search, plus reliable back-stack return handling.
- **Single-Identity Deletion vs Local Hide**: Added reversible local Hide/Restore and typed `@username`-confirmed permanent single-identity deletion flows in `ManageProfilesScreen` wired to `IdentityDeletionCoordinator`.
- **Global Search 3.0**: Upgraded `ExploreScreen` with debounced `GlobalSearchEngine` queries, privacy/block enforcement, Trending Topics carousel, Collaborators & Open Guests section, and error retry recovery.

### Phase 2 — Super Community 6.0
- **Gradual Engagement Progression**: Fixed instant post engagement jump on brand-new publishes (`<15s` age starts cleanly at 0 and scales smoothly across 5 distinct growth patterns without resetting persisted counts).
- **Competitive League & Community Wars**: Added `ALL_TIME` period alongside `24H/48H/7D/30D/365D`, `OVERALL_PERFORMANCE` mode, 8 league divisions (`Bronze` through `Global Champion`), Sandbox-separated competitive filter (`Organic Competitive`), Community Levels/XP (`1..50`), size-matched weekly Community Wars matchups, and idempotent reward claim guards.

### Phase 3 — Live Studio 4.0
- **Bounded Floating Reactions & Multi-Guest Stage**: Added `LiveStudio40Engine` with bounded floating reaction particles (`1.8s–3.2s` lifetime, graphics-tier capped active pool), 4 multi-guest stage layouts (`1v1`, `2-Guest`, `3-Guest`, `4-Guest Squad`), searchable consent-aware guest invitations, non-duplicating Live Raids with idempotency protection, and monotonic `uniqueObservedViewers >= peakObservedViewers >= currentSimulatedViewers` accounting scaling smoothly for 1B+ follower creators.

### Phase 4 — Living Creator Universe & Content Studio 4.0
- **Living Creator Universe**: Added `LivingCreatorUniverseEngine` featuring 6 viral lifecycle curves, configurable Content Quality assessment with audience fatigue protection, bounded Simulated Creator Personalities (8 archetypes, clearly labeled Simulated), Global Trending Engine 4.0 lifecycle (`Emerging -> Growing -> Trending -> Peak -> Declining -> Expired` + history snapshots), and rotating FameGram World Events.
- **Content Studio 4.0**: Added Quick vs Advanced Creation Mode toggle in `CreateContentScreen` with hook tuning, active global trend attachment, editing polish slider, promotion strategies, and live lifecycle forecasting.

### Phase 5 — Creator Empire & Economy 3.0
- **Creator Empire Engine & Command Center Tab**: Added `CreatorEmpireEngine` and lazy-loaded `CreatorEmpireTabContent` inside Creator Center 4.0 (`CreatorDashboardScreen`) featuring 9 Virtual Business categories (with realistic revenue vs operating cost loss potential), 6 Creator HQ tiers + 8 upgradeable equipment types, Creator Agency 3.0 (7 staff roles with hiring/training/promotion/salaries), fictional Marketplace Sponsorship negotiation, and an overflow-safe, idempotent Creator Economy 3.0 virtual ledger.

### Phase 6 — Competitive Gameplay & Progression
- **Competitive Career Engine & Tab**: Added `CompetitiveCareerEngine` and `CompetitiveCareerTabContent` inside Creator Center 4.0 featuring Collaboration Studio (7 formats, real-user consent, anti-duplicate attribution), Creator Rivalries & 6-Axis Reputation with recovery actions, Global Creator Awards (12 categories, Monthly/Seasonal/Annual, transparent multi-metric scoring, Sandbox separation, skippable trophy reveal), 10-Chapter Career Story Mode (recognizing existing progress while preserving free-play), and 7 Career Ranks.

### Phase 7 & 8 — Smart Activity, Messages 4.0, Performance & Verification
- **Smart Activity & Messages 4.0**: Added `SmartActivityEngine` for burst engagement notification aggregation, preference filtering, deep links, Messages 4.0 inbox tabs (All/Unread/Pinned/Requests/Archived), and emoji reaction toggling.
- **Performance & Startup**: Deferred `WorldSyncWorker.schedulePeriodic` off cold startup, extracted modular `MainActivity` destination hosts to stay cleanly within JVM bytecode limits, verified 3 Graphics Quality Modes (`Battery Saver`, `Balanced`, `Ultra Experience`), and audited `firestore.rules` without weakening security.
