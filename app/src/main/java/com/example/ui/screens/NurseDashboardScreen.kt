package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UserDocument
import com.example.data.util.DeviceMediaHelper
import com.example.i18n.AppLanguage
import com.example.i18n.appStrings
import com.example.ui.components.AppButtonShape
import com.example.ui.components.AppearanceSettingsCard
import com.example.ui.components.Base64ImagePreviewDialog
import com.example.ui.components.BrandBottomWaveOverlay
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.CompanyContactCard
import com.example.ui.components.ConfirmExitBackHandler
import com.example.ui.components.FullProfilePhotoDialog
import com.example.ui.components.GreetingTimeHelper
import com.example.ui.components.LanguageTogglePill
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
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NurseDashboardScreen(
    viewModel: HealthyHomeViewModel,
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    onOpenAdminPortal: (() -> Unit)?,
    onSignOut: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val caregiver by viewModel.caregiverProfile.collectAsStateWithLifecycle()
    val assignedBookings by viewModel.nurseBookings.collectAsStateWithLifecycle()
    val attendance by viewModel.nurseAttendance.collectAsStateWithLifecycle()
    val documents by viewModel.myDocuments.collectAsStateWithLifecycle()
    val notifications by viewModel.myNotifications.collectAsStateWithLifecycle()
    val companySettings by viewModel.companySettings.collectAsStateWithLifecycle()
    val photoUploadState by viewModel.profilePhotoUploadState.collectAsStateWithLifecycle()
    val activeWallpapers by viewModel.activeWallpapers.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showNotifs by remember { mutableStateOf(false) }
    var previewDoc by remember { mutableStateOf<UserDocument?>(null) }
    var reuploadTargetDocId by remember { mutableStateOf<String?>(null) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var showFullProfilePhoto by remember { mutableStateOf(false) }

    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingCropUri = uri
        }
    }

    // Never exit directly on Back press: return to Overview -> Admin Portal (if inspecting) -> Exit confirmation dialog
    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }
    BackHandler(enabled = selectedTab == 0 && onOpenAdminPortal != null) {
        onOpenAdminPortal?.invoke()
    }
    ConfirmExitBackHandler(enabled = selectedTab == 0 && onOpenAdminPortal == null)

    val reuploadPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetId = reuploadTargetDocId
        if (uri != null && targetId != null) {
            scope.launch {
                val res = DeviceMediaHelper.extractDocumentDraft(context, uri, "REUPLOAD")
                res.onSuccess { viewModel.reuploadDocument(targetId, it) }
                    .onFailure { viewModel.showToast(it.localizedMessage ?: "Re-upload failed") }
            }
        }
    }

    val newDocPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = DeviceMediaHelper.extractDocumentDraft(context, uri, "OTHER_CERTIFICATES")
                res.onSuccess { viewModel.uploadAdditionalDocument("NURSE", viewModel.currentUserId, it) }
                    .onFailure { viewModel.showToast(it.localizedMessage ?: "Upload failed") }
            }
        }
    }

    val unreadNotifs = notifications.count { !it.readFlag }
    val verified = caregiver?.verificationStatus == "VERIFIED"
    val nurseProfileCompletion = remember(caregiver, documents) {
        val current = caregiver
        if (current == null) 0.25f
        else {
            var score = 0.45f
            if (current.profilePhotoUrl.isNotBlank()) score += 0.15f
            if (current.councilRegNumber.isNotBlank()) score += 0.10f
            if (documents.isNotEmpty()) score += 0.15f
            if (current.verificationStatus == "VERIFIED") score += 0.15f
            score.coerceAtMost(1f)
        }
    }
    val currentHour = rememberCurrentHour24(isActive = selectedTab == 0)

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
                            Text(s.t("Nurse Portal", "नर्स पोर्टल"), style = MaterialTheme.typography.titleMedium)
                            caregiver?.let {
                                Text("${it.nurseCode} • ${it.profession}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                },
                actions = {
                    if (onOpenAdminPortal != null) {
                        IconButton(onClick = onOpenAdminPortal) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin Dashboard")
                        }
                    }
                    IconButton(onClick = { showNotifs = true }) {
                        BadgedBox(badge = { if (unreadNotifs > 0) Badge { Text("$unreadNotifs") } }) {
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
                            icon = { Icon(Icons.Default.Dashboard, contentDescription = s.navOverview) },
                            label = { Text(s.navOverview) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.AssignmentInd, contentDescription = s.navDuties) },
                            label = { Text(s.navDuties) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.FolderShared, contentDescription = s.navDocuments) },
                            label = { Text(s.navDocuments) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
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
        val profile = caregiver
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { tabTransitionSpec(initialState, targetState) },
            label = "nurse_tab_transition"
        ) { tab ->
            when (tab) {
                0 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (photoUploadState.inProgress) {
                    item {
                        ProfilePhotoUploadBanner(uploadState = photoUploadState)
                    }
                }
                item {
                    val nurseGreeting = GreetingTimeHelper.formatGreeting(
                        hour24 = currentHour,
                        displayName = profile?.fullName.orEmpty(),
                        fallbackName = s.t("Caregiver", "केयरगिवर"),
                        isHindi = s.isHi
                    )
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(176.dp)) {
                            SlidingWallpaperBackground(
                                wallpapers = activeWallpapers,
                                isVisible = selectedTab == 0,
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
                                        photoUrl = profile?.profilePhotoUrl.orEmpty(),
                                        name = profile?.fullName ?: "Caregiver",
                                        isNurse = true,
                                        size = 54.dp,
                                        onClick = { showFullProfilePhoto = true },
                                        modifier = Modifier.testTag("nurse_overview_avatar")
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = nurseGreeting,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("nurse_greeting_text")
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
                                            text = "${s.t("Profile Completion", "प्रोफ़ाइल पूर्णता")}: ${(nurseProfileCompletion * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { nurseProfileCompletion },
                                            color = HealthyHomeThemeTokens.colors.heroProgressAccent,
                                            trackColor = Color.White.copy(alpha = 0.25f),
                                            modifier = Modifier.fillMaxWidth(0.75f).height(6.dp).clip(RoundedCornerShape(50))
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { selectedTab = 1 },
                                        shape = AppButtonShape,
                                        modifier = Modifier.testTag("nurse_home_duties_button")
                                    ) {
                                        Text(s.navDuties)
                                    }
                                }
                            }
                        }
                    }
                }

                // Nurse Verification & Registration Status Card (preserved Nurse-specific info)
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${profile?.nurseCode ?: ""} • ${profile?.profession ?: ""}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusBadge(profile?.verificationStatus ?: "PENDING")
                            }
                            if (!verified) {
                                Text(s.nursePendingBanner, style = MaterialTheme.typography.bodySmall)
                            }
                            if (!profile?.adminRemarks.isNullOrBlank()) {
                                Text(
                                    text = "${s.t("Admin Remarks", "एडमिन टिप्पणी")}: ${profile.adminRemarks}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                // Duty Availability Toggle (Enabled ONLY after Admin Verification)
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.t("Duty Availability", "ड्यूटी उपलब्धता"), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (verified) {
                                        if (profile?.availableForDuty == true) s.t("Available for patient allocations", "मरीज आवंटन के लिए उपलब्ध")
                                        else s.t("Currently marked unavailable", "वर्तमान में अनुपलब्ध")
                                    } else {
                                        s.t("Locked until Admin approves your verification", "एडमिन सत्यापन स्वीकृति तक लॉक है")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = profile?.availableForDuty == true,
                                onCheckedChange = { viewModel.toggleAvailability(it) },
                                enabled = verified,
                                modifier = Modifier.testTag("nurse_availability_switch")
                            )
                        }
                    }
                }

                // Clickable KPIs
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Card(
                            onClick = { selectedTab = 1 },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text("${assignedBookings.size}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                Text(s.t("Assigned Duties", "नियुक्त ड्यूटी"), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Card(
                            onClick = { selectedTab = 2 },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text("${documents.count { it.verificationStatus == "VERIFIED" }}/${documents.size}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                Text(s.t("Docs Verified", "सत्यापित दस्तावेज़"), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Card(
                            onClick = { selectedTab = 1 },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text("${attendance.size}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                Text(s.t("Shifts Logged", "दर्ज शिफ्ट"), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                item {
                    CompanyContactCard(settings = companySettings)
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SectionHeader(
                        Icons.Default.AssignmentInd,
                        s.t("Assigned Patient Duties", "नियुक्त मरीज ड्यूटी"),
                        s.t("Only Admin can confirm bookings. Log daily check-in/out attendance below.", "केवल एडमिन बुकिंग पुष्ट कर सकता है। नीचे दैनिक उपस्थिति दर्ज करें।")
                    )
                }

                if (assignedBookings.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = s.t("No assigned duties yet. Verified nurses are allocated by Admin.", "अभी कोई ड्यूटी नियुक्त नहीं है। सत्यापित नर्सों को एडमिन द्वारा ड्यूटी दी जाती है।"),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                }

                items(assignedBookings, key = { it.id }) { bk ->
                    val activeShift = attendance.firstOrNull { it.bookingId == bk.id && it.attendanceStatus == "CHECKED_IN" }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${bk.serviceName} • ${bk.bookingCode}", style = MaterialTheme.typography.titleMedium)
                                    Text("${s.t("Patient", "मरीज")}: ${bk.patientName} (${bk.patientMobile})", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusBadge(bk.status)
                            }
                            Text("${s.t("Schedule", "समय")}: ${bk.startDate} • ${bk.preferredShift} (${bk.durationDays} days)", style = MaterialTheme.typography.bodySmall)
                            Text("${s.t("Address", "पता")}: ${bk.serviceAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (bk.medicalRequirements.isNotBlank()) {
                                Text("${s.t("Care Notes", "देखभाल निर्देश")}: ${bk.medicalRequirements}", style = MaterialTheme.typography.bodySmall)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (bk.status == "CONFIRMED") {
                                    Button(onClick = { viewModel.startDuty(bk) }, shape = AppButtonShape, modifier = Modifier.weight(1f).height(46.dp)) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.t("Start Duty", "ड्यूटी शुरू करें"))
                                    }
                                }
                                if (bk.status in setOf("CONFIRMED", "IN_PROGRESS")) {
                                    if (activeShift == null) {
                                        FilledTonalButton(
                                            onClick = { viewModel.checkIn(bk, "Shift started on time") },
                                            shape = AppButtonShape,
                                            modifier = Modifier.weight(1f).height(46.dp)
                                        ) {
                                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.t("Check In", "चेक-इन"))
                                        }
                                    } else {
                                        Button(
                                            onClick = { viewModel.checkOut(activeShift.id, "Shift completed") },
                                            shape = AppButtonShape,
                                            modifier = Modifier.weight(1f).height(46.dp)
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.t("Check Out", "चेक-आउट"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (attendance.isNotEmpty()) {
                    item { SectionHeader(Icons.Default.Schedule, s.t("Attendance Log", "उपस्थिति लॉग")) }
                    items(attendance, key = { it.id }) { a ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${a.shiftDate} • ${a.patientName}", style = MaterialTheme.typography.titleSmall)
                                    Text("In: ${a.checkInTime}  ${if (a.checkOutTime.isNotBlank()) "• Out: ${a.checkOutTime}" else ""}", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusBadge(a.attendanceStatus)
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.t("Document Verification Tracker", "दस्तावेज़ सत्यापन स्थिति"), style = MaterialTheme.typography.titleMedium)
                        FilledTonalButton(onClick = { newDocPicker.launch(arrayOf("application/pdf", "image/*")) }) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.t("Add Doc", "जोड़ें"))
                        }
                    }
                }
                items(documents, key = { it.id }) { doc ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.category.replace('_', ' '), style = MaterialTheme.typography.titleSmall)
                                    Text("${doc.fileName} (${doc.fileSizeBytes / 1024} KB)", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                StatusBadge(doc.verificationStatus)
                            }
                            if (doc.rejectionRemarks.isNotBlank()) {
                                Text(
                                    text = "${s.t("Rejection Remarks", "अस्वीकृति कारण")}: ${doc.rejectionRemarks}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (doc.previewBase64.isNotBlank()) {
                                    OutlinedButton(onClick = { previewDoc = doc }) {
                                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.t("Preview", "देखें"))
                                    }
                                }
                                if (doc.verificationStatus == "REJECTED" || doc.verificationStatus == "PENDING") {
                                    FilledTonalButton(onClick = {
                                        reuploadTargetDocId = doc.id
                                        reuploadPicker.launch(arrayOf("application/pdf", "image/*"))
                                    }) {
                                        Text(s.t("Re-upload", "पुनः अपलोड"))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (photoUploadState.inProgress) {
                    item {
                        ProfilePhotoUploadBanner(uploadState = photoUploadState)
                    }
                }
                profile?.let { n ->
                    item {
                        Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProfileAvatar(
                                        photoUrl = n.profilePhotoUrl,
                                        name = n.fullName,
                                        isNurse = true,
                                        size = 68.dp,
                                        onClick = { showFullProfilePhoto = true },
                                        modifier = Modifier.testTag("nurse_profile_avatar")
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(n.fullName, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${n.nurseCode} • ${n.profession}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        FilledTonalButton(
                                            onClick = {
                                                profilePhotoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            enabled = !photoUploadState.inProgress,
                                            shape = AppButtonShape,
                                            modifier = Modifier.testTag("nurse_update_photo_btn")
                                        ) {
                                            Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (n.profilePhotoUrl.isBlank()) s.t("Add Profile Photo", "प्रोफ़ाइल फोटो लगाएँ")
                                                else s.t("Change Photo", "फोटो बदलें")
                                            )
                                        }
                                    }
                                }
                                Text("${s.t("Qualification", "योग्यता")}: ${n.profession} • ${n.yearsExperience} yrs exp", style = MaterialTheme.typography.bodyMedium)
                                if (n.councilRegNumber.isNotBlank()) {
                                    Text("${s.t("Council Reg #", "काउंसिल पंजीकरण")}: ${n.councilRegNumber}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("${s.t("Expected Salary", "अपेक्षित वेतन")}: ₹${n.expectedSalary}/month", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("${s.t("Preferred Area", "कार्य क्षेत्र")}: ${n.preferredWorkingArea} • ${n.preferredShift}", style = MaterialTheme.typography.bodySmall)
                                Text("${s.t("Languages", "भाषाएँ")}: ${n.languagesKnown.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                                Text("${s.t("Home Address", "घर का पता")}: ${n.completeAddress}, ${n.city}, ${n.district}, ${n.state} - ${n.pinCode}", style = MaterialTheme.typography.bodySmall)
                                Text("${n.govIdType}: ${n.govIdMasked}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                item {
                    AppearanceSettingsCard()
                }
                item {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = AppButtonShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("nurse_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.signOut)
                    }
                }
            }
        }
        }
    }

    if (showNotifs) {
        AlertDialog(
            onDismissRequest = { showNotifs = false },
            title = { Text(s.t("Notifications", "सूचनाएँ")) },
            text = {
                if (notifications.isEmpty()) Text(s.t("No notifications yet.", "अभी कोई सूचना नहीं है।"))
                else LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(notifications, key = { it.id }) { n ->
                        Card(onClick = { if (!n.readFlag) viewModel.markNotificationRead(n.id) }) {
                            Column(Modifier.padding(10.dp)) {
                                Text(if (s.isHi) n.titleHi else n.titleEn, style = MaterialTheme.typography.titleSmall)
                                Text(if (s.isHi) n.bodyHi else n.bodyEn, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showNotifs = false }) { Text(s.close) } }
        )
    }

    previewDoc?.let { d ->
        Base64ImagePreviewDialog(
            title = d.category.replace('_', ' '),
            subtitle = d.fileName,
            base64 = d.previewBase64,
            onDismiss = { previewDoc = null }
        )
    }

    pendingCropUri?.let { uri ->
        val currentNurse = caregiver
        if (currentNurse != null) {
            ProfilePhotoCropPreviewDialog(
                sourceUri = uri,
                onDismiss = { pendingCropUri = null },
                onConfirmDraft = { readyDraft ->
                    pendingCropUri = null
                    viewModel.updateNurseProfilePhoto(currentNurse, readyDraft)
                },
                onError = { msg ->
                    pendingCropUri = null
                    viewModel.showToast(msg)
                }
            )
        }
    }

    if (showFullProfilePhoto && caregiver != null) {
        val n = caregiver!!
        FullProfilePhotoDialog(
            title = n.fullName,
            subtitle = "${n.nurseCode} • ${n.profession}",
            photoUrl = n.profilePhotoUrl,
            isNurse = true,
            onDismiss = { showFullProfilePhoto = false }
        )
    }
}
