package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DiscountType
import com.example.data.model.HealthcareService
import com.example.data.model.PendingServiceImageDraft
import com.example.data.model.ServiceImageUploadState
import com.example.data.model.ServiceLifecycleStatus
import com.example.data.model.ServicePriceHistory
import com.example.data.model.ServicePricingEngine
import com.example.data.model.ServicePricingModel
import com.example.data.util.ServiceImageStorageHelper
import com.example.i18n.appStrings
import com.example.ui.components.AppButtonShape
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppFieldShape
import com.example.ui.components.CustomerServiceCatalogCard
import com.example.ui.components.DatePickerDropdownField
import com.example.ui.components.ServiceImageBanner
import com.example.ui.components.ServicePriceBreakdownCard
import com.example.ui.theme.HealthyHomeThemeTokens
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminServiceEditorDialog(
    existing: HealthcareService?,
    uploadState: ServiceImageUploadState,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit,
    onSave: (draft: HealthcareService, pendingImage: PendingServiceImageDraft?, changeReason: String) -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = HealthyHomeThemeTokens.colors

    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }

    var retainedImageUrl by remember(existing?.id) { mutableStateOf(existing?.imageUrl.orEmpty()) }
    var retainedStoragePath by remember(existing?.id) { mutableStateOf(existing?.imageStoragePath.orEmpty()) }
    var retainedFileName by remember(existing?.id) { mutableStateOf(existing?.imageFileName.orEmpty()) }
    var retainedFileSize by remember(existing?.id) { mutableLongStateOf(existing?.imageFileSizeBytes ?: 0L) }
    var pendingImage by remember(existing?.id) { mutableStateOf<PendingServiceImageDraft?>(null) }
    var processingImage by remember { mutableStateOf(false) }

    // Pricing models (Strictly Fixed, Daily, Weekly, Monthly — NO HOURLY)
    var fixedEnabled by remember(existing?.id) { mutableStateOf(existing?.fixedEnabled ?: false) }
    var fixedPriceText by remember(existing?.id) { mutableStateOf(existing?.fixedPrice?.takeIf { it > 0L }?.toString().orEmpty()) }
    var dailyEnabled by remember(existing?.id) { mutableStateOf(existing?.dailyEnabled ?: true) }
    var dailyPriceText by remember(existing?.id) { mutableStateOf(existing?.dailyPrice?.takeIf { it > 0L }?.toString().orEmpty()) }
    var weeklyEnabled by remember(existing?.id) { mutableStateOf(existing?.weeklyEnabled ?: false) }
    var weeklyPriceText by remember(existing?.id) { mutableStateOf(existing?.weeklyPrice?.takeIf { it > 0L }?.toString().orEmpty()) }
    var monthlyEnabled by remember(existing?.id) { mutableStateOf(existing?.monthlyEnabled ?: false) }
    var monthlyPriceText by remember(existing?.id) { mutableStateOf(existing?.monthlyPrice?.takeIf { it > 0L }?.toString().orEmpty()) }

    // Exclusive GST
    var gstApplicable by remember(existing?.id) { mutableStateOf(existing?.gstApplicable ?: false) }
    var gstRateText by remember(existing?.id) {
        mutableStateOf(
            if (existing != null && existing.gstApplicable) ServicePricingEngine.formatRate(existing.gstRatePercent) else ""
        )
    }
    var gstLabel by remember(existing?.id) { mutableStateOf(existing?.gstLabel.orEmpty()) }

    // Service-specific discount
    var discountEnabled by remember(existing?.id) { mutableStateOf(existing?.discountEnabled ?: false) }
    var discountType by remember(existing?.id) {
        mutableStateOf(
            existing?.discountType?.takeIf { it in setOf(DiscountType.PERCENTAGE, DiscountType.FLAT) }
                ?: DiscountType.PERCENTAGE
        )
    }
    var discountValueText by remember(existing?.id) {
        mutableStateOf(
            if (existing != null && existing.discountEnabled && existing.discountValue > 0.0) {
                ServicePricingEngine.formatRate(existing.discountValue)
            } else ""
        )
    }
    var discountStartDate by remember(existing?.id) { mutableStateOf(existing?.discountStartDate.orEmpty()) }
    var discountEndDate by remember(existing?.id) { mutableStateOf(existing?.discountEndDate.orEmpty()) }
    var minBookingText by remember(existing?.id) {
        mutableStateOf(existing?.minBookingAmount?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var maxDiscountText by remember(existing?.id) {
        mutableStateOf(existing?.maxDiscountAmount?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var couponCode by remember(existing?.id) { mutableStateOf(existing?.couponCode.orEmpty()) }
    var changeReason by remember(existing?.id) { mutableStateOf("") }
    var showCustomerPreview by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        processingImage = true
        scope.launch {
            val res = ServiceImageStorageHelper.prepareServiceImageDraft(context, uri)
            processingImage = false
            res.onSuccess { draft ->
                pendingImage = draft
            }.onFailure { err ->
                onMessage(err.localizedMessage ?: "Invalid service image selected.")
            }
        }
    }

    fun buildDraft(targetStatus: String, targetActive: Boolean): HealthcareService {
        val parsedGst = if (gstApplicable) gstRateText.toDoubleOrNull() ?: 0.0 else 0.0
        val parsedDisc = if (discountEnabled) discountValueText.toDoubleOrNull() ?: 0.0 else 0.0
        return HealthcareService(
            id = existing?.id.orEmpty(),
            serviceCode = existing?.serviceCode.orEmpty(),
            name = name.trim(),
            description = description.trim(),
            imageUrl = retainedImageUrl,
            imageStoragePath = retainedStoragePath,
            imageFileName = retainedFileName,
            imageFileSizeBytes = retainedFileSize,
            fixedEnabled = fixedEnabled,
            fixedPrice = if (fixedEnabled) fixedPriceText.toLongOrNull() ?: 0L else 0L,
            dailyEnabled = dailyEnabled,
            dailyPrice = if (dailyEnabled) dailyPriceText.toLongOrNull() ?: 0L else 0L,
            weeklyEnabled = weeklyEnabled,
            weeklyPrice = if (weeklyEnabled) weeklyPriceText.toLongOrNull() ?: 0L else 0L,
            monthlyEnabled = monthlyEnabled,
            monthlyPrice = if (monthlyEnabled) monthlyPriceText.toLongOrNull() ?: 0L else 0L,
            gstApplicable = gstApplicable,
            gstRatePercent = parsedGst,
            gstLabel = gstLabel.trim(),
            travelChargesIncluded = true,
            discountEnabled = discountEnabled,
            discountType = if (discountEnabled) discountType else DiscountType.NONE,
            discountValue = parsedDisc,
            discountStartDate = if (discountEnabled) discountStartDate.trim() else "",
            discountEndDate = if (discountEnabled) discountEndDate.trim() else "",
            minBookingAmount = if (discountEnabled) minBookingText.toLongOrNull() ?: 0L else 0L,
            maxDiscountAmount = if (discountEnabled) maxDiscountText.toLongOrNull() ?: 0L else 0L,
            couponCode = if (discountEnabled) couponCode.trim().uppercase(Locale.US) else "",
            status = targetStatus,
            active = targetActive,
            pricingVersion = existing?.pricingVersion ?: 1L,
            currency = "INR"
        )
    }

    val isCurrentlyLive = existing?.status == ServiceLifecycleStatus.PUBLISHED && existing.active
    val hasAnyImage = pendingImage != null || retainedImageUrl.startsWith("https://")

    Dialog(
        onDismissRequest = { if (!isBusy && !uploadState.inProgress) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (existing == null) s.t("Add Healthcare Service", "नई सेवा जोड़ें")
                            else s.t("Edit Service (${existing.serviceCode})", "सेवा संपादित करें"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { if (!isBusy && !uploadState.inProgress) onDismiss() }) {
                            Icon(Icons.Default.Close, contentDescription = s.cancel)
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showCustomerPreview = true },
                            modifier = Modifier.testTag("admin_service_preview_button")
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = "Preview Customer View")
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (uploadState.inProgress) {
                    item {
                        Card(
                            shape = AppCardShape,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(uploadState.statusLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                LinearProgressIndicator(
                                    progress = { uploadState.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // 1. Mandatory Service Image Section
                item {
                    Card(
                        shape = AppCardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (hasAnyImage) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                        )
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = s.t("Professional Service Image *", "प्रोफेशनल सेवा छवि *"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = s.t(
                                            "Mandatory before publishing • JPG, JPEG, PNG, or WebP (max 5 MB)",
                                            "प्रकाशित करने से पहले अनिवार्य • JPG, PNG या WebP"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (hasAnyImage) {
                                ServiceImageBanner(
                                    imageUrl = retainedImageUrl,
                                    localPreviewBytes = pendingImage?.bytes,
                                    serviceName = name.ifBlank { "Service Preview" }
                                )
                                Text(
                                    text = pendingImage?.let {
                                        "Ready to upload: ${it.fileName} (${(it.bytes.size / 1024).coerceAtLeast(1)} KB)"
                                    } ?: "Current image: ${retainedFileName.ifBlank { "Uploaded image" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = s.t(
                                            "No service image selected. Upload a clean healthcare photo to publish this service.",
                                            "कोई सेवा छवि चयनित नहीं है। प्रकाशित करने के लिए छवि अपलोड करें।"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = {
                                        imagePicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !processingImage && !isBusy,
                                    shape = AppButtonShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_service_pick_image_button")
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (hasAnyImage) s.t("Replace Image", "छवि बदलें") else s.t("Upload Image", "छवि चुनें"))
                                }

                                if (hasAnyImage) {
                                    OutlinedButton(
                                        onClick = {
                                            when {
                                                pendingImage != null -> pendingImage = null
                                                isCurrentlyLive -> onMessage(
                                                    "Active/Published services require an image. Upload a replacement image first."
                                                )
                                                else -> {
                                                    retainedImageUrl = ""
                                                    retainedStoragePath = ""
                                                    retainedFileName = ""
                                                    retainedFileSize = 0L
                                                }
                                            }
                                        },
                                        enabled = !isBusy,
                                        shape = AppButtonShape,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove image", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Service Name & Description
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { if (it.length <= 100) name = it },
                            label = { Text(s.t("Service Name *", "सेवा का नाम *")) },
                            placeholder = { Text("e.g., ICU Skilled Nursing at Home") },
                            singleLine = true,
                            shape = AppFieldShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_service_name_input")
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { if (it.length <= 1000) description = it },
                            label = { Text(s.t("Service Description *", "सेवा विवरण *")) },
                            placeholder = { Text("Describe clinical care scope, inclusions, and equipment support...") },
                            minLines = 3,
                            shape = AppFieldShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_service_desc_input")
                        )
                    }
                }

                // 3. Supported Pricing Models (NO HOURLY)
                item {
                    Card(
                        shape = AppCardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = s.t("Pricing Models (Enable 1 or more)", "मूल्य मॉडल (कम से कम 1 चुनें)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = s.t(
                                    "Enter explicit amounts for each enabled model. Weekly and Monthly rates are configured independently.",
                                    "प्रत्येक सक्रिय मॉडल के लिए स्पष्ट राशि दर्ज करें।"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            PricingModelInputRow(
                                label = "Fixed Price (₹)",
                                checked = fixedEnabled,
                                onCheckedChange = { fixedEnabled = it },
                                amountText = fixedPriceText,
                                onAmountChange = { fixedPriceText = it.filter(Char::isDigit).take(7) },
                                tagPrefix = "fixed"
                            )
                            PricingModelInputRow(
                                label = "Daily Price (₹ / day)",
                                checked = dailyEnabled,
                                onCheckedChange = { dailyEnabled = it },
                                amountText = dailyPriceText,
                                onAmountChange = { dailyPriceText = it.filter(Char::isDigit).take(7) },
                                tagPrefix = "daily"
                            )
                            PricingModelInputRow(
                                label = "Weekly Price (₹ / week)",
                                checked = weeklyEnabled,
                                onCheckedChange = { weeklyEnabled = it },
                                amountText = weeklyPriceText,
                                onAmountChange = { weeklyPriceText = it.filter(Char::isDigit).take(7) },
                                tagPrefix = "weekly"
                            )
                            PricingModelInputRow(
                                label = "Monthly Price (₹ / month)",
                                checked = monthlyEnabled,
                                onCheckedChange = { monthlyEnabled = it },
                                amountText = monthlyPriceText,
                                onAmountChange = { monthlyPriceText = it.filter(Char::isDigit).take(7) },
                                tagPrefix = "monthly"
                            )

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ext.statusVerifiedBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = ext.statusVerifiedFg, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = s.t(
                                            "Travel Charges Included (₹0 extra added to bookings)",
                                            "यात्रा शुल्क शामिल है (बुकिंग में ₹0 अतिरिक्त)"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ext.statusVerifiedFg
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Exclusive Configurable GST
                item {
                    Card(
                        shape = AppCardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = s.t("Exclusive GST Configuration", "अतिरिक्त GST सेटिंग"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = s.t(
                                            "Calculated on (Service Price − Discount), added separately.",
                                            "(सेवा मूल्य − छूट) पर अलग से लागू।"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = gstApplicable,
                                    onCheckedChange = { gstApplicable = it },
                                    modifier = Modifier.testTag("admin_service_gst_switch")
                                )
                            }

                            if (gstApplicable) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("0", "5", "12", "18", "28").forEach { rate ->
                                        FilterChip(
                                            selected = gstRateText == rate,
                                            onClick = { gstRateText = rate },
                                            label = { Text("$rate%") }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = gstRateText,
                                        onValueChange = { raw ->
                                            val cleaned = raw.filter { it.isDigit() || it == '.' }
                                            if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 5) {
                                                gstRateText = cleaned
                                            }
                                        },
                                        label = { Text("GST Rate % (0–28)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = AppFieldShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_service_gst_rate_input")
                                    )
                                    OutlinedTextField(
                                        value = gstLabel,
                                        onValueChange = { if (it.length <= 60) gstLabel = it },
                                        label = { Text("Tax Label (Optional)") },
                                        placeholder = { Text("SAC 9993") },
                                        singleLine = true,
                                        shape = AppFieldShape,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Service-Specific Discount & Offer
                item {
                    Card(
                        shape = AppCardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Column {
                                        Text(
                                            text = s.t("Service-Specific Discount / Offer", "सेवा-विशिष्ट छूट / ऑफर"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = s.t(
                                                "Applies ONLY to this service • No stacking • Applied before GST",
                                                "केवल इस सेवा पर लागू • GST से पहले घटाया जाता है"
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = discountEnabled,
                                    onCheckedChange = { discountEnabled = it },
                                    modifier = Modifier.testTag("admin_service_discount_switch")
                                )
                            }

                            if (discountEnabled) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = discountType == DiscountType.PERCENTAGE,
                                        onClick = { discountType = DiscountType.PERCENTAGE },
                                        label = { Text("Percentage (%)") }
                                    )
                                    FilterChip(
                                        selected = discountType == DiscountType.FLAT,
                                        onClick = { discountType = DiscountType.FLAT },
                                        label = { Text("Flat Amount (₹)") }
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = discountValueText,
                                        onValueChange = { raw ->
                                            val cleaned = raw.filter { it.isDigit() || it == '.' }
                                            if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 7) {
                                                discountValueText = cleaned
                                            }
                                        },
                                        label = {
                                            Text(if (discountType == DiscountType.PERCENTAGE) "Discount %" else "Flat Discount ₹")
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = AppFieldShape,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = couponCode,
                                        onValueChange = { if (it.length <= 40) couponCode = it.uppercase(Locale.US) },
                                        label = { Text("Coupon Code (Optional)") },
                                        placeholder = { Text("CARE10") },
                                        singleLine = true,
                                        shape = AppFieldShape,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DatePickerDropdownField(
                                        label = "Start Date",
                                        isoDate = discountStartDate,
                                        onDateChange = { discountStartDate = it },
                                        modifier = Modifier.weight(1f),
                                        testTag = "admin_discount_start_date"
                                    )
                                    DatePickerDropdownField(
                                        label = "End Date",
                                        isoDate = discountEndDate,
                                        onDateChange = { discountEndDate = it },
                                        modifier = Modifier.weight(1f),
                                        testTag = "admin_discount_end_date"
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = minBookingText,
                                        onValueChange = { minBookingText = it.filter(Char::isDigit).take(7) },
                                        label = { Text("Min Amount ₹") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = AppFieldShape,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = maxDiscountText,
                                        onValueChange = { maxDiscountText = it.filter(Char::isDigit).take(7) },
                                        label = { Text("Max Cap ₹") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = AppFieldShape,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Change Reason for Price History Audit Log
                if (existing != null) {
                    item {
                        OutlinedTextField(
                            value = changeReason,
                            onValueChange = { if (it.length <= 300) changeReason = it },
                            label = { Text(s.t("Price / Update Reason (Audit History)", "अपडेट कारण (ऑडिट इतिहास)")) },
                            placeholder = { Text("e.g., Festival offer update or annual tariff revision") },
                            singleLine = true,
                            shape = AppFieldShape,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 7. Save Draft & Publish Now Actions
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val draft = buildDraft(
                                    targetStatus = if (existing?.status == ServiceLifecycleStatus.INACTIVE) {
                                        ServiceLifecycleStatus.INACTIVE
                                    } else {
                                        ServiceLifecycleStatus.DRAFT
                                    },
                                    targetActive = false
                                )
                                onSave(draft, pendingImage, changeReason)
                            },
                            enabled = !isBusy && !uploadState.inProgress && !processingImage,
                            shape = AppButtonShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("admin_service_save_draft_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.t("Save Draft", "ड्राफ्ट सहेजें"))
                        }

                        Button(
                            onClick = {
                                val draft = buildDraft(
                                    targetStatus = ServiceLifecycleStatus.PUBLISHED,
                                    targetActive = true
                                )
                                onSave(draft, pendingImage, changeReason)
                            },
                            enabled = !isBusy && !uploadState.inProgress && !processingImage,
                            shape = AppButtonShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("admin_service_publish_button")
                        ) {
                            Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.t("Publish Now", "प्रकाशित करें"))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showCustomerPreview) {
        val previewService = buildDraft(ServiceLifecycleStatus.PUBLISHED, true)
        AdminServiceCustomerPreviewDialog(
            service = previewService,
            localPreviewBytes = pendingImage?.bytes,
            onDismiss = { showCustomerPreview = false }
        )
    }
}

@Composable
private fun PricingModelInputRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    amountText: String,
    onAmountChange: (String) -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag("admin_pricing_check_$tagPrefix")
        )
        OutlinedTextField(
            value = amountText,
            onValueChange = onAmountChange,
            enabled = checked,
            label = { Text(label) },
            prefix = { Text("₹") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = AppFieldShape,
            modifier = Modifier
                .weight(1f)
                .testTag("admin_pricing_amount_$tagPrefix")
        )
    }
}

@Composable
fun AdminServiceCustomerPreviewDialog(
    service: HealthcareService,
    localPreviewBytes: ByteArray? = null,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    val enabled = remember(service) { service.enabledPricingModels() }
    var selectedModel by remember(service) { mutableStateOf(enabled.firstOrNull()) }
    val quote = remember(service, selectedModel) {
        selectedModel?.let { model ->
            ServicePricingEngine.calculateQuote(
                service = service,
                pricingModel = model,
                requestedQuantity = 1L,
                enteredCouponCode = service.couponCode
            ).getOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text(s.t("Customer Portal Preview", "कस्टमर पोर्टल प्रीव्यू")) },
        text = {
            LazyColumn(
                modifier = Modifier.height(440.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    CustomerServiceCatalogCard(
                        service = service,
                        localPreviewBytes = localPreviewBytes,
                        onSelect = {},
                        isPreview = true
                    )
                }
                if (enabled.size > 1) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            enabled.forEach { model ->
                                FilterChip(
                                    selected = selectedModel == model,
                                    onClick = { selectedModel = model },
                                    label = { Text(model.code) }
                                )
                            }
                        }
                    }
                }
                if (quote != null) {
                    item {
                        ServicePriceBreakdownCard(
                            quote = quote,
                            minBookingAmount = service.minBookingAmount,
                            offerEndDate = service.discountEndDate
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(s.t("Close", "बंद करें")) }
        }
    )
}

@Composable
fun AdminServicePriceHistoryDialog(
    service: HealthcareService,
    history: List<ServicePriceHistory>,
    onDismiss: () -> Unit
) {
    val s = appStrings()
    val serviceLogs = remember(history, service.id) {
        history.filter { it.serviceId == service.id }
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(s.t("Price Change History", "मूल्य परिवर्तन इतिहास"), style = MaterialTheme.typography.titleMedium)
                    Text(service.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        text = {
            if (serviceLogs.isEmpty()) {
                Text(
                    text = s.t("No price revisions recorded yet.", "अभी तक कोई मूल्य परिवर्तन दर्ज नहीं है।"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(serviceLogs, key = { it.id }) { item ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "v${item.pricingVersion}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = item.createdAt?.toDate()?.let { dateFmt.format(it) }.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text("Before: ${item.oldPricingSummary}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "After: ${item.newPricingSummary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (item.oldDiscountSummary != item.newDiscountSummary) {
                                    Text(
                                        "Offer: ${item.oldDiscountSummary} → ${item.newDiscountSummary}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (item.changeReason.isNotBlank()) {
                                    Text("Reason: ${item.changeReason}", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(
                                    "By: ${item.changedByAdminEmail}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(s.t("Close", "बंद करें")) }
        }
    )
}

@Composable
fun AdminServiceStatusConfirmDialog(
    service: HealthcareService,
    targetStatus: String,
    targetActive: Boolean,
    pendingBookingsCount: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val s = appStrings()
    var reason by remember { mutableStateOf("") }
    val title = when (targetStatus) {
        ServiceLifecycleStatus.ARCHIVED -> s.t("Archive Service?", "सेवा आर्काइव करें?")
        ServiceLifecycleStatus.INACTIVE -> s.t("Deactivate Service?", "सेवा निष्क्रिय करें?")
        else -> s.t("Restore & Publish Service?", "सेवा पुनर्स्थापित व प्रकाशित करें?")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${service.name} (${service.serviceCode})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (pendingBookingsCount > 0 && targetStatus != ServiceLifecycleStatus.PUBLISHED) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Text(
                                text = s.t(
                                    "Warning: $pendingBookingsCount active/pending booking(s) exist for this service. Existing bookings & invoices will remain intact, and only new bookings will be blocked.",
                                    "चेतावनी: इस सेवा की $pendingBookingsCount सक्रिय/लंबित बुकिंग मौजूद हैं। पुरानी बुकिंग सुरक्षित रहेंगी।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= 200) reason = it },
                    label = { Text(s.t("Audit Reason (Optional)", "ऑडिट कारण (वैकल्पिक)")) },
                    singleLine = true,
                    shape = AppFieldShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                enabled = !isBusy,
                shape = AppButtonShape
            ) {
                Text(
                    when (targetStatus) {
                        ServiceLifecycleStatus.ARCHIVED -> s.t("Archive", "आर्काइव करें")
                        ServiceLifecycleStatus.INACTIVE -> s.t("Deactivate", "निष्क्रिय करें")
                        else -> s.t("Publish", "प्रकाशित करें")
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
