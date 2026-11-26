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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("members").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("members").doc("MEM-1").set({
      userId: ALICE_UID,
      name: "Test",
      phone: "01710000000",
      joinDate: "2026-11-26",
      address: "Dhaka",
      admissionFee: 100,
      status: "সক্রিয়",
      createdByName: "Admin",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("UserProfile: owner can create, read, and update role; list and cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "মোঃ কামরুল হাসান",
      email: "kamrul@example.com",
      societyName: "পিবিএস সমবায় সমিতি",
      activeRole: "Admin",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeRole: "Collector",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      societyName: "পিবিএস সমবায় সমিতি (শাখা ১)",
      societyAddress: "উত্তর বাজার, কুমিল্লা",
      societyPhone: "01710000000",
      defaultLoanProfitPercent: 12.5,
      activeOperatorId: "USR-101",
      activeOperatorName: "কামরুল (মাঠকর্মী)",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Reject listing /users, cross-user read, invalid role, invalid profit %, or future timestamp
  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeRole: "SuperAdmin",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultLoanProfitPercent: 150,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("StaffUsers: owner can create, list, update, delete; @DocumentId & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("staffUsers").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("staffUsers").doc("USR-101").set({
      userId: ALICE_UID,
      fullName: "মোঃ করিম উদ্দিন",
      identifier: "karim@somiti.com",
      phone: "01712345678",
      designation: "মাঠকর্মী",
      role: "Collector",
      status: "সক্রিয়",
      notes: "উত্তরপাড়া কালেকশন",
      createdByName: "Admin",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("staffUsers").doc("USR-101").update({
      role: "Admin",
      status: "নিষ্ক্রিয়",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id', invalid role, immutable createdAt change, cross-user access
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("staffUsers").doc("USR-102").set({
      id: "USR-102",
      userId: ALICE_UID,
      fullName: "Bad User",
      identifier: "bad@somiti.com",
      phone: "",
      designation: "",
      role: "Collector",
      status: "সক্রিয়",
      notes: "",
      createdByName: "Admin",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("staffUsers").doc("USR-101").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("staffUsers").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("staffUsers").doc("USR-101").delete());

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("staffUsers").doc("USR-101").delete());
});

test("Members: create, list, partial update succeed; @DocumentId 'id' field & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Empty subcollection list works without existing() undefined property errors
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("members").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("MEM-101").set({
      userId: ALICE_UID,
      name: "মোঃ শফিকুল ইসলাম",
      phone: "01711223344",
      joinDate: "2026-11-26",
      address: "উত্তরপাড়া, কুমিল্লা",
      admissionFee: 200,
      status: "সক্রিয়",
      createdByName: "Alice",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("MEM-101").update({
      admissionFee: 300,
      status: "নিষ্ক্রিয়",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id' inside payload, ghost fields, immutable createdAt change, cross-user
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("MEM-102").set({
      id: "MEM-102",
      userId: ALICE_UID,
      name: "Bad",
      phone: "017",
      joinDate: "2026-11-26",
      address: "Dhaka",
      admissionFee: 0,
      status: "সক্রিয়",
      createdByName: "Alice",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("MEM-101").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("members").get());
});

test("Depositors & Atomic Batch Initial Deposit Transaction + Expense Category Rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  const batch = aliceDb.batch();
  const depRef = aliceDb.collection("users").doc(ALICE_UID).collection("depositors").doc("DEP-201");
  const txnRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("TXN-301");

  batch.set(depRef, {
    userId: ALICE_UID,
    name: "মোছাঃ নাসরিন আক্তার",
    managementRole: "সভাপতি",
    phone: "01811223344",
    startDate: "2026-11-26",
    address: "দক্ষিণপাড়া",
    initialDeposit: 5000,
    status: "সক্রিয়",
    createdByName: "Alice",
    createdAt: past,
    updatedAt: past,
  });

  batch.set(txnRef, {
    userId: ALICE_UID,
    personId: "DEP-201",
    personName: "মোছাঃ নাসরিন আক্তার",
    personKind: "Depositor",
    type: "জমা",
    expenseCategory: "",
    date: "2026-11-26",
    amount: 5000,
    note: "শুরুর আমানত (সভাপতি)",
    initialDepositEntry: true,
    createdByName: "Alice",
    createdAt: past,
    updatedAt: past,
  });

  await assertSucceeds(batch.commit());

  // Expense transaction MUST include non-empty expenseCategory
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("TXN-302").set({
      userId: ALICE_UID,
      personId: "DEP-201",
      personName: "মোছাঃ নাসরিন আক্তার",
      personKind: "Depositor",
      type: "খরচ",
      expenseCategory: "",
      date: "2026-11-26",
      amount: 500,
      note: "অবৈধ খরচ",
      initialDepositEntry: false,
      createdByName: "Alice",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("TXN-302").set({
      userId: ALICE_UID,
      personId: "DEP-201",
      personName: "মোছাঃ নাসরিন আক্তার",
      personKind: "Depositor",
      type: "খরচ",
      expenseCategory: "অফিস ভাড়া ও ইউটিলিটি",
      date: "2026-11-26",
      amount: 500,
      note: "অফিস ভাড়া",
      initialDepositEntry: false,
      createdByName: "Alice",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Loans & Installments: loans require existing Member, installments require existing Loan", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Loan to non-existent member fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("LN-401").set({
      userId: ALICE_UID,
      personId: "MEM-MISSING",
      personName: "Unknown",
      issueDate: "2026-11-26",
      principal: 10000,
      totalPayable: 11000,
      status: "Ongoing",
      createdByName: "Alice",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Create valid member first
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("MEM-401").set({
      userId: ALICE_UID,
      name: "রফিকুল ইসলাম",
      phone: "01911223344",
      joinDate: "2026-11-26",
      address: "বাজার রোড",
      admissionFee: 100,
      status: "সক্রিয়",
      createdByName: "Alice",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Issue valid loan
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("LN-401").set({
      userId: ALICE_UID,
      personId: "MEM-401",
      personName: "রফিকুল ইসলাম",
      issueDate: "2026-11-26",
      principal: 10000,
      totalPayable: 11000,
      status: "Ongoing",
      createdByName: "Alice",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Collect installment & update loan status in batch
  const batch = aliceDb.batch();
  batch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("installments").doc("INS-501"),
    {
      userId: ALICE_UID,
      loanId: "LN-401",
      personId: "MEM-401",
      personName: "রফিকুল ইসলাম",
      date: "2026-11-26",
      amount: 11000,
      createdByName: "Alice",
      createdAt: past,
      updatedAt: past,
    }
  );
  batch.update(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("LN-401"),
    {
      status: "Paid",
      updatedAt: new Date(Date.now() - 1000),
    }
  );
  await assertSucceeds(batch.commit());
});
