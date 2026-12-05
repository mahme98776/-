const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const ts = () => new Date(Date.now() - 1000);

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

function validProfile(uid) {
  return {
    userId: uid,
    displayName: "أحمد",
    themeId: "light",
    fontFamilyId: "amiri",
    quranFontSizeSp: 24,
    dailyWirdPages: 4,
    onboardingCompleted: true,
    createdAt: ts(),
    updatedAt: ts(),
  };
}

function validProgress(uid) {
  return {
    userId: uid,
    lastSurahNumber: 1,
    lastAyahNumber: 1,
    lastPageNumber: 1,
    pagesReadToday: 2,
    ayatReadToday: 14,
    readingMinutesToday: 12,
    totalPagesRead: 10,
    completedKhatmas: 0,
    currentStreak: 3,
    longestStreak: 7,
    activeDays: 5,
    lastActiveDate: "2026-11-14",
    weeklyPages: [1, 2, 0, 3, 2, 1, 2],
    memorizedSurahs: [1, 112, 113, 114],
    unlockedAchievements: ["beginner_10"],
    kidsStars: 5,
    createdAt: ts(),
    updatedAt: ts(),
  };
}

function validBookmark(uid) {
  return {
    userId: uid,
    surahNumber: 2,
    ayahNumber: 255,
    pageNumber: 42,
    surahName: "البقرة",
    ayahTextPreview: "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ",
    folderName: "مفضلة",
    createdAt: ts(),
    updatedAt: ts(),
  };
}

function validJournal(uid) {
  return {
    userId: uid,
    surahNumber: 18,
    ayahNumber: 10,
    surahName: "الكهف",
    title: "تأمل في دعاء أصحاب الكهف",
    reflection: "ربنا آتنا من لدنك رحمة وهيئ لنا من أمرنا رشدا",
    tag: "رحمة",
    createdAt: ts(),
    updatedAt: ts(),
  };
}

test("Unauthenticated user: denied all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("journal").get());
  await assertFails(unauthDb.collection("family_khatmas").get());
});

test("User profile: owner create, update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeId: "sepia",
      updatedAt: ts(),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: ts(),
    })
  );

  // Cross-user read/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
});

test("Reading progress: owner CRUD and bounds enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("reading").set(validProgress(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("reading").update({
      lastPageNumber: 42,
      updatedAt: ts(),
    })
  );

  // Invalid surah number rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("reading").update({
      lastSurahNumber: 200,
      updatedAt: ts(),
    })
  );

  // Cross-user rejected
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("progress").doc("reading").get()
  );
});

test("Bookmarks and Journal: owner CRUD, list, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("bm_1").set(validBookmark(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("journal").doc("j_1").set(validJournal(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("journal").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("journal").doc("j_1").get()
  );
});

test("Family Khatma: member query alignment and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("family_khatmas").doc("fk_1").set({
      ownerId: ALICE_UID,
      title: "ختمة العائلة",
      inviteCode: "FAM1234",
      memberUids: [ALICE_UID],
      completedJuz: [1, 2],
      createdAt: ts(),
      updatedAt: ts(),
    })
  );

  // Aligned query succeeds
  await assertSucceeds(
    aliceDb.collection("family_khatmas").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Unfiltered list fails (rules are not filters)
  await assertFails(aliceDb.collection("family_khatmas").get());

  // Non-member Bob cannot read or list Alice's family khatma
  await assertFails(bobDb.collection("family_khatmas").doc("fk_1").get());
  await assertFails(
    bobDb.collection("family_khatmas").where("memberUids", "array-contains", ALICE_UID).get()
  );
});
