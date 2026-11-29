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
    const val DEFAULT_UPI_ID = "healthyhomehealthcare@upi"
    const val DEFAULT_UPI_PAYEE = "Healthy Home Healthcare"
    const val BOOTSTRAPPED_ADMIN_EMAIL = "siddhubidh1@gmail.com"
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

    val indianStates = listOf(
        "Jharkhand", "Bihar", "West Bengal", "Odisha", "Uttar Pradesh",
        "Chhattisgarh", "Madhya Pradesh", "Delhi", "Maharashtra", "Karnataka",
        "Tamil Nadu", "Telangana", "Gujarat", "Rajasthan", "Punjab", "Assam"
    )

    val jharkhandDistricts = listOf(
        "Ranchi", "East Singhbhum (Jamshedpur)", "Dhanbad", "Bokaro", "Hazaribagh",
        "Deoghar", "Giridih", "Ramgarh", "Palamu", "Dumka", "Chaibasa", "Gumla",
        "Khunti", "Lohardaga", "Koderma", "Chatra", "Simdega", "Latehar"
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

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
    val serviceName: String = "",
    val serviceAddress: String = "",
    val mapsLink: String = "",
    val startDate: String = "",
    val preferredShift: String = "",
    val durationDays: Long = 1L,
    val medicalRequirements: String = "",
    val additionalInstructions: String = "",
    val status: String = "PENDING",
    val assignedNurseUid: String = "",
    val assignedNurseName: String = "",
    val assignedNurseCode: String = "",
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
    val nurseUid: String = "",
    val bookingId: String = "",
    val bookingCode: String = "",
    val patientName: String = "",
    val shiftDate: String = "",
    val checkInTime: String = "",
    val checkOutTime: String = "",
    val attendanceStatus: String = "CHECKED_IN",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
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
