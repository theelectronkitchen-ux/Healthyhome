package com.example

import com.example.data.auth.PhoneOtpValidator
import com.example.data.model.AppWallpaper
import com.example.data.model.AttendanceRecord
import com.example.data.model.CaregiverProfile
import com.example.data.model.CompanyDefaults
import com.example.data.model.CompanySettings
import com.example.data.model.DutyShiftType
import com.example.data.model.HealthcareCatalog
import com.example.ui.screens.AccountRoleAccessGuard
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
import com.example.data.model.DiscountEvalStatus
import com.example.data.model.DiscountType
import com.example.data.model.HealthcareService
import com.example.data.model.PendingServiceImageDraft
import com.example.data.model.ServiceBooking
import com.example.data.model.ServiceImageConstraints
import com.example.data.model.ServiceLifecycleStatus
import com.example.data.model.ServicePricingEngine
import com.example.data.model.ServicePricingModel
import com.example.data.util.DutyAttendancePolicyEngine
import com.example.data.util.InvoicePdfFormatter
import com.example.data.util.PaymentQrStorageHelper
import com.example.data.util.ProfilePictureStorageHelper
import com.example.data.util.ServiceImageStorageHelper
import com.example.data.util.UpiOutcomeStatus
import com.example.data.util.UpiPaymentHelper
import com.example.ui.components.GreetingPeriod
import com.example.ui.components.GreetingTimeHelper
import com.example.ui.components.ServiceImagePrefetcher
import com.example.ui.components.ServiceImageQuality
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

    @Test
    fun servicePricingModels_excludeHourlyAndSupportOnlyFixedDailyWeeklyMonthly() {
        val codes = ServicePricingModel.entries.map { it.code }
        assertEquals(listOf("FIXED", "DAILY", "WEEKLY", "MONTHLY"), codes)
        assertFalse(codes.any { it.contains("HOUR", ignoreCase = true) })
    }

    @Test
    fun servicePricingEngine_calculatesExclusiveGstDiscountsAndTravelIncludedAccurately() {
        val service = HealthcareService(
            id = "svc_1",
            serviceCode = "HHH-SV-100001",
            name = "Home Nursing Care",
            description = "Comprehensive 12-hour post-operative nursing care at home.",
            imageUrl = "https://firebasestorage.googleapis.com/v0/b/demo/o/services%2Fsvc_1%2Fimg.jpg?alt=media",
            imageStoragePath = "services/svc_1/img.jpg",
            fixedEnabled = true,
            fixedPrice = 950L,
            dailyEnabled = true,
            dailyPrice = 1200L,
            weeklyEnabled = true,
            weeklyPrice = 7500L,
            monthlyEnabled = true,
            monthlyPrice = 28000L,
            gstApplicable = true,
            gstRatePercent = 18.0,
            travelChargesIncluded = true,
            discountEnabled = true,
            discountType = DiscountType.PERCENTAGE,
            discountValue = 10.0,
            discountStartDate = "2026-01-01",
            discountEndDate = "2026-12-31",
            minBookingAmount = 2000L,
            maxDiscountAmount = 500L,
            couponCode = "CARE10",
            status = ServiceLifecycleStatus.PUBLISHED,
            active = true,
            pricingVersion = 3L
        )

        // Daily x3 = ₹3600 -> 10% discount with valid case-insensitive coupon = ₹360 -> Taxable ₹3240 -> GST 18% = ₹583 -> Final ₹3823
        val dailyQuote = ServicePricingEngine.calculateQuote(
            service = service,
            pricingModel = ServicePricingModel.DAILY,
            requestedQuantity = 3L,
            enteredCouponCode = "care10",
            todayIso = "2026-06-15"
        ).getOrThrow()
        assertEquals(3600L, dailyQuote.originalServiceAmount)
        assertEquals(DiscountEvalStatus.APPLIED, dailyQuote.discountStatus)
        assertEquals(360L, dailyQuote.discountAmount)
        assertEquals(3240L, dailyQuote.taxableAmount)
        assertEquals(583L, dailyQuote.gstAmount)
        assertEquals(3823L, dailyQuote.finalPayableAmount)
        assertTrue(dailyQuote.travelChargesIncluded)
        assertEquals(3L, dailyQuote.pricingVersion)

        // Monthly x1 = ₹28000 -> 10% = ₹2800, capped at maxDiscountAmount ₹500 -> Taxable ₹27500 -> GST 18% = ₹4950 -> Final ₹32450
        val monthlyQuote = ServicePricingEngine.calculateQuote(
            service = service,
            pricingModel = ServicePricingModel.MONTHLY,
            requestedQuantity = 1L,
            enteredCouponCode = "CARE10",
            todayIso = "2026-06-15"
        ).getOrThrow()
        assertEquals(500L, monthlyQuote.discountAmount)
        assertEquals(27500L, monthlyQuote.taxableAmount)
        assertEquals(4950L, monthlyQuote.gstAmount)
        assertEquals(32450L, monthlyQuote.finalPayableAmount)

        // Fixed x1 = ₹950 -> below minBookingAmount ₹2000 -> BELOW_MINIMUM, discount ₹0, GST 18% of 950 = ₹171 -> Final ₹1121
        val belowMin = ServicePricingEngine.calculateQuote(
            service = service,
            pricingModel = ServicePricingModel.FIXED,
            requestedQuantity = 5L, // FIXED always coerces to 1
            enteredCouponCode = "CARE10",
            todayIso = "2026-06-15"
        ).getOrThrow()
        assertEquals(1L, belowMin.quantity)
        assertEquals(DiscountEvalStatus.BELOW_MINIMUM, belowMin.discountStatus)
        assertEquals(0L, belowMin.discountAmount)
        assertEquals(171L, belowMin.gstAmount)
        assertEquals(1121L, belowMin.finalPayableAmount)

        // Missing or wrong coupon -> no discount applied
        assertEquals(
            DiscountEvalStatus.COUPON_REQUIRED,
            ServicePricingEngine.calculateQuote(service, ServicePricingModel.WEEKLY, 1L, "", "2026-06-15").getOrThrow().discountStatus
        )
        assertEquals(
            DiscountEvalStatus.INVALID_COUPON,
            ServicePricingEngine.calculateQuote(service, ServicePricingModel.WEEKLY, 1L, "WRONG", "2026-06-15").getOrThrow().discountStatus
        )

        // Expired or not-started discount windows
        assertEquals(
            DiscountEvalStatus.NOT_STARTED,
            ServicePricingEngine.calculateQuote(service, ServicePricingModel.WEEKLY, 1L, "CARE10", "2025-12-31").getOrThrow().discountStatus
        )
        assertEquals(
            DiscountEvalStatus.EXPIRED,
            ServicePricingEngine.calculateQuote(service, ServicePricingModel.WEEKLY, 1L, "CARE10", "2027-01-01").getOrThrow().discountStatus
        )

        // Flat discount exceeding original price clamps safely to ₹0 (never negative)
        val flatOver = service.copy(
            discountType = DiscountType.FLAT,
            discountValue = 5000.0,
            minBookingAmount = 0L,
            maxDiscountAmount = 0L,
            couponCode = "",
            discountStartDate = "",
            discountEndDate = ""
        )
        val clamped = ServicePricingEngine.calculateQuote(flatOver, ServicePricingModel.FIXED, 1L).getOrThrow()
        assertEquals(950L, clamped.discountAmount)
        assertEquals(0L, clamped.taxableAmount)
        assertEquals(0L, clamped.gstAmount)
        assertEquals(0L, clamped.finalPayableAmount)

        // Disabled pricing model returns failure
        val onlyFixed = service.copy(dailyEnabled = false)
        assertTrue(ServicePricingEngine.calculateQuote(onlyFixed, ServicePricingModel.DAILY, 1L).isFailure)
    }

    @Test
    fun serviceValidationAndImageFormatHelper_enforceMandatoryImageAndPricingRules() {
        val baseService = HealthcareService(
            id = "svc_2",
            serviceCode = "HHH-SV-200001",
            name = "Physiotherapy at Home",
            description = "Licensed home physiotherapist for ortho and post-stroke rehab.",
            fixedEnabled = true,
            fixedPrice = 700L,
            gstApplicable = true,
            gstRatePercent = 5.0,
            status = ServiceLifecycleStatus.DRAFT,
            active = false
        )

        // Draft without image is valid; publishing without image is blocked
        assertEquals(null, ServicePricingEngine.validateServiceDraft(baseService, hasPendingImage = false, requirePublishReady = false))
        assertTrue(ServicePricingEngine.validateServiceDraft(baseService, hasPendingImage = false, requirePublishReady = true) != null)
        assertEquals(null, ServicePricingEngine.validateServiceDraft(baseService, hasPendingImage = true, requirePublishReady = true))

        // Zero enabled pricing models rejected
        val noModels = baseService.copy(fixedEnabled = false, fixedPrice = 0L)
        assertTrue(ServicePricingEngine.validateServiceDraft(noModels, hasPendingImage = true, requirePublishReady = true) != null)

        // GST > 28% rejected
        val badGst = baseService.copy(gstRatePercent = 30.0)
        assertTrue(ServicePricingEngine.validateServiceDraft(badGst, hasPendingImage = true, requirePublishReady = true) != null)

        // hasPricingChanged detects price, GST, and discount edits
        assertFalse(ServicePricingEngine.hasPricingChanged(baseService, baseService.copy(name = "Updated Name")))
        assertTrue(ServicePricingEngine.hasPricingChanged(baseService, baseService.copy(fixedPrice = 800L)))
        assertTrue(ServicePricingEngine.hasPricingChanged(baseService, baseService.copy(gstRatePercent = 12.0)))
        assertTrue(ServicePricingEngine.hasPricingChanged(baseService, baseService.copy(discountEnabled = true, discountType = DiscountType.FLAT, discountValue = 100.0)))

        // Supported image formats: JPG, JPEG, PNG, WebP only
        assertTrue(ServiceImageStorageHelper.isSupportedFormat("image/jpeg", "care.jpg"))
        assertTrue(ServiceImageStorageHelper.isSupportedFormat("image/jpg", "care.JPEG"))
        assertTrue(ServiceImageStorageHelper.isSupportedFormat("image/png", "care.png"))
        assertTrue(ServiceImageStorageHelper.isSupportedFormat("image/webp", "care.webp"))
        assertTrue(ServiceImageStorageHelper.isSupportedFormat(null, "banner.WEBP"))
        assertFalse(ServiceImageStorageHelper.isSupportedFormat("image/gif", "anim.gif"))
        assertFalse(ServiceImageStorageHelper.isSupportedFormat("application/pdf", "brochure.pdf"))
        assertFalse(ServiceImageStorageHelper.isSupportedFormat("image/svg+xml", "icon.svg"))
        assertEquals(5L * 1024L * 1024L, ServiceImageConstraints.MAX_UPLOAD_BYTES)

        val d1 = PendingServiceImageDraft(byteArrayOf(1, 2, 3), "image/jpeg", "jpg", "a.jpg")
        val d2 = PendingServiceImageDraft(byteArrayOf(1, 2, 3), "image/jpeg", "jpg", "a.jpg")
        assertEquals(d1, d2)
    }

    @Test
    fun phoneOtpValidatorAndAdminPhones_formatMaskAndValidateCorrectly() {
        assertEquals("+918210426690", PhoneOtpValidator.toE164IndianPhone("8210426690"))
        assertEquals("+918210540780", PhoneOtpValidator.toE164IndianPhone("+91 82105-40780"))
        assertEquals(null, PhoneOtpValidator.toE164IndianPhone("1234567890"))
        assertEquals(null, PhoneOtpValidator.toE164IndianPhone("98765"))

        assertTrue(PhoneOtpValidator.isValidOtpCode("123456"))
        assertFalse(PhoneOtpValidator.isValidOtpCode("12345"))
        assertFalse(PhoneOtpValidator.isValidOtpCode(""))

        assertEquals("+91 ••••• •6690", PhoneOtpValidator.maskE164Phone("+918210426690"))
        assertTrue(CompanyDefaults.BOOTSTRAPPED_ADMIN_PHONES.contains("+918210426690"))
        assertTrue(CompanyDefaults.BOOTSTRAPPED_ADMIN_PHONES.contains("+918210540780"))
    }

    @Test
    fun accountRoleAccessGuard_enforcesStrictPatientAndNurseIsolation() {
        // Brand-new OTP user without any profile can start either registration
        assertEquals(
            AccountRoleAccessGuard.RoleDecision.StartPatientRegistration,
            AccountRoleAccessGuard.evaluateSelection("PATIENT", null, false, false, false)
        )
        assertEquals(
            AccountRoleAccessGuard.RoleDecision.StartNurseRegistration,
            AccountRoleAccessGuard.evaluateSelection("NURSE", null, false, false, false)
        )

        // Registered Patient can open Patient Portal, but is DENIED Nurse Portal
        assertEquals(
            AccountRoleAccessGuard.RoleDecision.OpenPatientPortal,
            AccountRoleAccessGuard.evaluateSelection("PATIENT", "PATIENT", true, true, false)
        )
        assertTrue(
            AccountRoleAccessGuard.evaluateSelection("NURSE", "PATIENT", true, true, false)
                is AccountRoleAccessGuard.RoleDecision.Denied
        )

        // Registered Nurse can open Nurse Portal, but is DENIED Patient Portal
        assertEquals(
            AccountRoleAccessGuard.RoleDecision.OpenNursePortal,
            AccountRoleAccessGuard.evaluateSelection("NURSE", "NURSE", true, false, true)
        )
        assertTrue(
            AccountRoleAccessGuard.evaluateSelection("PATIENT", "NURSE", true, false, true)
                is AccountRoleAccessGuard.RoleDecision.Denied
        )
    }

    @Test
    fun phoneOtpValidator_mapsMissingAppIdentifierWithSha256Diagnostics() {
        val raw = IllegalStateException(
            "This request is missing a valid app identifier, meaning that Play Integrity checks, and reCAPTCHA checks were unsuccessful."
        )
        val mapped = PhoneOtpValidator.mapPhoneAuthException(
            error = raw,
            installedSha256 = "7B:5E:59:3C"
        )
        assertTrue(mapped.contains("Play Integrity"))
        assertTrue(mapped.contains("SHA-256"))
        assertTrue(mapped.contains("7B:5E:59:3C"))
    }

    @Test
    fun invoicePdfFormatter_preservesHistoricalPricingAndNeverMarksUnverifiedAsPaid() {
        val paidBooking = ServiceBooking(
            id = "bk_101",
            bookingCode = "HHH-BK-101001",
            serviceName = "Home Nursing Care",
            pricingModel = "DAILY",
            unitPrice = 1200L,
            quantity = 3L,
            originalServiceAmount = 3600L,
            discount = 360L,
            discountCouponCode = "CARE10",
            taxableAmount = 3240L,
            gstApplicable = true,
            gstRatePercent = 18.0,
            gstAmount = 583L,
            finalAmount = 3823L,
            pricingVersion = 2L,
            paymentMethod = "UPI",
            paymentStatus = "PAID",
            upiReference = "412345678901"
        )

        assertEquals("INV-HHH-BK-101001", InvoicePdfFormatter.buildInvoiceNumber(paidBooking))
        assertEquals("HealthyHome_Invoice_HHH-BK-101001.pdf", InvoicePdfFormatter.buildInvoiceFileName(paidBooking))
        assertTrue(InvoicePdfFormatter.isVerifiedPaid(paidBooking))
        assertEquals("TAX INVOICE / RECEIPT", InvoicePdfFormatter.resolveInvoiceTitle(paidBooking))
        assertEquals("PAID (VERIFIED)", InvoicePdfFormatter.resolvePaymentStatusDisplay(paidBooking.paymentStatus))

        val snapshot = InvoicePdfFormatter.extractHistoricalPricing(paidBooking)
        assertEquals(3600L, snapshot.originalServiceAmount)
        assertEquals(360L, snapshot.discountAmount)
        assertEquals(3240L, snapshot.taxableAmount)
        assertTrue(snapshot.showGstRow)
        assertEquals(583L, snapshot.gstAmount)
        assertEquals(3823L, snapshot.finalPayableAmount)

        // Pending verification and unpaid bookings MUST NEVER produce a Paid Tax Invoice
        val pendingBooking = paidBooking.copy(paymentStatus = "PENDING_VERIFICATION")
        assertFalse(InvoicePdfFormatter.isVerifiedPaid(pendingBooking))
        assertEquals("PROFORMA INVOICE", InvoicePdfFormatter.resolveInvoiceTitle(pendingBooking))
        assertEquals("PENDING VERIFICATION (NOT PAID)", InvoicePdfFormatter.resolvePaymentStatusDisplay(pendingBooking.paymentStatus))

        val unpaidBooking = paidBooking.copy(paymentStatus = "UNPAID")
        assertFalse(InvoicePdfFormatter.isVerifiedPaid(unpaidBooking))
        assertEquals("PROFORMA INVOICE", InvoicePdfFormatter.resolveInvoiceTitle(unpaidBooking))
        assertEquals("UNPAID", InvoicePdfFormatter.resolvePaymentStatusDisplay(unpaidBooking.paymentStatus))
    }

    @Test
    fun upiPaymentHelper_validatesVpaSanitizesParamsAndParsesAllOutcomes() {
        assertTrue(UpiPaymentHelper.isValidUpiVpa("8210540780@ybl"))
        assertTrue(UpiPaymentHelper.isValidUpiVpa("healthy.home-care@okaxis"))
        assertFalse(UpiPaymentHelper.isValidUpiVpa("invalid-vpa"))
        assertFalse(UpiPaymentHelper.isValidUpiVpa(""))

        val ref1 = UpiPaymentHelper.generateAttemptTransactionRef("HHH-BK-100001", timestampMs = 1700000001234L)
        val ref2 = UpiPaymentHelper.generateAttemptTransactionRef("HHH-BK-100001", timestampMs = 1700000005678L)
        assertNotEquals(ref1, ref2)
        assertTrue(ref1.all { it.isLetterOrDigit() })
        assertTrue(ref1.length <= 35)

        assertEquals("Healthy Home Healthcare", UpiPaymentHelper.sanitizePayeeName("Healthy Home & Healthcare!"))
        assertEquals("1500.00", UpiPaymentHelper.formatAmountInr(1500L))

        val pending = UpiPaymentHelper.parseUpiResponseString("txnId=TXN99&Status=SUBMITTED&txnRef=HHHBK1")
        assertEquals("SUBMITTED", pending.status)
        assertEquals(UpiOutcomeStatus.PENDING, pending.outcomeStatus)

        val failed = UpiPaymentHelper.parseUpiResponseString("txnId=TXN100&responseCode=ZM&Status=FAILURE")
        assertEquals("FAILURE", failed.status)
        assertEquals(UpiOutcomeStatus.FAILURE, failed.outcomeStatus)

        val fakeSuccessWithBadCode = UpiPaymentHelper.parseUpiResponseString("txnId=TXN101&responseCode=U30&Status=SUCCESS")
        assertEquals("FAILURE", fakeSuccessWithBadCode.status)
        assertEquals(UpiOutcomeStatus.FAILURE, fakeSuccessWithBadCode.outcomeStatus)

        val userCancelled = UpiPaymentHelper.parseUpiResponseString("Status=USER_CANCELLED")
        assertEquals("CANCELLED", userCancelled.status)
        assertEquals(UpiOutcomeStatus.CANCELLED, userCancelled.outcomeStatus)
    }

    @Test
    fun serviceImagePrefetcher_separatesThumbnailAndFullCacheKeys() {
        val url = "https://firebasestorage.googleapis.com/v0/b/demo/o/services%2Fsvc_1%2Fhero.webp?alt=media"
        val thumbKey = ServiceImagePrefetcher.cacheKey(url, ServiceImageQuality.THUMBNAIL)
        val fullKey = ServiceImagePrefetcher.cacheKey(url, ServiceImageQuality.FULL)
        assertEquals(ServiceImagePrefetcher.thumbnailCacheKey(url), thumbKey)
        assertNotEquals(thumbKey, fullKey)
        assertTrue(thumbKey.endsWith("_thumb"))
        assertTrue(fullKey.endsWith("_full"))
    }

    @Test
    fun paymentQrStorageHelper_buildsAllowedStoragePathAndCompanySettingsDefaults() {
        val path = PaymentQrStorageHelper.buildStoragePath(1700000000000L)
        assertEquals("services/company_payment_qr/upi_qr_1700000000000.png", path)
        assertTrue(PaymentQrStorageHelper.isValidQrStoragePath(path))
        assertFalse(PaymentQrStorageHelper.isValidQrStoragePath("other/path.png"))

        val defaults = CompanySettings()
        assertEquals("", defaults.upiQrImageUrl)
        assertEquals("", defaults.upiQrStoragePath)
        assertEquals(CompanyDefaults.DEFAULT_UPI_ID, defaults.upiId)
    }

    @Test
    fun paymentProofValidation_allowsUtrOrScreenshotAndAlwaysAllowsCash() {
        // UPI with valid UTR only -> valid
        assertEquals(null, UpiPaymentHelper.validatePaymentProofInput("UPI", "412345678901", hasScreenshot = false))
        // UPI with payment screenshot only (empty UTR) -> valid
        assertEquals(null, UpiPaymentHelper.validatePaymentProofInput("UPI", "", hasScreenshot = true))
        // UPI with both UTR and screenshot -> valid
        assertEquals(null, UpiPaymentHelper.validatePaymentProofInput("UPI", "412345678901", hasScreenshot = true))
        // UPI with neither UTR nor screenshot -> rejected
        assertTrue(UpiPaymentHelper.validatePaymentProofInput("UPI", "", hasScreenshot = false) != null)
        // UPI with short invalid UTR and no screenshot -> rejected
        assertTrue(UpiPaymentHelper.validatePaymentProofInput("UPI", "123", hasScreenshot = false) != null)
        // Cash with empty UTR/screenshot -> valid
        assertEquals(null, UpiPaymentHelper.validatePaymentProofInput("CASH", "", hasScreenshot = false))
    }

    @Test
    fun gdaProfession_isPresentAlongsideLegacyGdsForBackwardCompatibility() {
        assertTrue(HealthcareCatalog.nurseProfessions.contains("GDA – Ground Duty Assistant"))
        assertTrue(HealthcareCatalog.nurseProfessions.contains("GDS (Ground Duty Staff)"))
        assertTrue(HealthcareCatalog.nurseProfessions.contains("ANM"))
        assertTrue(HealthcareCatalog.nurseProfessions.contains("GNM"))
    }

    @Test
    fun geofence100m_enforcesRadiusAndNeverClassifiesUnknownLocationAsConfirmedExit() {
        val patientLat = 23.401200
        val patientLng = 85.321400

        // Same point -> 0m -> INSIDE
        val inside0 = DutyAttendancePolicyEngine.evaluateGeofence(patientLat, patientLng, patientLat, patientLng)
        assertEquals(DutyAttendancePolicyEngine.GeofenceStatus.INSIDE, inside0.status)
        assertTrue(inside0.isInside)
        assertFalse(inside0.isConfirmedOutside)

        // ~50m north (~0.00045 deg lat) -> INSIDE 100m
        val inside50 = DutyAttendancePolicyEngine.evaluateGeofence(patientLat + 0.00045, patientLng, patientLat, patientLng)
        assertEquals(DutyAttendancePolicyEngine.GeofenceStatus.INSIDE, inside50.status)
        assertTrue((inside50.distanceMeters ?: 999.0) < 100.0)

        // ~180m north (~0.00162 deg lat) -> OUTSIDE 100m
        val outside180 = DutyAttendancePolicyEngine.evaluateGeofence(patientLat + 0.00162, patientLng, patientLat, patientLng)
        assertEquals(DutyAttendancePolicyEngine.GeofenceStatus.OUTSIDE, outside180.status)
        assertTrue(outside180.isConfirmedOutside)

        // Unknown / null nurse coordinates -> UNKNOWN_LOCATION (MUST NEVER be confirmed exit)
        val unknownNurse = DutyAttendancePolicyEngine.evaluateGeofence(null, null, patientLat, patientLng)
        assertEquals(DutyAttendancePolicyEngine.GeofenceStatus.UNKNOWN_LOCATION, unknownNurse.status)
        assertFalse(unknownNurse.isConfirmedOutside)

        // Unknown / null patient coordinates -> UNKNOWN_LOCATION
        val unknownPatient = DutyAttendancePolicyEngine.evaluateGeofence(patientLat, patientLng, null, null)
        assertEquals(DutyAttendancePolicyEngine.GeofenceStatus.UNKNOWN_LOCATION, unknownPatient.status)
        assertFalse(unknownPatient.isConfirmedOutside)
    }

    @Test
    fun twelveHourDutyPolicy_enforcesSixHourMinimumCombined15MinGraceAndNoEarlyOffset() {
        val min = 60_000L
        val hr = 60L * min
        val schedStart = 1_765_008_000_000L // Base 08:00
        val schedEnd = schedStart + 12 * hr  // 20:00

        // < 6 hours (5h 59m) -> ABSENT
        val absent = DutyAttendancePolicyEngine.evaluate12HourDuty(schedStart, schedEnd, schedStart, schedStart + 359 * min)
        assertEquals("ABSENT", absent.dayType)
        assertEquals(0L, absent.fullDaysCredit)
        assertEquals(0L, absent.halfDaysCredit)

        // Exactly 6 hours -> HALF_DAY
        val sixHours = DutyAttendancePolicyEngine.evaluate12HourDuty(schedStart, schedEnd, schedStart, schedStart + 360 * min)
        assertEquals("HALF_DAY", sixHours.dayType)
        assertEquals(1L, sixHours.halfDaysCredit)

        // 10 min late + 5 min early = 15 min combined grace, elapsed 11h 45m (705m) -> FULL_DAY
        val withinCombinedGrace = DutyAttendancePolicyEngine.evaluate12HourDuty(
            schedStart, schedEnd,
            schedStart + 10 * min,
            schedEnd - 5 * min
        )
        assertEquals("FULL_DAY", withinCombinedGrace.dayType)
        assertEquals(15L, withinCombinedGrace.combinedGraceUsedMinutes)
        assertEquals(1L, withinCombinedGrace.fullDaysCredit)

        // 10 min late + 6 min early = 16 min combined grace -> HALF_DAY
        val exceededCombinedGrace = DutyAttendancePolicyEngine.evaluate12HourDuty(
            schedStart, schedEnd,
            schedStart + 10 * min,
            schedEnd - 6 * min
        )
        assertEquals("HALF_DAY", exceededCombinedGrace.dayType)
        assertEquals(16L, exceededCombinedGrace.combinedGraceUsedMinutes)
        assertEquals(1L, exceededCombinedGrace.halfDaysCredit)

        // Early arrival by 20 min + early checkout by 20 min (elapsed = 12h 0m) -> MUST NOT offset -> HALF_DAY!
        val earlyArrivalNoOffset = DutyAttendancePolicyEngine.evaluate12HourDuty(
            schedStart, schedEnd,
            schedStart - 20 * min,
            schedEnd - 20 * min
        )
        assertEquals("HALF_DAY", earlyArrivalNoOffset.dayType)
        assertEquals(0L, earlyArrivalNoOffset.lateArrivalMinutes)
        assertEquals(20L, earlyArrivalNoOffset.earlyCheckoutMinutes)
        assertEquals(1L, earlyArrivalNoOffset.halfDaysCredit)
    }

    @Test
    fun twentyFourHourContinuousDutyPolicy_handlesMultiDayWithoutMidnightSplitOrGrace() {
        val min = 60_000L
        val hr = 60L * min
        val start = 1_765_008_000_000L // e.g., Dec 6, 08:00 AM

        // 10 hours (<12h) -> ABSENT + flagged for Admin review
        val tenH = DutyAttendancePolicyEngine.evaluate24HourContinuousDuty(start, start + 10 * hr)
        assertEquals("ABSENT", tenH.dayType)
        assertTrue(tenH.reviewFlagged)
        assertEquals(0L, tenH.fullDaysCredit)
        assertEquals(0L, tenH.halfDaysCredit)

        // 12 hours -> 0 Full + 1 Half
        val twelveH = DutyAttendancePolicyEngine.evaluate24HourContinuousDuty(start, start + 12 * hr)
        assertEquals("HALF_DAY", twelveH.dayType)
        assertEquals(0L, twelveH.fullDaysCredit)
        assertEquals(1L, twelveH.halfDaysCredit)

        // 23h 59m -> 0 Full + 1 Half (NO 15-min grace rule for 24h duty)
        val almost24 = DutyAttendancePolicyEngine.evaluate24HourContinuousDuty(start, start + (24 * 60 - 1) * min)
        assertEquals("HALF_DAY", almost24.dayType)
        assertEquals(0L, almost24.fullDaysCredit)
        assertEquals(1L, almost24.halfDaysCredit)

        // 24 hours -> 1 Full + 0 Half
        val exact24 = DutyAttendancePolicyEngine.evaluate24HourContinuousDuty(start, start + 24 * hr)
        assertEquals("FULL_DAY", exact24.dayType)
        assertEquals(1L, exact24.fullDaysCredit)
        assertEquals(0L, exact24.halfDaysCredit)

        // 36 hours -> 1 Full + 1 Half
        val hours36 = DutyAttendancePolicyEngine.evaluate24HourContinuousDuty(start, start + 36 * hr)
        assertEquals("FULL_DAY", hours36.dayType)
        assertEquals(1L, hours36.fullDaysCredit)
        assertEquals(1L, hours36.halfDaysCredit)

        // 48 hours -> 2 Full + 0 Half
        val hours48 = DutyAttendancePolicyEngine.evaluate24HourContinuousDuty(start, start + 48 * hr)
        assertEquals(2L, hours48.fullDaysCredit)
        assertEquals(0L, hours48.halfDaysCredit)

        // 96 hours (Dec 6 8AM -> Dec 10 8AM) -> 4 Full Days continuously
        val hours96 = DutyAttendancePolicyEngine.evaluate24HourContinuousDuty(start, start + 96 * hr)
        assertEquals("FULL_DAY", hours96.dayType)
        assertEquals(4L, hours96.fullDaysCredit)
        assertEquals(0L, hours96.halfDaysCredit)
    }

    @Test
    fun monthlyPayrollEngine_preservesHistoricalRatesDeduplicatesDutiesAndSeparatesApprovalFromPayment() {
        // Nurse rate was updated later to ₹1500/₹2500, but older record retains ₹1000/₹2000
        val nurseWithUpdatedRate = CaregiverProfile(
            userId = "nurse_1",
            dailyRate12Hour = 1500L,
            dailyRate24Hour = 2500L,
            halfDayRate = 750L,
            overtimeHourlyRate = 200L
        )
        // Unconfigured nurse MUST have 0 rates (no hardcoded default salaries)
        val unconfiguredRates = DutyAttendancePolicyEngine.resolveNurseRates(CaregiverProfile(userId = "nurse_new"))
        assertEquals(0L, unconfiguredRates.rate12Hour)
        assertEquals(0L, unconfiguredRates.rate24Hour)
        assertEquals(0L, unconfiguredRates.halfDayRate)
        assertEquals(0L, unconfiguredRates.overtimeHourlyRate)

        val records = listOf(
            // Duty 1: 12h Full Day at historical ₹1000 + 2h APPROVED overtime at ₹150/h = ₹1300 (unauthorized exit flagged, NOT auto-deducted!)
            AttendanceRecord(
                id = "att_1",
                dutyAssignmentId = "da_1",
                bookingId = "bk_1",
                shiftDate = "2026-12-02",
                dutyType = DutyShiftType.HOURS_12,
                dayType = "FULL_DAY",
                attendanceStatus = "CHECKED_OUT",
                checkInTime = "08:00",
                checkOutTime = "22:00",
                elapsedMinutes = 840L,
                fullDaysCredit = 1L,
                halfDaysCredit = 0L,
                overtimeApproved = true,
                approvedOvertimeMinutes = 120L,
                unauthorizedExitCount = 2L,
                appliedDailyRate12h = 1000L,
                appliedHalfDayRate = 500L,
                appliedOvertimeHourlyRate = 150L
            ),
            // Duplicate of Duty 1 (same dutyAssignmentId) -> MUST be deduplicated so nurse is NOT paid twice
            AttendanceRecord(
                id = "att_1_dup",
                dutyAssignmentId = "da_1",
                bookingId = "bk_1",
                shiftDate = "2026-12-02",
                dutyType = DutyShiftType.HOURS_12,
                dayType = "FULL_DAY",
                attendanceStatus = "CHECKED_OUT",
                checkInTime = "08:00",
                checkOutTime = "22:00",
                elapsedMinutes = 840L,
                fullDaysCredit = 1L,
                appliedDailyRate12h = 1000L,
                appliedOvertimeHourlyRate = 150L
            ),
            // Duty 2: 24h Continuous 36h (1 Full + 1 Half) at historical ₹2000 / ₹1000 half = ₹3000; unapproved OT ignored
            AttendanceRecord(
                id = "att_2",
                dutyAssignmentId = "da_2",
                bookingId = "bk_2",
                shiftDate = "2026-12-06",
                dutyType = DutyShiftType.HOURS_24,
                dayType = "FULL_DAY",
                attendanceStatus = "CHECKED_OUT",
                checkInTime = "08:00",
                checkOutTime = "20:00",
                elapsedMinutes = 2160L,
                fullDaysCredit = 1L,
                halfDaysCredit = 1L,
                overtimeApproved = false,
                approvedOvertimeMinutes = 180L,
                appliedDailyRate24h = 2000L,
                appliedHalfDayRate = 1000L,
                appliedOvertimeHourlyRate = 200L
            )
        )

        val summary = DutyAttendancePolicyEngine.computeMonthlyPayroll(
            periodMonth = "2026-12",
            records = records,
            nurse = nurseWithUpdatedRate,
            incentives = 200L,
            deductions = 100L
        )
        assertEquals(2, summary.deduplicatedRecordCount)
        assertEquals(1L, summary.duty12hFullDays)
        assertEquals(1L, summary.duty24hFullDays)
        assertEquals(1L, summary.duty24hHalfDays)
        assertEquals(4000L, summary.baseDutyEarnings) // ₹1000 + ₹2000 + ₹1000
        assertEquals(300L, summary.overtimeAmount)    // 2h * ₹150 (unapproved OT = 0)
        assertEquals(4400L, summary.netPayable)       // 4000 + 300 + 200 - 100 (exits NOT auto-deducted)
        assertEquals(2L, summary.flaggedUnauthorizedExits)

        // Approval != Paid separation
        assertEquals("APPROVED", DutyAttendancePolicyEngine.resolveStatusAfterApproval())
        assertEquals("APPROVED", DutyAttendancePolicyEngine.resolveStatusAfterManualPayment(4400L, 0L, locked = true))
        assertEquals("PARTIALLY_PAID", DutyAttendancePolicyEngine.resolveStatusAfterManualPayment(4400L, 2000L, locked = true))
        assertEquals("PAID", DutyAttendancePolicyEngine.resolveStatusAfterManualPayment(4400L, 4400L, locked = true))
    }
}
