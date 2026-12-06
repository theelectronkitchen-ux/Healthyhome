package com.example.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "English"),
    HI("hi", "हिन्दी");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

@Immutable
data class BilingualStrings(
    val lang: AppLanguage
) {
    val isHi: Boolean get() = lang == AppLanguage.HI
    fun t(en: String, hi: String): String = if (isHi) hi else en

    // Brand & Company
    val companyName get() = t("Healthy Home Healthcare", "हेल्दी होम हेल्थकेयर")
    val tagline get() = t("Your Health Comes First!", "आपका स्वास्थ्य सर्वोपरि है!")
    val estBadge get() = t("Trusted Care Since 2019 • Ranchi", "2019 से विश्वसनीय सेवा • राँची")
    val companyAddress get() = t(
        "Raj Complex, Kanke Road, Ranchi, Jharkhand, India",
        "राज कॉम्प्लेक्स, कांके रोड, राँची, झारखंड, भारत"
    )
    val hqLabel get() = t("Company Head Office", "कंपनी मुख्यालय")

    // Role Selection & Auth
    val selectAccount get() = t("Select your account type", "अपना खाता चुनें")
    val iAmPatient get() = t("I am a Patient", "मैं मरीज हूँ")
    val patientSubtitle get() = t(
        "Book verified nurses, elderly care, physiotherapy & medicine delivery",
        "सत्यापित नर्स, बुजुर्ग देखभाल, फिजियोथेरेपी और दवा डिलीवरी बुक करें"
    )
    val iAmNurse get() = t("I am a Nurse / Caregiver", "मैं नर्स / केयरगिवर हूँ")
    val nurseSubtitle get() = t(
        "Register as ANM, GNM, B.Sc Nursing, GDA, Attendant, Physiotherapist or GDS",
        "ANM, GNM, B.Sc नर्सिंग, GDA, अटेंडेंट, फिजियोथेरेपिस्ट या GDS के रूप में पंजीकरण करें"
    )
    val continueWithGoogle get() = t("Continue with Google", "Google के साथ जारी रखें")
    val signingIn get() = t("Signing in...", "साइन इन हो रहा है...")
    val signOut get() = t("Sign Out", "साइन आउट")
    val switchLanguage get() = t("हिन्दी", "English")
    val adminPortal get() = t("Admin Dashboard", "एडमिन डैशबोर्ड")
    val adminProtectedNotice get() = t(
        "Admin access is strictly protected. Public admin registration is disabled.",
        "एडमिन एक्सेस सुरक्षित है। सार्वजनिक एडमिन पंजीकरण बंद है।"
    )

    // Common Form & Actions
    val save get() = t("Save", "सहेजें")
    val submit get() = t("Submit", "जमा करें")
    val cancel get() = t("Cancel", "रद्द करें")
    val edit get() = t("Edit", "संपादित करें")
    val delete get() = t("Delete", "हटाएं")
    val replace get() = t("Replace", "बदलें")
    val retry get() = t("Retry", "पुनः प्रयास करें")
    val close get() = t("Close", "बंद करें")
    val search get() = t("Search...", "खोजें...")
    val all get() = t("All", "सभी")
    val loading get() = t("Loading...", "लोड हो रहा है...")
    val captureGps get() = t("Capture Current GPS", "वर्तमान GPS लोकेशन लें")
    val mapsLinkLabel get() = t("Google Maps Location Link", "गूगल मैप्स लोकेशन लिंक")
    val requiredField get() = t("Required", "आवश्यक")

    // Registration Sections
    val patientRegTitle get() = t("Patient Registration", "मरीज पंजीकरण")
    val nurseRegTitle get() = t("Nurse / Staff Registration", "नर्स / स्टाफ पंजीकरण")
    val personalInfo get() = t("Personal Information", "व्यक्तिगत जानकारी")
    val professionalInfo get() = t("Professional Details", "पेशेवर विवरण")
    val serviceAddressSection get() = t("Service Address", "सेवा का पता")
    val homeAddressSection get() = t("Home Address", "घर का पता")
    val healthcareNeedsSection get() = t("Healthcare Requirements", "स्वास्थ्य सेवा की आवश्यकताएँ")
    val governmentIdSection get() = t("Government ID Verification", "सरकारी पहचान पत्र")
    val documentsSection get() = t("Document Upload", "दस्तावेज़ अपलोड")
    val consentSection get() = t("Consent & Privacy Declaration", "सहमति एवं गोपनीयता घोषणा")
    val consentText get() = t(
        "I confirm the details provided are accurate and consent to Healthy Home Healthcare securely storing my registration & medical/identity records for care delivery and verification.",
        "मैं पुष्टि करता/करती हूँ कि दी गई जानकारी सही है और मैं हेल्दी होम हेल्थकेयर को देखभाल व सत्यापन हेतु मेरे दस्तावेज़ सुरक्षित रखने की सहमति देता/देती हूँ।"
    )

    // Field Labels
    val fullName get() = t("Full Name *", "पूरा नाम *")
    val fatherName get() = t("Father's Name *", "पिता का नाम *")
    val ageLabel get() = t("Age (Years) *", "आयु (वर्ष) *")
    val dobLabel get() = t("Date of Birth (YYYY-MM-DD) *", "जन्म तिथि (YYYY-MM-DD) *")
    val genderLabel get() = t("Gender *", "लिंग *")
    val mobileLabel get() = t("Mobile Number (10 digits) *", "मोबाइल नंबर (10 अंक) *")
    val altMobileLabel get() = t("Alternate / Emergency Number", "वैकल्पिक / आपातकालीन नंबर")
    val emergencyContactLabel get() = t("Emergency Contact Number", "आपातकालीन संपर्क नंबर")
    val completeAddressLabel get() = t("Complete Address *", "पूरा पता *")
    val countryLabel get() = t("Country *", "देश *")
    val stateLabel get() = t("State *", "राज्य *")
    val districtLabel get() = t("District *", "जिला *")
    val cityLabel get() = t("City / Town / Village *", "शहर / कस्बा / गाँव *")
    val pinCodeLabel get() = t("PIN Code (6 digits) *", "पिन कोड (6 अंक) *")
    val serviceRequiredLabel get() = t("Service Required *", "आवश्यक सेवा *")
    val medicalConditionLabel get() = t("Patient Medical Condition", "मरीज की चिकित्सा स्थिति")
    val startDateLabel get() = t("Preferred Start Date *", "सेवा शुरू करने की तिथि *")
    val shiftLabel get() = t("Shift Preference *", "शिफ्ट पसंद *")
    val durationDaysLabel get() = t("Required Duration (Days) *", "आवश्यक अवधि (दिन) *")
    val prefLanguageLabel get() = t("Preferred Language", "पसंदीदा भाषा")
    val instructionsLabel get() = t("Additional Instructions", "अतिरिक्त निर्देश")
    val govIdTypeLabel get() = t("Government ID Category *", "सरकारी पहचान पत्र प्रकार *")
    val govIdNumberLabel get() = t("Government ID Number *", "पहचान पत्र संख्या *")
    val professionLabel get() = t("Profession / Qualification *", "पेशा / योग्यता *")
    val councilRegLabel get() = t("Nursing Council Registration No.", "नर्सिंग काउंसिल पंजीकरण संख्या")
    val experienceLabel get() = t("Years of Experience *", "अनुभव (वर्ष) *")
    val languagesKnownLabel get() = t("Languages Known (Select multiple) *", "ज्ञात भाषाएँ (एकाधिक चुनें) *")
    val workingAreaLabel get() = t("Preferred Working Area *", "पसंदीदा कार्य क्षेत्र *")
    val expectedSalaryLabel get() = t("Expected Monthly Salary (₹) *", "अपेक्षित मासिक वेतन (₹) *")

    // Document Controls
    val addPhotoGallery get() = t("Gallery", "गैलरी")
    val addCamera get() = t("Camera", "कैमरा")
    val addPdfDoc get() = t("PDF / File", "PDF / फ़ाइल")
    val documentCategory get() = t("Document Category", "दस्तावेज़ श्रेणी")
    val noDocumentsYet get() = t("No documents added yet", "अभी कोई दस्तावेज़ नहीं जोड़ा गया")

    // Patient Dashboard Navigation
    val navHome get() = t("Home", "होम")
    val navBook get() = t("Book Care", "बुक करें")
    val navBookings get() = t("Bookings", "बुकिंग्स")
    val navPayments get() = t("Pay & Rx", "भुगतान/दवा")
    val navProfile get() = t("Profile", "प्रोफ़ाइल")

    // Nurse Dashboard Navigation
    val navOverview get() = t("Overview", "सारांश")
    val navDuties get() = t("Duties", "ड्यूटी")
    val navDocuments get() = t("Documents", "दस्तावेज़")
    val navSalary get() = t("Salary", "वेतन")
    val navChat get() = t("Chat", "चैट")

    // New Module Labels
    val verifyMapsLink get() = t("Verify Maps Coordinates", "मैप्स लोकेशन सत्यापित करें")
    val gpsGeofenceTitle get() = t("100m GPS Attendance Geofence", "100 मीटर GPS उपस्थिति जियोफेंस")
    val checkGpsAndCheckIn get() = t("Verify 100m GPS & Check In", "100m GPS जांचें और चेक-इन करें")
    val requestGpsException get() = t("Request Admin GPS Exception", "एडमिन GPS अपवाद अनुरोध")
    val navigateMaps get() = t("Navigate via Google Maps", "गूगल मैप्स नेविगेशन")
    val payViaUpiApp get() = t("Pay via UPI App", "UPI ऐप से भुगतान करें")
    val downloadReceiptPdf get() = t("Download Receipt PDF", "रसीद PDF डाउनलोड")
    val downloadSalarySlip get() = t("Download Salary Slip PDF", "वेतन पर्ची PDF")
    val whatsappSupport get() = t("WhatsApp Support", "व्हाट्सऐप सहायता")
    val phoneHiddenNotice get() = t(
        "Phone numbers stay private until Admin approves booking and assigns a verified Nurse.",
        "एडमिन द्वारा बुकिंग स्वीकृति और नर्स नियुक्ति के बाद ही फ़ोन नंबर दिखाई देते हैं।"
    )

    // Business Notices
    val bookingPendingBanner get() = t(
        "All new bookings stay PENDING until reviewed, approved, and assigned by an authorized Admin.",
        "सभी नई बुकिंग तब तक PENDING रहेंगी जब तक अधिकृत एडमिन उन्हें स्वीकृत और स्टाफ नियुक्त न कर दे।"
    )
    val nursePendingBanner get() = t(
        "Your application is awaiting Admin document verification. Assignments open after approval.",
        "आपका आवेदन एडमिन दस्तावेज़ सत्यापन की प्रतीक्षा में है। स्वीकृति के बाद ड्यूटी मिलेगी।"
    )
    val upiPendingBanner get() = t(
        "Direct UPI (8210540780@ybl) & Cash: UPI submissions stay PENDING VERIFICATION until Admin verifies UTR.",
        "डायरेक्ट UPI (8210540780@ybl) व कैश: एडमिन द्वारा UTR सत्यापन के बाद ही भुगतान PAID माना जाएगा।"
    )

    fun statusLabel(status: String): String = when (status) {
        "PENDING" -> t("Pending Approval", "स्वीकृति लंबित")
        "ADMIN_REVIEW" -> t("Admin Review", "एडमिन समीक्षा")
        "UNDER_REVIEW" -> t("Under Review", "समीक्षाधीन")
        "APPROVED" -> t("Approved", "स्वीकृत")
        "CAREGIVER_ASSIGNED" -> t("Caregiver Assigned", "नर्स नियुक्त")
        "CONFIRMED" -> t("Confirmed", "पुष्ट (Confirmed)")
        "IN_PROGRESS" -> t("In Progress", "सेवा जारी")
        "COMPLETED" -> t("Completed", "पूर्ण")
        "VERIFIED" -> t("Verified", "सत्यापित")
        "REGISTERED" -> t("Registered", "पंजीकृत")
        "REJECTED" -> t("Rejected", "अस्वीकृत")
        "CANCELLED" -> t("Cancelled", "रद्द")
        "RESCHEDULED" -> t("Rescheduled", "पुनर्निर्धारित")
        "UNPAID" -> t("Unpaid", "अवैतनिक")
        "PENDING_VERIFICATION" -> t("Pending Verification", "सत्यापन लंबित")
        "PARTIALLY_PAID" -> t("Partially Paid", "आंशिक भुगतान")
        "PAID" -> t("Paid", "भुगतान पूर्ण")
        "REFUNDED" -> t("Refunded", "रिफंड")
        "OPEN" -> t("Open", "खुला")
        "RESOLVED" -> t("Resolved", "समाधान हो गया")
        "DRAFT" -> t("Draft", "ड्राफ्ट")
        "FULL_DAY" -> t("Full Day", "पूरा दिन")
        "HALF_DAY" -> t("Half Day", "आधा दिन")
        "CHECKED_IN" -> t("Checked In", "चेक-इन")
        "CHECKED_OUT" -> t("Checked Out", "चेक-आउट")
        "ACTIVE" -> t("Active", "सक्रिय")
        "SUSPENDED" -> t("Suspended", "निलंबित")
        "ARCHIVED" -> t("Archived", "आर्काइव")
        "DELETED" -> t("Deleted", "हटाया गया")
        else -> status.replace('_', ' ')
    }
}

val LocalAppStrings = compositionLocalOf { BilingualStrings(AppLanguage.EN) }

@Composable
fun appStrings(): BilingualStrings = LocalAppStrings.current
