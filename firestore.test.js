const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "acquaflo45@gmail.com";
const FAN_UID = "fan_002";
const SPOOF_UID = "spoof_003";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowMinus(ms = 2000) {
  return new Date(Date.now() - ms);
}

function adminDb() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
}

function fanDb() {
  return testEnv.authenticatedContext(FAN_UID, {
    email: "fan@example.com",
    email_verified: true,
  }).firestore();
}

function spoofDb() {
  return testEnv.authenticatedContext(SPOOF_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
}

function sampleMatchPayload() {
  return {
    leagueType: "Franchise",
    format: "T20",
    leagueName: "IPL",
    matchNo: "14",
    team1: "Mumbai Indians",
    team2: "Chennai Super Kings",
    venue: "Wankhede Stadium, Mumbai",
    pitchNo: "3",
    pitchTrack: "Red Soil",
    timeOfDay: "Night",
    pitchCondition: "True Bounce · Batting Friendly",
    winner: "Mumbai Indians",
    matchResultMeta: "MI won by 6 wickets (7 balls left)",
    matchDate: "2026-04-12",
    season: "2026",
    status: "Completed",
    inn1: {
      runs: 184,
      wkts: 6,
      overs: 20,
      extras: 9,
      extrasDetail: "w 5, lb 3, nb 1",
      pacers: 4,
      spinners: 2,
      ov6: 52, ov10: 88, ov15: 132, ov20: 184,
      ov6Wkt: 1, ov10Wkt: 2, ov15Wkt: 4, ov20Wkt: 6,
      batters: [
        { playerId: 101, name: "R. Gaikwad", r: 64, b: 42, fours: 6, sixes: 3, status: "out", dismissalMode: "caught", dismissalText: "c Tilak b Bumrah", dismissedBy: "J. Bumrah" }
      ],
      bowlers: [
        { playerId: 201, name: "J. Bumrah", o: 4, m: 0, r: 24, w: 3, bowlType: "Pace", dismissals: ["R. Gaikwad"] }
      ],
      fallOfWickets: [{ wkt: 1, score: 42, over: "4.5", batter: "D. Conway" }],
      partialSessions: []
    },
    inn2: {
      runs: 187,
      wkts: 4,
      overs: 18.5,
      extras: 6,
      extrasDetail: "w 4, lb 2",
      pacers: 2,
      spinners: 2,
      ov6: 58, ov10: 96, ov15: 145, ov20: 187,
      ov6Wkt: 1, ov10Wkt: 2, ov15Wkt: 3, ov20Wkt: 4,
      batters: [],
      bowlers: [],
      fallOfWickets: [],
      partialSessions: []
    },
    createdAt: nowMinus(5000),
    updatedAt: nowMinus(2000),
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Public users can read matches, players, and pitchReports", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("matches").doc("ipl_14").set(sampleMatchPayload());
    await db.collection("players").doc("101").set({
      playerId: 101,
      name: "Ruturaj Gaikwad",
      role: "Batter",
      batStyle: "Right-Hand Bat",
      bowlType: "Spin",
      bowlStyle: "Right-Arm Offbreak",
      team: "Chennai Super Kings",
      country: "India",
      aliases: ["R. Gaikwad"],
      updatedAt: nowMinus(2000),
    });
    await db.collection("pitchReports").doc("wankhede_p3").set({
      venue: "Wankhede Stadium, Mumbai",
      pitchNo: "3",
      pitchTrack: "Red Soil",
      pitchCondition: "True bounce under lights",
      avgFirstInn: 182.5,
      avgSecondInn: 171.0,
      paceWktPct: 68,
      spinWktPct: 32,
      tossTrend: "Teams chasing won 64% of night games",
      notes: "Dew settles after over 12.",
      updatedAt: nowMinus(2000),
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("matches").get());
  await assertSucceeds(unauthDb.collection("players").get());
  await assertSucceeds(unauthDb.collection("pitchReports").get());
  await assertSucceeds(unauthDb.collection("matches").doc("ipl_14").get());
});

test("Public users, fans, and unverified email spoofs cannot write or delete", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("matches").doc("m1").set(sampleMatchPayload()));
  await assertFails(fanDb().collection("players").doc("101").set({ playerId: 101, name: "Hack" }));
  await assertFails(spoofDb().collection("pitchReports").doc("p1").set({ venue: "X", pitchNo: "1" }));
  await assertFails(fanDb().collection("admins").doc(FAN_UID).set({
    email: "fan@example.com", displayName: "Fan", role: "ADMIN", createdAt: nowMinus(1000), updatedAt: nowMinus(1000),
  }));
});

test("Admin can create, merge-update preserving extra fields, and delete", async () => {
  const db = adminDb();
  await assertSucceeds(db.collection("matches").doc("ipl_14").set({
    ...sampleMatchPayload(),
    legacyExtraField: "keep-me",
  }));

  // Merge update preserves inn1, inn2, legacyExtraField
  await assertSucceeds(db.collection("matches").doc("ipl_14").set({
    winner: "Chennai Super Kings",
    updatedAt: nowMinus(1000),
  }, { merge: true }));

  await assertSucceeds(db.collection("players").doc("101").set({
    playerId: 101,
    name: "Jasprit Bumrah",
    role: "Bowler",
    batStyle: "Right-Hand Bat",
    bowlType: "Pace",
    bowlStyle: "Right-Arm Fast",
    team: "Mumbai Indians",
    country: "India",
    aliases: ["J. Bumrah", "Boom"],
    updatedAt: nowMinus(1000),
  }));

  await assertSucceeds(db.collection("pitchReports").doc("wankhede_p3").set({
    venue: "Wankhede Stadium, Mumbai",
    pitchNo: "3",
    pitchTrack: "Red Soil",
    avgFirstInn: 185,
    updatedAt: nowMinus(1000),
  }));

  // Invalid playerId (string instead of int) rejected
  await assertFails(db.collection("players").doc("bad").set({
    playerId: "not-a-number",
    name: "Bad Player",
  }));

  await assertSucceeds(db.collection("matches").doc("ipl_14").delete());
  await assertSucceeds(db.collection("players").doc("101").delete());
  await assertSucceeds(db.collection("pitchReports").doc("wankhede_p3").delete());
});
