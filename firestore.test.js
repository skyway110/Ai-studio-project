const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hafez_123";
const BOB_UID = "bob_hafez_456";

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

function validFortunePayload(uid, createdAt = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    poemId: "ghazal_1",
    intentionCategory: "عشق و احساس",
    interpretationSummary: "نشانی از گشایش و آرامش در راه است.",
    mainMessage: "با امید و توکل گام بردار.",
    intentionInterpretation: "در مسیر دل خود شکیبا و صادق باش.",
    positiveSigns: "همراهی و گشایش در روزهای پیش رو.",
    warnings: "از شتاب‌زدگی و تردید پرهیز کن.",
    recommendation: "لحظه‌ای آرام بگیر و با دل روشن تصمیم بگیر.",
    note: "یادداشت شخصی",
    favorite: false,
    source: "random",
    createdAt,
    updatedAt: createdAt,
  };
}

test("Unauthenticated user cannot read or write fortunes or favorites", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("fortunes").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("fortunes").doc("f1").set(validFortunePayload(ALICE_UID))
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("favorite_poems").doc("ghazal_1").get()
  );
});

test("Owner can list empty collections, create, partially update, and delete fortune", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = db.collection("users").doc(ALICE_UID).collection("fortunes").doc("fortune_001");

  // Empty list must succeed
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("fortunes").get());

  // Valid create
  await assertSucceeds(ref.set(validFortunePayload(ALICE_UID)));

  // Valid partial update
  await assertSucceeds(
    ref.update({
      note: "بسیار دلگرم‌کننده بود",
      favorite: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(ref.update({ verified: true, updatedAt: new Date(Date.now() - 500) }));

  // Reject immutable createdAt edit
  await assertFails(
    ref.update({ createdAt: new Date(Date.now() - 100), updatedAt: new Date(Date.now() - 100) })
  );

  // Reject future timestamp
  await assertFails(
    db
      .collection("users")
      .doc(ALICE_UID)
      .collection("fortunes")
      .doc("fortune_future")
      .set(validFortunePayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Valid delete
  await assertSucceeds(ref.delete());
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("fortunes")
      .doc("bob_f1")
      .set(validFortunePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("fortunes").doc("bob_f1").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("fortunes").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("fortunes")
      .doc("bob_f1")
      .update({ favorite: true, updatedAt: new Date(Date.now() - 500) })
  );
});

test("Favorite poem bookmark create/get/delete succeeds and update fails", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const favRef = db.collection("users").doc(ALICE_UID).collection("favorite_poems").doc("ghazal_1");
  await assertSucceeds(
    favRef.set({
      userId: ALICE_UID,
      poemId: "ghazal_1",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(favRef.get());
  await assertFails(favRef.update({ poemId: "ghazal_2" }));
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("favorite_poems").doc("ghazal_99").set({
      userId: ALICE_UID,
      poemId: "ghazal_1",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(favRef.delete());
});
