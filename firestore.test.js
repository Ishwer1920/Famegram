const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_123";
const BOB_UID = "bob_creator_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    username: "arjun.creates",
    displayName: "Arjun Verma",
    bio: "Building a creator empire from scratch.",
    website: "https://famegram.app",
    category: "Digital Creator",
    avatarPreset: "preset_studio",
    profileTheme: "SUNSET",
    profileLayout: "GRID",
    darkMode: true,
    followerCount: 0,
    purchasedFollowers: 0,
    followingCount: 0,
    coins: 0,
    reputation: 10,
    sandboxUnlimited: false,
    verifiedBadge: false,
    creatorBadgeTier: "NONE",
    totalLikes: 0,
    totalComments: 0,
    totalShares: 0,
    totalReach: 0,
    totalReelViews: 0,
    totalStoryViews: 0,
    dailyLoginStreak: 0,
    lastLoginDayKey: "",
    followingIds: [],
    completedTaskIds: [],
    unlockedMilestoneIds: [],
    highlights: [],
    growthHistory: [0],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPostPayload(uid, ts) {
  return {
    userId: uid,
    mediaType: "REEL",
    mediaKey: "preset_fashion",
    caption: "First reel from the neon street shoot!",
    hashtags: ["#creator", "#reels"],
    location: "Mumbai",
    taggedUsers: ["@its_riya"],
    audioTrack: "Midnight Pulse (Trending)",
    qualityScore: 86,
    viralBoost: false,
    likesCount: 42,
    commentsCount: 6,
    sharesCount: 4,
    viewsCount: 620,
    avgWatchSeconds: 18,
    likedByPlayer: false,
    savedByPlayer: false,
    sponsoredBrand: "",
    sampleComments: ["its_riya|This cinematography is fire!"],
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any FameGram data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("posts").get()
  );
});

test("Owner can create, customize, progress, and unlock sandbox on PlayerProfile; invalid/cross-user writes denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Customization update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Lifestyle & Tech Creator",
      profileTheme: "MIDNIGHT",
      darkMode: false,
      updatedAt: updated,
    })
  );

  // Gameplay stats update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      followerCount: 10500,
      coins: 500,
      verifiedBadge: true,
      creatorBadgeTier: "VERIFIED",
      growthHistory: [0, 120, 10500],
      updatedAt: updated,
    })
  );

  // Zero-trust: raw self-elevation of sandboxUnlimited without verified source MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      sandboxUnlimited: true,
      updatedAt: updated,
    })
  );

  // Hardened Play Billing rule: client-side QA ACCESS_CODE self-elevation MUST ALSO fail (Admin SDK only)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      sandboxUnlimited: true,
      sandboxSource: "ACCESS_CODE",
      sandboxPurchaseState: "VERIFIED",
      sandboxSubscriptionStatus: "ACTIVE",
      updatedAt: updated,
    })
  );

  // Reject ghost field ("id" or "isAdmin")
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future tamper",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coins: 999999,
      updatedAt: updated,
    })
  );
});

test("Posts, Stories, Followers, Chats, Transactions, and Notifications enforce ownership and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  // Posts CRUD + list
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_1")
      .set(validPostPayload(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_1")
      .update({
        likesCount: 150,
        likedByPlayer: true,
        savedByPlayer: true,
        updatedAt: updated,
      })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("posts").get()
  );

  // Stories create & highlight update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("stories")
      .doc("story_1")
      .set({
        userId: ALICE_UID,
        mediaType: "PHOTO",
        mediaKey: "preset_lifestyle",
        overlayText: "Golden hour studio vibe!",
        sticker: "FIRE",
        musicTrack: "Sunset Lo-Fi",
        viewsCount: 25,
        reactionsCount: 4,
        replies: ["rohan.vlogs|Love this vibe!"],
        highlightTitle: "",
        expiresAtEpochMs: Date.now() + 86400000,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("stories")
      .doc("story_1")
      .update({
        highlightTitle: "Studio BTS",
        viewsCount: 40,
        updatedAt: updated,
      })
  );

  // Followers create (immutable, no updates)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("followers")
      .doc("fol_1")
      .set({
        userId: ALICE_UID,
        username: "lifestyle.with.isha",
        displayName: "Isha Nair",
        bio: "Minimalist cafes & visual storytelling",
        avatarColorHex: "#E1306C",
        avatarInitials: "IN",
        followerCount: 1420,
        followingCount: 380,
        interests: ["Lifestyle", "Travel"],
        personality: "Supportive Creator",
        activityStatus: "POWER_FAN",
        engagementRatePct: 48,
        source: "SANDBOX",
        createdAt: created,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("followers")
      .doc("fol_1")
      .update({ username: "bot99999" })
  );

  // Chat thread + message
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .doc("celeb_virat")
      .set({
        userId: ALICE_UID,
        contactId: "celeb_virat",
        contactName: "Virat Kohli",
        contactHandle: "virat.kohli",
        contactRole: "CELEBRITY",
        relationshipLevel: 15,
        lastMessage: "Keep pushing your consistency!",
        unreadCount: 0,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .doc("celeb_virat")
      .collection("messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        sender: "PLAYER",
        text: "Huge fan! Any fitness routine tips for creators?",
        createdAt: created,
      })
  );

  // Transactions (immutable ledger)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .set({
        userId: ALICE_UID,
        title: "Upload first post",
        category: "TASK",
        amount: 50,
        balanceAfter: 50,
        createdAt: created,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .update({ amount: 50000 })
  );

  // Notifications create & mark read
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .set({
        userId: ALICE_UID,
        type: "MILESTONE",
        actorHandle: "famegram",
        message: "You reached 10K Verified-Style Influencer!",
        readFlag: false,
        createdAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .update({ readFlag: true })
  );
});

test("BrandSponsorship enforces state transitions and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  const dealRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("sponsorships")
    .doc("deal_nova_tech");

  await assertSucceeds(
    dealRef.set({
      userId: ALICE_UID,
      brandName: "NovaTech Labs",
      category: "Technology",
      campaignTitle: "creatorBook Pro Launch",
      description: "Post 1 Reel showcasing the creator laptop.",
      deliverableType: "REEL",
      requiredPosts: 1,
      completedPosts: 0,
      rewardCoins: 600,
      reputationBoost: 25,
      minFollowers: 1000,
      minReputation: 15,
      deadlineDays: 7,
      status: "OFFERED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Accept offer: OFFERED -> ACTIVE
  await assertSucceeds(
    dealRef.update({ status: "ACTIVE", updatedAt: updated })
  );

  // Complete deliverable: ACTIVE -> COMPLETED
  await assertSucceeds(
    dealRef.update({ completedPosts: 1, status: "COMPLETED", updatedAt: updated })
  );

  // Terminal state lock: COMPLETED cannot be mutated again
  await assertFails(
    dealRef.update({ status: "ACTIVE", updatedAt: updated })
  );
});

test("Email-only subscription transfer bypass is strictly denied (Phase 4 Play Billing verification only)", async () => {
  const email = "ishwer1920@gmail.com";
  const aliceUid = "alice_recreated_uid";
  const aliceDb = testEnv
    .authenticatedContext(aliceUid, { email, email_verified: true })
    .firestore();
  const ts = new Date(Date.now() - 4000);
  const futureExpiry = Date.now() + 20 * 24 * 60 * 60 * 1000;

  // Legacy subscriptionTransfers collection is completely locked down
  await assertFails(
    aliceDb.collection("subscriptionTransfers").doc(email).set({
      email,
      isPremium: true,
      subscriptionTier: "PRO",
      updatedAt: ts,
    })
  );

  // Creating a new account with self-elevated PRO entitlement MUST FAIL
  await assertFails(
    aliceDb.collection("users").doc(aliceUid).set({
      ...validProfilePayload(aliceUid, ts),
      isPremium: true,
      subscriptionTier: "PRO",
      premiumPurchaseState: "VERIFIED",
      premiumSubscriptionStatus: "ACTIVE",
      premiumSource: "PLAY_SUBSCRIPTION",
      premiumExpiresAtEpochMs: futureExpiry,
    })
  );

  // Creating a clean FREE account SUCCEEDS (verified Play Restore Purchases upgrades via backend)
  await assertSucceeds(
    aliceDb.collection("users").doc(aliceUid).set(validProfilePayload(aliceUid, ts))
  );
});

test("Multi-profile subcollection enforces owner-only CRUD isolation (Phase 5)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  const slotRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("profiles")
    .doc("profile_tech_alt");

  await assertSucceeds(
    slotRef.set({
      userId: ALICE_UID,
      username: "arjun.tech",
      displayName: "Arjun Tech Reviews",
      bio: "Gadgets and creator rigs",
      category: "Technology",
      followerCount: 0,
      coins: 0,
      reputation: 10,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(slotRef.get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("profiles").doc("profile_tech_alt").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("profiles").doc("profile_tech_alt").delete()
  );
  await assertSucceeds(slotRef.delete());
});

test("Admin security rules enforce allowlist, non-admin denial, and immutable audit logs (Phase 3)", async () => {
  const adminUid = "admin_ishwer_uid";
  const adminDb = testEnv
    .authenticatedContext(adminUid, { email: "ishwer1920@gmail.com", email_verified: true })
    .firestore();
  const regularDb = testEnv
    .authenticatedContext(BOB_UID, { email: "stranger@gmail.com", email_verified: true })
    .firestore();
  const ts = new Date(Date.now() - 2000);

  // Regular user CANNOT write adminConfig/global or read adminConfig/security
  await assertFails(
    regularDb.collection("adminConfig").doc("global").set({
      defaultLiveViewerCap: 500000,
      updatedAtEpochMs: Date.now(),
    })
  );
  await assertFails(regularDb.collection("adminConfig").doc("security").get());
  await assertFails(
    regularDb.collection("adminSessions").doc(BOB_UID).set({
      uid: BOB_UID,
      role: "SUPER_ADMIN",
      active: true,
    })
  );
  await assertFails(regularDb.collection("adminAuditLogs").get());

  // Authorized admin CAN write adminConfig/global, create adminSessions, and append immutable audit logs
  await assertSucceeds(
    adminDb.collection("adminConfig").doc("global").set({
      defaultLiveViewerCap: 100000000,
      liveGrowthScaleFactor: 1.0,
      featureStates: { live_streaming: "ENABLED" },
      updatedAtEpochMs: Date.now(),
    })
  );
  // Signed-in regular user CAN read adminConfig/global for live feature flags
  await assertSucceeds(regularDb.collection("adminConfig").doc("global").get());

  await assertSucceeds(
    adminDb.collection("adminSessions").doc(adminUid).set({
      uid: adminUid,
      email: "ishwer1920@gmail.com",
      role: "SUPER_ADMIN",
      active: true,
      issuedAtEpochMs: Date.now(),
      expiresAtEpochMs: Date.now() + 1800000,
    })
  );

  const logRef = adminDb.collection("adminAuditLogs").doc("audit_1");
  await assertSucceeds(
    logRef.set({
      actorUid: adminUid,
      actorEmail: "ishwer1920@gmail.com",
      action: "FEATURE_FLAG_UPDATE",
      targetUid: "global",
      summary: "Updated Live Streaming flag",
      createdAtEpochMs: Date.now(),
      createdAt: ts,
    })
  );
  // Audit logs are strictly immutable — even admin cannot edit or delete them
  await assertFails(logRef.update({ summary: "Tampered" }));
  await assertFails(logRef.delete());
});

test("Owner-only Promotions enforce zero instant fake stats, PROMOTION tx category, and block cross-user tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // New profile fields update succeeds; client self-granting purchasedCoins MUST FAIL
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coverOffsetY: 0.35,
      recentSearches: ["photography", "reels"],
      notInterestedIds: ["dir_99"],
      totalCoinsSpent: 150,
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      purchasedCoins: 5000,
      updatedAt: updated,
    })
  );

  const promoRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("promotions")
    .doc("promo_key_1");

  // Fake instant likes on creation MUST FAIL
  await assertFails(
    promoRef.set({
      userId: ALICE_UID,
      contentId: "post_1",
      contentType: "REEL",
      planId: "SMALL",
      coinsSpent: 150,
      durationHours: 24,
      status: "ACTIVE",
      impressions: 5000,
      reach: 3000,
      likes: 400,
      followsAttributed: 50,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Honest zero-start organic promotion creation SUCCEEDS
  await assertSucceeds(
    promoRef.set({
      userId: ALICE_UID,
      contentId: "post_1",
      contentType: "REEL",
      planId: "SMALL",
      coinsSpent: 150,
      durationHours: 24,
      status: "ACTIVE",
      impressions: 0,
      reach: 0,
      likes: 0,
      followsAttributed: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Organic gradual tick update SUCCEEDS
  await assertSucceeds(
    promoRef.update({
      impressions: 120,
      reach: 94,
      likes: 9,
      followsAttributed: 2,
      lastTickEpochMs: Date.now(),
      updatedAt: updated,
    })
  );

  // PROMOTION transaction ledger entry SUCCEEDS
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_promo_1").set({
      userId: ALICE_UID,
      title: "Promote Reel (SMALL)",
      category: "PROMOTION",
      amount: -150,
      balanceAfter: 50,
      createdAt: created,
    })
  );

  // Bob CANNOT read or modify Alice's promotion
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("promotions").doc("promo_key_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("promotions").doc("promo_key_1").update({
      status: "CANCELLED",
      updatedAt: updated,
    })
  );
});

test("Communities, Admin RBAC team, Announcements, and Diagnostics enforce access boundaries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminUid = "admin_ishwer_uid";
  const adminDb = testEnv
    .authenticatedContext(adminUid, { email: "ishwer1920@gmail.com", email_verified: true })
    .firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  // Alice creates a community, Bob joins and posts
  const commRef = aliceDb.collection("communities").doc("comm_street_photo");
  await assertSucceeds(
    commRef.set({
      name: "Street Photography Lab",
      description: "Golden hour walks",
      category: "Photography",
      visibility: "PUBLIC",
      ownerUid: ALICE_UID,
      memberCount: 1,
      postCount: 0,
      memberUids: [ALICE_UID],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bobDb.collection("communities").doc("comm_street_photo").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberCount: 2,
      updatedAt: updated,
    })
  );
  // Owner posts in community; non-owner member cannot post (Phase 3 owner-only posting)
  await assertSucceeds(
    aliceDb.collection("communities").doc("comm_street_photo").collection("posts").doc("cpost_1").set({
      communityId: "comm_street_photo",
      authorUid: ALICE_UID,
      postType: "POST",
      text: "Check out this reflection shot!",
      likesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    bobDb.collection("communities").doc("comm_street_photo").collection("posts").doc("cpost_2").set({
      communityId: "comm_street_photo",
      authorUid: BOB_UID,
      postType: "POST",
      text: "Member post should be rejected",
      likesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Bob cannot delete Alice's community
  await assertFails(bobDb.collection("communities").doc("comm_street_photo").delete());

  // Non-admin CANNOT write adminTeam, adminAnnouncements, or notificationDiagnostics
  await assertFails(
    bobDb.collection("adminTeam").doc("tm_fake").set({
      email: "bob@gmail.com",
      rolePreset: "SUB_ADMIN",
      active: true,
    })
  );
  await assertFails(
    bobDb.collection("adminAnnouncements").doc("ann_fake").set({
      createdByUid: BOB_UID,
      title: "Fake",
      body: "Unauthorized",
    })
  );
  await assertFails(bobDb.collection("notificationDiagnostics").get());

  // CEO admin CAN invite team member, create immutable announcement, and read diagnostics
  await assertSucceeds(
    adminDb.collection("adminTeam").doc("tm_mod").set({
      email: "mod@famegram.app",
      displayName: "Ops Mod",
      rolePreset: "MODERATOR",
      active: true,
    })
  );
  await assertFails(adminDb.collection("adminTeam").doc("tm_mod").delete());

  const annRef = adminDb.collection("adminAnnouncements").doc("ann_launch_1");
  await assertSucceeds(
    annRef.set({
      createdByUid: adminUid,
      title: "Creator Week Live",
      body: "New discovery ranking & communities are live!",
      category: "ANNOUNCEMENT",
      priority: "HIGH",
    })
  );
  await assertFails(annRef.update({ title: "Edited" }));
  await assertSucceeds(adminDb.collection("notificationDiagnostics").get());
  await assertFails(
    adminDb.collection("notificationDiagnostics").doc("diag_client").set({ status: "FAKE" })
  );
});

test("Master Audit: timezoneId prefs/tokens, LOCAL_DISPLAYED status, TEAM_ADMIN role, and server-only billing/job collections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminUid = "ceo_admin_uid";
  const adminDb = testEnv
    .authenticatedContext(adminUid, { email: "ishwer1920@gmail.com", email_verified: true })
    .firestore();
  const ts = new Date(Date.now() - 2000);

  // Notification preferences with timezoneId succeed for owner; overly long timezoneId denied
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("notifications").set({
      userId: ALICE_UID,
      pushMasterEnabled: true,
      inAppBannersEnabled: true,
      quietHoursEnabled: true,
      quietHoursStartHour: 23,
      quietHoursEndHour: 7,
      timezoneId: "Asia/Kolkata",
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("notifications").set({
      userId: ALICE_UID,
      pushMasterEnabled: true,
      inAppBannersEnabled: true,
      quietHoursStartHour: 23,
      quietHoursEndHour: 7,
      timezoneId: "X".repeat(80),
      updatedAt: ts,
    })
  );

  // FCM token with unsigned hex ID & timezoneId succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_80000000").set({
      userId: ALICE_UID,
      token: "fcm_valid_sample_token_1234567890",
      platform: "ANDROID",
      timezoneId: "Asia/Kolkata",
      active: true,
      updatedAt: ts,
    })
  );

  // WorldSyncWorker LOCAL_DISPLAYED notification status allowed for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("bg_12345").set({
      userId: ALICE_UID,
      eventId: "bg_12345",
      type: "FOLLOW",
      actorHandle: "famegram",
      message: "New followers arrived while away.",
      deliveryStatus: "LOCAL_DISPLAYED",
      readFlag: false,
      createdAt: ts,
    })
  );

  // TEAM_ADMIN role allowed in adminSessions for authorized admin
  await assertSucceeds(
    adminDb.collection("adminSessions").doc(adminUid).set({
      uid: adminUid,
      role: "TEAM_ADMIN",
      active: true,
    })
  );

  // billingAudit readable by owner, strictly server-only for writes
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("billingAudit").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("billingAudit").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("billingAudit").doc("fake_audit").set({
      status: "VERIFIED_ACTIVE",
    })
  );

  // purchaseTokens & systemJobs are strictly server-only (denied even to CEO admin)
  await assertFails(aliceDb.collection("purchaseTokens").doc("abc123").get());
  await assertFails(adminDb.collection("purchaseTokens").doc("abc123").set({ ownerUid: ALICE_UID }));
  await assertFails(adminDb.collection("systemJobs").doc("worldSyncCursor").get());
  await assertFails(adminDb.collection("systemJobs").doc("worldSyncCursor").set({ lastUid: "" }));
});

test("Stage 2 AI World: ai_characters is admin-write only with mandatory AI label; aiCharacterMemory is owner-isolated", async () => {
  const ts = new Date(Date.now() - 2000);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const adminDb = testEnv.authenticatedContext("ceo_uid", { email: "ishwer1920@gmail.com" }).firestore();

  const validCharacter = {
    characterId: "ai_aarav_mehta",
    displayName: "Aarav Mehta",
    username: "aarav.ai",
    isAi: true,
    aiIdentityLabel: "AI Character",
    status: "ACTIVE",
  };

  // Unauthenticated and normal users cannot write ai_characters
  await assertFails(unauthDb.collection("ai_characters").doc("ai_aarav_mehta").get());
  await assertFails(aliceDb.collection("ai_characters").doc("ai_aarav_mehta").set(validCharacter));

  // Admin cannot create an AI character without isAi === true
  await assertFails(
    adminDb.collection("ai_characters").doc("ai_fake_human").set({
      characterId: "ai_fake_human",
      displayName: "Real Person",
      username: "real.person",
      isAi: false,
      aiIdentityLabel: "AI Character",
      status: "ACTIVE",
    })
  );

  // Admin can create valid AI character and signed-in users can read it
  await assertSucceeds(adminDb.collection("ai_characters").doc("ai_aarav_mehta").set(validCharacter));
  await assertSucceeds(aliceDb.collection("ai_characters").doc("ai_aarav_mehta").get());
  await assertSucceeds(bobDb.collection("ai_characters").get());

  // Owner can manage their own aiCharacterMemory (follow, mute, memoryEnabled, clear)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aiCharacterMemory").doc("ai_aarav_mehta").set({
      characterId: "ai_aarav_mehta",
      userId: ALICE_UID,
      followed: true,
      muted: false,
      memoryEnabled: true,
      memorySummary: "",
      rememberedFacts: [],
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aiCharacterMemory").doc("ai_aarav_mehta").get()
  );

  // Bob cannot read, modify, or delete Alice's AI character memory/follow state
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("aiCharacterMemory").doc("ai_aarav_mehta").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("aiCharacterMemory").doc("ai_aarav_mehta").set({
      characterId: "ai_aarav_mehta",
      userId: ALICE_UID,
      followed: false,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("aiCharacterMemory").doc("ai_aarav_mehta").delete()
  );
});

test("Priority 2: public_profiles search index & verificationApplications prevent spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();

  // Alice can index her own public profile without email and without self-setting verifiedBadge=true
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(`${ALICE_UID}_primary`).set({
      profileId: "primary",
      ownerUserId: ALICE_UID,
      username: "alice_creator",
      usernameLower: "alice_creator",
      displayName: "Alice Creator",
      displayNameLower: "alice creator",
      followerCount: 1500,
      verifiedBadge: false,
      privateAccount: false,
    })
  );

  // Bob can search/read Alice's public_profiles record
  await assertSucceeds(bobDb.collection("public_profiles").doc(`${ALICE_UID}_primary`).get());

  // Client cannot self-grant verifiedBadge=true or leak email into public_profiles
  await assertFails(
    aliceDb.collection("public_profiles").doc(`${ALICE_UID}_primary`).set({
      profileId: "primary",
      ownerUserId: ALICE_UID,
      username: "alice_creator",
      verifiedBadge: true,
    })
  );
  await assertFails(
    aliceDb.collection("public_profiles").doc(`${ALICE_UID}_secondary`).set({
      profileId: "secondary",
      ownerUserId: ALICE_UID,
      username: "alice_alt",
      email: "alice@example.com",
    })
  );

  // Alice can submit a PENDING verification application, but cannot self-approve or update it
  await assertSucceeds(
    aliceDb.collection("verificationApplications").doc("app_alice_1").set({
      userId: ALICE_UID,
      profileId: "primary",
      username: "alice_creator",
      status: "PENDING",
      isGiftGrant: false,
    })
  );
  await assertFails(
    aliceDb.collection("verificationApplications").doc("app_alice_1").update({
      status: "APPROVED",
    })
  );
  await assertFails(
    bobDb.collection("verificationApplications").doc("app_alice_1").get()
  );
});

test("Phase 3 & 4: owner-only community posting & account_archives email backup isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const ts = new Date();

  await assertSucceeds(
    aliceDb.collection("communities").doc("comm_clean_1").set({
      name: "Clean Founders",
      ownerUid: ALICE_UID,
      ownerProfileId: "primary",
      visibility: "PUBLIC",
      memberCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner can post inside community
  await assertSucceeds(
    aliceDb.collection("communities").doc("comm_clean_1").collection("posts").doc("cpost_1").set({
      communityId: "comm_clean_1",
      authorUid: ALICE_UID,
      postType: "ANNOUNCEMENT",
      text: "Official owner announcement",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-owner member CANNOT post messages inside community
  await assertFails(
    bobDb.collection("communities").doc("comm_clean_1").collection("posts").doc("cpost_2").set({
      communityId: "comm_clean_1",
      authorUid: BOB_UID,
      postType: "POST",
      text: "Unauthorized member message",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Gmail-linked account_archives is strictly owner-only
  await assertSucceeds(
    aliceDb.collection("account_archives").doc("alice_hash_123").set({
      firebaseUid: ALICE_UID,
      emailHash: "alice_hash_123",
      savedAtEpochMs: Date.now(),
      snapshotJson: "{\"schemaVersion\":1}",
    })
  );
  await assertSucceeds(aliceDb.collection("account_archives").doc("alice_hash_123").get());
  await assertFails(bobDb.collection("account_archives").doc("alice_hash_123").get());
  await assertFails(
    bobDb.collection("account_archives").doc("alice_hash_123").set({
      firebaseUid: BOB_UID,
      emailHash: "alice_hash_123",
      snapshotJson: "{}",
    })
  );
});

test("Master Update RBAC: Founder CEO, invited teammate self-accept, granular permissions, CEO protection, and revocation", async () => {
  const CEO_UID = "ceo_founder_uid";
  const SUPER_UID = "super_admin_uid";
  const MOD_UID = "mod_team_uid";
  const REVOKED_UID = "revoked_admin_uid";

  const ceoDb = testEnv.authenticatedContext(CEO_UID, { email: "ishwer1920@gmail.com" }).firestore();
  const superDb = testEnv.authenticatedContext(SUPER_UID, { email: "super@famegram.app" }).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID, { email: "mod@famegram.app" }).firestore();
  const revokedDb = testEnv.authenticatedContext(REVOKED_UID, { email: "revoked@famegram.app" }).firestore();
  const regularDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();

  // 1. Founder CEO invites a Super Admin and a Moderator (keyed by UID)
  await assertSucceeds(
    ceoDb.collection("adminTeam").doc(SUPER_UID).set({
      uid: SUPER_UID,
      email: "super@famegram.app",
      displayName: "Super Ops",
      rolePreset: "SUPER_ADMIN",
      permissions: ["DASHBOARD_VIEW", "TEAM_VIEW", "TEAM_INVITE", "TEAM_EDIT_ROLES", "TEAM_REVOKE", "USERS_VIEW"],
      active: true,
      status: "ACTIVE",
      updatedAtEpochMs: Date.now(),
    })
  );

  await assertSucceeds(
    ceoDb.collection("adminTeam").doc(MOD_UID).set({
      uid: MOD_UID,
      email: "mod@famegram.app",
      displayName: "Maya Mod",
      rolePreset: "MODERATOR",
      permissions: ["DASHBOARD_VIEW", "CONTENT_VIEW", "CONTENT_REMOVE", "COMMUNITIES_MODERATE"],
      active: true,
      status: "INVITED",
      updatedAtEpochMs: Date.now(),
    })
  );

  await assertSucceeds(
    ceoDb.collection("adminTeam").doc(REVOKED_UID).set({
      uid: REVOKED_UID,
      email: "revoked@famegram.app",
      displayName: "Ex Admin",
      rolePreset: "ADMIN",
      permissions: ["DASHBOARD_VIEW", "USERS_VIEW"],
      active: false,
      status: "REVOKED",
      updatedAtEpochMs: Date.now(),
    })
  );

  // 2. Invited Moderator can read their OWN record and self-accept their invitation (status INVITED -> ACTIVE)
  await assertSucceeds(modDb.collection("adminTeam").doc(MOD_UID).get());
  await assertSucceeds(
    modDb.collection("adminTeam").doc(MOD_UID).update({
      status: "ACTIVE",
      acceptedAtEpochMs: Date.now(),
      lastLoginEpochMs: Date.now(),
      updatedAtEpochMs: Date.now(),
    })
  );

  // 3. Moderator can establish their own adminSession, but CANNOT list adminTeam or invite teammates or escalate role
  await assertSucceeds(
    modDb.collection("adminSessions").doc(MOD_UID).set({
      uid: MOD_UID,
      adminEmail: "mod@famegram.app",
      role: "MODERATOR",
      active: true,
      issuedAtEpochMs: Date.now(),
      expiresAtEpochMs: Date.now() + 1800000,
    })
  );
  await assertFails(modDb.collection("adminTeam").get());
  await assertFails(
    modDb.collection("adminTeam").doc("someone_else").set({
      uid: "someone_else",
      email: "x@example.com",
      rolePreset: "ADMIN",
      permissions: ["USERS_VIEW"],
      active: true,
      status: "INVITED",
    })
  );
  await assertFails(
    modDb.collection("adminTeam").doc(MOD_UID).update({
      rolePreset: "CEO",
      permissions: ["ALL"],
    })
  );

  // 4. Super Admin can invite an ADMIN, but is STRICTLY BLOCKED from promoting anyone to CEO
  await assertSucceeds(
    superDb.collection("adminTeam").doc("new_admin_uid").set({
      uid: "new_admin_uid",
      email: "ops2@famegram.app",
      rolePreset: "ADMIN",
      permissions: ["DASHBOARD_VIEW", "USERS_VIEW"],
      active: true,
      status: "INVITED",
    })
  );
  await assertFails(
    superDb.collection("adminTeam").doc("fake_ceo_uid").set({
      uid: "fake_ceo_uid",
      email: "fakeceo@famegram.app",
      rolePreset: "CEO",
      permissions: ["ALL"],
      active: true,
      status: "ACTIVE",
    })
  );

  // 5. Revoked teammate & regular users are strictly DENIED admin sessions and audit logs
  await assertFails(
    revokedDb.collection("adminSessions").doc(REVOKED_UID).set({
      uid: REVOKED_UID,
      adminEmail: "revoked@famegram.app",
      role: "ADMIN",
      active: true,
    })
  );
  await assertFails(regularDb.collection("adminTeam").get());
  await assertFails(regularDb.collection("adminAuditLogs").get());
  await assertFails(regularDb.collection("notificationDiagnostics").get());
});

test("Master Update Multi-Profile & Account Deletion: profileId writes and owner-only accountDeletionRequests", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const ts = new Date();

  // Multi-profile scoped chat, transaction, and AI character memory writes succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("prof2_chat").set({
      userId: ALICE_UID,
      profileId: "prof_second_1",
      contactId: "prof2_chat",
      contactName: "Maya",
      contactHandle: "maya.ai",
      contactRole: "FAN",
      relationshipLevel: 20,
      lastMessage: "Hey!",
      unreadCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aiCharacterMemory").doc("prof_second_1__ai_maya").set({
      userId: ALICE_UID,
      characterId: "ai_maya",
      profileId: "prof_second_1",
      followed: true,
      muted: false,
      memoryEnabled: true,
      updatedAt: ts,
    })
  );

  // Account Deletion Request lifecycle: owner can create/update valid states; invalid state & cross-user rejected
  await assertSucceeds(
    aliceDb.collection("accountDeletionRequests").doc(ALICE_UID).set({
      uid: ALICE_UID,
      status: "DELETION_PENDING",
      backupCreated: true,
      updatedAtEpochMs: Date.now(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("accountDeletionRequests").doc(ALICE_UID).update({
      status: "CLEANING_DATA",
      updatedAtEpochMs: Date.now(),
    })
  );
  await assertFails(
    aliceDb.collection("accountDeletionRequests").doc(ALICE_UID).update({
      status: "INVALID_STATE",
    })
  );
  await assertFails(bobDb.collection("accountDeletionRequests").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("accountDeletionRequests").doc(ALICE_UID).set({
      uid: ALICE_UID,
      status: "COMPLETED",
    })
  );
});

test("Community 2.0 & Play Billing rules: private post isolation, poll voting, atomic growth, and entitlement read-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  // Entitlements subcollection is owner-readable, strictly server-only writable
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("entitlements").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("entitlements").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("entitlements").doc("active").set({
      subscriptionTier: "MAX",
      active: true,
    })
  );

  // STORY/ORGANIC community promotion creation succeeds with zero initial stats
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("promotions").doc("promo_story_1").set({
      userId: ALICE_UID,
      contentId: "story_1",
      contentType: "STORY",
      planId: "ORGANIC",
      coinsSpent: 0,
      durationHours: 24,
      status: "ACTIVE",
      impressions: 0,
      reach: 0,
      likes: 0,
      followsAttributed: 0,
      eligibleNonMemberReach: 0,
      membersJoined: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Private community posts cannot be read by non-members
  await assertSucceeds(
    aliceDb.collection("communities").doc("comm_priv_1").set({
      name: "Private Inner Circle",
      description: "Invite-only creator mastermind",
      category: "Technology",
      visibility: "PRIVATE",
      ownerUid: ALICE_UID,
      memberCount: 1,
      realMemberCount: 1,
      simulatedMemberCount: 0,
      memberUids: [ALICE_UID],
      pendingJoinRequestUids: [],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("communities").doc("comm_priv_1").collection("posts").doc("priv_post_1").set({
      communityId: "comm_priv_1",
      authorUid: ALICE_UID,
      postType: "POLL",
      text: "Next AMA topic?",
      pollOptions: ["Monetization", "Reels", "Sponsors"],
      realPollVotes: [0, 0, 0],
      simulatedPollVotes: [0, 0, 0],
      userVoteChoices: {},
      createdAt: created,
      updatedAt: created,
    })
  );
  // Bob is NOT a member -> reading private community post MUST fail
  await assertFails(
    bobDb.collection("communities").doc("comm_priv_1").collection("posts").doc("priv_post_1").get()
  );

  // Bob submits a join request, Alice approves Bob -> Bob can read and vote on poll
  await assertSucceeds(
    bobDb.collection("communities").doc("comm_priv_1").update({
      pendingJoinRequestUids: [BOB_UID],
      updatedAt: updated,
    })
  );
  await assertSucceeds(
    aliceDb.collection("communities").doc("comm_priv_1").update({
      pendingJoinRequestUids: [],
      memberUids: [ALICE_UID, BOB_UID],
      realMemberCount: 2,
      memberCount: 2,
      updatedAt: updated,
    })
  );
  await assertSucceeds(
    bobDb.collection("communities").doc("comm_priv_1").collection("posts").doc("priv_post_1").get()
  );
  await assertSucceeds(
    bobDb.collection("communities").doc("comm_priv_1").collection("posts").doc("priv_post_1").update({
      realPollVotes: [1, 0, 0],
      userVoteChoices: { [BOB_UID]: 0 },
      updatedAt: updated,
    })
  );
});

test("FameGram 4.0 Profile Frame Entitlements enforce Free/Basic/Pro/Max boundaries in Firestore rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // FREE user attempting to equip Pro or Max frame -> MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      equippedProfileFrameId: "aurora_flow",
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      equippedProfileFrameId: "infinity_crown",
      updatedAt: updated,
    })
  );

  // FREE user clearing frame to empty string -> succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      equippedProfileFrameId: "",
      updatedAt: updated,
    })
  );

  // Elevate to PRO via Admin bypass
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({
      isPremium: true,
      subscriptionTier: "PRO",
    });
  });

  // PRO user can equip Pro frame (aurora_flow), cannot equip Max frame or customize color
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      equippedProfileFrameId: "aurora_flow",
      preferredProfileFrameId: "aurora_flow",
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      equippedProfileFrameId: "royal_gold",
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      profileFrameColor: "#F5D08A",
      updatedAt: updated,
    })
  );

  // Elevate to MAX via Admin bypass
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({
      isPremium: true,
      subscriptionTier: "MAX",
    });
  });

  // MAX user can equip Max frame AND customize accent color, speed, and intensity
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      equippedProfileFrameId: "infinity_crown",
      preferredProfileFrameId: "infinity_crown",
      profileFrameColor: "#F5D08A",
      profileFrameAnimationSpeed: 1.25,
      profileFrameAnimationIntensity: 1.15,
      profileFrameUpdatedAt: Date.now(),
      updatedAt: updated,
    })
  );
});

test("Cross-profile PROFILE promotions succeed with valid stats and emailSubscriptions stay strictly server-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const ts = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts))
  );

  // Valid owner PROFILE cross-promotion creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("promotions").doc("promo_prof_1").set({
      userId: ALICE_UID,
      profileId: "primary",
      contentId: "prof_second_1",
      contentType: "PROFILE",
      promoType: "PROFILE",
      planId: "SMALL",
      coinsSpent: 150,
      durationHours: 24,
      status: "ACTIVE",
      impressions: 0,
      reach: 0,
      likes: 0,
      followsAttributed: 0,
      membersJoined: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Disallowed contentType MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("promotions").doc("promo_bad_type").set({
      userId: ALICE_UID,
      contentId: "prof_second_1",
      contentType: "ARBITRARY_TYPE",
      planId: "SMALL",
      coinsSpent: 150,
      durationHours: 24,
      status: "ACTIVE",
      impressions: 0,
      reach: 0,
      likes: 0,
      followsAttributed: 0,
      membersJoined: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user promotion creation fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("promotions").doc("promo_intrude").set({
      userId: ALICE_UID,
      contentId: "prof_second_1",
      contentType: "PROFILE",
      planId: "SMALL",
      coinsSpent: 150,
      durationHours: 24,
      status: "ACTIVE",
      impressions: 0,
      reach: 0,
      likes: 0,
      followsAttributed: 0,
      membersJoined: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // emailSubscriptions collection is strictly server-only (client reads & writes denied)
  await assertFails(aliceDb.collection("emailSubscriptions").doc("alice_at_example_com").get());
  await assertFails(
    aliceDb.collection("emailSubscriptions").doc("alice_at_example_com").set({
      subscriptionTier: "MAX",
      isPremium: true,
    })
  );
  await assertFails(bobDb.collection("emailSubscriptions").doc("alice_at_example_com").get());
});
