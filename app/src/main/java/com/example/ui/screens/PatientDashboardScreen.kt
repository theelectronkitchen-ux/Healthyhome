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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Notifications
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
import com.example.data.model.HealthcareCatalog
import com.example.data.model.PatientProfile
import com.example.data.model.PendingDocumentDraft
import com.example.data.model.ProfileAccountStatus
import com.example.data.model.ProfilePhotoUploadState
import com.example.data.model.ServiceBooking
import com.example.data.model.effectiveAccountStatus
import com.example.data.util.DeviceMediaHelper
import com.example.data.util.InstalledUpiApp
import com.example.data.util.UpiPaymentHelper
import com.example.i18n.AppLanguage
import com.example.i18n.appStrings
import com.example.ui.components.AppButtonShape
import com.example.ui.components.AppLargeButtonShape
import com.example.ui.components.AppearanceSettingsCard
import com.example.ui.components.BookingWorkflowStepper
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.CompanyContactCard
import com.example.ui.components.ConfirmExitBackHandler
import com.example.ui.components.DatePickerDropdownField
import com.example.ui.components.DirectUpiAppChooserPanel
import com.example.ui.components.DirectUpiQuickPayCard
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
    val isBusy by viewModel.busy.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var preselectedService by rememberSaveable { mutableStateOf(HealthcareCatalog.services.first().nameEn) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var paymentTargetBooking by remember { mutableStateOf<ServiceBooking?>(null) }
    var reviewTargetBooking by remember { mutableStateOf<ServiceBooking?>(null) }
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
            NavigationBar {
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
                    isBannerVisible = selectedTab == 0,
                    onBookService = { serviceName ->
                        preselectedService = serviceName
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
                    initialService = preselectedService,
                    isBusy = isBusy,
                    onAddFamilyPatient = onAddFamilyPatient,
                    onMessage = viewModel::showToast,
                    onCreateBooking = { patient, service, addr, maps, date, shift, days, medReq, instr, payMethod, amount ->
                        viewModel.createBooking(
                            patient, service, addr, maps, date, shift, days,
                            medReq, instr, payMethod, amount
                        ) {
                            selectedTab = 2
                        }
                    }
                )

                2 -> PatientBookingsTab(
                    modifier = Modifier.padding(padding),
                    bookings = bookings,
                    onCancelBooking = viewModel::cancelBooking,
                    onPayBooking = { paymentTargetBooking = it },
                    onReviewBooking = { reviewTargetBooking = it }
                )

                3 -> PatientPaymentsAndMedicineTab(
                    modifier = Modifier.padding(padding),
                    bookings = bookings,
                    medicineOrders = medicineOrders,
                    companySettings = companySettings,
                    primaryPatient = primaryPatient,
                    isBusy = isBusy,
                    onSubmitBookingPayment = { paymentTargetBooking = it },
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

    // Direct In-App UPI App Payment & Cash Proof Dialog (Admin Verified)
    paymentTargetBooking?.let { booking ->
        var method by remember(booking.id) { mutableStateOf(booking.paymentMethod.ifBlank { "UPI" }) }
        var upiRef by remember(booking.id) { mutableStateOf(booking.upiReference) }
        var notes by remember(booking.id) { mutableStateOf("") }
        var screenshotB64 by remember(booking.id) { mutableStateOf("") }
        var screenshotName by remember(booking.id) { mutableStateOf("") }
        var lastUpiAppName by remember(booking.id) { mutableStateOf<String?>(null) }
        var upiResultBanner by remember(booking.id) { mutableStateOf<String?>(null) }

        val upiPaymentLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val parsed = UpiPaymentHelper.parseActivityResult(result.data)
            val appLabel = lastUpiAppName ?: "UPI App"
            if (parsed.bestReference.isNotBlank()) {
                upiRef = parsed.bestReference
            }
            upiResultBanner = when (parsed.status) {
                "SUCCESS" -> s.t(
                    "Payment completed in $appLabel! UTR auto-filled below — tap Submit to notify Admin for verification.",
                    "$appLabel में भुगतान पूरा हुआ! UTR नीचे भर दिया गया है — एडमिन सत्यापन के लिए जमा करें।"
                )
                "SUBMITTED" -> s.t(
                    "Payment submitted in $appLabel. Confirm UTR below and tap Submit for Admin verification.",
                    "$appLabel में भुगतान सबमिट हो गया है। नीचे UTR जाँचें और जमा करें।"
                )
                "FAILURE" -> s.t(
                    "Payment did not complete in $appLabel. Please retry or pick another UPI app.",
                    "$appLabel में भुगतान पूरा नहीं हुआ। कृपया पुनः प्रयास करें या दूसरा UPI ऐप चुनें।"
                )
                else -> s.t(
                    "Returned from $appLabel. If you paid, enter the 12-digit UTR / Ref number below and tap Submit.",
                    "$appLabel से वापस आ गए। यदि भुगतान हो गया है, तो नीचे UTR / रेफरेंस नंबर दर्ज कर जमा करें।"
                )
            }
        }

        fun launchDirectUpi(targetApp: InstalledUpiApp?) {
            val uri = UpiPaymentHelper.buildUpiPaymentUri(
                upiId = companySettings.upiId,
                payeeName = companySettings.upiPayeeName,
                amountInr = booking.finalAmount,
                transactionNote = "Healthy Home ${booking.bookingCode}",
                transactionRef = booking.bookingCode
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
                            "No compatible UPI app found on this device. Install Google Pay, PhonePe, Paytm, or BHIM.",
                            "इस फ़ोन में कोई UPI ऐप नहीं मिला। कृपया Google Pay, PhonePe, Paytm या BHIM इंस्टॉल करें।"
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
                    }.onFailure { viewModel.showToast(it.localizedMessage ?: "Failed to attach screenshot") }
                }
            }
        }

        val paymentOptions = listOf(
            "UPI" to s.t("UPI — Pay Directly via UPI App", "UPI — सीधे UPI ऐप से भुगतान"),
            "CASH" to s.t("Cash Payment", "नकद भुगतान (Cash)")
        )
        val currentPaymentLabel = paymentOptions.firstOrNull { it.first == method }?.second ?: paymentOptions.first().second

        AlertDialog(
            onDismissRequest = { paymentTargetBooking = null },
            title = { Text(s.t("Pay for ${booking.bookingCode}", "${booking.bookingCode} का भुगतान")) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DropdownField(
                        label = s.t("Payment Mode", "भुगतान माध्यम"),
                        selected = currentPaymentLabel,
                        options = paymentOptions.map { it.second },
                        onSelect = { chosen ->
                            method = paymentOptions.firstOrNull { it.second == chosen }?.first ?: "UPI"
                        },
                        testTag = "payment_dialog_method_dropdown"
                    )

                    if (method == "UPI") {
                        DirectUpiAppChooserPanel(
                            upiId = companySettings.upiId,
                            payeeName = companySettings.upiPayeeName,
                            amountInr = booking.finalAmount,
                            onSelectApp = { app -> launchDirectUpi(app) },
                            onOpenSystemUpiChooser = { launchDirectUpi(null) }
                        )

                        if (upiResultBanner != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = upiResultBanner!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = upiRef,
                            onValueChange = { upiRef = it },
                            label = { Text(s.t("UPI Transaction / UTR Reference *", "UPI ट्रांज़ैक्शन / UTR नंबर *")) },
                            placeholder = { Text(s.t("Auto-filled after UPI app payment or enter UTR", "UPI भुगतान के बाद स्वतः भरेगा या UTR दर्ज करें")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("upi_reference_input")
                        )

                        OutlinedButton(
                            onClick = {
                                screenshotPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (screenshotName.isBlank()) s.t("Attach Payment Screenshot (Optional)", "भुगतान स्क्रीनशॉट संलग्न करें (वैकल्पिक)")
                                else "Attached: $screenshotName",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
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
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(s.t("Payment Notes (Optional)", "भुगतान टिप्पणी (वैकल्पिक)")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (method == "UPI" && upiRef.trim().length < 4) {
                            viewModel.showToast(s.t("Complete UPI payment above or enter the UTR reference number.", "ऊपर UPI ऐप से भुगतान पूरा करें या UTR नंबर दर्ज करें।"))
                        } else {
                            viewModel.submitPaymentProof(
                                bookingId = booking.id,
                                paymentMethod = method,
                                upiReference = upiRef,
                                screenshotBase64 = screenshotB64,
                                notes = notes
                            ) { paymentTargetBooking = null }
                        }
                    },
                    enabled = !isBusy
                ) { Text(s.submit) }
            },
            dismissButton = {
                TextButton(onClick = { paymentTargetBooking = null }) { Text(s.cancel) }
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
    isBannerVisible: Boolean,
    onBookService: (String) -> Unit,
    onOpenBookings: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSupport: () -> Unit
) {
    val s = appStrings()
    val currentHour = rememberCurrentHour24(isActive = isBannerVisible)
    val greetingText = GreetingTimeHelper.formatGreeting(
        hour24 = currentHour,
        displayName = primaryPatient?.fullName.orEmpty(),
        fallbackName = s.t("Patient", "मरीज"),
        isHindi = s.isHi
    )
    val activeBookings = bookings.filter { it.status !in setOf("COMPLETED", "CANCELLED", "REJECTED") }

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
                                onClick = { onBookService(HealthcareCatalog.services.first().nameEn) },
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

        // Healthcare Services Catalogue (All 8 Services)
        item {
            SectionHeader(
                icon = Icons.Default.LocalHospital,
                title = s.t("Home Healthcare Services", "होम हेल्थकेयर सेवाएँ"),
                subtitle = s.t("Tap any service to request verified care at home", "घर पर सत्यापित सेवा बुक करने के लिए चुनें")
            )
        }

        items(HealthcareCatalog.services, key = { it.id }) { svc ->
            Card(
                onClick = { onBookService(svc.nameEn) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("service_card_${svc.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (s.isHi) svc.nameHi else svc.nameEn,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (s.isHi) svc.badgeHi else svc.badgeEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (s.isHi) svc.descHi else svc.descEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "₹${svc.dailyRateInr}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.t("/day", "/दिन"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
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
    initialService: String,
    isBusy: Boolean,
    onAddFamilyPatient: () -> Unit,
    onMessage: (String) -> Unit,
    onCreateBooking: (
        patient: PatientProfile,
        serviceName: String,
        serviceAddress: String,
        mapsLink: String,
        startDate: String,
        preferredShift: String,
        durationDays: Int,
        medicalRequirements: String,
        additionalInstructions: String,
        paymentMethod: String,
        estimatedServiceAmount: Int
    ) -> Unit
) {
    val s = appStrings()
    val defaultDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var selectedPatientIndex by rememberSaveable { mutableIntStateOf(0) }
    val activePatient = patients.getOrNull(selectedPatientIndex) ?: patients.firstOrNull()

    var serviceName by rememberSaveable(initialService) { mutableStateOf(initialService) }
    var serviceAddress by rememberSaveable(activePatient?.id) {
        mutableStateOf(
            activePatient?.let { "${it.completeAddress}, ${it.city}, ${it.district} - ${it.pinCode}" } ?: ""
        )
    }
    var mapsLink by rememberSaveable(activePatient?.id) { mutableStateOf(activePatient?.mapsLink ?: "") }
    var startDate by rememberSaveable { mutableStateOf(defaultDate) }
    var shift by rememberSaveable { mutableStateOf(HealthcareCatalog.shiftOptions.first()) }
    var durationOption by rememberSaveable { mutableStateOf("7 Days (1 Week)") }
    var customDurationText by rememberSaveable { mutableStateOf("7") }
    var medReq by rememberSaveable { mutableStateOf(activePatient?.medicalCondition ?: "") }
    var instructions by rememberSaveable { mutableStateOf(activePatient?.additionalInstructions ?: "") }
    var paymentMethod by rememberSaveable { mutableStateOf("UPI") }

    val selectedDurationPreset = HealthcareCatalog.bookingDurationOptions.firstOrNull { it.first == durationOption }?.second ?: 7
    val durationDays = if (selectedDurationPreset > 0) selectedDurationPreset else (customDurationText.toIntOrNull() ?: 1).coerceIn(1, 365)
    val dailyRate = HealthcareCatalog.rateForService(serviceName)
    val estimatedTotal = dailyRate * durationDays

    val patientLabels = remember(patients) { patients.map { "${it.fullName} (${it.patientCode})" } }
    val bookingPaymentModes = listOf(
        "UPI" to s.t("UPI — Pay Directly via UPI App", "UPI — सीधे UPI ऐप से भुगतान"),
        "CASH" to s.t("Cash", "नकद (Cash)")
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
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
            DropdownField(
                label = s.serviceRequiredLabel,
                selected = serviceName,
                options = HealthcareCatalog.services.map { it.nameEn },
                onSelect = { serviceName = it },
                testTag = "booking_service_dropdown"
            )
        }

        item {
            OutlinedTextField(
                value = serviceAddress,
                onValueChange = { serviceAddress = it },
                label = { Text(s.completeAddressLabel) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("booking_address_input")
            )
        }

        item {
            LocationCaptureField(
                mapsLink = mapsLink,
                onMapsLinkChange = { mapsLink = it },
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DropdownField(
                    label = s.durationDaysLabel,
                    selected = durationOption,
                    options = HealthcareCatalog.bookingDurationOptions.map { it.first },
                    onSelect = { durationOption = it },
                    testTag = "booking_duration_dropdown"
                )
                if (selectedDurationPreset < 0) {
                    OutlinedTextField(
                        value = customDurationText,
                        onValueChange = { customDurationText = it.filter(Char::isDigit).take(3) },
                        label = { Text(s.t("Enter Custom Days (1-365)", "कस्टम दिन दर्ज करें (1-365)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("booking_duration_input")
                    )
                }
            }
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

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(s.t("Estimated Service Fee", "अनुमानित सेवा शुल्क"), style = MaterialTheme.typography.labelMedium)
                        Text("₹$dailyRate × $durationDays ${s.t("days", "दिन")}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = "₹$estimatedTotal",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    if (serviceAddress.trim().length < 4) {
                        onMessage(s.t("Enter complete service address.", "कृपया पूरा सेवा पता दर्ज करें।"))
                    } else {
                        onCreateBooking(
                            activePatient, serviceName, serviceAddress, mapsLink,
                            startDate, shift, durationDays, medReq, instructions,
                            paymentMethod, estimatedTotal
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_booking_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(s.t("Request Service Booking (Pending Approval)", "सेवा बुकिंग अनुरोध भेजें"), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun PatientBookingsTab(
    modifier: Modifier,
    bookings: List<ServiceBooking>,
    onCancelBooking: (String) -> Unit,
    onPayBooking: (ServiceBooking) -> Unit,
    onReviewBooking: (ServiceBooking) -> Unit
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
                        Text("₹${bk.finalAmount} (${bk.paymentMethod})", style = MaterialTheme.typography.titleSmall)
                        StatusBadge(status = bk.paymentStatus)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (bk.status !in setOf("CANCELLED", "REJECTED") && bk.paymentStatus in setOf("UNPAID", "PARTIALLY_PAID")) {
                            FilledTonalButton(onClick = { onPayBooking(bk) }, shape = AppButtonShape, modifier = Modifier.weight(1f).height(46.dp)) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.t("Pay via UPI / Cash", "UPI / नकद भुगतान"))
                            }
                        }
                        if (bk.status !in setOf("COMPLETED", "CANCELLED", "REJECTED")) {
                            OutlinedButton(onClick = { onCancelBooking(bk.id) }, shape = AppButtonShape, modifier = Modifier.weight(1f).height(46.dp)) {
                                Text(s.cancel)
                            }
                        }
                        if (bk.status == "COMPLETED" && bk.rating == 0L) {
                            Button(onClick = { onReviewBooking(bk) }, shape = AppButtonShape, modifier = Modifier.weight(1f).height(46.dp)) {
                                Text(s.t("Leave Review", "समीक्षा दें"))
                            }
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
        val parsed = UpiPaymentHelper.parseActivityResult(result.data)
        if (nextUnpaidBooking != null) {
            onSubmitBookingPayment(
                if (parsed.bestReference.isNotBlank()) nextUnpaidBooking.copy(upiReference = parsed.bestReference, paymentMethod = "UPI")
                else nextUnpaidBooking.copy(paymentMethod = "UPI")
            )
            if (parsed.status == "SUCCESS") {
                onMessage(s.t("UPI payment returned! Confirm UTR and tap Submit for Admin verification.", "UPI भुगतान पूरा हुआ! UTR जाँचें और एडमिन सत्यापन के लिए जमा करें।"))
            }
        } else if (parsed.status == "SUCCESS") {
            onMessage(s.t("Payment completed via UPI! UTR: ${parsed.bestReference}", "UPI भुगतान पूरा हुआ! UTR: ${parsed.bestReference}"))
        }
    }

    fun launchQuickUpi(targetApp: InstalledUpiApp?) {
        val amount = nextUnpaidBooking?.finalAmount ?: 0L
        val ref = nextUnpaidBooking?.bookingCode ?: "HHH-PAY"
        val note = if (nextUnpaidBooking != null) "Healthy Home ${nextUnpaidBooking.bookingCode}" else "Healthy Home Healthcare Payment"
        val uri = UpiPaymentHelper.buildUpiPaymentUri(
            upiId = companySettings.upiId,
            payeeName = companySettings.upiPayeeName,
            amountInr = amount,
            transactionNote = note,
            transactionRef = ref
        )
        val intent = if (targetApp != null) {
            UpiPaymentHelper.buildDirectUpiIntent(uri, targetApp.packageName)
        } else {
            Intent.createChooser(
                UpiPaymentHelper.buildDirectUpiIntent(uri, null),
                s.t("Pay via UPI App", "UPI ऐप से भुगतान करें")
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
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Direct In-App UPI App Suggestions Card (replaces Copy UPI ID)
        item {
            DirectUpiQuickPayCard(
                companySettings = companySettings,
                pendingAmountInr = nextUnpaidBooking?.finalAmount ?: 0L,
                pendingLabel = nextUnpaidBooking?.let {
                    s.t(
                        "Next due: ${it.bookingCode} (${it.serviceName}) • Tap any UPI app to pay directly",
                        "लंबित बिल: ${it.bookingCode} (${it.serviceName}) • सीधे भुगतान के लिए UPI ऐप चुनें"
                    )
                },
                onSelectApp = { app -> launchQuickUpi(app) },
                onOpenSystemUpiChooser = { launchQuickUpi(null) }
            )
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
                        Text(
                            text = "Service ₹${bk.serviceAmount} + Extra ₹${bk.additionalCharges} - Disc ₹${bk.discount} = Final ₹${bk.finalAmount}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (bk.upiReference.isNotBlank()) {
                            Text("UTR/Ref: ${bk.upiReference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (bk.paymentStatus in setOf("UNPAID", "PARTIALLY_PAID") && bk.status !in setOf("CANCELLED", "REJECTED")) {
                            FilledTonalButton(onClick = { onSubmitBookingPayment(bk) }) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.t("Pay Now via UPI App / Cash", "UPI ऐप / नकद से भुगतान करें"))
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
