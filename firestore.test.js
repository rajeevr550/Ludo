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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function baseRoom(roomCode, hostUid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    roomCode,
    hostId: hostUid,
    status: "waiting",
    maxPlayers: 2,
    publicRoom: true,
    playerUids: [hostUid],
    playerNames: ["Alice"],
    playerColors: ["RED"],
    playerIsBot: [false],
    tokens: Array(16).fill(-1),
    currentTurnIndex: 0,
    diceValue: 0,
    rollSequence: 0,
    consecutiveSixes: 0,
    turnPhase: "roll",
    winnerColors: [],
    lastEvent: "Room created",
    lastEmote: "",
    lastEmoteSender: "",
    emoteSequence: 0,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function baseProfile(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Alice Royal",
    gamesPlayed: 0,
    wins: 0,
    captures: 0,
    sixesRolled: 0,
    createdAt: past,
    updatedAt: past,
    ...overrides,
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

// --- /users/{userId} ---
test("Unauthenticated user cannot read or write profiles or rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(baseProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("rooms").doc("LR1234").get());
  await assertFails(unauthDb.collection("rooms").doc("LR1234").set(baseRoom("LR1234", ALICE_UID)));
});

test("User profile enforces owner-only access and immutable createdAt/userId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(baseProfile(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wins: 1,
      gamesPlayed: 1,
      captures: 3,
      sixesRolled: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ wins: 99, updatedAt: new Date(Date.now() - 1000) }));

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wins: 2,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// --- /users/{userId}/matches/{matchId} ---
test("Match history is strictly owner-isolated and immutable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Empty subcollection list works for owner, denied for others
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matches").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m1").set({
      mode: "ONLINE",
      result: "WIN",
      rank: 1,
      playerCount: 2,
      captures: 2,
      sixes: 5,
      roomCode: "LR1234",
      createdAt: now,
    })
  );

  // Updates are forbidden on match history
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m1").update({ rank: 2 })
  );

  // Invalid enum rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m2").set({
      mode: "CHEAT",
      result: "WIN",
      rank: 1,
      playerCount: 2,
      captures: 0,
      sixes: 0,
      createdAt: now,
    })
  );
});

// --- /rooms/{roomId} ---
test("Room lifecycle: create, public lobby query, join, play, emote, finish lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Create room (Alice)
  await assertSucceeds(aliceDb.collection("rooms").doc("LR1001").set(baseRoom("LR1001", ALICE_UID)));

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    aliceDb.collection("rooms").doc("LR1002").set({
      id: "LR1002",
      ...baseRoom("LR1002", ALICE_UID),
    })
  );

  // Public waiting rooms query succeeds (matches Kotlin query)
  await assertSucceeds(
    bobDb.collection("rooms")
      .where("publicRoom", "==", true)
      .where("status", "==", "waiting")
      .get()
  );

  // Unfiltered list query denied
  await assertFails(bobDb.collection("rooms").get());

  // Bob joins waiting room (auto-starts since maxPlayers=2)
  await assertSucceeds(
    bobDb.collection("rooms").doc("LR1001").update({
      playerUids: [ALICE_UID, BOB_UID],
      playerNames: ["Alice", "Bob"],
      playerColors: ["RED", "YELLOW"],
      playerIsBot: [false, false],
      status: "playing",
      lastEvent: "Bob joined! Match started",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Charlie (outsider) cannot read private playing room or modify it
  await assertFails(
    charlieDb.collection("rooms").doc("LR1001").update({
      diceValue: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // My rooms query succeeds for Bob
  await assertSucceeds(
    bobDb.collection("rooms").where("playerUids", "array-contains", BOB_UID).get()
  );

  // Alice rolls dice
  await assertSucceeds(
    aliceDb.collection("rooms").doc("LR1001").update({
      diceValue: 6,
      rollSequence: 1,
      consecutiveSixes: 1,
      turnPhase: "move",
      lastEvent: "Alice rolled a 6!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob sends quick emote
  await assertSucceeds(
    bobDb.collection("rooms").doc("LR1001").update({
      lastEmote: "Nice Roll!",
      lastEmoteSender: "Bob",
      emoteSequence: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice finishes game
  const winningTokens = [56, 56, 56, 56, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1];
  await assertSucceeds(
    aliceDb.collection("rooms").doc("LR1001").update({
      tokens: winningTokens,
      winnerColors: ["RED"],
      status: "finished",
      lastEvent: "Alice wins!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal lock: no updates allowed after status == 'finished'
  await assertFails(
    bobDb.collection("rooms").doc("LR1001").update({
      lastEmote: "Rematch!",
      lastEmoteSender: "Bob",
      emoteSequence: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
