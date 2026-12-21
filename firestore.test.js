const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_commander_123";
const BOB_UID = "bob_commander_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function makeValidProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Командир Рифа",
    pearls: 15,
    totalPearlsEarned: 15,
    totalKills: 0,
    totalRuns: 0,
    bestWaveCanyon: 0,
    bestWaveTwin: 0,
    bestWaveRift: 0,
    bestScore: 0,
    unlockedMaps: ["canyon"],
    lvlStartEssence: 0,
    lvlCoreHp: 0,
    lvlTowerDamage: 0,
    lvlPearlYield: 0,
    lvlUpgradeDiscount: 0,
    lvlAbilityPower: 0,
    lvlInterestRate: 0,
    lvlRelicMastery: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeValidRun(uid, ts) {
  return {
    userId: uid,
    mapId: "canyon",
    difficulty: "STANDARD",
    waveReached: 12,
    victory: false,
    pearlsEarned: 28,
    monstersKilled: 245,
    score: 18400,
    relicCount: 3,
    createdAt: ts,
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

test("Unauthenticated user: cannot read or write profiles or runs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(makeValidProfile(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("runs").get()
  );
});

test("Authenticated owner: valid profile create, lab upgrade, and run record update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeValidProfile(ALICE_UID, created))
  );

  // Action 2: Reef Lab upgrade
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pearls: 5,
      lvlTowerDamage: 1,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Action 1: Record expedition run rewards
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pearls: 33,
      totalPearlsEarned: 43,
      totalKills: 245,
      totalRuns: 1,
      bestWaveCanyon: 12,
      bestScore: 18400,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 3: Unlock map
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pearls: 8,
      unlockedMaps: ["canyon", "twin"],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Profile security bounds: reject shadow fields, immutable mutation, out-of-range upgrades, future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Reject extra ghost field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeValidProfile(ALICE_UID, created),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(makeValidProfile(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Create valid profile first
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeValidProfile(ALICE_UID, created))
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject upgrade level > 10
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lvlTowerDamage: 15,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject negative pearls
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      pearls: -5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject listing /users collection
  await assertFails(aliceDb.collection("users").get());
});

test("Runs subcollection: owner can create & list; updates are denied; invalid enum rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Empty list query succeeds on user-scoped subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("runs").get()
  );

  // Valid create (no 'id' field in payload, matching @DocumentId)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .doc("run_1")
      .set(makeValidRun(ALICE_UID, now))
  );

  // List with orderBy matching Kotlin repository
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );

  // Immutable run records cannot be updated
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .doc("run_1")
      .update({ score: 999999 })
  );

  // Reject invalid difficulty enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .doc("run_2")
      .set({ ...makeValidRun(ALICE_UID, now), difficulty: "GODMODE" })
  );

  // Reject extra @DocumentId 'id' field in payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("runs")
      .doc("run_3")
      .set({ ...makeValidRun(ALICE_UID, now), id: "run_3" })
  );
});

test("Cross-user isolation: Alice cannot read or modify Bob's profile or runs", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(makeValidProfile(BOB_UID, created));
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("runs")
      .doc("bob_run_1")
      .set(makeValidRun(BOB_UID, created));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      pearls: 99999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("runs").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("runs").doc("bob_run_1").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("runs")
      .doc("spoofed")
      .set(makeValidRun(ALICE_UID, new Date(Date.now() - 500)))
  );
});
