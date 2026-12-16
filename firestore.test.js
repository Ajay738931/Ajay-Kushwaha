const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_ajay_uid";
const ADMIN_EMAIL = "ajaykushwaha8354@gmail.com";
const TEACHER_UID = "teacher_anita_uid";
const RECEPTION_UID = "reception_pooja_uid";
const PARENT_UID = "parent_suresh_uid";
const OTHER_PARENT_UID = "parent_other_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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

async function seedRoles() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(20000);
    await db.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: ADMIN_EMAIL,
      displayName: "Director Admin",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      linkedStudentIds: [],
      preferredLanguage: "EN",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      email: "anita@sunrise.edu",
      displayName: "Anita Verma",
      role: "TEACHER",
      status: "ACTIVE",
      linkedStudentIds: [],
      preferredLanguage: "EN",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(RECEPTION_UID).set({
      userId: RECEPTION_UID,
      email: "reception@sunrise.edu",
      displayName: "Pooja Tiwari",
      role: "RECEPTION_STAFF",
      status: "ACTIVE",
      linkedStudentIds: [],
      preferredLanguage: "EN",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(PARENT_UID).set({
      userId: PARENT_UID,
      email: "suresh@example.com",
      displayName: "Suresh Lodhi",
      role: "PARENT",
      status: "ACTIVE",
      linkedStudentIds: ["stu_1"],
      preferredLanguage: "EN",
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

test("Unauthenticated requests are denied across collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("students").get());
  await assertFails(unauthDb.collection("teachers").get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("settings").doc("school_profile").get());
});

test("Bootstrap admin verification rejects unverified email spoofing", async () => {
  const spoofedDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  const ts = pastDate();
  await assertFails(
    spoofedDb.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      email: ADMIN_EMAIL,
      displayName: "Spoofed Admin",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      linkedStudentIds: [],
      preferredLanguage: "EN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Verified bootstrap admin can self-register as SUPER_ADMIN; normal user forced to PARENT", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const ts = pastDate();
  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: ADMIN_EMAIL,
      displayName: "Ajay Kushwaha",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      linkedStudentIds: [],
      preferredLanguage: "EN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const parentDb = testEnv
    .authenticatedContext(PARENT_UID, {
      email: "suresh@example.com",
      email_verified: true,
    })
    .firestore();

  // Normal user attempting self-escalation to TEACHER must fail
  await assertFails(
    parentDb.collection("users").doc(PARENT_UID).set({
      userId: PARENT_UID,
      email: "suresh@example.com",
      displayName: "Suresh",
      role: "TEACHER",
      status: "ACTIVE",
      linkedStudentIds: [],
      preferredLanguage: "EN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Normal user registering as PARENT succeeds
  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_UID).set({
      userId: PARENT_UID,
      email: "suresh@example.com",
      displayName: "Suresh",
      role: "PARENT",
      status: "ACTIVE",
      linkedStudentIds: [],
      preferredLanguage: "EN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Student CRUD & Parent child-scoped isolation", async () => {
  await seedRoles();
  const ts = pastDate();

  const receptionDb = testEnv.authenticatedContext(RECEPTION_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();

  // Reception admits student (matches Kotlin saveStudent map without "id")
  await assertSucceeds(
    receptionDb.collection("students").doc("stu_1").set({
      admissionNumber: "SEA-2026-001",
      name: "Aarav Lodhi",
      fatherName: "Suresh Lodhi",
      motherName: "Kavita Lodhi",
      dob: "2015-08-14",
      gender: "MALE",
      className: "Class 5",
      section: "A",
      rollNumber: "12",
      parentMobile: "9893123456",
      address: "Ward 7, Pichhore",
      admissionDate: "2026-04-01",
      status: "ACTIVE",
      parentUids: [PARENT_UID],
      createdByUid: RECEPTION_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Shadow field or "id" field is rejected
  await assertFails(
    adminDb.collection("students").doc("stu_2").set({
      id: "stu_2",
      admissionNumber: "SEA-2026-002",
      name: "Test",
      fatherName: "Father",
      motherName: "Mother",
      dob: "2016-01-01",
      gender: "MALE",
      className: "Class 1",
      section: "A",
      rollNumber: "1",
      parentMobile: "9876543210",
      address: "Pichhore",
      admissionDate: "2026-04-01",
      status: "ACTIVE",
      parentUids: [],
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Teacher can read students, cannot delete
  await assertSucceeds(teacherDb.collection("students").get());
  await assertFails(teacherDb.collection("students").doc("stu_1").delete());

  // Parent unfiltered list fails; filtered list on parentUids succeeds
  await assertFails(parentDb.collection("students").get());
  await assertSucceeds(
    parentDb.collection("students").where("parentUids", "array-contains", PARENT_UID).get()
  );
  await assertSucceeds(parentDb.collection("students").doc("stu_1").get());

  // Other parent cannot read stu_1
  await assertFails(otherParentDb.collection("students").doc("stu_1").get());

  // Reception cannot delete student; Super Admin can
  await assertFails(receptionDb.collection("students").doc("stu_1").delete());
  await assertSucceeds(adminDb.collection("students").doc("stu_1").delete());
});

test("Teacher PII isolation and linked teacher self-update", async () => {
  await seedRoles();
  const ts = pastDate();

  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();

  await assertSucceeds(
    adminDb.collection("teachers").doc("tch_1").set({
      employeeId: "EMP-101",
      name: "Anita Verma",
      phone: "9826100202",
      email: "anita@sunrise.edu",
      qualification: "M.Sc. B.Ed.",
      assignedClasses: ["Class 5", "Class 6"],
      assignedSubjects: ["Mathematics"],
      attendanceStatus: "PRESENT",
      status: "ACTIVE",
      joiningDate: "2020-07-01",
      linkedUserUid: TEACHER_UID,
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Parent denied access to teacher PII
  await assertFails(parentDb.collection("teachers").get());
  await assertFails(parentDb.collection("teachers").doc("tch_1").get());

  // Linked teacher can update own phone & attendanceStatus only
  await assertSucceeds(
    teacherDb.collection("teachers").doc("tch_1").update({
      phone: "9826100999",
      attendanceStatus: "ON_LEAVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Linked teacher cannot change employeeId or status
  await assertFails(
    teacherDb.collection("teachers").doc("tch_1").update({
      employeeId: "EMP-999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
