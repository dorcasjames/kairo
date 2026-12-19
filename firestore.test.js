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

function buildValidProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Adaeze",
    occupation: "Nurse & Founder",
    careerFocus: "Telehealth Community Operations",
    needs: ["Voice Vision Aid", "Health Care"],
    hobbies: ["Bible Study", "Chess"],
    preferredLanguage: "yo",
    activePersonaId: "healthcare",
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildValidDevice(uid, ts) {
  return {
    userId: uid,
    deviceName: "Pixel 9 Pro",
    platform: "Android Phone",
    status: "ACTIVE",
    lastSeenAt: ts,
    createdAt: ts,
  };
}

test("Unauthenticated user: cannot read or write profiles or devices", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID, past))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("devices")
      .doc("dev_1")
      .set(buildValidDevice(ALICE_UID, past))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("devices").get()
  );
});

test("Owner: create, partial update, read, and delete user profile succeeds; tampering fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID, created))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Listing top-level users collection must fail
  await assertFails(aliceDb.collection("users").get());

  // Partial update on allowed mutable keys
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Adaeze O.",
      occupation: "Clinical Educator",
      careerFocus: "Health Literacy",
      needs: ["Health Care", "Bible Study"],
      hobbies: ["Chess"],
      preferredLanguage: "en",
      activePersonaId: "general",
      updatedAt: updated,
    })
  );

  // Immutable createdAt mutation must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Extra @DocumentId 'id' field on fresh doc must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).delete()
      .then(() =>
        aliceDb.collection("users").doc(ALICE_UID).set({
          id: ALICE_UID,
          ...buildValidProfile(ALICE_UID, created),
        })
      )
  );
});

test("Owner: linked devices create, list, update status, and delete succeeds; invalid fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const seen = new Date(Date.now() - 1000);
  const devicesRef = aliceDb.collection("users").doc(ALICE_UID).collection("devices");

  await assertSucceeds(devicesRef.doc("dev_phone").set(buildValidDevice(ALICE_UID, created)));
  await assertSucceeds(devicesRef.get());

  // Valid partial update
  await assertSucceeds(
    devicesRef.doc("dev_phone").update({
      status: "PAUSED",
      lastSeenAt: seen,
    })
  );

  // Invalid status enum fails
  await assertFails(
    devicesRef.doc("dev_phone").update({
      status: "DELETED",
      lastSeenAt: seen,
    })
  );

  // @DocumentId 'id' stored in document fails
  await assertFails(
    devicesRef.doc("dev_desktop").set({
      id: "dev_desktop",
      ...buildValidDevice(ALICE_UID, created),
    })
  );

  // Delete device succeeds
  await assertSucceeds(devicesRef.doc("dev_phone").delete());
});

test("Cross-user isolation: Alice cannot read, list, update, or delete Bob's profile or devices", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set(buildValidProfile(BOB_UID, past));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("devices")
      .doc("bob_dev")
      .set(buildValidDevice(BOB_UID, past));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ displayName: "Hijacked", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("devices").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("devices").doc("bob_dev").get());
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("devices")
      .doc("bob_dev")
      .delete()
  );
});
