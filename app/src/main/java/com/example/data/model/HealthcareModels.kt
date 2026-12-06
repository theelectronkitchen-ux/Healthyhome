package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.util.Locale
import kotlin.random.Random

object CompanyDefaults {
    const val NAME = "Healthy Home Healthcare"
    const val TAGLINE = "Your Health Comes First!"
    const val ADDRESS = "Raj Complex, Kanke Road, Ranchi, Jharkhand, India"
    const val PHONE = "+91 8210540780"
    const val EMAIL = "healthyhomehealthcare24@gmail.com"
    const val WEBSITE = "https://healthyhomehealthc.wixsite.com/website"
    const val DEFAULT_UPI_ID = "8210540780@ybl"
    const val DEFAULT_UPI_PAYEE = "Healthy Home Healthcare"
    const val BOOTSTRAPPED_ADMIN_EMAIL = "siddhubidh1@gmail.com"
    const val INITIAL_TESTING_ADMIN_PHONE_E164 = "+918210426690"
    const val OFFICIAL_ADMIN_PHONE_E164 = "+918210540780"
    val BOOTSTRAPPED_ADMIN_PHONES = setOf(
        INITIAL_TESTING_ADMIN_PHONE_E164,
        OFFICIAL_ADMIN_PHONE_E164
    )
    val BOOTSTRAPPED_ADMIN_EMAILS = setOf(
        "siddhubidh1@gmail.com",
        "healthyhomehealthcare24@gmail.com",
        "healthyhomehelathcare24@gmail.com"
    )
}

data class ServiceCatalogItem(
    val id: String,
    val nameEn: String,
    val nameHi: String,
    val descEn: String,
    val descHi: String,
    val dailyRateInr: Int,
    val badgeEn: String,
    val badgeHi: String
)

object HealthcareCatalog {
    val services = listOf(
        ServiceCatalogItem(
            id = "nursing_care",
            nameEn = "Nursing Care",
            nameHi = "नर्सिंग केयर",
            descEn = "Skilled clinical injections, IV drips, wound dressing & vitals monitoring at home.",
            descHi = "घर पर कुशल इंजेक्शन, IV ड्रिप, ड्रेसिंग और वाइटल्स जांच।",
            dailyRateInr = 950,
            badgeEn = "Clinical",
            badgeHi = "क्लिनिकल"
        ),
        ServiceCatalogItem(
            id = "patient_attendant",
            nameEn = "Patient Attendant",
            nameHi = "मरीज अटेंडेंट",
            descEn = "Dedicated bedside assistance with feeding, hygiene, mobility & medication reminders.",
            descHi = "भोजन, स्वच्छता, चलने-फिरने और दवा समय पर देने में सहायता।",
            dailyRateInr = 650,
            badgeEn = "Popular",
            badgeHi = "लोकप्रिय"
        ),
        ServiceCatalogItem(
            id = "elderly_care",
            nameEn = "Elderly Care",
            nameHi = "बुजुर्ग देखभाल",
            descEn = "Compassionate companionship, daily routine care, fall prevention & sugar/BP checks.",
            descHi = "सम्मानजनक देखभाल, दैनिक दिनचर्या, BP व शुगर निगरानी।",
            dailyRateInr = 700,
            badgeEn = "Family Choice",
            badgeHi = "पारिवारिक पसंद"
        ),
        ServiceCatalogItem(
            id = "pregnancy_care",
            nameEn = "Pregnancy Care",
            nameHi = "गर्भावस्था एवं जच्चा-बच्चा देखभाल",
            descEn = "Antenatal and postnatal mother & newborn support by trained female caregivers.",
            descHi = "प्रसव पूर्व एवं प्रसव पश्चात माँ और नवजात शिशु की देखभाल।",
            dailyRateInr = 850,
            badgeEn = "Maternity",
            badgeHi = "मातृत्व सेवा"
        ),
        ServiceCatalogItem(
            id = "rehab_therapy",
            nameEn = "Rehabilitation Therapy",
            nameHi = "पुनर्वास एवं फिजियोथेरेपी",
            descEn = "Stroke recovery, orthopedic mobility exercises & home physiotherapy sessions.",
            descHi = "स्ट्रोक रिकवरी, जोड़ों के व्यायाम और होम फिजियोथेरेपी सत्र।",
            dailyRateInr = 1100,
            badgeEn = "Specialist",
            badgeHi = "विशेषज्ञ"
        ),
        ServiceCatalogItem(
            id = "post_hospitalization",
            nameEn = "Post-Hospitalization Care",
            nameHi = "अस्पताल के बाद देखभाल",
            descEn = "Post-surgery recovery monitoring, catheter/tracheostomy & doctor-guided care.",
            descHi = "सर्जरी के बाद रिकवरी निगरानी और डॉक्टर निर्देशित देखभाल।",
            dailyRateInr = 1050,
            badgeEn = "Recovery",
            badgeHi = "रिकवरी"
        ),
        ServiceCatalogItem(
            id = "nursing_12h",
            nameEn = "12-Hour Nursing Service",
            nameHi = "12-घंटे नर्सिंग सेवा",
            descEn = "Full 12-hour day or night qualified ANM/GNM nurse dedicated to your loved one.",
            descHi = "दिन या रात की 12-घंटे की प्रशिक्षित ANM/GNM नर्स सेवा।",
            dailyRateInr = 1000,
            badgeEn = "12 Hours",
            badgeHi = "12 घंटे"
        ),
        ServiceCatalogItem(
            id = "nursing_24h",
            nameEn = "24-Hour Nursing Service",
            nameHi = "24-घंटे नर्सिंग सेवा",
            descEn = "Round-the-clock live-in home nursing & critical patient care support.",
            descHi = "24 घंटे निरंतर होम नर्सिंग और विशेष मरीज देखभाल।",
            dailyRateInr = 1650,
            badgeEn = "24x7 Care",
            badgeHi = "24x7 सेवा"
        )
    )

    val nurseProfessions = listOf(
        "ANM",
        "GNM",
        "B.Sc Nursing",
        "GDA – Ground Duty Assistant",
        "Patient Attendant",
        "Caregiver",
        "Elderly Care Specialist",
        "Physiotherapist",
        "GDS (Ground Duty Staff)",
        "Other Healthcare Professional"
    )

    val councilRequiredProfessions = setOf("ANM", "GNM", "B.Sc Nursing")

    val allRegionalLanguages = listOf(
        "Hindi",
        "English",
        "Bengali",
        "Santali",
        "Nagpuri",
        "Khortha",
        "Kurukh",
        "Mundari",
        "Ho",
        "Odia",
        "Bhojpuri",
        "Maithili",
        "Magahi",
        "Urdu",
        "Punjabi",
        "Telugu",
        "Tamil",
        "Malayalam",
        "Marathi",
        "Gujarati"
    )

    val governmentIdTypes = listOf(
        "Aadhaar Card",
        "Voter ID Card",
        "Driving Licence",
        "Passport",
        "PAN Card",
        "Other Government ID"
    )

    val shiftOptions = listOf(
        "12-Hour Day (8 AM - 8 PM)",
        "12-Hour Night (8 PM - 8 AM)",
        "24-Hour Live-In Care",
        "Morning Visit",
        "Evening Visit"
    )

    val patientDocumentCategories = listOf(
        "GOVT_ID_FRONT" to "Government ID (Front) / पहचान पत्र (आगे)",
        "GOVT_ID_BACK" to "Government ID (Back) / पहचान पत्र (पीछे)",
        "DOCTOR_PRESCRIPTION" to "Doctor's Prescription / डॉक्टर का पर्चा",
        "MEDICAL_REPORT" to "Medical Report / मेडिकल रिपोर्ट",
        "OTHER_DOCUMENT" to "Additional Supporting Document / अन्य दस्तावेज़"
    )

    val nurseDocumentCategories = listOf(
        "AADHAAR_FRONT" to "Aadhaar Front / आधार (आगे)",
        "AADHAAR_BACK" to "Aadhaar Back / आधार (पीछे)",
        "VOTER_ID_FRONT" to "Voter ID Front / मतदाता पहचान (आगे)",
        "VOTER_ID_BACK" to "Voter ID Back / मतदाता पहचान (पीछे)",
        "PAN_CARD" to "PAN Card / पैन कार्ड",
        "DRIVING_LICENCE_FRONT" to "Driving Licence Front / ड्राइविंग लाइसेंस (आगे)",
        "DRIVING_LICENCE_BACK" to "Driving Licence Back / ड्राइविंग लाइसेंस (पीछे)",
        "PASSPORT" to "Passport / पासपोर्ट",
        "PASSPORT_PHOTO" to "Passport-Size Photograph / पासपोर्ट फोटो",
        "NURSING_CERTIFICATE" to "Nursing / ANM / GNM Certificate / नर्सिंग प्रमाणपत्र",
        "COUNCIL_REGISTRATION" to "Nursing Council Registration Certificate / काउंसिल पंजीकरण",
        "EXPERIENCE_CERTIFICATE" to "Experience Certificate / अनुभव प्रमाणपत्र",
        "POLICE_VERIFICATION" to "Police Verification Certificate / पुलिस सत्यापन",
        "OTHER_CERTIFICATES" to "Other Certificates / अन्य प्रमाणपत्र"
    )

    val countries = listOf(
        "India"
    )

    val indianStates = listOf(
        "Jharkhand", "Bihar", "West Bengal", "Odisha", "Uttar Pradesh",
        "Chhattisgarh", "Madhya Pradesh", "Delhi", "Maharashtra", "Karnataka",
        "Tamil Nadu", "Telangana", "Gujarat", "Rajasthan", "Punjab", "Assam"
    )

    val jharkhandDistricts = listOf(
        "Ranchi", "East Singhbhum (Jamshedpur)", "Dhanbad", "Bokaro", "Hazaribagh",
        "Deoghar", "Giridih", "Ramgarh", "Palamu", "Dumka", "Chaibasa", "Gumla",
        "Khunti", "Lohardaga", "Koderma", "Chatra", "Simdega", "Latehar", "Garhwa",
        "Godda", "Jamtara", "Pakur", "Sahibganj", "Seraikela Kharsawan", "Other"
    )

    val stateDistrictsMap: Map<String, List<String>> = mapOf(
        "Jharkhand" to jharkhandDistricts,
        "Bihar" to listOf("Patna", "Gaya", "Muzaffarpur", "Bhagalpur", "Darbhanga", "Purnia", "Begusarai", "Nalanda", "Other"),
        "West Bengal" to listOf("Kolkata", "Howrah", "Darjeeling", "Siliguri", "Durgapur", "Asansol", "Purulia", "Other"),
        "Odisha" to listOf("Bhubaneswar (Khordha)", "Cuttack", "Rourkela (Sundargarh)", "Puri", "Sambalpur", "Other"),
        "Uttar Pradesh" to listOf("Lucknow", "Varanasi", "Prayagraj", "Kanpur", "Noida", "Ghaziabad", "Agra", "Other"),
        "Delhi" to listOf("New Delhi", "South Delhi", "North Delhi", "East Delhi", "West Delhi", "Central Delhi", "Other")
    )

    fun districtsForState(state: String): List<String> =
        stateDistrictsMap[state] ?: listOf(state, "Other")

    val jharkhandCities = listOf(
        "Ranchi", "Jamshedpur", "Dhanbad", "Bokaro Steel City", "Hazaribagh",
        "Deoghar", "Giridih", "Ramgarh", "Medininagar (Daltonganj)", "Phusro",
        "Dumka", "Chaibasa", "Gumla", "Khunti", "Lohardaga", "Other"
    )

    fun citiesForState(state: String): List<String> = when (state) {
        "Jharkhand" -> jharkhandCities
        "Bihar" -> listOf("Patna", "Gaya", "Muzaffarpur", "Bhagalpur", "Darbhanga", "Purnia", "Other")
        "West Bengal" -> listOf("Kolkata", "Howrah", "Siliguri", "Durgapur", "Asansol", "Other")
        "Odisha" -> listOf("Bhubaneswar", "Cuttack", "Rourkela", "Puri", "Sambalpur", "Other")
        "Uttar Pradesh" -> listOf("Lucknow", "Varanasi", "Prayagraj", "Kanpur", "Noida", "Agra", "Other")
        "Delhi" -> listOf("New Delhi", "Dwarka", "Rohini", "Saket", "Other")
        else -> listOf("Ranchi", "Other")
    }

    val workingAreas = listOf(
        "Ranchi (All Areas)",
        "Kanke Road, Ranchi",
        "Lalpur & Morabadi, Ranchi",
        "Bariatu & RIMS Area, Ranchi",
        "Doranda & Hinoo, Ranchi",
        "Harmu & Argora, Ranchi",
        "Ratu Road & Piska More, Ranchi",
        "Namkum & Kokar, Ranchi",
        "Hatia & Dhurwa, Ranchi",
        "Jamshedpur",
        "Dhanbad",
        "Bokaro",
        "Hazaribagh",
        "Other"
    )

    val experienceOptions = listOf(
        "0 Years (Fresher)",
        "1 Year",
        "2 Years",
        "3 Years",
        "4 Years",
        "5 Years",
        "6 Years",
        "7 Years",
        "8 Years",
        "9 Years",
        "10 Years",
        "12 Years",
        "15 Years",
        "20+ Years"
    )

    fun parseExperienceYears(label: String): Int =
        label.takeWhile { it.isDigit() }.toIntOrNull() ?: 0

    val bookingDurationOptions = listOf(
        "1 Day" to 1,
        "3 Days" to 3,
        "7 Days (1 Week)" to 7,
        "15 Days (Fortnight)" to 15,
        "30 Days (1 Month)" to 30,
        "60 Days (2 Months)" to 60,
        "90 Days (3 Months)" to 90,
        "Custom Days" to -1
    )

    val supportSubjects = listOf(
        "Booking Assistance",
        "Nurse / Caregiver Concern",
        "Payment & Billing Query",
        "Medicine Delivery",
        "Schedule Change Request",
        "App / Technical Issue",
        "Other"
    )

    fun rateForService(serviceName: String): Int =
        services.firstOrNull { it.nameEn.equals(serviceName, ignoreCase = true) }?.dailyRateInr ?: 800
}

object ValidationUtils {
    private val indianMobileRegex = Regex("^[6-9]\\d{9}$")
    private val pinCodeRegex = Regex("^\\d{6}$")
    private val aadhaarRegex = Regex("^\\d{12}$")
    private val panRegex = Regex("^[A-Z]{5}[0-9]{4}[A-Z]$")
    private val passportRegex = Regex("^[A-Z][0-9]{7}$")
    private val voterIdRegex = Regex("^[A-Z]{3}[0-9]{7}$")
    private val dlRegex = Regex("^[A-Z]{2}[0-9]{2}[A-Z0-9]{7,13}$")

    fun normalizePhone(raw: String): String =
        raw.filter { it.isDigit() }.removePrefix("91").takeLast(10)

    fun isValidIndianMobile(raw: String): Boolean =
        indianMobileRegex.matches(normalizePhone(raw))

    fun isValidPinCode(raw: String): Boolean =
        pinCodeRegex.matches(raw.trim())

    fun validateGovernmentId(idType: String, rawNumber: String): String? {
        val cleaned = rawNumber.trim().uppercase(Locale.US).replace(" ", "").replace("-", "")
        if (cleaned.length < 4) return "ID number is too short"
        return when (idType) {
            "Aadhaar Card" -> if (aadhaarRegex.matches(cleaned)) null else "Aadhaar must be 12 digits"
            "PAN Card" -> if (panRegex.matches(cleaned)) null else "PAN format must be ABCDE1234F"
            "Passport" -> if (passportRegex.matches(cleaned)) null else "Passport format: 1 letter + 7 digits"
            "Voter ID Card" -> if (voterIdRegex.matches(cleaned)) null else "Voter ID format: 3 letters + 7 digits"
            "Driving Licence" -> if (dlRegex.matches(cleaned)) null else "Enter a valid Indian Driving Licence number"
            else -> if (cleaned.length in 5..30) null else "Enter a valid ID number (5-30 characters)"
        }
    }

    fun maskGovernmentId(rawNumber: String): String {
        val cleaned = rawNumber.trim().replace(" ", "").replace("-", "")
        if (cleaned.length <= 4) return "XXXX"
        val visible = cleaned.takeLast(4)
        return "XXXX-XXXX-$visible"
    }

    fun hashGovernmentId(idType: String, rawNumber: String): String {
        val normalized = "${idType.trim().uppercase(Locale.US)}:${rawNumber.trim().uppercase(Locale.US).replace(" ", "").replace("-", "")}"
        val bytes = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun generateCode(prefix: String): String {
        val num = Random.nextInt(100000, 999999)
        return "HHH-$prefix-$num"
    }

    fun isValidSafeMapsUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return true
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
    }
}

// --- FIRESTORE DATA MODELS (1:1 Parity with firestore.rules & firebase-blueprint.json) ---

object ProfileAccountStatus {
    const val ACTIVE = "ACTIVE"
    const val SUSPENDED = "SUSPENDED"
    const val ARCHIVED = "ARCHIVED"
    const val DELETED = "DELETED"

    val all = setOf(ACTIVE, SUSPENDED, ARCHIVED, DELETED)
}

object ProfilePictureConstraints {
    val ALLOWED_MIME_TYPES = setOf("image/jpeg", "image/jpg", "image/png")
    val ALLOWED_EXTENSIONS = setOf("jpg", "jpeg", "png")
    const val MAX_IMAGE_BYTES = 5L * 1024L * 1024L // 5 MB
    const val OUTPUT_DIMENSION_PX = 512
}

data class PendingProfilePhotoDraft(
    val bytes: ByteArray,
    val mimeType: String,
    val extension: String,
    val fileName: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PendingProfilePhotoDraft) return false
        return bytes.contentEquals(other.bytes) &&
            mimeType == other.mimeType &&
            extension == other.extension &&
            fileName == other.fileName
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + extension.hashCode()
        result = 31 * result + fileName.hashCode()
        return result
    }
}

data class ProfilePhotoUploadState(
    val inProgress: Boolean = false,
    val progress: Float = 0f,
    val statusLabel: String = ""
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "PATIENT", // PATIENT or NURSE
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val preferredLanguage: String = "en",
    val publicCode: String = "",
    val registrationComplete: Boolean = false,
    val profilePhotoUrl: String = "",
    val profilePhotoStoragePath: String = "",
    val accountStatus: String = ProfileAccountStatus.ACTIVE,
    val statusReason: String = "",
    val statusUpdatedByEmail: String = "",
    val statusUpdatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PatientProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientCode: String = "",
    val fullName: String = "",
    val age: Long = 0L,
    val gender: String = "MALE",
    val mobile: String = "",
    val alternateMobile: String = "",
    val completeAddress: String = "",
    val country: String = "India",
    val state: String = "Jharkhand",
    val district: String = "Ranchi",
    val city: String = "Ranchi",
    val pinCode: String = "",
    val mapsLink: String = "",
    val serviceRequired: String = "",
    val medicalCondition: String = "",
    val preferredStartDate: String = "",
    val shiftPreference: String = "",
    val preferredLanguage: String = "Hindi",
    val additionalInstructions: String = "",
    val govIdType: String = "Aadhaar Card",
    val govIdMasked: String = "",
    val govIdHash: String = "",
    val consentAccepted: Boolean = false,
    val registrationStatus: String = "REGISTERED",
    val profilePhotoUrl: String = "",
    val profilePhotoStoragePath: String = "",
    val accountStatus: String = ProfileAccountStatus.ACTIVE,
    val statusReason: String = "",
    val statusUpdatedByEmail: String = "",
    val statusUpdatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CaregiverProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nurseCode: String = "",
    val fullName: String = "",
    val fatherName: String = "",
    val dateOfBirth: String = "",
    val gender: String = "FEMALE",
    val mobile: String = "",
    val alternateMobile: String = "",
    val emergencyContact: String = "",
    val completeAddress: String = "",
    val profession: String = "GNM",
    val councilRegNumber: String = "",
    val yearsExperience: Long = 0L,
    val languagesKnown: List<String> = emptyList(),
    val preferredWorkingArea: String = "",
    val expectedSalary: Long = 0L,
    val preferredShift: String = "",
    val country: String = "India",
    val state: String = "Jharkhand",
    val district: String = "Ranchi",
    val city: String = "Ranchi",
    val pinCode: String = "",
    val mapsLink: String = "",
    val govIdType: String = "Aadhaar Card",
    val govIdMasked: String = "",
    val govIdHash: String = "",
    val consentAccepted: Boolean = false,
    val verificationStatus: String = "PENDING",
    val adminRemarks: String = "",
    val availableForDuty: Boolean = false,
    val dailySalaryRate: Long = 0L,
    val dailyRate12Hour: Long = 0L,
    val dailyRate24Hour: Long = 0L,
    val halfDayRate: Long = 0L,
    val overtimeHourlyRate: Long = 0L,
    val salaryConfigUpdatedAt: Timestamp? = null,
    val suspended: Boolean = false,
    val profilePhotoUrl: String = "",
    val profilePhotoStoragePath: String = "",
    val accountStatus: String = ProfileAccountStatus.ACTIVE,
    val statusReason: String = "",
    val statusUpdatedByEmail: String = "",
    val statusUpdatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

val UserProfile.effectiveAccountStatus: String
    get() = accountStatus.takeIf { it in ProfileAccountStatus.all } ?: ProfileAccountStatus.ACTIVE

val PatientProfile.effectiveAccountStatus: String
    get() = accountStatus.takeIf { it in ProfileAccountStatus.all } ?: ProfileAccountStatus.ACTIVE

val CaregiverProfile.effectiveAccountStatus: String
    get() = when {
        accountStatus in ProfileAccountStatus.all && accountStatus != ProfileAccountStatus.ACTIVE -> accountStatus
        suspended -> ProfileAccountStatus.SUSPENDED
        else -> ProfileAccountStatus.ACTIVE
    }

@Keep
@IgnoreExtraProperties
data class UserDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ownerRole: String = "PATIENT",
    val relatedProfileId: String = "",
    val category: String = "",
    val fileName: String = "",
    val mimeType: String = "image/jpeg",
    val fileSizeBytes: Long = 0L,
    val localUri: String = "",
    val previewBase64: String = "",
    val verificationStatus: String = "PENDING",
    val rejectionRemarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceBooking(
    @DocumentId val id: String = "",
    val bookingCode: String = "",
    val userId: String = "",
    val patientProfileId: String = "",
    val patientName: String = "",
    val patientMobile: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val serviceImageUrl: String = "",
    val serviceAddress: String = "",
    val houseNo: String = "",
    val street: String = "",
    val area: String = "",
    val landmark: String = "",
    val city: String = "",
    val pinCode: String = "",
    val locationSource: String = "",
    val mapsLink: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationVerified: Boolean = false,
    val locationHistoryCount: Long = 0L,
    val startDate: String = "",
    val preferredShift: String = "",
    val dutyType: String = "12_HOURS",
    val scheduledStartDateTime: String = "",
    val scheduledEndDateTime: String = "",
    val activeDutyAssignmentId: String = "",
    val durationDays: Long = 1L,
    val pricingModel: String = ServicePricingModel.DAILY.code,
    val unitPrice: Long = 0L,
    val quantity: Long = 1L,
    val originalServiceAmount: Long = 0L,
    val discountType: String = DiscountType.NONE,
    val discountValue: Double = 0.0,
    val discountCouponCode: String = "",
    val taxableAmount: Long = 0L,
    val gstApplicable: Boolean = false,
    val gstRatePercent: Double = 0.0,
    val gstAmount: Long = 0L,
    val travelChargesIncluded: Boolean = true,
    val currency: String = "INR",
    val pricingVersion: Long = 0L,
    val medicalRequirements: String = "",
    val additionalInstructions: String = "",
    val status: String = "PENDING",
    val assignedNurseUid: String = "",
    val assignedNurseName: String = "",
    val assignedNurseCode: String = "",
    val assignedNurseMobile: String = "",
    val adminNotes: String = "",
    val serviceAmount: Long = 0L,
    val additionalCharges: Long = 0L,
    val discount: Long = 0L,
    val finalAmount: Long = 0L,
    val paymentMethod: String = "CASH",
    val paymentStatus: String = "UNPAID",
    val upiReference: String = "",
    val paymentNotes: String = "",
    val paymentScreenshotBase64: String = "",
    val rating: Long = 0L,
    val reviewComment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val dutyAssignmentId: String = "",
    val nurseUid: String = "",
    val nurseName: String = "",
    val bookingId: String = "",
    val bookingCode: String = "",
    val patientUid: String = "",
    val patientName: String = "",
    val dutyType: String = "12_HOURS", // 12_HOURS or 24_HOURS
    val shiftDate: String = "",
    val scheduledStartEpochMs: Long = 0L,
    val scheduledEndEpochMs: Long = 0L,
    val checkInTime: String = "",
    val checkOutTime: String = "",
    val checkInEpochMs: Long = 0L,
    val checkOutEpochMs: Long = 0L,
    val attendanceStatus: String = "CHECKED_IN", // CHECKED_IN, CHECKED_OUT, PENDING_REVIEW
    val checkInLatitude: Double? = null,
    val checkInLongitude: Double? = null,
    val accuracyMeters: Double = 0.0,
    val distanceMeters: Double = 0.0,
    val checkOutLatitude: Double? = null,
    val checkOutLongitude: Double? = null,
    val checkOutAccuracyMeters: Double = 0.0,
    val checkOutDistanceMeters: Double = 0.0,
    val geofenceRadiusMeters: Double = 100.0,
    val checkInMode: String = "MANUAL_GPS_100M",
    val dayType: String = "FULL_DAY", // FULL_DAY, HALF_DAY, ABSENT, REJECTED
    val elapsedMinutes: Long = 0L,
    val lateArrivalMinutes: Long = 0L,
    val earlyCheckoutMinutes: Long = 0L,
    val combinedGraceUsedMinutes: Long = 0L,
    val fullDaysCredit: Long = 0L,
    val halfDaysCredit: Long = 0L,
    val overtimeMinutes: Long = 0L,
    val overtimeApproved: Boolean = false,
    val approvedOvertimeMinutes: Long = 0L,
    val approvedBreakMinutes: Long = 0L,
    val unauthorizedExitCount: Long = 0L,
    val monitoringGapCount: Long = 0L,
    val reviewFlagged: Boolean = false,
    val reviewFlagReason: String = "",
    val checkoutExceptionRequested: Boolean = false,
    val checkoutExceptionReason: String = "",
    val appliedDailyRate12h: Long = 0L,
    val appliedDailyRate24h: Long = 0L,
    val appliedHalfDayRate: Long = 0L,
    val appliedOvertimeHourlyRate: Long = 0L,
    val computedEarningsInr: Long = 0L,
    val originalCheckInTime: String = "",
    val originalCheckOutTime: String = "",
    val originalDayType: String = "",
    val adminVerified: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceCorrection(
    @DocumentId val id: String = "",
    val nurseUid: String = "",
    val nurseName: String = "",
    val bookingId: String = "",
    val bookingCode: String = "",
    val patientUid: String = "",
    val patientName: String = "",
    val shiftDate: String = "",
    val reason: String = "",
    val measuredDistanceMeters: Double = 0.0,
    val gpsAccuracyMeters: Double = 0.0,
    val nurseLatitude: Double? = null,
    val nurseLongitude: Double? = null,
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val adminRemarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatConversation(
    @DocumentId val id: String = "",
    val participants: List<String> = emptyList(),
    val conversationType: String = "PATIENT_ADMIN", // PATIENT_NURSE, PATIENT_ADMIN, NURSE_ADMIN
    val bookingId: String = "",
    val bookingCode: String = "",
    val patientUid: String = "",
    val patientName: String = "",
    val nurseUid: String = "",
    val nurseName: String = "",
    val lastMessage: String = "",
    val lastSenderUid: String = "",
    val unreadCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val participants: List<String> = emptyList(),
    val senderUid: String = "",
    val senderRole: String = "PATIENT",
    val senderName: String = "",
    val text: String = "",
    val readBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PayrollRecord(
    @DocumentId val id: String = "",
    val nurseUid: String = "",
    val nurseCode: String = "",
    val nurseName: String = "",
    val nurseProfession: String = "",
    val periodMonth: String = "", // YYYY-MM
    val dailyRate: Long = 0L,
    val dailyRate12Hour: Long = 0L,
    val dailyRate24Hour: Long = 0L,
    val halfDayRate: Long = 0L,
    val overtimeHourlyRate: Long = 0L,
    val approvedFullDays: Long = 0L,
    val approvedHalfDays: Long = 0L,
    val duty12hFullDays: Long = 0L,
    val duty12hHalfDays: Long = 0L,
    val duty24hFullDays: Long = 0L,
    val duty24hHalfDays: Long = 0L,
    val absentDays: Long = 0L,
    val totalDutyHours: Double = 0.0,
    val approvedOvertimeHours: Double = 0.0,
    val baseDutyEarnings: Long = 0L,
    val overtimeAmount: Long = 0L,
    val incentives: Long = 0L,
    val allowances: Long = 0L,
    val adjustmentsAmount: Long = 0L,
    val adjustmentNotes: String = "",
    val deductions: Long = 0L,
    val netPayable: Long = 0L,
    val paidAmount: Long = 0L,
    val status: String = "DRAFT", // DRAFT, APPROVED, PARTIALLY_PAID, PAID
    val locked: Boolean = false,
    val approvedByAdminUid: String = "",
    val approvedAt: Timestamp? = null,
    val lastPaymentDate: String = "",
    val lastPaymentReference: String = "",
    val lastPaymentMethod: String = "",
    val flaggedUnauthorizedExits: Long = 0L,
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SalaryPayment(
    @DocumentId val id: String = "",
    val payrollId: String = "",
    val nurseUid: String = "",
    val nurseCode: String = "",
    val nurseName: String = "",
    val periodMonth: String = "",
    val amount: Long = 0L,
    val paymentMethod: String = "UPI", // UPI, BANK_TRANSFER, CASH
    val paymentDate: String = "",
    val utrReference: String = "",
    val recordedByAdminUid: String = "",
    val remarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MedicineOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderCode: String = "",
    val patientName: String = "",
    val deliveryAddress: String = "",
    val medicineList: String = "",
    val prescriptionDocId: String = "",
    val notes: String = "",
    val status: String = "PENDING",
    val estimatedAmount: Long = 0L,
    val paymentMethod: String = "CASH",
    val paymentStatus: String = "UNPAID",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleEn: String = "",
    val titleHi: String = "",
    val bodyEn: String = "",
    val bodyHi: String = "",
    val category: String = "BOOKING",
    val dedupeKey: String = "",
    val relatedBookingId: String = "",
    val relatedDutyId: String = "",
    val priority: String = "NORMAL",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportComplaint(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userRole: String = "PATIENT",
    val subject: String = "",
    val description: String = "",
    val status: String = "OPEN",
    val adminResolution: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val previousValue: String = "",
    val newValue: String = "",
    val reason: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompanySettings(
    @DocumentId val id: String = "main",
    val companyName: String = CompanyDefaults.NAME,
    val tagline: String = CompanyDefaults.TAGLINE,
    val address: String = CompanyDefaults.ADDRESS,
    val phone: String = CompanyDefaults.PHONE,
    val email: String = CompanyDefaults.EMAIL,
    val website: String = CompanyDefaults.WEBSITE,
    val upiId: String = CompanyDefaults.DEFAULT_UPI_ID,
    val upiPayeeName: String = CompanyDefaults.DEFAULT_UPI_PAYEE,
    val adminPhoneE164: String = CompanyDefaults.INITIAL_TESTING_ADMIN_PHONE_E164,
    val upiQrImageUrl: String = "",
    val upiQrStoragePath: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PendingDocumentDraft(
    val localId: String,
    val category: String,
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val localUri: String,
    val previewBase64: String,
    val uploadState: String = "READY" // READY, UPLOADING, UPLOADED, FAILED
)

/**
 * Contact privacy policy:
 * Patient and Nurse phone numbers remain private until Admin approves the booking
 * and assigns a verified Nurse.
 */
fun ServiceBooking.canRevealContactPhone(): Boolean =
    assignedNurseUid.isNotBlank() && status in setOf(
        "CAREGIVER_ASSIGNED",
        "CONFIRMED",
        "IN_PROGRESS",
        "COMPLETED"
    )

val PayrollRecord.outstandingBalance: Long
    get() = (netPayable - paidAmount).coerceAtLeast(0L)

object PayrollMath {
    fun computeNetPayable(
        dailyRate: Long,
        fullDays: Long,
        halfDays: Long,
        overtimeAmount: Long = 0L,
        incentives: Long = 0L,
        allowances: Long = 0L,
        deductions: Long = 0L
    ): Long {
        val base = (fullDays.coerceAtLeast(0L) * dailyRate.coerceAtLeast(0L)) +
            (halfDays.coerceAtLeast(0L) * (dailyRate.coerceAtLeast(0L) / 2L))
        return (base + overtimeAmount + incentives + allowances - deductions).coerceAtLeast(0L)
    }

    fun resolvePayrollStatus(
        currentStatus: String,
        netPayable: Long,
        paidAmount: Long
    ): String = when {
        paidAmount <= 0L -> if (currentStatus == "APPROVED") "APPROVED" else "DRAFT"
        netPayable > 0L && paidAmount >= netPayable -> "PAID"
        else -> "PARTIALLY_PAID"
    }
}

data class NurseMatchSuggestion(
    val nurse: CaregiverProfile,
    val matchScore: Int,
    val activeAssignmentsCount: Int,
    val reasons: List<String>
)

object WallpaperConstraints {
    const val MIN_RECOMMENDED = 5
    const val MAX_WALLPAPERS = 10
    const val MAX_IMAGE_BYTES = 10L * 1024L * 1024L // 10 MB
}

@Keep
@IgnoreExtraProperties
data class AppWallpaper(
    @DocumentId val id: String = "",
    val title: String = "",
    val imageUrl: String = "",
    val storagePath: String = "",
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    val uploadedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WallpaperUploadState(
    val inProgress: Boolean = false,
    val progress: Float = 0f,
    val statusLabel: String = "",
    val currentIndex: Int = 0,
    val totalCount: Int = 0
)



