package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.model.CompanySettings
import com.example.data.model.DiscountEvalStatus
import com.example.data.model.DiscountType
import com.example.data.model.HealthcareService
import com.example.data.model.ServiceBooking
import com.example.data.model.ServicePricingEngine
import com.example.data.model.ServicePricingModel
import com.example.data.model.ServicePricingQuote
import com.example.i18n.appStrings
import com.example.ui.theme.HealthyHomeThemeTokens
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Aspect-ratio-preserving service banner image that supports both remote Firebase Storage URLs
 * and local unsaved byte previews (before upload) without cropping distortion.
 */
@Composable
fun ServiceImageBanner(
    imageUrl: String,
    serviceName: String,
    modifier: Modifier = Modifier,
    localPreviewBytes: ByteArray? = null,
    aspectRatio: Float = 16f / 9f
) {
    val context = LocalContext.current
    val decodedPreview = remember(localPreviewBytes) {
        localPreviewBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            decodedPreview != null -> {
                Image(
                    bitmap = decodedPreview,
                    contentDescription = "$serviceName preview image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            imageUrl.isNotBlank() -> {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "$serviceName image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        ServiceImageFallback(serviceName = serviceName)
                    },
                    error = {
                        ServiceImageFallback(serviceName = serviceName)
                    }
                )
            }
            else -> {
                ServiceImageFallback(serviceName = serviceName)
            }
        }
    }
}

@Composable
private fun ServiceImageFallback(serviceName: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(16.dp)
    ) {
        Icon(
            imageVector = Icons.Default.MedicalServices,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = serviceName.ifBlank { "Healthcare Service" },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Customer-facing dynamic service card (also reused inside Admin Customer Preview).
 * Strictly displays non-hourly pricing options (Fixed, Daily, Weekly, Monthly),
 * exclusive GST indicator, active service-specific offer badge, and "Travel Charges Included".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerServiceCatalogCard(
    service: HealthcareService,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    localPreviewBytes: ByteArray? = null,
    isPreview: Boolean = false
) {
    val s = appStrings()
    val ext = HealthyHomeThemeTokens.colors
    val enabledModels = remember(service) { service.enabledPricingModels() }
    val today = remember { ServicePricingEngine.todayIsoDate() }
    val hasLiveOffer = remember(service, today) {
        service.discountEnabled &&
            service.discountValue > 0.0 &&
            service.discountType in setOf(DiscountType.PERCENTAGE, DiscountType.FLAT) &&
            (service.discountStartDate.isBlank() || today >= service.discountStartDate) &&
            (service.discountEndDate.isBlank() || today <= service.discountEndDate)
    }

    Card(
        onClick = onSelect,
        shape = AppCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("customer_service_card_${service.id.ifBlank { "preview" }}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.padding(10.dp)) {
                ServiceImageBanner(
                    imageUrl = service.imageUrl,
                    serviceName = service.name,
                    localPreviewBytes = localPreviewBytes
                )
                if (hasLiveOffer) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalOffer,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = ServicePricingEngine.formatDiscountSummary(service),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = service.name.ifBlank { s.t("Untitled Service", "बिना नाम की सेवा") },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (service.description.isNotBlank()) {
                    Text(
                        text = service.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Enabled Pricing Models (NO HOURLY)
                if (enabledModels.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        enabledModels.forEach { model ->
                            val rate = service.priceFor(model) ?: 0L
                            val unitSuffix = when (model) {
                                ServicePricingModel.FIXED -> s.t("Fixed", "निश्चित")
                                ServicePricingModel.DAILY -> s.t("/day", "/दिन")
                                ServicePricingModel.WEEKLY -> s.t("/week", "/सप्ताह")
                                ServicePricingModel.MONTHLY -> s.t("/month", "/माह")
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            ) {
                                Text(
                                    text = "₹$rate $unitSuffix",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Travel Included & GST Note
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ext.statusVerifiedBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = ext.statusVerifiedFg,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = s.t("Travel Charges Included", "यात्रा शुल्क शामिल"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ext.statusVerifiedFg
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        val gstText = if (service.gstApplicable && service.gstRatePercent > 0.0) {
                            s.t(
                                "+ ${ServicePricingEngine.formatRate(service.gstRatePercent)}% GST (Exclusive)",
                                "+ ${ServicePricingEngine.formatRate(service.gstRatePercent)}% GST (अतिरिक्त)"
                            )
                        } else {
                            s.t("GST: 0% (Not Applicable)", "GST: 0% (लागू नहीं)")
                        }
                        Text(
                            text = gstText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                if (!isPreview) {
                    Button(
                        onClick = onSelect,
                        shape = AppButtonShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(s.t("Select & Book Service", "सेवा चुनें और बुक करें"))
                    }
                }
            }
        }
    }
}

/**
 * Transparent live price breakdown card enforcing Exclusive GST & Travel Charges Included.
 */
@Composable
fun ServicePriceBreakdownCard(
    quote: ServicePricingQuote,
    modifier: Modifier = Modifier,
    minBookingAmount: Long = 0L,
    offerEndDate: String = ""
) {
    val s = appStrings()
    val ext = HealthyHomeThemeTokens.colors
    val unitLabel = when (quote.pricingModel) {
        ServicePricingModel.FIXED -> s.t("Fixed Package", "निश्चित पैकेज")
        ServicePricingModel.DAILY -> s.t(
            if (quote.quantity == 1L) "1 day" else "${quote.quantity} days",
            "${quote.quantity} दिन"
        )
        ServicePricingModel.WEEKLY -> s.t(
            if (quote.quantity == 1L) "1 week" else "${quote.quantity} weeks",
            "${quote.quantity} सप्ताह"
        )
        ServicePricingModel.MONTHLY -> s.t(
            if (quote.quantity == 1L) "1 month" else "${quote.quantity} months",
            "${quote.quantity} माह"
        )
    }

    Card(
        shape = AppCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("service_price_breakdown_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = s.t("Price Breakdown (Exclusive GST)", "मूल्य विवरण (अतिरिक्त GST)"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            PriceRow(
                label = "${quote.pricingModel.labelEn} (₹${quote.unitPrice} × $unitLabel)",
                value = "₹${quote.originalServiceAmount}"
            )

            when (quote.discountStatus) {
                DiscountEvalStatus.APPLIED -> {
                    val discDesc = when (quote.discountType) {
                        DiscountType.PERCENTAGE -> "${ServicePricingEngine.formatRate(quote.discountValue)}% OFF"
                        DiscountType.FLAT -> "Flat Offer"
                        else -> "Discount"
                    } + if (quote.discountCouponCode.isNotBlank()) " [${quote.discountCouponCode}]" else ""
                    PriceRow(
                        label = s.t("Discount ($discDesc)", "छूट ($discDesc)"),
                        value = "-₹${quote.discountAmount}",
                        valueColor = ext.statusVerifiedFg
                    )
                }
                DiscountEvalStatus.COUPON_REQUIRED -> {
                    Text(
                        text = s.t(
                            "Enter this service's coupon code above to unlock the discount.",
                            "छूट पाने के लिए ऊपर इस सेवा का कूपन कोड दर्ज करें।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                DiscountEvalStatus.INVALID_COUPON -> {
                    Text(
                        text = s.t(
                            "Entered coupon code does not match this service's active offer.",
                            "दर्ज कूपन कोड इस सेवा के सक्रिय ऑफर से मेल नहीं खाता।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                DiscountEvalStatus.BELOW_MINIMUM -> {
                    Text(
                        text = s.t(
                            "Offer requires a minimum service amount of ₹$minBookingAmount.",
                            "इस ऑफर के लिए न्यूनतम ₹$minBookingAmount की बुकिंग आवश्यक है।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DiscountEvalStatus.EXPIRED -> {
                    Text(
                        text = s.t(
                            "Promotional offer expired${if (offerEndDate.isNotBlank()) " on $offerEndDate" else ""}.",
                            "ऑफर की अवधि समाप्त हो चुकी है।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DiscountEvalStatus.NOT_STARTED, DiscountEvalStatus.NONE -> Unit
            }

            PriceRow(
                label = s.t("Taxable Service Amount", "कर-योग्य सेवा राशि"),
                value = "₹${quote.taxableAmount}"
            )

            val gstLabel = if (quote.gstApplicable && quote.gstRatePercent > 0.0) {
                s.t(
                    "GST (${ServicePricingEngine.formatRate(quote.gstRatePercent)}% Exclusive)",
                    "GST (${ServicePricingEngine.formatRate(quote.gstRatePercent)}% अतिरिक्त)"
                )
            } else {
                s.t("GST (Not Applicable)", "GST (लागू नहीं)")
            }
            PriceRow(
                label = gstLabel,
                value = if (quote.gstAmount > 0L) "+₹${quote.gstAmount}" else "₹0"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = ext.statusVerifiedFg,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = s.t("Travel Charges Included", "यात्रा शुल्क शामिल"),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = ext.statusVerifiedFg
                    )
                }
                Text(
                    text = "₹0",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = ext.statusVerifiedFg
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.t("Final Payable Amount", "कुल देय राशि"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "₹${quote.finalPayableAmount}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PriceRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

/**
 * Branded Booking Invoice & Summary dialog that ALWAYS reads the immutable pricing snapshot
 * stored on the booking document — never live/current Admin service prices.
 */
@Composable
fun BookingInvoiceDialog(
    booking: ServiceBooking,
    companySettings: CompanySettings,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    val ext = HealthyHomeThemeTokens.colors
    val hasSnapshot = booking.pricingVersion > 0L
    val createdLabel = remember(booking.createdAt) {
        booking.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(it)
        } ?: booking.startDate
    }
    val modelObj = remember(booking.pricingModel) {
        if (booking.pricingModel.isNotBlank()) ServicePricingModel.fromCode(booking.pricingModel) else null
    }
    val originalAmount = if (hasSnapshot && booking.originalServiceAmount > 0L) {
        booking.originalServiceAmount
    } else {
        booking.serviceAmount
    }
    val taxableAmount = if (hasSnapshot) {
        booking.taxableAmount
    } else {
        (originalAmount - booking.discount).coerceAtLeast(0L)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BrandLogoBadge(size = 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.t("Service Invoice", "सेवा इनवॉइस"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = companySettings.companyName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(companySettings.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${companySettings.phone} • ${companySettings.email}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                if (booking.serviceImageUrl.isNotBlank()) {
                    ServiceImageBanner(
                        imageUrl = booking.serviceImageUrl,
                        serviceName = booking.serviceName,
                        aspectRatio = 2.1f
                    )
                }

                PriceRow(s.t("Booking Ref", "बुकिंग संदर्भ"), booking.bookingCode)
                PriceRow(s.t("Booked On", "बुकिंग तिथि"), createdLabel)
                PriceRow(s.t("Patient", "मरीज"), "${booking.patientName} (${booking.patientMobile})")
                PriceRow(s.t("Service", "सेवा"), booking.serviceName)
                PriceRow(s.t("Start Date & Shift", "तिथि व शिफ्ट"), "${booking.startDate} • ${booking.preferredShift}")

                if (modelObj != null && booking.quantity > 0L) {
                    val unitDesc = when (modelObj) {
                        ServicePricingModel.FIXED -> "Fixed Package"
                        ServicePricingModel.DAILY -> "${booking.quantity} day(s)"
                        ServicePricingModel.WEEKLY -> "${booking.quantity} week(s)"
                        ServicePricingModel.MONTHLY -> "${booking.quantity} month(s)"
                    }
                    PriceRow(s.t("Pricing Model", "मूल्य मॉडल"), "${modelObj.labelEn} ($unitDesc)")
                    PriceRow(s.t("Unit Rate", "इकाई दर"), "₹${booking.unitPrice}")
                } else {
                    PriceRow(s.t("Duration", "अवधि"), "${booking.durationDays} day(s)")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PriceRow(s.t("Original Service Price", "मूल सेवा शुल्क"), "₹$originalAmount")
                if (booking.discount > 0L) {
                    val couponSuffix = booking.discountCouponCode.takeIf { it.isNotBlank() }?.let { " [$it]" }.orEmpty()
                    PriceRow(
                        label = s.t("Discount Applied$couponSuffix", "लागू छूट$couponSuffix"),
                        value = "-₹${booking.discount}",
                        valueColor = ext.statusVerifiedFg
                    )
                }
                PriceRow(s.t("Taxable Service Amount", "कर-योग्य राशि"), "₹$taxableAmount")

                if (hasSnapshot) {
                    val gstRowLabel = if (booking.gstApplicable && booking.gstRatePercent > 0.0) {
                        "GST (${ServicePricingEngine.formatRate(booking.gstRatePercent)}% Exclusive)"
                    } else {
                        "GST (Not Applicable)"
                    }
                    PriceRow(gstRowLabel, if (booking.gstAmount > 0L) "+₹${booking.gstAmount}" else "₹0")
                }

                if (booking.additionalCharges > 0L) {
                    PriceRow(s.t("Additional Charges", "अतिरिक्त शुल्क"), "+₹${booking.additionalCharges}")
                }

                PriceRow(
                    label = s.t("Travel Charges Included", "यात्रा शुल्क शामिल"),
                    value = "₹0",
                    valueColor = ext.statusVerifiedFg
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.t("Final Payable Amount", "कुल देय राशि"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "₹${booking.finalAmount}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${s.t("Payment", "भुगतान")}: ${booking.paymentMethod}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            StatusBadge(booking.paymentStatus)
                        }
                        if (booking.upiReference.isNotBlank()) {
                            Text("UTR / Ref: ${booking.upiReference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (hasSnapshot) {
                            Text(
                                text = s.t(
                                    "Locked at booking time (Pricing Snapshot v${booking.pricingVersion}). Future price changes do not affect this invoice.",
                                    "बुकिंग के समय लॉक की गई दरें (स्नैपशॉट v${booking.pricingVersion})। भविष्य के मूल्य परिवर्तन इस इनवॉइस को नहीं बदलेंगे।"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.t("Close", "बंद करें"))
            }
        }
    )
}
