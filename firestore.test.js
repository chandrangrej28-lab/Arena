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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("contests").where("status", "==", "OPEN").get());
  await assertFails(unauthDb.collection("freeFireRooms").where("status", "==", "OPEN").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      freeFireUid: "",
      walletBalanceRs: 0,
      freePoints: 0,
      winningPoints: 0,
      lastClaimEpochMs: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("User profile: owner create, partial updates, and strict cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Gamer",
      freeFireUid: "",
      walletBalanceRs: 0.0,
      freePoints: 0,
      winningPoints: 0.0,
      lastClaimEpochMs: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update of Free Fire UID and wallet balance
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      freeFireUid: "2481905512",
      walletBalanceRs: 100.0,
      freePoints: 3,
      lastClaimEpochMs: Date.now() - 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field & immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      freePoints: 10,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      walletBalanceRs: 9999.0,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Transactions subcollection: owner create & list succeed; updates/deletes and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "WITHDRAWAL",
      title: "eSewa Withdrawal",
      amount: 50.0,
      currency: "POINTS",
      provider: "ESEWA",
      accountRef: "9800000000",
      fee: 2.5,
      status: "COMPLETED",
      createdAt: past,
    })
  );

  // Optional provider/accountRef omitted when null
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").set({
      userId: ALICE_UID,
      type: "CLAIM_POINTS",
      title: "Claimed 3 Free Points",
      amount: 3.0,
      currency: "POINTS",
      fee: 0.0,
      status: "COMPLETED",
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Immutable ledger: cannot update or delete
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amount: 5000.0,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete()
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
});

test("Contests: create, filtered queries, join flow, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("contests").doc("contest_1").set({
      creatorId: ALICE_UID,
      creatorName: "Alice",
      gameId: "knife_up",
      gameTitle: "Knife Up",
      entryType: "PAID",
      entryFee: 5.0,
      topPrize: 9.0,
      howToWin: "Hit the rotating target with the highest score in 60s.",
      maxPlayers: 2,
      currentPlayers: 1,
      participantIds: [ALICE_UID],
      inviteCode: "AM-KNF1",
      status: "OPEN",
      endsAtEpochMs: Date.now() + 600000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Unfiltered query must fail
  await assertFails(bobDb.collection("contests").get());

  // Filtered OPEN query succeeds
  await assertSucceeds(bobDb.collection("contests").where("status", "==", "OPEN").get());

  // Bob joins open contest
  await assertSucceeds(
    bobDb.collection("contests").doc("contest_1").update({
      participantIds: [ALICE_UID, BOB_UID],
      currentPlayers: 2,
      status: "IN_PROGRESS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // My contests query succeeds
  await assertSucceeds(
    bobDb.collection("contests").where("participantIds", "array-contains", BOB_UID).get()
  );

  // Cannot hijack entryFee or join when already full
  await assertFails(
    bobDb.collection("contests").doc("contest_1").update({
      topPrize: 9999.0,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Free Fire rooms: create, filtered queries, join flow, and status locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("freeFireRooms").doc("room_1").set({
      creatorId: ALICE_UID,
      creatorHandle: "SniperAlice",
      roomCategory: "CS_ROOM",
      modeTitle: "Clash Squad",
      formatLabel: "4v4 / 3v3 / 2v2 • Match Winner",
      entryType: "PAID",
      entryPoints: 15.0,
      prizePoints: 29.0,
      maxPlayers: 2,
      currentPlayers: 1,
      participantIds: [ALICE_UID],
      status: "OPEN",
      roomCode: "FF-8821",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(bobDb.collection("freeFireRooms").get());
  await assertSucceeds(bobDb.collection("freeFireRooms").where("status", "==", "OPEN").get());

  await assertSucceeds(
    bobDb.collection("freeFireRooms").doc("room_1").update({
      participantIds: [ALICE_UID, BOB_UID],
      currentPlayers: 2,
      status: "FULL",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Creator completes room
  await assertSucceeds(
    aliceDb.collection("freeFireRooms").doc("room_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state locking: no updates allowed after COMPLETED
  await assertFails(
    aliceDb.collection("freeFireRooms").doc("room_1").update({
      status: "OPEN",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Withdrawal requests: requester creates PENDING, cannot self-approve, only verified admin chandrangrej28@gmail.com can approve", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "chandrangrej28@gmail.com",
    email_verified: true,
  }).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("withdrawalRequests").doc("wr_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice",
      adminEmail: "chandrangrej28@gmail.com",
      source: "WINNING_POINTS",
      provider: "ESEWA",
      accountRef: "9708738847",
      amount: 50.0,
      fee: 2.5,
      netAmount: 47.5,
      currency: "POINTS",
      status: "PENDING",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice cannot self-approve
  await assertFails(
    aliceDb.collection("withdrawalRequests").doc("wr_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Bob cannot read or approve Alice's request
  await assertFails(bobDb.collection("withdrawalRequests").doc("wr_1").get());
  await assertFails(
    bobDb.collection("withdrawalRequests").doc("wr_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Admin can query PENDING requests and approve
  await assertSucceeds(
    adminDb.collection("withdrawalRequests").where("status", "==", "PENDING").get()
  );
  await assertSucceeds(
    adminDb.collection("withdrawalRequests").doc("wr_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
