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

  // Sandbox unlock update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      sandboxUnlimited: true,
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
