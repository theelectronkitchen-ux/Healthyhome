package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AttendanceRecord
import com.example.data.model.BreakRequestType
import com.example.data.model.CaregiverProfile
import com.example.data.model.DutyShiftType
import com.example.data.model.GeofenceEventType
import com.example.data.model.LocationChangeStatus
import com.example.data.model.PayrollRecord
import com.example.data.model.ServiceBooking
import com.example.data.model.outstandingBalance
import com.example.data.util.DutyAttendancePolicyEngine
import com.example.data.util.SalarySlipPdfGenerator
import com.example.ui.viewmodel.HealthyHomeViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class AdminOpsSubTab(val label: String) {
    MONITOR("Monitor"),
    APPROVALS("Approvals"),
    AUDIT("Duty Audit"),
    PAYROLL("Payroll")
}

/**
 * Phase 3, 9, 10 & 11 — Unified Admin Monitoring, Approvals, Duty Audit & Payroll Hub.
 */
@Composable
fun AdminAttendancePayrollSection(
    viewModel: HealthyHomeViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val caregivers by viewModel.allCaregivers.collectAsStateWithLifecycle()
    val attendance by viewModel.allAttendanceRecords.collectAsStateWithLifecycle()
    val geofenceEvents by viewModel.allGeofenceEvents.collectAsStateWithLifecycle()
    val breakRequests by viewModel.allBreakRequests.collectAsStateWithLifecycle()
    val corrections by viewModel.allAttendanceCorrections.collectAsStateWithLifecycle()
    val locationChanges by viewModel.allLocationChanges.collectAsStateWithLifecycle()
    val payrolls by viewModel.allPayrolls.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val companySettings by viewModel.companySettings.collectAsStateWithLifecycle()
    val isBusy by viewModel.busy.collectAsStateWithLifecycle()

    var subTab by remember { mutableStateOf(AdminOpsSubTab.MONITOR) }
    val nowCal = remember { Calendar.getInstance() }
    var selectedYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var selectedMonthZeroBased by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH)) }
    val periodMonth = remember(selectedYear, selectedMonthZeroBased) {
        String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonthZeroBased + 1)
    }

    // Filters for Duty Audit
    var auditSearch by remember { mutableStateOf("") }
    var auditDutyTypeFilter by remember { mutableStateOf("ALL") }
    var auditStatusFilter by remember { mutableStateOf("ALL") }

    // Dialog states
    var auditEditTarget by remember { mutableStateOf<AttendanceRecord?>(null) }
    var rateConfigTarget by remember { mutableStateOf<CaregiverProfile?>(null) }
    var paymentTarget by remember { mutableStateOf<PayrollRecord?>(null) }
    var postLockAdjustTarget by remember { mutableStateOf<PayrollRecord?>(null) }

    // Live KPI computations
    val verifiedNursesCount = caregivers.count { it.verificationStatus == "VERIFIED" }
    val onDutyRecords = attendance.filter { it.attendanceStatus == "CHECKED_IN" }
    val unauthorizedExitsCount = geofenceEvents.count { it.eventType == GeofenceEventType.UNAUTHORIZED_EXIT }
    val monitoringGapsCount = geofenceEvents.count {
        it.eventType in setOf(GeofenceEventType.GPS_DISABLED, GeofenceEventType.PERMISSION_DENIED, GeofenceEventType.MONITORING_GAP)
    }
    val missingCheckouts = onDutyRecords.count {
        val elapsedHrs = if (it.checkInEpochMs > 0L) (System.currentTimeMillis() - it.checkInEpochMs) / 3_600_000L else 0L
        (it.dutyType == DutyShiftType.HOURS_12 && elapsedHrs >= 14L) || (it.dutyType == DutyShiftType.HOURS_24 && elapsedHrs >= 28L)
    }
    val pendingReviews = attendance.count { it.reviewFlagged || it.attendanceStatus == "PENDING_REVIEW" } +
        breakRequests.count { it.status == "PENDING" } +
        corrections.count { it.status == "PENDING" } +
        locationChanges.count { it.status == LocationChangeStatus.PENDING }

    val monthPayrolls = payrolls.filter { it.periodMonth == periodMonth }
    val totalMonthlyPayroll = monthPayrolls.sumOf { it.netPayable }
    val paidPayrollCount = monthPayrolls.count { it.status == "PAID" }
    val approvedPayrollCount = monthPayrolls.count { it.status == "APPROVED" }
    val pendingPayrollCount = monthPayrolls.count { it.status == "DRAFT" }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Sub-Tab Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AdminOpsSubTab.entries.forEach { tab ->
                FilterChip(
                    selected = subTab == tab,
                    onClick = { subTab = tab },
                    label = {
                        val badge = if (tab == AdminOpsSubTab.APPROVALS && pendingReviews > 0) " ($pendingReviews)" else ""
                        Text("${tab.label}$badge", maxLines = 1)
                    },
                    modifier = Modifier.weight(1f).testTag("admin_ops_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (subTab) {
            AdminOpsSubTab.MONITOR -> {
                Text("Live Operations & Attendance Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiTile("Active Nurses", "$verifiedNursesCount", Color(0xFF0A4A8A), Modifier.weight(1f))
                    AdminKpiTile("On Duty Now", "${onDutyRecords.size}", Color(0xFF16A34A), Modifier.weight(1f))
                    AdminKpiTile("Pending Reviews", "$pendingReviews", Color(0xFFD97706), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiTile("Exit Alerts", "$unauthorizedExitsCount", Color(0xFFDC2626), Modifier.weight(1f))
                    AdminKpiTile("GPS Gaps", "$monitoringGapsCount", Color(0xFFB45309), Modifier.weight(1f))
                    AdminKpiTile("Missing Out", "$missingCheckouts", Color(0xFF9333EA), Modifier.weight(1f))
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Monthly Payroll ($periodMonth): ₹$totalMonthlyPayroll", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Draft: $pendingPayrollCount • Approved/Locked: $approvedPayrollCount • Paid: $paidPayrollCount",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Text("Live Geofence & Monitoring Feed", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (geofenceEvents.isEmpty()) {
                    Text("No geofence events recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    geofenceEvents.take(12).forEach { ev ->
                        val alertColor = when (ev.eventType) {
                            GeofenceEventType.UNAUTHORIZED_EXIT, GeofenceEventType.EMERGENCY_EXIT -> Color(0xFFDC2626)
                            GeofenceEventType.GPS_DISABLED, GeofenceEventType.PERMISSION_DENIED, GeofenceEventType.MONITORING_GAP -> Color(0xFFD97706)
                            else -> Color(0xFF0A4A8A)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = alertColor.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, alertColor.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${ev.eventType} • ${ev.nurseName} (${ev.bookingCode})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = alertColor
                                )
                                Text(ev.note, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            AdminOpsSubTab.APPROVALS -> {
                // 1. Location Change Requests
                Text("Service Location Change Requests", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val pendingLocs = locationChanges.filter { it.status == LocationChangeStatus.PENDING }
                if (pendingLocs.isEmpty()) {
                    Text("No pending location change requests.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    pendingLocs.forEach { req ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${req.bookingCode} • ${req.patientName} (Nurse: ${req.assignedNurseName})", fontWeight = FontWeight.Bold)
                                Text("Previous: ${req.previousAddress}", style = MaterialTheme.typography.bodySmall)
                                Text("Requested: ${req.requestedAddress}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF0A4A8A), fontWeight = FontWeight.SemiBold)
                                Text("Reason: ${req.reason}", style = MaterialTheme.typography.labelSmall)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.adminReviewLocationChange(req, true, "Approved by Admin — 100m geofence updated") },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Check, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Approve & Sync GPS")
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.adminReviewLocationChange(req, false, "Rejected by Admin") },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Close, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reject")
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Break & Emergency Exit Requests
                Text("Break & Emergency Exit Requests", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val pendingBreaks = breakRequests.filter { it.status == "PENDING" }
                if (pendingBreaks.isEmpty()) {
                    Text("No pending break or emergency requests.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    pendingBreaks.forEach { req ->
                        val isEmerg = req.requestType == BreakRequestType.EMERGENCY_EXIT
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isEmerg) Color(0xFFFEF2F2) else MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "${if (isEmerg) "EMERGENCY EXIT" else "BREAK (${req.requestedMinutes}m)"} • ${req.nurseName} (${req.bookingCode})",
                                    fontWeight = FontWeight.Bold,
                                    color = if (isEmerg) Color(0xFFB91C1C) else MaterialTheme.colorScheme.onSurface
                                )
                                Text("Reason: ${req.reason}", style = MaterialTheme.typography.bodySmall)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            viewModel.adminReviewBreakOrEmergency(
                                                request = req,
                                                approve = true,
                                                classification = if (isEmerg) "AUTHORIZED_EMERGENCY" else "PAID_BREAK",
                                                adminRemarks = if (isEmerg) "Verified authorized emergency exit" else "Approved break (paid)"
                                            )
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) { Text(if (isEmerg) "Authorize Emergency" else "Approve Break") }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.adminReviewBreakOrEmergency(
                                                request = req,
                                                approve = false,
                                                classification = "UNEXCUSED_EXIT",
                                                adminRemarks = "Marked unexcused / rejected by Admin"
                                            )
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Reject") }
                                }
                            }
                        }
                    }
                }

                // 3. Attendance Correction Requests
                Text("Attendance Correction Requests", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val pendingCorrs = corrections.filter { it.status == "PENDING" }
                if (pendingCorrs.isEmpty()) {
                    Text("No pending attendance correction requests.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    pendingCorrs.forEach { corr ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${corr.nurseName} • ${corr.bookingCode} (${corr.shiftDate})", fontWeight = FontWeight.Bold)
                                Text("Reason: ${corr.reason}", style = MaterialTheme.typography.bodySmall)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.adminReviewAttendanceCorrection(corr, true, "Approved; review & update duty in Duty Audit if needed") },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Approve") }
                                    OutlinedButton(
                                        onClick = { viewModel.adminReviewAttendanceCorrection(corr, false, "Rejected by Admin") },
                                        enabled = !isBusy,
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Reject") }
                                }
                            }
                        }
                    }
                }
            }

            AdminOpsSubTab.AUDIT -> {
                OutlinedTextField(
                    value = auditSearch,
                    onValueChange = { auditSearch = it },
                    label = { Text("Filter by Nurse, Patient, Booking ID or Date") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_audit_search_input")
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", DutyShiftType.HOURS_12, DutyShiftType.HOURS_24).forEach { dt ->
                        FilterChip(
                            selected = auditDutyTypeFilter == dt,
                            onClick = { auditDutyTypeFilter = dt },
                            label = { Text(if (dt == "ALL") "All Shifts" else if (dt == DutyShiftType.HOURS_12) "12h" else "24h") }
                        )
                    }
                    listOf("ALL", "PENDING_REVIEW", "FULL_DAY", "HALF_DAY", "ABSENT").forEach { st ->
                        if (st == "ALL" || st == "PENDING_REVIEW") {
                            FilterChip(
                                selected = auditStatusFilter == st,
                                onClick = { auditStatusFilter = st },
                                label = { Text(if (st == "ALL") "All" else "Review") }
                            )
                        }
                    }
                }

                val filteredAttendance = remember(attendance, auditSearch, auditDutyTypeFilter, auditStatusFilter) {
                    val q = auditSearch.trim().lowercase(Locale.US)
                    attendance.filter { rec ->
                        val matchQ = q.isBlank() ||
                            rec.nurseName.lowercase(Locale.US).contains(q) ||
                            rec.patientName.lowercase(Locale.US).contains(q) ||
                            rec.bookingCode.lowercase(Locale.US).contains(q) ||
                            rec.shiftDate.contains(q)
                        val matchDt = auditDutyTypeFilter == "ALL" || rec.dutyType == auditDutyTypeFilter
                        val matchSt = auditStatusFilter == "ALL" ||
                            (auditStatusFilter == "PENDING_REVIEW" && (rec.reviewFlagged || rec.attendanceStatus == "PENDING_REVIEW")) ||
                            rec.dayType == auditStatusFilter
                        matchQ && matchDt && matchSt
                    }
                }

                filteredAttendance.take(25).forEach { rec ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${rec.nurseName} • ${rec.bookingCode}", fontWeight = FontWeight.Bold)
                                Text(rec.dayType, fontWeight = FontWeight.Bold, color = Color(0xFF0A4A8A))
                            }
                            Text("Patient: ${rec.patientName} • ${DutyShiftType.label(rec.dutyType)} • ${rec.shiftDate}", style = MaterialTheme.typography.bodySmall)
                            Text("In: ${rec.checkInTime} (${rec.distanceMeters.toInt()}m) | Out: ${rec.checkOutTime.ifBlank { "Active" }} (${rec.checkOutDistanceMeters.toInt()}m)", style = MaterialTheme.typography.labelSmall)
                            Text("Duration: ${rec.elapsedMinutes / 60}h ${rec.elapsedMinutes % 60}m • Grace Used: ${rec.combinedGraceUsedMinutes}m (Late ${rec.lateArrivalMinutes}m + Early ${rec.earlyCheckoutMinutes}m)", style = MaterialTheme.typography.labelSmall)
                            Text("Credits: ${rec.fullDaysCredit}F / ${rec.halfDaysCredit}H • OT: ${rec.overtimeMinutes}m (Approved: ${rec.overtimeApproved}) • Exits: ${rec.unauthorizedExitCount} • Gaps: ${rec.monitoringGapCount}", style = MaterialTheme.typography.labelSmall)
                            if (rec.reviewFlagReason.isNotBlank()) {
                                Text("Review Flag: ${rec.reviewFlagReason}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB91C1C))
                            }
                            OutlinedButton(
                                onClick = { auditEditTarget = rec },
                                modifier = Modifier.testTag("admin_audit_edit_btn_${rec.id}")
                            ) {
                                Icon(Icons.Default.Edit, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Audited Edit / Approve Overtime")
                            }
                        }
                    }
                }

                Text("Append-Only Audit Trail", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                auditLogs.take(10).forEach { log ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text("${log.action} • ${log.summary}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            if (log.previousValue.isNotBlank() || log.newValue.isNotBlank()) {
                                Text("${log.previousValue} → ${log.newValue}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF0369A1))
                            }
                            if (log.reason.isNotBlank()) {
                                Text("Reason: ${log.reason}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            AdminOpsSubTab.PAYROLL -> {
                // Month Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (selectedMonthZeroBased == 0) { selectedMonthZeroBased = 11; selectedYear -= 1 }
                        else selectedMonthZeroBased -= 1
                    }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Prev month") }
                    Text("Payroll Period: $periodMonth", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = {
                        if (selectedMonthZeroBased == 11) { selectedMonthZeroBased = 0; selectedYear += 1 }
                        else selectedMonthZeroBased += 1
                    }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month") }
                }

                Text("Per-Nurse Daily Salary Configuration & Calculation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                caregivers.forEach { nurse ->
                    val rates = DutyAttendancePolicyEngine.resolveNurseRates(nurse)
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${nurse.fullName} (${nurse.profession})", fontWeight = FontWeight.Bold)
                            Text(
                                "12h: ₹${rates.rate12Hour} • 24h: ₹${rates.rate24Hour} • Half: ₹${rates.halfDayRate} • OT: ₹${rates.overtimeHourlyRate}/hr",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { rateConfigTarget = nurse },
                                    modifier = Modifier.weight(1f).testTag("config_nurse_rates_btn_${nurse.id}")
                                ) {
                                    Icon(Icons.Default.Tune, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Set Rates")
                                }
                                Button(
                                    onClick = {
                                        viewModel.adminCalculateDraftPayroll(
                                            nurse = nurse,
                                            periodMonth = periodMonth,
                                            incentives = 0L,
                                            allowances = 0L,
                                            deductions = 0L,
                                            adminNotes = "Calculated for $periodMonth"
                                        )
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).testTag("calc_payroll_btn_${nurse.id}")
                                ) {
                                    Icon(Icons.Default.AttachMoney, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Calculate")
                                }
                            }
                        }
                    }
                }

                Text("Monthly Payroll Records ($periodMonth)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (monthPayrolls.isEmpty()) {
                    Text("Tap 'Calculate' on any nurse above to generate $periodMonth payroll.", style = MaterialTheme.typography.bodySmall)
                } else {
                    monthPayrolls.forEach { pr ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${pr.nurseName} (${pr.nurseProfession.ifBlank { "Staff" }})", fontWeight = FontWeight.Bold)
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = when (pr.status) {
                                            "PAID" -> Color(0xFFDCFCE7)
                                            "APPROVED", "PARTIALLY_PAID" -> Color(0xFFDBEAFE)
                                            else -> Color(0xFFFEF3C7)
                                        }
                                    ) {
                                        Text(
                                            text = if (pr.locked) "${pr.status} 🔒" else pr.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text("12h: ${pr.duty12hFullDays}F/${pr.duty12hHalfDays}H • 24h: ${pr.duty24hFullDays}F/${pr.duty24hHalfDays}H • Absent: ${pr.absentDays} • Hrs: ${String.format(Locale.US, "%.1f", pr.totalDutyHours)}", style = MaterialTheme.typography.labelSmall)
                                Text("Base: ₹${pr.baseDutyEarnings} • OT: ₹${pr.overtimeAmount} • Adj: ₹${pr.adjustmentsAmount} • Ded: ₹${pr.deductions}", style = MaterialTheme.typography.labelSmall)
                                Text("Net Payable: ₹${pr.netPayable}  |  Paid: ₹${pr.paidAmount}  |  Balance: ₹${pr.outstandingBalance}", fontWeight = FontWeight.Bold)

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (!pr.locked) {
                                        Button(
                                            onClick = { viewModel.adminApproveAndLockPayroll(pr, "Approved & locked by Admin") },
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f).testTag("approve_lock_payroll_btn_${pr.id}")
                                        ) {
                                            Icon(Icons.Default.Lock, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Approve & Lock")
                                        }
                                    } else {
                                        Button(
                                            onClick = { paymentTarget = pr },
                                            enabled = !isBusy && pr.outstandingBalance > 0L,
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D)),
                                            modifier = Modifier.weight(1f).testTag("record_salary_payment_btn_${pr.id}")
                                        ) {
                                            Icon(Icons.Default.Payments, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Record Payment")
                                        }
                                        OutlinedButton(
                                            onClick = { postLockAdjustTarget = pr },
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Audit Adjust") }
                                    }
                                }

                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                SalarySlipPdfGenerator.saveToDownloads(context, pr, companySettings)
                                                    .onSuccess { viewModel.showToast("Saved: ${it.displayLocation}") }
                                                    .onFailure { viewModel.showToast("PDF failed: ${it.localizedMessage}") }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Download, null, Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Slip PDF")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                SalarySlipPdfGenerator.shareSalarySlip(context, pr, companySettings)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Share, null, Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Share")
                                    }
                                    OutlinedButton(
                                        onClick = { SalarySlipPdfGenerator.printSalarySlip(context, pr, companySettings) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Print, null, Modifier.size(15.dp))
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
    }

    // Dialog 1: Audited Edit Attendance
    val editRec = auditEditTarget
    if (editRec != null) {
        var dayType by remember(editRec.id) { mutableStateOf(editRec.dayType) }
        var fullCredits by remember(editRec.id) { mutableStateOf(editRec.fullDaysCredit.toString()) }
        var halfCredits by remember(editRec.id) { mutableStateOf(editRec.halfDaysCredit.toString()) }
        var otApproved by remember(editRec.id) { mutableStateOf(editRec.overtimeApproved) }
        var otMins by remember(editRec.id) { mutableStateOf((if (editRec.approvedOvertimeMinutes > 0) editRec.approvedOvertimeMinutes else editRec.overtimeMinutes).toString()) }
        var verified by remember(editRec.id) { mutableStateOf(true) }
        var reason by remember(editRec.id) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { auditEditTarget = null },
            title = { Text("Audited Attendance Edit", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Original evidence (${editRec.originalCheckInTime.ifBlank { editRec.checkInTime }}) is preserved permanently.", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("FULL_DAY", "HALF_DAY", "ABSENT").forEach { opt ->
                            FilterChip(
                                selected = dayType == opt,
                                onClick = {
                                    dayType = opt
                                    when (opt) {
                                        "FULL_DAY" -> { fullCredits = "1"; halfCredits = "0" }
                                        "HALF_DAY" -> { fullCredits = "0"; halfCredits = "1" }
                                        "ABSENT" -> { fullCredits = "0"; halfCredits = "0" }
                                    }
                                },
                                label = { Text(opt.replace('_', ' ')) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fullCredits,
                            onValueChange = { fullCredits = it.filter { c -> c.isDigit() } },
                            label = { Text("Full Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = halfCredits,
                            onValueChange = { halfCredits = it.filter { c -> c.isDigit() } },
                            label = { Text("Half Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = otApproved, onCheckedChange = { otApproved = it })
                        Text("Approve Overtime (${editRec.overtimeMinutes}m raw)")
                    }
                    if (otApproved) {
                        OutlinedTextField(
                            value = otMins,
                            onValueChange = { otMins = it.filter { c -> c.isDigit() } },
                            label = { Text("Approved Overtime (Minutes)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = verified, onCheckedChange = { verified = it })
                        Text("Mark Admin Verified")
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Mandatory Audit Reason *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.adminAuditUpdateAttendance(
                        record = editRec,
                        newDayType = dayType,
                        newFullDaysCredit = fullCredits.toLongOrNull() ?: 0L,
                        newHalfDaysCredit = halfCredits.toLongOrNull() ?: 0L,
                        overtimeApproved = otApproved,
                        approvedOvertimeMinutes = otMins.toLongOrNull() ?: 0L,
                        adminVerified = verified,
                        reason = reason
                    ) { auditEditTarget = null }
                }) { Text("Save Audited Edit") }
            },
            dismissButton = { OutlinedButton(onClick = { auditEditTarget = null }) { Text("Cancel") } }
        )
    }

    // Dialog 2: Configure Nurse Daily Salary Rates (No Hardcoded Defaults)
    val rateNurse = rateConfigTarget
    if (rateNurse != null) {
        var r12 by remember(rateNurse.id) { mutableStateOf(rateNurse.dailyRate12Hour.takeIf { it > 0 }?.toString() ?: "") }
        var r24 by remember(rateNurse.id) { mutableStateOf(rateNurse.dailyRate24Hour.takeIf { it > 0 }?.toString() ?: "") }
        var rHalf by remember(rateNurse.id) { mutableStateOf(rateNurse.halfDayRate.takeIf { it > 0 }?.toString() ?: "") }
        var rOt by remember(rateNurse.id) { mutableStateOf(rateNurse.overtimeHourlyRate.takeIf { it > 0 }?.toString() ?: "") }
        var reason by remember(rateNurse.id) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { rateConfigTarget = null },
            title = { Text("Salary Rates • ${rateNurse.fullName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = r12,
                        onValueChange = { r12 = it.filter { c -> c.isDigit() } },
                        label = { Text("12-Hour Daily Rate (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = r24,
                        onValueChange = { r24 = it.filter { c -> c.isDigit() } },
                        label = { Text("24-Hour Daily Rate (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rHalf,
                        onValueChange = { rHalf = it.filter { c -> c.isDigit() } },
                        label = { Text("Half-Day Rate (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rOt,
                        onValueChange = { rOt = it.filter { c -> c.isDigit() } },
                        label = { Text("Approved Overtime Hourly Rate (₹/hr)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason / Effective Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.adminUpdateNurseSalaryRates(
                        nurse = rateNurse,
                        dailyRate12Hour = r12.toLongOrNull() ?: 0L,
                        dailyRate24Hour = r24.toLongOrNull() ?: 0L,
                        halfDayRate = rHalf.toLongOrNull() ?: 0L,
                        overtimeHourlyRate = rOt.toLongOrNull() ?: 0L,
                        reason = reason
                    ) { rateConfigTarget = null }
                }) { Text("Save Rates") }
            },
            dismissButton = { OutlinedButton(onClick = { rateConfigTarget = null }) { Text("Cancel") } }
        )
    }

    // Dialog 3: Record Manual Salary Payment
    val payPr = paymentTarget
    if (payPr != null) {
        var amount by remember(payPr.id) { mutableStateOf(payPr.outstandingBalance.toString()) }
        var method by remember(payPr.id) { mutableStateOf("UPI") }
        var payDate by remember(payPr.id) { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
        var ref by remember(payPr.id) { mutableStateOf("") }
        var remarks by remember(payPr.id) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { paymentTarget = null },
            title = { Text("Record Manual Salary Payment", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${payPr.nurseName} • ${payPr.periodMonth} • Balance: ₹${payPr.outstandingBalance}")
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { c -> c.isDigit() } },
                        label = { Text("Amount Paid (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("UPI", "BANK_TRANSFER", "CASH").forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.replace('_', ' ')) })
                        }
                    }
                    OutlinedTextField(value = payDate, onValueChange = { payDate = it }, label = { Text("Payment Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("UTR / Bank Ref / Receipt No") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Remarks") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.adminRecordManualSalaryPayment(
                        payroll = payPr,
                        amount = amount.toLongOrNull() ?: 0L,
                        paymentMethod = method,
                        paymentDate = payDate,
                        utrReference = ref,
                        remarks = remarks
                    ) { paymentTarget = null }
                }) { Text("Confirm Payment") }
            },
            dismissButton = { OutlinedButton(onClick = { paymentTarget = null }) { Text("Cancel") } }
        )
    }

    // Dialog 4: Audited Post-Lock Payroll Adjustment
    val adjPr = postLockAdjustTarget
    if (adjPr != null) {
        var deltaText by remember(adjPr.id) { mutableStateOf("") }
        var reason by remember(adjPr.id) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { postLockAdjustTarget = null },
            title = { Text("Audited Post-Lock Adjustment", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Payroll is locked. Enter +/- adjustment amount (e.g. 500 or -200) and a mandatory audit reason.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = deltaText,
                        onValueChange = { deltaText = it.filter { c -> c.isDigit() || c == '-' } },
                        label = { Text("Adjustment Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Mandatory Audit Reason *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val delta = deltaText.toLongOrNull() ?: 0L
                    viewModel.adminPostLockPayrollAdjustment(adjPr, delta, reason) { postLockAdjustTarget = null }
                }) { Text("Apply Audited Adjustment") }
            },
            dismissButton = { OutlinedButton(onClick = { postLockAdjustTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminKpiTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

/**
 * Phase 3 — Admin Duty Assignment Dialog launched from Bookings tab.
 */
@Composable
fun AdminAssignDutyDialog(
    booking: ServiceBooking,
    verifiedCaregivers: List<CaregiverProfile>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onAssign: (
        nurse: CaregiverProfile,
        dutyType: String,
        startDateTime: String,
        endDateTime: String,
        startEpochMs: Long,
        endEpochMs: Long,
        lat: Double?,
        lng: Double?,
        approvedAddr: String,
        dailyRate: Long,
        halfRate: Long,
        otRate: Long,
        notes: String
    ) -> Unit
) {
    var selectedNurseId by remember {
        mutableStateOf(
            booking.assignedNurseUid.takeIf { uid -> verifiedCaregivers.any { it.userId == uid } }
                ?: verifiedCaregivers.firstOrNull()?.userId.orEmpty()
        )
    }
    val selectedNurse = verifiedCaregivers.firstOrNull { it.userId == selectedNurseId }
    var dutyType by remember { mutableStateOf(booking.dutyType.ifBlank { DutyShiftType.HOURS_12 }) }
    val defaultStart = remember { booking.scheduledStartDateTime.ifBlank { "${booking.startDate.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }} 08:00" } }
    val defaultEnd = remember { booking.scheduledEndDateTime.ifBlank { "${booking.startDate.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }} 20:00" } }
    var startDt by remember { mutableStateOf(defaultStart) }
    var endDt by remember { mutableStateOf(defaultEnd) }
    var address by remember { mutableStateOf(booking.serviceAddress) }
    var latText by remember { mutableStateOf(booking.latitude?.toString().orEmpty()) }
    var lngText by remember { mutableStateOf(booking.longitude?.toString().orEmpty()) }

    val resolvedRates = remember(selectedNurse, dutyType) {
        val b = DutyAttendancePolicyEngine.resolveNurseRates(selectedNurse)
        Triple(if (dutyType == DutyShiftType.HOURS_24) b.rate24Hour else b.rate12Hour, b.halfDayRate, b.overtimeHourlyRate)
    }
    var rateText by remember(selectedNurseId, dutyType) { mutableStateOf(resolvedRates.first.takeIf { it > 0 }?.toString().orEmpty()) }
    var notes by remember { mutableStateOf("") }

    fun parseEpoch(str: String): Long = runCatching {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse(str.trim())?.time ?: 0L
    }.getOrDefault(0L)

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Assign Duty • ${booking.bookingCode}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Select Verified Nurse / GDA:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                if (verifiedCaregivers.isEmpty()) {
                    Text("No verified nurses available.", color = MaterialTheme.colorScheme.error)
                } else {
                    verifiedCaregivers.take(8).forEach { n ->
                        FilterChip(
                            selected = selectedNurseId == n.userId,
                            onClick = { selectedNurseId = n.userId },
                            label = { Text("${n.fullName} • ${n.profession}") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Text("Duty Type:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = dutyType == DutyShiftType.HOURS_12,
                        onClick = { dutyType = DutyShiftType.HOURS_12 },
                        label = { Text("12-Hour Duty") }
                    )
                    FilterChip(
                        selected = dutyType == DutyShiftType.HOURS_24,
                        onClick = { dutyType = DutyShiftType.HOURS_24 },
                        label = { Text("24-Hour Continuous") }
                    )
                }

                OutlinedTextField(value = startDt, onValueChange = { startDt = it }, label = { Text("Scheduled Start (YYYY-MM-DD HH:mm)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = endDt, onValueChange = { endDt = it }, label = { Text("Scheduled End (YYYY-MM-DD HH:mm)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Approved Service Address") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = latText, onValueChange = { latText = it }, label = { Text("Patient Lat") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lngText, onValueChange = { lngText = it }, label = { Text("Patient Lng") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter { c -> c.isDigit() } },
                    label = { Text("Applicable Daily Salary Rate (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Admin Duty Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nurse = selectedNurse ?: return@Button
                    val r = rateText.toLongOrNull() ?: resolvedRates.first
                    onAssign(
                        nurse,
                        dutyType,
                        startDt.trim(),
                        endDt.trim(),
                        parseEpoch(startDt),
                        parseEpoch(endDt),
                        latText.toDoubleOrNull(),
                        lngText.toDoubleOrNull(),
                        address.trim(),
                        r,
                        resolvedRates.second,
                        resolvedRates.third,
                        notes.trim()
                    )
                },
                enabled = !isBusy && selectedNurse != null,
                modifier = Modifier.testTag("confirm_admin_duty_assignment_btn")
            ) { Text("Assign Duty") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") } }
    )
}
