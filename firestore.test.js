const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_reader_01";
const BOB_UID = "bob_reader_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validBookPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Dune",
    author: "Frank Herbert",
    genre: "Science Fiction",
    publicationYear: 1965,
    totalPages: 688,
    currentPage: 344,
    status: "READING",
    rating: 5,
    timesRead: 2,
    adaptationType: "BOTH",
    adaptationDetails: "Dune (1984, 2021, 2024 films) and Sci-Fi Channel miniseries (2000)",
    notes: "Essential sci-fi worldbuilding.",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Alice",
    designTheme: "CYBER",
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

test("Unauthenticated user: denied all reads and writes on users and books", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("books").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("books").doc("book_1").set(validBookPayload(ALICE_UID))
  );
});

test("UserProfile: owner create, theme switch update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Switch theme partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      designTheme: "FRUTIGER_AERO",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid theme enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      designTheme: "UNKNOWN_THEME",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      designTheme: "RETRO",
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write and root list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ designTheme: "MINIMALIST", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceDb.collection("users").get());
});

test("Book: owner create, list query, partial actions, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const booksRef = aliceDb.collection("users").doc(ALICE_UID).collection("books");

  // Empty subcollection list query succeeds (Kotlin observeBooks parity)
  await assertSucceeds(booksRef.get());

  // Create valid book (no @DocumentId `id` field)
  await assertSucceeds(booksRef.doc("book_dune").set(validBookPayload(ALICE_UID)));
  await assertSucceeds(booksRef.get());

  // Partial update: rating
  await assertSucceeds(
    booksRef.doc("book_dune").update({
      rating: 4,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Partial update: reading progress & reread count
  await assertSucceeds(
    booksRef.doc("book_dune").update({
      currentPage: 688,
      status: "COMPLETED",
      timesRead: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Partial update: adaptation verification
  await assertSucceeds(
    booksRef.doc("book_dune").update({
      adaptationType: "FILM",
      adaptationDetails: "Dune: Part One (2021) & Part Two (2024)",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner delete
  await assertSucceeds(booksRef.doc("book_dune").delete());
});

test("Book: rejects invalid bounds, ghost fields, future timestamps, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const booksRef = aliceDb.collection("users").doc(ALICE_UID).collection("books");

  // Reject extra @DocumentId `id` field on create
  await assertFails(
    booksRef.doc("book_extra_id").set(validBookPayload(ALICE_UID, { id: "book_extra_id" }))
  );

  // Reject rating outside 0..5
  await assertFails(
    booksRef.doc("book_bad_rating").set(validBookPayload(ALICE_UID, { rating: 6 }))
  );

  // Reject currentPage > totalPages
  await assertFails(
    booksRef.doc("book_bad_pages").set(validBookPayload(ALICE_UID, { totalPages: 200, currentPage: 250 }))
  );

  // Reject invalid adaptationType
  await assertFails(
    booksRef.doc("book_bad_adapt").set(validBookPayload(ALICE_UID, { adaptationType: "MUSICAL" }))
  );

  // Reject future timestamp
  await assertFails(
    booksRef.doc("book_future").set(validBookPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Reject identity spoofing
  await assertFails(
    booksRef.doc("book_spoof").set(validBookPayload(BOB_UID))
  );

  // Create valid book then test immutable createdAt / ghost field rejection on update
  await assertSucceeds(booksRef.doc("book_valid").set(validBookPayload(ALICE_UID)));
  await assertFails(
    booksRef.doc("book_valid").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    booksRef.doc("book_valid").update({
      rating: 5,
      ghostField: "hacked",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Book: cross-user isolation blocks Bob from reading, listing, updating, or deleting Alice's library", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).collection("books").doc("book_secret")
      .set(validBookPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceBooksAsBob = bobDb.collection("users").doc(ALICE_UID).collection("books");

  await assertFails(aliceBooksAsBob.get());
  await assertFails(aliceBooksAsBob.doc("book_secret").get());
  await assertFails(aliceBooksAsBob.doc("book_secret").update({ rating: 1, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceBooksAsBob.doc("book_secret").delete());
  await assertFails(aliceBooksAsBob.doc("book_inject").set(validBookPayload(BOB_UID)));
});
