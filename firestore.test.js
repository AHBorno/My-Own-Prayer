const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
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

function validCreatePayload(uid, createdDate = new Date(Date.now() - 5000)) {
  return {
    uid,
    email: "believer@example.com",
    displayName: "Abdullah",
    enabledPrayers: ["Fajr", "Dhuhr", "Asr", "Maghrib", "Isha", "Tahajjud"],
    enabledForbiddenTimes: ["Sunrise Transition", "Midday Solar Zenith"],
    localTimings: {
      Fajr: "05:15",
      Dhuhr: "13:15",
      Maghrib: "18:20",
    },
    localEnabled: {
      Fajr: true,
      Dhuhr: true,
      Asr: false,
      Maghrib: true,
      Isha: false,
    },
    localLastUpdatedMillis: 1733350000000,
    hijriWidget: {
      transparent: false,
      fontColorArgb: -1,
      colorSliderPosition: 0.0,
      dateStyle: "split_day_left",
      language: "en",
      sidewaysRight: false,
    },
    tasbeeh: {
      currentCount: 14,
      totalCount: 147,
      roundCount: 4,
    },
    lastDeviceId: "device-uuid-001",
    lastDeviceName: "Google Pixel 8",
    overwriteEpoch: 1,
    createdAt: createdDate,
    updatedAt: createdDate,
  };
}

test("Unauthenticated user cannot read or write backup documents", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validCreatePayload(ALICE_UID)));
});

test("Authenticated owner can create, get, update (with hijriWidget & tasbeeh), and delete their own backup document", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);

  // Create (mirrors CloudPreferencesRepository create payload)
  await assertSucceeds(aliceRef.set(validCreatePayload(ALICE_UID)));

  // Get
  const snap = await assertSucceeds(aliceRef.get());
  assert.equal(snap.exists, true);
  assert.equal(snap.data().uid, ALICE_UID);
  assert.equal(snap.data().tasbeeh.totalCount, 147);
  assert.equal(snap.data().hijriWidget.dateStyle, "split_day_left");

  // Update (mirrors CloudPreferencesRepository update payload without uid/createdAt)
  await assertSucceeds(
    aliceRef.update({
      email: "alice@example.com",
      displayName: "Alice",
      enabledPrayers: ["Fajr", "Maghrib"],
      enabledForbiddenTimes: ["Sunset Transition"],
      localTimings: { Fajr: "05:00" },
      localEnabled: { Fajr: true, Dhuhr: false, Asr: false, Maghrib: false, Isha: false },
      localLastUpdatedMillis: 1733350005000,
      hijriWidget: {
        transparent: true,
        fontColorArgb: -15616022,
        colorSliderPosition: 0.88,
        dateStyle: "vertical_sideways",
        fontStyle: "nothing_dots",
        language: "bn",
        sidewaysRight: true,
      },
      tasbeeh: {
        currentCount: 0,
        totalCount: 200,
        roundCount: 6,
      },
      lastDeviceId: "device-uuid-002",
      lastDeviceName: "Samsung Galaxy S24",
      overwriteEpoch: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verify updated provenance and sidewaysRight
  const updatedSnap = await assertSucceeds(aliceRef.get());
  assert.equal(updatedSnap.data().lastDeviceName, "Samsung Galaxy S24");
  assert.equal(updatedSnap.data().overwriteEpoch, 2);
  assert.equal(updatedSnap.data().hijriWidget.sidewaysRight, true);

  // Delete
  await assertSucceeds(aliceRef.delete());
});

test("Cross-user access and collection listing are denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validCreatePayload(ALICE_UID)));

  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.collection("users").get());

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).set(validCreatePayload(ALICE_UID)));
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
});

test("Validation rejects malformed fields, invalid hijriWidget/tasbeeh values, extra fields, and createdAt tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);

  // Reject wrong uid inside payload
  await assertFails(aliceRef.set(validCreatePayload(BOB_UID)));

  // Reject unknown prayer name
  const badPrayer = validCreatePayload(ALICE_UID);
  badPrayer.enabledPrayers = ["Fajr", "InvalidPrayer"];
  await assertFails(aliceRef.set(badPrayer));

  // Reject invalid HH:mm format in localTimings
  const badTime = validCreatePayload(ALICE_UID);
  badTime.localTimings = { Fajr: "25:99" };
  await assertFails(aliceRef.set(badTime));

  // Reject invalid hijriWidget dateStyle
  const badWidgetStyle = validCreatePayload(ALICE_UID);
  badWidgetStyle.hijriWidget.dateStyle = "unknown_style";
  await assertFails(aliceRef.set(badWidgetStyle));

  // Reject invalid hijriWidget fontStyle
  const badWidgetFont = validCreatePayload(ALICE_UID);
  badWidgetFont.hijriWidget.fontStyle = "unknown_font";
  await assertFails(aliceRef.set(badWidgetFont));

  // Reject out-of-range hijriWidget slider position
  const badWidgetSlider = validCreatePayload(ALICE_UID);
  badWidgetSlider.hijriWidget.colorSliderPosition = 1.5;
  await assertFails(aliceRef.set(badWidgetSlider));

  // Reject negative tasbeeh count
  const badTasbeeh = validCreatePayload(ALICE_UID);
  badTasbeeh.tasbeeh.totalCount = -5;
  await assertFails(aliceRef.set(badTasbeeh));

  // Reject extra key in tasbeeh
  const extraTasbeehKey = validCreatePayload(ALICE_UID);
  extraTasbeehKey.tasbeeh.dhikrIndex = 2;
  await assertFails(aliceRef.set(extraTasbeehKey));

  // Reject unmodeled extra root field
  const extraField = validCreatePayload(ALICE_UID);
  extraField.unexpected = "hack";
  await assertFails(aliceRef.set(extraField));

  // Reject non-boolean sidewaysRight
  const badSideways = validCreatePayload(ALICE_UID);
  badSideways.hijriWidget.sidewaysRight = "yes";
  await assertFails(aliceRef.set(badSideways));

  // Reject negative overwriteEpoch or oversized device name/id
  const negativeEpoch = validCreatePayload(ALICE_UID);
  negativeEpoch.overwriteEpoch = -1;
  await assertFails(aliceRef.set(negativeEpoch));

  const longDeviceName = validCreatePayload(ALICE_UID);
  longDeviceName.lastDeviceName = "A".repeat(101);
  await assertFails(aliceRef.set(longDeviceName));

  const longDeviceId = validCreatePayload(ALICE_UID);
  longDeviceId.lastDeviceId = "B".repeat(129);
  await assertFails(aliceRef.set(longDeviceId));

  // Reject future updatedAt timestamp
  const futurePayload = validCreatePayload(ALICE_UID);
  futurePayload.updatedAt = new Date(Date.now() + 3600000);
  await assertFails(aliceRef.set(futurePayload));

  // Legacy doc without hijriWidget/tasbeeh/device provenance can still be created and updated
  const legacyPayload = validCreatePayload(ALICE_UID);
  delete legacyPayload.hijriWidget;
  delete legacyPayload.tasbeeh;
  delete legacyPayload.lastDeviceId;
  delete legacyPayload.lastDeviceName;
  delete legacyPayload.overwriteEpoch;
  await assertSucceeds(aliceRef.set(legacyPayload));

  // Reject createdAt tampering on update
  await assertFails(
    aliceRef.update({
      createdAt: new Date(1000),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
