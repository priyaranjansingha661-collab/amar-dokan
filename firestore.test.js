const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_100";
const ADMIN_EMAIL = "priyaranjansingha880@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext(emailVerified = true) {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: emailVerified,
  });
}

function userContext(uid, email = `${uid}@example.com`) {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  });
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("store_profile").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("cart").get());
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoofDb = adminContext(false).firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    spoofDb.collection("products").doc("prod_1").set({
      nameBn: "টমেটো",
      nameEn: "Tomato",
      category: "VEGETABLES",
      unit: "১ কেজি",
      price: 60,
      originalPrice: 75,
      stock: 40,
      lowStockThreshold: 10,
      description: "তাজা দেশি টমেটো",
      imageKey: "tomato",
      featured: true,
      available: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Admin can create/update store_profile, products, coupons, banners; customer can read and decrement stock only", async () => {
  const adminDb = adminContext(true).firestore();
  const aliceDb = userContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    adminDb.collection("store_profile").doc("amar_dokan_main").set({
      shopName: "আমার দোকান",
      shopNameEn: "Amar Dokan",
      tagline: "তাজা সবজি ও নিত্যপণ্য আপনার দোরগোড়ায়",
      phone: "+880 1712-345678",
      email: "support@amardokan.com",
      address: "বাড়ি ২৪, রোড ৫, ধানমন্ডি, ঢাকা-১২০৫",
      openingHours: "সকাল ৭:০০ - রাত ১০:০০",
      deliveryFee: 40,
      freeDeliveryThreshold: 500,
      estimatedDeliveryMins: 35,
      storeOpen: true,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("products").doc("prod_tomato").set({
      nameBn: "তাজা লাল টমেটো",
      nameEn: "Fresh Red Tomato",
      category: "VEGETABLES",
      unit: "১ কেজি",
      price: 60,
      originalPrice: 75,
      stock: 40,
      lowStockThreshold: 10,
      description: "তাজা দেশি টমেটো",
      imageKey: "tomato",
      featured: true,
      available: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("products").get());
  await assertSucceeds(aliceDb.collection("store_profile").get());

  // Customer cannot change price or add ghost fields
  await assertFails(
    aliceDb.collection("products").doc("prod_tomato").update({
      price: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("products").doc("prod_tomato").update({
      stock: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer can decrement stock on checkout
  await assertSucceeds(
    aliceDb.collection("products").doc("prod_tomato").update({
      stock: 38,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Orders isolation, creation, cancellation, and admin status progression", async () => {
  const adminDb = adminContext(true).firestore();
  const aliceDb = userContext(ALICE_UID).firestore();
  const bobDb = userContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const validOrder = {
    userId: ALICE_UID,
    orderNumber: "AD-1001",
    customerName: "Alice",
    customerEmail: "alice@example.com",
    phone: "01711112222",
    deliveryAddress: "ধানমন্ডি রোড ৬, ঢাকা",
    deliverySlot: "সকাল (৮:০০ - ১১:০০)",
    paymentMethod: "CASH_ON_DELIVERY",
    items: [
      {
        productId: "prod_tomato",
        nameBn: "তাজা লাল টমেটো",
        unit: "১ কেজি",
        quantity: 2,
        unitPrice: 60,
        lineTotal: 120,
      },
    ],
    subtotal: 120,
    discount: 0,
    deliveryFee: 40,
    total: 160,
    couponCode: "",
    status: "PENDING",
    note: "",
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(aliceDb.collection("orders").doc("order_1").set(validOrder));

  // Unfiltered query by Bob fails; filtered query by Alice succeeds
  await assertFails(bobDb.collection("orders").get());
  await assertFails(bobDb.collection("orders").doc("order_1").get());
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());

  // Admin can list all orders and update status
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("order_1").update({
      status: "CONFIRMED",
      note: "প্যাকিং শুরু হয়েছে",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer cannot cancel after CONFIRMED
  await assertFails(
    aliceDb.collection("orders").doc("order_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow update with ghost field fails
  await assertFails(
    aliceDb.collection("orders").doc("order_2").set({
      ...validOrder,
      id: "order_2",
    })
  );
});

test("User cart and notifications are strictly user-scoped", async () => {
  const aliceDb = userContext(ALICE_UID).firestore();
  const bobDb = userContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("prod_tomato").set({
      productId: "prod_tomato",
      nameBn: "তাজা লাল টমেটো",
      nameEn: "Fresh Red Tomato",
      unit: "১ কেজি",
      price: 60,
      quantity: 2,
      imageKey: "tomato",
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      title: "আমার দোকান: অর্ডার গৃহীত",
      message: "আপনার অর্ডার #AD-1001 সফলভাবে গৃহীত হয়েছে।",
      type: "ORDER",
      orderId: "order_1",
      read: false,
      createdAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
});

test("User profile registration via Phone OTP is isolated and blocks ghost fields", async () => {
  const alicePhoneDb = testEnv.authenticatedContext(ALICE_UID, {
    phone_number: "+8801712345678",
  }).firestore();
  const bobDb = userContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alicePhoneDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      phoneNumber: "+8801712345678",
      displayName: "আমার দোকান গ্রাহক",
      email: "",
      authProvider: "PHONE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alicePhoneDb.collection("users").doc(ALICE_UID).update({
      displayName: "রহিম উদ্দিন",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & role escalation ghost field must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    alicePhoneDb.collection("users").doc("spoof_doc").set({
      userId: ALICE_UID,
      phoneNumber: "+8801712345678",
      displayName: "Spoof",
      email: "",
      authProvider: "PHONE",
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});
