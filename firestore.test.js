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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("public_profiles").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    unauthDb.collection("posts").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("predictions").get()
  );
});

test("Private user account: owner CRUD works with username; cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_fc",
      displayName: "Alice Predictor",
      email: "alice@example.com",
      favoriteLeagueId: "premier_league",
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update to Amharic & username
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      username: "alice_ethiopic",
      preferredLanguage: "am",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid uppercase/short username
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      username: "A!",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read/write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "en",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field & future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "en",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Public profiles & leaderboard: filtered query succeeds; unfiltered query & cross-user edit fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_fc",
      displayName: "Alice FC",
      bio: "Premier League & Ethiopian PL fan",
      favoriteClub: "St. George FC",
      favoriteLeagueId: "ethiopian_pl",
      avatarUrl: "preset:neon_shield",
      weeklyPoints: 20,
      monthlyPoints: 50,
      totalPredictions: 2,
      postsCount: 1,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered leaderboard query aligned with Kotlin repository
  await assertSucceeds(
    bobDb.collection("public_profiles").where("visibility", "==", "PUBLIC").get()
  );

  // Unfiltered list query must fail
  await assertFails(bobDb.collection("public_profiles").get());

  // Cross-user update must fail
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      weeklyPoints: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid username format
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      username: "Invalid Handle!",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow update with extra @DocumentId id field must fail
  await assertFails(
    bobDb.collection("public_profiles").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      username: "bob_fc",
      displayName: "Bob",
      weeklyPoints: 0,
      monthlyPoints: 0,
      totalPredictions: 0,
      postsCount: 0,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Match predictions: owner submit & update succeed; cross-user & invalid scores fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const predRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("predictions")
    .doc("epl_ars_che");

  await assertSucceeds(
    predRef.set({
      userId: ALICE_UID,
      matchId: "epl_ars_che",
      leagueId: "premier_league",
      leagueName: "Premier League",
      homeTeam: "Arsenal",
      awayTeam: "Chelsea",
      kickoffLabel: "Sat • 17:30 EAT",
      predictedHomeScore: 2,
      predictedAwayScore: 1,
      note: "Strong home midfield control",
      status: "SUBMITTED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Update score prediction
  await assertSucceeds(
    predRef.update({
      predictedHomeScore: 3,
      predictedAwayScore: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Query owner's predictions list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("predictions").get()
  );

  // Reject cross-user prediction read/write
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("predictions").get()
  );

  // Reject out-of-range score (> 20)
  await assertFails(
    predRef.update({
      predictedHomeScore: 25,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Community posts, edit, atomic likes, and atomic comments add/delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const postRef = aliceDb.collection("posts").doc("post_1");
  await assertSucceeds(
    postRef.set({
      authorId: ALICE_UID,
      authorUsername: "alice_fc",
      authorName: "Alice FC",
      leagueId: "ethiopian_pl",
      title: "Addis Derby Tactical Preview",
      content: "Expecting a tight 1-1 draw between St. George and Ethiopian Coffee.",
      matchTag: "St. George vs Ethiopian Coffee",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Author can edit own post; non-author cannot
  await assertSucceeds(
    postRef.update({
      title: "Addis Derby Updated Preview",
      content: "St. George pressing high in the first half.",
      leagueId: "ethiopian_pl",
      matchTag: "St. George vs Ethiopian Coffee",
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1400),
    })
  );

  // Filtered feed query succeeds; unfiltered fails
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(bobDb.collection("posts").get());

  // Non-atomic like inflation without liked_posts marker must FAIL
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Atomic Like WriteBatch by Bob succeeds
  const likeBatch = bobDb.batch();
  likeBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_1"),
    {
      userId: BOB_UID,
      postId: "post_1",
      createdAt: new Date(Date.now() - 500),
    }
  );
  likeBatch.update(bobDb.collection("posts").doc("post_1"), {
    likesCount: 1,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(likeBatch.commit());

  // Atomic Unlike WriteBatch by Bob succeeds
  const unlikeBatch = bobDb.batch();
  unlikeBatch.delete(
    bobDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_1")
  );
  unlikeBatch.update(bobDb.collection("posts").doc("post_1"), {
    likesCount: 0,
    updatedAt: new Date(Date.now() - 400),
  });
  await assertSucceeds(unlikeBatch.commit());

  // Atomic Comment WriteBatch by Bob succeeds
  const commentBatch = bobDb.batch();
  const commentRef = bobDb
    .collection("posts")
    .doc("post_1")
    .collection("comments")
    .doc("comment_1");
  commentBatch.set(commentRef, {
    postId: "post_1",
    authorId: BOB_UID,
    authorUsername: "bob_tactical",
    authorName: "Bob Tactical",
    text: "Great analysis! I also have 1-1.",
    visibility: "PUBLIC",
    createdAt: new Date(Date.now() - 300),
  });
  commentBatch.update(bobDb.collection("posts").doc("post_1"), {
    commentsCount: 1,
    lastCommentId: "comment_1",
    updatedAt: new Date(Date.now() - 300),
  });
  await assertSucceeds(commentBatch.commit());

  // Filtered comments query succeeds
  await assertSucceeds(
    aliceDb
      .collection("posts")
      .doc("post_1")
      .collection("comments")
      .where("visibility", "==", "PUBLIC")
      .get()
  );

  // Alice cannot delete Bob's comment with atomic decrement
  const badDeleteBatch = aliceDb.batch();
  badDeleteBatch.delete(
    aliceDb.collection("posts").doc("post_1").collection("comments").doc("comment_1")
  );
  badDeleteBatch.update(aliceDb.collection("posts").doc("post_1"), {
    commentsCount: 0,
    lastCommentId: "comment_1",
    updatedAt: new Date(Date.now() - 200),
  });
  await assertFails(badDeleteBatch.commit());

  // Bob can delete his own comment with atomic decrement
  const deleteCommentBatch = bobDb.batch();
  deleteCommentBatch.delete(commentRef);
  deleteCommentBatch.update(bobDb.collection("posts").doc("post_1"), {
    commentsCount: 0,
    lastCommentId: "comment_1",
    updatedAt: new Date(Date.now() - 100),
  });
  await assertSucceeds(deleteCommentBatch.commit());

  // Bob cannot delete Alice's post; Alice can
  await assertFails(bobDb.collection("posts").doc("post_1").delete());
  await assertSucceeds(aliceDb.collection("posts").doc("post_1").delete());
});
