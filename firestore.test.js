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

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    fullName: "Budi Santoso",
    username: "budi_otw",
    email: "budi.santoso@email.com",
    phone: "+62 812-3456-7890",
    city: "Jakarta Selatan",
    nik: "",
    simNumber: "",
    ktpFileName: "",
    simFileName: "",
    ktpUploaded: false,
    simUploaded: false,
    verificationStatus: "unverified",
    notificationsEnabled: true,
    favoriteCarIds: [],
    createdAt: now,
    updatedAt: now,
  };
}

function validOrderPayload(uid, now, overrides = {}) {
  return {
    userId: uid,
    bookingCode: "OTW-2026-084",
    carId: "honda-brio-rs",
    carName: "Honda Brio RS",
    carCategory: "City Car",
    carYearPlate: "2024 • B 1824 KJA",
    carImageKey: "brio",
    startDate: "2026-12-12",
    dateRangeLabel: "12–14 Des 2026",
    days: 2,
    dailyRate: 320000,
    serviceFee: 10000,
    totalAmount: 650000,
    paymentMethod: "qris",
    paymentStatus: "unpaid",
    adminStatus: "pending",
    orderStatus: "pending",
    notes: "Ambil unit pukul 09.00 WIB",
    poolLocation: "Pool Kemang, Jakarta Selatan",
    paidAtLabel: "",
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

test("Unauthenticated user cannot read or write profiles or orders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_1")
      .set(validOrderPayload(ALICE_UID, now))
  );
});

test("Owner can create and partially update their own UserProfile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Update verification docs
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nik: "3174012345670001",
      simNumber: "940812340012",
      ktpFileName: "ktp_budi.jpg",
      simFileName: "sim_budi.jpg",
      ktpUploaded: true,
      simUploaded: true,
      verificationStatus: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Update favorites
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      favoriteCarIds: ["honda-brio-rs"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Update notifications
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      notificationsEnabled: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject ghost field / immutable createdAt mutation / future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      notificationsEnabled: true,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access to UserProfile and orders is denied", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, now));
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("orders")
      .doc("order_bob")
      .set(validOrderPayload(BOB_UID, now));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("orders").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("orders").doc("order_bob").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("orders")
      .doc("order_bob")
      .update({ adminStatus: "approved", orderStatus: "active", updatedAt: new Date() })
  );
});

test("Owner can list, create, update, and lock terminal RentalOrders", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const ordersRef = aliceDb.collection("users").doc(ALICE_UID).collection("orders");

  // Empty list query succeeds
  await assertSucceeds(ordersRef.get());

  // Create order (no @DocumentId `id` field)
  await assertSucceeds(ordersRef.doc("order_1").set(validOrderPayload(ALICE_UID, created)));

  // Reject payload containing @DocumentId `id` field
  await assertFails(
    ordersRef.doc("order_2").set({
      ...validOrderPayload(ALICE_UID, created),
      id: "order_2",
    })
  );

  // Confirm QRIS payment
  await assertSucceeds(
    ordersRef.doc("order_1").update({
      paymentStatus: "paid",
      paidAtLabel: "12 Des 2026, 09:14 WIB",
      orderStatus: "active",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Admin status toggle
  await assertSucceeds(
    ordersRef.doc("order_1").update({
      adminStatus: "approved",
      orderStatus: "active",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Complete order (terminal state)
  await assertSucceeds(
    ordersRef.doc("order_1").update({
      orderStatus: "done",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: subsequent updates must fail
  await assertFails(
    ordersRef.doc("order_1").update({
      adminStatus: "rejected",
      orderStatus: "pending",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
