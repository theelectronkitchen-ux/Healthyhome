package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Supported healthcare service pricing models.
 * Hourly pricing is intentionally excluded from the system.
 */
enum class ServicePricingModel(
    val code: String,
    val labelEn: String,
    val labelHi: String,
    val unitSingularEn: String,
    val unitPluralEn: String,
    val unitHi: String
) {
    FIXED("FIXED", "Fixed Price", "निश्चित शुल्क", "visit", "visits", "विज़िट"),
    DAILY("DAILY", "Daily Price", "दैनिक शुल्क", "day", "days", "दिन"),
    WEEKLY("WEEKLY", "Weekly Price", "साप्ताहिक शुल्क", "week", "weeks", "सप्ताह"),
    MONTHLY("MONTHLY", "Monthly Price", "मासिक शुल्क", "month", "months", "माह");

    companion object {
        fun fromCode(raw: String?): ServicePricingModel =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: DAILY
    }
}

object ServiceLifecycleStatus {
    const val DRAFT = "DRAFT"
    const val PUBLISHED = "PUBLISHED"
    const val INACTIVE = "INACTIVE"
    const val ARCHIVED = "ARCHIVED"

    val all = setOf(DRAFT, PUBLISHED, INACTIVE, ARCHIVED)
}

object DiscountType {
    const val NONE = "NONE"
    const val PERCENTAGE = "PERCENTAGE"
    const val FLAT = "FLAT"

    val all = setOf(NONE, PERCENTAGE, FLAT)
}

object ServiceImageConstraints {
    val ALLOWED_MIME_TYPES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
    val ALLOWED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
    const val MAX_RAW_INPUT_BYTES = 10L * 1024L * 1024L // 10 MB raw upload ceiling before resize
    const val MAX_UPLOAD_BYTES = 5L * 1024L * 1024L // 5 MB final Storage object cap
    const val MAX_WIDTH_PX = 1280
    const val MAX_HEIGHT_PX = 960
}

data class PendingServiceImageDraft(
    val bytes: ByteArray,
    val mimeType: String,
    val extension: String,
    val fileName: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PendingServiceImageDraft) return false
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

data class ServiceImageUploadState(
    val inProgress: Boolean = false,
    val progress: Float = 0f,
    val statusLabel: String = ""
)

@Keep
@IgnoreExtraProperties
data class HealthcareService(
    @DocumentId val id: String = "",
    val serviceCode: String = "",
    val name: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val imageStoragePath: String = "",
    val imageFileName: String = "",
    val imageFileSizeBytes: Long = 0L,
    val fixedEnabled: Boolean = false,
    val fixedPrice: Long = 0L,
    val dailyEnabled: Boolean = false,
    val dailyPrice: Long = 0L,
    val weeklyEnabled: Boolean = false,
    val weeklyPrice: Long = 0L,
    val monthlyEnabled: Boolean = false,
    val monthlyPrice: Long = 0L,
    val gstApplicable: Boolean = false,
    val gstRatePercent: Double = 0.0,
    val gstLabel: String = "",
    val travelChargesIncluded: Boolean = true,
    val discountEnabled: Boolean = false,
    val discountType: String = DiscountType.NONE,
    val discountValue: Double = 0.0,
    val discountStartDate: String = "",
    val discountEndDate: String = "",
    val minBookingAmount: Long = 0L,
    val maxDiscountAmount: Long = 0L,
    val couponCode: String = "",
    val status: String = ServiceLifecycleStatus.DRAFT,
    val active: Boolean = false,
    val pricingVersion: Long = 1L,
    val currency: String = "INR",
    val createdByUid: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun enabledPricingModels(): List<ServicePricingModel> = buildList {
        if (fixedEnabled) add(ServicePricingModel.FIXED)
        if (dailyEnabled) add(ServicePricingModel.DAILY)
        if (weeklyEnabled) add(ServicePricingModel.WEEKLY)
        if (monthlyEnabled) add(ServicePricingModel.MONTHLY)
    }

    fun priceFor(model: ServicePricingModel): Long? = when (model) {
        ServicePricingModel.FIXED -> if (fixedEnabled) fixedPrice else null
        ServicePricingModel.DAILY -> if (dailyEnabled) dailyPrice else null
        ServicePricingModel.WEEKLY -> if (weeklyEnabled) weeklyPrice else null
        ServicePricingModel.MONTHLY -> if (monthlyEnabled) monthlyPrice else null
    }

    fun lowestDisplayPrice(): Pair<ServicePricingModel, Long>? =
        enabledPricingModels()
            .mapNotNull { model -> priceFor(model)?.let { model to it } }
            .minByOrNull { it.second }

    fun isCustomerBookable(): Boolean =
        status == ServiceLifecycleStatus.PUBLISHED && active && enabledPricingModels().isNotEmpty()
}

@Keep
@IgnoreExtraProperties
data class ServicePriceHistory(
    @DocumentId val id: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val oldPricingSummary: String = "",
    val newPricingSummary: String = "",
    val oldFixedPrice: Long = 0L,
    val oldDailyPrice: Long = 0L,
    val oldWeeklyPrice: Long = 0L,
    val oldMonthlyPrice: Long = 0L,
    val newFixedPrice: Long = 0L,
    val newDailyPrice: Long = 0L,
    val newWeeklyPrice: Long = 0L,
    val newMonthlyPrice: Long = 0L,
    val oldGstRatePercent: Double = 0.0,
    val newGstRatePercent: Double = 0.0,
    val oldDiscountSummary: String = "",
    val newDiscountSummary: String = "",
    val changedByAdminUid: String = "",
    val changedByAdminEmail: String = "",
    val changeReason: String = "",
    val pricingVersion: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class DiscountEvalStatus {
    NONE,
    APPLIED,
    COUPON_REQUIRED,
    INVALID_COUPON,
    NOT_STARTED,
    EXPIRED,
    BELOW_MINIMUM
}

data class ServicePricingQuote(
    val serviceId: String,
    val serviceName: String,
    val serviceImageUrl: String,
    val pricingModel: ServicePricingModel,
    val unitPrice: Long,
    val quantity: Long,
    val effectiveDurationDays: Long,
    val originalServiceAmount: Long,
    val discountStatus: DiscountEvalStatus,
    val discountType: String,
    val discountValue: Double,
    val discountCouponCode: String,
    val discountAmount: Long,
    val taxableAmount: Long,
    val gstApplicable: Boolean,
    val gstRatePercent: Double,
    val gstAmount: Long,
    val travelChargesIncluded: Boolean,
    val finalPayableAmount: Long,
    val currency: String,
    val pricingVersion: Long
)

object ServicePricingEngine {

    private val isoDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /**
     * Validates an Admin service draft prior to saving or publishing.
     * Enforces mandatory professional image on publish/active, at least one non-hourly
     * pricing model, valid exclusive GST rate, and valid service-specific discount rules.
     */
    fun validateServiceDraft(
        service: HealthcareService,
        hasPendingImage: Boolean,
        requirePublishReady: Boolean
    ): String? {
        if (service.name.trim().length < 2) {
            return "Service name is required (minimum 2 characters)."
        }
        if (service.name.trim().length > 100) {
            return "Service name must be 100 characters or fewer."
        }
        if (service.description.trim().length < 10) {
            return "Service description is required (minimum 10 characters)."
        }
        if (service.description.trim().length > 1000) {
            return "Service description must be 1000 characters or fewer."
        }

        val hasValidImage = hasPendingImage || service.imageUrl.trim().startsWith("https://")
        if ((requirePublishReady || service.active || service.status == ServiceLifecycleStatus.PUBLISHED) && !hasValidImage) {
            return "A professional service image is mandatory before publishing or activating a service."
        }

        val enabledModels = service.enabledPricingModels()
        if (enabledModels.isEmpty()) {
            return "Enable at least one pricing model (Fixed, Daily, Weekly, or Monthly)."
        }
        if (service.fixedEnabled && service.fixedPrice <= 0L) {
            return "Fixed Price must be greater than ₹0 when enabled."
        }
        if (service.dailyEnabled && service.dailyPrice <= 0L) {
            return "Daily Price must be greater than ₹0 when enabled."
        }
        if (service.weeklyEnabled && service.weeklyPrice <= 0L) {
            return "Weekly Price must be greater than ₹0 when enabled."
        }
        if (service.monthlyEnabled && service.monthlyPrice <= 0L) {
            return "Monthly Price must be greater than ₹0 when enabled."
        }
        if (service.fixedPrice < 0L || service.dailyPrice < 0L || service.weeklyPrice < 0L || service.monthlyPrice < 0L) {
            return "Prices cannot be negative."
        }

        if (service.gstApplicable) {
            if (service.gstRatePercent < 0.0 || service.gstRatePercent > 28.0) {
                return "Configured GST rate must be between 0% and 28%."
            }
        }

        if (service.discountEnabled) {
            if (service.discountType !in setOf(DiscountType.PERCENTAGE, DiscountType.FLAT)) {
                return "Select Percentage or Flat Amount discount type."
            }
            if (service.discountValue <= 0.0) {
                return "Discount value must be greater than 0."
            }
            if (service.discountType == DiscountType.PERCENTAGE && service.discountValue > 100.0) {
                return "Percentage discount cannot exceed 100%."
            }
            if (service.minBookingAmount < 0L || service.maxDiscountAmount < 0L) {
                return "Minimum booking amount and maximum discount cap cannot be negative."
            }
            val start = service.discountStartDate.trim()
            val end = service.discountEndDate.trim()
            if (start.isNotEmpty() && !isoDateRegex.matches(start)) {
                return "Discount start date must be in YYYY-MM-DD format."
            }
            if (end.isNotEmpty() && !isoDateRegex.matches(end)) {
                return "Discount end date must be in YYYY-MM-DD format."
            }
            if (start.isNotEmpty() && end.isNotEmpty() && start > end) {
                return "Discount end date must be on or after the start date."
            }
        }

        return null
    }

    /**
     * Authoritative pure pricing engine for both Customer Portal preview and immutable booking snapshots.
     *
     * Exclusive GST formula:
     *   Taxable Service Amount = Original Service Amount - Applicable Discount
     *   GST Amount = round(Taxable Service Amount * Configured GST Rate / 100)
     *   Final Payable Amount = Taxable Service Amount + GST Amount
     *
     * Travel charges are ALWAYS included (₹0 added separately).
     */
    fun calculateQuote(
        service: HealthcareService,
        pricingModel: ServicePricingModel,
        requestedQuantity: Long,
        enteredCouponCode: String = "",
        todayIso: String = todayIsoDate()
    ): Result<ServicePricingQuote> {
        val unitPrice = service.priceFor(pricingModel)
            ?: return Result.failure(
                IllegalArgumentException("${pricingModel.labelEn} is not enabled for ${service.name}.")
            )
        if (unitPrice < 0L) {
            return Result.failure(IllegalArgumentException("Invalid service price configured."))
        }

        val effectiveQty = when (pricingModel) {
            ServicePricingModel.FIXED -> 1L
            ServicePricingModel.DAILY -> requestedQuantity.coerceIn(1L, 365L)
            ServicePricingModel.WEEKLY -> requestedQuantity.coerceIn(1L, 52L)
            ServicePricingModel.MONTHLY -> requestedQuantity.coerceIn(1L, 12L)
        }
        val effectiveDays = when (pricingModel) {
            ServicePricingModel.FIXED -> 1L
            ServicePricingModel.DAILY -> effectiveQty
            ServicePricingModel.WEEKLY -> (effectiveQty * 7L).coerceIn(1L, 365L)
            ServicePricingModel.MONTHLY -> (effectiveQty * 30L).coerceIn(1L, 365L)
        }

        val originalAmount = (unitPrice * effectiveQty).coerceAtLeast(0L)

        // Evaluate strictly service-specific discount without stacking
        var discountStatus = DiscountEvalStatus.NONE
        var appliedDiscountType = DiscountType.NONE
        var appliedDiscountValue = 0.0
        var appliedCoupon = ""
        var discountAmount = 0L

        if (service.discountEnabled &&
            service.discountType in setOf(DiscountType.PERCENTAGE, DiscountType.FLAT) &&
            service.discountValue > 0.0
        ) {
            val start = service.discountStartDate.trim()
            val end = service.discountEndDate.trim()
            val requiredCoupon = service.couponCode.trim()
            val providedCoupon = enteredCouponCode.trim()

            when {
                start.isNotEmpty() && isoDateRegex.matches(start) && todayIso < start -> {
                    discountStatus = DiscountEvalStatus.NOT_STARTED
                }
                end.isNotEmpty() && isoDateRegex.matches(end) && todayIso > end -> {
                    discountStatus = DiscountEvalStatus.EXPIRED
                }
                requiredCoupon.isNotEmpty() && providedCoupon.isEmpty() -> {
                    discountStatus = DiscountEvalStatus.COUPON_REQUIRED
                }
                requiredCoupon.isNotEmpty() && !requiredCoupon.equals(providedCoupon, ignoreCase = true) -> {
                    discountStatus = DiscountEvalStatus.INVALID_COUPON
                }
                service.minBookingAmount > 0L && originalAmount < service.minBookingAmount -> {
                    discountStatus = DiscountEvalStatus.BELOW_MINIMUM
                }
                else -> {
                    val rawDiscount = when (service.discountType) {
                        DiscountType.PERCENTAGE -> {
                            val clampedPct = service.discountValue.coerceIn(0.0, 100.0)
                            (originalAmount * clampedPct / 100.0).roundToLong()
                        }
                        DiscountType.FLAT -> {
                            service.discountValue.roundToLong().coerceAtLeast(0L)
                        }
                        else -> 0L
                    }
                    val cappedByMax = if (service.maxDiscountAmount > 0L) {
                        minOf(rawDiscount, service.maxDiscountAmount)
                    } else {
                        rawDiscount
                    }
                    discountAmount = cappedByMax.coerceIn(0L, originalAmount)
                    if (discountAmount > 0L) {
                        discountStatus = DiscountEvalStatus.APPLIED
                        appliedDiscountType = service.discountType
                        appliedDiscountValue = service.discountValue
                        appliedCoupon = requiredCoupon
                    }
                }
            }
        }

        val taxableAmount = (originalAmount - discountAmount).coerceAtLeast(0L)
        val effectiveGstRate = if (service.gstApplicable) service.gstRatePercent.coerceIn(0.0, 28.0) else 0.0
        val gstAmount = if (service.gstApplicable && effectiveGstRate > 0.0) {
            (taxableAmount * effectiveGstRate / 100.0).roundToLong().coerceAtLeast(0L)
        } else {
            0L
        }
        val finalPayable = taxableAmount + gstAmount

        return Result.success(
            ServicePricingQuote(
                serviceId = service.id,
                serviceName = service.name,
                serviceImageUrl = service.imageUrl,
                pricingModel = pricingModel,
                unitPrice = unitPrice,
                quantity = effectiveQty,
                effectiveDurationDays = effectiveDays,
                originalServiceAmount = originalAmount,
                discountStatus = discountStatus,
                discountType = appliedDiscountType,
                discountValue = appliedDiscountValue,
                discountCouponCode = appliedCoupon,
                discountAmount = discountAmount,
                taxableAmount = taxableAmount,
                gstApplicable = service.gstApplicable,
                gstRatePercent = effectiveGstRate,
                gstAmount = gstAmount,
                travelChargesIncluded = true,
                finalPayableAmount = finalPayable,
                currency = service.currency.ifBlank { "INR" },
                pricingVersion = service.pricingVersion.coerceAtLeast(1L)
            )
        )
    }

    fun formatPricingSummary(service: HealthcareService): String {
        val parts = buildList {
            if (service.fixedEnabled) add("Fixed ₹${service.fixedPrice}")
            if (service.dailyEnabled) add("Daily ₹${service.dailyPrice}")
            if (service.weeklyEnabled) add("Weekly ₹${service.weeklyPrice}")
            if (service.monthlyEnabled) add("Monthly ₹${service.monthlyPrice}")
        }
        val gstPart = if (service.gstApplicable && service.gstRatePercent > 0.0) {
            "GST ${formatRate(service.gstRatePercent)}% Excl."
        } else {
            "GST 0%"
        }
        return (parts.joinToString(" | ").ifBlank { "No prices" }) + " • $gstPart"
    }

    fun formatDiscountSummary(service: HealthcareService): String {
        if (!service.discountEnabled || service.discountType == DiscountType.NONE || service.discountValue <= 0.0) {
            return "No Offer"
        }
        val base = when (service.discountType) {
            DiscountType.PERCENTAGE -> "${formatRate(service.discountValue)}% OFF"
            DiscountType.FLAT -> "₹${service.discountValue.roundToLong()} OFF"
            else -> "No Offer"
        }
        val coupon = service.couponCode.trim().takeIf { it.isNotEmpty() }?.let { " (Code: $it)" }.orEmpty()
        return "$base$coupon"
    }

    fun hasPricingChanged(old: HealthcareService, updated: HealthcareService): Boolean =
        old.fixedEnabled != updated.fixedEnabled ||
            old.fixedPrice != updated.fixedPrice ||
            old.dailyEnabled != updated.dailyEnabled ||
            old.dailyPrice != updated.dailyPrice ||
            old.weeklyEnabled != updated.weeklyEnabled ||
            old.weeklyPrice != updated.weeklyPrice ||
            old.monthlyEnabled != updated.monthlyEnabled ||
            old.monthlyPrice != updated.monthlyPrice ||
            old.gstApplicable != updated.gstApplicable ||
            old.gstRatePercent != updated.gstRatePercent ||
            old.discountEnabled != updated.discountEnabled ||
            old.discountType != updated.discountType ||
            old.discountValue != updated.discountValue ||
            old.discountStartDate != updated.discountStartDate ||
            old.discountEndDate != updated.discountEndDate ||
            old.minBookingAmount != updated.minBookingAmount ||
            old.maxDiscountAmount != updated.maxDiscountAmount ||
            old.couponCode != updated.couponCode

    fun formatRate(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString()
        else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}
