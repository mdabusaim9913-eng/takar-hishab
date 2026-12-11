const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_saim_123";
const BOB_UID = "bob_other_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validRecordPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    month: 9,
    year: 2026,
    salary: 20000,
    rent: 3000,
    messFood: 4000,
    sentHome: 10000,
    savings: 2000,
    investment: 0,
    leftoverToSavings: 0,
    otherExpenses: 0,
    note: "বিনিয়োগ করা হয়নি, শুধু সঞ্চয়",
    customExpenses: [],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPlanPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    monthlySalary: 20000,
    roomRent: 3000,
    messFood: 4000,
    sentHome: 10000,
    savings: 2000,
    investment: 1000,
    emergencyFundGoal: 21000,
    longTermGoal: 2000000,
    seeded: true,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("records").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("records")
      .doc("2026_09")
      .set(validRecordPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("plan")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("plan")
      .set(validPlanPayload(ALICE_UID))
  );
});

test("Owner can create, list, get, partially update, and delete monthly records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const recordsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("records");

  // List empty subcollection succeeds (no existing() reference in allow list)
  await assertSucceeds(recordsCol.get());

  // Valid create (no @DocumentId `id` field in payload)
  await assertSucceeds(
    recordsCol.doc("2026_09").set(validRecordPayload(ALICE_UID))
  );

  // Get & list after create
  await assertSucceeds(recordsCol.doc("2026_09").get());
  await assertSucceeds(recordsCol.get());

  // Partial update with custom expenses and valid timestamp
  await assertSucceeds(
    recordsCol.doc("2026_09").update({
      savings: 2500,
      otherExpenses: 500,
      customExpenses: [
        { category: "যাতায়াত", amount: 500, note: "বাস ভাড়া" },
      ],
      note: "আপডেট করা হয়েছে",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete succeeds
  await assertSucceeds(recordsCol.doc("2026_09").delete());
});

test("Owner can create, read, and update plan settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const planDoc = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("plan");

  await assertSucceeds(planDoc.set(validPlanPayload(ALICE_UID)));
  await assertSucceeds(planDoc.get());
  await assertSucceeds(
    planDoc.update({
      monthlySalary: 25000,
      emergencyFundGoal: 30000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, update, or delete Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("records")
      .doc("2026_09")
      .set(validRecordPayload(ALICE_UID));
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("plan")
      .set(validPlanPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceRecords = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("records");
  const alicePlan = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("plan");

  await assertFails(aliceRecords.get());
  await assertFails(aliceRecords.doc("2026_09").get());
  await assertFails(
    aliceRecords.doc("2026_09").update({
      salary: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceRecords.doc("2026_09").delete());
  await assertFails(alicePlan.get());
  await assertFails(
    alicePlan.update({
      monthlySalary: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Security bounds reject ghost fields, immutable mutation, bad types, oversized payloads, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const recordsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("records");

  await assertSucceeds(
    recordsCol.doc("2026_09").set(validRecordPayload(ALICE_UID))
  );

  // Ghost field / @DocumentId `id` on create rejected
  await assertFails(
    recordsCol.doc("2026_10").set(
      validRecordPayload(ALICE_UID, { id: "2026_10", month: 10 })
    )
  );
  await assertFails(
    recordsCol.doc("2026_11").set(
      validRecordPayload(ALICE_UID, { isAdmin: true, month: 11 })
    )
  );

  // Spoofed userId rejected
  await assertFails(
    recordsCol.doc("2026_12").set(validRecordPayload(BOB_UID, { month: 12 }))
  );

  // Immutable createdAt or userId mutation on update rejected
  await assertFails(
    recordsCol.doc("2026_09").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    recordsCol.doc("2026_09").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Negative amount, invalid month, oversized note (>500 chars), oversized customExpenses (>50), future timestamp rejected
  await assertFails(
    recordsCol.doc("2026_09").update({
      salary: -100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    recordsCol.doc("2026_09").update({
      month: 13,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    recordsCol.doc("2026_09").update({
      note: "a".repeat(501),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    recordsCol.doc("2026_09").update({
      customExpenses: Array.from({ length: 51 }, (_, i) => ({
        category: `c${i}`,
        amount: 10,
        note: "",
      })),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    recordsCol.doc("2026_09").update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
