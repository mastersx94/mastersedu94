const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_teacher_1";
const BOB_UID = "bob_student_2";
const ADMIN_EMAIL = "mastersedu94@gmail.com";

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

test("Unauthenticated users cannot read or write users, records, or ai_history", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Teacher",
      username: "alice01",
      role: "TEACHER",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(db.collection("users").doc(ALICE_UID).collection("records").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("ai_history").get());
});

test("Teacher owner can create valid profile and update mutable fields; cannot self-assign ADMIN", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const nowish = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Teacher",
      username: "alice01",
      role: "TEACHER",
      detail: "Mathematics",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid partial update preserving userId, role, createdAt
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).update({
      fullName: "Alice Sharma",
      detail: "Physics",
      updatedAt: nowish,
    })
  );

  // Cannot escalate own role to ADMIN
  await assertFails(
    db.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: nowish,
    })
  );

  // Cannot self-assign ADMIN on fresh create
  await assertFails(
    db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      fullName: "Bob Hack",
      username: "bob99",
      role: "ADMIN",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject symbols in username / fullName and >16 length
  await assertFails(
    db.collection("users").doc(ALICE_UID).update({
      username: "alice@01",
      updatedAt: nowish,
    })
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).update({
      fullName: "This Name Exceeds Sixteen",
      updatedAt: nowish,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Teacher",
      username: "alice01",
      role: "TEACHER",
      createdAt: past,
      updatedAt: past,
    });
    await adminDb.collection("users").doc(ALICE_UID).collection("records").doc("rec_1").set({
      userId: ALICE_UID,
      role: "TEACHER",
      category: "ASSIGNMENT",
      title: "Algebra Worksheet",
      subtitle: "Chapter 3 equations",
      status: "ACTIVE",
      score: 92,
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("records").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("records").doc("rec_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can CRUD scoped records and ai_history; rejects ghost fields and future timestamps", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);

  // Empty subcollection list succeeds
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("records").get());
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("ai_history").get());

  // Valid Kotlin-mirrored record create (no `id` field)
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("records").doc("rec_10").set({
      userId: ALICE_UID,
      role: "TEACHER",
      category: "NOTICE",
      title: "Science Fair Friday",
      subtitle: "Main Hall at 10 AM",
      status: "ACTIVE",
      score: 100,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("records").doc("rec_10").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost `id` field on create
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("records").doc("rec_11").set({
      id: "rec_11",
      userId: ALICE_UID,
      role: "TEACHER",
      category: "NOTICE",
      title: "Bad ID",
      status: "ACTIVE",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("records").doc("rec_12").set({
      userId: ALICE_UID,
      role: "TEACHER",
      category: "NOTICE",
      title: "Future Time",
      status: "ACTIVE",
      createdAt: future,
      updatedAt: future,
    })
  );

  // Valid AI history entry
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("ai_history").doc("ai_1").set({
      userId: ALICE_UID,
      mode: "SEARCH",
      prompt: "Latest Nobel Prize in Physics",
      response: "Grounded search summary...",
      role: "TEACHER",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("records").doc("rec_10").delete());
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("ai_history").doc("ai_1").delete());
});

test("Verified admin email can manage profiles; unverified spoofed email is denied", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      fullName: "Bob Student",
      username: "bob02",
      role: "STUDENT",
      createdAt: past,
      updatedAt: past,
    });
  });

  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofedAdminDb.collection("users").doc(BOB_UID).get());

  const realAdminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(realAdminDb.collection("users").doc(BOB_UID).get());
  await assertSucceeds(
    realAdminDb.collection("users").doc(BOB_UID).update({
      detail: "Grade 10-A",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Clients cannot write to /admins registry
  await assertFails(
    realAdminDb.collection("admins").doc("admin_uid").set({ enabled: true })
  );
});
