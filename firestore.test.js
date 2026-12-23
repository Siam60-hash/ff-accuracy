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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function nowPast(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated user cannot read or write FF_PRO collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("training_sessions").get()
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      ign: "Ghost",
      rankTier: "DIAMOND",
      role: "RUSHER",
      dailyGoalMinutes: 45,
      streakDays: 0,
      xp: 0,
      level: 1,
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );
});

test("Owner can create, read, and partially update PlayerProfile; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = nowPast(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      ign: "VortexFF",
      rankTier: "HEROIC",
      role: "RUSHER",
      dailyGoalMinutes: 60,
      streakDays: 3,
      xp: 500,
      level: 3,
      deviceName: "ROG Phone 8",
      deviceRamGb: 16,
      deviceRefreshHz: 120,
      deviceGraphics: "SMOOTH",
      deviceFpsTarget: "HIGH_FPS",
      deviceCheckState: ["fps_bg"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserves immutable fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ign: "VortexPro",
      rankTier: "MASTER",
      updatedAt: nowPast(1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: nowPast(1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ign: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ ign: "Hacked", updatedAt: nowPast() })
  );
});

test("TrainingSession: Kotlin payload succeeds, extra id or invalid bounds fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast(5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("training_sessions")
      .doc("sess_1")
      .set({
        userId: ALICE_UID,
        mode: "FLICK",
        drillName: "Flick Aim (Pro)",
        difficulty: "PRO",
        score: 2150,
        accuracyPct: 86,
        avgReactionMs: 312,
        hits: 19,
        misses: 3,
        durationSec: 20,
        notes: "",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject @DocumentId `id` inside body
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("training_sessions")
      .doc("sess_bad")
      .set({
        id: "sess_bad",
        userId: ALICE_UID,
        mode: "FLICK",
        drillName: "Bad",
        difficulty: "PRO",
        score: 100,
        accuracyPct: 50,
        avgReactionMs: 300,
        hits: 5,
        misses: 5,
        durationSec: 20,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject invalid accuracy > 100
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("training_sessions")
      .doc("sess_bad2")
      .set({
        userId: ALICE_UID,
        mode: "FLICK",
        drillName: "Over100",
        difficulty: "PRO",
        score: 100,
        accuracyPct: 120,
        avgReactionMs: 300,
        hits: 5,
        misses: 0,
        durationSec: 20,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Empty/owner subcollection list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("training_sessions").get()
  );
});

test("Sensitivity, HUD, DeviceLog, EsportsRecord, TeamMember, Goal, AiCoachReport parity", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const base = db.collection("users").doc(ALICE_UID);
  const ts = nowPast(4000);

  await assertSucceeds(
    base.collection("sensitivity_profiles").doc("sens_1").set({
      userId: ALICE_UID,
      name: "Rush 90Hz",
      weaponFocus: "MP40 / M1887",
      general: 185,
      redDot: 140,
      scope2x: 115,
      scope4x: 95,
      sniper: 60,
      freeLook: 110,
      notes: "Good for fast drag",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    base.collection("hud_layouts").doc("hud_1").set({
      userId: ALICE_UID,
      name: "4F Claw",
      fingerMode: "FOUR_FINGER",
      notes: "Left fire index finger",
      controls: [{ id: "fire", label: "L-FR", x: 0.16, y: 0.22, scale: 1.25 }],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    base.collection("device_logs").doc("log_1").set({
      userId: ALICE_UID,
      sessionNote: "6 scrims Purgatory",
      tempCelsius: 40,
      fpsStability: "MINOR_DROPS",
      touchLag: false,
      batteryDropPct: 14,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    base.collection("esports_records").doc("rec_1").set({
      userId: ALICE_UID,
      recordType: "SCRIM",
      eventName: "Pro Lobby #4",
      mapName: "Bermuda",
      placement: 1,
      kills: 7,
      damage: 2450,
      matchNotes: "Strong final zone rotate",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    base.collection("team_members").doc("tm_1").set({
      userId: ALICE_UID,
      ign: "SniperX",
      role: "SNIPER",
      device: "iPhone 15 Pro",
      notes: "Double AWM",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    base.collection("competitive_goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Hit 85% flick accuracy",
      category: "AIM",
      targetValue: 85,
      currentValue: 60,
      unit: "%",
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    base.collection("ai_coach_reports").doc("rep_1").set({
      userId: ALICE_UID,
      summary: "Solid reaction times; work on moving-target consistency.",
      focusArea: "Tracking & Flick Stability",
      weaknesses: ["Lower accuracy on esports difficulty"],
      trainingPlan: ["10m Flick Aim Pro", "10m J-Curve Drag"],
      actionableTips: ["Lower Red Dot by 5 points if over-dragging"],
      inputSnapshot: "Avg Acc: 78%",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
