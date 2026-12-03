package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.People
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CaregiverProfile
import com.example.data.model.CompanyDefaults
import com.example.data.model.CompanySettings
import com.example.data.model.ServiceBooking
import com.example.data.model.UserDocument
import com.example.i18n.AppLanguage
import com.example.i18n.appStrings
import com.example.ui.components.Base64ImagePreviewDialog
import com.example.ui.components.DropdownField
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.HealthyHomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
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

    val patients by viewModel.allPatients.collectAsStateWithLifecycle()
    val caregivers by viewModel.allCaregivers.collectAsStateWithLifecycle()
    val documents by viewModel.allDocuments.collectAsStateWithLifecycle()
    val bookings by viewModel.allBookings.collectAsStateWithLifecycle()
    val medicineOrders by viewModel.allMedicineOrders.collectAsStateWithLifecycle()
    val complaints by viewModel.allComplaints.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val companySettings by viewModel.companySettings.collectAsStateWithLifecycle()
    val isBusy by viewModel.busy.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var manageBooking by remember { mutableStateOf<ServiceBooking?>(null) }
    var reviewCaregiver by remember { mutableStateOf<CaregiverProfile?>(null) }
    var reviewDoc by remember { mutableStateOf<UserDocument?>(null) }
    var previewImagePair by remember { mutableStateOf<Pair<String, String>?>(null) }

    val verifiedNurses = remember(caregivers) { caregivers.filter { it.verificationStatus == "VERIFIED" } }

    // Live KPI Metrics
    val pendingDocsCount = documents.count { it.verificationStatus in setOf("PENDING", "UNDER_REVIEW") }
    val pendingBookingsCount = bookings.count { it.status in setOf("PENDING", "ADMIN_REVIEW") }
    val confirmedBookingsCount = bookings.count { it.status == "CONFIRMED" }
    val activeServicesCount = bookings.count { it.status == "IN_PROGRESS" }
    val completedServicesCount = bookings.count { it.status == "COMPLETED" }
    val pendingPaymentsCount = bookings.count { it.paymentStatus in setOf("UNPAID", "PENDING_VERIFICATION", "PARTIALLY_PAID") }
    val totalRevenue = bookings.filter { it.paymentStatus == "PAID" }.sumOf { it.finalAmount }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(s.adminPortal, style = MaterialTheme.typography.titleMedium)
                        Text(s.companyName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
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
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = "Overview") },
                    label = { Text(s.t("Overview", "सारांश")) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Bookings") },
                    label = { Text(s.t("Bookings", "बुकिंग")) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.MedicalServices, contentDescription = "Nurses") },
                    label = { Text(s.t("Nurses/Docs", "नर्स/दस्तावेज़")) }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.People, contentDescription = "Operations") },
                    label = { Text(s.t("Ops & Rx", "संचालन")) }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text(s.t("Settings", "सेटिंग्स")) }
                )
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SectionHeader(
                        Icons.Default.AdminPanelSettings,
                        s.t("Live Operations KPIs", "लाइव संचालन डैशबोर्ड"),
                        s.t("Real-time Firestore metrics across Ranchi operations", "राँची संचालन के लाइव आँकड़े")
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdminKpiTile(s.t("Patient Regs", "मरीज पंजीकरण"), "${patients.size}", Modifier.weight(1f))
                            AdminKpiTile(s.t("Nurse Regs", "नर्स पंजीकरण"), "${caregivers.size}", Modifier.weight(1f))
                            AdminKpiTile(s.t("Pending Docs", "लंबित दस्तावेज़"), "$pendingDocsCount", Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdminKpiTile(s.t("Pending Bookings", "लंबित बुकिंग"), "$pendingBookingsCount", Modifier.weight(1f))
                            AdminKpiTile(s.t("Confirmed", "पुष्ट बुकिंग"), "$confirmedBookingsCount", Modifier.weight(1f))
                            AdminKpiTile(s.t("Active Care", "सक्रिय सेवा"), "$activeServicesCount", Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdminKpiTile(s.t("Completed", "पूर्ण सेवाएँ"), "$completedServicesCount", Modifier.weight(1f))
                            AdminKpiTile(s.t("Pending Pay", "लंबित भुगतान"), "$pendingPaymentsCount", Modifier.weight(1f))
                            AdminKpiTile(s.t("Revenue", "कुल आय"), "₹$totalRevenue", Modifier.weight(1f))
                        }
                    }
                }

                // Quick Portal Previews for Admin Founder
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(s.t("Admin Role Inspection Switcher", "एडमिन भूमिका स्विचर"), style = MaterialTheme.typography.titleSmall)
                            Text(
                                s.t("Switch to test Patient or Nurse registration & booking flows with your authorized account.", "अपने अधिकृत खाते से मरीज या नर्स प्रवाह जांचने के लिए स्विच करें।"),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(onClick = onOpenPatientWorkspace, modifier = Modifier.weight(1f)) {
                                    Text(s.t("Patient Portal", "मरीज पोर्टल"))
                                }
                                FilledTonalButton(onClick = onOpenNurseWorkspace, modifier = Modifier.weight(1f)) {
                                    Text(s.t("Nurse Portal", "नर्स पोर्टल"))
                                }
                            }
                        }
                    }
                }

                // Recent Audit Logs
                item {
                    SectionHeader(Icons.Default.CheckCircle, s.t("Recent Security Audit Logs", "सुरक्षा ऑडिट लॉग्स"))
                }
                items(auditLogs.take(15), key = { it.id }) { log ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Text("${log.action} (${log.actorRole})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            1 -> {
                var statusFilter by rememberSaveable { mutableStateOf("ALL") }
                val filteredBookings = remember(bookings, searchQuery, statusFilter) {
                    bookings.filter { bk ->
                        val matchQuery = searchQuery.isBlank() ||
                            bk.bookingCode.contains(searchQuery, true) ||
                            bk.patientName.contains(searchQuery, true) ||
                            bk.serviceName.contains(searchQuery, true)
                        val matchStatus = statusFilter == "ALL" || bk.status == statusFilter
                        matchQuery && matchStatus
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text(s.search) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val statuses = listOf("ALL", "PENDING", "APPROVED", "CONFIRMED", "IN_PROGRESS", "COMPLETED")
                            items(statuses) { st ->
                                FilterChip(
                                    selected = statusFilter == st,
                                    onClick = { statusFilter = st },
                                    label = { Text(st) }
                                )
                            }
                        }
                    }
                    items(filteredBookings, key = { it.id }) { bk ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${bk.bookingCode} • ${bk.serviceName}", style = MaterialTheme.typography.titleMedium)
                                        Text("${bk.patientName} (${bk.patientMobile})", style = MaterialTheme.typography.bodySmall)
                                    }
                                    StatusBadge(bk.status)
                                }
                                Text("${bk.startDate} • ${bk.preferredShift} • ${bk.durationDays} days", style = MaterialTheme.typography.bodySmall)
                                Text("Nurse: ${bk.assignedNurseName.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("₹${bk.finalAmount} (${bk.paymentMethod}) ${if (bk.upiReference.isNotBlank()) "• UTR: ${bk.upiReference}" else ""}", style = MaterialTheme.typography.labelMedium)
                                    StatusBadge(bk.paymentStatus)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { manageBooking = bk }, modifier = Modifier.weight(1f)) {
                                        Text(s.t("Review / Assign / Verify Pay", "समीक्षा / नर्स / भुगतान"))
                                    }
                                    if (bk.paymentScreenshotBase64.isNotBlank()) {
                                        OutlinedButton(onClick = {
                                            previewImagePair = "UPI Screenshot (${bk.bookingCode})" to bk.paymentScreenshotBase64
                                        }) {
                                            Icon(Icons.Default.Visibility, contentDescription = "Screenshot", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    SectionHeader(Icons.Default.MedicalServices, s.t("Nurse Applications (${caregivers.size})", "नर्स आवेदन (${caregivers.size})"))
                }
                items(caregivers, key = { it.id }) { n ->
                    Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text("${n.fullName} (${n.nurseCode})", style = MaterialTheme.typography.titleMedium)
                                    Text("${n.profession} • ${n.yearsExperience} yrs • ₹${n.expectedSalary}/mo", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusBadge(n.verificationStatus)
                            }
                            Text("Mobile: ${n.mobile} • Area: ${n.preferredWorkingArea}", style = MaterialTheme.typography.bodySmall)
                            Text("Languages: ${n.languagesKnown.joinToString(", ")}", style = MaterialTheme.typography.labelSmall)
                            Button(onClick = { reviewCaregiver = n }, modifier = Modifier.fillMaxWidth()) {
                                Text(s.t("Approve / Reject Nurse Application", "स्वीकृत / अस्वीकृत करें"))
                            }
                        }
                    }
                }

                item {
                    SectionHeader(Icons.Default.FolderShared, s.t("Document Verification Queue (${documents.size})", "दस्तावेज़ सत्यापन कतार (${documents.size})"))
                }
                items(documents, key = { it.id }) { doc ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text("${doc.ownerRole}: ${doc.category.replace('_', ' ')}", style = MaterialTheme.typography.titleSmall)
                                    Text(doc.fileName, style = MaterialTheme.typography.bodySmall)
                                }
                                StatusBadge(doc.verificationStatus)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (doc.previewBase64.isNotBlank()) {
                                    OutlinedButton(onClick = { previewImagePair = doc.category to doc.previewBase64 }) {
                                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.t("View", "देखें"))
                                    }
                                }
                                FilledTonalButton(onClick = { reviewDoc = doc }, modifier = Modifier.weight(1f)) {
                                    Text(s.t("Verify / Reject", "सत्यापित / अस्वीकृत"))
                                }
                            }
                        }
                    }
                }
            }

            3 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { SectionHeader(Icons.Default.People, s.t("Registered Patients (${patients.size})", "पंजीकृत मरीज (${patients.size})")) }
                items(patients, key = { it.id }) { p ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${p.fullName} (${p.patientCode}) • ${p.age}y ${p.gender}", style = MaterialTheme.typography.titleSmall)
                            Text("${p.mobile} • ${p.city}, ${p.district} (${p.pinCode})", style = MaterialTheme.typography.bodySmall)
                            Text("Service: ${p.serviceRequired} • ID: ${p.govIdType} (${p.govIdMasked})", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                item { SectionHeader(Icons.Default.AccountBalanceWallet, s.t("Medicine Orders (${medicineOrders.size})", "दवा ऑर्डर (${medicineOrders.size})")) }
                items(medicineOrders, key = { it.id }) { ord ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${ord.orderCode} • ${ord.patientName}", style = MaterialTheme.typography.titleSmall)
                                StatusBadge(ord.status)
                            }
                            Text(ord.medicineList, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalButton(onClick = { viewModel.adminUpdateMedicineOrder(ord, "CONFIRMED", 500, ord.paymentStatus) }) { Text("Confirm") }
                                FilledTonalButton(onClick = { viewModel.adminUpdateMedicineOrder(ord, "DISPATCHED", ord.estimatedAmount.toInt().coerceAtLeast(500), ord.paymentStatus) }) { Text("Dispatch") }
                                Button(onClick = { viewModel.adminUpdateMedicineOrder(ord, "DELIVERED", ord.estimatedAmount.toInt().coerceAtLeast(500), "PAID") }) { Text("Deliver & Paid") }
                            }
                        }
                    }
                }

                item { SectionHeader(Icons.Default.CheckCircle, s.t("Support & Complaints (${complaints.size})", "शिकायतें (${complaints.size})")) }
                items(complaints, key = { it.id }) { c ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${c.userRole}: ${c.subject}", style = MaterialTheme.typography.titleSmall)
                                StatusBadge(c.status)
                            }
                            Text(c.description, style = MaterialTheme.typography.bodySmall)
                            if (c.status != "RESOLVED") {
                                Button(onClick = { viewModel.adminResolveComplaint(c, "Resolved by Ranchi Admin Team", "RESOLVED") }) {
                                    Text(s.t("Mark Resolved", "समाधान चिह्नित करें"))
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
                        SectionHeader(
                            Icons.Default.Settings,
                            s.t("Company Profile & UPI Settings", "कंपनी प्रोफ़ाइल एवं UPI सेटिंग्स"),
                            s.t("Configure official Ranchi office details & Phase 1 UPI payment receiver", "आधिकारिक राँची कार्यालय व UPI भुगतान विवरण अपडेट करें")
                        )
                    }
                    item { OutlinedTextField(address, { address = it }, label = { Text("Company Address") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(upiId, { upiId = it }, label = { Text("Official UPI ID") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_upi_input")) }
                    item { OutlinedTextField(upiPayee, { upiPayee = it }, label = { Text("UPI Payee Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    s.t("Authorized Admin Accounts", "अधिकृत एडमिन खाते"),
                                    style = MaterialTheme.typography.titleSmall
                                )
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
                                        upiPayeeName = upiPayee
                                    )
                                )
                            },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_save_settings_button")
                        ) { Text(s.save) }
                    }
                }
            }
        }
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
            title = { Text("Manage ${bk.bookingCode}") },
            text = {
                LazyColumn(modifier = Modifier.height(400.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            OutlinedTextField(svcAmt, { svcAmt = it.filter(Char::isDigit) }, label = { Text("Service ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            OutlinedTextField(addCharges, { addCharges = it.filter(Char::isDigit) }, label = { Text("Extra ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            OutlinedTextField(discount, { discount = it.filter(Char::isDigit) }, label = { Text("Disc ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        DropdownField(
                            label = "Payment Status (Phase 1 Admin Verified)",
                            selected = payStatus,
                            options = listOf("UNPAID", "PENDING_VERIFICATION", "PARTIALLY_PAID", "PAID", "REFUNDED"),
                            onSelect = { payStatus = it }
                        )
                    }
                    item { OutlinedTextField(payNotes, { payNotes = it }, label = { Text("Payment Verification Notes") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(adminNotes, { adminNotes = it }, label = { Text("Admin Remarks") }, modifier = Modifier.fillMaxWidth()) }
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
                    enabled = !isBusy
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
            title = { Text("Verify ${n.fullName} (${n.nurseCode})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownField(
                        label = "Verification Status",
                        selected = status,
                        options = listOf("PENDING", "UNDER_REVIEW", "VERIFIED", "REJECTED"),
                        onSelect = { status = it }
                    )
                    OutlinedTextField(remarks, { remarks = it }, label = { Text("Admin Verification Remarks") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.adminReviewCaregiver(n.userId, status, remarks)
                    reviewCaregiver = null
                }) { Text(s.save) }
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
            title = { Text("Verify ${d.category.replace('_', ' ')}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownField(
                        label = "Document Status",
                        selected = status,
                        options = listOf("PENDING", "UNDER_REVIEW", "VERIFIED", "REJECTED"),
                        onSelect = { status = it }
                    )
                    OutlinedTextField(remarks, { remarks = it }, label = { Text("Remarks / Re-upload Request") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.adminVerifyDocument(d, status, remarks)
                    reviewDoc = null
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { reviewDoc = null }) { Text(s.cancel) } }
        )
    }

    previewImagePair?.let { (title, b64) ->
        Base64ImagePreviewDialog(title = title, subtitle = "Secure Admin Preview", base64 = b64, onDismiss = { previewImagePair = null })
    }
}

@Composable
private fun AdminKpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
