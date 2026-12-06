package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AppWallpaper
import com.example.data.model.BookingLocationChangeRequest
import com.example.data.model.HealthcareCatalog
import com.example.data.model.HealthcareService
import com.example.data.model.LocationChangeStatus
import com.example.data.model.PatientProfile
import com.example.data.model.PendingDocumentDraft
import com.example.data.model.ProfileAccountStatus
import com.example.data.model.ProfilePhotoUploadState
import com.example.data.model.ServiceBooking
import com.example.data.model.ServicePricingEngine
import com.example.data.model.ServicePricingModel
import com.example.data.model.StructuredServiceLocation
import com.example.data.model.effectiveAccountStatus
import com.example.data.util.DeviceMediaHelper
import com.example.data.util.InstalledUpiApp
import com.example.data.util.UpiOutcomeStatus
import com.example.data.util.UpiPaymentHelper
import com.example.i18n.AppLanguage
import com.example.i18n.appStrings
import com.example.ui.components.AccountSecurityLinkingCard
import com.example.ui.components.AppButtonShape
import com.example.ui.components.AppLargeButtonShape
import com.example.ui.components.AppearanceSettingsCard
import com.example.ui.components.BookingInvoiceDialog
import com.example.ui.components.BookingWorkflowStepper
import com.example.ui.components.BrandBottomWaveOverlay
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.ChangeServiceLocationDialog
import com.example.ui.components.CompanyContactCard
import com.example.ui.components.ConfirmExitBackHandler
import com.example.ui.components.CustomerServiceCatalogCard
import com.example.ui.components.ServiceImagePrefetcher
import com.example.ui.components.ServiceImageQuality
import com.example.ui.components.DatePickerDropdownField
import com.example.ui.components.DirectUpiAppChooserPanel
import com.example.ui.components.DirectUpiQuickPayCard
import com.example.ui.components.OfficialPaymentQrCard
import com.example.ui.components.DropdownField
import com.example.ui.components.DropdownWithOtherField
import com.example.ui.components.FullProfilePhotoDialog
import com.example.ui.components.GreetingTimeHelper
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LocationCaptureField
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.ProfilePhotoCropPreviewDialog
import com.example.ui.components.ProfilePhotoUploadBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServiceImageBanner
import com.example.ui.components.ServiceLocationSelector
import com.example.ui.components.ServicePriceBreakdownCard
import com.example.ui.components.SlidingWallpaperBackground
import com.example.ui.components.StatusBadge
import com.example.ui.components.rememberCurrentHour24
import com.example.ui.components.tabTransitionSpec
import com.example.ui.theme.HealthyHomeThemeTokens
import com.example.ui.viewmodel.HealthyHomeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientDashboardScreen(
    viewModel: HealthyHomeViewModel,
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    onAddFamilyPatient: () -> Unit,
    onOpenAdminPortal: (() -> Unit)?,
    onSignOut: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val patients by viewModel.patientProfiles.collectAsStateWithLifecycle()
    val bookings by viewModel.patientBookings.collectAsStateWithLifecycle()
    val cachedBookings by viewModel.cachedBookings.collectAsStateWithLifecycle()
    val documents by viewModel.myDocuments.collectAsStateWithLifecycle()
    val medicineOrders by viewModel.myMedicineOrders.collectAsStateWithLifecycle()
    val notifications by viewModel.myNotifications.collectAsStateWithLifecycle()
    val complaints by viewModel.myComplaints.collectAsStateWithLifecycle()
    val companySettings by viewModel.companySettings.collectAsStateWithLifecycle()
    val photoUploadState by viewModel.profilePhotoUploadState.collectAsStateWithLifecycle()
    val activeWallpapers by viewModel.activeWallpapers.collectAsStateWithLifecycle()
    val publishedServices by viewModel.publishedServices.collectAsStateWithLifecycle()
    val patientLocationChanges by viewModel.patientLocationChanges.collectAsStateWithLifecycle()
    val isBusy by viewModel.busy.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var preselectedServiceId by rememberSaveable { mutableStateOf("") }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var paymentTargetBooking by remember { mutableStateOf<ServiceBooking?>(null) }
    var invoiceTargetBooking by remember { mutableStateOf<ServiceBooking?>(null) }
    var reviewTargetBooking by remember { mutableStateOf<ServiceBooking?>(null) }
    var changeLocationBooking by remember { mutableStateOf<ServiceBooking?>(null) }
    var editingPatient by remember { mutableStateOf<PatientProfile?>(null) }
    var showComplaintDialog by remember { mutableStateOf(false) }
    var photoTargetPatient by remember { mutableStateOf<PatientProfile?>(null) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var enlargePhotoPatient by remember { mutableStateOf<PatientProfile?>(null) }

    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && photoTargetPatient != null) {
            pendingCropUri = uri
        }
    }

    // Never exit directly on Back press: return to Home tab -> Admin Portal (if inspecting) -> Exit confirmation dialog
    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }
    BackHandler(enabled = selectedTab == 0 && onOpenAdminPortal != null) {
        onOpenAdminPortal?.invoke()
    }
    ConfirmExitBackHandler(enabled = selectedTab == 0 && onOpenAdminPortal == null)

    val visiblePatients = remember(patients) {
        patients.filter { it.effectiveAccountStatus !in setOf(ProfileAccountStatus.ARCHIVED, ProfileAccountStatus.DELETED) }
    }
    val primaryPatient = visiblePatients.firstOrNull() ?: patients.firstOrNull()
    val unreadNotifCount = notifications.count { !it.readFlag }

    val profileCompletion = remember(primaryPatient, documents) {
        if (primaryPatient == null) 0.25f
        else {
            var score = 0.45f
            if (primaryPatient.profilePhotoUrl.isNotBlank()) score += 0.10f
            if (primaryPatient.mapsLink.isNotBlank()) score += 0.15f
            if (primaryPatient.medicalCondition.isNotBlank()) score += 0.10f
            if (documents.isNotEmpty()) score += 0.20f
            score.coerceAtMost(1f)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BrandLogoBadge(size = 34.dp)
                        Column {
                            Text(s.companyName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (primaryPatient != null) {
                                Text(
                                    text = "${primaryPatient.patientCode} • ${primaryPatient.city}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (onOpenAdminPortal != null) {
                        IconButton(onClick = onOpenAdminPortal, modifier = Modifier.testTag("switch_to_admin_button")) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin Dashboard")
                        }
                    }
                    IconButton(
                        onClick = { showNotificationsSheet = true },
                        modifier = Modifier.testTag("notifications_bell_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifCount > 0) {
                                    Badge { Text(unreadNotifCount.toString()) }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                        }
                    }
                    LanguageTogglePill(
                        currentLanguage = currentLanguage,
                        onToggle = onToggleLanguage,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    NavigationBar(
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Default.Home, contentDescription = s.navHome) },
                            label = { Text(s.navHome) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.LocalHospital, contentDescription = s.navBook) },
                            label = { Text(s.navBook) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.CalendarMonth, contentDescription = s.navBookings) },
                            label = { Text(s.navBookings) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = s.navPayments) },
                            label = { Text(s.navPayments) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            icon = { Icon(Icons.Default.Person, contentDescription = s.navProfile) },
                            label = { Text(s.navProfile) }
                        )
                    }
                    BrandBottomWaveOverlay(
                        waveHeight = 18.dp,
                        includeSystemNavInset = true
                    )
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { tabTransitionSpec(initialState, targetState) },
            label = "patient_tab_transition"
        ) { tab ->
            when (tab) {
                0 -> PatientHomeTab(
                    modifier = Modifier.padding(padding),
                    primaryPatient = primaryPatient,
                    profileCompletion = profileCompletion,
                    bookings = bookings,
                    cachedBookingsCount = cachedBookings.size,
                    companySettings = companySettings,
                    activeWallpapers = activeWallpapers,
                    publishedServices = publishedServices,
                    isBannerVisible = selectedTab == 0,
                    onBookService = { serviceId ->
                        preselectedServiceId = serviceId
                        selectedTab = 1
                    },
                    onOpenBookings = { selectedTab = 2 },
                    onOpenPayments = { selectedTab = 3 },
                    onOpenProfile = { selectedTab = 4 },
                    onOpenSupport = { showComplaintDialog = true }
                )

                1 -> PatientBookServiceTab(
                    modifier = Modifier.padding(padding),
                    patients = patients,
                    publishedServices = publishedServices,
                    initialServiceId = preselectedServiceId,
                    isBusy = isBusy,
                    onAddFamilyPatient = onAddFamilyPatient,
                    onMessage = viewModel::showToast,
                    onCreateDynamicBooking = { patient, serviceId, model, qty, coupon, addr, maps, date, shift, medReq, instr, payMethod, structuredLoc, onError, onSubmitted ->
                        viewModel.createDynamicBooking(
                            patient = patient,
                            serviceId = serviceId,
                            pricingModel = model,
                            quantity = qty,
                            couponCode = coupon,
                            serviceAddress = addr,
                            mapsLink = maps,
                            startDate = date,
                            preferredShift = shift,
                            medicalRequirements = medReq,
                            additionalInstructions = instr,
                            paymentMethod = payMethod,
                            structuredLocation = structuredLoc,
                            onError = onError,
                            onSuccess = { code ->
                                onSubmitted(code)
                                selectedTab = 2
                            }
                        )
                    }
                )

                2 -> PatientBookingsTab(
                    modifier = Modifier.padding(padding),
                    bookings = bookings,
                    locationChanges = patientLocationChanges,
                    onCancelBooking = viewModel::cancelBooking,
                    onPayBooking = { paymentTargetBooking = it },
                    onViewInvoice = { invoiceTargetBooking = it },
                    onReviewBooking = { reviewTargetBooking = it },
                    onChangeLocation = { changeLocationBooking = it }
                )

                3 -> PatientPaymentsAndMedicineTab(
                    modifier = Modifier.padding(padding),
                    bookings = bookings,
                    medicineOrders = medicineOrders,
                    companySettings = companySettings,
                    primaryPatient = primaryPatient,
                    isBusy = isBusy,
                    onSubmitBookingPayment = { paymentTargetBooking = it },
                    onViewInvoice = { invoiceTargetBooking = it },
                    onPlaceMedicineOrder = { name, addr, meds, rxDraft, notes, payMethod, done ->
                        viewModel.createMedicineOrder(name, addr, meds, rxDraft, notes, payMethod, done)
                    },
                    onMessage = viewModel::showToast
                )

                4 -> PatientProfileTab(
                    modifier = Modifier.padding(padding),
                    patients = visiblePatients.ifEmpty { patients },
                    documents = documents,
                    complaints = complaints,
                    companySettings = companySettings,
                    photoUploadState = photoUploadState,
                    onAddFamilyPatient = onAddFamilyPatient,
                    onEditPatient = { editingPatient = it },
                    onChangePhoto = { p ->
                        photoTargetPatient = p
                        profilePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onViewPhoto = { p -> enlargePhotoPatient = p },
                    onUploadDoc = { draft ->
                        val pid = primaryPatient?.id ?: viewModel.currentUserId
                        viewModel.uploadAdditionalDocument("PATIENT", pid, draft)
                    },
                    onDeleteDoc = viewModel::deleteDocument,
                    onOpenSupport = { showComplaintDialog = true },
                    onMessage = viewModel::showToast,
                    onSignOut = onSignOut
                )
            }
        }
    }

    // Notifications Dialog
    if (showNotificationsSheet) {
        AlertDialog(
            onDismissRequest = { showNotificationsSheet = false },
            title = { Text(s.t("Notifications", "सूचनाएँ")) },
            text = {
                if (notifications.isEmpty()) {
                    Text(s.t("No notifications yet.", "अभी कोई सूचना नहीं है।"))
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notifications, key = { it.id }) { n ->
                            Card(
                                onClick = { if (!n.readFlag) viewModel.markNotificationRead(n.id) },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (n.readFlag) MaterialTheme.colorScheme.surface
                                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                )
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(if (s.isHi) n.titleHi else n.titleEn, style = MaterialTheme.typography.titleSmall)
                                    Text(if (s.isHi) n.bodyHi else n.bodyEn, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsSheet = false }) { Text(s.close) }
            }
        )
    }

    // Clean 2-Step QR / UPI / Cash Payment & Proof Dialog (Admin Verified — NEVER auto-marked PAID client-side)
    paymentTargetBooking?.let { booking ->
        val alreadyPaid = booking.paymentStatus == "PAID"
        val clipboardManager = LocalClipboardManager.current
        var method by remember(booking.id) { mutableStateOf(booking.paymentMethod.ifBlank { "UPI" }) }
        var paymentStep by remember(booking.id) {
            mutableIntStateOf(if (booking.upiReference.isNotBlank()) 1 else 0)
        }
        var upiRef by remember(booking.id) { mutableStateOf(booking.upiReference) }
        var notes by remember(booking.id) { mutableStateOf("") }
        var screenshotB64 by remember(booking.id) { mutableStateOf("") }
        var screenshotName by remember(booking.id) { mutableStateOf("") }
        var lastUpiAppName by remember(booking.id) { mutableStateOf<String?>(null) }
        var upiResultBanner by remember(booking.id) { mutableStateOf<String?>(null) }
        var upiOutcome by remember(booking.id) { mutableStateOf<UpiOutcomeStatus?>(null) }
        var submittingProof by remember(booking.id) { mutableStateOf(false) }
        var submitError by remember(booking.id) { mutableStateOf<String?>(null) }

        val upiPaymentLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val parsed = UpiPaymentHelper.parseActivityResult(result.resultCode, result.data)
            val appLabel = lastUpiAppName ?: "UPI App"
            upiOutcome = parsed.outcomeStatus
            if (parsed.bestReference.isNotBlank()) {
                upiRef = parsed.bestReference
            }
            if (parsed.outcomeStatus == UpiOutcomeStatus.SUCCESS || parsed.outcomeStatus == UpiOutcomeStatus.PENDING) {
                paymentStep = 1
            }
            upiResultBanner = when (parsed.outcomeStatus) {
                UpiOutcomeStatus.SUCCESS -> s.t(
                    "UPI app ($appLabel) reported SUCCESS${if (parsed.bestReference.isNotBlank()) " (Ref: ${parsed.bestReference})" else ""}. Confirm UTR or attach screenshot below so Admin can verify.",
                    "$appLabel ने भुगतान सफल बताया${if (parsed.bestReference.isNotBlank()) " (Ref: ${parsed.bestReference})" else ""}। एडमिन सत्यापन के लिए नीचे UTR या स्क्रीनशॉट जमा करें।"
                )
                UpiOutcomeStatus.PENDING -> s.t(
                    "Payment is PENDING in $appLabel. Do not pay twice — verify in your UPI app and submit UTR or screenshot below.",
                    "$appLabel में भुगतान लंबित (Pending) है। दोबारा भुगतान न करें — नीचे UTR या स्क्रीनशॉट जमा करें।"
                )
                UpiOutcomeStatus.FAILURE -> s.t(
                    "Direct UPI intent failed in $appLabel${if (parsed.responseCode.isNotBlank()) " (Code: ${parsed.responseCode})" else ""}. Scan the QR code above or Save QR to Gallery to pay smoothly.",
                    "$appLabel में सीधा UPI लिंक विफल रहा। आसानी से भुगतान के लिए ऊपर QR स्कैन करें या 'QR सेव' कर गैलरी से स्कैन करें।"
                )
                UpiOutcomeStatus.CANCELLED -> s.t(
                    "Payment was cancelled in $appLabel. You can scan the QR code or retry anytime.",
                    "$appLabel में भुगतान रद्द किया गया। आप QR स्कैन करके कभी भी भुगतान कर सकते हैं।"
                )
                UpiOutcomeStatus.UNKNOWN -> s.t(
                    "Returned from $appLabel. If debited, tap 'I Have Paid' and submit your UTR or payment screenshot.",
                    "$appLabel से वापस आ गए। यदि पैसे कट गए हैं, तो आगे बढ़कर UTR या स्क्रीनशॉट जमा करें।"
                )
            }
        }

        fun launchDirectUpi(targetApp: InstalledUpiApp?) {
            if (alreadyPaid) {
                viewModel.showToast(s.t("This booking is already verified as PAID.", "यह बुकिंग पहले ही भुगतान की जा चुकी है।"))
                return
            }
            if (booking.finalAmount <= 0L) {
                viewModel.showToast(s.t("Invalid payable amount for this booking.", "इस बुकिंग की देय राशि मान्य नहीं है।"))
                return
            }
            if (!UpiPaymentHelper.isValidUpiVpa(companySettings.upiId)) {
                viewModel.showToast(s.t("Business UPI ID is not configured correctly.", "व्यवसाय UPI आईडी सही नहीं है।"))
                return
            }

            val attemptRef = UpiPaymentHelper.generateAttemptTransactionRef(booking.bookingCode)
            val uri = UpiPaymentHelper.buildUpiPaymentUri(
                upiId = companySettings.upiId,
                payeeName = companySettings.upiPayeeName,
                amountInr = booking.finalAmount,
                transactionNote = "Healthy Home ${booking.bookingCode}",
                transactionRef = attemptRef
            )
            lastUpiAppName = targetApp?.appName ?: "UPI App"
            val intent = if (targetApp != null) {
                UpiPaymentHelper.buildDirectUpiIntent(uri, targetApp.packageName)
            } else {
                Intent.createChooser(
                    UpiPaymentHelper.buildDirectUpiIntent(uri, null),
                    s.t("Pay ₹${booking.finalAmount} via UPI App", "UPI ऐप से ₹${booking.finalAmount} भुगतान करें")
                )
            }
            runCatching { upiPaymentLauncher.launch(intent) }
                .onFailure {
                    viewModel.showToast(
                        s.t(
                            "No UPI app opened automatically. Please scan or save the QR code above and submit your proof.",
                            "कोई UPI ऐप अपने-आप नहीं खुला। कृपया ऊपर QR स्कैन या सेव करके भुगतान करें।"
                        )
                    )
                }
        }

        val screenshotPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    val res = DeviceMediaHelper.extractDocumentDraft(context, uri, "UPI_SCREENSHOT")
                    res.onSuccess {
                        screenshotB64 = it.previewBase64
                        screenshotName = it.fileName
                        submitError = null
                    }.onFailure {
                        val msg = it.localizedMessage ?: "Failed to attach screenshot"
                        submitError = msg
                        viewModel.showToast(msg)
                    }
                }
            }
        }

        fun submitProofNow() {
            if (submittingProof || isBusy) return
            val validationError = UpiPaymentHelper.validatePaymentProofInput(
                paymentMethod = method,
                upiReference = upiRef,
                hasScreenshot = screenshotB64.isNotBlank()
            )
            if (validationError != null) {
                submitError = validationError
                viewModel.showToast(validationError)
                return
            }
            submitError = null
            submittingProof = true
            viewModel.submitPaymentProof(
                bookingId = booking.id,
                paymentMethod = method,
                upiReference = upiRef,
                screenshotBase64 = screenshotB64,
                notes = notes,
                onError = { errMsg ->
                    submittingProof = false
                    submitError = errMsg
                },
                onDone = {
                    submittingProof = false
                    submitError = null
                    paymentTargetBooking = null
                }
            )
        }

        val paymentOptions = listOf(
            "UPI" to s.t("UPI — Scan QR or UPI App", "UPI — QR स्कैन या UPI ऐप"),
            "CASH" to s.t("Cash Payment", "नकद भुगतान (Cash)")
        )
        val currentPaymentLabel = paymentOptions.firstOrNull { it.first == method }?.second ?: paymentOptions.first().second
        val hasOfficialQr = companySettings.upiQrImageUrl.isNotBlank()
        val isUpiStep1 = !alreadyPaid && method == "UPI" && paymentStep == 0

        AlertDialog(
            onDismissRequest = { if (!submittingProof) paymentTargetBooking = null },
            shape = RoundedCornerShape(22.dp),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = s.t("Pay for ${booking.bookingCode}", "${booking.bookingCode} का भुगतान"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${booking.serviceName} • ₹${booking.finalAmount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (alreadyPaid) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = s.t(
                                    "Payment for this booking is already verified as PAID. You can download your official invoice PDF from Bookings or Payments.",
                                    "इस बुकिंग का भुगतान पहले ही सत्यापित (PAID) है। आप बुकिंग या भुगतान सेक्शन से इनवॉइस PDF डाउनलोड कर सकते हैं।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        if (method == "UPI") {
                            // Clean 2-Step Indicator Chips (Tap to switch smoothly between Pay & Confirm Proof)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = paymentStep == 0,
                                    onClick = { if (!submittingProof) paymentStep = 0 },
                                    label = {
                                        Text(
                                            text = s.t("1. Scan & Pay", "1. QR / भुगतान"),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("payment_step_1_chip")
                                )
                                FilterChip(
                                    selected = paymentStep == 1,
                                    onClick = { if (!submittingProof) paymentStep = 1 },
                                    label = {
                                        Text(
                                            text = s.t("2. Confirm Proof", "2. प्रमाण जमा"),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("payment_step_2_chip")
                                )
                            }
                        }

                        if (method == "CASH" || paymentStep == 0) {
                            DropdownField(
                                label = s.t("Payment Mode", "भुगतान माध्यम"),
                                selected = currentPaymentLabel,
                                options = paymentOptions.map { it.second },
                                onSelect = { chosen ->
                                    method = paymentOptions.firstOrNull { it.second == chosen }?.first ?: "UPI"
                                    submitError = null
                                    paymentStep = 0
                                },
                                testTag = "payment_dialog_method_dropdown"
                            )
                        }

                        if (method == "UPI" && paymentStep == 0) {
                            // STEP 1: Clean QR-first experience (no bulky "no UPI apps" box when QR is configured)
                            if (hasOfficialQr) {
                                OfficialPaymentQrCard(
                                    companySettings = companySettings,
                                    onMessage = viewModel::showToast,
                                    amountInr = booking.finalAmount,
                                    compact = true
                                )
                                OutlinedButton(
                                    onClick = { launchDirectUpi(null) },
                                    shape = AppButtonShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("payment_open_upi_app_optional_button")
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = s.t("Or Open UPI App Directly", "या सीधे UPI ऐप खोलें"),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                DirectUpiAppChooserPanel(
                                    upiId = companySettings.upiId,
                                    payeeName = companySettings.upiPayeeName,
                                    amountInr = booking.finalAmount,
                                    onSelectApp = { app -> launchDirectUpi(app) },
                                    onOpenSystemUpiChooser = { launchDirectUpi(null) },
                                    onCopyUpiId = {
                                        viewModel.showToast(
                                            s.t(
                                                "UPI ID copied (${companySettings.upiId}). Pay ₹${booking.finalAmount} and tap 'I Have Paid'.",
                                                "UPI ID कॉपी हो गई (${companySettings.upiId})। ₹${booking.finalAmount} भुगतान कर आगे बढ़ें।"
                                            )
                                        )
                                    }
                                )
                            }

                            if (upiResultBanner != null) {
                                val bannerBg = when (upiOutcome) {
                                    UpiOutcomeStatus.FAILURE -> MaterialTheme.colorScheme.errorContainer
                                    UpiOutcomeStatus.CANCELLED -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    UpiOutcomeStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                }
                                val bannerFg = when (upiOutcome) {
                                    UpiOutcomeStatus.FAILURE -> MaterialTheme.colorScheme.onErrorContainer
                                    UpiOutcomeStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                                    UpiOutcomeStatus.PENDING -> MaterialTheme.colorScheme.onTertiaryContainer
                                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                                }
                                Surface(
                                    color = bannerBg,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upi_result_status_banner")
                                ) {
                                    Text(
                                        text = upiResultBanner!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = bannerFg,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        } else if (method == "UPI" && paymentStep == 1) {
                            // STEP 2: Focused, uncluttered Confirmation Proof Form (UTR OR Screenshot)
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = s.t(
                                        "Submit either your 12-digit UTR number OR your payment screenshot (or both). Admin will verify and mark your invoice Paid.",
                                        "अपना 12 अंकों का UTR नंबर या भुगतान का स्क्रीनशॉट (या दोनों) जमा करें। एडमिन सत्यापन के बाद इनवॉइस 'Paid' हो जाएगा।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            if (upiResultBanner != null) {
                                val bannerBg = when (upiOutcome) {
                                    UpiOutcomeStatus.FAILURE -> MaterialTheme.colorScheme.errorContainer
                                    UpiOutcomeStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer
                                    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                }
                                val bannerFg = when (upiOutcome) {
                                    UpiOutcomeStatus.FAILURE -> MaterialTheme.colorScheme.onErrorContainer
                                    UpiOutcomeStatus.PENDING -> MaterialTheme.colorScheme.onTertiaryContainer
                                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                                }
                                Surface(
                                    color = bannerBg,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upi_result_status_banner")
                                ) {
                                    Text(
                                        text = upiResultBanner!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = bannerFg,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = upiRef,
                                onValueChange = {
                                    upiRef = it
                                    submitError = null
                                },
                                label = { Text(s.t("UPI UTR / Transaction ID", "UPI UTR / ट्रांज़ैक्शन नंबर")) },
                                placeholder = { Text(s.t("e.g. 412345678901 (optional if screenshot attached)", "जैसे 412345678901 (या स्क्रीनशॉट लगाएँ)")) },
                                singleLine = true,
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                                            if (clip.isNotBlank()) {
                                                upiRef = clip.take(60)
                                                submitError = null
                                            } else {
                                                viewModel.showToast(s.t("Clipboard is empty", "क्लिपबोर्ड खाली है"))
                                            }
                                        },
                                        modifier = Modifier.testTag("paste_utr_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentPaste,
                                            contentDescription = "Paste UTR"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upi_reference_input")
                            )

                            Surface(
                                color = if (screenshotB64.isNotBlank()) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (screenshotB64.isNotBlank()) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (screenshotB64.isNotBlank()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = s.t("Screenshot attached: $screenshotName", "स्क्रीनशॉट संलग्न: $screenshotName"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    screenshotB64 = ""
                                                    screenshotName = ""
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove screenshot",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            screenshotPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = AppButtonShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("attach_payment_screenshot_button")
                                    ) {
                                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (screenshotB64.isBlank()) {
                                                s.t("Attach Payment Screenshot", "भुगतान स्क्रीनशॉट चुनें")
                                            } else {
                                                s.t("Change Screenshot", "स्क्रीनशॉट बदलें")
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text(s.t("Payment Notes (Optional)", "भुगतान टिप्पणी (वैकल्पिक)")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            // CASH Payment Flow (Direct submit)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = s.t(
                                        "Payable in Cash: ₹${booking.finalAmount}. Submit cash notice below so Admin can confirm receipt.",
                                        "नकद देय राशि: ₹${booking.finalAmount}। एडमिन पुष्टि के लिए नीचे नकद सूचना जमा करें।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text(s.t("Payment Notes (Optional)", "भुगतान टिप्पणी (वैकल्पिक)")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (!submitError.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("payment_submit_error_banner")
                            ) {
                                Text(
                                    text = submitError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (!alreadyPaid) {
                    if (isUpiStep1) {
                        Button(
                            onClick = {
                                submitError = null
                                paymentStep = 1
                            },
                            shape = AppButtonShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("payment_i_have_paid_button")
                        ) {
                            Text(
                                text = s.t("I Have Paid →", "भुगतान कर दिया →"),
                                maxLines = 1
                            )
                        }
                    } else {
                        Button(
                            onClick = { submitProofNow() },
                            enabled = !isBusy && !submittingProof,
                            shape = AppButtonShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("submit_payment_proof_button")
                        ) {
                            if (isBusy || submittingProof) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(s.t("Submitting...", "जमा हो रहा है..."), maxLines = 1)
                            } else {
                                Text(
                                    text = if (method == "CASH") s.t("Submit Cash", "नकद जमा करें") else s.t("Submit Payment", "भुगतान जमा करें"),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            },
            dismissButton = {
                if (!alreadyPaid && method == "UPI" && paymentStep == 1) {
                    TextButton(
                        onClick = {
                            if (!submittingProof) {
                                submitError = null
                                paymentStep = 0
                            }
                        },
                        enabled = !submittingProof
                    ) { Text(s.t("← Back to QR", "← QR देखें")) }
                } else {
                    TextButton(
                        onClick = { if (!submittingProof) paymentTargetBooking = null },
                        enabled = !submittingProof
                    ) { Text(if (alreadyPaid) s.t("Close", "बंद करें") else s.cancel) }
                }
            }
        )
    }

    // Review Dialog for Completed Bookings
    reviewTargetBooking?.let { booking ->
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reviewTargetBooking = null },
            title = { Text(s.t("Rate Care Service", "सेवा की समीक्षा करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) HealthyHomeThemeTokens.colors.starAmber else MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text(s.t("Share your feedback", "अपना अनुभव लिखें")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.submitReview(booking.id, rating, comment)
                    reviewTargetBooking = null
                }) { Text(s.submit) }
            },
            dismissButton = {
                TextButton(onClick = { reviewTargetBooking = null }) { Text(s.cancel) }
            }
        )
    }

    // Edit Patient Profile Dialog
    editingPatient?.let { p ->
        var name by remember(p.id) { mutableStateOf(p.fullName) }
        var age by remember(p.id) { mutableStateOf(p.age.toString()) }
        var mobile by remember(p.id) { mutableStateOf(p.mobile) }
        var alt by remember(p.id) { mutableStateOf(p.alternateMobile) }
        var address by remember(p.id) { mutableStateOf(p.completeAddress) }
        var city by remember(p.id) { mutableStateOf(p.city) }
        var district by remember(p.id) { mutableStateOf(p.district) }
        var state by remember(p.id) { mutableStateOf(p.state) }
        var pin by remember(p.id) { mutableStateOf(p.pinCode) }
        var cond by remember(p.id) { mutableStateOf(p.medicalCondition) }
        var instr by remember(p.id) { mutableStateOf(p.additionalInstructions) }

        AlertDialog(
            onDismissRequest = { editingPatient = null },
            title = { Text(s.t("Edit Patient Profile", "मरीज प्रोफ़ाइल संपादित करें")) },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedTextField(name, { name = it }, label = { Text(s.fullName) }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(age, { age = it.filter(Char::isDigit).take(3) }, label = { Text(s.ageLabel) }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(mobile, { mobile = it.filter(Char::isDigit).take(10) }, label = { Text(s.mobileLabel) }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(address, { address = it }, label = { Text(s.completeAddressLabel) }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        DropdownField(
                            label = s.stateLabel,
                            selected = state,
                            options = HealthcareCatalog.indianStates,
                            onSelect = { newState ->
                                state = newState
                                val validDistricts = HealthcareCatalog.districtsForState(newState)
                                if (district !in validDistricts) district = validDistricts.first()
                                val validCities = HealthcareCatalog.citiesForState(newState)
                                if (city !in validCities) city = validCities.first()
                            }
                        )
                    }
                    item {
                        DropdownWithOtherField(
                            label = s.districtLabel,
                            value = district,
                            options = HealthcareCatalog.districtsForState(state),
                            onValueChange = { district = it },
                            otherLabel = s.t("Enter District", "जिला लिखें")
                        )
                    }
                    item {
                        DropdownWithOtherField(
                            label = s.cityLabel,
                            value = city,
                            options = HealthcareCatalog.citiesForState(state),
                            onValueChange = { city = it },
                            otherLabel = s.t("Enter City", "शहर लिखें")
                        )
                    }
                    item {
                        OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(6) }, label = { Text(s.pinCodeLabel) }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(cond, { cond = it }, label = { Text(s.medicalConditionLabel) }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(instr, { instr = it }, label = { Text(s.instructionsLabel) }, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updatePatient(
                        p.id, name, age.toIntOrNull() ?: p.age.toInt(), mobile, alt,
                        address, city, district, state, pin, p.mapsLink, cond, instr
                    ) { editingPatient = null }
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { editingPatient = null }) { Text(s.cancel) }
            }
        )
    }

    // Support & Complaint Dialog
    if (showComplaintDialog) {
        var subject by remember { mutableStateOf(HealthcareCatalog.supportSubjects.first()) }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showComplaintDialog = false },
            title = { Text(s.t("Customer Support & Complaints", "ग्राहक सहायता एवं शिकायत")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DropdownWithOtherField(
                        label = s.t("Support Category / Subject", "सहायता श्रेणी / विषय"),
                        value = subject,
                        options = HealthcareCatalog.supportSubjects,
                        onValueChange = { subject = it },
                        otherLabel = s.t("Enter Custom Subject", "अपना विषय लिखें"),
                        testTag = "support_subject_dropdown"
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(s.t("Describe your issue or request", "अपनी समस्या या अनुरोध लिखें")) },
                        minLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subject.trim().length >= 2 && desc.trim().length >= 4) {
                            viewModel.submitComplaint("PATIENT", subject, desc) {
                                showComplaintDialog = false
                            }
                        } else {
                            viewModel.showToast(s.t("Please fill subject and description.", "कृपया विषय और विवरण भरें।"))
                        }
                    },
                    enabled = !isBusy
                ) { Text(s.submit) }
            },
            dismissButton = {
                TextButton(onClick = { showComplaintDialog = false }) { Text(s.cancel) }
            }
        )
    }

    pendingCropUri?.let { uri ->
        val target = photoTargetPatient
        if (target != null) {
            ProfilePhotoCropPreviewDialog(
                sourceUri = uri,
                onDismiss = {
                    pendingCropUri = null
                    photoTargetPatient = null
                },
                onConfirmDraft = { readyDraft ->
                    pendingCropUri = null
                    photoTargetPatient = null
                    viewModel.updatePatientProfilePhoto(target, readyDraft)
                },
                onError = { msg ->
                    pendingCropUri = null
                    photoTargetPatient = null
                    viewModel.showToast(msg)
                }
            )
        }
    }

    enlargePhotoPatient?.let { p ->
        FullProfilePhotoDialog(
            title = p.fullName,
            subtitle = p.patientCode,
            photoUrl = p.profilePhotoUrl,
            isNurse = false,
            onDismiss = { enlargePhotoPatient = null }
        )
    }

    invoiceTargetBooking?.let { bk ->
        BookingInvoiceDialog(
            booking = bk,
            companySettings = companySettings,
            onDismiss = { invoiceTargetBooking = null },
            onMessage = viewModel::showToast
        )
    }

    changeLocationBooking?.let { bk ->
        ChangeServiceLocationDialog(
            booking = bk,
            isBusy = isBusy,
            onDismiss = { changeLocationBooking = null },
            onSubmitChange = { newLoc, reason ->
                viewModel.patientSubmitLocationChange(
                    booking = bk,
                    newLocation = newLoc,
                    reason = reason
                ) {
                    changeLocationBooking = null
                }
            },
            onMessage = viewModel::showToast
        )
    }
}

@Composable
private fun PatientHomeTab(
    modifier: Modifier,
    primaryPatient: PatientProfile?,
    profileCompletion: Float,
    bookings: List<ServiceBooking>,
    cachedBookingsCount: Int,
    companySettings: com.example.data.model.CompanySettings,
    activeWallpapers: List<AppWallpaper>,
    publishedServices: List<HealthcareService>,
    isBannerVisible: Boolean,
    onBookService: (String) -> Unit,
    onOpenBookings: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSupport: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val currentHour = rememberCurrentHour24(isActive = isBannerVisible)
    val greetingText = GreetingTimeHelper.formatGreeting(
        hour24 = currentHour,
        displayName = primaryPatient?.fullName.orEmpty(),
        fallbackName = s.t("Patient", "मरीज"),
        isHindi = s.isHi
    )
    val activeBookings = bookings.filter { it.status !in setOf("COMPLETED", "CANCELLED", "REJECTED") }

    LaunchedEffect(publishedServices) {
        ServiceImagePrefetcher.prefetchThumbnails(
            context = context,
            imageUrls = publishedServices.map { it.imageUrl }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Welcome Hero Card (Existing foreground layout preserved; background slides Admin wallpapers R->L)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(176.dp)) {
                    SlidingWallpaperBackground(
                        wallpapers = activeWallpapers,
                        isVisible = isBannerVisible,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ProfileAvatar(
                                photoUrl = primaryPatient?.profilePhotoUrl.orEmpty(),
                                name = primaryPatient?.fullName ?: "Patient",
                                isNurse = false,
                                size = 54.dp,
                                onClick = onOpenProfile,
                                modifier = Modifier.testTag("patient_home_avatar")
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = greetingText,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("patient_greeting_text")
                                )
                                Text(
                                    text = s.tagline,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HealthyHomeThemeTokens.colors.heroTaglineAccent
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${s.t("Profile Completion", "प्रोफ़ाइल पूर्णता")}: ${(profileCompletion * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { profileCompletion },
                                    color = HealthyHomeThemeTokens.colors.heroProgressAccent,
                                    trackColor = Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.fillMaxWidth(0.75f).height(6.dp).clip(RoundedCornerShape(50))
                                )
                            }
                            FilledTonalButton(
                                onClick = { onBookService(publishedServices.firstOrNull()?.id.orEmpty()) },
                                shape = AppButtonShape,
                                modifier = Modifier.testTag("home_quick_book_button")
                            ) {
                                Text(s.navBook)
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Strip
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickStatCard(
                    label = s.t("Active Bookings", "सक्रिय बुकिंग्स"),
                    value = activeBookings.size.toString(),
                    onClick = onOpenBookings,
                    modifier = Modifier.weight(1f)
                )
                QuickStatCard(
                    label = s.t("Total Bookings", "कुल बुकिंग्स"),
                    value = maxOf(bookings.size, cachedBookingsCount).toString(),
                    onClick = onOpenBookings,
                    modifier = Modifier.weight(1f)
                )
                QuickStatCard(
                    label = s.t("Payments & Rx", "भुगतान/दवा"),
                    value = s.t("Open", "खोलें"),
                    onClick = onOpenPayments,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Dynamic Live Healthcare Services Catalogue (Admin-managed from Firestore)
        item {
            SectionHeader(
                icon = Icons.Default.LocalHospital,
                title = s.t("Home Healthcare Services", "होम हेल्थकेयर सेवाएँ"),
                subtitle = s.t(
                    "Live verified services & pricing • Travel charges included",
                    "लाइव सत्यापित सेवाएँ एवं मूल्य • यात्रा शुल्क शामिल"
                )
            )
        }

        if (publishedServices.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = s.t("Services Catalog Updating", "सेवा सूची अपडेट हो रही है"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = s.t(
                                "Published home healthcare services will appear here automatically as soon as Admin publishes them.",
                                "एडमिन द्वारा प्रकाशित होते ही होम हेल्थकेयर सेवाएँ यहाँ स्वतः दिखाई देंगी।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(publishedServices, key = { it.id }) { svc ->
                CustomerServiceCatalogCard(
                    service = svc,
                    onSelect = { onBookService(svc.id) }
                )
            }
        }

        // Support & Ranchi HQ Card
        item {
            CompanyContactCard(settings = companySettings)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenSupport,
                shape = AppButtonShape,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("raise_support_ticket_button")
            ) {
                Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(s.t("Submit Support / Complaint Ticket", "सहायता या शिकायत टिकट दर्ज करें"))
            }
        }
    }
}

@Composable
private fun QuickStatCard(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PatientBookServiceTab(
    modifier: Modifier,
    patients: List<PatientProfile>,
    publishedServices: List<HealthcareService>,
    initialServiceId: String,
    isBusy: Boolean,
    onAddFamilyPatient: () -> Unit,
    onMessage: (String) -> Unit,
    onCreateDynamicBooking: (
        patient: PatientProfile,
        serviceId: String,
        pricingModel: ServicePricingModel,
        quantity: Long,
        couponCode: String,
        serviceAddress: String,
        mapsLink: String,
        startDate: String,
        preferredShift: String,
        medicalRequirements: String,
        additionalInstructions: String,
        paymentMethod: String,
        structuredLocation: StructuredServiceLocation?,
        onError: (String) -> Unit,
        onSubmitted: (String) -> Unit
    ) -> Unit
) {
    val s = appStrings()
    var isSubmitting by rememberSaveable { mutableStateOf(false) }
    var submitError by rememberSaveable { mutableStateOf<String?>(null) }
    val defaultDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var selectedPatientIndex by rememberSaveable { mutableIntStateOf(0) }
    val activePatient = patients.getOrNull(selectedPatientIndex) ?: patients.firstOrNull()

    var selectedServiceId by rememberSaveable(initialServiceId, publishedServices.size) {
        mutableStateOf(
            publishedServices.firstOrNull { it.id == initialServiceId }?.id
                ?: publishedServices.firstOrNull()?.id.orEmpty()
        )
    }
    val selectedService = publishedServices.firstOrNull { it.id == selectedServiceId }
        ?: publishedServices.firstOrNull()

    val enabledModels = remember(selectedService) {
        selectedService?.enabledPricingModels().orEmpty()
    }
    var selectedPricingModelCode by rememberSaveable(selectedService?.id) {
        mutableStateOf(enabledModels.firstOrNull()?.code ?: ServicePricingModel.DAILY.code)
    }
    val activePricingModel = enabledModels.firstOrNull { it.code == selectedPricingModelCode }
        ?: enabledModels.firstOrNull()

    var quantityText by rememberSaveable(selectedService?.id, activePricingModel?.code) {
        mutableStateOf("1")
    }
    var couponCodeInput by rememberSaveable(selectedService?.id) { mutableStateOf("") }

    val initialStructuredLocation = remember(activePatient?.id) {
        StructuredServiceLocation(
            street = activePatient?.completeAddress.orEmpty(),
            area = activePatient?.district.orEmpty(),
            city = activePatient?.city.orEmpty().ifBlank { "Ranchi" },
            pinCode = activePatient?.pinCode.orEmpty(),
            locationSource = "MANUAL"
        )
    }
    var confirmedStructuredLocation by remember(activePatient?.id) {
        mutableStateOf<StructuredServiceLocation?>(null)
    }
    var serviceAddress by rememberSaveable(activePatient?.id) {
        mutableStateOf(initialStructuredLocation.formattedAddress())
    }
    var mapsLink by rememberSaveable(activePatient?.id) { mutableStateOf(activePatient?.mapsLink ?: "") }
    var startDate by rememberSaveable { mutableStateOf(defaultDate) }
    var shift by rememberSaveable { mutableStateOf(HealthcareCatalog.shiftOptions.first()) }
    var medReq by rememberSaveable { mutableStateOf(activePatient?.medicalCondition ?: "") }
    var instructions by rememberSaveable { mutableStateOf(activePatient?.additionalInstructions ?: "") }
    var paymentMethod by rememberSaveable { mutableStateOf("UPI") }

    val maxQty = when (activePricingModel) {
        ServicePricingModel.FIXED -> 1L
        ServicePricingModel.DAILY -> 365L
        ServicePricingModel.WEEKLY -> 52L
        ServicePricingModel.MONTHLY -> 12L
        null -> 1L
    }
    val effectiveQty = if (activePricingModel == ServicePricingModel.FIXED) {
        1L
    } else {
        (quantityText.toLongOrNull() ?: 1L).coerceIn(1L, maxQty)
    }

    val liveQuote = remember(selectedService, activePricingModel, effectiveQty, couponCodeInput) {
        if (selectedService != null && activePricingModel != null) {
            ServicePricingEngine.calculateQuote(
                service = selectedService,
                pricingModel = activePricingModel,
                requestedQuantity = effectiveQty,
                enteredCouponCode = couponCodeInput
            ).getOrNull()
        } else {
            null
        }
    }

    val patientLabels = remember(patients) { patients.map { "${it.fullName} (${it.patientCode})" } }
    val bookingPaymentModes = listOf(
        "UPI" to s.t("UPI — Pay Directly via UPI App", "UPI — सीधे UPI ऐप से भुगतान"),
        "CASH" to s.t("Cash", "नकद (Cash)")
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.bookingPendingBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (activePatient == null) {
            item {
                Button(onClick = onAddFamilyPatient, modifier = Modifier.fillMaxWidth()) {
                    Text(s.t("Complete Patient Profile First", "पहले मरीज प्रोफ़ाइल पूरा करें"))
                }
            }
            return@LazyColumn
        }

        if (selectedService == null) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = s.t("No Published Services Available Yet", "अभी कोई प्रकाशित सेवा उपलब्ध नहीं है"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = s.t(
                                "Please check back once our Admin team publishes healthcare services, or call our Ranchi office for immediate care.",
                                "एडमिन द्वारा सेवाएँ प्रकाशित किए जाने के बाद पुनः जाँचें।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            return@LazyColumn
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.t("Patient / Family Member", "मरीज / परिवार सदस्य"), style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = onAddFamilyPatient) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(s.t("Add Family Member", "परिवार सदस्य जोड़ें"))
                }
            }
            DropdownField(
                label = s.t("Select Patient Profile", "मरीज प्रोफ़ाइल चुनें"),
                selected = patientLabels.getOrElse(selectedPatientIndex) { patientLabels.first() },
                options = patientLabels,
                onSelect = { chosen ->
                    val idx = patientLabels.indexOf(chosen)
                    if (idx >= 0) {
                        selectedPatientIndex = idx
                        val p = patients[idx]
                        serviceAddress = "${p.completeAddress}, ${p.city}, ${p.district} - ${p.pinCode}"
                        mapsLink = p.mapsLink
                    }
                },
                testTag = "booking_patient_dropdown"
            )
        }

        item {
            val serviceOptions = publishedServices.map { it.name }
            DropdownField(
                label = s.serviceRequiredLabel,
                selected = selectedService.name,
                options = serviceOptions,
                onSelect = { pickedName ->
                    publishedServices.firstOrNull { it.name == pickedName }?.let { svc ->
                        selectedServiceId = svc.id
                        selectedPricingModelCode = svc.enabledPricingModels().firstOrNull()?.code
                            ?: ServicePricingModel.DAILY.code
                        quantityText = "1"
                        couponCodeInput = ""
                    }
                },
                testTag = "booking_service_dropdown"
            )
        }

        // Selected Service Visual Preview
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ServiceImageBanner(
                        imageUrl = selectedService.imageUrl,
                        serviceName = selectedService.name,
                        aspectRatio = 2.0f,
                        quality = ServiceImageQuality.FULL
                    )
                    Text(
                        text = selectedService.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Pricing Model Selection (ONLY Admin-enabled models; NO hourly pricing)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = s.t("Choose Pricing Option", "मूल्य विकल्प चुनें"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    enabledModels.forEach { model ->
                        val rate = selectedService.priceFor(model) ?: 0L
                        val selected = activePricingModel == model
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedPricingModelCode = model.code
                                quantityText = "1"
                            },
                            label = {
                                Text(
                                    text = "${model.code.lowercase().replaceFirstChar { it.uppercase() }} ₹$rate",
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("booking_model_chip_${model.code}")
                        )
                    }
                }
            }
        }

        // Dynamic Quantity / Duration Selector (Hidden/Locked for FIXED)
        if (activePricingModel != null && activePricingModel != ServicePricingModel.FIXED) {
            item {
                val unitTitle = when (activePricingModel) {
                    ServicePricingModel.DAILY -> s.t("Number of Days (1–365)", "दिनों की संख्या (1–365)")
                    ServicePricingModel.WEEKLY -> s.t("Number of Weeks (1–52)", "सप्ताह की संख्या (1–52)")
                    ServicePricingModel.MONTHLY -> s.t("Number of Months (1–12)", "महीनों की संख्या (1–12)")
                    ServicePricingModel.FIXED -> ""
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val next = (effectiveQty - 1L).coerceAtLeast(1L)
                            quantityText = next.toString()
                        },
                        shape = AppButtonShape,
                        modifier = Modifier.height(50.dp)
                    ) { Text("−") }

                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { raw ->
                            val digits = raw.filter(Char::isDigit).take(3)
                            quantityText = digits
                        },
                        label = { Text(unitTitle) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("booking_quantity_input")
                    )

                    OutlinedButton(
                        onClick = {
                            val next = (effectiveQty + 1L).coerceAtMost(maxQty)
                            quantityText = next.toString()
                        },
                        shape = AppButtonShape,
                        modifier = Modifier.height(50.dp)
                    ) { Text("+") }
                }
            }
        }

        // Service-Specific Coupon Input (only when Admin configured a coupon on this service)
        if (selectedService.discountEnabled && selectedService.couponCode.isNotBlank()) {
            item {
                OutlinedTextField(
                    value = couponCodeInput,
                    onValueChange = { if (it.length <= 40) couponCodeInput = it.uppercase(Locale.US) },
                    label = { Text(s.t("Offer Coupon Code (For This Service)", "ऑफर कूपन कोड (इस सेवा के लिए)")) },
                    placeholder = { Text("Enter coupon code") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_coupon_input")
                )
            }
        }

        item {
            ServiceLocationSelector(
                initialLocation = confirmedStructuredLocation ?: initialStructuredLocation,
                isConfirmed = confirmedStructuredLocation != null,
                onLocationConfirmed = { confirmed ->
                    confirmedStructuredLocation = confirmed
                    serviceAddress = confirmed.formattedAddress()
                    mapsLink = confirmed.mapsUrl()
                },
                onMessage = onMessage
            )
        }

        item {
            DatePickerDropdownField(
                label = s.startDateLabel,
                isoDate = startDate,
                onDateChange = { startDate = it },
                testTag = "booking_start_date_picker"
            )
        }

        item {
            DropdownField(
                label = s.shiftLabel,
                selected = shift,
                options = HealthcareCatalog.shiftOptions,
                onSelect = { shift = it }
            )
        }

        item {
            OutlinedTextField(
                value = medReq,
                onValueChange = { medReq = it },
                label = { Text(s.medicalConditionLabel) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text(s.instructionsLabel) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            val currentPayLabel = bookingPaymentModes.firstOrNull { it.first == paymentMethod }?.second
                ?: bookingPaymentModes.first().second
            DropdownField(
                label = s.t("Preferred Payment Mode", "पसंदीदा भुगतान माध्यम"),
                selected = currentPayLabel,
                options = bookingPaymentModes.map { it.second },
                onSelect = { chosen ->
                    paymentMethod = bookingPaymentModes.firstOrNull { it.second == chosen }?.first ?: "UPI"
                },
                testTag = "booking_payment_mode_dropdown"
            )
        }

        if (liveQuote != null) {
            item {
                ServicePriceBreakdownCard(
                    quote = liveQuote,
                    minBookingAmount = selectedService.minBookingAmount,
                    offerEndDate = selectedService.discountEndDate
                )
            }
        }

        item {
            val effectiveSubmitting = isSubmitting || isBusy
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (liveQuote != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.t("Total Payable", "कुल देय राशि"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = s.t("Pending Admin Approval", "एडमिन स्वीकृति के बाद पुष्टि"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "₹${liveQuote.finalPayableAmount}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (!submitError.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("booking_submit_error_banner")
                        ) {
                            Text(
                                text = submitError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (effectiveSubmitting) return@Button
                            when {
                                serviceAddress.trim().length < 4 -> {
                                    val msg = s.t("Enter complete service address.", "कृपया पूरा सेवा पता दर्ज करें।")
                                    submitError = msg
                                    onMessage(msg)
                                }
                                activePricingModel == null || liveQuote == null -> {
                                    val msg = s.t("Select a valid pricing option.", "कृपया मान्य मूल्य विकल्प चुनें।")
                                    submitError = msg
                                    onMessage(msg)
                                }
                                else -> {
                                    submitError = null
                                    isSubmitting = true
                                    val finalLocation = confirmedStructuredLocation ?: initialStructuredLocation.copy(
                                        street = serviceAddress.trim()
                                    )
                                    val resolvedAddr = finalLocation.formattedAddress().ifBlank { serviceAddress }
                                    val resolvedMaps = finalLocation.mapsUrl().ifBlank { mapsLink }
                                    onCreateDynamicBooking(
                                        activePatient,
                                        selectedService.id,
                                        activePricingModel,
                                        effectiveQty,
                                        couponCodeInput.trim(),
                                        resolvedAddr,
                                        resolvedMaps,
                                        startDate,
                                        shift,
                                        medReq,
                                        instructions,
                                        paymentMethod,
                                        finalLocation,
                                        { errMsg ->
                                            isSubmitting = false
                                            submitError = errMsg
                                        },
                                        { _ ->
                                            isSubmitting = false
                                            submitError = null
                                        }
                                    )
                                }
                            }
                        },
                        enabled = !effectiveSubmitting && liveQuote != null,
                        shape = AppLargeButtonShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("submit_booking_button")
                    ) {
                        if (effectiveSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = s.t("Submitting Request...", "अनुरोध भेजा जा रहा है..."),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = s.t("Request Service Booking", "सेवा बुकिंग अनुरोध भेजें"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = s.t(
                            "Your booking will be created with PENDING status until reviewed and approved by our Admin team.",
                            "आपकी बुकिंग 'लंबित (PENDING)' स्थिति में बनेगी और एडमिन टीम की स्वीकृति के बाद कन्फ़र्म होगी।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PatientBookingsTab(
    modifier: Modifier,
    bookings: List<ServiceBooking>,
    locationChanges: List<BookingLocationChangeRequest>,
    onCancelBooking: (String) -> Unit,
    onPayBooking: (ServiceBooking) -> Unit,
    onViewInvoice: (ServiceBooking) -> Unit,
    onReviewBooking: (ServiceBooking) -> Unit,
    onChangeLocation: (ServiceBooking) -> Unit
) {
    val s = appStrings()
    var filter by rememberSaveable { mutableStateOf("ALL") }
    val filtered = remember(bookings, filter) {
        when (filter) {
            "ACTIVE" -> bookings.filter { it.status !in setOf("COMPLETED", "CANCELLED", "REJECTED") }
            "PAST" -> bookings.filter { it.status in setOf("COMPLETED", "CANCELLED", "REJECTED") }
            else -> bookings
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter == "ALL", onClick = { filter = "ALL" }, label = { Text("${s.all} (${bookings.size})") })
                FilterChip(selected = filter == "ACTIVE", onClick = { filter = "ACTIVE" }, label = { Text(s.t("Active", "सक्रिय")) })
                FilterChip(selected = filter == "PAST", onClick = { filter = "PAST" }, label = { Text(s.t("History", "इतिहास")) })
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = s.t("No service bookings found yet. Tap Book Care to schedule a nurse.", "अभी कोई बुकिंग नहीं मिली। नर्स बुक करने के लिए 'बुक करें' चुनें।"),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { bk ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bk.serviceName, style = MaterialTheme.typography.titleMedium)
                            Text("${bk.bookingCode} • ${bk.patientName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        StatusBadge(status = bk.status)
                    }

                    BookingWorkflowStepper(currentStatus = bk.status)

                    Text(
                        text = "${s.t("Start", "आरंभ")}: ${bk.startDate} • ${bk.preferredShift} (${bk.durationDays} ${s.t("days", "दिन")})",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "${s.t("Address", "पता")}: ${bk.serviceAddress}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (bk.assignedNurseName.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${s.t("Assigned Caregiver", "नियुक्त नर्स")}: ${bk.assignedNurseName} (${bk.assignedNurseCode})",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (bk.adminNotes.isNotBlank()) {
                        Text(
                            text = "${s.t("Admin Note", "एडमिन टिप्पणी")}: ${bk.adminNotes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("₹${bk.finalAmount} (${bk.paymentMethod})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (bk.pricingVersion > 0L) {
                                Text(
                                    text = "${bk.pricingModel} • GST ₹${bk.gstAmount} • Travel Included",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusBadge(status = bk.paymentStatus)
                    }

                    val latestLocChange = locationChanges.firstOrNull { it.bookingId == bk.id }
                    if (latestLocChange != null) {
                        val badgeColor = when (latestLocChange.status) {
                            LocationChangeStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer
                            LocationChangeStatus.APPROVED, LocationChangeStatus.APPLIED_DIRECT -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.errorContainer
                        }
                        Surface(
                            color = badgeColor,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (latestLocChange.status) {
                                    LocationChangeStatus.PENDING ->
                                        s.t("Location Change: Pending Admin Approval (${latestLocChange.requestedAddress})", "लोकेशन बदलाव: एडमिन स्वीकृति लंबित (${latestLocChange.requestedAddress})")
                                    LocationChangeStatus.APPROVED, LocationChangeStatus.APPLIED_DIRECT ->
                                        s.t("Service Location Updated: ${latestLocChange.requestedAddress}", "सेवा लोकेशन अपडेट हुआ: ${latestLocChange.requestedAddress}")
                                    else ->
                                        s.t("Location Change Rejected: ${latestLocChange.adminRemarks.ifBlank { "Please contact support" }}", "लोकेशन बदलाव अस्वीकृत: ${latestLocChange.adminRemarks}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onViewInvoice(bk) },
                            shape = AppButtonShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("patient_booking_invoice_btn_${bk.id}")
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = "Download Invoice PDF", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.t("Invoice PDF", "इनवॉइस PDF"), maxLines = 1)
                        }
                        if (bk.status !in setOf("CANCELLED", "REJECTED") && bk.paymentStatus in setOf("UNPAID", "PARTIALLY_PAID")) {
                            FilledTonalButton(
                                onClick = { onPayBooking(bk) },
                                shape = AppButtonShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("patient_booking_pay_btn_${bk.id}")
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.t("Pay", "भुगतान"), maxLines = 1)
                            }
                        }
                        if (bk.status !in setOf("COMPLETED", "CANCELLED", "REJECTED")) {
                            OutlinedButton(
                                onClick = { onCancelBooking(bk.id) },
                                shape = AppButtonShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(s.cancel, maxLines = 1)
                            }
                        }
                        if (bk.status == "COMPLETED" && bk.rating == 0L) {
                            Button(
                                onClick = { onReviewBooking(bk) },
                                shape = AppButtonShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(s.t("Review", "समीक्षा"), maxLines = 1)
                            }
                        }
                    }

                    if (bk.status !in setOf("COMPLETED", "CANCELLED", "REJECTED")) {
                        OutlinedButton(
                            onClick = { onChangeLocation(bk) },
                            shape = AppButtonShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("patient_booking_change_location_btn_${bk.id}")
                        ) {
                            Icon(Icons.Default.EditLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.t("Change Service Location", "सेवा लोकेशन बदलें"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PatientPaymentsAndMedicineTab(
    modifier: Modifier,
    bookings: List<ServiceBooking>,
    medicineOrders: List<com.example.data.model.MedicineOrder>,
    companySettings: com.example.data.model.CompanySettings,
    primaryPatient: PatientProfile?,
    isBusy: Boolean,
    onSubmitBookingPayment: (ServiceBooking) -> Unit,
    onViewInvoice: (ServiceBooking) -> Unit,
    onPlaceMedicineOrder: (
        patientName: String,
        deliveryAddress: String,
        medicineList: String,
        rxDraft: PendingDocumentDraft?,
        notes: String,
        paymentMethod: String,
        onDone: () -> Unit
    ) -> Unit,
    onMessage: (String) -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var medList by rememberSaveable { mutableStateOf("") }
    var medNotes by rememberSaveable { mutableStateOf("") }
    var medPayMethod by rememberSaveable { mutableStateOf("CASH") }
    var rxDraft by remember { mutableStateOf<PendingDocumentDraft?>(null) }

    val nextUnpaidBooking = remember(bookings) {
        bookings.firstOrNull {
            it.paymentStatus in setOf("UNPAID", "PARTIALLY_PAID") && it.status !in setOf("CANCELLED", "REJECTED")
        }
    }

    val quickUpiLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val parsed = UpiPaymentHelper.parseActivityResult(result.resultCode, result.data)
        val target = nextUnpaidBooking
        when (parsed.outcomeStatus) {
            UpiOutcomeStatus.SUCCESS -> {
                if (target != null) {
                    onSubmitBookingPayment(
                        if (parsed.bestReference.isNotBlank()) target.copy(upiReference = parsed.bestReference, paymentMethod = "UPI")
                        else target.copy(paymentMethod = "UPI")
                    )
                }
                onMessage(
                    s.t(
                        "UPI app reported SUCCESS. Confirm the UTR and tap Submit — Admin verification is required before marking Paid.",
                        "UPI ऐप ने भुगतान सफल बताया। UTR जाँचें और जमा करें — एडमिन सत्यापन के बाद ही 'Paid' होगा।"
                    )
                )
            }
            UpiOutcomeStatus.PENDING -> {
                if (target != null) {
                    onSubmitBookingPayment(
                        if (parsed.bestReference.isNotBlank()) target.copy(upiReference = parsed.bestReference, paymentMethod = "UPI")
                        else target.copy(paymentMethod = "UPI")
                    )
                }
                onMessage(
                    s.t(
                        "UPI payment is PENDING. Check your UPI app history before retrying, and submit the UTR for Admin verification.",
                        "UPI भुगतान लंबित (Pending) है। दोबारा भुगतान से पहले UPI हिस्ट्री जाँचें और UTR जमा करें।"
                    )
                )
            }
            UpiOutcomeStatus.FAILURE -> {
                onMessage(
                    s.t(
                        "UPI payment failed${if (parsed.responseCode.isNotBlank()) " (Code: ${parsed.responseCode})" else ""}. Try another UPI app or use Copy UPI ID inside Pay Now.",
                        "UPI भुगतान विफल रहा। दूसरा UPI ऐप आज़माएँ या 'भुगतान करें' में जाकर UPI ID कॉपी करें।"
                    )
                )
            }
            UpiOutcomeStatus.CANCELLED -> {
                onMessage(s.t("UPI payment was cancelled.", "UPI भुगतान रद्द कर दिया गया।"))
            }
            UpiOutcomeStatus.UNKNOWN -> {
                if (target != null) {
                    onSubmitBookingPayment(target.copy(paymentMethod = "UPI"))
                }
                onMessage(
                    s.t(
                        "Returned from UPI app. If debited, enter your 12-digit UTR and submit for Admin verification.",
                        "UPI ऐप से वापस आ गए। यदि पैसे कट गए हैं, तो 12 अंकों का UTR दर्ज कर जमा करें।"
                    )
                )
            }
        }
    }

    fun launchQuickUpi(targetApp: InstalledUpiApp?) {
        val target = nextUnpaidBooking
        if (target == null || target.finalAmount <= 0L) {
            onMessage(s.t("No unpaid booking is due right now.", "अभी कोई लंबित बिल नहीं है।"))
            return
        }
        if (!UpiPaymentHelper.isValidUpiVpa(companySettings.upiId)) {
            onMessage(s.t("Business UPI ID is not configured properly.", "व्यवसाय UPI आईडी सही नहीं है।"))
            return
        }
        val attemptRef = UpiPaymentHelper.generateAttemptTransactionRef(target.bookingCode)
        val uri = UpiPaymentHelper.buildUpiPaymentUri(
            upiId = companySettings.upiId,
            payeeName = companySettings.upiPayeeName,
            amountInr = target.finalAmount,
            transactionNote = "Healthy Home ${target.bookingCode}",
            transactionRef = attemptRef
        )
        val intent = if (targetApp != null) {
            UpiPaymentHelper.buildDirectUpiIntent(uri, targetApp.packageName)
        } else {
            Intent.createChooser(
                UpiPaymentHelper.buildDirectUpiIntent(uri, null),
                s.t("Pay ₹${target.finalAmount} via UPI App", "UPI ऐप से ₹${target.finalAmount} भुगतान करें")
            )
        }
        runCatching { quickUpiLauncher.launch(intent) }
            .onFailure {
                onMessage(
                    s.t(
                        "No UPI app found on this device. Install Google Pay, PhonePe, Paytm, or BHIM.",
                        "इस फ़ोन में कोई UPI ऐप नहीं मिला। कृपया Google Pay, PhonePe, Paytm या BHIM इंस्टॉल करें।"
                    )
                )
            }
    }

    val rxPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = DeviceMediaHelper.extractDocumentDraft(context, uri, "DOCTOR_PRESCRIPTION")
                res.onSuccess { rxDraft = it }
                    .onFailure { onMessage(it.localizedMessage ?: "Failed to attach prescription") }
            }
        }
    }

    val medPayOptions = listOf(
        "CASH" to s.t("Cash on Delivery", "कैश ऑन डिलीवरी"),
        "UPI" to s.t("UPI — Direct App Payment", "UPI — सीधे ऐप से भुगतान")
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Direct In-App UPI App Suggestions Card (with Copy UPI ID fallback)
        item {
            DirectUpiQuickPayCard(
                companySettings = companySettings,
                pendingAmountInr = nextUnpaidBooking?.finalAmount ?: 0L,
                pendingLabel = nextUnpaidBooking?.let {
                    s.t(
                        "Next due: ${it.bookingCode} (${it.serviceName}) • Tap any UPI app or Copy UPI ID",
                        "लंबित बिल: ${it.bookingCode} (${it.serviceName}) • UPI ऐप चुनें या UPI ID कॉपी करें"
                    )
                },
                onSelectApp = { app -> launchQuickUpi(app) },
                onOpenSystemUpiChooser = { launchQuickUpi(null) },
                onCopyUpiId = {
                    onMessage(
                        s.t(
                            "UPI ID copied (${companySettings.upiId}). After paying, tap Pay Now to submit your UTR.",
                            "UPI ID कॉपी हो गई (${companySettings.upiId})। भुगतान के बाद 'भुगतान करें' पर टैप कर UTR दर्ज करें।"
                        )
                    )
                }
            )
        }

        if (companySettings.upiQrImageUrl.isNotBlank()) {
            item {
                OfficialPaymentQrCard(
                    companySettings = companySettings,
                    onMessage = onMessage,
                    amountInr = nextUnpaidBooking?.finalAmount?.takeIf { it > 0L }
                )
            }
        }

        // Booking Payment Receipts & History
        item {
            SectionHeader(Icons.Default.ReceiptLong, s.t("Payment Receipts & History", "भुगतान रसीदें एवं इतिहास"))
        }

        if (bookings.isEmpty()) {
            item {
                Text(s.t("No payment records yet.", "अभी कोई भुगतान रिकॉर्ड नहीं है।"), style = MaterialTheme.typography.bodySmall)
            }
        } else {
            items(bookings, key = { "pay_${it.id}" }) { bk ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BrandLogoBadge(size = 26.dp)
                                Text(
                                    text = "${bk.bookingCode} • ${bk.serviceName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusBadge(bk.paymentStatus)
                        }
                        val receiptLine = if (bk.pricingVersion > 0L) {
                            "Taxable ₹${bk.taxableAmount} + GST (${ServicePricingEngine.formatRate(bk.gstRatePercent)}%) ₹${bk.gstAmount} • Travel Included = Final ₹${bk.finalAmount}"
                        } else {
                            "Service ₹${bk.serviceAmount} + Extra ₹${bk.additionalCharges} - Disc ₹${bk.discount} = Final ₹${bk.finalAmount}"
                        }
                        Text(
                            text = receiptLine,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (bk.upiReference.isNotBlank()) {
                            Text("UTR/Ref: ${bk.upiReference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onViewInvoice(bk) },
                                shape = AppButtonShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("patient_payment_invoice_btn_${bk.id}")
                            ) {
                                Icon(Icons.Default.ReceiptLong, contentDescription = "Download Invoice PDF", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.t("Download Invoice", "इनवॉइस PDF"), maxLines = 1)
                            }
                            if (bk.paymentStatus in setOf("UNPAID", "PARTIALLY_PAID") && bk.status !in setOf("CANCELLED", "REJECTED")) {
                                FilledTonalButton(
                                    onClick = { onSubmitBookingPayment(bk) },
                                    shape = AppButtonShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("patient_payment_pay_now_btn_${bk.id}")
                                ) {
                                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.t("Pay Now", "भुगतान करें"), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Medicine Order Form
        item {
            SectionHeader(
                Icons.Default.Medication,
                s.t("Order Medicines at Home", "घर पर दवा मँगवाएँ"),
                s.t("Attach prescription & list medicines for Ranchi home delivery", "राँची में होम डिलीवरी के लिए पर्चा व दवाइयों की सूची दें")
            )
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = medList,
                        onValueChange = { medList = it },
                        label = { Text(s.t("Medicines & Dosage *", "दवाइयों के नाम व मात्रा *")) },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("medicine_list_input")
                    )
                    OutlinedTextField(
                        value = medNotes,
                        onValueChange = { medNotes = it },
                        label = { Text(s.instructionsLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { rxPicker.launch(arrayOf("application/pdf", "image/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(rxDraft?.fileName ?: s.t("Attach Doctor Prescription (PDF/Image)", "डॉक्टर का पर्चा संलग्न करें"))
                    }
                    val currentMedPayLabel = medPayOptions.firstOrNull { it.first == medPayMethod }?.second ?: medPayOptions.first().second
                    DropdownField(
                        label = s.t("Payment Method", "भुगतान माध्यम"),
                        selected = currentMedPayLabel,
                        options = medPayOptions.map { it.second },
                        onSelect = { chosen ->
                            medPayMethod = medPayOptions.firstOrNull { it.second == chosen }?.first ?: "CASH"
                        },
                        testTag = "medicine_payment_method_dropdown"
                    )
                    Button(
                        onClick = {
                            val addr = primaryPatient?.let { "${it.completeAddress}, ${it.city} - ${it.pinCode}" } ?: "Ranchi, Jharkhand"
                            if (medList.trim().length < 2) {
                                onMessage(s.t("Enter medicine details.", "कृपया दवाइयों का विवरण लिखें।"))
                            } else {
                                onPlaceMedicineOrder(
                                    primaryPatient?.fullName ?: "Patient",
                                    addr, medList, rxDraft, medNotes, medPayMethod
                                ) {
                                    medList = ""
                                    medNotes = ""
                                    rxDraft = null
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = AppLargeButtonShape,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_medicine_order_button")
                    ) {
                        Text(s.t("Place Medicine Order", "दवा ऑर्डर भेजें"))
                    }
                }
            }
        }

        items(medicineOrders, key = { it.id }) { order ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${order.orderCode} • ${order.patientName}", style = MaterialTheme.typography.titleSmall)
                        StatusBadge(order.status)
                    }
                    Text(order.medicineList, style = MaterialTheme.typography.bodySmall)
                    if (order.estimatedAmount > 0L) {
                        Text("₹${order.estimatedAmount} • ${order.paymentStatus}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun PatientProfileTab(
    modifier: Modifier,
    patients: List<PatientProfile>,
    documents: List<com.example.data.model.UserDocument>,
    complaints: List<com.example.data.model.SupportComplaint>,
    companySettings: com.example.data.model.CompanySettings,
    photoUploadState: ProfilePhotoUploadState,
    onAddFamilyPatient: () -> Unit,
    onEditPatient: (PatientProfile) -> Unit,
    onChangePhoto: (PatientProfile) -> Unit,
    onViewPhoto: (PatientProfile) -> Unit,
    onUploadDoc: (PendingDocumentDraft) -> Unit,
    onDeleteDoc: (String) -> Unit,
    onOpenSupport: () -> Unit,
    onMessage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val extraDocPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = DeviceMediaHelper.extractDocumentDraft(context, uri, "MEDICAL_REPORT")
                res.onSuccess { onUploadDoc(it) }
                    .onFailure { onMessage(it.localizedMessage ?: "Upload failed") }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (photoUploadState.inProgress) {
            item {
                ProfilePhotoUploadBanner(uploadState = photoUploadState)
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(s.t("Family Patient Profiles (${patients.size})", "परिवार मरीज प्रोफ़ाइल (${patients.size})"), style = MaterialTheme.typography.titleMedium)
                FilledTonalButton(onClick = onAddFamilyPatient) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(s.t("Add", "जोड़ें"))
                }
            }
        }

        items(patients, key = { it.id }) { p ->
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatar(
                            photoUrl = p.profilePhotoUrl,
                            name = p.fullName,
                            isNurse = false,
                            size = 60.dp,
                            onClick = { onViewPhoto(p) },
                            modifier = Modifier.testTag("patient_profile_avatar_${p.id}")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${p.patientCode} • ${p.age} yrs • ${p.gender}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        StatusBadge(p.registrationStatus)
                    }
                    Text("${s.t("Mobile", "मोबाइल")}: ${p.mobile}", style = MaterialTheme.typography.bodySmall)
                    Text("${p.completeAddress}, ${p.city}, ${p.district}, ${p.state} - ${p.pinCode}", style = MaterialTheme.typography.bodySmall)
                    Text("${p.govIdType}: ${p.govIdMasked}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalButton(
                            onClick = { onChangePhoto(p) },
                            enabled = !photoUploadState.inProgress,
                            shape = AppButtonShape,
                            modifier = Modifier.testTag("patient_update_photo_btn_${p.id}")
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (p.profilePhotoUrl.isBlank()) s.t("Add Photo", "फोटो लगाएँ")
                                else s.t("Change Photo", "फोटो बदलें")
                            )
                        }
                        TextButton(onClick = { onEditPatient(p) }) { Text(s.edit) }
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(s.t("My Uploaded Documents (${documents.size})", "मेरे दस्तावेज़ (${documents.size})"), style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { extraDocPicker.launch(arrayOf("application/pdf", "image/*")) }) {
                    Text(s.t("Upload", "अपलोड"))
                }
            }
        }

        items(documents, key = { it.id }) { doc ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(doc.category.replace('_', ' '), style = MaterialTheme.typography.labelLarge)
                        Text(doc.fileName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (doc.rejectionRemarks.isNotBlank()) {
                            Text(doc.rejectionRemarks, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    StatusBadge(doc.verificationStatus)
                    if (doc.verificationStatus in setOf("PENDING", "REJECTED")) {
                        TextButton(onClick = { onDeleteDoc(doc.id) }) { Text(s.delete) }
                    }
                }
            }
        }

        if (complaints.isNotEmpty()) {
            item {
                Text(s.t("Support Tickets", "सहायता टिकट"), style = MaterialTheme.typography.titleMedium)
            }
            items(complaints, key = { it.id }) { c ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(c.subject, style = MaterialTheme.typography.titleSmall)
                            StatusBadge(c.status)
                        }
                        Text(c.description, style = MaterialTheme.typography.bodySmall)
                        if (c.adminResolution.isNotBlank()) {
                            Text("Resolution: ${c.adminResolution}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        item {
            AccountSecurityLinkingCard(
                onMessage = onMessage
            )
        }

        item {
            OfficialPaymentQrCard(
                companySettings = companySettings,
                onMessage = onMessage
            )
        }

        item {
            AppearanceSettingsCard()
        }

        item {
            CompanyContactCard(settings = companySettings)
        }

        item {
            OutlinedButton(
                onClick = onOpenSupport,
                shape = AppButtonShape,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.SupportAgent, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(s.t("Need Help? Raise Ticket", "मदद चाहिए? टिकट दर्ज करें"))
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSignOut,
                shape = AppButtonShape,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(s.signOut)
            }
        }
    }
}
