package com.example

import com.example.data.model.AppWallpaper
import com.example.data.model.CaregiverProfile
import com.example.data.model.CompanyDefaults
import com.example.data.model.HealthcareCatalog
import com.example.data.model.PatientProfile
import com.example.data.model.PendingProfilePhotoDraft
import com.example.data.model.ProfileAccountStatus
import com.example.data.model.ProfilePhotoUploadState
import com.example.data.model.ProfilePictureConstraints
import com.example.data.model.UserProfile
import com.example.data.model.ValidationUtils
import com.example.data.model.WallpaperConstraints
import com.example.data.model.WallpaperUploadState
import com.example.data.model.effectiveAccountStatus
import com.example.data.util.ProfilePictureStorageHelper
import com.example.data.util.UpiPaymentHelper
import com.example.ui.components.GreetingPeriod
import com.example.ui.components.GreetingTimeHelper
import com.example.ui.components.WallpaperRotationLogic
import com.example.ui.components.calculateAgeFromIsoDate
import com.example.ui.components.matchesMobileQuery
import com.example.ui.components.normalizeMobileDigits
import com.example.ui.theme.BrandDarkBackground
import com.example.ui.theme.BrandDarkBorder
import com.example.ui.theme.BrandDarkSurface
import com.example.ui.theme.BrandDarkTextPrimary
import com.example.ui.theme.BrandDarkTextSecondary
import com.example.ui.theme.BrandLightBackground
import com.example.ui.theme.BrandLightSurface
import com.example.ui.theme.BrandLightTextPrimary
import com.example.ui.theme.BrandLightTextSecondary
import com.example.ui.theme.BrandLogoRed
import com.example.ui.theme.BrandMagentaPink
import com.example.ui.theme.BrandRoyalBlue
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun mobileValidation_acceptsValidIndianNumbers() {
        assertTrue(ValidationUtils.isValidIndianMobile("8210540780"))
        assertTrue(ValidationUtils.isValidIndianMobile("+91 8210540780"))
        assertFalse(ValidationUtils.isValidIndianMobile("12345"))
    }

    @Test
    fun pinCodeValidation_requiresSixDigits() {
        assertTrue(ValidationUtils.isValidPinCode("834008"))
        assertFalse(ValidationUtils.isValidPinCode("83400"))
        assertFalse(ValidationUtils.isValidPinCode("ABCDEF"))
    }

    @Test
    fun govIdValidationAndMasking_protectsSensitiveNumbers() {
        assertEquals(null, ValidationUtils.validateGovernmentId("Aadhaar Card", "123456789012"))
        assertTrue(ValidationUtils.validateGovernmentId("Aadhaar Card", "12345") != null)
        assertEquals(null, ValidationUtils.validateGovernmentId("PAN Card", "ABCDE1234F"))

        val masked = ValidationUtils.maskGovernmentId("123456789012")
        assertTrue(masked.endsWith("9012"))
        assertFalse(masked.contains("12345678"))

        val hash1 = ValidationUtils.hashGovernmentId("Aadhaar Card", "123456789012")
        val hash2 = ValidationUtils.hashGovernmentId("Aadhaar Card", "123456789012")
        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
        assertNotEquals("123456789012", hash1)
    }

    @Test
    fun generatedCodes_matchPrefixFormat() {
        val pt = ValidationUtils.generateCode("PT")
        val nr = ValidationUtils.generateCode("NR")
        val bk = ValidationUtils.generateCode("BK")
        assertTrue(pt.startsWith("HHH-PT-"))
        assertTrue(nr.startsWith("HHH-NR-"))
        assertTrue(bk.startsWith("HHH-BK-"))
    }

    @Test
    fun upiResponseParser_extractsStatusAndUtr() {
        val success = UpiPaymentHelper.parseUpiResponseString(
            "txnId=UPI123456&responseCode=00&ApprovalRefNo=412345678901&Status=SUCCESS&txnRef=HHH-BK-100001"
        )
        assertEquals("SUCCESS", success.status)
        assertEquals("412345678901", success.bestReference)

        val cancelled = UpiPaymentHelper.parseUpiResponseString("")
        assertEquals("CANCELLED", cancelled.status)
        assertEquals("", cancelled.bestReference)
    }

    @Test
    fun dropdownCatalogAndDobHelpers_workCorrectly() {
        assertEquals(0, HealthcareCatalog.parseExperienceYears("0 Years (Fresher)"))
        assertEquals(20, HealthcareCatalog.parseExperienceYears("20+ Years"))
        assertTrue(HealthcareCatalog.districtsForState("Jharkhand").contains("Ranchi"))
        val age = calculateAgeFromIsoDate("1995-05-15")
        assertTrue(age != null && age in 25..45)
    }

    @Test
    fun mobileLookupAndAdminEmails_workCorrectly() {
        assertEquals("8210540780", normalizeMobileDigits("+91 82105-40780"))
        assertTrue(matchesMobileQuery("821054", "+91 8210540780"))
        assertTrue(matchesMobileQuery("+918210540780", "8210540780"))
        assertFalse(matchesMobileQuery("99999", "8210540780"))
        assertTrue(CompanyDefaults.BOOTSTRAPPED_ADMIN_EMAILS.contains("siddhubidh1@gmail.com"))
        assertTrue(CompanyDefaults.BOOTSTRAPPED_ADMIN_EMAILS.contains("healthyhomehealthcare24@gmail.com"))
        assertTrue(CompanyDefaults.BOOTSTRAPPED_ADMIN_EMAILS.contains("healthyhomehelathcare24@gmail.com"))
    }

    @Test
    fun wallpaperConstraintsAndModel_enforceLimitsAndOrdering() {
        assertEquals(5, WallpaperConstraints.MIN_RECOMMENDED)
        assertEquals(10, WallpaperConstraints.MAX_WALLPAPERS)
        assertEquals(10L * 1024L * 1024L, WallpaperConstraints.MAX_IMAGE_BYTES)

        val defaultWallpaper = AppWallpaper(id = "wp_1", imageUrl = "https://firebasestorage.googleapis.com/v0/b/test/o/wp_1.jpg")
        assertTrue(defaultWallpaper.active)
        assertEquals(0, defaultWallpaper.sortOrder)

        val unordered = listOf(
            AppWallpaper(id = "wp_3", sortOrder = 2, active = true),
            AppWallpaper(id = "wp_1", sortOrder = 0, active = true),
            AppWallpaper(id = "wp_2", sortOrder = 1, active = false)
        )
        val ordered = unordered.sortedBy { it.sortOrder }
        assertEquals(listOf("wp_1", "wp_2", "wp_3"), ordered.map { it.id })

        val idleState = WallpaperUploadState()
        assertFalse(idleState.inProgress)
        assertEquals(0f, idleState.progress, 0.0001f)
    }

    @Test
    fun profilePictureFormatValidation_allowsOnlyJpgJpegPng() {
        assertTrue(ProfilePictureStorageHelper.isSupportedFormat("image/jpeg", "photo.jpg"))
        assertTrue(ProfilePictureStorageHelper.isSupportedFormat("image/jpg", "avatar.JPEG"))
        assertTrue(ProfilePictureStorageHelper.isSupportedFormat("image/png", "portrait.PNG"))
        assertTrue(ProfilePictureStorageHelper.isSupportedFormat(null, "nurse_pic.jpeg"))
        assertTrue(ProfilePictureStorageHelper.isSupportedFormat("image/png", null))

        assertFalse(ProfilePictureStorageHelper.isSupportedFormat("image/webp", "photo.webp"))
        assertFalse(ProfilePictureStorageHelper.isSupportedFormat("image/gif", "anim.gif"))
        assertFalse(ProfilePictureStorageHelper.isSupportedFormat("application/pdf", "id_card.pdf"))
        assertFalse(ProfilePictureStorageHelper.isSupportedFormat(null, "no_ext"))

        assertEquals(5L * 1024L * 1024L, ProfilePictureConstraints.MAX_IMAGE_BYTES)
        assertEquals(512, ProfilePictureConstraints.OUTPUT_DIMENSION_PX)

        val draftA = PendingProfilePhotoDraft(byteArrayOf(1, 2, 3), "image/jpeg", "jpg", "a.jpg")
        val draftB = PendingProfilePhotoDraft(byteArrayOf(1, 2, 3), "image/jpeg", "jpg", "a.jpg")
        val draftC = PendingProfilePhotoDraft(byteArrayOf(4, 5, 6), "image/png", "png", "c.png")
        assertEquals(draftA, draftB)
        assertNotEquals(draftA, draftC)

        val idleUpload = ProfilePhotoUploadState()
        assertFalse(idleUpload.inProgress)
        assertEquals(0f, idleUpload.progress, 0.0001f)
    }

    @Test
    fun profileAccountLifecycle_resolvesStatusesAndLegacySuspendedFallback() {
        val activeUser = UserProfile(id = "u1", userId = "u1", role = "PATIENT")
        assertEquals(ProfileAccountStatus.ACTIVE, activeUser.effectiveAccountStatus)

        val suspendedUser = UserProfile(id = "u2", userId = "u2", role = "PATIENT", accountStatus = ProfileAccountStatus.SUSPENDED)
        assertEquals(ProfileAccountStatus.SUSPENDED, suspendedUser.effectiveAccountStatus)

        val archivedPatient = PatientProfile(id = "p1", accountStatus = ProfileAccountStatus.ARCHIVED)
        assertEquals(ProfileAccountStatus.ARCHIVED, archivedPatient.effectiveAccountStatus)

        val deletedPatient = PatientProfile(id = "p2", accountStatus = ProfileAccountStatus.DELETED)
        assertEquals(ProfileAccountStatus.DELETED, deletedPatient.effectiveAccountStatus)

        val legacySuspendedNurse = CaregiverProfile(id = "n1", suspended = true, accountStatus = "")
        assertEquals(ProfileAccountStatus.SUSPENDED, legacySuspendedNurse.effectiveAccountStatus)

        val archivedNurse = CaregiverProfile(id = "n2", suspended = false, accountStatus = ProfileAccountStatus.ARCHIVED)
        assertEquals(ProfileAccountStatus.ARCHIVED, archivedNurse.effectiveAccountStatus)

        val deletedNurse = CaregiverProfile(id = "n3", suspended = true, accountStatus = ProfileAccountStatus.DELETED)
        assertEquals(ProfileAccountStatus.DELETED, deletedNurse.effectiveAccountStatus)

        assertEquals(
            setOf(
                ProfileAccountStatus.ACTIVE,
                ProfileAccountStatus.SUSPENDED,
                ProfileAccountStatus.ARCHIVED,
                ProfileAccountStatus.DELETED
            ),
            ProfileAccountStatus.all
        )
    }

    @Test
    fun dynamicTimeBasedGreetings_matchExactClockRangesForPatientAndNurse() {
        // 5:00 AM to 11:59 AM -> Good Morning
        assertEquals(GreetingPeriod.MORNING, GreetingTimeHelper.periodForHour(5))
        assertEquals(GreetingPeriod.MORNING, GreetingTimeHelper.periodForHour(11))
        assertEquals(
            "Good Morning, Chetan Kumar!",
            GreetingTimeHelper.formatGreeting(8, "Chetan Kumar", "Patient", isHindi = false)
        )
        assertEquals(
            "Good Morning, Anita Devi!",
            GreetingTimeHelper.formatGreeting(9, "Anita Devi", "Caregiver", isHindi = false)
        )

        // 12:00 PM to 4:59 PM -> Good Afternoon
        assertEquals(GreetingPeriod.AFTERNOON, GreetingTimeHelper.periodForHour(12))
        assertEquals(GreetingPeriod.AFTERNOON, GreetingTimeHelper.periodForHour(16))
        assertEquals(
            "Good Afternoon, Chetan Kumar!",
            GreetingTimeHelper.formatGreeting(14, "Chetan Kumar", "Patient", isHindi = false)
        )

        // 5:00 PM to 4:59 AM -> Good Evening
        assertEquals(GreetingPeriod.EVENING, GreetingTimeHelper.periodForHour(17))
        assertEquals(GreetingPeriod.EVENING, GreetingTimeHelper.periodForHour(23))
        assertEquals(GreetingPeriod.EVENING, GreetingTimeHelper.periodForHour(0))
        assertEquals(GreetingPeriod.EVENING, GreetingTimeHelper.periodForHour(4))
        assertEquals(
            "Good Evening, Anita Devi!",
            GreetingTimeHelper.formatGreeting(20, "Anita Devi", "Caregiver", isHindi = false)
        )
        assertEquals(
            "Good Evening, Patient!",
            GreetingTimeHelper.formatGreeting(2, "   ", "Patient", isHindi = false)
        )
        assertEquals(
            "सुप्रभात, चेतन कुमार!",
            GreetingTimeHelper.formatGreeting(7, "चेतन कुमार", "मरीज", isHindi = true)
        )
    }

    @Test
    fun wallpaperRotationLogic_handlesFiveActiveDeactivationSingleStaticAndEmptyFallback() {
        assertEquals(5_000L, WallpaperRotationLogic.DEFAULT_INTERVAL_MS)
        assertEquals(700, WallpaperRotationLogic.DEFAULT_SLIDE_DURATION_MS)

        val fiveActive = listOf(
            AppWallpaper(id = "w5", imageUrl = "https://cdn/5.jpg", sortOrder = 4, active = true),
            AppWallpaper(id = "w1", imageUrl = "https://cdn/1.jpg", sortOrder = 0, active = true),
            AppWallpaper(id = "w3", imageUrl = "https://cdn/3.jpg", sortOrder = 2, active = true),
            AppWallpaper(id = "w2", imageUrl = "https://cdn/2.jpg", sortOrder = 1, active = true),
            AppWallpaper(id = "w4", imageUrl = "https://cdn/4.jpg", sortOrder = 3, active = true)
        )
        val filteredFive = WallpaperRotationLogic.filterActiveWallpapers(fiveActive)
        assertEquals(listOf("w1", "w2", "w3", "w4", "w5"), filteredFive.map { it.id })
        assertTrue(WallpaperRotationLogic.shouldAnimate(filteredFive.size))

        // Infinite loop wrap-around 0 -> 1 -> 2 -> 3 -> 4 -> 0
        assertEquals(1, WallpaperRotationLogic.nextIndex(0, 5))
        assertEquals(4, WallpaperRotationLogic.nextIndex(3, 5))
        assertEquals(0, WallpaperRotationLogic.nextIndex(4, 5))

        // Deactivating one wallpaper removes it from rotation
        val withOneDeactivated = fiveActive.map { if (it.id == "w3") it.copy(active = false) else it }
        val filteredFour = WallpaperRotationLogic.filterActiveWallpapers(withOneDeactivated)
        assertEquals(listOf("w1", "w2", "w4", "w5"), filteredFour.map { it.id })

        // Failed URL is skipped gracefully
        val withFailed = WallpaperRotationLogic.filterActiveWallpapers(fiveActive, failedUrls = setOf("https://cdn/2.jpg"))
        assertEquals(listOf("w1", "w3", "w4", "w5"), withFailed.map { it.id })

        // Single active wallpaper -> static display without sliding
        assertFalse(WallpaperRotationLogic.shouldAnimate(1))
        assertEquals(0, WallpaperRotationLogic.nextIndex(0, 1))

        // No active wallpapers -> default fallback banner without animation
        val noneActive = fiveActive.map { it.copy(active = false) }
        assertTrue(WallpaperRotationLogic.filterActiveWallpapers(noneActive).isEmpty())
        assertFalse(WallpaperRotationLogic.shouldAnimate(0))
    }

    @Test
    fun themeModeAndOfficialBrandPalette_resolveCorrectly() {
        // Persistence key round-trips & safe fallback to SYSTEM
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("SYSTEM"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("invalid"))

        // Effective dark-mode resolution across Light / Dark / System Default
        assertFalse(ThemeMode.resolveDarkTheme(ThemeMode.LIGHT, systemInDarkTheme = true))
        assertFalse(ThemeMode.resolveDarkTheme(ThemeMode.LIGHT, systemInDarkTheme = false))
        assertTrue(ThemeMode.resolveDarkTheme(ThemeMode.DARK, systemInDarkTheme = false))
        assertTrue(ThemeMode.resolveDarkTheme(ThemeMode.DARK, systemInDarkTheme = true))
        assertFalse(ThemeMode.resolveDarkTheme(ThemeMode.SYSTEM, systemInDarkTheme = false))
        assertTrue(ThemeMode.resolveDarkTheme(ThemeMode.SYSTEM, systemInDarkTheme = true))

        // Official Healthy Home Healthcare brand hex tokens
        assertEquals(0xFF0876C9.toInt(), BrandRoyalBlue.value.shr(32).toInt())
        assertEquals(0xFFE60073.toInt(), BrandMagentaPink.value.shr(32).toInt())
        assertEquals(0xFFE92318.toInt(), BrandLogoRed.value.shr(32).toInt())
        assertEquals(0xFFF5F8FC.toInt(), BrandLightBackground.value.shr(32).toInt())
        assertEquals(0xFFFFFFFF.toInt(), BrandLightSurface.value.shr(32).toInt())
        assertEquals(0xFF172B43.toInt(), BrandLightTextPrimary.value.shr(32).toInt())
        assertEquals(0xFF718096.toInt(), BrandLightTextSecondary.value.shr(32).toInt())
        assertEquals(0xFF101722.toInt(), BrandDarkBackground.value.shr(32).toInt())
        assertEquals(0xFF1C2938.toInt(), BrandDarkSurface.value.shr(32).toInt())
        assertEquals(0xFFF4F7FC.toInt(), BrandDarkTextPrimary.value.shr(32).toInt())
        assertEquals(0xFFAAB8C8.toInt(), BrandDarkTextSecondary.value.shr(32).toInt())
        assertEquals(0xFF344457.toInt(), BrandDarkBorder.value.shr(32).toInt())
    }
}
