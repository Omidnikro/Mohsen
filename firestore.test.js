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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function sampleCourse(uid, now) {
  return {
    userId: uid,
    titleFa: "اصول حسابداری ۱",
    titleEn: "Principles of Accounting I",
    professor: "دکتر کریمی",
    category: "MAJOR",
    credits: 3,
    colorHex: "#0E6B6B",
    room: "کلاس ۳۰۴",
    progressPercent: 25,
    createdAt: now,
    updatedAt: now,
  };
}

function sampleSession(uid, courseId, now) {
  return {
    userId: uid,
    courseId,
    courseTitleFa: "اصول حسابداری ۱",
    courseTitleEn: "Principles of Accounting I",
    professor: "دکتر کریمی",
    colorHex: "#0E6B6B",
    dayOfWeek: 0,
    startMinutes: 480,
    endMinutes: 600,
    room: "کلاس ۳۰۴",
    sessionType: "THEORY",
    createdAt: now,
    updatedAt: now,
  };
}

function sampleNote(uid, courseId, now) {
  return {
    userId: uid,
    courseId,
    courseTitleFa: "اصول حسابداری ۱",
    courseTitleEn: "Principles of Accounting I",
    colorHex: "#0E6B6B",
    titleFa: "معادله اساسی حسابداری",
    titleEn: "Accounting Equation",
    bodyFa: "دارایی = بدهی + سرمایه",
    bodyEn: "Assets = Liabilities + Equity",
    noteType: "FORMULA",
    pinned: true,
    completed: false,
    createdAt: now,
    updatedAt: now,
  };
}

function samplePrefs(uid, now) {
  return {
    userId: uid,
    language: "fa",
    studentName: "محسن",
    university: "دانشگاه آزاد اسلامی",
    seeded: true,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);
  await assertFails(unauth.collection(`users/${ALICE_UID}/courses`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/courses/c1`).set(sampleCourse(ALICE_UID, now))
  );
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/notes/n1`).set(sampleNote(ALICE_UID, "c1", now))
  );
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/sessions/s1`).set(sampleSession(ALICE_UID, "c1", now))
  );
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/profile/prefs`).set(samplePrefs(ALICE_UID, now))
  );
});

test("Owner can CRUD profile, courses, sessions, and notes with Kotlin payloads", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Prefs
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/profile/prefs`).set(samplePrefs(ALICE_UID, created))
  );
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/profile/prefs`).update({
      language: "en",
      updatedAt: updated,
    })
  );

  // Course
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/courses/course_1`).set(sampleCourse(ALICE_UID, created))
  );
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/courses`).get());
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/courses/course_1`).update({
      professor: "استاد رضایی",
      progressPercent: 40,
      updatedAt: updated,
    })
  );

  // Session
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/sessions/sess_1`).set(sampleSession(ALICE_UID, "course_1", created))
  );
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/sessions/sess_1`).update({
      startMinutes: 540,
      endMinutes: 660,
      updatedAt: updated,
    })
  );

  // Note
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/notes/note_1`).set(sampleNote(ALICE_UID, "course_1", created))
  );
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/notes/note_1`).update({
      pinned: false,
      completed: true,
      updatedAt: updated,
    })
  );

  // Delete
  await assertSucceeds(alice.doc(`users/${ALICE_UID}/notes/note_1`).delete());
  await assertSucceeds(alice.doc(`users/${ALICE_UID}/sessions/sess_1`).delete());
  await assertSucceeds(alice.doc(`users/${ALICE_UID}/courses/course_1`).delete());
});

test("Cross-user isolation: Bob cannot read or mutate Alice's data", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.doc(`users/${ALICE_UID}/courses/c1`).set(sampleCourse(ALICE_UID, now));
    await adminDb.doc(`users/${ALICE_UID}/notes/n1`).set(sampleNote(ALICE_UID, "c1", now));
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.doc(`users/${ALICE_UID}/courses/c1`).get());
  await assertFails(bob.collection(`users/${ALICE_UID}/courses`).get());
  await assertFails(
    bob.doc(`users/${ALICE_UID}/courses/c1`).update({ professor: "Hacker", updatedAt: now })
  );
  await assertFails(bob.doc(`users/${ALICE_UID}/notes/n1`).delete());
});

test("Schema hardening: rejects extra id field, future timestamp, invalid time range, ghost field, and immutable field mutation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const future = new Date(Date.now() + 60000);

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    alice.doc(`users/${ALICE_UID}/courses/c_id`).set({
      id: "c_id",
      ...sampleCourse(ALICE_UID, created),
    })
  );

  // Future timestamp rejected
  await assertFails(
    alice.doc(`users/${ALICE_UID}/courses/c_fut`).set(sampleCourse(ALICE_UID, future))
  );

  // Invalid session time range (end <= start) rejected
  await assertFails(
    alice.doc(`users/${ALICE_UID}/sessions/s_bad`).set({
      ...sampleSession(ALICE_UID, "c1", created),
      startMinutes: 600,
      endMinutes: 540,
    })
  );

  // Ghost field rejected
  await assertFails(
    alice.doc(`users/${ALICE_UID}/notes/n_ghost`).set({
      ...sampleNote(ALICE_UID, "c1", created),
      isAdmin: true,
    })
  );

  // Immutable createdAt mutation rejected
  await alice.doc(`users/${ALICE_UID}/courses/c_imm`).set(sampleCourse(ALICE_UID, created));
  await assertFails(
    alice.doc(`users/${ALICE_UID}/courses/c_imm`).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bad color hex rejected
  await assertFails(
    alice.doc(`users/${ALICE_UID}/courses/c_hex`).set({
      ...sampleCourse(ALICE_UID, created),
      colorHex: "teal",
    })
  );
});
