package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FreeBreakfast
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.location.ActiveDutyLocationService
import com.example.data.model.AttendanceCorrection
import com.example.data.model.AttendanceRecord
import com.example.data.model.BreakRequestType
import com.example.data.model.CaregiverProfile
import com.example.data.model.CompanySettings
import com.example.data.model.DutyAssignment
import com.example.data.model.DutyBreakRequest
import com.example.data.model.DutyShiftType
import com.example.data.model.GeofenceEvent
import com.example.data.model.PayrollRecord
import com.example.data.model.ServiceBooking
import com.example.data.model.outstandingBalance
import com.example.data.util.DutyAttendancePolicyEngine
import com.example.data.util.SalarySlipPdfGenerator
import com.example.i18n.appStrings
import com.example.ui.viewmodel.HealthyHomeViewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

/**
 * Phase 4 & 5 — 100-Meter GPS Attendance & Active-Duty Monitoring Card for Nurses.
 * - Verifies GPS inside 100m before Check-In
 * - Shows clear background-location disclosure & starts ActiveDutyLocationService on Check-In
 * - Supports Manual Check-Out, Check-Out Exception Request, Approved Break Request & Emergency Exit
 */
@Composable
fun NurseActiveDutyGeofenceCard(
    booking: ServiceBooking,
    assignment: DutyAssignment?,
    activeAttendance: AttendanceRecord?,
    breakRequests: List<DutyBreakRequest>,
    viewModel: HealthyHomeViewModel,
    isBusy: Boolean
) {
    val context = LocalContext.current
    val s = appStrings()
    val monitoring by ActiveDutyLocationService.monitoringState.collectAsStateWithLifecycle()

    var isFetchingGps by remember { mutableStateOf(false) }
    var showBgDisclosure by remember { mutableStateOf(false) }
    var pendingCheckInAction by remember { mutableStateOf(false) }
    var showCheckOutExceptionDialog by remember { mutableStateOf(false) }
    var exceptionReason by remember { mutableStateOf("") }
    var showBreakDialog by remember { mutableStateOf<String?>(null) } // APPROVED_BREAK or EMERGENCY_EXIT
    var breakReason by remember { mutableStateOf("") }
    var breakMinutesText by remember { mutableStateOf("30") }

    val hasApprovedBreakNow = remember(breakRequests, activeAttendance) {
        activeAttendance != null && breakRequests.any {
            it.attendanceId == activeAttendance.id &&
                it.requestType == BreakRequestType.APPROVED_BREAK &&
                it.status == "APPROVED" &&
                System.currentTimeMillis() <= it.endEpochMs
        }
    }

    LaunchedEffect(hasApprovedBreakNow, monitoring.isActive) {
        if (monitoring.isActive) {
            ActiveDutyLocationService.updateBreakState(context, hasApprovedBreakNow)
        }
    }

    // Update geofence center dynamically if Admin approved a location change
    LaunchedEffect(assignment?.patientLatitude, assignment?.patientLongitude, booking.latitude, booking.longitude) {
        val lat = assignment?.patientLatitude ?: booking.latitude
        val lng = assignment?.patientLongitude ?: booking.longitude
        if (monitoring.isActive && monitoring.bookingId == booking.id && lat != null && lng != null) {
            ActiveDutyLocationService.updateGeofenceCenter(context, lat, lng)
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentGps(onFix: (Double, Double, Double) -> Unit) {
        isFetchingGps = true
        val client = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { loc ->
                isFetchingGps = false
                if (loc != null) {
                    onFix(loc.latitude, loc.longitude, loc.accuracy.toDouble())
                } else {
                    viewModel.showToast(
                        s.t(
                            "Unable to get GPS location. Enable High-Accuracy Location or submit a Check-Out Exception if checking out.",
                            "GPS लोकेशन नहीं मिली। हाई-एक्यूरेसी लोकेशन चालू करें या चेक-आउट अपवाद अनुरोध भेजें।"
                        )
                    )
                }
            }
            .addOnFailureListener {
                isFetchingGps = false
                viewModel.showToast(s.t("GPS fix failed. Please retry.", "GPS जाँच विफल रही। पुनः प्रयास करें।"))
            }
    }

    fun executeCheckInWithGps() {
        fetchCurrentGps { lat, lng, acc ->
            viewModel.nursePerformGpsCheckIn(
                booking = booking,
                assignment = assignment,
                nurseLat = lat,
                nurseLng = lng,
                accuracyMeters = acc,
                notes = "100m GPS verified check-in"
            ) { attendanceId ->
                val pLat = assignment?.patientLatitude ?: booking.latitude ?: lat
                val pLng = assignment?.patientLongitude ?: booking.longitude ?: lng
                ActiveDutyLocationService.startMonitoring(
                    context = context,
                    dutyAssignmentId = assignment?.id ?: booking.activeDutyAssignmentId,
                    attendanceId = attendanceId,
                    bookingId = booking.id,
                    bookingCode = booking.bookingCode,
                    nurseUid = viewModel.currentUserId,
                    nurseName = viewModel.caregiverProfile.value?.fullName ?: booking.assignedNurseName,
                    patientUid = booking.userId,
                    patientName = booking.patientName,
                    patientLat = pLat,
                    patientLng = pLng,
                    radiusMeters = assignment?.geofenceRadiusMeters
                        ?: DutyAttendancePolicyEngine.DEFAULT_GEOFENCE_RADIUS_METERS
                )
            }
        }
    }

    val bgLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Proceed with foreground location check-in even if user kept "While using app"
        if (pendingCheckInAction) {
            pendingCheckInAction = false
            executeCheckInWithGps()
        }
    }

    val fgLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!ok) {
            pendingCheckInAction = false
            viewModel.showToast(s.t("Location permission is required for 100m GPS Check-In.", "100m GPS चेक-इन के लिए लोकेशन अनुमति आवश्यक है।"))
        } else if (pendingCheckInAction) {
            val needsBg = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED
            if (needsBg) {
                showBgDisclosure = true
            } else {
                pendingCheckInAction = false
                executeCheckInWithGps()
            }
        }
    }

    fun startCheckInFlow() {
        val hasFg = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        pendingCheckInAction = true
        if (!hasFg) {
            fgLocationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        } else {
            val needsBg = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED
            if (needsBg) {
                showBgDisclosure = true
            } else {
                pendingCheckInAction = false
                executeCheckInWithGps()
            }
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (activeAttendance != null) Color(0xFFECFDF5) else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            1.dp,
            if (activeAttendance != null) Color(0xFF16A34A) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (monitoring.gpsEnabled) Icons.Default.GpsFixed else Icons.Default.GpsOff,
                        contentDescription = null,
                        tint = if (activeAttendance != null) Color(0xFF15803D) else MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "${booking.bookingCode} • ${DutyShiftType.label(assignment?.dutyType ?: booking.dutyType)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${booking.patientName} • ${assignment?.approvedServiceAddress?.ifBlank { booking.serviceAddress } ?: booking.serviceAddress}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (assignment != null && assignment.scheduledStartDateTime.isNotBlank()) {
                Text(
                    text = s.t(
                        "Schedule: ${assignment.scheduledStartDateTime} → ${assignment.scheduledEndDateTime}",
                        "समय: ${assignment.scheduledStartDateTime} → ${assignment.scheduledEndDateTime}"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (activeAttendance == null) {
                Button(
                    onClick = { startCheckInFlow() },
                    enabled = !isBusy && !isFetchingGps,
                    modifier = Modifier.fillMaxWidth().testTag("nurse_100m_checkin_btn")
                ) {
                    if (isFetchingGps) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Default.CheckCircle, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(s.checkGpsAndCheckIn)
                }
            } else {
                // Active Checked-In Duty Controls
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        hasApprovedBreakNow -> Color(0xFFDBEAFE)
                        monitoring.geofenceStatus == DutyAttendancePolicyEngine.GeofenceStatus.OUTSIDE -> Color(0xFFFEE2E2)
                        !monitoring.gpsEnabled -> Color(0xFFFEF3C7)
                        else -> Color(0xFFDCFCE7)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = when {
                                hasApprovedBreakNow -> s.t("ACTIVE DUTY • Approved Break Active", "सक्रिय ड्यूटी • स्वीकृत ब्रेक जारी")
                                monitoring.geofenceStatus == DutyAttendancePolicyEngine.GeofenceStatus.OUTSIDE ->
                                    s.t("ALERT: Outside 100m Service Zone (${monitoring.lastDistanceMeters?.toInt() ?: 0}m)", "चेतावनी: 100m क्षेत्र के बाहर (${monitoring.lastDistanceMeters?.toInt() ?: 0}m)")
                                !monitoring.gpsEnabled ->
                                    s.t("GPS DISABLED • Monitoring Gap Logged", "GPS बंद • मॉनिटरिंग गैप दर्ज")
                                else ->
                                    s.t(
                                        "ON DUTY • Checked in at ${activeAttendance.checkInTime} (${monitoring.lastDistanceMeters?.toInt() ?: activeAttendance.distanceMeters.toInt()}m)",
                                        "ड्यूटी जारी • चेक-इन: ${activeAttendance.checkInTime}"
                                    )
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = monitoring.statusNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF334155)
                        )
                    }
                }

                // Check-Out & Exception Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            fetchCurrentGps { lat, lng, acc ->
                                viewModel.nursePerformGpsCheckOut(
                                    record = activeAttendance,
                                    booking = booking,
                                    assignment = assignment,
                                    nurseLat = lat,
                                    nurseLng = lng,
                                    accuracyMeters = acc,
                                    isExceptionRequest = false,
                                    exceptionReason = "",
                                    notes = "Manual 100m GPS check-out"
                                ) {
                                    ActiveDutyLocationService.stopMonitoring(context)
                                }
                            }
                        },
                        enabled = !isBusy && !isFetchingGps,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A4A8A)),
                        modifier = Modifier.weight(1f).testTag("nurse_100m_checkout_btn")
                    ) {
                        Icon(Icons.Default.Logout, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.t("Check Out", "चेक-आउट"))
                    }
                    OutlinedButton(
                        onClick = { showCheckOutExceptionDialog = true },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).testTag("nurse_checkout_exception_btn")
                    ) {
                        Text(s.t("GPS Exception", "GPS अपवाद"), maxLines = 1)
                    }
                }

                // Break & Emergency Exit Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            breakReason = ""
                            breakMinutesText = "30"
                            showBreakDialog = BreakRequestType.APPROVED_BREAK
                        },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).testTag("nurse_request_break_btn")
                    ) {
                        Icon(Icons.Default.FreeBreakfast, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.t("Request Break", "ब्रेक अनुरोध"))
                    }
                    OutlinedButton(
                        onClick = {
                            breakReason = ""
                            breakMinutesText = "30"
                            showBreakDialog = BreakRequestType.EMERGENCY_EXIT
                        },
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, Color(0xFFDC2626)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                        modifier = Modifier.weight(1f).testTag("nurse_emergency_exit_btn")
                    ) {
                        Icon(Icons.Default.Warning, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.t("Emergency Exit", "आपात निकास"))
                    }
                }
            }
        }
    }

    // Explicit Background Location Disclosure (Play Policy Compliant)
    if (showBgDisclosure) {
        AlertDialog(
            onDismissRequest = {
                showBgDisclosure = false
                pendingCheckInAction = false
            },
            title = { Text(s.t("Active-Duty Location Disclosure", "ड्यूटी लोकेशन अनुमति सूचना"), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    s.t(
                        "Healthy Home Healthcare collects location data ONLY while you are checked in for an active duty—including when the screen is off or the app is in the background—to verify presence inside the patient's approved 100-meter service zone. Tracking stops automatically upon Check-Out.",
                        "Healthy Home Healthcare केवल आपकी सक्रिय ड्यूटी (चेक-इन से चेक-आउट तक) के दौरान लोकेशन का उपयोग करता है—बैकग्राउंड में भी—ताकि मरीज के 100 मीटर सेवा क्षेत्र की पुष्टि हो सके। चेक-आउट करते ही ट्रैकिंग बंद हो जाती है।"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBgDisclosure = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            bgLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        } else {
                            pendingCheckInAction = false
                            executeCheckInWithGps()
                        }
                    }
                ) {
                    Text(s.t("Allow & Check In", "अनुमति दें और चेक-इन करें"))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showBgDisclosure = false
                        pendingCheckInAction = false
                        executeCheckInWithGps()
                    }
                ) {
                    Text(s.t("Continue Foreground Only", "केवल ऐप खुले होने पर जारी रखें"))
                }
            }
        )
    }

    // Check-Out Exception Dialog
    if (showCheckOutExceptionDialog && activeAttendance != null) {
        AlertDialog(
            onDismissRequest = { showCheckOutExceptionDialog = false },
            title = { Text(s.t("Check-Out Exception Request", "चेक-आउट अपवाद अनुरोध"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        s.t(
                            "Use this only when GPS is unavailable at check-out. Your duty will be flagged for Admin review.",
                            "यदि चेक-आउट पर GPS उपलब्ध नहीं है तो इसका उपयोग करें। आपकी ड्यूटी एडमिन समीक्षा के लिए भेजी जाएगी।"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = exceptionReason,
                        onValueChange = { exceptionReason = it },
                        label = { Text(s.t("Reason *", "कारण *")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (exceptionReason.trim().length < 4) {
                            viewModel.showToast(s.t("Please explain why GPS check-out is unavailable.", "कृपया कारण लिखें।"))
                            return@Button
                        }
                        showCheckOutExceptionDialog = false
                        viewModel.nursePerformGpsCheckOut(
                            record = activeAttendance,
                            booking = booking,
                            assignment = assignment,
                            nurseLat = monitoring.lastNurseLatitude,
                            nurseLng = monitoring.lastNurseLongitude,
                            accuracyMeters = monitoring.lastAccuracyMeters,
                            isExceptionRequest = true,
                            exceptionReason = exceptionReason.trim(),
                            notes = "Check-Out Exception requested"
                        ) {
                            ActiveDutyLocationService.stopMonitoring(context)
                        }
                    }
                ) {
                    Text(s.submit)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCheckOutExceptionDialog = false }) { Text(s.cancel) }
            }
        )
    }

    // Break / Emergency Exit Dialog
    val activeBreakType = showBreakDialog
    if (activeBreakType != null && activeAttendance != null) {
        val isEmergency = activeBreakType == BreakRequestType.EMERGENCY_EXIT
        AlertDialog(
            onDismissRequest = { showBreakDialog = null },
            title = {
                Text(
                    if (isEmergency) s.t("Submit Emergency Exit", "आपातकालीन निकास दर्ज करें")
                    else s.t("Request Approved Break", "स्वीकृत ब्रेक का अनुरोध"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isEmergency) {
                            s.t("Admin will be alerted immediately and will classify this emergency exit.", "एडमिन को तुरंत सूचना मिलेगी और वे इसकी समीक्षा करेंगे।")
                        } else {
                            s.t("Once Admin approves, unauthorized exit alerts are suppressed during the break. Approved break time is NOT deducted from salary.", "एडमिन की स्वीकृति के बाद ब्रेक के दौरान अलर्ट नहीं जाएगा और वेतन से कोई कटौती नहीं होगी।")
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (!isEmergency) {
                        OutlinedTextField(
                            value = breakMinutesText,
                            onValueChange = { breakMinutesText = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text(s.t("Duration (Minutes)", "अवधि (मिनट)")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = breakReason,
                        onValueChange = { breakReason = it },
                        label = { Text(s.t("Reason *", "कारण *")) },
                        placeholder = { Text(if (isEmergency) "Medical / Family emergency" else "Medicine pickup / meal break") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (breakReason.trim().length < 3) {
                            viewModel.showToast(s.t("Please provide a clear reason.", "कृपया कारण लिखें।"))
                            return@Button
                        }
                        val mins = breakMinutesText.toLongOrNull()?.coerceIn(5L, 240L) ?: 30L
                        showBreakDialog = null
                        viewModel.nurseSubmitBreakOrEmergency(
                            record = activeAttendance,
                            requestType = activeBreakType,
                            reason = breakReason.trim(),
                            requestedMinutes = mins,
                            lat = monitoring.lastNurseLatitude,
                            lng = monitoring.lastNurseLongitude
                        )
                    }
                ) { Text(s.submit) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showBreakDialog = null }) { Text(s.cancel) }
            }
        )
    }
}

/**
 * Phase 8 — Nurse Attendance Dashboard ("My Attendance"):
 *  - Month switcher (current & previous months)
 *  - Full metrics: Present, Half Day, Absent, 12h/24h counts, Duty Hours, Overtime Hours, Breaks, Exits, Monitoring Gaps
 *  - Color-coded Monthly Calendar (Green=Present, Yellow=Half Day, Red=Absent, Blue=Active Duty, Grey=Pending Review)
 *  - Daily Duty History + Attendance Correction Request (preserves original record)
 */
@Composable
fun NurseMyAttendanceSection(
    attendance: List<AttendanceRecord>,
    geofenceEvents: List<GeofenceEvent>,
    breakRequests: List<DutyBreakRequest>,
    corrections: List<AttendanceCorrection>,
    viewModel: HealthyHomeViewModel
) {
    val s = appStrings()
    val nowCal = remember { Calendar.getInstance() }
    var selectedYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var selectedMonthZeroBased by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH)) }

    val periodMonth = remember(selectedYear, selectedMonthZeroBased) {
        String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonthZeroBased + 1)
    }
    val monthRecords = remember(attendance, periodMonth) {
        attendance.filter { it.shiftDate.startsWith(periodMonth) }
    }
    val monthEvents = remember(geofenceEvents, periodMonth) {
        geofenceEvents.filter {
            val d = it.createdAt?.toDate()
            if (d == null) true else {
                val c = Calendar.getInstance().apply { time = d }
                c.get(Calendar.YEAR) == selectedYear && c.get(Calendar.MONTH) == selectedMonthZeroBased
            }
        }
    }

    var correctionTarget by remember { mutableStateOf<AttendanceRecord?>(null) }
    var correctionReason by remember { mutableStateOf("") }

    val fullCount = monthRecords.count { it.dayType == "FULL_DAY" && it.attendanceStatus != "CHECKED_IN" }
    val halfCount = monthRecords.count { it.dayType == "HALF_DAY" && it.attendanceStatus != "CHECKED_IN" }
    val absentCount = monthRecords.count { it.dayType == "ABSENT" }
    val count12h = monthRecords.count { it.dutyType != DutyShiftType.HOURS_24 }
    val count24h = monthRecords.count { it.dutyType == DutyShiftType.HOURS_24 }
    val totalHours = monthRecords.sumOf { it.elapsedMinutes } / 60.0
    val approvedOtHours = monthRecords.filter { it.overtimeApproved }.sumOf { it.approvedOvertimeMinutes } / 60.0
    val approvedBreakMins = monthRecords.sumOf { it.approvedBreakMinutes }
    val unauthorizedExits = monthRecords.sumOf { it.unauthorizedExitCount }
    val monitoringGaps = monthRecords.sumOf { it.monitoringGapCount }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Month Switcher Header
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (selectedMonthZeroBased == 0) {
                            selectedMonthZeroBased = 11
                            selectedYear -= 1
                        } else selectedMonthZeroBased -= 1
                    },
                    modifier = Modifier.testTag("attendance_prev_month_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = s.t("My Attendance", "मेरी उपस्थिति"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = periodMonth,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = {
                        if (selectedMonthZeroBased == 11) {
                            selectedMonthZeroBased = 0
                            selectedYear += 1
                        } else selectedMonthZeroBased += 1
                    },
                    modifier = Modifier.testTag("attendance_next_month_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                }
            }
        }

        // KPI Summary Grid
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AttendanceMiniKpi("Present", "$fullCount", Color(0xFF16A34A), Modifier.weight(1f))
            AttendanceMiniKpi("Half Day", "$halfCount", Color(0xFFD97706), Modifier.weight(1f))
            AttendanceMiniKpi("Absent", "$absentCount", Color(0xFFDC2626), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AttendanceMiniKpi("12h / 24h", "$count12h / $count24h", Color(0xFF0A4A8A), Modifier.weight(1f))
            AttendanceMiniKpi("Duty Hrs", String.format(Locale.US, "%.1fh", totalHours), Color(0xFF0284C7), Modifier.weight(1f))
            AttendanceMiniKpi("Appr. OT", String.format(Locale.US, "%.1fh", approvedOtHours), Color(0xFF7C3AED), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AttendanceMiniKpi("Breaks", "${approvedBreakMins}m", Color(0xFF0F766E), Modifier.weight(1f))
            AttendanceMiniKpi("Exits", "$unauthorizedExits", if (unauthorizedExits > 0) Color(0xFFDC2626) else Color(0xFF475569), Modifier.weight(1f))
            AttendanceMiniKpi("GPS Gaps", "$monitoringGaps", if (monitoringGaps > 0) Color(0xFFD97706) else Color(0xFF475569), Modifier.weight(1f))
        }

        // Color-Coded Monthly Calendar
        MonthlyAttendanceCalendarCard(
            year = selectedYear,
            monthZeroBased = selectedMonthZeroBased,
            records = monthRecords
        )

        // Daily Duty History
        Text(
            text = s.t("Daily Duty History ($periodMonth)", "दैनिक ड्यूटी इतिहास ($periodMonth)"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        if (monthRecords.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.t("No duty attendance records for $periodMonth yet.", "$periodMonth के लिए अभी कोई उपस्थिति रिकॉर्ड नहीं है।"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            monthRecords.forEach { rec ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${rec.shiftDate} • ${rec.bookingCode}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            val pillColor = when {
                                rec.attendanceStatus == "CHECKED_IN" -> Color(0xFF0284C7)
                                rec.attendanceStatus == "PENDING_REVIEW" || rec.reviewFlagged -> Color(0xFF64748B)
                                rec.dayType == "FULL_DAY" -> Color(0xFF16A34A)
                                rec.dayType == "HALF_DAY" -> Color(0xFFD97706)
                                else -> Color(0xFFDC2626)
                            }
                            Surface(shape = RoundedCornerShape(50), color = pillColor.copy(alpha = 0.14f)) {
                                Text(
                                    text = if (rec.attendanceStatus == "CHECKED_IN") "ACTIVE" else rec.dayType,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = pillColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "${rec.patientName} • ${DutyShiftType.label(rec.dutyType)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "In: ${rec.checkInTime}  |  Out: ${rec.checkOutTime.ifBlank { "On Duty" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Duration: ${rec.elapsedMinutes / 60}h ${rec.elapsedMinutes % 60}m • Credits: ${rec.fullDaysCredit}F/${rec.halfDaysCredit}H • GPS: ${rec.distanceMeters.toInt()}m • Exits: ${rec.unauthorizedExitCount} • Gaps: ${rec.monitoringGapCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (rec.computedEarningsInr > 0L) {
                            Text(
                                text = "Estimated Duty Earnings: ₹${rec.computedEarningsInr}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF15803D)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                correctionTarget = rec
                                correctionReason = ""
                            },
                            modifier = Modifier.testTag("request_attendance_correction_btn_${rec.id}")
                        ) {
                            Icon(Icons.Default.EditNote, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.t("Request Attendance Correction", "उपस्थिति सुधार अनुरोध"))
                        }
                    }
                }
            }
        }

        // Recent Geofence & Break Summary
        if (monthEvents.isNotEmpty() || breakRequests.isNotEmpty() || corrections.isNotEmpty()) {
            Text(
                text = s.t("Recent Geofence, Break & Correction Logs", "हाल के जियोफेंस, ब्रेक और सुधार लॉग"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            monthEvents.take(5).forEach { ev ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "[${ev.eventType}] ${ev.bookingCode} • ${ev.note}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            corrections.take(3).forEach { corr ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Correction (${corr.shiftDate}): ${corr.status} — ${corr.reason}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }

    val target = correctionTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { correctionTarget = null },
            title = { Text(s.t("Request Attendance Correction", "उपस्थिति सुधार अनुरोध"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = s.t(
                            "Submitting a correction request notifies Admin. Your original check-in/out evidence is always preserved.",
                            "सुधार अनुरोध एडमिन को भेजा जाएगा। आपका मूल चेक-इन/आउट रिकॉर्ड सुरक्षित रहेगा।"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text("Date: ${target.shiftDate} • ${target.bookingCode}", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = correctionReason,
                        onValueChange = { correctionReason = it },
                        label = { Text(s.t("Correction Details / Reason *", "सुधार विवरण / कारण *")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (correctionReason.trim().length < 4) {
                            viewModel.showToast(s.t("Please explain what needs to be reviewed.", "कृपया विवरण लिखें।"))
                            return@Button
                        }
                        viewModel.nurseSubmitAttendanceCorrection(
                            bookingId = target.bookingId,
                            bookingCode = target.bookingCode,
                            patientUid = target.patientUid,
                            patientName = target.patientName,
                            shiftDate = target.shiftDate,
                            reason = correctionReason.trim()
                        ) { correctionTarget = null }
                    }
                ) { Text(s.submit) }
            },
            dismissButton = {
                OutlinedButton(onClick = { correctionTarget = null }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun MonthlyAttendanceCalendarCard(
    year: Int,
    monthZeroBased: Int,
    records: List<AttendanceRecord>
) {
    val cal = remember(year, monthZeroBased) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun..6=Sat

    val statusByDay = remember(records) {
        records.groupBy { rec ->
            rec.shiftDate.takeLast(2).toIntOrNull() ?: 0
        }.mapValues { (_, list) ->
            when {
                list.any { it.attendanceStatus == "CHECKED_IN" } -> "ACTIVE"
                list.any { it.attendanceStatus == "PENDING_REVIEW" || it.reviewFlagged } -> "REVIEW"
                list.any { it.dayType == "FULL_DAY" } -> "PRESENT"
                list.any { it.dayType == "HALF_DAY" } -> "HALF"
                list.any { it.dayType == "ABSENT" } -> "ABSENT"
                else -> "NONE"
            }
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth()) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            val totalCells = firstDayOffset + daysInMonth
            val rows = (totalCells + 6) / 7
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until 7) {
                        val dayNum = r * 7 + c - firstDayOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val st = statusByDay[dayNum] ?: "NONE"
                            val bg = when (st) {
                                "PRESENT" -> Color(0xFF16A34A)
                                "HALF" -> Color(0xFFEAB308)
                                "ABSENT" -> Color(0xFFDC2626)
                                "ACTIVE" -> Color(0xFF0284C7)
                                "REVIEW" -> Color(0xFF64748B)
                                else -> Color.Transparent
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(bg.copy(alpha = if (st == "NONE") 0f else 0.9f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$dayNum",
                                    fontSize = 12.sp,
                                    fontWeight = if (st == "NONE") FontWeight.Normal else FontWeight.Bold,
                                    color = if (st == "NONE") MaterialTheme.colorScheme.onSurface else Color.White
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CalendarLegendDot("Present", Color(0xFF16A34A))
                CalendarLegendDot("Half", Color(0xFFEAB308))
                CalendarLegendDot("Absent", Color(0xFFDC2626))
                CalendarLegendDot("Active", Color(0xFF0284C7))
                CalendarLegendDot("Review", Color(0xFF64748B))
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
    }
}

@Composable
private fun AttendanceMiniKpi(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

/**
 * Phase 10 — Nurse Monthly Salary & Salary Slip PDF Section.
 */
@Composable
fun NurseSalarySlipsSection(
    caregiver: CaregiverProfile?,
    payrolls: List<PayrollRecord>,
    companySettings: CompanySettings,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = appStrings()
    val rates = DutyAttendancePolicyEngine.resolveNurseRates(caregiver)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = s.t("Configured Daily Salary Rates", "निर्धारित दैनिक वेतन दरें"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "12h Duty: ₹${rates.rate12Hour}/day • 24h Duty: ₹${rates.rate24Hour}/24h • Half Day: ₹${rates.halfDayRate} • Overtime: ₹${rates.overtimeHourlyRate}/hr",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (payrolls.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.t("No monthly salary slips generated by Admin yet.", "एडमिन द्वारा अभी कोई मासिक वेतन पर्ची नहीं बनाई गई है।"),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            payrolls.forEach { pr ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Salary Slip • ${pr.periodMonth}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "12h: ${pr.duty12hFullDays}F/${pr.duty12hHalfDays}H • 24h: ${pr.duty24hFullDays}F/${pr.duty24hHalfDays}H • ${String.format(Locale.US, "%.1f", pr.totalDutyHours)}h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (pr.status == "PAID") Color(0xFFDCFCE7) else Color(0xFFFEF3C7)
                            ) {
                                Text(
                                    text = pr.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pr.status == "PAID") Color(0xFF15803D) else Color(0xFFB45309),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "Net Payable: ₹${pr.netPayable}  |  Paid: ₹${pr.paidAmount}  |  Balance: ₹${pr.outstandingBalance}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (pr.lastPaymentDate.isNotBlank()) {
                            Text(
                                text = "Last Paid: ${pr.lastPaymentDate} (${pr.lastPaymentMethod}) Ref: ${pr.lastPaymentReference.ifBlank { "-" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF15803D)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        SalarySlipPdfGenerator.saveToDownloads(context, pr, companySettings)
                                            .onSuccess { onMessage("Salary Slip saved: ${it.displayLocation}") }
                                            .onFailure { onMessage("PDF failed: ${it.localizedMessage}") }
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("nurse_download_salary_pdf_${pr.id}")
                            ) {
                                Icon(Icons.Default.Download, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF")
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        SalarySlipPdfGenerator.shareSalarySlip(context, pr, companySettings)
                                            .onFailure { onMessage("Share failed: ${it.localizedMessage}") }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share")
                            }
                            OutlinedButton(
                                onClick = { SalarySlipPdfGenerator.printSalarySlip(context, pr, companySettings) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Print, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Print")
                            }
                        }
                    }
                }
            }
        }
    }
}
