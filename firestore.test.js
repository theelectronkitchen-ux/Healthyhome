const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const PATIENT_UID = "patient_alice_01";
const OTHER_PATIENT_UID = "patient_bob_02";
const NURSE_UID = "nurse_priya_03";
const ADMIN_UID = "admin_founder_04";
const ADMIN_EMAIL = "siddhubidh1@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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
  await assertFails(unauthDb.collection("profiles").doc(PATIENT_UID).get());
  await assertFails(unauthDb.collection("bookings").where("userId", "==", PATIENT_UID).get());
  await assertFails(unauthDb.collection("company_settings").doc("main").get());
  await assertFails(
    unauthDb.collection("profiles").doc(PATIENT_UID).set({
      userId: PATIENT_UID,
      role: "PATIENT",
      displayName: "Unauth",
      email: "x@example.com",
      preferredLanguage: "en",
      registrationComplete: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Public admin self-registration and email spoofing are strictly blocked", async () => {
  const attackerDb = testEnv.authenticatedContext(PATIENT_UID, {
    email: ADMIN_EMAIL,
    email_verified: false, // Spoofed unverified admin email!
  }).firestore();

  // Cannot create profile with role ADMIN
  await assertFails(
    attackerDb.collection("profiles").doc(PATIENT_UID).set({
      userId: PATIENT_UID,
      role: "ADMIN",
      displayName: "Attacker",
      email: ADMIN_EMAIL,
      preferredLanguage: "en",
      registrationComplete: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Unverified admin email cannot write company settings or read audit logs
  await assertFails(
    attackerDb.collection("company_settings").doc("main").set({
      companyName: "Hijacked",
      tagline: "Hack",
      address: "Nowhere",
      phone: "+91 0000000000",
      email: "a@b.com",
      website: "https://example.com",
      upiId: "fake@upi",
      upiPayeeName: "Fake",
      updatedAt: pastDate(),
    })
  );
  await assertFails(attackerDb.collection("audit_logs").get());
});

test("Patient registration, isolation, and Kotlin-mirrored queries", async () => {
  const patientDb = testEnv.authenticatedContext(PATIENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_PATIENT_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    patientDb.collection("patient_profiles").doc("pt_001").set({
      userId: PATIENT_UID,
      patientCode: "HHH-PT-100001",
      fullName: "Ramesh Kumar",
      age: 68,
      gender: "MALE",
      mobile: "9876543210",
      alternateMobile: "9876543211",
      completeAddress: "House 12, Kanke Road, Ranchi",
      country: "India",
      state: "Jharkhand",
      district: "Ranchi",
      city: "Ranchi",
      pinCode: "834008",
      mapsLink: "https://maps.google.com/?q=23.40,85.32",
      serviceRequired: "Elderly Care",
      medicalCondition: "Post-stroke mobility support",
      preferredStartDate: "2026-12-01",
      shiftPreference: "12-Hour Day",
      preferredLanguage: "Hindi",
      additionalInstructions: "Gentle physiotherapy",
      govIdType: "Aadhaar Card",
      govIdMasked: "XXXX-XXXX-4321",
      govIdHash: "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4",
      consentAccepted: true,
      registrationStatus: "REGISTERED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Patient can query own profiles
  await assertSucceeds(
    patientDb.collection("patient_profiles").where("userId", "==", PATIENT_UID).get()
  );
  // Unfiltered query must fail for non-admin
  await assertFails(patientDb.collection("patient_profiles").get());
  // Cross-user read & update must fail
  await assertFails(otherDb.collection("patient_profiles").doc("pt_001").get());
  await assertFails(
    otherDb.collection("patient_profiles").doc("pt_001").update({
      fullName: "Tampered",
      updatedAt: pastDate(1000),
    })
  );
});

test("Nurse cannot self-verify or toggle availability before admin approval", async () => {
  const nurseDb = testEnv.authenticatedContext(NURSE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(5000);

  const baseNurse = {
    userId: NURSE_UID,
    nurseCode: "HHH-NR-200001",
    fullName: "Priya Kumari",
    fatherName: "Suresh Prasad",
    dateOfBirth: "1996-04-15",
    gender: "FEMALE",
    mobile: "9123456789",
    completeAddress: "Lalpur Chowk, Ranchi",
    profession: "GNM",
    councilRegNumber: "JH-RN-88412",
    yearsExperience: 5,
    languagesKnown: ["Hindi", "English", "Nagpuri", "Khortha"],
    preferredWorkingArea: "Kanke Road, Ranchi",
    expectedSalary: 18000,
    preferredShift: "12-Hour Day",
    country: "India",
    state: "Jharkhand",
    district: "Ranchi",
    city: "Ranchi",
    pinCode: "834001",
    govIdType: "Aadhaar Card",
    govIdMasked: "XXXX-XXXX-9988",
    govIdHash: "f1e2d3c4b5a6f1e2d3c4b5a6f1e2d3c4",
    consentAccepted: true,
    verificationStatus: "PENDING",
    availableForDuty: false,
    createdAt: now,
    updatedAt: now,
  };

  // Self-verifying on create fails
  await assertFails(
    nurseDb.collection("caregiver_profiles").doc(NURSE_UID).set({
      ...baseNurse,
      verificationStatus: "VERIFIED",
    })
  );

  // Valid PENDING create succeeds
  await assertSucceeds(
    nurseDb.collection("caregiver_profiles").doc(NURSE_UID).set(baseNurse)
  );

  // Nurse cannot self-verify or enable availability while PENDING
  await assertFails(
    nurseDb.collection("caregiver_profiles").doc(NURSE_UID).update({
      verificationStatus: "VERIFIED",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    nurseDb.collection("caregiver_profiles").doc(NURSE_UID).update({
      availableForDuty: true,
      updatedAt: pastDate(1000),
    })
  );

  // Verified Admin approves nurse
  await assertSucceeds(
    adminDb.collection("caregiver_profiles").doc(NURSE_UID).update({
      verificationStatus: "VERIFIED",
      adminRemarks: "Documents verified",
      updatedAt: pastDate(1000),
    })
  );

  // Now verified nurse can toggle availability
  await assertSucceeds(
    nurseDb.collection("caregiver_profiles").doc(NURSE_UID).update({
      availableForDuty: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Booking workflow enforces PENDING creation, admin approval, and Phase 1 UPI verification", async () => {
  const patientDb = testEnv.authenticatedContext(PATIENT_UID).firestore();
  const nurseDb = testEnv.authenticatedContext(NURSE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(8000);

  const validBooking = {
    bookingCode: "HHH-BK-300001",
    userId: PATIENT_UID,
    patientProfileId: "pt_001",
    patientName: "Ramesh Kumar",
    patientMobile: "9876543210",
    serviceName: "12-Hour Nursing Service",
    serviceAddress: "House 12, Kanke Road, Ranchi",
    startDate: "2026-12-02",
    preferredShift: "12-Hour Day",
    durationDays: 15,
    status: "PENDING",
    assignedNurseUid: "",
    serviceAmount: 15000,
    additionalCharges: 0,
    discount: 0,
    finalAmount: 15000,
    paymentMethod: "UPI",
    paymentStatus: "UNPAID",
    createdAt: now,
    updatedAt: now,
  };

  // Patient CANNOT create an already-CONFIRMED or PAID booking
  await assertFails(
    patientDb.collection("bookings").doc("bk_bad").set({
      ...validBooking,
      status: "CONFIRMED",
    })
  );
  await assertFails(
    patientDb.collection("bookings").doc("bk_bad2").set({
      ...validBooking,
      paymentStatus: "PAID",
    })
  );

  // Patient creates valid PENDING booking
  await assertSucceeds(patientDb.collection("bookings").doc("bk_001").set(validBooking));

  // Patient CANNOT mark UPI payment directly as PAID
  await assertFails(
    patientDb.collection("bookings").doc("bk_001").update({
      paymentMethod: "UPI",
      paymentStatus: "PAID",
      upiReference: "UTR99887766",
      updatedAt: pastDate(3000),
    })
  );

  // Patient submits UPI reference -> PENDING_VERIFICATION succeeds
  await assertSucceeds(
    patientDb.collection("bookings").doc("bk_001").update({
      paymentMethod: "UPI",
      paymentStatus: "PENDING_VERIFICATION",
      upiReference: "UTR99887766",
      updatedAt: pastDate(3000),
    })
  );

  // Admin approves, assigns nurse, confirms booking, and verifies UPI payment as PAID
  await assertSucceeds(
    adminDb.collection("bookings").doc("bk_001").update({
      status: "CONFIRMED",
      assignedNurseUid: NURSE_UID,
      assignedNurseName: "Priya Kumari",
      assignedNurseCode: "HHH-NR-200001",
      paymentStatus: "PAID",
      paymentNotes: "Verified in bank statement",
      updatedAt: pastDate(2000),
    })
  );

  // Assigned nurse can read & query assigned bookings and start IN_PROGRESS
  await assertSucceeds(
    nurseDb.collection("bookings").where("assignedNurseUid", "==", NURSE_UID).get()
  );
  await assertSucceeds(
    nurseDb.collection("bookings").doc("bk_001").update({
      status: "IN_PROGRESS",
      updatedAt: pastDate(1000),
    })
  );
});

test("Private document isolation and verification workflow", async () => {
  const nurseDb = testEnv.authenticatedContext(NURSE_UID).firestore();
  const patientDb = testEnv.authenticatedContext(PATIENT_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    nurseDb.collection("documents").doc("doc_001").set({
      userId: NURSE_UID,
      ownerRole: "NURSE",
      relatedProfileId: NURSE_UID,
      category: "AADHAAR_FRONT",
      fileName: "aadhaar_front.jpg",
      mimeType: "image/jpeg",
      fileSizeBytes: 245000,
      verificationStatus: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Patient cannot read Nurse's private document
  await assertFails(patientDb.collection("documents").doc("doc_001").get());

  // Nurse cannot self-verify document
  await assertFails(
    nurseDb.collection("documents").doc("doc_001").update({
      verificationStatus: "VERIFIED",
      updatedAt: pastDate(2000),
    })
  );

  // Admin rejects document with remarks
  await assertSucceeds(
    adminDb.collection("documents").doc("doc_001").update({
      verificationStatus: "REJECTED",
      rejectionRemarks: "Image blurry, please re-upload",
      updatedAt: pastDate(2000),
    })
  );

  // Nurse re-uploads rejected document -> resets to PENDING
  await assertSucceeds(
    nurseDb.collection("documents").doc("doc_001").update({
      fileName: "aadhaar_front_clear.jpg",
      fileSizeBytes: 310000,
      verificationStatus: "PENDING",
      rejectionRemarks: "",
      updatedAt: pastDate(1000),
    })
  );
});

test("Second admin email healthyhomehealthcare24@gmail.com has full verified admin access", async () => {
  const secondAdminDb = testEnv.authenticatedContext("admin_company_05", {
    email: "healthyhomehealthcare24@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofedSecondAdminDb = testEnv.authenticatedContext("spoof_06", {
    email: "healthyhomehealthcare24@gmail.com",
    email_verified: false,
  }).firestore();

  await assertSucceeds(
    secondAdminDb.collection("company_settings").doc("main").set({
      companyName: "Healthy Home Healthcare",
      tagline: "Your Health Comes First!",
      address: "Raj Complex, Kanke Road, Ranchi, Jharkhand, India",
      phone: "+91 8210540780",
      email: "healthyhomehealthcare24@gmail.com",
      website: "https://healthyhomehealthc.wixsite.com/website",
      upiId: "healthyhomehealthcare@upi",
      upiPayeeName: "Healthy Home Healthcare",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(secondAdminDb.collection("audit_logs").get());
  await assertFails(spoofedSecondAdminDb.collection("audit_logs").get());
});

test("Third admin email healthyhomehelathcare24@gmail.com has full verified admin access", async () => {
  const thirdAdminDb = testEnv.authenticatedContext("admin_company_07", {
    email: "healthyhomehelathcare24@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofedThirdAdminDb = testEnv.authenticatedContext("spoof_08", {
    email: "healthyhomehelathcare24@gmail.com",
    email_verified: false,
  }).firestore();

  await assertSucceeds(thirdAdminDb.collection("audit_logs").get());
  await assertSucceeds(thirdAdminDb.collection("patient_profiles").get());
  await assertSucceeds(thirdAdminDb.collection("caregiver_profiles").get());
  await assertFails(spoofedThirdAdminDb.collection("audit_logs").get());
});

test("Wallpaper management allows only verified Admin CRUD and blocks non-admins", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const patientDb = testEnv.authenticatedContext("patient_wp_01", {
    email: "patient@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_wp_01", {
    email: "healthyhomehealthcare24@gmail.com",
    email_verified: true,
  }).firestore();

  const created = pastDate(5000);
  const validWallpaper = {
    title: "Home Nursing Care Banner",
    imageUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/wallpapers%2Fwp1.jpg?alt=media",
    storagePath: "wallpapers/wp_1.jpg",
    fileName: "wp_1.jpg",
    fileSizeBytes: 245000,
    sortOrder: 0,
    active: true,
    uploadedByUid: "admin_wp_01",
    createdAt: created,
    updatedAt: pastDate(4000),
  };

  // Unauthenticated and non-admin cannot create wallpapers
  await assertFails(unauthDb.collection("wallpapers").doc("wp_001").set(validWallpaper));
  await assertFails(
    patientDb.collection("wallpapers").doc("wp_001").set({
      ...validWallpaper,
      uploadedByUid: "patient_wp_01",
    })
  );

  // Admin cannot save non-HTTPS imageUrl
  await assertFails(
    adminDb.collection("wallpapers").doc("wp_bad").set({
      ...validWallpaper,
      imageUrl: "http://insecure.example.com/a.jpg",
    })
  );

  // Admin creates wallpaper
  await assertSucceeds(adminDb.collection("wallpapers").doc("wp_001").set(validWallpaper));

  // Admin can list all wallpapers (active + inactive)
  await assertSucceeds(adminDb.collection("wallpapers").get());

  // Signed-in patient can query active wallpapers, but cannot list unfiltered or mutate
  await assertSucceeds(patientDb.collection("wallpapers").where("active", "==", true).get());
  await assertFails(patientDb.collection("wallpapers").get());
  await assertFails(
    patientDb.collection("wallpapers").doc("wp_001").update({
      active: false,
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(patientDb.collection("wallpapers").doc("wp_001").delete());

  // Admin can deactivate, reorder, and replace image URL
  await assertSucceeds(
    adminDb.collection("wallpapers").doc("wp_001").update({
      active: false,
      sortOrder: 2,
      imageUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/wallpapers%2Fwp1_v2.jpg?alt=media",
      storagePath: "wallpapers/wp_1_v2.jpg",
      fileName: "wp_1_v2.jpg",
      fileSizeBytes: 310000,
      updatedAt: pastDate(1000),
    })
  );

  // Admin can delete wallpaper
  await assertSucceeds(adminDb.collection("wallpapers").doc("wp_001").delete());
});



