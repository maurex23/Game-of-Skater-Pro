const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_skate_123";
const BOB_UID = "bob_skate_456";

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

test("Unauthenticated user cannot read or write sessions or entries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sessions").doc("2026-12-02").set({
      userId: ALICE_UID,
      dateKey: "2026-12-02",
      spotName: "Pista Central",
      notes: "",
      totalHits: 5,
      totalMisses: 2,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Authenticated owner can create and update session and entries in batch", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const sessionRef = aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("2026-12-02");
  const entryRef = sessionRef.collection("entries").doc("kickflip");

  const batch = aliceDb.batch();
  batch.set(sessionRef, {
    userId: ALICE_UID,
    dateKey: "2026-12-02",
    spotName: "Skatepark Sul",
    notes: "Treino de flip e borda",
    totalHits: 4,
    totalMisses: 1,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(entryRef, {
    userId: ALICE_UID,
    sessionId: "2026-12-02",
    trickId: "kickflip",
    trickName: "Kickflip",
    category: "SOLO",
    level: 2,
    hits: 4,
    misses: 1,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  await assertSucceeds(
    sessionRef.update({
      spotName: "Skatepark Sul",
      notes: "Fechei 6 kickflips",
      totalHits: 6,
      totalMisses: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    entryRef.update({
      hits: 6,
      misses: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertSucceeds(sessionRef.collection("entries").get());
});

test("Rejects invalid payloads, ghost fields, immutable mutation, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const sessionRef = aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("2026-12-02");

  // Extra @DocumentId id field must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("2026-12-03").set({
      id: "2026-12-03",
      userId: ALICE_UID,
      dateKey: "2026-12-03",
      spotName: "",
      notes: "",
      totalHits: 1,
      totalMisses: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Future timestamp must fail
  await assertFails(
    sessionRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-02",
      spotName: "",
      notes: "",
      totalHits: 1,
      totalMisses: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: past,
    })
  );

  // Valid create first
  await assertSucceeds(
    sessionRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-02",
      spotName: "Plaza",
      notes: "",
      totalHits: 1,
      totalMisses: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Mutating immutable createdAt or dateKey must fail
  await assertFails(
    sessionRef.update({
      dateKey: "2026-12-03",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid category in entry must fail
  await assertFails(
    sessionRef.collection("entries").doc("bad_trick").set({
      userId: ALICE_UID,
      sessionId: "2026-12-02",
      trickId: "bad_trick",
      trickName: "Invalid",
      category: "INVALID_CAT",
      level: 2,
      hits: 1,
      misses: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user isolation: Bob cannot read, write, or delete Alice's sessions or entries", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const past = new Date(Date.now() - 5000);
    await db.collection("users").doc(ALICE_UID).collection("sessions").doc("2026-12-02").set({
      userId: ALICE_UID,
      dateKey: "2026-12-02",
      spotName: "Bowl",
      notes: "",
      totalHits: 3,
      totalMisses: 1,
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").doc("2026-12-02").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sessions").doc("2026-12-02").update({
      notes: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sessions").doc("2026-12-02").delete()
  );
});

test("Allows multiple mode-scoped sessions on the same dateKey and zero-entry Friend summaries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const treinoRef = aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("2026-12-15_treino_1734282590_1");
  const friendRef = aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("2026-12-15_gos_amigo_1734282595_2");

  const batch = aliceDb.batch();
  batch.set(treinoRef, {
    userId: ALICE_UID,
    dateKey: "2026-12-15",
    spotName: "Modo Treino (N1,N2)",
    notes: "Modo: Treino de Manobras • N1,N2 • Combo máx: 2x • Ollie (2A/0E)",
    totalHits: 2,
    totalMisses: 0,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(treinoRef.collection("entries").doc("mn_126"), {
    userId: ALICE_UID,
    sessionId: "2026-12-15_treino_1734282590_1",
    trickId: "mn_126",
    trickName: "Casper",
    category: "FREESTYLE",
    level: 2,
    hits: 2,
    misses: 0,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(friendRef, {
    userId: ALICE_UID,
    dateKey: "2026-12-15",
    spotName: "Game of S.K.A.T.E. • Vs. Amigo",
    notes: "Modo: Game of S.K.A.T.E. vs Amigo • Jogador 1 (SK) x Jogador 2 (S) • Em andamento",
    totalHits: 0,
    totalMisses: 3,
    createdAt: now,
    updatedAt: now,
  });

  await assertSucceeds(batch.commit());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("sessions").orderBy("dateKey", "desc").get());
});

