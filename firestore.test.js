const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function makeUserProfile(uid, ts = nowPast()) {
  return {
    userId: uid,
    displayName: "Alice Learner",
    email: "alice@example.com",
    cefrLevel: "B1",
    targetGoal: "Career & Interviews",
    preferredAccent: "US",
    correctionMode: "GENTLE",
    speakingSpeed: 1.0,
    indonesianHelpEnabled: true,
    darkThemeEnabled: true,
    onboardingCompleted: true,
    dailyGoalMinutes: 15,
    totalSpeakingMinutes: 0,
    totalSessions: 0,
    streakDays: 1,
    confidenceScore: 62,
    fluencyScore: 68,
    grammarScore: 70,
    pronunciationScore: 65,
    lastPracticeDate: "2026-12-03",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users cannot read or write any Fluently AI collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("vocabulary").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("daily_activity").get()
  );
});

test("Owner can create, read, and partially update UserProfile; rejects ghost fields & immutable tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = nowPast(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID, created))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Preferences update action
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredAccent: "UK",
      correctionMode: "STRICT",
      speakingSpeed: 0.85,
      darkThemeEnabled: false,
      updatedAt: nowPast(1000),
    })
  );

  // Metrics update action
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalSpeakingMinutes: 25,
      totalSessions: 3,
      streakDays: 4,
      fluencyScore: 76,
      grammarScore: 78,
      pronunciationScore: 74,
      lastPracticeDate: "2026-12-03",
      updatedAt: nowPast(500),
    })
  );

  // Reject ghost field shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: nowPast(500),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: nowPast(500),
      updatedAt: nowPast(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredAccent: "AU",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice's profile and subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    const ts = nowPast(10000);
    await adminDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID, ts));
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabulary")
      .doc("vocab_1")
      .set({
        userId: ALICE_UID,
        word: "catch up",
        meaningEn: "Talk with someone you haven't seen recently",
        meaningId: "Ngobrol untuk saling bertukar kabar",
        exampleSentence: "Let's catch up over coffee this weekend!",
        ipa: "/kætʃ ʌp/",
        synonyms: ["reconnect", "touch base"],
        cefrLevel: "B1",
        status: "NEW",
        reviewCount: 0,
        nextReviewEpochMs: Date.now(),
        createdAt: ts,
        updatedAt: ts,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: nowPast() })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("vocabulary").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("vocabulary").doc("vocab_1").delete()
  );
});

test("PracticeSession & ConversationTurn create, list, update, and reject @DocumentId field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast(10000);

  const sessionRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("sessions")
    .doc("session_001");

  await assertSucceeds(
    sessionRef.set({
      userId: ALICE_UID,
      title: "Job Interview Simulation",
      mode: "SCENARIO",
      scenarioId: "job_interview",
      accent: "US",
      durationMinutes: 5,
      turnCount: 4,
      fluencyScore: 78,
      grammarScore: 81,
      pronunciationScore: 75,
      summaryFeedback: "Great structure using STAR method; soften final consonants.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List sessions succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").get()
  );

  // Partial update session metrics
  await assertSucceeds(
    sessionRef.update({
      durationMinutes: 8,
      turnCount: 6,
      fluencyScore: 82,
      updatedAt: nowPast(500),
    })
  );

  // Create conversation turn
  await assertSucceeds(
    sessionRef.collection("messages").doc("msg_001").set({
      userId: ALICE_UID,
      role: "USER",
      text: "I very like working with international teams.",
      correctedText: "I really like working with international teams.",
      naturalText: "I really enjoy collaborating with international teams.",
      grammarExplanation: "Use 'really like' instead of 'very like' before verbs.",
      pronunciationTip: "Stress the third syllable in 'in-ter-NA-tion-al'.",
      estimatedPronunciationScore: 79,
      createdAt: ts,
    })
  );

  // List messages succeeds for owner
  await assertSucceeds(sessionRef.collection("messages").get());

  // Reject extra @DocumentId 'id' key on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("session_002")
      .set({
        id: "session_002",
        userId: ALICE_UID,
        title: "Invalid ID Field",
        mode: "VOICE_CHAT",
        accent: "US",
        durationMinutes: 2,
        turnCount: 2,
        fluencyScore: 70,
        grammarScore: 70,
        pronunciationScore: 70,
        summaryFeedback: "",
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("VocabularyItem and DailyActivity CRUD match Kotlin repository payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast(10000);

  const vocabRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("vocabulary")
    .doc("vocab_001");

  await assertSucceeds(
    vocabRef.set({
      userId: ALICE_UID,
      word: "on the same page",
      meaningEn: "Having a shared understanding of a plan or situation",
      meaningId: "Sepemahaman mengenai suatu rencana atau situasi",
      exampleSentence: "Let's review the specs so we're all on the same page.",
      ipa: "/ɒn ðə seɪm peɪdʒ/",
      synonyms: ["aligned", "in agreement"],
      cefrLevel: "B2",
      status: "NEW",
      reviewCount: 0,
      nextReviewEpochMs: Date.now() + 86400000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    vocabRef.update({
      status: "LEARNING",
      reviewCount: 1,
      nextReviewEpochMs: Date.now() + 172800000,
      updatedAt: nowPast(500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vocabulary").get()
  );

  const dayRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("daily_activity")
    .doc("2026-12-03");

  await assertSucceeds(
    dayRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-03",
      speakingMinutes: 12,
      sessionsCompleted: 2,
      vocabReviewed: 5,
      fluencyScore: 79,
      grammarScore: 81,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    dayRef.update({
      speakingMinutes: 20,
      sessionsCompleted: 3,
      vocabReviewed: 8,
      fluencyScore: 83,
      grammarScore: 84,
      updatedAt: nowPast(500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_activity").get()
  );
});
