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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

function buildUserProfilePayload(uid, ts = pastDate()) {
  return {
    uid,
    email: "owner@example.com",
    displayName: "فروشگاه نمونه",
    photoUrl: "https://example.com/avatar.png",
    role: "owner",
    activeStoreId: "store_default",
    currencyCode: "TOMAN",
    installmentRatePercent: 17.0,
    installmentEnabled: true,
    lowStockThreshold: 5,
    posGridColumns: 2,
    roundingEnabled: false,
    roundingMultiple: 1000,
    storesJson: "[]",
    paymentGatewaysJson: "[]",
    customCategories: ["موبایل", "لوازم جانبی"],
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildWarehousePayload(uid, localId = 1, ts = pastDate()) {
  return {
    userId: uid,
    localId,
    name: "گوشی موبایل",
    productCode: "SKU-101",
    category: "موبایل",
    supplierName: "پخش سپهر",
    purchaseDate: "1405-09-15",
    purchasePrice: 10000000.0,
    freightPercent: 2.0,
    unitFreightCost: 200000.0,
    unitTotalCost: 10200000.0,
    unitMarginAmount: 1800000.0,
    cashPrice: 12000000.0,
    installmentPrice: 14040000.0,
    manualInstallmentPrice: false,
    installmentRatePercent: 17.0,
    marginModeName: "FIXED_AMOUNT",
    marginInputText: "1800000",
    stockQuantity: 10,
    note: "",
    currencyCode: "TOMAN",
    purchasePaymentTypeCode: "CASH",
    creditDurationDays: 0,
    dueDate: "",
    creditAmount: 0.0,
    supplierSettled: false,
    createdAtMillis: 1733500000000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildCustomerPayload(uid, localId = 1, ts = pastDate()) {
  return {
    userId: uid,
    localId,
    name: "علی رضایی",
    phone: "09120000000",
    address: "تهران",
    note: "",
    manualDebtPaid: 0.0,
    vip: true,
    createdAtMillis: 1733500000000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildSupplierPayload(uid, localId = 1, ts = pastDate()) {
  return {
    userId: uid,
    localId,
    name: "پخش سپهر",
    phone: "02188000000",
    address: "تهران، بازار",
    note: "",
    manualDebtPaid: 0.0,
    createdAtMillis: 1733500000000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildPurchaseInvoicePayload(uid, localId = 1, ts = pastDate()) {
  return {
    userId: uid,
    localId,
    invoiceNumber: "PR-000001",
    supplierId: 1,
    supplierName: "پخش سپهر",
    purchaseDate: "1405-09-15",
    purchaseTime: "10:30",
    currencyCode: "TOMAN",
    paymentTypeCode: "CREDIT",
    creditDurationDays: 30,
    dueDate: "1405-10-15",
    settled: false,
    note: "",
    itemsJson: "[]",
    createdAtMillis: 1733500000000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildSalePayload(uid, localId = 1, ts = pastDate()) {
  return {
    userId: uid,
    localId,
    invoiceId: "SL-000001",
    warehouseItemId: 1,
    customerId: 1,
    customerName: "علی رضایی",
    productName: "گوشی موبایل",
    saleDate: "1405-09-16",
    saleTime: "14:20",
    quantity: 1,
    saleTypeCode: "CASH",
    currencyCode: "TOMAN",
    unitPurchasePrice: 10000000.0,
    freightPercent: 2.0,
    unitFreightCost: 200000.0,
    unitTotalCost: 10200000.0,
    unitMarginAmount: 1800000.0,
    unitCashPrice: 12000000.0,
    unitInstallmentPrice: 14040000.0,
    installmentRatePercent: 17.0,
    installmentMonths: 4,
    downPayment: 0.0,
    marginModeName: "FIXED_AMOUNT",
    marginInputText: "1800000",
    discountModeName: "FIXED_AMOUNT",
    discountInputValue: 0.0,
    discountAmount: 0.0,
    paymentMethodCode: "CASH",
    cashPaidAmount: 12000000.0,
    nonCashPaidAmount: 0.0,
    debtAmount: 0.0,
    paymentGatewayId: "gw_cash",
    paymentGatewayName: "نقدی",
    gatewayFeePercent: 0.0,
    gatewayFeeAmount: 0.0,
    customerNote: "",
    createdAtMillis: 1733500000000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildFundingPayload(uid, localId = 1, ts = pastDate()) {
  return {
    userId: uid,
    localId,
    title: "وام بانکی",
    sourceTypeCode: "LEGAL_ENTITY",
    principalAmount: 50000000.0,
    installmentMonths: 12,
    interestRatePercent: 18.0,
    paidInstallments: 2,
    receivedDate: "1405-08-01",
    currencyCode: "TOMAN",
    note: "",
    createdAtMillis: 1733500000000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildExpensePayload(uid, localId = 1, ts = pastDate()) {
  return {
    userId: uid,
    localId,
    title: "اجاره مغازه",
    category: "اجاره",
    amount: 15000000.0,
    expenseDate: "1405-09-01",
    paymentGatewayName: "",
    currencyCode: "TOMAN",
    note: "",
    createdAtMillis: 1733500000000,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(buildUserProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("warehouseItems").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customers")
      .doc("1")
      .set(buildCustomerPayload(ALICE_UID))
  );
});

test("User profile lifecycle, partial update, role escalation prevention, and list denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  // Create valid profile
  await assertSucceeds(profileRef.set(buildUserProfilePayload(ALICE_UID)));

  // Get own profile succeeds
  await assertSucceeds(profileRef.get());

  // Listing top-level users collection is denied
  await assertFails(aliceDb.collection("users").get());

  // Partial update preserving createdAt, uid, role succeeds
  await assertSucceeds(
    profileRef.update({
      displayName: "فروشگاه جدید",
      lowStockThreshold: 8,
      updatedAt: pastDate(1000),
    })
  );

  // Role escalation fails
  await assertFails(
    profileRef.update({
      role: "admin",
      updatedAt: pastDate(500),
    })
  );

  // Modifying createdAt fails
  await assertFails(
    profileRef.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Delete profile is denied
  await assertFails(profileRef.delete());

  // Future timestamp rejected on fresh user
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(buildUserProfilePayload(BOB_UID, futureDate()))
  );
});

test("Owner can CRUD all 7 store subcollections with Kotlin-mirrored payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRoot = aliceDb.collection("users").doc(ALICE_UID);

  // 1. WarehouseItem
  const itemRef = userRoot.collection("warehouseItems").doc("1");
  await assertSucceeds(itemRef.set(buildWarehousePayload(ALICE_UID)));
  await assertSucceeds(userRoot.collection("warehouseItems").get());
  await assertSucceeds(
    itemRef.update({
      stockQuantity: 9,
      supplierSettled: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(itemRef.delete());

  // 2. Customer
  const custRef = userRoot.collection("customers").doc("1");
  await assertSucceeds(custRef.set(buildCustomerPayload(ALICE_UID)));
  await assertSucceeds(userRoot.collection("customers").get());
  await assertSucceeds(
    custRef.update({
      vip: false,
      manualDebtPaid: 500000.0,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(custRef.delete());

  // 3. Supplier
  const supRef = userRoot.collection("suppliers").doc("1");
  await assertSucceeds(supRef.set(buildSupplierPayload(ALICE_UID)));
  await assertSucceeds(userRoot.collection("suppliers").get());
  await assertSucceeds(
    supRef.update({
      manualDebtPaid: 250000.0,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(supRef.delete());

  // 4. PurchaseInvoice (with and without optional supplierId)
  const invRef = userRoot.collection("purchaseInvoices").doc("1");
  await assertSucceeds(invRef.set(buildPurchaseInvoicePayload(ALICE_UID)));
  const invNoSup = buildPurchaseInvoicePayload(ALICE_UID, 2);
  delete invNoSup.supplierId;
  await assertSucceeds(userRoot.collection("purchaseInvoices").doc("2").set(invNoSup));
  await assertSucceeds(userRoot.collection("purchaseInvoices").get());
  await assertSucceeds(invRef.update({ settled: true, updatedAt: pastDate(1000) }));
  await assertSucceeds(invRef.delete());

  // 5. SaleRecord (with and without optional nullable IDs)
  const saleRef = userRoot.collection("sales").doc("1");
  await assertSucceeds(saleRef.set(buildSalePayload(ALICE_UID)));
  const walkInSale = buildSalePayload(ALICE_UID, 2);
  delete walkInSale.customerId;
  delete walkInSale.warehouseItemId;
  await assertSucceeds(userRoot.collection("sales").doc("2").set(walkInSale));
  await assertSucceeds(userRoot.collection("sales").get());
  await assertSucceeds(saleRef.update({ debtAmount: 0.0, updatedAt: pastDate(1000) }));
  await assertSucceeds(saleRef.delete());

  // 6. FundingRecord
  const fundRef = userRoot.collection("fundingRecords").doc("1");
  await assertSucceeds(fundRef.set(buildFundingPayload(ALICE_UID)));
  await assertSucceeds(userRoot.collection("fundingRecords").get());
  await assertSucceeds(fundRef.update({ paidInstallments: 3, updatedAt: pastDate(1000) }));
  await assertSucceeds(fundRef.delete());

  // 7. StoreExpense
  const expRef = userRoot.collection("storeExpenses").doc("1");
  await assertSucceeds(expRef.set(buildExpensePayload(ALICE_UID)));
  await assertSucceeds(userRoot.collection("storeExpenses").get());
  await assertSucceeds(expRef.update({ amount: 16000000.0, updatedAt: pastDate(1000) }));
  await assertSucceeds(expRef.delete());
});

test("Cross-user access is strictly denied across profile and subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(buildUserProfilePayload(BOB_UID));
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("warehouseItems")
      .doc("1")
      .set(buildWarehousePayload(BOB_UID));
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("sales")
      .doc("1")
      .set(buildSalePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobRoot = aliceDb.collection("users").doc(BOB_UID);

  await assertFails(bobRoot.get());
  await assertFails(bobRoot.update({ displayName: "Hacked", updatedAt: pastDate(1000) }));
  await assertFails(bobRoot.collection("warehouseItems").get());
  await assertFails(bobRoot.collection("warehouseItems").doc("1").get());
  await assertFails(
    bobRoot.collection("warehouseItems").doc("2").set(buildWarehousePayload(ALICE_UID, 2))
  );
  await assertFails(
    bobRoot.collection("sales").doc("1").update({ productName: "Tampered", updatedAt: pastDate(1000) })
  );
  await assertFails(bobRoot.collection("sales").doc("1").delete());
});

test("Rejects extra @DocumentId field, future timestamps, and immutable field mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const itemsCol = aliceDb.collection("users").doc(ALICE_UID).collection("warehouseItems");

  // Extra "id" field must fail
  const payloadWithId = { ...buildWarehousePayload(ALICE_UID, 2), id: "2" };
  await assertFails(itemsCol.doc("2").set(payloadWithId));

  // Tampered future timestamp must fail
  await assertFails(itemsCol.doc("3").set(buildWarehousePayload(ALICE_UID, 3, futureDate())));

  // Empty product name must fail
  const emptyName = { ...buildWarehousePayload(ALICE_UID, 4), name: "" };
  await assertFails(itemsCol.doc("4").set(emptyName));

  // Valid create, then immutable createdAt mutation fails
  await assertSucceeds(itemsCol.doc("1").set(buildWarehousePayload(ALICE_UID, 1)));
  await assertFails(
    itemsCol.doc("1").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    itemsCol.doc("1").update({
      userId: BOB_UID,
      updatedAt: pastDate(500),
    })
  );
});
