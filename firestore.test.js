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

test("Dynamic service management rules enforce Admin-only CRUD, mandatory image on publish, soft-archive only, and customer visibility", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const patientDb = testEnv.authenticatedContext(PATIENT_UID, {
    email: "patient@example.com",
    email_verified: true,
  }).firestore();
  const nurseDb = testEnv.authenticatedContext(NURSE_UID, {
    email: "nurse@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const created = pastDate(8000);
  const validPublishedService = {
    serviceCode: "HHH-SV-500001",
    name: "Post-Surgery Nursing Care",
    description: "Qualified home nursing with wound dressing, vitals monitoring, and mobility support.",
    imageUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/services%2Fsvc_001%2Fimg_1.jpg?alt=media",
    imageStoragePath: "services/svc_001/img_1.jpg",
    imageFileName: "img_1.jpg",
    imageFileSizeBytes: 240000,
    fixedEnabled: true,
    fixedPrice: 900,
    dailyEnabled: true,
    dailyPrice: 1200,
    weeklyEnabled: true,
    weeklyPrice: 7800,
    monthlyEnabled: true,
    monthlyPrice: 28000,
    gstApplicable: true,
    gstRatePercent: 18,
    gstLabel: "GST 18% (Exclusive)",
    travelChargesIncluded: true,
    discountEnabled: true,
    discountType: "PERCENTAGE",
    discountValue: 10,
    discountStartDate: "2026-01-01",
    discountEndDate: "2027-12-31",
    minBookingAmount: 1000,
    maxDiscountAmount: 1500,
    couponCode: "CARE10",
    status: "PUBLISHED",
    active: true,
    pricingVersion: 1,
    currency: "INR",
    createdByUid: ADMIN_UID,
    updatedByUid: ADMIN_UID,
    createdAt: created,
    updatedAt: pastDate(7000),
  };

  // Unauthenticated, Patient, and Nurse cannot create services
  await assertFails(unauthDb.collection("services").doc("svc_001").set(validPublishedService));
  await assertFails(
    patientDb.collection("services").doc("svc_001").set({
      ...validPublishedService,
      createdByUid: PATIENT_UID,
      updatedByUid: PATIENT_UID,
    })
  );
  await assertFails(
    nurseDb.collection("services").doc("svc_001").set({
      ...validPublishedService,
      createdByUid: NURSE_UID,
      updatedByUid: NURSE_UID,
    })
  );

  // Admin CANNOT publish a service without a valid HTTPS image URL
  await assertFails(
    adminDb.collection("services").doc("svc_no_img").set({
      ...validPublishedService,
      imageUrl: "",
      imageStoragePath: "",
    })
  );

  // Admin CANNOT create a service with zero enabled pricing models
  await assertFails(
    adminDb.collection("services").doc("svc_no_price").set({
      ...validPublishedService,
      fixedEnabled: false,
      fixedPrice: 0,
      dailyEnabled: false,
      dailyPrice: 0,
      weeklyEnabled: false,
      weeklyPrice: 0,
      monthlyEnabled: false,
      monthlyPrice: 0,
    })
  );

  // Admin CAN create a valid PUBLISHED service and a DRAFT service without image
  await assertSucceeds(adminDb.collection("services").doc("svc_001").set(validPublishedService));
  await assertSucceeds(
    adminDb.collection("services").doc("svc_draft").set({
      ...validPublishedService,
      serviceCode: "HHH-SV-500002",
      name: "Draft Physiotherapy Package",
      imageUrl: "",
      imageStoragePath: "",
      imageFileName: "",
      imageFileSizeBytes: 0,
      status: "DRAFT",
      active: false,
    })
  );

  // Customer CAN query published & active services, and get a published service
  await assertSucceeds(
    patientDb
      .collection("services")
      .where("status", "==", "PUBLISHED")
      .where("active", "==", true)
      .get()
  );
  await assertSucceeds(patientDb.collection("services").doc("svc_001").get());

  // Customer CANNOT list unfiltered services or read DRAFT/INACTIVE/ARCHIVED services
  await assertFails(patientDb.collection("services").get());
  await assertFails(patientDb.collection("services").doc("svc_draft").get());

  // Customer CANNOT mutate services; Admin CANNOT hard-delete services (soft-archive only)
  await assertFails(
    patientDb.collection("services").doc("svc_001").update({
      dailyPrice: 1,
      updatedAt: pastDate(3000),
    })
  );
  await assertFails(adminDb.collection("services").doc("svc_001").delete());

  // Admin CAN record immutable price history, but nobody can update or delete it
  const validHistory = {
    serviceId: "svc_001",
    serviceName: "Post-Surgery Nursing Care",
    oldPricingSummary: "Initial service creation",
    newPricingSummary: "Fixed ₹900 | Daily ₹1200 | Weekly ₹7800 | Monthly ₹28000 • GST 18% Excl.",
    oldFixedPrice: 0,
    oldDailyPrice: 0,
    oldWeeklyPrice: 0,
    oldMonthlyPrice: 0,
    newFixedPrice: 900,
    newDailyPrice: 1200,
    newWeeklyPrice: 7800,
    newMonthlyPrice: 28000,
    oldGstRatePercent: 0,
    newGstRatePercent: 18,
    oldDiscountSummary: "None",
    newDiscountSummary: "10% OFF (Code: CARE10)",
    changedByAdminUid: ADMIN_UID,
    changedByAdminEmail: ADMIN_EMAIL,
    changeReason: "Initial launch pricing",
    pricingVersion: 1,
    createdAt: pastDate(5000),
  };

  await assertFails(
    patientDb.collection("service_price_history").doc("hist_001").set({
      ...validHistory,
      changedByAdminUid: PATIENT_UID,
    })
  );
  await assertSucceeds(adminDb.collection("service_price_history").doc("hist_001").set(validHistory));
  await assertFails(patientDb.collection("service_price_history").doc("hist_001").get());
  await assertSucceeds(adminDb.collection("service_price_history").get());
  await assertFails(
    adminDb.collection("service_price_history").doc("hist_001").update({
      changeReason: "Tampered history",
    })
  );
  await assertFails(adminDb.collection("service_price_history").doc("hist_001").delete());
});

test("Dynamic booking creation enforces server-side pricing snapshot integrity against published service", async () => {
  const patientDb = testEnv.authenticatedContext(PATIENT_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const created = pastDate(8000);
  // Seed a PUBLISHED service: Daily ₹1000, GST 18% exclusive, 10% discount (max ₹500)
  await assertSucceeds(
    adminDb.collection("services").doc("svc_live").set({
      serviceCode: "HHH-SV-600001",
      name: "Elderly Home Care",
      description: "Dedicated daily care for senior citizens including vitals and mobility assistance.",
      imageUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/services%2Fsvc_live%2Fimg.jpg?alt=media",
      imageStoragePath: "services/svc_live/img.jpg",
      imageFileName: "img.jpg",
      imageFileSizeBytes: 180000,
      fixedEnabled: false,
      fixedPrice: 0,
      dailyEnabled: true,
      dailyPrice: 1000,
      weeklyEnabled: true,
      weeklyPrice: 6500,
      monthlyEnabled: false,
      monthlyPrice: 0,
      gstApplicable: true,
      gstRatePercent: 18,
      gstLabel: "GST 18% (Exclusive)",
      travelChargesIncluded: true,
      discountEnabled: true,
      discountType: "PERCENTAGE",
      discountValue: 10,
      discountStartDate: "",
      discountEndDate: "",
      minBookingAmount: 2000,
      maxDiscountAmount: 500,
      couponCode: "",
      status: "PUBLISHED",
      active: true,
      pricingVersion: 2,
      currency: "INR",
      createdByUid: ADMIN_UID,
      updatedByUid: ADMIN_UID,
      createdAt: created,
      updatedAt: pastDate(6000),
    })
  );

  // Seed an ARCHIVED service
  await assertSucceeds(
    adminDb.collection("services").doc("svc_archived").set({
      serviceCode: "HHH-SV-600002",
      name: "Archived Care Plan",
      description: "Retired service that should no longer accept new customer bookings.",
      imageUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/services%2Fsvc_archived%2Fimg.jpg?alt=media",
      imageStoragePath: "services/svc_archived/img.jpg",
      imageFileName: "img.jpg",
      imageFileSizeBytes: 150000,
      fixedEnabled: true,
      fixedPrice: 800,
      dailyEnabled: false,
      dailyPrice: 0,
      weeklyEnabled: false,
      weeklyPrice: 0,
      monthlyEnabled: false,
      monthlyPrice: 0,
      gstApplicable: false,
      gstRatePercent: 0,
      gstLabel: "",
      travelChargesIncluded: true,
      discountEnabled: false,
      discountType: "NONE",
      discountValue: 0,
      discountStartDate: "",
      discountEndDate: "",
      minBookingAmount: 0,
      maxDiscountAmount: 0,
      couponCode: "",
      status: "ARCHIVED",
      active: false,
      pricingVersion: 1,
      currency: "INR",
      createdByUid: ADMIN_UID,
      updatedByUid: ADMIN_UID,
      createdAt: created,
      updatedAt: pastDate(6000),
    })
  );

  // Valid quote: 3 days * ₹1000 = ₹3000; 10% discount = ₹300; Taxable = ₹2700; GST 18% = ₹486; Final = ₹3186
  const validDynamicBooking = {
    bookingCode: "HHH-BK-700001",
    userId: PATIENT_UID,
    patientProfileId: "pt_001",
    patientName: "Ramesh Kumar",
    patientMobile: "9876543210",
    serviceName: "Elderly Home Care",
    serviceAddress: "House 12, Kanke Road, Ranchi",
    startDate: "2026-12-10",
    preferredShift: "12-Hour Day",
    durationDays: 3,
    status: "PENDING",
    assignedNurseUid: "",
    serviceAmount: 3000,
    additionalCharges: 0,
    discount: 300,
    finalAmount: 3186,
    paymentMethod: "UPI",
    paymentStatus: "UNPAID",
    serviceId: "svc_live",
    serviceImageUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/services%2Fsvc_live%2Fimg.jpg?alt=media",
    pricingModel: "DAILY",
    unitPrice: 1000,
    quantity: 3,
    originalServiceAmount: 3000,
    discountType: "PERCENTAGE",
    discountValue: 10,
    discountCouponCode: "",
    taxableAmount: 2700,
    gstApplicable: true,
    gstRatePercent: 18,
    gstAmount: 486,
    travelChargesIncluded: true,
    currency: "INR",
    pricingVersion: 2,
    createdAt: pastDate(3000),
    updatedAt: pastDate(3000),
  };

  // Valid booking succeeds
  await assertSucceeds(patientDb.collection("bookings").doc("bk_dyn_ok").set(validDynamicBooking));

  // Tampered unitPrice (client tries ₹100 instead of ₹1000) -> DENIED
  await assertFails(
    patientDb.collection("bookings").doc("bk_dyn_tamper_price").set({
      ...validDynamicBooking,
      bookingCode: "HHH-BK-700002",
      unitPrice: 100,
      originalServiceAmount: 300,
      serviceAmount: 300,
      discount: 0,
      taxableAmount: 300,
      gstAmount: 54,
      finalAmount: 354,
    })
  );

  // Tampered GST (client tries GST ₹0 on an 18% GST service) -> DENIED
  await assertFails(
    patientDb.collection("bookings").doc("bk_dyn_tamper_gst").set({
      ...validDynamicBooking,
      bookingCode: "HHH-BK-700003",
      gstAmount: 0,
      finalAmount: 2700,
    })
  );

  // Tampered discount exceeding maxDiscountAmount (₹500 cap) -> DENIED
  await assertFails(
    patientDb.collection("bookings").doc("bk_dyn_tamper_disc").set({
      ...validDynamicBooking,
      bookingCode: "HHH-BK-700004",
      discount: 1000,
      taxableAmount: 2000,
      gstAmount: 360,
      finalAmount: 2360,
    })
  );

  // Booking against an ARCHIVED service -> DENIED
  await assertFails(
    patientDb.collection("bookings").doc("bk_dyn_archived").set({
      ...validDynamicBooking,
      bookingCode: "HHH-BK-700005",
      serviceId: "svc_archived",
      pricingModel: "FIXED",
      unitPrice: 800,
      quantity: 1,
      durationDays: 1,
      originalServiceAmount: 800,
      serviceAmount: 800,
      discount: 0,
      taxableAmount: 800,
      gstApplicable: false,
      gstRatePercent: 0,
      gstAmount: 0,
      finalAmount: 800,
      pricingVersion: 1,
    })
  );
});

test("Phone OTP Admin access, Admin phone linking, and Phone-only Patient registration obey zero-trust rules", async () => {
  const testPhoneAdminDb = testEnv.authenticatedContext("admin_phone_test_uid", {
    phone_number: "+918210426690",
  }).firestore();
  const officialPhoneAdminDb = testEnv.authenticatedContext("admin_phone_official_uid", {
    phone_number: "+918210540780",
  }).firestore();
  const rotatedAdminUid = "admin_rotated_phone_uid";
  const rotatedAdminDb = testEnv.authenticatedContext(rotatedAdminUid, {
    phone_number: "+919900112233",
  }).firestore();
  const phonePatientUid = "patient_otp_01";
  const phonePatientDb = testEnv.authenticatedContext(phonePatientUid, {
    phone_number: "+919876543210",
  }).firestore();

  const now = pastDate(5000);

  // Testing Admin phone (+918210426690) can link phone on /admins/{uid} & update company_settings with adminPhoneE164
  await assertSucceeds(
    testPhoneAdminDb.collection("admins").doc("admin_phone_test_uid").set({
      email: "healthyhomehealthcare24@gmail.com",
      displayName: "Authorized Admin",
      phoneNumber: "+918210426690",
      createdAt: now,
      updatedAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    testPhoneAdminDb.collection("company_settings").doc("main").set({
      companyName: "Healthy Home Healthcare",
      tagline: "Your Health Comes First!",
      address: "Raj Complex, Kanke Road, Ranchi, Jharkhand, India",
      phone: "+91 8210540780",
      email: "healthyhomehealthcare24@gmail.com",
      website: "https://healthyhomehealthc.wixsite.com/website",
      upiId: "8210540780@ybl",
      upiPayeeName: "Healthy Home Healthcare",
      adminPhoneE164: "+918210426690",
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(testPhoneAdminDb.collection("audit_logs").get());
  await assertSucceeds(officialPhoneAdminDb.collection("audit_logs").get());

  // Provision an Admin record for rotatedAdminUid; verify rotated Admin can list admin collections
  await assertSucceeds(
    officialPhoneAdminDb.collection("admins").doc(rotatedAdminUid).set({
      email: "healthyhomehealthcare24@gmail.com",
      displayName: "Rotated Phone Admin",
      phoneNumber: "+919900112233",
      createdAt: now,
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(rotatedAdminDb.collection("audit_logs").get());
  await assertSucceeds(rotatedAdminDb.collection("services").get());

  // Phone-only Patient (empty email) can register own UserProfile but CANNOT escalate to Admin or read audit logs
  await assertSucceeds(
    phonePatientDb.collection("profiles").doc(phonePatientUid).set({
      userId: phonePatientUid,
      role: "PATIENT",
      displayName: "Sita Devi",
      email: "",
      phone: "9876543210",
      preferredLanguage: "hi",
      publicCode: "HHH-PT-880001",
      registrationComplete: true,
      accountStatus: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(phonePatientDb.collection("audit_logs").get());
  await assertFails(
    phonePatientDb.collection("admins").doc(phonePatientUid).set({
      email: "attacker@example.com",
      displayName: "Attacker",
      phoneNumber: "+919876543210",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Duty assignments, 100m geofence events, breaks, corrections, location changes, payroll, and FCM tokens obey zero-trust rules", async () => {
  const patientDb = testEnv.authenticatedContext(PATIENT_UID).firestore();
  const otherPatientDb = testEnv.authenticatedContext(OTHER_PATIENT_UID).firestore();
  const nurseDb = testEnv.authenticatedContext(NURSE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(5000);

  // 1. Duty assignment: Nurse/Patient CANNOT create; Admin CAN create; Nurse & Patient CAN read their own
  const validDuty = {
    bookingId: "bk_duty_01",
    bookingCode: "HHH-BK-900001",
    nurseUid: NURSE_UID,
    nurseName: "Priya Kumari",
    patientUid: PATIENT_UID,
    patientName: "Ramesh Kumar",
    approvedServiceAddress: "House 12, Kanke Road, Ranchi",
    patientLatitude: 23.4012,
    patientLongitude: 85.3214,
    scheduledStartDateTime: "2026-12-06 08:00",
    scheduledEndDateTime: "2026-12-06 20:00",
    dutyType: "12_HOURS",
    applicableDailyRateInr: 1200,
    assignmentStatus: "ASSIGNED",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(nurseDb.collection("duty_assignments").doc("da_01").set(validDuty));
  await assertFails(patientDb.collection("duty_assignments").doc("da_01").set(validDuty));
  await assertSucceeds(adminDb.collection("duty_assignments").doc("da_01").set(validDuty));
  await assertSucceeds(nurseDb.collection("duty_assignments").where("nurseUid", "==", NURSE_UID).get());
  await assertSucceeds(patientDb.collection("duty_assignments").where("patientUid", "==", PATIENT_UID).get());
  await assertFails(otherPatientDb.collection("duty_assignments").doc("da_01").get());

  // 2. Geofence events: Nurse CAN create own append-only event; CANNOT update or delete
  const validGeo = {
    attendanceId: "att_01",
    dutyAssignmentId: "da_01",
    bookingId: "bk_duty_01",
    nurseUid: NURSE_UID,
    nurseName: "Priya Kumari",
    eventType: "CHECK_IN",
    distanceMeters: 22.5,
    createdAt: now,
  };
  await assertSucceeds(nurseDb.collection("geofence_events").doc("geo_01").set(validGeo));
  await assertFails(
    nurseDb.collection("geofence_events").doc("geo_01").update({ distanceMeters: 5.0 })
  );
  await assertFails(nurseDb.collection("geofence_events").doc("geo_01").delete());
  await assertFails(patientDb.collection("geofence_events").doc("geo_01").get());
  await assertSucceeds(adminDb.collection("geofence_events").get());

  // 3. Duty break / emergency exit: Nurse creates PENDING only; Admin approves
  await assertFails(
    nurseDb.collection("duty_break_requests").doc("brk_bad").set({
      attendanceId: "att_01",
      bookingId: "bk_duty_01",
      nurseUid: NURSE_UID,
      requestType: "APPROVED_BREAK",
      reason: "Lunch break",
      status: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    nurseDb.collection("duty_break_requests").doc("brk_01").set({
      attendanceId: "att_01",
      bookingId: "bk_duty_01",
      nurseUid: NURSE_UID,
      requestType: "APPROVED_BREAK",
      reason: "Medicine pickup",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    nurseDb.collection("duty_break_requests").doc("brk_01").update({
      status: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("duty_break_requests").doc("brk_01").update({
      status: "APPROVED",
      adminRemarks: "Approved for 30 mins",
      updatedAt: pastDate(1000),
    })
  );

  // 4. Attendance correction: Nurse creates PENDING only; Admin resolves
  await assertSucceeds(
    nurseDb.collection("attendance_corrections").doc("corr_01").set({
      attendanceId: "att_01",
      nurseUid: NURSE_UID,
      requestedStatus: "FULL_DAY",
      reason: "GPS dropped briefly inside lift",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    nurseDb.collection("attendance_corrections").doc("corr_01").update({
      status: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("attendance_corrections").doc("corr_01").update({
      status: "APPROVED",
      adminRemarks: "Verified with patient family",
      updatedAt: pastDate(1000),
    })
  );

  // 5. Booking location change: Patient creates PENDING (assigned) or APPLIED_DIRECT (unassigned); cannot self-APPROVE
  await assertFails(
    patientDb.collection("booking_location_changes").doc("loc_bad").set({
      bookingId: "bk_duty_01",
      patientUid: PATIENT_UID,
      nurseAssignedAtRequest: true,
      requestedAddress: "New House 44, Morabadi",
      status: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    patientDb.collection("booking_location_changes").doc("loc_01").set({
      bookingId: "bk_duty_01",
      patientUid: PATIENT_UID,
      nurseAssignedAtRequest: true,
      requestedAddress: "New House 44, Morabadi, Ranchi",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(otherPatientDb.collection("booking_location_changes").doc("loc_01").get());
  await assertSucceeds(
    adminDb.collection("booking_location_changes").doc("loc_01").update({
      status: "APPROVED",
      adminRemarks: "Geofence updated and nurse notified",
      updatedAt: pastDate(1000),
    })
  );

  // 6. Payroll & salary payments: Admin-only write; Nurse reads own; Patient denied
  const validPayroll = {
    nurseUid: NURSE_UID,
    nurseName: "Priya Kumari",
    periodMonth: "2026-12",
    netPayableInr: 18000,
    status: "APPROVED",
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(nurseDb.collection("payroll_records").doc("pay_01").set(validPayroll));
  await assertSucceeds(adminDb.collection("payroll_records").doc("pay_01").set(validPayroll));
  await assertSucceeds(nurseDb.collection("payroll_records").where("nurseUid", "==", NURSE_UID).get());
  await assertFails(patientDb.collection("payroll_records").doc("pay_01").get());
  await assertFails(
    nurseDb.collection("payroll_records").doc("pay_01").update({ netPayableInr: 99999 })
  );

  const validSalaryPmt = {
    payrollId: "pay_01",
    nurseUid: NURSE_UID,
    amountInr: 18000,
    paymentMode: "BANK_TRANSFER",
    createdAt: now,
  };
  await assertFails(nurseDb.collection("salary_payments").doc("sp_01").set(validSalaryPmt));
  await assertSucceeds(adminDb.collection("salary_payments").doc("sp_01").set(validSalaryPmt));
  await assertSucceeds(nurseDb.collection("salary_payments").where("nurseUid", "==", NURSE_UID).get());

  // 7. Device FCM tokens: Owner-only CRUD
  await assertSucceeds(
    nurseDb.collection("device_tokens").doc(NURSE_UID).set({
      userId: NURSE_UID,
      token: "fcm_token_sample_1234567890",
      updatedAt: now,
    })
  );
  await assertFails(patientDb.collection("device_tokens").doc(NURSE_UID).get());
  await assertSucceeds(adminDb.collection("device_tokens").doc(NURSE_UID).get());
});




