const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_01";
const BOB_UID = "bob_uid_02";
const CAROL_UID = "carol_uid_03";
const ROOM_CODE = "VGD402";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts) {
  return {
    userId: uid,
    callsign: "Vanguard01",
    level: 1,
    xp: 0,
    credits: 1200,
    primaryWeaponId: "ar_vx7",
    secondaryWeaponId: "pistol_p9",
    equipmentId: "eq_pulse_frag",
    primarySkinId: "skin_default",
    secondarySkinId: "skin_default",
    favoriteSkinIds: ["skin_default"],
    characterId: "op_vanguard",
    outfitId: "outfit_onyx",
    helmetId: "helm_visor",
    maskId: "mask_stealth",
    glovesId: "gloves_carbon",
    backpackId: "pack_comms",
    characterSkinId: "cskin_stealth",
    nameTagStyle: "tag_electric",
    ownedWeaponIds: ["ar_vx7", "smg_k11", "pistol_p9"],
    ownedSkinIds: ["skin_default", "skin_military"],
    ownedCosmeticIds: ["op_vanguard", "outfit_onyx", "helm_visor", "mask_stealth", "gloves_carbon", "pack_comms", "cskin_stealth", "tag_electric"],
    claimedDailyRewardDay: "",
    matchesPlayed: 0,
    matchesWon: 0,
    totalEliminations: 0,
    totalDeaths: 0,
    totalShotsFired: 0,
    totalShotsHit: 0,
    bestPracticeScore: 0,
    locationSharingEnabled: false,
    aimSensitivity: 1.0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoom(hostUid, ts) {
  return {
    roomCode: ROOM_CODE,
    hostUid,
    mode: "FFA",
    status: "LOBBY",
    maxPlayers: 5,
    memberUids: [hostUid],
    durationSeconds: 180,
    simulatedArena: true,
    arenaRadiusMeters: 60,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoomPlayer(uid, memberUids, ts) {
  return {
    uid,
    roomCode: ROOM_CODE,
    memberUids,
    callsign: uid === ALICE_UID ? "Alice" : "Bob",
    team: "FFA",
    connected: true,
    ready: true,
    health: 100,
    maxHealth: 100,
    ammo: 30,
    score: 0,
    eliminations: 0,
    deaths: 0,
    shotsFired: 0,
    shotsHit: 0,
    relX: 0,
    relZ: 0,
    gpsAccuracyMeters: 5,
    weaponId: "ar_vx7",
    skinId: "skin_default",
    characterId: "op_vanguard",
    outfitId: "outfit_onyx",
    helmetId: "helm_visor",
    lastFireSeq: 0,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles or rooms", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertFails(unauth.collection("rooms").doc(ROOM_CODE).get());
  await assertFails(unauth.collection("rooms").doc(ROOM_CODE).set(validRoom(ALICE_UID, ts)));
});

test("User profile enforces ownership, schema, and immutable createdAt/userId", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).update({
    callsign: "AlphaLead",
    credits: 1500,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Cross-user read & write denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({
    callsign: "Hijacked",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Ghost field & future timestamp denied
  await assertFails(alice.collection("users").doc(ALICE_UID).update({
    isAdmin: true,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(alice.collection("users").doc(ALICE_UID).update({
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(alice.collection("users").doc(ALICE_UID).update({
    credits: 100,
    updatedAt: new Date(Date.now() + 60000),
  }));
});

test("Match history subcollection is owner-isolated and immutable", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);
  const record = {
    mode: "PRACTICE",
    won: true,
    placement: 1,
    eliminations: 14,
    deaths: 0,
    score: 1850,
    shotsFired: 22,
    shotsHit: 16,
    durationSeconds: 90,
    xpEarned: 180,
    creditsEarned: 120,
    weaponId: "ar_vx7",
    createdAt: ts,
  };

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").set(record));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(alice.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").update({ score: 9999 }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("matches").get());
});

test("Room creation, join, membership query, terminal lock, and combat events", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const carol = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Alice creates room & her player doc
  await assertSucceeds(alice.collection("rooms").doc(ROOM_CODE).set(validRoom(ALICE_UID, ts)));
  await assertSucceeds(alice.collection("rooms").doc(ROOM_CODE).collection("players").doc(ALICE_UID).set(validRoomPlayer(ALICE_UID, [ALICE_UID], ts)));

  // Unfiltered rooms list fails; membership query succeeds
  await assertFails(alice.collection("rooms").get());
  await assertSucceeds(alice.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get());

  // Bob can fetch room by exact 6-char code and join
  await assertSucceeds(bob.collection("rooms").doc(ROOM_CODE).get());
  await assertSucceeds(bob.collection("rooms").doc(ROOM_CODE).update({
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: new Date(Date.now() - 2000),
  }));
  await assertSucceeds(bob.collection("rooms").doc(ROOM_CODE).collection("players").doc(BOB_UID).set(validRoomPlayer(BOB_UID, [ALICE_UID, BOB_UID], ts)));
  await assertSucceeds(alice.collection("rooms").doc(ROOM_CODE).collection("players").doc(ALICE_UID).update({
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: new Date(Date.now() - 2000),
  }));

  // Outsider Carol cannot read Alice's player doc or list room players unfiltered / by Alice's UID
  await assertFails(carol.collection("rooms").doc(ROOM_CODE).collection("players").doc(ALICE_UID).get());
  await assertFails(carol.collection("rooms").doc(ROOM_CODE).collection("players").get());
  await assertFails(carol.collection("rooms").doc(ROOM_CODE).collection("players").where("memberUids", "array-contains", ALICE_UID).get());

  // Combat event creation succeeds for member, fails for outsider
  const evt = {
    senderUid: ALICE_UID,
    targetUid: BOB_UID,
    memberUids: [ALICE_UID, BOB_UID],
    eventType: "HIT",
    damage: 28,
    weaponId: "ar_vx7",
    senderName: "Alice",
    createdAt: new Date(Date.now() - 1000),
  };
  await assertSucceeds(alice.collection("rooms").doc(ROOM_CODE).collection("events").doc("evt_1").set(evt));
  await assertFails(carol.collection("rooms").doc(ROOM_CODE).collection("events").doc("evt_2").set({ ...evt, senderUid: CAROL_UID }));

  // Host starts and finishes match -> subsequent updates locked
  await assertSucceeds(alice.collection("rooms").doc(ROOM_CODE).update({
    status: "ACTIVE",
    matchStartedAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertSucceeds(alice.collection("rooms").doc(ROOM_CODE).update({
    status: "FINISHED",
    winnerUid: ALICE_UID,
    winnerName: "Alice",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(alice.collection("rooms").doc(ROOM_CODE).update({
    status: "LOBBY",
    updatedAt: new Date(Date.now() - 100),
  }));
});
