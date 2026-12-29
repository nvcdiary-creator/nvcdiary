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
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workEntries").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("statusLogs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      roleCode: "o",
      divisionIndex: 0,
      branchIndex: 0,
      officerName: "राम थापा",
      displayName: "राम थापा, प्रशासन शाखा",
      profileReady: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Officer profile create, partial update, validation, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Valid officer profile with typed officerName
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      roleCode: "o",
      divisionIndex: 0,
      branchIndex: 1,
      officerName: "सीता शर्मा",
      displayName: "सीता शर्मा, सूचना सङ्कलन तथा उजुरी व्यवस्थापन शाखा",
      profileReady: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      officerName: "सीता के.सी.",
      displayName: "सीता के.सी., सूचना सङ्कलन तथा उजुरी व्यवस्थापन शाखा",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject officer profile with blank officerName
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      roleCode: "o",
      divisionIndex: 0,
      branchIndex: 0,
      officerName: "",
      displayName: "अधिकृत",
      profileReady: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      officerName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject shadow/ghost field injection
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      roleCode: "c",
      divisionIndex: 0,
      branchIndex: 0,
      officerName: "",
      displayName: "केन्द्र प्रमुख",
      profileReady: true,
      isAdmin: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      roleCode: "c",
      divisionIndex: 0,
      branchIndex: 0,
      officerName: "",
      displayName: "केन्द्र प्रमुख",
      profileReady: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("WorkEntry create, update, list, invalid fields, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const entryId = "2026-12-29__monitor";

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workEntries").doc(entryId).set({
      userId: ALICE_UID,
      day: "2026-12-29",
      taskKey: "monitor",
      taskName: "कार्यालय अनुगमन",
      count: 2,
      hours: 1,
      minutes: 30,
      totalMinutes: 90,
      details: ["गृह मन्त्रालय", "संघीय मामिला मन्त्रालय"],
      roleScope: "o",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workEntries").doc(entryId).update({
      count: 3,
      hours: 2,
      minutes: 0,
      totalMinutes: 120,
      details: ["गृह मन्त्रालय", "संघीय मामिला मन्त्रालय", "शिक्षा मन्त्रालय"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List own subcollection succeeds even when empty or populated
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("workEntries").get());
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("workEntries").get());

  // Cross-user list/read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workEntries").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workEntries").doc(entryId).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workEntries").doc(entryId).delete());

  // Reject immutable field mutation (day / createdAt)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workEntries").doc(entryId).update({
      day: "2026-12-30",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject @DocumentId 'id' inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workEntries").doc("2026-12-29__letter").set({
      id: "2026-12-29__letter",
      userId: ALICE_UID,
      day: "2026-12-29",
      taskKey: "letter",
      taskName: "पत्राचार",
      count: 1,
      hours: 0,
      minutes: 20,
      totalMinutes: 20,
      details: [],
      roleScope: "o",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("ComplaintStatusLog create, immutable updates blocked, delete allowed for undo, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const logId = "log_001";

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("statusLogs").doc(logId).set({
      userId: ALICE_UID,
      logType: "added",
      amount: 5,
      dayMs: 1766966400000,
      day: "2026-12-29",
      bsDate: "पुस १४, २०८३",
      createdAt: past,
    })
  );

  // Updates forbidden on append-only log
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("statusLogs").doc(logId).update({
      amount: 10,
    })
  );

  // Invalid logType rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("statusLogs").doc("log_002").set({
      userId: ALICE_UID,
      logType: "invalid",
      amount: 5,
      dayMs: 1766966400000,
      day: "2026-12-29",
      bsDate: "पुस १४, २०८३",
      createdAt: past,
    })
  );

  // Cross-user read/delete rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("statusLogs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("statusLogs").doc(logId).delete());

  // Owner undo delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("statusLogs").doc(logId).delete()
  );
});
