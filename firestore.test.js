const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_solstice_1";
const BOB_UID = "bob_solstice_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validStorySavePayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    currentChapter: 1,
    highestChapterUnlocked: 1,
    shardsCollected: 0,
    harmonyScore: 50,
    ambitionScore: 50,
    relicsFound: [],
    choicesMade: [],
    endingsUnlocked: [],
    playTimeSeconds: 0,
    audioMuted: false,
    chapterComplete: false,
    lastEnding: "",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user: denied all reads and writes on saves", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saves").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saves").doc("main").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saves").doc("main").set(validStorySavePayload(ALICE_UID))
  );
});

test("Owner: can create, read, list (empty & non-empty), update, and delete StorySave", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const savesRef = aliceDb.collection("users").doc(ALICE_UID).collection("saves");

  // Empty list must succeed
  await assertSucceeds(savesRef.get());

  // Create main save mirroring Kotlin payload (no @DocumentId `id` field)
  await assertSucceeds(savesRef.doc("main").set(validStorySavePayload(ALICE_UID)));

  // Get & list non-empty
  await assertSucceeds(savesRef.doc("main").get());
  await assertSucceeds(savesRef.get());

  // Partial update mirroring Kotlin StoryRepository.updateProgress()
  await assertSucceeds(
    savesRef.doc("main").update({
      currentChapter: 2,
      highestChapterUnlocked: 2,
      shardsCollected: 3,
      harmonyScore: 65,
      ambitionScore: 45,
      relicsFound: ["sundial_fragment", "cartographer_seal"],
      choicesMade: ["c1_restore_seal"],
      playTimeSeconds: 185,
      chapterComplete: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ending unlock update
  await assertSucceeds(
    savesRef.doc("main").update({
      endingsUnlocked: ["DAWN_RESTORED"],
      lastEnding: "DAWN_RESTORED",
      chapterComplete: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(savesRef.doc("main").delete());
});

test("Cross-user isolation: Alice cannot read, list, create, update, or delete Bob's save", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("saves").doc("main").set(validStorySavePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobSaves = aliceDb.collection("users").doc(BOB_UID).collection("saves");

  await assertFails(bobSaves.get());
  await assertFails(bobSaves.doc("main").get());
  await assertFails(bobSaves.doc("main").update({ currentChapter: 4, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobSaves.doc("slot2").set(validStorySavePayload(BOB_UID)));
  await assertFails(bobSaves.doc("main").delete());
});

test("Schema & invariant enforcement: rejects shadow keys, id field, spoofed userId, future timestamp, out-of-range values", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const savesRef = aliceDb.collection("users").doc(ALICE_UID).collection("saves");

  // Extra @DocumentId 'id' field rejected
  await assertFails(savesRef.doc("bad_id_field").set(validStorySavePayload(ALICE_UID, { id: "bad_id_field" })));

  // Ghost field rejected
  await assertFails(savesRef.doc("ghost").set(validStorySavePayload(ALICE_UID, { isAdmin: true })));

  // Spoofed userId rejected
  await assertFails(savesRef.doc("spoof").set(validStorySavePayload(BOB_UID)));

  // Future timestamp rejected
  await assertFails(
    savesRef.doc("future_ts").set(validStorySavePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Invalid chapter number rejected
  await assertFails(savesRef.doc("bad_chapter").set(validStorySavePayload(ALICE_UID, { currentChapter: 9 })));

  // Invalid ending enum rejected
  await assertFails(savesRef.doc("bad_ending").set(validStorySavePayload(ALICE_UID, { lastEnding: "FAKE_ENDING" })));

  // Valid doc created, then reject immutable createdAt mutation and invalid update key
  await assertSucceeds(savesRef.doc("main").set(validStorySavePayload(ALICE_UID)));
  await assertFails(
    savesRef.doc("main").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    savesRef.doc("main").update({
      shardsCollected: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    savesRef.doc("main").update({
      ghostKey: "hack",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
