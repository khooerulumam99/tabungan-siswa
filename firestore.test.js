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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("students").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("classes")
      .doc("cls_1")
      .set({
        userId: ALICE_UID,
        name: "Kelas 6A",
        homeroomTeacher: "Bu Sari",
        description: "",
        createdAt: pastDate(),
        updatedAt: pastDate(),
      })
  );
});

test("UserProfile: owner CRUD succeeds, optional email omitted, cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ibu Ani",
      schoolName: "SDN Merdeka 01",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      schoolName: "SDN Merdeka 02",
      email: "ani@sekolah.sch.id",
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ schoolName: "Hacked" })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("SchoolClass: create, list, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  const aliceClasses = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("classes");

  await assertSucceeds(
    aliceClasses.doc("cls_6a").set({
      userId: ALICE_UID,
      name: "Kelas 6A",
      homeroomTeacher: "Pak Budi",
      description: "Tahun Ajaran 2026/2027",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceClasses.get());

  await assertSucceeds(
    aliceClasses.doc("cls_6a").update({
      homeroomTeacher: "Ibu Dewi",
      updatedAt: pastDate(1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceClasses.doc("cls_future").set({
      userId: ALICE_UID,
      name: "Kelas 6B",
      homeroomTeacher: "",
      description: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );

  // Reject @DocumentId `id` inside payload
  await assertFails(
    aliceClasses.doc("cls_with_id").set({
      id: "cls_with_id",
      userId: ALICE_UID,
      name: "Kelas 6C",
      homeroomTeacher: "",
      description: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("classes").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("classes")
      .doc("cls_6a")
      .delete()
  );
});

test("Student: create, update balance, list, and reject invalid fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  const aliceStudents = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("students");

  await assertSucceeds(
    aliceStudents.doc("stu_01").set({
      userId: ALICE_UID,
      nis: "2026001",
      fullName: "Ahmad Fauzan",
      classId: "cls_6a",
      className: "Kelas 6A",
      guardianName: "Bapak Hendra",
      guardianPhone: "081234567890",
      balance: 50000,
      totalDeposited: 50000,
      totalWithdrawn: 0,
      targetAmount: 500000,
      status: "AKTIF",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceStudents.get());

  await assertSucceeds(
    aliceStudents.doc("stu_01").update({
      balance: 75000,
      totalDeposited: 75000,
      updatedAt: pastDate(1000),
    })
  );

  // Negative balance fails
  await assertFails(
    aliceStudents.doc("stu_01").update({
      balance: -1000,
      updatedAt: pastDate(500),
    })
  );

  // Invalid status fails
  await assertFails(
    aliceStudents.doc("stu_01").update({
      status: "LULUS",
      updatedAt: pastDate(500),
    })
  );

  // Ghost field fails
  await assertFails(
    aliceStudents.doc("stu_02").set({
      id: "stu_02",
      userId: ALICE_UID,
      nis: "2026002",
      fullName: "Siti Aminah",
      classId: "",
      className: "Kelas 6A",
      guardianName: "",
      guardianPhone: "",
      balance: 0,
      totalDeposited: 0,
      totalWithdrawn: 0,
      targetAmount: 0,
      status: "AKTIF",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("students").get()
  );
});

test("SavingsTransaction: requires existing student, enforces immutable amount, prevents cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  const aliceRoot = aliceDb.collection("users").doc(ALICE_UID);

  // Create student first
  await assertSucceeds(
    aliceRoot.collection("students").doc("stu_01").set({
      userId: ALICE_UID,
      nis: "2026001",
      fullName: "Ahmad Fauzan",
      classId: "",
      className: "Kelas 6A",
      guardianName: "",
      guardianPhone: "",
      balance: 0,
      totalDeposited: 0,
      totalWithdrawn: 0,
      targetAmount: 200000,
      status: "AKTIF",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Transaction for non-existent student fails
  await assertFails(
    aliceRoot.collection("transactions").doc("tx_orphan").set({
      userId: ALICE_UID,
      studentId: "missing_stu",
      studentName: "Anon",
      studentNis: "000",
      className: "Kelas 6A",
      type: "SETOR",
      amount: 10000,
      balanceAfter: 10000,
      paymentMethod: "TUNAI",
      note: "Orphan",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid transaction succeeds
  await assertSucceeds(
    aliceRoot.collection("transactions").doc("tx_01").set({
      userId: ALICE_UID,
      studentId: "stu_01",
      studentName: "Ahmad Fauzan",
      studentNis: "2026001",
      className: "Kelas 6A",
      type: "SETOR",
      amount: 25000,
      balanceAfter: 25000,
      paymentMethod: "TUNAI",
      note: "Setoran mingguan",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Query by studentId succeeds
  await assertSucceeds(
    aliceRoot
      .collection("transactions")
      .where("studentId", "==", "stu_01")
      .get()
  );

  // Updating note/paymentMethod succeeds
  await assertSucceeds(
    aliceRoot.collection("transactions").doc("tx_01").update({
      note: "Setoran minggu ke-1",
      paymentMethod: "QRIS",
      updatedAt: pastDate(1000),
    })
  );

  // Tampering amount or balanceAfter on update fails
  await assertFails(
    aliceRoot.collection("transactions").doc("tx_01").update({
      amount: 999999,
      updatedAt: pastDate(500),
    })
  );

  // Zero amount fails
  await assertFails(
    aliceRoot.collection("transactions").doc("tx_zero").set({
      userId: ALICE_UID,
      studentId: "stu_01",
      studentName: "Ahmad Fauzan",
      studentNis: "2026001",
      className: "Kelas 6A",
      type: "SETOR",
      amount: 0,
      balanceAfter: 25000,
      paymentMethod: "TUNAI",
      note: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
});
