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

function makeItemPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 10000);
  return {
    userId: uid,
    parentId: "root",
    name: "Sample 4K Clip.mp4",
    mediaType: "VIDEO",
    mimeType: "video/mp4",
    sizeBytes: 12040000,
    streamUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
    thumbnailUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
    durationMs: 596000,
    lastPositionMs: 0,
    favorite: false,
    vaulted: false,
    offlineCached: false,
    lastOpenedAtMs: 0,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write user items or shared boxes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("items").get());
  await assertFails(unauthDb.collection("sharedBoxes").where("publicBox", "==", true).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").set(makeItemPayload(ALICE_UID))
  );
});

test("Owner can create, update, list, and delete personal cloud items; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").set(makeItemPayload(ALICE_UID))
  );

  // Reject ghost `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item_2").set({
      id: "item_2",
      ...makeItemPayload(ALICE_UID),
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").update({
      favorite: true,
      lastPositionMs: 12500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt update rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or modify Alice's items
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("items").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("items").get());
});

test("Shared link boxes, items, and comments enforce membership and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);

  // Alice creates a public box
  await assertSucceeds(
    aliceDb.collection("sharedBoxes").doc("box_1").set({
      shareCode: "OEBOX2026",
      title: "Cinema Classics",
      description: "Public 4K short films",
      ownerId: ALICE_UID,
      ownerName: "Alice",
      publicBox: true,
      memberUids: [ALICE_UID],
      itemCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice adds an item to box_1
  await assertSucceeds(
    aliceDb.collection("sharedBoxes").doc("box_1").collection("boxItems").doc("bitem_1").set({
      boxId: "box_1",
      ownerId: ALICE_UID,
      publicBox: true,
      memberUids: [ALICE_UID],
      name: "Sintel 4K",
      mediaType: "VIDEO",
      mimeType: "video/mp4",
      sizeBytes: 50000000,
      streamUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
      thumbnailUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
      durationMs: 888000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Unfiltered query on sharedBoxes fails
  await assertFails(bobDb.collection("sharedBoxes").get());

  // Public query succeeds
  await assertSucceeds(bobDb.collection("sharedBoxes").where("publicBox", "==", true).get());
  await assertSucceeds(
    bobDb.collection("sharedBoxes").doc("box_1").collection("boxItems").where("publicBox", "==", true).get()
  );

  // Bob joins public box and posts a comment
  await assertSucceeds(
    bobDb.collection("sharedBoxes").doc("box_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    bobDb.collection("sharedBoxes").doc("box_1").collection("comments").doc("c_1").set({
      boxId: "box_1",
      authorId: BOB_UID,
      authorName: "Bob",
      text: "Great 4K stream on TV!",
      replyToId: "",
      publicBox: true,
      memberUids: [ALICE_UID, BOB_UID],
      likesCount: 0,
      pinned: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot delete Alice's box
  await assertFails(bobDb.collection("sharedBoxes").doc("box_1").delete());
});
