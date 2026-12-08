const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "atikhasan.44277@gmail.com";
const ADMIN_UID = "admin_atik_001";
const DRIVER_UID = "driver_fahad_002";
const CUSTOMER_UID = "customer_sara_003";
const OTHER_UID = "customer_omar_004";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, email, displayName, role = "CUSTOMER") {
  const now = new Date(Date.now() - 2000);
  return {
    uid,
    email,
    displayName,
    phone: "+966501234567",
    defaultCity: "DAMMAM",
    defaultAddress: "Al Shati District, King Abdullah Rd, Villa 12",
    role,
    active: true,
    vehicleInfo: role === "DRIVER" ? "Hiace Van • Dammam" : "",
    createdAt: now,
    updatedAt: now,
  };
}

function validOrderPayload(customerId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    orderCode: "TTS-948210",
    customerId,
    customerName: "Sara Al-Qahtani",
    customerEmail: "sara@example.com",
    customerPhone: "+966559876543",
    city: "DHAHRAN",
    sameDay: true,
    slaLabel: "Same-Day • 4–5 Hours",
    deliveryWindow: "EXPRESS_4_5H",
    address: "Dhahran Hills, Street 14, House 8",
    notes: "Birthday teddy & chocolate with card",
    paymentMethod: "COD",
    items: [
      {
        offeringId: "bday_teddy_choco",
        title: "Birthday Teddy & Chocolate Combo",
        categoryTitle: "Birthday Gifts",
        rateLabel: "4 Cities Same-Day",
        quantity: 1,
      },
    ],
    itemCount: 1,
    codAmountSar: 145.0,
    codCollected: false,
    status: "PENDING",
    assignedDriverId: "",
    assignedDriverName: "",
    assignedDriverPhone: "",
    driverNote: "",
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

test("Unauthenticated users cannot read or write users or orders", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").get());
  await assertFails(unauth.collection("orders").get());
  await assertFails(
    unauth.collection("users").doc(CUSTOMER_UID).set(validProfilePayload(CUSTOMER_UID, "c@example.com", "Sara"))
  );
  await assertFails(
    unauth.collection("orders").doc("order_1").set(validOrderPayload(CUSTOMER_UID))
  );
});

test("User profile registration, self-role escalation prevention, and email spoofing guard", async () => {
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID, {
    email: "sara@example.com",
    email_verified: true,
  }).firestore();

  // Valid customer profile create succeeds
  await assertSucceeds(
    customerDb.collection("users").doc(CUSTOMER_UID).set(
      validProfilePayload(CUSTOMER_UID, "sara@example.com", "Sara", "CUSTOMER")
    )
  );

  // Customer cannot self-assign DRIVER or ADMIN
  await assertFails(
    customerDb.collection("users").doc(CUSTOMER_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    customerDb.collection("users").doc(CUSTOMER_UID).update({
      role: "DRIVER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer cannot add ghost fields (Shadow Update Test)
  await assertFails(
    customerDb.collection("users").doc(CUSTOMER_UID).update({
      isVerifiedAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Spoofed unverified admin email cannot create ADMIN profile or list users
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofDb.collection("users").doc("spoof_uid").set(
      validProfilePayload("spoof_uid", ADMIN_EMAIL, "Fake Admin", "ADMIN")
    )
  );
  await assertFails(spoofDb.collection("users").get());

  // Bootstrapped verified admin can create ADMIN profile and list users
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set(
      validProfilePayload(ADMIN_UID, ADMIN_EMAIL, "Atik Hasan", "ADMIN")
    )
  );
  await assertSucceeds(adminDb.collection("users").get());
  // Regular customer cannot list all users (PII isolation)
  await assertFails(customerDb.collection("users").get());
});

test("Customer order create, query isolation, and pending-only cancel", async () => {
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID, {
    email: "sara@example.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: "omar@example.com",
    email_verified: true,
  }).firestore();

  // Customer creates valid PENDING order (NO @DocumentId id field)
  await assertSucceeds(
    customerDb.collection("orders").doc("ord_1001").set(validOrderPayload(CUSTOMER_UID))
  );

  // Reject order with @DocumentId `id` key, pre-assigned driver, or future timestamp
  await assertFails(
    customerDb.collection("orders").doc("ord_1002").set({
      id: "ord_1002",
      ...validOrderPayload(CUSTOMER_UID),
    })
  );
  await assertFails(
    customerDb.collection("orders").doc("ord_1003").set(
      validOrderPayload(CUSTOMER_UID, { assignedDriverId: DRIVER_UID, status: "ASSIGNED" })
    )
  );
  await assertFails(
    customerDb.collection("orders").doc("ord_1004").set(
      validOrderPayload(CUSTOMER_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Scoped query succeeds; unfiltered query fails
  await assertSucceeds(
    customerDb.collection("orders").where("customerId", "==", CUSTOMER_UID).get()
  );
  await assertFails(customerDb.collection("orders").get());
  await assertFails(otherDb.collection("orders").doc("ord_1001").get());

  // Customer can cancel own PENDING order
  await assertSucceeds(
    customerDb.collection("orders").doc("ord_1001").update({
      status: "CANCELLED",
      notes: "Changed schedule",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot re-cancel or modify once CANCELLED
  await assertFails(
    customerDb.collection("orders").doc("ord_1001").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin driver assignment & Delivery Man status progression with terminal lock", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ADMIN_UID).set(
      validProfilePayload(ADMIN_UID, ADMIN_EMAIL, "Atik Hasan", "ADMIN")
    );
    await db.collection("users").doc(DRIVER_UID).set(
      validProfilePayload(DRIVER_UID, "fahad.driver@example.com", "Fahad Driver", "CUSTOMER")
    );
    await db.collection("orders").doc("ord_2001").set(validOrderPayload(CUSTOMER_UID));
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID, {
    email: "fahad.driver@example.com",
    email_verified: true,
  }).firestore();
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID, {
    email: "sara@example.com",
    email_verified: true,
  }).firestore();

  // Admin promotes user to DRIVER
  await assertSucceeds(
    adminDb.collection("users").doc(DRIVER_UID).update({
      role: "DRIVER",
      vehicleInfo: "White Van • Khobar & Dhahran",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin lists all orders and assigns driver
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_2001").update({
      status: "ASSIGNED",
      assignedDriverId: DRIVER_UID,
      assignedDriverName: "Fahad Driver",
      assignedDriverPhone: "+966501234567",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer can no longer cancel once ASSIGNED
  await assertFails(
    customerDb.collection("orders").doc("ord_2001").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Driver queries assigned orders cleanly
  await assertSucceeds(
    driverDb.collection("orders").where("assignedDriverId", "==", DRIVER_UID).get()
  );

  // Driver cannot jump straight from ASSIGNED -> DELIVERED (state shortcut guard)
  await assertFails(
    driverDb.collection("orders").doc("ord_2001").update({
      status: "DELIVERED",
      deliveredAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Driver progresses ASSIGNED -> PICKED_UP -> OUT_FOR_DELIVERY -> DELIVERED with COD collected
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_2001").update({
      status: "PICKED_UP",
      driverNote: "Picked up from warehouse",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_2001").update({
      status: "OUT_FOR_DELIVERY",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_2001").update({
      status: "DELIVERED",
      codCollected: true,
      driverNote: "Handed to customer at gate",
      deliveredAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state lock: Driver cannot modify order after DELIVERED
  await assertFails(
    driverDb.collection("orders").doc("ord_2001").update({
      codCollected: false,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Promoted ADMIN can list/dispatch and suspended DRIVER is blocked", async () => {
  const PROMOTED_ADMIN_UID = "admin_promoted_005";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(PROMOTED_ADMIN_UID).set(
      validProfilePayload(PROMOTED_ADMIN_UID, "manager@ttsksa.com", "KSA Manager", "ADMIN")
    );
    await db.collection("users").doc(DRIVER_UID).set({
      ...validProfilePayload(DRIVER_UID, "fahad.driver@example.com", "Fahad Driver", "DRIVER"),
      active: false,
    });
    await db.collection("orders").doc("ord_3001").set(
      validOrderPayload(CUSTOMER_UID, {
        status: "ASSIGNED",
        assignedDriverId: DRIVER_UID,
        assignedDriverName: "Fahad Driver",
      })
    );
  });

  const promotedAdminDb = testEnv.authenticatedContext(PROMOTED_ADMIN_UID, {
    email: "manager@ttsksa.com",
    email_verified: true,
  }).firestore();
  const suspendedDriverDb = testEnv.authenticatedContext(DRIVER_UID, {
    email: "fahad.driver@example.com",
    email_verified: true,
  }).firestore();

  // Promoted ADMIN can list users and orders
  await assertSucceeds(promotedAdminDb.collection("users").get());
  await assertSucceeds(promotedAdminDb.collection("orders").get());

  // Suspended driver cannot update order status
  await assertFails(
    suspendedDriverDb.collection("orders").doc("ord_3001").update({
      status: "PICKED_UP",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Saudi KSA driver compliance (Iqama, license, photo, expiry) isolation and Admin verification", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ADMIN_UID).set(
      validProfilePayload(ADMIN_UID, ADMIN_EMAIL, "Atik Hasan", "ADMIN")
    );
    await db.collection("users").doc(DRIVER_UID).set(
      validProfilePayload(DRIVER_UID, "fahad.driver@example.com", "Fahad Driver", "DRIVER")
    );
    await db.collection("users").doc(CUSTOMER_UID).set(
      validProfilePayload(CUSTOMER_UID, "sara@example.com", "Sara Customer", "CUSTOMER")
    );
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID, {
    email: "fahad.driver@example.com",
    email_verified: true,
  }).firestore();
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID, {
    email: "sara@example.com",
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 2000);
  const samplePhoto = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQ==";
  const validCompliance = {
    driverId: DRIVER_UID,
    iqamaNumber: "2456789012",
    iqamaExpiryIso: "2028-06-15",
    licenseNumber: "2456789012",
    licenseType: "PUBLIC_TRANSPORT",
    licenseExpiryIso: "2029-01-20",
    iqamaPhotoBase64: samplePhoto,
    verificationStatus: "PENDING_REVIEW",
    adminNote: "",
    verifiedByUid: "",
    createdAt: now,
    updatedAt: now,
  };

  // Invalid Iqama prefix (must start with 1 or 2 and be 10 digits under KSA law) is rejected
  await assertFails(
    driverDb.collection("driver_compliance").doc(DRIVER_UID).set({
      ...validCompliance,
      iqamaNumber: "9456789012",
    })
  );

  // Driver cannot self-approve
  await assertFails(
    driverDb.collection("driver_compliance").doc(DRIVER_UID).set({
      ...validCompliance,
      verificationStatus: "APPROVED",
    })
  );

  // Customer cannot create or read driver compliance records
  await assertFails(
    customerDb.collection("driver_compliance").doc(CUSTOMER_UID).set({
      ...validCompliance,
      driverId: CUSTOMER_UID,
    })
  );

  // Driver creates valid PENDING_REVIEW KSA compliance dossier
  await assertSucceeds(
    driverDb.collection("driver_compliance").doc(DRIVER_UID).set(validCompliance)
  );

  // Customer cannot read or list driver Iqama/license info (strict PII protection)
  await assertFails(customerDb.collection("driver_compliance").doc(DRIVER_UID).get());
  await assertFails(customerDb.collection("driver_compliance").get());

  // Driver reads own record; Admin lists & approves
  await assertSucceeds(driverDb.collection("driver_compliance").doc(DRIVER_UID).get());
  await assertSucceeds(adminDb.collection("driver_compliance").get());
  await assertSucceeds(
    adminDb.collection("driver_compliance").doc(DRIVER_UID).update({
      verificationStatus: "APPROVED",
      adminNote: "Iqama & Saudi Traffic License verified",
      verifiedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // If driver modifies their expiry date, self-approval is blocked; must reset to PENDING_REVIEW
  await assertFails(
    driverDb.collection("driver_compliance").doc(DRIVER_UID).update({
      iqamaExpiryIso: "2030-01-01",
      verificationStatus: "APPROVED",
      verifiedByUid: "",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    driverDb.collection("driver_compliance").doc(DRIVER_UID).update({
      iqamaExpiryIso: "2030-01-01",
      verificationStatus: "PENDING_REVIEW",
      verifiedByUid: "",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});


