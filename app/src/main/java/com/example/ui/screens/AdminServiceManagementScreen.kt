package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.HealthcareService
import com.example.data.model.PendingServiceImageDraft
import com.example.data.model.ServiceBooking
import com.example.data.model.ServiceImageUploadState
import com.example.data.model.ServiceLifecycleStatus
import com.example.data.model.ServicePriceHistory
import com.example.data.model.ServicePricingEngine
import com.example.i18n.appStrings
import com.example.ui.components.AppButtonShape
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppFieldShape
import com.example.ui.components.BrandBottomWaveOverlay
import com.example.ui.components.ServiceImageBanner
import com.example.ui.components.ServiceImagePrefetcher
import com.example.ui.components.StatusBadge
import com.example.ui.theme.HealthyHomeThemeTokens

private data class PendingServiceStatusTransition(
    val service: HealthcareService,
    val targetStatus: String,
    val targetActive: Boolean
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminServiceManagementScreen(
    services: List<HealthcareService>,
    priceHistory: List<ServicePriceHistory>,
    allBookings: List<ServiceBooking>,
    uploadState: ServiceImageUploadState,
    isBusy: Boolean,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
    onSaveService: (
        existing: HealthcareService?,
        draft: HealthcareService,
        pendingImage: PendingServiceImageDraft?,
        changeReason: String,
        onDone: () -> Unit
    ) -> Unit,
    onChangeStatus: (
        service: HealthcareService,
        newStatus: String,
        active: Boolean,
        reason: String,
        onDone: () -> Unit
    ) -> Unit
) {
    val s = appStrings()
    val ext = HealthyHomeThemeTokens.colors
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    LaunchedEffect(services) {
        ServiceImagePrefetcher.prefetchThumbnails(
            context = context,
            imageUrls = services.map { it.imageUrl }
        )
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }

    var editingService by remember { mutableStateOf<HealthcareService?>(null) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var previewService by remember { mutableStateOf<HealthcareService?>(null) }
    var historyService by remember { mutableStateOf<HealthcareService?>(null) }
    var pendingTransition by remember { mutableStateOf<PendingServiceStatusTransition?>(null) }

    val publishedCount = remember(services) { services.count { it.status == ServiceLifecycleStatus.PUBLISHED && it.active } }
    val draftCount = remember(services) { services.count { it.status == ServiceLifecycleStatus.DRAFT } }
    val inactiveCount = remember(services) { services.count { it.status == ServiceLifecycleStatus.INACTIVE || (it.status == ServiceLifecycleStatus.PUBLISHED && !it.active) } }
    val archivedCount = remember(services) { services.count { it.status == ServiceLifecycleStatus.ARCHIVED } }

    val activeBookingsByServiceId = remember(allBookings) {
        allBookings
            .filter { it.status in setOf("PENDING", "ADMIN_REVIEW", "APPROVED", "CAREGIVER_ASSIGNED", "CONFIRMED", "IN_PROGRESS") }
            .groupBy { it.serviceId }
            .mapValues { it.value.size }
    }

    val filteredServices = remember(services, searchQuery, statusFilter) {
        services.filter { svc ->
            val matchStatus = when (statusFilter) {
                "PUBLISHED" -> svc.status == ServiceLifecycleStatus.PUBLISHED && svc.active
                "DRAFT" -> svc.status == ServiceLifecycleStatus.DRAFT
                "INACTIVE" -> svc.status == ServiceLifecycleStatus.INACTIVE || (svc.status == ServiceLifecycleStatus.PUBLISHED && !svc.active)
                "ARCHIVED" -> svc.status == ServiceLifecycleStatus.ARCHIVED
                else -> true
            }
            val matchQuery = searchQuery.isBlank() ||
                svc.name.contains(searchQuery, ignoreCase = true) ||
                svc.serviceCode.contains(searchQuery, ignoreCase = true) ||
                svc.description.contains(searchQuery, ignoreCase = true)
            matchStatus && matchQuery
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = s.t("Service & Pricing Management", "सेवा एवं मूल्य प्रबंधन"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.t(
                                "$publishedCount Published • $draftCount Draft • $inactiveCount Inactive • $archivedCount Archived",
                                "$publishedCount प्रकाशित • $draftCount ड्राफ्ट • $inactiveCount निष्क्रिय • $archivedCount आर्काइव"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_service_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.t("Back", "वापस"))
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateEditor = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(s.t("Add Service", "नई सेवा")) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("admin_add_service_fab")
            )
        },
        bottomBar = {
            BrandBottomWaveOverlay(
                waveHeight = 22.dp,
                includeSystemNavInset = true
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(s.t("Search service by name or code", "नाम या कोड से सेवा खोजें")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = AppFieldShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_service_search_input")
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf(
                        "ALL" to s.t("All (${services.size})", "सभी (${services.size})"),
                        "PUBLISHED" to s.t("Published ($publishedCount)", "प्रकाशित ($publishedCount)"),
                        "DRAFT" to s.t("Draft ($draftCount)", "ड्राफ्ट ($draftCount)"),
                        "INACTIVE" to s.t("Inactive ($inactiveCount)", "निष्क्रिय ($inactiveCount)"),
                        "ARCHIVED" to s.t("Archived ($archivedCount)", "आर्काइव ($archivedCount)")
                    )
                    items(chips) { (key, label) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            shape = RoundedCornerShape(12.dp),
                            label = { Text(label) },
                            modifier = Modifier.testTag("admin_service_filter_$key")
                        )
                    }
                }
            }

            if (filteredServices.isEmpty()) {
                item {
                    Card(
                        shape = AppCardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MedicalServices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = s.t("No healthcare services found", "कोई स्वास्थ्य सेवा नहीं मिली"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = s.t(
                                    "Tap 'Add Service' to upload a professional service photo, configure Fixed/Daily/Weekly/Monthly pricing, exclusive GST, and publish live to Customers.",
                                    "कस्टमर पोर्टल पर लाइव सेवाएँ प्रकाशित करने के लिए 'नई सेवा' पर टैप करें।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(onClick = { showCreateEditor = true }, shape = AppButtonShape) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.t("Add First Service", "पहली सेवा जोड़ें"))
                            }
                        }
                    }
                }
            } else {
                items(filteredServices, key = { it.id }) { svc ->
                    val pendingCount = activeBookingsByServiceId[svc.id] ?: 0
                    Card(
                        shape = AppCardShape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_service_card_${svc.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ServiceImageBanner(
                                imageUrl = svc.imageUrl,
                                serviceName = svc.name,
                                aspectRatio = 2.05f
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = svc.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${svc.serviceCode} • Pricing v${svc.pricingVersion}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                StatusBadge(svc.status)
                            }

                            Text(
                                text = ServicePricingEngine.formatPricingSummary(svc),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(50), color = ext.statusVerifiedBg) {
                                    Text(
                                        text = "Travel Included",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ext.statusVerifiedFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (svc.discountEnabled && svc.discountValue > 0.0) {
                                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.LocalOffer, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.secondary)
                                            Text(
                                                text = ServicePricingEngine.formatDiscountSummary(svc),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                                if (pendingCount > 0) {
                                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.errorContainer) {
                                        Text(
                                            text = "$pendingCount active booking(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            // Primary Action Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { editingService = svc },
                                    shape = AppButtonShape,
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.t("Edit", "बदलें"))
                                }
                                OutlinedButton(
                                    onClick = { previewService = svc },
                                    shape = AppButtonShape,
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Icon(Icons.Default.Visibility, contentDescription = "Preview", modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = { historyService = svc },
                                    shape = AppButtonShape,
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Icon(Icons.Default.History, contentDescription = "Price History", modifier = Modifier.size(16.dp))
                                }
                            }

                            // Lifecycle Action Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (svc.status == ServiceLifecycleStatus.PUBLISHED && svc.active) {
                                    OutlinedButton(
                                        onClick = {
                                            pendingTransition = PendingServiceStatusTransition(
                                                service = svc,
                                                targetStatus = ServiceLifecycleStatus.INACTIVE,
                                                targetActive = false
                                            )
                                        },
                                        shape = AppButtonShape,
                                        modifier = Modifier.weight(1f).height(44.dp)
                                    ) {
                                        Icon(Icons.Default.PauseCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.t("Deactivate", "निष्क्रिय"))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            pendingTransition = PendingServiceStatusTransition(
                                                service = svc,
                                                targetStatus = ServiceLifecycleStatus.ARCHIVED,
                                                targetActive = false
                                            )
                                        },
                                        shape = AppButtonShape,
                                        modifier = Modifier.weight(1f).height(44.dp)
                                    ) {
                                        Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.t("Archive", "आर्काइव"))
                                    }
                                } else if (svc.status == ServiceLifecycleStatus.ARCHIVED) {
                                    Button(
                                        onClick = {
                                            pendingTransition = PendingServiceStatusTransition(
                                                service = svc,
                                                targetStatus = ServiceLifecycleStatus.PUBLISHED,
                                                targetActive = true
                                            )
                                        },
                                        shape = AppButtonShape,
                                        modifier = Modifier.fillMaxWidth().height(44.dp)
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(s.t("Restore & Publish", "पुनर्स्थापित व प्रकाशित करें"))
                                    }
                                } else {
                                    // DRAFT or INACTIVE
                                    Button(
                                        onClick = {
                                            pendingTransition = PendingServiceStatusTransition(
                                                service = svc,
                                                targetStatus = ServiceLifecycleStatus.PUBLISHED,
                                                targetActive = true
                                            )
                                        },
                                        shape = AppButtonShape,
                                        modifier = Modifier.weight(1f).height(44.dp)
                                    ) {
                                        Icon(Icons.Default.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.t("Publish", "प्रकाशित करें"))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            pendingTransition = PendingServiceStatusTransition(
                                                service = svc,
                                                targetStatus = ServiceLifecycleStatus.ARCHIVED,
                                                targetActive = false
                                            )
                                        },
                                        shape = AppButtonShape,
                                        modifier = Modifier.weight(1f).height(44.dp)
                                    ) {
                                        Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.t("Archive", "आर्काइव"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateEditor) {
        AdminServiceEditorDialog(
            existing = null,
            uploadState = uploadState,
            isBusy = isBusy,
            onDismiss = { showCreateEditor = false },
            onMessage = onMessage,
            onSave = { draft, pendingImage, reason ->
                onSaveService(null, draft, pendingImage, reason) {
                    showCreateEditor = false
                }
            }
        )
    }

    editingService?.let { svc ->
        AdminServiceEditorDialog(
            existing = svc,
            uploadState = uploadState,
            isBusy = isBusy,
            onDismiss = { editingService = null },
            onMessage = onMessage,
            onSave = { draft, pendingImage, reason ->
                onSaveService(svc, draft, pendingImage, reason) {
                    editingService = null
                }
            }
        )
    }

    previewService?.let { svc ->
        AdminServiceCustomerPreviewDialog(
            service = svc,
            onDismiss = { previewService = null }
        )
    }

    historyService?.let { svc ->
        AdminServicePriceHistoryDialog(
            service = svc,
            history = priceHistory,
            onDismiss = { historyService = null }
        )
    }

    pendingTransition?.let { transition ->
        val pendingCount = activeBookingsByServiceId[transition.service.id] ?: 0
        AdminServiceStatusConfirmDialog(
            service = transition.service,
            targetStatus = transition.targetStatus,
            targetActive = transition.targetActive,
            pendingBookingsCount = pendingCount,
            isBusy = isBusy,
            onDismiss = { pendingTransition = null },
            onConfirm = { reason ->
                onChangeStatus(
                    transition.service,
                    transition.targetStatus,
                    transition.targetActive,
                    reason
                ) {
                    pendingTransition = null
                }
            }
        )
    }
}
