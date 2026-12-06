package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CaregiverProfile
import com.example.data.model.CompanyDefaults
import com.example.data.model.CompanySettings
import com.example.data.model.HealthcareCatalog
import com.example.data.model.LocationChangeStatus
import com.example.data.model.PatientProfile
import com.example.data.model.ProfileAccountStatus
import com.example.data.model.ServiceBooking
import com.example.data.model.UserDocument
import com.example.data.model.effectiveAccountStatus
import com.example.i18n.AppLanguage
import com.example.i18n.appStrings
import com.example.ui.components.AdminPaymentQrManagerCard
import com.example.ui.components.AdminPhoneSecurityCard
import com.example.ui.components.AppButtonShape
import com.example.ui.components.AppCardShape
import com.example.ui.components.AppFieldShape
import com.example.ui.components.AppearanceSettingsCard
import com.example.ui.components.Base64ImagePreviewDialog
import com.example.ui.components.BookingInvoiceDialog
import com.example.ui.components.BrandBottomWaveOverlay
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.ConfirmExitBackHandler
import com.example.ui.components.DropdownField
import com.example.ui.components.FullProfilePhotoDialog
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.matchesMobileQuery
import com.example.ui.components.tabTransitionSpec
import com.example.ui.viewmodel.HealthyHomeViewModel
import com.example.data.model.ServiceLifecycleStatus
import com.example.data.model.ServicePricingEngine

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AdminDashboardScreen(
    viewModel: HealthyHomeViewModel,
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    onOpenPatientWorkspace: () -> Unit,
    onOpenNurseWorkspace: () -> Unit,
    onSignOut: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current

    val patients by viewModel.allPatients.collectAsStateWithLifecycle()
    val caregivers by viewModel.allCaregivers.collectAsStateWithLifecycle()
    val documents by viewModel.allDocuments.collectAsStateWithLifecycle()
    val bookings by viewModel.allBookings.collectAsStateWithLifecycle()
    val medicineOrders by viewModel.allMedicineOrders.collectAsStateWithLifecycle()
    val complaints by viewModel.allComplaints.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val wallpapers by viewModel.allWallpapers.collectAsStateWithLifecycle()
    val wallpaperUploadState by viewModel.wallpaperUploadState.collectAsStateWithLifecycle()
    val services by viewModel.allServices.collectAsStateWithLifecycle()
    val servicePriceHistory by viewModel.servicePriceHistory.collectAsStateWithLifecycle()
    val serviceImageUploadState by viewModel.serviceImageUploadState.collectAsStateWithLifecycle()
    val companySettings by viewModel.companySettings.collectAsStateWithLifecycle()
    val allAttendance by viewModel.allAttendanceRecords.collectAsStateWithLifecycle()
    val allBreakRequests by viewModel.allBreakRequests.collectAsStateWithLifecycle()
    val allAttendanceCorrections by viewModel.allAttendanceCorrections.collectAsStateWithLifecycle()
    val allLocationChanges by viewModel.allLocationChanges.collectAsStateWithLifecycle()
    val isBusy by viewModel.busy.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showWallpaperManagement by rememberSaveable { mutableStateOf(false) }
    var showServiceManagement by rememberSaveable { mutableStateOf(false) }
    var showAttendancePayrollHub by rememberSaveable { mutableStateOf(false) }
    var overviewMobileQuery by rememberSaveable { mutableStateOf("") }
    var bookingsSearchQuery by rememberSaveable { mutableStateOf("") }
    var bookingStatusFilter by rememberSaveable { mutableStateOf("ALL") }
    var nurseDocFilter by rememberSaveable { mutableStateOf("ALL") } // ALL, NURSES, PENDING_DOCS, ALL_DOCS
    var nurseLifecycleFilter by rememberSaveable { mutableStateOf("ACTIVE_LIST") } // ACTIVE_LIST, SUSPENDED, ARCHIVED, DELETED
    var nurseProfessionFilter by rememberSaveable { mutableStateOf("ALL") }
    var nurseSearchMobile by rememberSaveable { mutableStateOf("") }
    var opsSectionFilter by rememberSaveable { mutableStateOf("ALL") } // ALL, PATIENTS, MEDICINES, COMPLAINTS
    var patientLifecycleFilter by rememberSaveable { mutableStateOf("ACTIVE_LIST") } // ACTIVE_LIST, SUSPENDED, ARCHIVED, DELETED
    var patientSearchMobile by rememberSaveable { mutableStateOf("") }

    var manageBooking by remember { mutableStateOf<ServiceBooking?>(null) }
    var assignDutyBooking by remember { mutableStateOf<ServiceBooking?>(null) }
    var invoiceBooking by remember { mutableStateOf<ServiceBooking?>(null) }
    var reviewCaregiver by remember { mutableStateOf<CaregiverProfile?>(null) }
    var reviewDoc by remember { mutableStateOf<UserDocument?>(null) }
    var inspectPatient by remember { mutableStateOf<PatientProfile?>(null) }
    var inspectNurse by remember { mutableStateOf<CaregiverProfile?>(null) }
    var previewImagePair by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Admin Profile Management & Enlarged Photo States
    var actionPatient by remember { mutableStateOf<PatientProfile?>(null) }
    var actionNurse by remember { mutableStateOf<CaregiverProfile?>(null) }
    var editPatient by remember { mutableStateOf<PatientProfile?>(null) }
    var editNurse by remember { mutableStateOf<CaregiverProfile?>(null) }
    var lifecycleAction by remember { mutableStateOf<AdminLifecyclePendingAction?>(null) }
    var messageTarget by remember { mutableStateOf<AdminMessageTarget?>(null) }
    var fullPhotoPreview by remember { mutableStateOf<QuadPhotoPreview?>(null) }

    val anyOverlayOpen = showWallpaperManagement || showServiceManagement || showAttendancePayrollHub
    // Never exit the app directly on Back press: close sub-screens -> return to Overview tab -> exit dialog.
    BackHandler(enabled = !anyOverlayOpen && selectedTab != 0) {
        selectedTab = 0
    }
    ConfirmExitBackHandler(enabled = !anyOverlayOpen && selectedTab == 0)

    if (showAttendancePayrollHub) {
        BackHandler { showAttendancePayrollHub = false }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = s.t("Duty Attendance, Geofence & Payroll", "ड्यूटी उपस्थिति, जियोफेंस एवं वेतन"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = s.t("100m GPS Monitoring • Approvals • Audit • Payroll", "100मी GPS निगरानी • स्वीकृति • ऑडिट • वेतन"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { showAttendancePayrollHub = false },
                            modifier = Modifier.testTag("admin_attendance_payroll_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.t("Back", "वापस"))
                        }
                    }
                )
            }
        ) { hubPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(hubPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AdminAttendancePayrollSection(viewModel = viewModel)
                }
            }
        }
        return
    }

    if (showServiceManagement) {
        AdminServiceManagementScreen(
            services = services,
            priceHistory = servicePriceHistory,
            allBookings = bookings,
            uploadState = serviceImageUploadState,
            isBusy = isBusy,
            onBack = { showServiceManagement = false },
            onMessage = { viewModel.showToast(it) },
            onSaveService = { existing, draft, pendingImage, reason, onDone ->
                viewModel.adminSaveService(existing, draft, pendingImage, reason, onDone)
            },
            onChangeStatus = { svc, status, active, reason, onDone ->
                viewModel.adminChangeServiceStatus(svc, status, active, reason, onDone)
            }
        )
        return
    }

    if (showWallpaperManagement) {
        AdminWallpaperManagementScreen(
            wallpapers = wallpapers,
            uploadState = wallpaperUploadState,
            isBusy = isBusy,
            onBack = { showWallpaperManagement = false },
            onUploadSelected = { uris -> viewModel.adminUploadWallpapers(context, uris) },
            onReplaceSelected = { wp, uri -> viewModel.adminReplaceWallpaper(context, wp, uri) },
            onToggleActive = { wp, active -> viewModel.adminToggleWallpaperActive(wp, active) },
            onMoveUp = { wp -> viewModel.adminMoveWallpaper(wp.id, moveUp = true) },
            onMoveDown = { wp -> viewModel.adminMoveWallpaper(wp.id, moveUp = false) },
            onDeleteConfirm = { wp -> viewModel.adminDeleteWallpaper(wp) }
        )
        return
    }

    val verifiedNurses = remember(caregivers) {
        caregivers.filter {
            it.verificationStatus == "VERIFIED" && it.effectiveAccountStatus == ProfileAccountStatus.ACTIVE
        }
    }
    val activePatientsCount = remember(patients) {
        patients.count { it.effectiveAccountStatus !in setOf(ProfileAccountStatus.ARCHIVED, ProfileAccountStatus.DELETED) }
    }
    val activeCaregiversCount = remember(caregivers) {
        caregivers.count { it.effectiveAccountStatus !in setOf(ProfileAccountStatus.ARCHIVED, ProfileAccountStatus.DELETED) }
    }

    // Live KPI Metrics
    val pendingDocsList = remember(documents) {
        documents.filter { it.verificationStatus in setOf("PENDING", "UNDER_REVIEW") }
    }
    val pendingBookingsCount = remember(bookings) {
        bookings.count { it.status in setOf("PENDING", "ADMIN_REVIEW") }
    }
    val confirmedBookingsCount = remember(bookings) {
        bookings.count { it.status in setOf("CONFIRMED", "APPROVED", "CAREGIVER_ASSIGNED") }
    }
    val activeServicesCount = remember(bookings) {
        bookings.count { it.status == "IN_PROGRESS" }
    }
    val completedServicesCount = remember(bookings) {
        bookings.count { it.status == "COMPLETED" }
    }
    val pendingPaymentsCount = remember(bookings) {
        bookings.count {
            it.status !in setOf("CANCELLED", "REJECTED") &&
                it.paymentStatus in setOf("UNPAID", "PENDING_VERIFICATION", "PARTIALLY_PAID")
        }
    }
    val totalRevenue = remember(bookings) {
        bookings.filter { it.paymentStatus == "PAID" }.sumOf { it.finalAmount }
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
                            Text(s.adminPortal, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(s.companyName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                actions = {
                    LanguageTogglePill(
                        currentLanguage = currentLanguage,
                        onToggle = onToggleLanguage,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = s.signOut)
                    }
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
                            icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = "Overview") },
                            label = { Text(s.t("Overview", "सारांश"), maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Bookings") },
                            label = { Text(s.t("Bookings", "बुकिंग"), maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.MedicalServices, contentDescription = "Nurses") },
                            label = { Text(s.t("Nurses", "नर्स"), maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Default.People, contentDescription = "Operations") },
                            label = { Text(s.t("Patients", "मरीज"), maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                            label = { Text(s.t("Settings", "सेटिंग्स"), maxLines = 1) }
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
            label = "admin_tab_transition"
        ) { tab ->
            when (tab) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Direct Mobile Number Lookup Card (Patients & Nurses)
                    item {
                        AdminMobileSearchCard(
                            mobileQuery = overviewMobileQuery,
                            onMobileQueryChange = { overviewMobileQuery = it },
                            patients = patients,
                            caregivers = caregivers,
                            onSelectPatient = { inspectPatient = it },
                            onSelectNurse = { inspectNurse = it },
                            onLongClickPatient = { actionPatient = it },
                            onLongClickNurse = { actionNurse = it }
                        )
                    }

                    item {
                        SectionHeader(
                            Icons.Default.AdminPanelSettings,
                            s.t("Live Operations KPIs", "लाइव संचालन डैशबोर्ड"),
                            s.t("Tap any metric below to view matching records", "विवरण देखने के लिए किसी भी बॉक्स पर टैप करें")
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminKpiTile(
                                    label = s.t("Patient Regs", "मरीज पंजीकरण"),
                                    value = "$activePatientsCount",
                                    onClick = {
                                        opsSectionFilter = "PATIENTS"
                                        patientLifecycleFilter = "ACTIVE_LIST"
                                        patientSearchMobile = ""
                                        selectedTab = 3
                                    },
                                    modifier = Modifier.weight(1f).testTag("kpi_patient_regs")
                                )
                                AdminKpiTile(
                                    label = s.t("Nurse Regs", "नर्स पंजीकरण"),
                                    value = "$activeCaregiversCount",
                                    onClick = {
                                        nurseDocFilter = "NURSES"
                                        nurseLifecycleFilter = "ACTIVE_LIST"
                                        nurseSearchMobile = ""
                                        selectedTab = 2
                                    },
                                    modifier = Modifier.weight(1f).testTag("kpi_nurse_regs")
                                )
                                AdminKpiTile(
                                    label = s.t("Pending Docs", "लंबित दस्तावेज़"),
                                    value = "${pendingDocsList.size}",
                                    highlight = pendingDocsList.isNotEmpty(),
                                    onClick = {
                                        nurseDocFilter = "PENDING_DOCS"
                                        selectedTab = 2
                                    },
                                    modifier = Modifier.weight(1f).testTag("kpi_pending_docs")
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminKpiTile(
                                    label = s.t("Pending Books", "लंबित बुकिंग"),
                                    value = "$pendingBookingsCount",
                                    highlight = pendingBookingsCount > 0,
                                    onClick = {
                                        bookingStatusFilter = "PENDING"
                                        bookingsSearchQuery = ""
                                        selectedTab = 1
                                    },
                                    modifier = Modifier.weight(1f).testTag("kpi_pending_bookings")
                                )
                                AdminKpiTile(
                                    label = s.t("Confirmed", "पुष्ट बुकिंग"),
                                    value = "$confirmedBookingsCount",
                                    onClick = {
                                        bookingStatusFilter = "CONFIRMED"
                                        bookingsSearchQuery = ""
                                        selectedTab = 1
                                    },
                                    modifier = Modifier.weight(1f).testTag("kpi_confirmed_bookings")
                                )
                                AdminKpiTile(
                                    label = s.t("Active Care", "सक्रिय सेवा"),
                                    value = "$activeServicesCount",
                                    onClick = {
                                        bookingStatusFilter = "IN_PROGRESS"
                                        bookingsSearchQuery = ""
                                        selectedTab = 1
                                    },
                                    modifier = Modifier.weight(1f).testTag("kpi_active_care")
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AdminKpiTile(
                                    label = s.t("Completed", "पूर्ण सेवाएँ"),
                                    value = "$completedServicesCount",
                                    onClick = {
                                        bookingStatusFilter = "COMPLETED"
                                        bookingsSearchQuery = ""
                                        selectedTab = 1
                                    },
                                    modifier = Modifier.weight(1f).testTag("kpi_completed")
                                )
                                AdminKpiTile(
                                    label = s.t("Pending Pay", "लंबित भुगतान"),
                                    value = "$pendingPaymentsCount",
                                    highlight = pendingPaymentsCount > 0,
                                    onClick = {
                                        bookingStatusFilter = "PENDING_PAY"
                                        bookingsSearchQuery = ""
                                        selectedTab = 1
                                    },
                                    modifier = Modifier.weight(1f).testTag("kpi_pending_pay")
                                )
                                AdminKpiTile(
                                    label = s.t("Revenue", "कुल आय"),
                                    value = "₹$totalRevenue",
                                    onClick = {
                                        bookingStatusFilter = "PAID_REVENUE"
                                        bookingsSearchQuery = ""
                                        selectedTab = 1
                                    },
                                    modifier = Modifier.weight(1f).testTag("kpi_revenue")
                                )
                            }
                        }
                    }

                    // Duty Attendance, 100m Geofence Monitoring, Approvals & Monthly Payroll Hub
                    item {
                        val activeOnDutyCount = allAttendance.count { it.attendanceStatus == "CHECKED_IN" }
                        val pendingApprovalsCount =
                            allBreakRequests.count { it.status == "PENDING" } +
                                allAttendanceCorrections.count { it.status == "PENDING" } +
                                allLocationChanges.count { it.status == LocationChangeStatus.PENDING }
                        Card(
                            onClick = { showAttendancePayrollHub = true },
                            shape = AppCardShape,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (pendingApprovalsCount > 0) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_attendance_payroll_hub_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(10.dp).size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = s.t("Attendance, Geofence & Payroll Hub", "उपस्थिति, 100मी जियोफेंस एवं वेतन हब"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = s.t(
                                            "$activeOnDutyCount on duty • $pendingApprovalsCount pending approvals • Audit & PDF Slips",
                                            "$activeOnDutyCount ड्यूटी पर • $pendingApprovalsCount लंबित स्वीकृति • ऑडिट व वेतन पर्ची"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (pendingApprovalsCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = s.t("Open Attendance & Payroll Hub", "उपस्थिति एवं वेतन हब खोलें"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Dynamic Service & Pricing Management Entry Card
                    item {
                        val liveServicesCount = services.count { it.status == ServiceLifecycleStatus.PUBLISHED && it.active }
                        Card(
                            onClick = { showServiceManagement = true },
                            shape = AppCardShape,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_service_management_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MedicalServices,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(10.dp).size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = s.t("Service & Pricing Management", "सेवा एवं मूल्य प्रबंधन"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = s.t(
                                            "${services.size} total • $liveServicesCount published live • GST & Offers",
                                            "${services.size} कुल • $liveServicesCount लाइव प्रकाशित • GST व ऑफर"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = s.t("Open Service & Pricing Management", "सेवा प्रबंधन खोलें"),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    // Wallpaper Management Section Entry Card
                    item {
                        Card(
                            onClick = { showWallpaperManagement = true },
                            shape = AppCardShape,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_wallpaper_management_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Collections,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(10.dp).size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = s.t("Wallpaper Management", "वॉलपेपर प्रबंधन"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = s.t(
                                            "${wallpapers.size}/10 uploaded • ${wallpapers.count { it.active }} active",
                                            "${wallpapers.size}/10 अपलोड • ${wallpapers.count { it.active }} सक्रिय"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = s.t("Open Wallpaper Management", "वॉलपेपर प्रबंधन खोलें"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Quick Portal Previews for Admin
                    item {
                        Card(
                            shape = AppCardShape,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(s.t("Switch Portal Preview", "पोर्टल प्रीव्यू बदलें"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FilledTonalButton(
                                        onClick = onOpenPatientWorkspace,
                                        shape = AppButtonShape,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text(s.t("Patient View", "मरीज व्यू"))
                                    }
                                    FilledTonalButton(
                                        onClick = onOpenNurseWorkspace,
                                        shape = AppButtonShape,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text(s.t("Nurse View", "नर्स व्यू"))
                                    }
                                }
                            }
                        }
                    }

                    // Recent Audit Logs
                    item {
                        SectionHeader(Icons.Default.CheckCircle, s.t("Recent Activity", "हाल की गतिविधि"))
                    }
                    if (auditLogs.isEmpty()) {
                        item {
                            EmptyFilterNotice(s.t("No recent activity logs yet.", "अभी कोई गतिविधि लॉग नहीं है।"))
                        }
                    } else {
                        items(auditLogs.take(10), key = { it.id }) { log ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${log.action} (${log.actorRole})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Text(log.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val bookingFilterOptions = listOf(
                        "ALL" to s.t("All", "सभी"),
                        "PENDING" to s.t("Pending", "लंबित"),
                        "CONFIRMED" to s.t("Confirmed", "पुष्ट"),
                        "IN_PROGRESS" to s.t("Active Care", "सक्रिय"),
                        "COMPLETED" to s.t("Completed", "पूर्ण"),
                        "PENDING_PAY" to s.t("Pending Pay", "लंबित भुगतान"),
                        "PAID_REVENUE" to s.t("Paid / Revenue", "प्राप्त आय")
                    )

                    val filteredBookings = remember(bookings, bookingsSearchQuery, bookingStatusFilter) {
                        bookings.filter { bk ->
                            val matchQuery = bookingsSearchQuery.isBlank() ||
                                bk.bookingCode.contains(bookingsSearchQuery, true) ||
                                bk.patientName.contains(bookingsSearchQuery, true) ||
                                bk.serviceName.contains(bookingsSearchQuery, true) ||
                                bk.assignedNurseName.contains(bookingsSearchQuery, true) ||
                                matchesMobileQuery(bookingsSearchQuery, bk.patientMobile, bk.assignedNurseMobile)

                            val matchFilter = when (bookingStatusFilter) {
                                "ALL" -> true
                                "PENDING" -> bk.status in setOf("PENDING", "ADMIN_REVIEW")
                                "CONFIRMED" -> bk.status in setOf("CONFIRMED", "APPROVED", "CAREGIVER_ASSIGNED")
                                "IN_PROGRESS" -> bk.status == "IN_PROGRESS"
                                "COMPLETED" -> bk.status == "COMPLETED"
                                "PENDING_PAY" -> bk.status !in setOf("CANCELLED", "REJECTED") &&
                                    bk.paymentStatus in setOf("UNPAID", "PENDING_VERIFICATION", "PARTIALLY_PAID")
                                "PAID_REVENUE" -> bk.paymentStatus == "PAID"
                                else -> bk.status == bookingStatusFilter
                            }
                            matchQuery && matchFilter
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            OutlinedTextField(
                                value = bookingsSearchQuery,
                                onValueChange = { bookingsSearchQuery = it },
                                label = { Text(s.t("Search by mobile, code, patient or service", "मोबाइल, कोड, मरीज या सेवा से खोजें")) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (bookingsSearchQuery.isNotBlank()) {
                                        IconButton(onClick = { bookingsSearchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = AppFieldShape,
                                modifier = Modifier.fillMaxWidth().testTag("admin_bookings_search_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(bookingFilterOptions) { (key, label) ->
                                    FilterChip(
                                        selected = bookingStatusFilter == key,
                                        onClick = { bookingStatusFilter = key },
                                        shape = RoundedCornerShape(12.dp),
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        if (bookingStatusFilter == "PAID_REVENUE") {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(s.t("Total Verified Revenue", "कुल सत्यापित आय"), style = MaterialTheme.typography.labelMedium)
                                            Text("₹$totalRevenue", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Text("${filteredBookings.size} ${s.t("paid bookings", "भुगतान पूर्ण")}", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }

                        if (filteredBookings.isEmpty()) {
                            item {
                                EmptyFilterNotice(
                                    s.t("No bookings match the current filter.", "इस फ़िल्टर के लिए कोई बुकिंग नहीं मिली。")
                                )
                            }
                        } else {
                            items(filteredBookings, key = { it.id }) { bk ->
                                Card(
                                    shape = AppCardShape,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                            Column(Modifier.weight(1f)) {
                                                Text("${bk.bookingCode} • ${bk.serviceName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                Text("${bk.patientName} • ${bk.patientMobile}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            StatusBadge(bk.status)
                                        }
                                        Text("${bk.startDate} • ${bk.preferredShift} • ${bk.durationDays} days", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = "${s.t("Nurse", "नर्स")}: ${bk.assignedNurseName.ifBlank { s.t("Unassigned", "नियुक्त नहीं") }}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "₹${bk.finalAmount} (${bk.paymentMethod})${if (bk.upiReference.isNotBlank()) " • UTR: ${bk.upiReference}" else ""}",
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatusBadge(bk.paymentStatus)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { manageBooking = bk },
                                                shape = AppButtonShape,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Text(s.t("Manage Booking", "बुकिंग प्रबंधित करें"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            if (bk.status !in setOf("COMPLETED", "CANCELLED", "REJECTED")) {
                                                FilledTonalButton(
                                                    onClick = { assignDutyBooking = bk },
                                                    shape = AppButtonShape,
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("admin_assign_duty_btn_${bk.id}")
                                                ) {
                                                    Icon(Icons.Default.AssignmentInd, contentDescription = "Assign Duty", modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(s.t("Assign Duty", "ड्यूटी दें"), maxLines = 1)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { invoiceBooking = bk },
                                                shape = AppButtonShape,
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("admin_booking_invoice_btn_${bk.id}")
                                            ) {
                                                Icon(Icons.Default.ReceiptLong, contentDescription = "Download Invoice PDF", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(s.t("Invoice", "इनवॉइस"), maxLines = 1)
                                            }
                                            if (bk.paymentScreenshotBase64.isNotBlank()) {
                                                OutlinedButton(
                                                    onClick = {
                                                        previewImagePair = "UPI Screenshot (${bk.bookingCode})" to bk.paymentScreenshotBase64
                                                    },
                                                    shape = AppButtonShape,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Icon(Icons.Default.Visibility, contentDescription = "Screenshot", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val activeCaregiversList = remember(caregivers) {
                        caregivers.filter { it.effectiveAccountStatus !in setOf(ProfileAccountStatus.ARCHIVED, ProfileAccountStatus.DELETED) }
                    }
                    val suspendedCaregiversCount = remember(caregivers) {
                        caregivers.count { it.effectiveAccountStatus == ProfileAccountStatus.SUSPENDED }
                    }
                    val archivedCaregiversCount = remember(caregivers) {
                        caregivers.count { it.effectiveAccountStatus == ProfileAccountStatus.ARCHIVED }
                    }
                    val deletedCaregiversCount = remember(caregivers) {
                        caregivers.count { it.effectiveAccountStatus == ProfileAccountStatus.DELETED }
                    }

                    val filteredCaregivers = remember(caregivers, nurseSearchMobile, nurseLifecycleFilter, nurseProfessionFilter) {
                        val byLifecycle = when (nurseLifecycleFilter) {
                            "SUSPENDED" -> caregivers.filter { it.effectiveAccountStatus == ProfileAccountStatus.SUSPENDED }
                            "ARCHIVED" -> caregivers.filter { it.effectiveAccountStatus == ProfileAccountStatus.ARCHIVED }
                            "DELETED" -> caregivers.filter { it.effectiveAccountStatus == ProfileAccountStatus.DELETED }
                            else -> caregivers.filter { it.effectiveAccountStatus !in setOf(ProfileAccountStatus.ARCHIVED, ProfileAccountStatus.DELETED) }
                        }
                        val byProfession = if (nurseProfessionFilter == "ALL") {
                            byLifecycle
                        } else {
                            byLifecycle.filter { it.profession.equals(nurseProfessionFilter, ignoreCase = true) }
                        }
                        if (nurseSearchMobile.isBlank()) byProfession
                        else byProfession.filter {
                            matchesMobileQuery(nurseSearchMobile, it.mobile, it.alternateMobile, it.emergencyContact) ||
                                it.fullName.contains(nurseSearchMobile, true) ||
                                it.nurseCode.contains(nurseSearchMobile, true) ||
                                it.profession.contains(nurseSearchMobile, true)
                        }
                    }
                    val visibleDocs = remember(documents, nurseDocFilter) {
                        when (nurseDocFilter) {
                            "PENDING_DOCS" -> documents.filter { it.verificationStatus in setOf("PENDING", "UNDER_REVIEW") }
                            else -> documents
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            OutlinedTextField(
                                value = nurseSearchMobile,
                                onValueChange = { nurseSearchMobile = it },
                                label = { Text(s.t("Search nurse by mobile number or name", "मोबाइल नंबर या नाम से नर्स खोजें")) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (nurseSearchMobile.isNotBlank()) {
                                        IconButton(onClick = { nurseSearchMobile = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = AppFieldShape,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth().testTag("admin_nurse_mobile_search_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val filters = listOf(
                                    "ALL" to s.t("All", "सभी"),
                                    "NURSES" to s.t("Nurses (${activeCaregiversList.size})", "नर्स (${activeCaregiversList.size})"),
                                    "PENDING_DOCS" to s.t("Pending Docs (${pendingDocsList.size})", "लंबित दस्तावेज़ (${pendingDocsList.size})"),
                                    "ALL_DOCS" to s.t("All Docs (${documents.size})", "सभी दस्तावेज़ (${documents.size})")
                                )
                                items(filters) { (key, label) ->
                                    FilterChip(
                                        selected = nurseDocFilter == key,
                                        onClick = { nurseDocFilter = key },
                                        shape = RoundedCornerShape(12.dp),
                                        label = { Text(label) }
                                    )
                                }
                            }
                            if (nurseDocFilter == "ALL" || nurseDocFilter == "NURSES") {
                                Spacer(Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val lifecycleOptions = listOf(
                                        "ACTIVE_LIST" to s.t("Active (${activeCaregiversList.size})", "सक्रिय (${activeCaregiversList.size})"),
                                        "SUSPENDED" to s.t("Suspended ($suspendedCaregiversCount)", "निलंबित ($suspendedCaregiversCount)"),
                                        "ARCHIVED" to s.t("Archived ($archivedCaregiversCount)", "आर्काइव ($archivedCaregiversCount)"),
                                        "DELETED" to s.t("Deleted ($deletedCaregiversCount)", "हटाए गए ($deletedCaregiversCount)")
                                    )
                                    items(lifecycleOptions) { (key, label) ->
                                        FilterChip(
                                            selected = nurseLifecycleFilter == key,
                                            onClick = { nurseLifecycleFilter = key },
                                            shape = RoundedCornerShape(12.dp),
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("nurse_lifecycle_chip_$key")
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val profChips = listOf("ALL" to s.t("All Professions", "सभी पद")) +
                                        HealthcareCatalog.nurseProfessions.map { it to it }
                                    items(profChips) { (key, label) ->
                                        FilterChip(
                                            selected = nurseProfessionFilter == key,
                                            onClick = { nurseProfessionFilter = key },
                                            shape = RoundedCornerShape(12.dp),
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("nurse_profession_chip_${key.take(12)}")
                                        )
                                    }
                                }
                            }
                        }

                        if (nurseDocFilter == "ALL" || nurseDocFilter == "NURSES") {
                            item {
                                SectionHeader(
                                    Icons.Default.MedicalServices,
                                    s.t("Registered Nurses (${filteredCaregivers.size})", "पंजीकृत नर्स (${filteredCaregivers.size})"),
                                    s.t("Tap to inspect • Long-press or tap ⋮ for Edit/Suspend/Archive/Delete", "टैप कर प्रोफ़ाइल देखें • लॉन्ग-प्रेस या ⋮ से प्रबंधित करें")
                                )
                            }
                            if (filteredCaregivers.isEmpty()) {
                                item { EmptyFilterNotice(s.t("No matching nurses found in this view.", "इस सूची में कोई नर्स नहीं मिली।")) }
                            } else {
                                items(filteredCaregivers, key = { it.id }) { n ->
                                    val acctStatus = n.effectiveAccountStatus
                                    Surface(
                                        shape = AppCardShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (acctStatus == ProfileAccountStatus.SUSPENDED || acctStatus == ProfileAccountStatus.DELETED)
                                                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                            else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = { inspectNurse = n },
                                                onLongClick = { actionNurse = n }
                                            )
                                            .testTag("admin_nurse_card_${n.id}")
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ProfileAvatar(
                                                    photoUrl = n.profilePhotoUrl,
                                                    name = n.fullName,
                                                    isNurse = true,
                                                    size = 54.dp,
                                                    onClick = {
                                                        fullPhotoPreview = QuadPhotoPreview(
                                                            title = n.fullName,
                                                            subtitle = "${n.nurseCode} • ${n.profession}",
                                                            photoUrl = n.profilePhotoUrl,
                                                            isNurse = true
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("admin_nurse_thumb_${n.id}")
                                                )
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text("${n.fullName} (${n.nurseCode})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("${n.profession} • ${n.yearsExperience} yrs • ₹${n.expectedSalary}/mo", style = MaterialTheme.typography.bodySmall)
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        StatusBadge(n.verificationStatus)
                                                        if (acctStatus != ProfileAccountStatus.ACTIVE) {
                                                            StatusBadge(acctStatus)
                                                        }
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { actionNurse = n },
                                                    modifier = Modifier.testTag("admin_nurse_more_${n.id}")
                                                ) {
                                                    Icon(Icons.Default.MoreVert, contentDescription = s.t("Profile Actions", "प्रोफ़ाइल विकल्प"))
                                                }
                                            }
                                            Text("${s.t("Mobile", "मोबाइल")}: ${n.mobile} • ${n.preferredWorkingArea}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                            if (acctStatus != ProfileAccountStatus.ACTIVE && n.statusReason.isNotBlank()) {
                                                Text(
                                                    text = "${s.t("Reason", "कारण")}: ${n.statusReason}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(
                                                    onClick = { inspectNurse = n },
                                                    shape = AppButtonShape,
                                                    modifier = Modifier.weight(1f).height(46.dp)
                                                ) {
                                                    Text(s.t("Full Profile", "प्रोफ़ाइल देखें"))
                                                }
                                                if (acctStatus == ProfileAccountStatus.ACTIVE) {
                                                    Button(
                                                        onClick = { reviewCaregiver = n },
                                                        shape = AppButtonShape,
                                                        modifier = Modifier.weight(1f).height(46.dp)
                                                    ) {
                                                        Text(s.t("Approve / Reject", "समीक्षा करें"))
                                                    }
                                                } else {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            lifecycleAction = AdminLifecyclePendingAction(
                                                                nurse = n,
                                                                targetStatus = ProfileAccountStatus.ACTIVE
                                                            )
                                                        },
                                                        shape = AppButtonShape,
                                                        modifier = Modifier.weight(1f).height(46.dp)
                                                    ) {
                                                        Text(
                                                            if (acctStatus == ProfileAccountStatus.SUSPENDED) s.t("Unsuspend", "निलंबन हटाएँ")
                                                            else s.t("Reactivate", "पुनः सक्रिय करें")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (nurseDocFilter != "NURSES") {
                            item {
                                SectionHeader(
                                    Icons.Default.FolderShared,
                                    if (nurseDocFilter == "PENDING_DOCS") s.t("Pending Documents (${visibleDocs.size})", "लंबित दस्तावेज़ (${visibleDocs.size})")
                                    else s.t("Document Verification Queue (${visibleDocs.size})", "दस्तावेज़ सत्यापन कतार (${visibleDocs.size})")
                                )
                            }
                            if (visibleDocs.isEmpty()) {
                                item { EmptyFilterNotice(s.t("No pending documents to review.", "समीक्षा के लिए कोई लंबित दस्तावेज़ नहीं है।")) }
                            } else {
                                items(visibleDocs, key = { it.id }) { doc ->
                                    Card(
                                        shape = AppCardShape,
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Column(Modifier.weight(1f)) {
                                                    Text("${doc.ownerRole}: ${doc.category.replace('_', ' ')}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                    Text(doc.fileName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                StatusBadge(doc.verificationStatus)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (doc.previewBase64.isNotBlank()) {
                                                    OutlinedButton(
                                                        onClick = { previewImagePair = doc.category to doc.previewBase64 },
                                                        shape = AppButtonShape,
                                                        modifier = Modifier.height(44.dp)
                                                    ) {
                                                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(s.t("View", "देखें"))
                                                    }
                                                }
                                                FilledTonalButton(
                                                    onClick = { reviewDoc = doc },
                                                    shape = AppButtonShape,
                                                    modifier = Modifier.weight(1f).height(44.dp)
                                                ) {
                                                    Text(s.t("Verify / Reject", "सत्यापित / अस्वीकृत"))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    val activePatientsList = remember(patients) {
                        patients.filter { it.effectiveAccountStatus !in setOf(ProfileAccountStatus.ARCHIVED, ProfileAccountStatus.DELETED) }
                    }
                    val suspendedPatientsCount = remember(patients) {
                        patients.count { it.effectiveAccountStatus == ProfileAccountStatus.SUSPENDED }
                    }
                    val archivedPatientsCount = remember(patients) {
                        patients.count { it.effectiveAccountStatus == ProfileAccountStatus.ARCHIVED }
                    }
                    val deletedPatientsCount = remember(patients) {
                        patients.count { it.effectiveAccountStatus == ProfileAccountStatus.DELETED }
                    }

                    val filteredPatients = remember(patients, patientSearchMobile, patientLifecycleFilter) {
                        val byLifecycle = when (patientLifecycleFilter) {
                            "SUSPENDED" -> patients.filter { it.effectiveAccountStatus == ProfileAccountStatus.SUSPENDED }
                            "ARCHIVED" -> patients.filter { it.effectiveAccountStatus == ProfileAccountStatus.ARCHIVED }
                            "DELETED" -> patients.filter { it.effectiveAccountStatus == ProfileAccountStatus.DELETED }
                            else -> patients.filter { it.effectiveAccountStatus !in setOf(ProfileAccountStatus.ARCHIVED, ProfileAccountStatus.DELETED) }
                        }
                        if (patientSearchMobile.isBlank()) byLifecycle
                        else byLifecycle.filter {
                            matchesMobileQuery(patientSearchMobile, it.mobile, it.alternateMobile) ||
                                it.fullName.contains(patientSearchMobile, true) ||
                                it.patientCode.contains(patientSearchMobile, true)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            OutlinedTextField(
                                value = patientSearchMobile,
                                onValueChange = { patientSearchMobile = it },
                                label = { Text(s.t("Search patient by mobile number or name", "मोबाइल नंबर या नाम से मरीज खोजें")) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (patientSearchMobile.isNotBlank()) {
                                        IconButton(onClick = { patientSearchMobile = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = AppFieldShape,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth().testTag("admin_patient_mobile_search_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val sections = listOf(
                                    "ALL" to s.t("All", "सभी"),
                                    "PATIENTS" to s.t("Patients (${activePatientsList.size})", "मरीज (${activePatientsList.size})"),
                                    "MEDICINES" to s.t("Medicine Orders (${medicineOrders.size})", "दवा (${medicineOrders.size})"),
                                    "COMPLAINTS" to s.t("Support (${complaints.size})", "शिकायतें (${complaints.size})")
                                )
                                items(sections) { (key, label) ->
                                    FilterChip(
                                        selected = opsSectionFilter == key,
                                        onClick = { opsSectionFilter = key },
                                        shape = RoundedCornerShape(12.dp),
                                        label = { Text(label) }
                                    )
                                }
                            }
                            if (opsSectionFilter == "ALL" || opsSectionFilter == "PATIENTS") {
                                Spacer(Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val lifecycleOptions = listOf(
                                        "ACTIVE_LIST" to s.t("Active (${activePatientsList.size})", "सक्रिय (${activePatientsList.size})"),
                                        "SUSPENDED" to s.t("Suspended ($suspendedPatientsCount)", "निलंबित ($suspendedPatientsCount)"),
                                        "ARCHIVED" to s.t("Archived ($archivedPatientsCount)", "आर्काइव ($archivedPatientsCount)"),
                                        "DELETED" to s.t("Deleted ($deletedPatientsCount)", "हटाए गए ($deletedPatientsCount)")
                                    )
                                    items(lifecycleOptions) { (key, label) ->
                                        FilterChip(
                                            selected = patientLifecycleFilter == key,
                                            onClick = { patientLifecycleFilter = key },
                                            shape = RoundedCornerShape(12.dp),
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("patient_lifecycle_chip_$key")
                                        )
                                    }
                                }
                            }
                        }

                        if (opsSectionFilter == "ALL" || opsSectionFilter == "PATIENTS") {
                            item {
                                SectionHeader(
                                    Icons.Default.People,
                                    s.t("Registered Patients (${filteredPatients.size})", "पंजीकृत मरीज (${filteredPatients.size})"),
                                    s.t("Tap to inspect • Long-press or tap ⋮ for Edit/Suspend/Archive/Delete", "टैप कर प्रोफ़ाइल देखें • लॉन्ग-प्रेस या ⋮ से प्रबंधित करें")
                                )
                            }
                            if (filteredPatients.isEmpty()) {
                                item { EmptyFilterNotice(s.t("No matching patients found in this view.", "इस सूची में कोई मरीज नहीं मिला।")) }
                            } else {
                                items(filteredPatients, key = { it.id }) { p ->
                                    val acctStatus = p.effectiveAccountStatus
                                    Surface(
                                        shape = AppCardShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (acctStatus == ProfileAccountStatus.SUSPENDED || acctStatus == ProfileAccountStatus.DELETED)
                                                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                            else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = { inspectPatient = p },
                                                onLongClick = { actionPatient = p }
                                            )
                                            .testTag("admin_patient_card_${p.id}")
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ProfileAvatar(
                                                    photoUrl = p.profilePhotoUrl,
                                                    name = p.fullName,
                                                    isNurse = false,
                                                    size = 54.dp,
                                                    onClick = {
                                                        fullPhotoPreview = QuadPhotoPreview(
                                                            title = p.fullName,
                                                            subtitle = p.patientCode,
                                                            photoUrl = p.profilePhotoUrl,
                                                            isNurse = false
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("admin_patient_thumb_${p.id}")
                                                )
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text("${p.fullName} (${p.patientCode})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("${p.mobile} • ${p.age}y ${p.gender} • ${p.city}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        StatusBadge(p.registrationStatus)
                                                        if (acctStatus != ProfileAccountStatus.ACTIVE) {
                                                            StatusBadge(acctStatus)
                                                        }
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { actionPatient = p },
                                                    modifier = Modifier.testTag("admin_patient_more_${p.id}")
                                                ) {
                                                    Icon(Icons.Default.MoreVert, contentDescription = s.t("Profile Actions", "प्रोफ़ाइल विकल्प"))
                                                }
                                            }
                                            Text("${s.t("Service", "सेवा")}: ${p.serviceRequired} • ${p.govIdType} (${p.govIdMasked})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (acctStatus != ProfileAccountStatus.ACTIVE && p.statusReason.isNotBlank()) {
                                                Text(
                                                    text = "${s.t("Reason", "कारण")}: ${p.statusReason}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                FilledTonalButton(
                                                    onClick = { inspectPatient = p },
                                                    shape = AppButtonShape,
                                                    modifier = Modifier.weight(1f).height(44.dp)
                                                ) {
                                                    Text(s.t("View Complete Profile", "पूरी प्रोफ़ाइल देखें"))
                                                }
                                                if (acctStatus != ProfileAccountStatus.ACTIVE) {
                                                    Button(
                                                        onClick = {
                                                            lifecycleAction = AdminLifecyclePendingAction(
                                                                patient = p,
                                                                targetStatus = ProfileAccountStatus.ACTIVE
                                                            )
                                                        },
                                                        shape = AppButtonShape,
                                                        modifier = Modifier.height(44.dp)
                                                    ) {
                                                        Text(
                                                            if (acctStatus == ProfileAccountStatus.SUSPENDED) s.t("Unsuspend", "निलंबन हटाएँ")
                                                            else s.t("Reactivate", "पुनः सक्रिय करें")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (opsSectionFilter == "ALL" || opsSectionFilter == "MEDICINES") {
                            item { SectionHeader(Icons.Default.AccountBalanceWallet, s.t("Medicine Orders (${medicineOrders.size})", "दवा ऑर्डर (${medicineOrders.size})")) }
                            if (medicineOrders.isEmpty()) {
                                item { EmptyFilterNotice(s.t("No medicine orders yet.", "अभी कोई दवा ऑर्डर नहीं है।")) }
                            } else {
                                items(medicineOrders, key = { it.id }) { ord ->
                                    Card(
                                        shape = AppCardShape,
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("${ord.orderCode} • ${ord.patientName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                StatusBadge(ord.status)
                                            }
                                            Text(ord.medicineList, style = MaterialTheme.typography.bodySmall)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                FilledTonalButton(
                                                    onClick = { viewModel.adminUpdateMedicineOrder(ord, "CONFIRMED", 500, ord.paymentStatus) },
                                                    shape = AppButtonShape,
                                                    modifier = Modifier.weight(1f)
                                                ) { Text("Confirm") }
                                                FilledTonalButton(
                                                    onClick = { viewModel.adminUpdateMedicineOrder(ord, "DISPATCHED", ord.estimatedAmount.toInt().coerceAtLeast(500), ord.paymentStatus) },
                                                    shape = AppButtonShape,
                                                    modifier = Modifier.weight(1f)
                                                ) { Text("Dispatch") }
                                                Button(
                                                    onClick = { viewModel.adminUpdateMedicineOrder(ord, "DELIVERED", ord.estimatedAmount.toInt().coerceAtLeast(500), "PAID") },
                                                    shape = AppButtonShape,
                                                    modifier = Modifier.weight(1f)
                                                ) { Text("Deliver") }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (opsSectionFilter == "ALL" || opsSectionFilter == "COMPLAINTS") {
                            item { SectionHeader(Icons.Default.CheckCircle, s.t("Support & Complaints (${complaints.size})", "शिकायतें (${complaints.size})")) }
                            if (complaints.isEmpty()) {
                                item { EmptyFilterNotice(s.t("No open support tickets.", "कोई लंबित शिकायत नहीं है।")) }
                            } else {
                                items(complaints, key = { it.id }) { c ->
                                    Card(
                                        shape = AppCardShape,
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("${c.userRole}: ${c.subject}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                StatusBadge(c.status)
                                            }
                                            Text(c.description, style = MaterialTheme.typography.bodySmall)
                                            if (c.status != "RESOLVED") {
                                                Button(
                                                    onClick = { viewModel.adminResolveComplaint(c, "Resolved by Ranchi Admin Team", "RESOLVED") },
                                                    shape = AppButtonShape,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(s.t("Mark Resolved", "समाधान चिह्नित करें"))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    var upiId by remember(companySettings.upiId) { mutableStateOf(companySettings.upiId) }
                    var upiPayee by remember(companySettings.upiPayeeName) { mutableStateOf(companySettings.upiPayeeName) }
                    var phone by remember(companySettings.phone) { mutableStateOf(companySettings.phone) }
                    var email by remember(companySettings.email) { mutableStateOf(companySettings.email) }
                    var address by remember(companySettings.address) { mutableStateOf(companySettings.address) }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            AppearanceSettingsCard()
                        }
                        item {
                            SectionHeader(
                                Icons.Default.Settings,
                                s.t("Company Profile & UPI Settings", "कंपनी प्रोफ़ाइल एवं UPI सेटिंग्स"),
                                s.t("Update official Ranchi office contact & UPI payment receiver", "आधिकारिक राँची कार्यालय व UPI भुगतान विवरण अपडेट करें")
                            )
                        }
                        item { OutlinedTextField(address, { address = it }, label = { Text("Company Address") }, minLines = 2, shape = AppFieldShape, modifier = Modifier.fillMaxWidth()) }
                        item { OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true, shape = AppFieldShape, modifier = Modifier.fillMaxWidth()) }
                        item { OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, shape = AppFieldShape, modifier = Modifier.fillMaxWidth()) }
                        item { OutlinedTextField(upiId, { upiId = it }, label = { Text("Official UPI ID") }, singleLine = true, shape = AppFieldShape, modifier = Modifier.fillMaxWidth().testTag("admin_upi_input")) }
                        item { OutlinedTextField(upiPayee, { upiPayee = it }, label = { Text("UPI Payee Name") }, singleLine = true, shape = AppFieldShape, modifier = Modifier.fillMaxWidth()) }
                        item {
                            AdminPaymentQrManagerCard(
                                companySettings = companySettings,
                                isBusy = isBusy,
                                onUploadQr = { uri -> viewModel.adminUploadPaymentQr(context, uri) },
                                onRemoveQr = { viewModel.adminRemovePaymentQr() }
                            )
                        }
                        item {
                            Card(
                                onClick = { showServiceManagement = true },
                                shape = AppCardShape,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_open_service_management_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MedicalServices,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.t("Service & Pricing Management", "सेवा एवं मूल्य प्रबंधन"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = s.t(
                                                "Manage service images, Fixed/Daily/Weekly/Monthly pricing, GST & offers (${services.size})",
                                                "सेवा छवियाँ, मूल्य, GST व ऑफर प्रबंधित करें (${services.size})"
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                        item {
                            Card(
                                onClick = { showWallpaperManagement = true },
                                shape = AppCardShape,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_open_wallpaper_management_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Collections,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.t("Wallpaper Management", "वॉलपेपर प्रबंधन"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = s.t(
                                                "Upload, preview, replace, reorder or delete portal wallpapers (${wallpapers.size}/10)",
                                                "वॉलपेपर अपलोड, प्रीव्यू, बदलें, क्रम बदलें या हटाएँ (${wallpapers.size}/10)"
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        item {
                            AdminPhoneSecurityCard(
                                configuredAdminPhoneE164 = companySettings.adminPhoneE164,
                                isBusy = isBusy,
                                onPhoneVerifiedAndLinked = { verifiedE164 ->
                                    viewModel.adminCompleteVerifiedPhoneLink(verifiedE164)
                                }
                            )
                        }
                        item {
                            ElevatedCard(shape = AppCardShape, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        s.t("Authorized Admin Accounts", "अधिकृत एडमिन खाते"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    CompanyDefaults.BOOTSTRAPPED_ADMIN_PHONES.sorted().forEach { adminPhone ->
                                        Text(
                                            "• $adminPhone (Mobile OTP)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    CompanyDefaults.BOOTSTRAPPED_ADMIN_EMAILS.sorted().forEach { adminEmail ->
                                        Text(
                                            "• $adminEmail",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Button(
                                onClick = {
                                    viewModel.adminSaveCompanySettings(
                                        CompanySettings(
                                            companyName = companySettings.companyName,
                                            tagline = companySettings.tagline,
                                            address = address,
                                            phone = phone,
                                            email = email,
                                            website = companySettings.website,
                                            upiId = upiId,
                                            upiPayeeName = upiPayee,
                                            adminPhoneE164 = companySettings.adminPhoneE164,
                                            upiQrImageUrl = companySettings.upiQrImageUrl,
                                            upiQrStoragePath = companySettings.upiQrStoragePath
                                        )
                                    )
                                },
                                enabled = !isBusy,
                                shape = AppButtonShape,
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_save_settings_button")
                            ) { Text(s.save) }
                        }
                    }
                }
            }
        }
    }

    // Direct Full Patient Profile Inspection Dialog
    inspectPatient?.let { patient ->
        AdminPatientProfileDialog(
            patient = patient,
            allDocuments = documents,
            allBookings = bookings,
            onDismiss = { inspectPatient = null },
            onPreviewDocument = { title, b64 -> previewImagePair = title to b64 },
            onVerifyDocument = { doc -> reviewDoc = doc },
            onManageBooking = { bk -> manageBooking = bk },
            onEnlargePhoto = { title, sub, url, isNurse ->
                fullPhotoPreview = QuadPhotoPreview(title, sub, url, isNurse)
            },
            onOpenActions = { p -> actionPatient = p }
        )
    }

    // Direct Full Nurse Profile Inspection Dialog
    inspectNurse?.let { nurse ->
        AdminNurseProfileDialog(
            nurse = nurse,
            allDocuments = documents,
            allBookings = bookings,
            onDismiss = { inspectNurse = null },
            onPreviewDocument = { title, b64 -> previewImagePair = title to b64 },
            onVerifyDocument = { doc -> reviewDoc = doc },
            onReviewNurse = { n -> reviewCaregiver = n },
            onEnlargePhoto = { title, sub, url, isNurse ->
                fullPhotoPreview = QuadPhotoPreview(title, sub, url, isNurse)
            },
            onOpenActions = { n -> actionNurse = n }
        )
    }

    // Admin Booking Review + Verified Nurse Allocation + Payment Verification Dialog
    manageBooking?.let { bk ->
        var newStatus by remember(bk.id) { mutableStateOf(bk.status) }
        var selectedNurseUid by remember(bk.id) { mutableStateOf(bk.assignedNurseUid) }
        var adminNotes by remember(bk.id) { mutableStateOf(bk.adminNotes) }
        var svcAmt by remember(bk.id) { mutableStateOf(bk.serviceAmount.toString()) }
        var addCharges by remember(bk.id) { mutableStateOf(bk.additionalCharges.toString()) }
        var discount by remember(bk.id) { mutableStateOf(bk.discount.toString()) }
        var payStatus by remember(bk.id) { mutableStateOf(bk.paymentStatus) }
        var payNotes by remember(bk.id) { mutableStateOf(bk.paymentNotes) }

        val nurseLabels = listOf("Unassigned") + verifiedNurses.map { "${it.fullName} (${it.nurseCode} • ${it.profession})" }
        val currentNurseObj = verifiedNurses.firstOrNull { it.userId == selectedNurseUid }
        val currentNurseLabel = currentNurseObj?.let { "${it.fullName} (${it.nurseCode} • ${it.profession})" } ?: "Unassigned"

        AlertDialog(
            onDismissRequest = { manageBooking = null },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Manage ${bk.bookingCode}") },
            text = {
                LazyColumn(modifier = Modifier.height(420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (bk.pricingVersion > 0L) {
                                    Text(
                                        text = "Locked Snapshot v${bk.pricingVersion} • ${bk.pricingModel} (₹${bk.unitPrice} × ${bk.quantity})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Taxable: ₹${bk.taxableAmount} • GST (${ServicePricingEngine.formatRate(bk.gstRatePercent)}%): ₹${bk.gstAmount} • Travel Included",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = "Historical Booking Amount: ₹${bk.finalAmount} (${bk.paymentStatus})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                OutlinedButton(
                                    onClick = { invoiceBooking = bk },
                                    shape = AppButtonShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_manage_booking_invoice_pdf_btn")
                                ) {
                                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("View / Download Invoice PDF")
                                }
                            }
                        }
                    }
                    item {
                        DropdownField(
                            label = "Booking Status",
                            selected = newStatus,
                            options = listOf("PENDING", "ADMIN_REVIEW", "APPROVED", "CAREGIVER_ASSIGNED", "CONFIRMED", "IN_PROGRESS", "COMPLETED", "REJECTED", "CANCELLED", "RESCHEDULED"),
                            onSelect = { newStatus = it }
                        )
                    }
                    item {
                        DropdownField(
                            label = "Assign Verified Nurse (${verifiedNurses.size} verified)",
                            selected = currentNurseLabel,
                            options = nurseLabels,
                            onSelect = { label ->
                                val idx = nurseLabels.indexOf(label) - 1
                                selectedNurseUid = verifiedNurses.getOrNull(idx)?.userId ?: ""
                            }
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(svcAmt, { svcAmt = it.filter(Char::isDigit) }, label = { Text("Service ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = AppFieldShape, modifier = Modifier.weight(1f))
                            OutlinedTextField(addCharges, { addCharges = it.filter(Char::isDigit) }, label = { Text("Extra ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = AppFieldShape, modifier = Modifier.weight(1f))
                            OutlinedTextField(discount, { discount = it.filter(Char::isDigit) }, label = { Text("Disc ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = AppFieldShape, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        DropdownField(
                            label = "Payment Status",
                            selected = payStatus,
                            options = listOf("UNPAID", "PENDING_VERIFICATION", "PARTIALLY_PAID", "PAID", "REFUNDED"),
                            onSelect = { payStatus = it }
                        )
                    }
                    item { OutlinedTextField(payNotes, { payNotes = it }, label = { Text("Payment Verification Notes") }, shape = AppFieldShape, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(adminNotes, { adminNotes = it }, label = { Text("Admin Remarks") }, shape = AppFieldShape, modifier = Modifier.fillMaxWidth()) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.adminUpdateBooking(
                            booking = bk,
                            newStatus = newStatus,
                            assignedNurse = currentNurseObj,
                            adminNotes = adminNotes,
                            serviceAmount = svcAmt.toIntOrNull() ?: bk.serviceAmount.toInt(),
                            additionalCharges = addCharges.toIntOrNull() ?: 0,
                            discount = discount.toIntOrNull() ?: 0,
                            paymentStatus = payStatus,
                            paymentNotes = payNotes
                        ) { manageBooking = null }
                    },
                    enabled = !isBusy,
                    shape = AppButtonShape
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { manageBooking = null }) { Text(s.cancel) } }
        )
    }

    // Review Caregiver Dialog
    reviewCaregiver?.let { n ->
        var status by remember(n.id) { mutableStateOf(n.verificationStatus) }
        var remarks by remember(n.id) { mutableStateOf(n.adminRemarks) }
        AlertDialog(
            onDismissRequest = { reviewCaregiver = null },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Verify ${n.fullName} (${n.nurseCode})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownField(
                        label = "Verification Status",
                        selected = status,
                        options = listOf("PENDING", "UNDER_REVIEW", "VERIFIED", "REJECTED"),
                        onSelect = { status = it }
                    )
                    OutlinedTextField(remarks, { remarks = it }, label = { Text("Admin Verification Remarks") }, minLines = 2, shape = AppFieldShape, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.adminReviewCaregiver(n.userId, status, remarks)
                        reviewCaregiver = null
                    },
                    shape = AppButtonShape
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { reviewCaregiver = null }) { Text(s.cancel) } }
        )
    }

    // Review Document Dialog
    reviewDoc?.let { d ->
        var status by remember(d.id) { mutableStateOf(d.verificationStatus) }
        var remarks by remember(d.id) { mutableStateOf(d.rejectionRemarks) }
        AlertDialog(
            onDismissRequest = { reviewDoc = null },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Verify ${d.category.replace('_', ' ')}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownField(
                        label = "Document Status",
                        selected = status,
                        options = listOf("PENDING", "UNDER_REVIEW", "VERIFIED", "REJECTED"),
                        onSelect = { status = it }
                    )
                    OutlinedTextField(remarks, { remarks = it }, label = { Text("Remarks / Re-upload Request") }, minLines = 2, shape = AppFieldShape, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.adminVerifyDocument(d, status, remarks)
                        reviewDoc = null
                    },
                    shape = AppButtonShape
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { reviewDoc = null }) { Text(s.cancel) } }
        )
    }

    previewImagePair?.let { (title, b64) ->
        Base64ImagePreviewDialog(title = title, subtitle = "Secure Admin Preview", base64 = b64, onDismiss = { previewImagePair = null })
    }

    // Admin Long-Press / Action Menu for Patient
    actionPatient?.let { patient ->
        val acctStatus = patient.effectiveAccountStatus
        AdminProfileActionDialog(
            name = patient.fullName,
            code = patient.patientCode,
            mobile = patient.mobile,
            photoUrl = patient.profilePhotoUrl,
            accountStatus = acctStatus,
            isNurse = false,
            onDismiss = { actionPatient = null },
            onViewPhoto = {
                fullPhotoPreview = QuadPhotoPreview(patient.fullName, patient.patientCode, patient.profilePhotoUrl, false)
            },
            onEditProfile = {
                actionPatient = null
                editPatient = patient
            },
            onMessage = {
                actionPatient = null
                messageTarget = AdminMessageTarget(patient.fullName, patient.patientCode, patient.mobile, patient.profilePhotoUrl, false)
            },
            onToggleSuspend = {
                actionPatient = null
                val nextStatus = if (acctStatus == ProfileAccountStatus.SUSPENDED) ProfileAccountStatus.ACTIVE else ProfileAccountStatus.SUSPENDED
                lifecycleAction = AdminLifecyclePendingAction(patient = patient, targetStatus = nextStatus)
            },
            onToggleArchive = {
                actionPatient = null
                val nextStatus = if (acctStatus == ProfileAccountStatus.ARCHIVED) ProfileAccountStatus.ACTIVE else ProfileAccountStatus.ARCHIVED
                lifecycleAction = AdminLifecyclePendingAction(patient = patient, targetStatus = nextStatus)
            },
            onDeleteOrRestore = {
                actionPatient = null
                val nextStatus = if (acctStatus == ProfileAccountStatus.DELETED) ProfileAccountStatus.ACTIVE else ProfileAccountStatus.DELETED
                lifecycleAction = AdminLifecyclePendingAction(patient = patient, targetStatus = nextStatus)
            }
        )
    }

    // Admin Long-Press / Action Menu for Nurse
    actionNurse?.let { nurse ->
        val acctStatus = nurse.effectiveAccountStatus
        AdminProfileActionDialog(
            name = nurse.fullName,
            code = nurse.nurseCode,
            mobile = nurse.mobile,
            photoUrl = nurse.profilePhotoUrl,
            accountStatus = acctStatus,
            isNurse = true,
            onDismiss = { actionNurse = null },
            onViewPhoto = {
                fullPhotoPreview = QuadPhotoPreview(nurse.fullName, "${nurse.nurseCode} • ${nurse.profession}", nurse.profilePhotoUrl, true)
            },
            onEditProfile = {
                actionNurse = null
                editNurse = nurse
            },
            onMessage = {
                actionNurse = null
                messageTarget = AdminMessageTarget(nurse.fullName, nurse.nurseCode, nurse.mobile, nurse.profilePhotoUrl, true)
            },
            onToggleSuspend = {
                actionNurse = null
                val nextStatus = if (acctStatus == ProfileAccountStatus.SUSPENDED) ProfileAccountStatus.ACTIVE else ProfileAccountStatus.SUSPENDED
                lifecycleAction = AdminLifecyclePendingAction(nurse = nurse, targetStatus = nextStatus)
            },
            onToggleArchive = {
                actionNurse = null
                val nextStatus = if (acctStatus == ProfileAccountStatus.ARCHIVED) ProfileAccountStatus.ACTIVE else ProfileAccountStatus.ARCHIVED
                lifecycleAction = AdminLifecyclePendingAction(nurse = nurse, targetStatus = nextStatus)
            },
            onDeleteOrRestore = {
                actionNurse = null
                val nextStatus = if (acctStatus == ProfileAccountStatus.DELETED) ProfileAccountStatus.ACTIVE else ProfileAccountStatus.DELETED
                lifecycleAction = AdminLifecyclePendingAction(nurse = nurse, targetStatus = nextStatus)
            }
        )
    }

    // Admin Edit Patient Dialog
    editPatient?.let { p ->
        AdminEditPatientDialog(
            patient = p,
            isBusy = isBusy,
            onDismiss = { editPatient = null },
            onSave = { name, age, gender, mob, alt, addr, city, dist, st, pin, svc, cond, shift, instr ->
                viewModel.adminEditPatient(
                    p, name, age, gender, mob, alt, addr, city, dist, st, pin, svc, cond, shift, instr
                ) { editPatient = null }
            }
        )
    }

    // Admin Edit Nurse Dialog
    editNurse?.let { n ->
        AdminEditNurseDialog(
            nurse = n,
            isBusy = isBusy,
            onDismiss = { editNurse = null },
            onSave = { name, father, mob, alt, emerg, addr, city, dist, st, pin, prof, council, exp, area, sal, daily, shift ->
                viewModel.adminEditCaregiver(
                    n, name, father, mob, alt, emerg, addr, city, dist, st, pin, prof, council, exp, area, sal, daily, shift
                ) { editNurse = null }
            }
        )
    }

    // Admin Lifecycle Confirmation Dialog (Suspend / Unsuspend / Archive / Reactivate / Soft Delete)
    lifecycleAction?.let { pending ->
        AdminLifecycleConfirmDialog(
            action = pending,
            isBusy = isBusy,
            onDismiss = { lifecycleAction = null },
            onConfirm = { reason ->
                pending.patient?.let { pt ->
                    viewModel.adminChangePatientStatus(pt, pending.targetStatus, reason) {
                        lifecycleAction = null
                    }
                }
                pending.nurse?.let { nr ->
                    viewModel.adminChangeCaregiverStatus(nr, pending.targetStatus, reason) {
                        lifecycleAction = null
                    }
                }
            }
        )
    }

    // Admin Internal Messenger UI Entry Point Dialog
    messageTarget?.let { target ->
        AdminMessageEntryDialog(
            target = target,
            onDismiss = { messageTarget = null }
        )
    }

    // Admin Full Profile Photo Viewer Dialog
    fullPhotoPreview?.let { preview ->
        FullProfilePhotoDialog(
            title = preview.title,
            subtitle = preview.subtitle,
            photoUrl = preview.photoUrl,
            isNurse = preview.isNurse,
            onDismiss = { fullPhotoPreview = null }
        )
    }

    // Admin Booking Invoice Preview & PDF Download Dialog
    invoiceBooking?.let { bk ->
        BookingInvoiceDialog(
            booking = bk,
            companySettings = companySettings,
            onDismiss = { invoiceBooking = null },
            onMessage = viewModel::showToast
        )
    }

    // Admin Duty Assignment Dialog (12h/24h GPS & Daily Salary Rate)
    assignDutyBooking?.let { bk ->
        AdminAssignDutyDialog(
            booking = bk,
            verifiedCaregivers = verifiedNurses,
            isBusy = isBusy,
            onDismiss = { assignDutyBooking = null },
            onAssign = { nurse, dutyType, startDt, endDt, startEpoch, endEpoch, lat, lng, addr, dailyRate, halfRate, otRate, notes ->
                viewModel.adminCreateDutyAssignment(
                    booking = bk,
                    nurse = nurse,
                    dutyType = dutyType,
                    scheduledStartDateTime = startDt,
                    scheduledEndDateTime = endDt,
                    scheduledStartEpochMs = startEpoch,
                    scheduledEndEpochMs = endEpoch,
                    patientLat = lat,
                    patientLng = lng,
                    approvedAddress = addr,
                    applicableDailyRateInr = dailyRate,
                    applicableHalfDayRateInr = halfRate,
                    applicableOvertimeHourlyRateInr = otRate,
                    adminNotes = notes
                ) {
                    assignDutyBooking = null
                }
            }
        )
    }
}

private data class QuadPhotoPreview(
    val title: String,
    val subtitle: String,
    val photoUrl: String,
    val isNurse: Boolean
)

@Composable
private fun AdminKpiTile(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val containerColor = if (highlight) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (highlight) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(Modifier.padding(horizontal = 11.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyFilterNotice(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
