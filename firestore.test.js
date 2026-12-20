const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_EMAIL = "aamialalsheelu@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any Phase 2 collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("games").where("sortOrder", ">=", 0).get());
  await assertFails(unauth.collection("game_history").where("userId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("admin_logs").get());
  await assertFails(unauth.collection("leaderboard").where("tokens", ">=", 0).get());
  await assertFails(unauth.collection("support_tickets").get());
});

test("Users & activity subcollection: owner isolation, PII protection, and immutable activity", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      authProvider: "google.com",
      tokens: 10000,
      totalRounds: 0,
      totalWins: 0,
      bestMultiplier: 0,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());

  // Owner can append & list activity; empty list works without existing() trap
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("activity").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("activity").get());
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("activity").doc("act_1").set({
      userId: ALICE_UID,
      eventType: "SIGN_IN",
      description: "Signed in with Google",
      createdAt: now,
    })
  );
  // Activity records cannot be mutated
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("activity").doc("act_1").update({
      description: "Tampered",
    })
  );
});

test("game_history: owner filtered query succeeds, unfiltered list denied for non-admin, admin reads all", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("game_history").doc("round_001").set({
      userId: ALICE_UID,
      gameType: "DICE",
      playAmount: 100,
      multiplier: 1.98,
      payout: 198,
      netDelta: 98,
      outcome: "WIN",
      summary: "Rolled 74.2 over 50.0",
      createdAt: now,
    })
  );

  // Spoofed userId on create rejected
  await assertFails(
    bob.collection("game_history").doc("round_spoof").set({
      userId: ALICE_UID,
      gameType: "DICE",
      playAmount: 100,
      multiplier: 2.0,
      payout: 200,
      netDelta: 100,
      outcome: "WIN",
      summary: "Spoof",
      createdAt: now,
    })
  );

  // Immutable ledger
  await assertFails(alice.collection("game_history").doc("round_001").update({ payout: 9999 }));

  // Scoped owner query succeeds; unfiltered query fails for regular user
  await assertSucceeds(alice.collection("game_history").where("userId", "==", ALICE_UID).get());
  await assertFails(bob.collection("game_history").get());
  await assertFails(bob.collection("game_history").doc("round_001").get());

  // Verified admin can list all platform rounds for real analytics
  await assertSucceeds(admin.collection("game_history").get());
});

test("games collection: players read aligned query, only verified admin writes", async () => {
  const admin = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofAdmin = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const payload = {
    gameId: "DICE",
    title: "Pulse Dice",
    category: "Originals",
    tagline: "Tune your odds with neon precision.",
    enabled: true,
    maxPlay: 5000,
    badge: "HOT",
    sortOrder: 0,
    updatedAt: now,
  };

  await assertFails(alice.collection("games").doc("DICE").set(payload));
  await assertFails(spoofAdmin.collection("games").doc("DICE").set(payload));
  await assertSucceeds(admin.collection("games").doc("DICE").set(payload));
  await assertSucceeds(alice.collection("games").where("sortOrder", ">=", 0).get());
  await assertFails(alice.collection("games").doc("DICE").update({ enabled: false, updatedAt: now }));
});

test("admin_logs collection: immutable and strictly admin-only", async () => {
  const admin = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const logPayload = {
    adminUid: "admin_1",
    adminEmail: ADMIN_EMAIL,
    action: "TOKENS_GRANTED",
    targetId: ALICE_UID,
    details: "Granted +5,000 bonus tokens to Alice",
    createdAt: now,
  };

  await assertFails(alice.collection("admin_logs").doc("log_1").set(logPayload));
  await assertFails(alice.collection("admin_logs").get());
  await assertSucceeds(admin.collection("admin_logs").doc("log_1").set(logPayload));
  await assertSucceeds(admin.collection("admin_logs").get());
  await assertFails(admin.collection("admin_logs").doc("log_1").update({ details: "Altered" }));
  await assertFails(admin.collection("admin_logs").doc("log_1").delete());
});

test("leaderboard & support_tickets stay secured", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      tokens: 10500,
      totalWins: 1,
      totalRounds: 1,
      bestMultiplier: 2.0,
      updatedAt: now,
    })
  );
  await assertSucceeds(bob.collection("leaderboard").where("tokens", ">=", 0).orderBy("tokens", "desc").get());
  await assertFails(bob.collection("leaderboard").doc(ALICE_UID).update({ tokens: 0, updatedAt: now }));

  await assertSucceeds(
    alice.collection("support_tickets").doc("ticket_1").set({
      userId: ALICE_UID,
      subject: "Question",
      category: "GAMEPLAY",
      message: "How does multiplier scaling work?",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(alice.collection("support_tickets").where("userId", "==", ALICE_UID).get());
  await assertFails(bob.collection("support_tickets").get());
  await assertSucceeds(
    admin.collection("support_tickets").doc("ticket_1").update({
      status: "RESOLVED",
      adminReply: "Multiplier equals 99 divided by win chance percent.",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Phase 3: MINES valid round succeeds, tampered payout math fails, preferences isolated to owner", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Valid MINES win
  await assertSucceeds(
    alice.collection("game_history").doc("mines_win_1").set({
      userId: ALICE_UID,
      gameType: "MINES",
      playAmount: 100,
      multiplier: 2.45,
      payout: 245,
      netDelta: 145,
      outcome: "WIN",
      summary: "Cleared 4 gems (3 mines)",
      createdAt: now,
    })
  );

  // Tampered payout exceeding playAmount * multiplier rejected
  await assertFails(
    alice.collection("game_history").doc("mines_tampered").set({
      userId: ALICE_UID,
      gameType: "MINES",
      playAmount: 100,
      multiplier: 2.0,
      payout: 5000,
      netDelta: 4900,
      outcome: "WIN",
      summary: "Tampered payout",
      createdAt: now,
    })
  );

  // Preferences synced strictly to owner
  const prefs = {
    userId: ALICE_UID,
    soundEnabled: true,
    hapticsEnabled: true,
    animationsEnabled: true,
    deepObsidianTheme: true,
    defaultPlayAmount: 250,
    updatedAt: now,
  };
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("preferences").doc("settings").set(prefs));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("preferences").doc("settings").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("preferences").doc("settings").set({ ...prefs, userId: BOB_UID }));
});

test("Phase 4: custom claim admin, new game with thumbnailUrl, and platform_settings access control", async () => {
  const claimAdmin = testEnv.authenticatedContext("claim_admin", { admin: true }).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  const settings = {
    siteTitle: "VELORA",
    announcement: "Weekend leaderboard challenge is live!",
    announcementEnabled: true,
    maintenanceMode: false,
    maintenanceMessage: "Back shortly.",
    updatedAt: now,
  };

  await assertFails(unauth.collection("platform_settings").doc("global").get());
  await assertFails(alice.collection("platform_settings").doc("global").set(settings));
  await assertSucceeds(claimAdmin.collection("platform_settings").doc("global").set(settings));
  await assertSucceeds(alice.collection("platform_settings").doc("global").get());

  // Custom-claim admin can add new catalog game with thumbnailUrl
  const newGame = {
    gameId: "NEBULA_PLINKO",
    title: "Nebula Plinko",
    category: "Arcade",
    tagline: "Drop glowing orbs through neon pegs.",
    thumbnailUrl: "https://example.com/plinko.png",
    enabled: false,
    maxPlay: 2500,
    badge: "SOON",
    sortOrder: 6,
    updatedAt: now,
  };
  await assertFails(alice.collection("games").doc("NEBULA_PLINKO").set(newGame));
  await assertSucceeds(claimAdmin.collection("games").doc("NEBULA_PLINKO").set(newGame));

  // Custom-claim admin can write GAME_CREATED and SETTINGS_UPDATED audit logs
  await assertSucceeds(
    claimAdmin.collection("admin_logs").doc("log_p4").set({
      adminUid: "claim_admin",
      action: "SETTINGS_UPDATED",
      targetId: "global",
      details: "Updated global announcement banner",
      createdAt: now,
    })
  );
});
