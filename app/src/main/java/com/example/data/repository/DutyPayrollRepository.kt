package com.example.data.repository

import com.example.data.model.AttendanceCorrection
import com.example.data.model.AttendanceRecord
import com.example.data.model.BookingLocationChangeRequest
import com.example.data.model.BreakRequestType
import com.example.data.model.CaregiverProfile
import com.example.data.model.DutyAssignment
import com.example.data.model.DutyAssignmentStatus
import com.example.data.model.DutyBreakRequest
import com.example.data.model.DutyShiftType
import com.example.data.model.GeofenceEvent
import com.example.data.model.GeofenceEventType
import com.example.data.model.LocationChangeStatus
import com.example.data.model.PayrollRecord
import com.example.data.model.SalaryPayment
import com.example.data.model.ServiceBooking
import com.example.data.model.StructuredServiceLocation
import com.example.data.util.DutyAttendancePolicyEngine
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Modular repository for Phases 3-13:
 *  - Admin Duty Assignments (12h/24h, Patient GPS center, historical rates, duplicate prevention)
 *  - 100m GPS Check-In / Check-Out + Check-Out Exception Requests
 *  - Geofence Events, Approved Breaks & Emergency Exit Requests
 *  - Attendance Correction Requests & Audited Admin Overrides (never overwrites original evidence)
 *  - Patient Booking Location Change (direct if unassigned, Admin-approved if nurse assigned)
 *  - Per-Nurse Daily Salary Config & Automated Monthly Payroll (Calculate -> Approve/Lock -> Manual Payment)
 */
class DutyPayrollRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    private fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private fun nowTimeLabel(): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

    // --- STREAMS ---

    fun observeNurseDutyAssignments(nurseUid: String): Flow<List<DutyAssignment>> =
        db.collection("duty_assignments")
            .whereEqualTo("nurseUid", nurseUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(DutyAssignment::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    fun observeAllDutyAssignments(): Flow<List<DutyAssignment>> =
        db.collection("duty_assignments")
            .snapshots()
            .map { snap ->
                snap.toObjects(DutyAssignment::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    fun observeAllAttendance(): Flow<List<AttendanceRecord>> =
        db.collection("attendance")
            .snapshots()
            .map { snap ->
                snap.toObjects(AttendanceRecord::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    fun observeNurseGeofenceEvents(nurseUid: String): Flow<List<GeofenceEvent>> =
        db.collection("geofence_events")
            .whereEqualTo("nurseUid", nurseUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(GeofenceEvent::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    fun observeAllGeofenceEvents(): Flow<List<GeofenceEvent>> =
        db.collection("geofence_events")
            .snapshots()
            .map { snap ->
                snap.toObjects(GeofenceEvent::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    fun observeNurseBreakRequests(nurseUid: String): Flow<List<DutyBreakRequest>> =
        db.collection("duty_break_requests")
            .whereEqualTo("nurseUid", nurseUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(DutyBreakRequest::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    fun observeAllBreakRequests(): Flow<List<DutyBreakRequest>> =
        db.collection("duty_break_requests")
            .snapshots()
            .map { snap ->
                snap.toObjects(DutyBreakRequest::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    fun observeNurseCorrections(nurseUid: String): Flow<List<AttendanceCorrection>> =
        db.collection("attendance_corrections")
            .whereEqualTo("nurseUid", nurseUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AttendanceCorrection::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    fun observeAllCorrections(): Flow<List<AttendanceCorrection>> =
        db.collection("attendance_corrections")
            .snapshots()
            .map { snap ->
                snap.toObjects(AttendanceCorrection::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    fun observePatientLocationChanges(patientUid: String): Flow<List<BookingLocationChangeRequest>> =
        db.collection("booking_location_changes")
            .whereEqualTo("patientUid", patientUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(BookingLocationChangeRequest::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    fun observeAllLocationChanges(): Flow<List<BookingLocationChangeRequest>> =
        db.collection("booking_location_changes")
            .snapshots()
            .map { snap ->
                snap.toObjects(BookingLocationChangeRequest::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    fun observeNursePayrolls(nurseUid: String): Flow<List<PayrollRecord>> =
        db.collection("payroll_records")
            .whereEqualTo("nurseUid", nurseUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(PayrollRecord::class.java, estimate)
                    .sortedByDescending { it.periodMonth }
            }
            .catch { emit(emptyList()) }

    fun observeAllPayrolls(): Flow<List<PayrollRecord>> =
        db.collection("payroll_records")
            .snapshots()
            .map { snap ->
                snap.toObjects(PayrollRecord::class.java, estimate)
                    .sortedByDescending { it.periodMonth }
            }
            .catch { emit(emptyList()) }

    fun observeNurseSalaryPayments(nurseUid: String): Flow<List<SalaryPayment>> =
        db.collection("salary_payments")
            .whereEqualTo("nurseUid", nurseUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(SalaryPayment::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    fun observeAllSalaryPayments(): Flow<List<SalaryPayment>> =
        db.collection("salary_payments")
            .snapshots()
            .map { snap ->
                snap.toObjects(SalaryPayment::class.java, estimate)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { emit(emptyList()) }

    // --- PHASE 3: ADMIN DUTY ASSIGNMENT ---

    suspend fun adminCreateDutyAssignment(
        booking: ServiceBooking,
        nurse: CaregiverProfile,
        dutyType: String,
        scheduledStartDateTime: String,
        scheduledEndDateTime: String,
        scheduledStartEpochMs: Long,
        scheduledEndEpochMs: Long,
        patientLat: Double?,
        patientLng: Double?,
        approvedAddress: String,
        applicableDailyRateInr: Long,
        applicableHalfDayRateInr: Long,
        applicableOvertimeHourlyRateInr: Long,
        adminNotes: String
    ): Result<String> = try {
        val adminUid = requireUid()
        val safeDutyType = if (dutyType == DutyShiftType.HOURS_24) DutyShiftType.HOURS_24 else DutyShiftType.HOURS_12

        // Prevent duplicate active assignment for same booking + nurse + start time
        val existing = db.collection("duty_assignments")
            .whereEqualTo("bookingId", booking.id)
            .get()
            .await()
            .toObjects(DutyAssignment::class.java, estimate)

        val duplicate = existing.firstOrNull {
            it.nurseUid == nurse.userId &&
                it.scheduledStartDateTime == scheduledStartDateTime &&
                it.assignmentStatus in setOf(DutyAssignmentStatus.ASSIGNED, DutyAssignmentStatus.ACTIVE)
        }
        if (duplicate != null) {
            Result.failure(IllegalStateException("An active duty assignment already exists for ${nurse.fullName} on $scheduledStartDateTime."))
        } else {
            val docRef = db.collection("duty_assignments").document()
            val payload = hashMapOf<String, Any?>(
                "bookingId" to booking.id,
                "bookingCode" to booking.bookingCode,
                "nurseUid" to nurse.userId,
                "nurseName" to nurse.fullName,
                "nurseCode" to nurse.nurseCode,
                "nurseProfession" to nurse.profession,
                "patientUid" to booking.userId,
                "patientName" to booking.patientName,
                "serviceName" to booking.serviceName,
                "approvedServiceAddress" to approvedAddress.ifBlank { booking.serviceAddress },
                "patientLatitude" to (patientLat ?: booking.latitude),
                "patientLongitude" to (patientLng ?: booking.longitude),
                "geofenceRadiusMeters" to DutyAttendancePolicyEngine.DEFAULT_GEOFENCE_RADIUS_METERS,
                "scheduledStartDateTime" to scheduledStartDateTime,
                "scheduledEndDateTime" to scheduledEndDateTime,
                "scheduledStartEpochMs" to scheduledStartEpochMs,
                "scheduledEndEpochMs" to scheduledEndEpochMs,
                "dutyType" to safeDutyType,
                "applicableDailyRateInr" to applicableDailyRateInr.coerceAtLeast(0L),
                "applicableHalfDayRateInr" to applicableHalfDayRateInr.coerceAtLeast(0L),
                "applicableOvertimeHourlyRateInr" to applicableOvertimeHourlyRateInr.coerceAtLeast(0L),
                "assignmentStatus" to DutyAssignmentStatus.ASSIGNED,
                "assignedByAdminUid" to adminUid,
                "adminNotes" to adminNotes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            // Link duty assignment metadata onto booking document
            val bookingUpdates = hashMapOf<String, Any?>(
                "activeDutyAssignmentId" to docRef.id,
                "dutyType" to safeDutyType,
                "scheduledStartDateTime" to scheduledStartDateTime,
                "scheduledEndDateTime" to scheduledEndDateTime,
                "assignedNurseUid" to nurse.userId,
                "assignedNurseName" to nurse.fullName,
                "assignedNurseCode" to nurse.nurseCode,
                "assignedNurseMobile" to nurse.mobile,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (patientLat != null && patientLng != null) {
                bookingUpdates["latitude"] = patientLat
                bookingUpdates["longitude"] = patientLng
                bookingUpdates["locationVerified"] = true
            }
            if (approvedAddress.isNotBlank()) {
                bookingUpdates["serviceAddress"] = approvedAddress.trim().take(500)
            }
            db.collection("bookings").document(booking.id).update(bookingUpdates).await()

            notifyUser(
                targetUserId = nurse.userId,
                titleEn = "New Duty Assigned (${booking.bookingCode})",
                titleHi = "नई ड्यूटी मिली (${booking.bookingCode})",
                bodyEn = "${DutyShiftType.label(safeDutyType)} for ${booking.patientName}: $scheduledStartDateTime to $scheduledEndDateTime. Check in within 100m of approved location.",
                bodyHi = "${booking.patientName} के लिए ${DutyShiftType.label(safeDutyType)} ($scheduledStartDateTime से $scheduledEndDateTime)। 100m लोकेशन पर पहुँचकर चेक-इन करें।",
                category = "DUTY",
                relatedBookingId = booking.id,
                relatedDutyId = docRef.id
            )
            notifyUser(
                targetUserId = booking.userId,
                titleEn = "Nurse Assigned (${booking.bookingCode})",
                titleHi = "नर्स नियुक्त हुई (${booking.bookingCode})",
                bodyEn = "${nurse.fullName} (${nurse.profession}) has been assigned for your ${DutyShiftType.label(safeDutyType)} starting $scheduledStartDateTime.",
                bodyHi = "${nurse.fullName} (${nurse.profession}) को आपकी सेवा ($scheduledStartDateTime) के लिए नियुक्त किया गया है।",
                category = "BOOKING",
                relatedBookingId = booking.id,
                relatedDutyId = docRef.id
            )
            writeAudit(
                actorUid = adminUid,
                actorRole = "ADMIN",
                action = "DUTY_ASSIGNED",
                targetCollection = "duty_assignments",
                targetId = docRef.id,
                previousValue = booking.assignedNurseName.ifBlank { "UNASSIGNED" },
                newValue = "${nurse.fullName} (${safeDutyType}, ₹$applicableDailyRateInr/day)",
                reason = adminNotes.ifBlank { "Admin assigned duty" },
                summary = "Assigned ${nurse.fullName} to ${booking.bookingCode} ($safeDutyType)"
            )
            Result.success(docRef.id)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- PHASE 4 & 5: MANUAL 100M GPS CHECK-IN & CHECK-OUT ---

    suspend fun nurseGpsCheckIn(
        booking: ServiceBooking,
        assignment: DutyAssignment?,
        nurse: CaregiverProfile?,
        nurseLat: Double,
        nurseLng: Double,
        accuracyMeters: Double,
        notes: String
    ): Result<String> = try {
        val nurseUid = requireUid()
        val patientLat = assignment?.patientLatitude ?: booking.latitude
        val patientLng = assignment?.patientLongitude ?: booking.longitude
        val radius = assignment?.geofenceRadiusMeters ?: DutyAttendancePolicyEngine.DEFAULT_GEOFENCE_RADIUS_METERS

        val geofence = DutyAttendancePolicyEngine.evaluateGeofence(
            nurseLatitude = nurseLat,
            nurseLongitude = nurseLng,
            patientLatitude = patientLat,
            patientLongitude = patientLng,
            radiusMeters = radius
        )
        if (!geofence.isInside) {
            Result.failure(
                IllegalStateException(
                    "Check-in blocked: ${geofence.detail} You must be within ${radius.toInt()}m of the Patient's approved service location."
                )
            )
        } else {
            // Prevent duplicate active check-in for the same nurse & booking/duty
            val existingOpen = db.collection("attendance")
                .whereEqualTo("nurseUid", nurseUid)
                .get()
                .await()
                .toObjects(AttendanceRecord::class.java, estimate)
                .firstOrNull {
                    it.attendanceStatus == "CHECKED_IN" &&
                        (it.bookingId == booking.id || (assignment != null && it.dutyAssignmentId == assignment.id))
                }
            if (existingOpen != null) {
                Result.failure(IllegalStateException("You already have an active Check-In for ${booking.bookingCode}. Please Check Out first."))
            } else {
                val nowMs = System.currentTimeMillis()
                val checkInStr = nowTimeLabel()
                val shiftDate = todayIso()
                val dutyType = assignment?.dutyType ?: booking.dutyType.ifBlank { DutyShiftType.HOURS_12 }
                val rates = DutyAttendancePolicyEngine.resolveNurseRates(nurse)
                val r12 = if (dutyType == DutyShiftType.HOURS_12 && (assignment?.applicableDailyRateInr ?: 0L) > 0L) {
                    assignment!!.applicableDailyRateInr
                } else rates.rate12Hour
                val r24 = if (dutyType == DutyShiftType.HOURS_24 && (assignment?.applicableDailyRateInr ?: 0L) > 0L) {
                    assignment!!.applicableDailyRateInr
                } else rates.rate24Hour
                val rHalf = (assignment?.applicableHalfDayRateInr ?: 0L).takeIf { it > 0L } ?: rates.halfDayRate
                val rOt = (assignment?.applicableOvertimeHourlyRateInr ?: 0L).takeIf { it > 0L } ?: rates.overtimeHourlyRate

                val docRef = db.collection("attendance").document()
                val payload = hashMapOf<String, Any?>(
                    "dutyAssignmentId" to (assignment?.id ?: booking.activeDutyAssignmentId),
                    "nurseUid" to nurseUid,
                    "nurseName" to (nurse?.fullName ?: booking.assignedNurseName).ifBlank { "Nurse" },
                    "bookingId" to booking.id,
                    "bookingCode" to booking.bookingCode,
                    "patientUid" to booking.userId,
                    "patientName" to booking.patientName,
                    "dutyType" to dutyType,
                    "shiftDate" to shiftDate,
                    "scheduledStartEpochMs" to (assignment?.scheduledStartEpochMs ?: 0L),
                    "scheduledEndEpochMs" to (assignment?.scheduledEndEpochMs ?: 0L),
                    "checkInTime" to checkInStr,
                    "checkOutTime" to "",
                    "checkInEpochMs" to nowMs,
                    "checkOutEpochMs" to 0L,
                    "attendanceStatus" to "CHECKED_IN",
                    "checkInLatitude" to nurseLat,
                    "checkInLongitude" to nurseLng,
                    "accuracyMeters" to accuracyMeters,
                    "distanceMeters" to (geofence.distanceMeters ?: 0.0),
                    "geofenceRadiusMeters" to radius,
                    "checkInMode" to "MANUAL_GPS_100M",
                    "dayType" to "FULL_DAY",
                    "appliedDailyRate12h" to r12,
                    "appliedDailyRate24h" to r24,
                    "appliedHalfDayRate" to rHalf,
                    "appliedOvertimeHourlyRate" to rOt,
                    "originalCheckInTime" to checkInStr,
                    "adminVerified" to false,
                    "overtimeApproved" to false,
                    "notes" to notes.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()

                if (assignment != null && assignment.id.isNotBlank()) {
                    runCatching {
                        db.collection("duty_assignments").document(assignment.id).update(
                            mapOf(
                                "assignmentStatus" to DutyAssignmentStatus.ACTIVE,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }

                logGeofenceEvent(
                    dutyAssignmentId = assignment?.id ?: booking.activeDutyAssignmentId,
                    attendanceId = docRef.id,
                    bookingId = booking.id,
                    bookingCode = booking.bookingCode,
                    nurseUid = nurseUid,
                    nurseName = nurse?.fullName ?: booking.assignedNurseName,
                    patientUid = booking.userId,
                    patientName = booking.patientName,
                    eventType = GeofenceEventType.CHECK_IN,
                    lat = nurseLat,
                    lng = nurseLng,
                    accuracy = accuracyMeters,
                    distance = geofence.distanceMeters ?: 0.0,
                    radius = radius,
                    note = "Manual GPS Check-In verified (${(geofence.distanceMeters ?: 0.0).toInt()}m from patient location)."
                )

                notifyAdminBroadcast(
                    title = "Nurse Checked In (${booking.bookingCode})",
                    body = "${nurse?.fullName ?: booking.assignedNurseName} checked in for ${booking.patientName} (${(geofence.distanceMeters ?: 0.0).toInt()}m inside 100m zone).",
                    category = "DUTY",
                    dedupeKey = "checkin_${docRef.id}",
                    relatedBookingId = booking.id,
                    relatedDutyId = assignment?.id.orEmpty()
                )

                Result.success(docRef.id)
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun nurseGpsCheckOut(
        record: AttendanceRecord,
        booking: ServiceBooking?,
        assignment: DutyAssignment?,
        nurseLat: Double?,
        nurseLng: Double?,
        accuracyMeters: Double,
        isExceptionRequest: Boolean,
        exceptionReason: String,
        notes: String
    ): Result<DutyAttendancePolicyEngine.AttendanceEvaluation> = try {
        val nurseUid = requireUid()
        if (record.attendanceStatus != "CHECKED_IN") {
            Result.failure(IllegalStateException("This duty is already checked out."))
        } else {
            val patientLat = assignment?.patientLatitude ?: booking?.latitude
            val patientLng = assignment?.patientLongitude ?: booking?.longitude
            val radius = record.geofenceRadiusMeters.takeIf { it > 0.0 }
                ?: DutyAttendancePolicyEngine.DEFAULT_GEOFENCE_RADIUS_METERS

            val geofence = DutyAttendancePolicyEngine.evaluateGeofence(
                nurseLatitude = nurseLat,
                nurseLongitude = nurseLng,
                patientLatitude = patientLat,
                patientLongitude = patientLng,
                radiusMeters = radius
            )

            if (!isExceptionRequest && !geofence.isInside) {
                Result.failure(
                    IllegalStateException(
                        "Normal Check-Out requires GPS within ${radius.toInt()}m (${geofence.detail}). If GPS is unavailable, submit a Check-Out Exception Request."
                    )
                )
            } else {
                val nowMs = System.currentTimeMillis()
                val checkInMs = if (record.checkInEpochMs > 0L) record.checkInEpochMs else {
                    record.createdAt?.toDate()?.time ?: (nowMs - 60_000L)
                }
                val checkOutStr = nowTimeLabel()
                val evaluation = DutyAttendancePolicyEngine.evaluateDuty(
                    dutyType = record.dutyType.ifBlank { DutyShiftType.HOURS_12 },
                    scheduledStartEpochMs = record.scheduledStartEpochMs,
                    scheduledEndEpochMs = record.scheduledEndEpochMs,
                    checkInEpochMs = checkInMs,
                    checkOutEpochMs = nowMs
                )

                val (baseEarnings, otEarnings) = DutyAttendancePolicyEngine.calculateSingleDutyEarnings(
                    dutyType = evaluation.dutyType,
                    fullDaysCredit = evaluation.fullDaysCredit,
                    halfDaysCredit = evaluation.halfDaysCredit,
                    dailyRate12Hour = record.appliedDailyRate12h,
                    dailyRate24Hour = record.appliedDailyRate24h,
                    halfDayRate = record.appliedHalfDayRate,
                    overtimeHourlyRate = record.appliedOvertimeHourlyRate,
                    approvedOvertimeMinutes = if (record.overtimeApproved) record.approvedOvertimeMinutes else 0L
                )

                val needsReview = evaluation.reviewFlagged || isExceptionRequest
                val finalStatus = if (needsReview) "PENDING_REVIEW" else "CHECKED_OUT"
                val flagReason = listOfNotNull(
                    evaluation.reviewFlagReason.takeIf { it.isNotBlank() },
                    if (isExceptionRequest) "Check-Out Exception: ${exceptionReason.trim()}" else null
                ).joinToString(" | ")

                val updates = hashMapOf<String, Any?>(
                    "checkOutTime" to checkOutStr,
                    "checkOutEpochMs" to nowMs,
                    "attendanceStatus" to finalStatus,
                    "checkOutLatitude" to nurseLat,
                    "checkOutLongitude" to nurseLng,
                    "checkOutAccuracyMeters" to accuracyMeters,
                    "checkOutDistanceMeters" to (geofence.distanceMeters ?: 0.0),
                    "dayType" to evaluation.dayType,
                    "elapsedMinutes" to evaluation.elapsedMinutes,
                    "lateArrivalMinutes" to evaluation.lateArrivalMinutes,
                    "earlyCheckoutMinutes" to evaluation.earlyCheckoutMinutes,
                    "combinedGraceUsedMinutes" to evaluation.combinedGraceUsedMinutes,
                    "fullDaysCredit" to evaluation.fullDaysCredit,
                    "halfDaysCredit" to evaluation.halfDaysCredit,
                    "overtimeMinutes" to evaluation.rawOvertimeMinutes,
                    "computedEarningsInr" to (baseEarnings + otEarnings),
                    "originalCheckOutTime" to checkOutStr,
                    "originalDayType" to evaluation.dayType,
                    "reviewFlagged" to needsReview,
                    "reviewFlagReason" to flagReason.take(400),
                    "checkoutExceptionRequested" to isExceptionRequest,
                    "checkoutExceptionReason" to exceptionReason.trim().take(400),
                    "notes" to notes.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("attendance").document(record.id).update(updates).await()

                if (record.dutyAssignmentId.isNotBlank()) {
                    runCatching {
                        db.collection("duty_assignments").document(record.dutyAssignmentId).update(
                            mapOf(
                                "assignmentStatus" to DutyAssignmentStatus.COMPLETED,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }

                logGeofenceEvent(
                    dutyAssignmentId = record.dutyAssignmentId,
                    attendanceId = record.id,
                    bookingId = record.bookingId,
                    bookingCode = record.bookingCode,
                    nurseUid = nurseUid,
                    nurseName = record.nurseName,
                    patientUid = record.patientUid,
                    patientName = record.patientName,
                    eventType = GeofenceEventType.CHECK_OUT,
                    lat = nurseLat,
                    lng = nurseLng,
                    accuracy = accuracyMeters,
                    distance = geofence.distanceMeters ?: 0.0,
                    radius = radius,
                    note = if (isExceptionRequest) {
                        "Check-Out Exception submitted ($exceptionReason)."
                    } else {
                        "Manual GPS Check-Out verified. Result: ${evaluation.dayType} (${evaluation.fullDaysCredit}F / ${evaluation.halfDaysCredit}H, ${evaluation.elapsedMinutes / 60}h ${evaluation.elapsedMinutes % 60}m)."
                    }
                )

                notifyAdminBroadcast(
                    title = if (needsReview) "Check-Out Requires Review (${record.bookingCode})" else "Nurse Checked Out (${record.bookingCode})",
                    body = "${record.nurseName} checked out for ${record.patientName}. Result: ${evaluation.dayType} (${evaluation.elapsedMinutes / 60}h ${evaluation.elapsedMinutes % 60}m). ${flagReason}",
                    category = "DUTY",
                    dedupeKey = "checkout_${record.id}",
                    relatedBookingId = record.bookingId,
                    relatedDutyId = record.dutyAssignmentId
                )

                Result.success(evaluation)
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- PHASE 4: APPROVED BREAK & EMERGENCY EXIT ---

    suspend fun nurseRequestBreakOrEmergency(
        record: AttendanceRecord,
        requestType: String,
        reason: String,
        requestedMinutes: Long,
        lat: Double?,
        lng: Double?
    ): Result<Unit> = try {
        val nurseUid = requireUid()
        val safeType = if (requestType == BreakRequestType.EMERGENCY_EXIT) {
            BreakRequestType.EMERGENCY_EXIT
        } else {
            BreakRequestType.APPROVED_BREAK
        }
        val docRef = db.collection("duty_break_requests").document()
        val nowMs = System.currentTimeMillis()
        docRef.set(
            hashMapOf(
                "dutyAssignmentId" to record.dutyAssignmentId,
                "attendanceId" to record.id,
                "bookingId" to record.bookingId,
                "bookingCode" to record.bookingCode,
                "nurseUid" to nurseUid,
                "nurseName" to record.nurseName,
                "patientUid" to record.patientUid,
                "patientName" to record.patientName,
                "requestType" to safeType,
                "reason" to reason.trim().take(500),
                "requestedMinutes" to requestedMinutes.coerceIn(5L, 240L),
                "status" to "PENDING",
                "adminClassification" to "",
                "adminRemarks" to "",
                "reviewedByAdminUid" to "",
                "startEpochMs" to nowMs,
                "endEpochMs" to (nowMs + requestedMinutes.coerceIn(5L, 240L) * 60_000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (safeType == BreakRequestType.EMERGENCY_EXIT) {
            logGeofenceEvent(
                dutyAssignmentId = record.dutyAssignmentId,
                attendanceId = record.id,
                bookingId = record.bookingId,
                bookingCode = record.bookingCode,
                nurseUid = nurseUid,
                nurseName = record.nurseName,
                patientUid = record.patientUid,
                patientName = record.patientName,
                eventType = GeofenceEventType.EMERGENCY_EXIT,
                lat = lat,
                lng = lng,
                accuracy = 0.0,
                distance = 0.0,
                radius = record.geofenceRadiusMeters,
                note = "Emergency Exit submitted: ${reason.trim()}"
            )
        }

        val label = if (safeType == BreakRequestType.EMERGENCY_EXIT) "Emergency Exit Alert" else "Break Request"
        notifyAdminBroadcast(
            title = "$label (${record.bookingCode})",
            body = "${record.nurseName} submitted a $label (${requestedMinutes}m): ${reason.trim()}",
            category = if (safeType == BreakRequestType.EMERGENCY_EXIT) "EMERGENCY" else "DUTY",
            dedupeKey = "break_${docRef.id}",
            relatedBookingId = record.bookingId,
            relatedDutyId = record.dutyAssignmentId
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun adminReviewBreakOrEmergency(
        request: DutyBreakRequest,
        approve: Boolean,
        classification: String,
        adminRemarks: String
    ): Result<Unit> = try {
        val adminUid = requireUid()
        val newStatus = if (approve) "APPROVED" else "REJECTED"
        db.collection("duty_break_requests").document(request.id).update(
            mapOf(
                "status" to newStatus,
                "adminClassification" to classification,
                "adminRemarks" to adminRemarks.trim().take(500),
                "reviewedByAdminUid" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (approve && request.requestType == BreakRequestType.APPROVED_BREAK && request.attendanceId.isNotBlank()) {
            // Approved break time is recorded for transparency and stays included in duty duration (NEVER auto-deducted)
            runCatching {
                db.collection("attendance").document(request.attendanceId).update(
                    mapOf(
                        "approvedBreakMinutes" to FieldValue.increment(request.requestedMinutes),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

        notifyUser(
            targetUserId = request.nurseUid,
            titleEn = "${if (request.requestType == BreakRequestType.EMERGENCY_EXIT) "Emergency Exit" else "Break Request"} $newStatus",
            titleHi = "${if (request.requestType == BreakRequestType.EMERGENCY_EXIT) "आपातकालीन निकास" else "ब्रेक अनुरोध"} $newStatus",
            bodyEn = "Admin marked your request for ${request.bookingCode} as $newStatus. ${adminRemarks.trim()}",
            bodyHi = "एडमिन ने ${request.bookingCode} के लिए आपका अनुरोध $newStatus किया। ${adminRemarks.trim()}",
            category = "DUTY",
            relatedBookingId = request.bookingId,
            relatedDutyId = request.dutyAssignmentId
        )

        writeAudit(
            actorUid = adminUid,
            actorRole = "ADMIN",
            action = "BREAK_OR_EMERGENCY_REVIEWED",
            targetCollection = "duty_break_requests",
            targetId = request.id,
            previousValue = request.status,
            newValue = "$newStatus ($classification)",
            reason = adminRemarks.ifBlank { "Admin reviewed ${request.requestType}" },
            summary = "${request.requestType} for ${request.nurseName} (${request.bookingCode}) -> $newStatus"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- PHASE 8 & 9: ATTENDANCE CORRECTION & AUDITED ADMIN REVIEW ---

    suspend fun nurseSubmitAttendanceCorrection(
        bookingId: String,
        bookingCode: String,
        patientUid: String,
        patientName: String,
        nurseName: String,
        shiftDate: String,
        reason: String,
        distanceMeters: Double = 0.0,
        accuracyMeters: Double = 0.0,
        lat: Double? = null,
        lng: Double? = null
    ): Result<Unit> = try {
        val nurseUid = requireUid()
        val docRef = db.collection("attendance_corrections").document()
        docRef.set(
            hashMapOf(
                "nurseUid" to nurseUid,
                "nurseName" to nurseName,
                "bookingId" to bookingId,
                "bookingCode" to bookingCode,
                "patientUid" to patientUid,
                "patientName" to patientName,
                "shiftDate" to shiftDate,
                "reason" to reason.trim().take(550),
                "measuredDistanceMeters" to distanceMeters,
                "gpsAccuracyMeters" to accuracyMeters,
                "nurseLatitude" to lat,
                "nurseLongitude" to lng,
                "status" to "PENDING",
                "adminRemarks" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        notifyAdminBroadcast(
            title = "Attendance Correction Request ($bookingCode)",
            body = "$nurseName requested attendance review for $shiftDate: ${reason.trim()}",
            category = "DUTY",
            dedupeKey = "corr_${docRef.id}",
            relatedBookingId = bookingId
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun adminReviewAttendanceCorrection(
        correction: AttendanceCorrection,
        approve: Boolean,
        adminRemarks: String
    ): Result<Unit> = try {
        val adminUid = requireUid()
        val newStatus = if (approve) "APPROVED" else "REJECTED"
        db.collection("attendance_corrections").document(correction.id).update(
            mapOf(
                "status" to newStatus,
                "adminRemarks" to adminRemarks.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        notifyUser(
            targetUserId = correction.nurseUid,
            titleEn = "Attendance Correction $newStatus",
            titleHi = "उपस्थिति सुधार अनुरोध $newStatus",
            bodyEn = "Your attendance correction for ${correction.bookingCode} (${correction.shiftDate}) was $newStatus. ${adminRemarks.trim()}",
            bodyHi = "${correction.bookingCode} (${correction.shiftDate}) का आपका उपस्थिति सुधार अनुरोध $newStatus हुआ। ${adminRemarks.trim()}",
            category = "DUTY",
            relatedBookingId = correction.bookingId
        )
        writeAudit(
            actorUid = adminUid,
            actorRole = "ADMIN",
            action = "ATTENDANCE_CORRECTION_REVIEWED",
            targetCollection = "attendance_corrections",
            targetId = correction.id,
            previousValue = correction.status,
            newValue = newStatus,
            reason = adminRemarks.ifBlank { "Admin reviewed correction request" },
            summary = "Correction by ${correction.nurseName} (${correction.shiftDate}) -> $newStatus"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Phase 9: Audited Admin override on an attendance record.
     * NEVER overwrites originalCheckInTime, originalCheckOutTime, or originalDayType.
     * ALWAYS writes an append-only audit_logs record with previousValue, newValue, Admin ID & reason.
     */
    suspend fun adminAuditUpdateAttendance(
        record: AttendanceRecord,
        newDayType: String,
        newFullDaysCredit: Long,
        newHalfDaysCredit: Long,
        overtimeApproved: Boolean,
        approvedOvertimeMinutes: Long,
        adminVerified: Boolean,
        reason: String
    ): Result<Unit> = try {
        val adminUid = requireUid()
        if (reason.trim().length < 3) {
            Result.failure(IllegalArgumentException("An audit reason is required before modifying attendance."))
        } else {
            val (base, ot) = DutyAttendancePolicyEngine.calculateSingleDutyEarnings(
                dutyType = record.dutyType,
                fullDaysCredit = newFullDaysCredit,
                halfDaysCredit = newHalfDaysCredit,
                dailyRate12Hour = record.appliedDailyRate12h,
                dailyRate24Hour = record.appliedDailyRate24h,
                halfDayRate = record.appliedHalfDayRate,
                overtimeHourlyRate = record.appliedOvertimeHourlyRate,
                approvedOvertimeMinutes = if (overtimeApproved) approvedOvertimeMinutes else 0L
            )
            val prevSummary = "dayType=${record.dayType}, ${record.fullDaysCredit}F/${record.halfDaysCredit}H, otApproved=${record.overtimeApproved}(${record.approvedOvertimeMinutes}m), verified=${record.adminVerified}"
            val nextSummary = "dayType=$newDayType, ${newFullDaysCredit}F/${newHalfDaysCredit}H, otApproved=$overtimeApproved(${approvedOvertimeMinutes}m), verified=$adminVerified"

            db.collection("attendance").document(record.id).update(
                mapOf(
                    "dayType" to newDayType,
                    "fullDaysCredit" to newFullDaysCredit.coerceAtLeast(0L),
                    "halfDaysCredit" to newHalfDaysCredit.coerceAtLeast(0L),
                    "overtimeApproved" to overtimeApproved,
                    "approvedOvertimeMinutes" to if (overtimeApproved) approvedOvertimeMinutes.coerceAtLeast(0L) else 0L,
                    "computedEarningsInr" to (base + ot),
                    "adminVerified" to adminVerified,
                    "attendanceStatus" to if (record.checkOutTime.isNotBlank()) "CHECKED_OUT" else record.attendanceStatus,
                    "reviewFlagged" to false,
                    "notes" to "${record.notes} | Admin Audit: ${reason.trim()}".trim(' ', '|').take(480),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            writeAudit(
                actorUid = adminUid,
                actorRole = "ADMIN",
                action = "ATTENDANCE_AUDITED_EDIT",
                targetCollection = "attendance",
                targetId = record.id,
                previousValue = prevSummary,
                newValue = nextSummary,
                reason = reason.trim(),
                summary = "Audited edit on ${record.nurseName}'s attendance (${record.bookingCode}, ${record.shiftDate})"
            )
            Result.success(Unit)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- PHASE 11: PATIENT SERVICE LOCATION CHANGE ---

    suspend fun patientSubmitLocationChange(
        booking: ServiceBooking,
        newLocation: StructuredServiceLocation,
        reason: String
    ): Result<Boolean> = try {
        val patientUid = requireUid()
        val formattedNew = newLocation.formattedAddress()
        val nurseAssigned = booking.assignedNurseUid.isNotBlank()
        val status = if (nurseAssigned) LocationChangeStatus.PENDING else LocationChangeStatus.APPLIED_DIRECT

        val changeRef = db.collection("booking_location_changes").document()
        changeRef.set(
            hashMapOf(
                "bookingId" to booking.id,
                "bookingCode" to booking.bookingCode,
                "patientUid" to patientUid,
                "patientName" to booking.patientName,
                "assignedNurseUid" to booking.assignedNurseUid,
                "assignedNurseName" to booking.assignedNurseName,
                "nurseAssignedAtRequest" to nurseAssigned,
                "previousAddress" to booking.serviceAddress,
                "previousLatitude" to booking.latitude,
                "previousLongitude" to booking.longitude,
                "requestedAddress" to formattedNew,
                "requestedHouseNo" to newLocation.houseNo,
                "requestedStreet" to newLocation.street,
                "requestedArea" to newLocation.area,
                "requestedLandmark" to newLocation.landmark,
                "requestedCity" to newLocation.city,
                "requestedPinCode" to newLocation.pinCode,
                "requestedLatitude" to newLocation.latitude,
                "requestedLongitude" to newLocation.longitude,
                "requestedLocationSource" to newLocation.locationSource,
                "reason" to reason.trim().take(500),
                "status" to status,
                "adminRemarks" to "",
                "reviewedByAdminUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (!nurseAssigned) {
            // Apply directly when NO nurse is assigned yet
            db.collection("bookings").document(booking.id).update(
                hashMapOf<String, Any?>(
                    "serviceAddress" to formattedNew.take(500),
                    "houseNo" to newLocation.houseNo,
                    "street" to newLocation.street,
                    "area" to newLocation.area,
                    "landmark" to newLocation.landmark,
                    "city" to newLocation.city,
                    "pinCode" to newLocation.pinCode,
                    "locationSource" to newLocation.locationSource,
                    "mapsLink" to newLocation.mapsUrl(),
                    "latitude" to newLocation.latitude,
                    "longitude" to newLocation.longitude,
                    "locationVerified" to newLocation.hasCoordinates(),
                    "locationHistoryCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            notifyAdminBroadcast(
                title = "Booking Location Updated (${booking.bookingCode})",
                body = "${booking.patientName} updated unassigned booking location to: $formattedNew. Reason: ${reason.trim()}",
                category = "LOCATION",
                dedupeKey = "loc_direct_${changeRef.id}",
                relatedBookingId = booking.id
            )
            writeAudit(
                actorUid = patientUid,
                actorRole = "PATIENT",
                action = "BOOKING_LOCATION_UPDATED_DIRECT",
                targetCollection = "bookings",
                targetId = booking.id,
                previousValue = booking.serviceAddress,
                newValue = formattedNew,
                reason = reason.trim(),
                summary = "Direct location update on unassigned booking ${booking.bookingCode}"
            )
            Result.success(true) // applied directly
        } else {
            notifyAdminBroadcast(
                title = "Location Change Approval Needed (${booking.bookingCode})",
                body = "${booking.patientName} requested service location change (Nurse ${booking.assignedNurseName} assigned). New: $formattedNew",
                category = "LOCATION",
                dedupeKey = "loc_req_${changeRef.id}",
                relatedBookingId = booking.id
            )
            Result.success(false) // pending admin approval
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun adminReviewLocationChange(
        request: BookingLocationChangeRequest,
        approve: Boolean,
        adminRemarks: String
    ): Result<Unit> = try {
        val adminUid = requireUid()
        val nextStatus = if (approve) LocationChangeStatus.APPROVED else LocationChangeStatus.REJECTED

        db.collection("booking_location_changes").document(request.id).update(
            mapOf(
                "status" to nextStatus,
                "adminRemarks" to adminRemarks.trim().take(500),
                "reviewedByAdminUid" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (approve) {
            val mapsUrl = if (request.requestedLatitude != null && request.requestedLongitude != null) {
                "https://maps.google.com/?q=${request.requestedLatitude},${request.requestedLongitude}"
            } else ""
            db.collection("bookings").document(request.bookingId).update(
                hashMapOf<String, Any?>(
                    "serviceAddress" to request.requestedAddress.take(500),
                    "houseNo" to request.requestedHouseNo,
                    "street" to request.requestedStreet,
                    "area" to request.requestedArea,
                    "landmark" to request.requestedLandmark,
                    "city" to request.requestedCity,
                    "pinCode" to request.requestedPinCode,
                    "locationSource" to request.requestedLocationSource,
                    "mapsLink" to mapsUrl,
                    "latitude" to request.requestedLatitude,
                    "longitude" to request.requestedLongitude,
                    "locationVerified" to (request.requestedLatitude != null && request.requestedLongitude != null),
                    "locationHistoryCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Update active duty assignments' 100m geofence center
            val assignments = db.collection("duty_assignments")
                .whereEqualTo("bookingId", request.bookingId)
                .get()
                .await()
            for (doc in assignments.documents) {
                val st = doc.getString("assignmentStatus").orEmpty()
                if (st in setOf(DutyAssignmentStatus.ASSIGNED, DutyAssignmentStatus.ACTIVE)) {
                    doc.reference.update(
                        hashMapOf<String, Any?>(
                            "approvedServiceAddress" to request.requestedAddress,
                            "patientLatitude" to request.requestedLatitude,
                            "patientLongitude" to request.requestedLongitude,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            if (request.assignedNurseUid.isNotBlank()) {
                notifyUser(
                    targetUserId = request.assignedNurseUid,
                    titleEn = "Service Location Updated (${request.bookingCode})",
                    titleHi = "सेवा लोकेशन अपडेट हुई (${request.bookingCode})",
                    bodyEn = "Admin approved a new service location for ${request.patientName}: ${request.requestedAddress}. Your 100m geofence center has been updated.",
                    bodyHi = "एडमिन ने ${request.patientName} के लिए नई सेवा लोकेशन स्वीकृत की: ${request.requestedAddress}। आपका 100m जियोफेंस अपडेट हो गया है।",
                    category = "LOCATION",
                    relatedBookingId = request.bookingId
                )
            }
        }

        notifyUser(
            targetUserId = request.patientUid,
            titleEn = "Location Change Request $nextStatus (${request.bookingCode})",
            titleHi = "लोकेशन बदलाव अनुरोध $nextStatus (${request.bookingCode})",
            bodyEn = if (approve) {
                "Your service location change to ${request.requestedAddress} has been approved and sent to your assigned nurse."
            } else {
                "Your service location change request was rejected. ${adminRemarks.trim()}"
            },
            bodyHi = if (approve) {
                "आपकी नई सेवा लोकेशन (${request.requestedAddress}) स्वीकृत हो गई है और नर्स को सूचित कर दिया गया है।"
            } else {
                "आपका लोकेशन बदलाव अनुरोध अस्वीकार हुआ। ${adminRemarks.trim()}"
            },
            category = "LOCATION",
            relatedBookingId = request.bookingId
        )

        writeAudit(
            actorUid = adminUid,
            actorRole = "ADMIN",
            action = "BOOKING_LOCATION_CHANGE_$nextStatus",
            targetCollection = "booking_location_changes",
            targetId = request.id,
            previousValue = request.previousAddress,
            newValue = request.requestedAddress,
            reason = adminRemarks.ifBlank { request.reason },
            summary = "Location change for ${request.bookingCode} -> $nextStatus"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- PHASE 10: NURSE SALARY CONFIG & AUTOMATED MONTHLY PAYROLL ---

    suspend fun adminUpdateNurseSalaryRates(
        nurse: CaregiverProfile,
        dailyRate12Hour: Long,
        dailyRate24Hour: Long,
        halfDayRate: Long,
        overtimeHourlyRate: Long,
        reason: String
    ): Result<Unit> = try {
        val adminUid = requireUid()
        val prev = "12h=₹${nurse.dailyRate12Hour}, 24h=₹${nurse.dailyRate24Hour}, half=₹${nurse.halfDayRate}, ot=₹${nurse.overtimeHourlyRate}/hr"
        val next = "12h=₹$dailyRate12Hour, 24h=₹$dailyRate24Hour, half=₹$halfDayRate, ot=₹$overtimeHourlyRate/hr"

        db.collection("caregiver_profiles").document(nurse.id).update(
            mapOf(
                "dailySalaryRate" to dailyRate12Hour.coerceAtLeast(0L),
                "dailyRate12Hour" to dailyRate12Hour.coerceAtLeast(0L),
                "dailyRate24Hour" to dailyRate24Hour.coerceAtLeast(0L),
                "halfDayRate" to halfDayRate.coerceAtLeast(0L),
                "overtimeHourlyRate" to overtimeHourlyRate.coerceAtLeast(0L),
                "salaryConfigUpdatedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        writeAudit(
            actorUid = adminUid,
            actorRole = "ADMIN",
            action = "NURSE_SALARY_RATES_UPDATED",
            targetCollection = "caregiver_profiles",
            targetId = nurse.id,
            previousValue = prev,
            newValue = next,
            reason = reason.ifBlank { "Admin configured nurse daily salary rates" },
            summary = "Updated daily salary rates for ${nurse.fullName} (${nurse.nurseCode})"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun adminCalculateDraftPayroll(
        nurse: CaregiverProfile,
        periodMonth: String,
        attendanceRecords: List<AttendanceRecord>,
        incentives: Long,
        allowances: Long,
        deductions: Long,
        adminNotes: String
    ): Result<String> = try {
        val adminUid = requireUid()
        val docId = "${nurse.userId}_${periodMonth.replace("-", "")}"
        val docRef = db.collection("payroll_records").document(docId)
        val existingSnap = docRef.get().await()
        val existingPayroll = existingSnap.toObject(PayrollRecord::class.java, estimate)

        if (existingPayroll?.locked == true) {
            Result.failure(IllegalStateException("Payroll for ${nurse.fullName} ($periodMonth) is APPROVED & LOCKED. Use Audited Post-Lock Adjustment instead."))
        } else {
            val comp = DutyAttendancePolicyEngine.computeMonthlyPayroll(
                periodMonth = periodMonth,
                records = attendanceRecords.filter { it.nurseUid == nurse.userId },
                nurse = nurse,
                incentives = incentives.coerceAtLeast(0L),
                allowances = allowances.coerceAtLeast(0L),
                adjustmentsAmount = 0L,
                deductions = deductions.coerceAtLeast(0L)
            )
            val rates = DutyAttendancePolicyEngine.resolveNurseRates(nurse)
            val payload = hashMapOf<String, Any?>(
                "nurseUid" to nurse.userId,
                "nurseCode" to nurse.nurseCode,
                "nurseName" to nurse.fullName,
                "nurseProfession" to nurse.profession,
                "periodMonth" to periodMonth,
                "dailyRate" to rates.rate12Hour,
                "dailyRate12Hour" to rates.rate12Hour,
                "dailyRate24Hour" to rates.rate24Hour,
                "halfDayRate" to rates.halfDayRate,
                "overtimeHourlyRate" to rates.overtimeHourlyRate,
                "approvedFullDays" to comp.totalFullDays,
                "approvedHalfDays" to comp.totalHalfDays,
                "duty12hFullDays" to comp.duty12hFullDays,
                "duty12hHalfDays" to comp.duty12hHalfDays,
                "duty24hFullDays" to comp.duty24hFullDays,
                "duty24hHalfDays" to comp.duty24hHalfDays,
                "absentDays" to comp.absentDays,
                "totalDutyHours" to comp.totalDutyHours,
                "approvedOvertimeHours" to comp.approvedOvertimeHours,
                "baseDutyEarnings" to comp.baseDutyEarnings,
                "overtimeAmount" to comp.overtimeAmount,
                "incentives" to incentives.coerceAtLeast(0L),
                "allowances" to allowances.coerceAtLeast(0L),
                "adjustmentsAmount" to 0L,
                "adjustmentNotes" to "",
                "deductions" to deductions.coerceAtLeast(0L),
                "netPayable" to comp.netPayable,
                "paidAmount" to (existingPayroll?.paidAmount ?: 0L),
                "status" to "DRAFT",
                "locked" to false,
                "flaggedUnauthorizedExits" to comp.flaggedUnauthorizedExits,
                "adminNotes" to adminNotes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existingSnap.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            } else {
                payload["createdAt"] = existingPayroll?.createdAt ?: FieldValue.serverTimestamp()
            }
            docRef.set(payload).await()

            writeAudit(
                actorUid = adminUid,
                actorRole = "ADMIN",
                action = "PAYROLL_CALCULATED_DRAFT",
                targetCollection = "payroll_records",
                targetId = docId,
                previousValue = existingPayroll?.let { "net=₹${it.netPayable}, status=${it.status}" } ?: "NONE",
                newValue = "net=₹${comp.netPayable}, 12h=${comp.duty12hFullDays}F/${comp.duty12hHalfDays}H, 24h=${comp.duty24hFullDays}F/${comp.duty24hHalfDays}H",
                reason = adminNotes.ifBlank { "Calculated monthly payroll draft" },
                summary = "Calculated $periodMonth payroll for ${nurse.fullName}: ₹${comp.netPayable}"
            )
            Result.success(docId)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Approves & Locks payroll. NEVER marks salary as PAID!
     */
    suspend fun adminApproveAndLockPayroll(
        payroll: PayrollRecord,
        adminNotes: String
    ): Result<Unit> = try {
        val adminUid = requireUid()
        val nextStatus = DutyAttendancePolicyEngine.resolveStatusAfterApproval()
        db.collection("payroll_records").document(payroll.id).update(
            mapOf(
                "status" to nextStatus,
                "locked" to true,
                "approvedByAdminUid" to adminUid,
                "approvedAt" to FieldValue.serverTimestamp(),
                "adminNotes" to adminNotes.ifBlank { payroll.adminNotes }.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        notifyUser(
            targetUserId = payroll.nurseUid,
            titleEn = "Salary Approved (${payroll.periodMonth})",
            titleHi = "वेतन स्वीकृत (${payroll.periodMonth})",
            bodyEn = "Your ${payroll.periodMonth} payroll (Net Payable: ₹${payroll.netPayable}) has been approved & locked. Payment will be recorded separately when transferred.",
            bodyHi = "आपका ${payroll.periodMonth} का वेतन (₹${payroll.netPayable}) स्वीकृत व लॉक हो गया है। भुगतान होने पर अलग से दर्ज किया जाएगा।",
            category = "PAYROLL"
        )
        writeAudit(
            actorUid = adminUid,
            actorRole = "ADMIN",
            action = "PAYROLL_APPROVED_LOCKED",
            targetCollection = "payroll_records",
            targetId = payroll.id,
            previousValue = "${payroll.status} (locked=${payroll.locked})",
            newValue = "$nextStatus (locked=true, net=₹${payroll.netPayable})",
            reason = adminNotes.ifBlank { "Admin approved and locked monthly payroll" },
            summary = "Approved & locked ${payroll.periodMonth} payroll for ${payroll.nurseName}"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun adminPostLockPayrollAdjustment(
        payroll: PayrollRecord,
        deltaAmount: Long,
        reason: String
    ): Result<Unit> = try {
        val adminUid = requireUid()
        if (reason.trim().length < 4) {
            Result.failure(IllegalArgumentException("A clear audit reason is mandatory for post-lock salary adjustments."))
        } else {
            val newAdjustments = payroll.adjustmentsAmount + deltaAmount
            val newNet = (payroll.netPayable + deltaAmount).coerceAtLeast(0L)
            val newStatus = DutyAttendancePolicyEngine.resolveStatusAfterManualPayment(
                netPayable = newNet,
                cumulativePaid = payroll.paidAmount,
                locked = payroll.locked
            )
            val combinedNotes = listOf(payroll.adjustmentNotes, "${if (deltaAmount >= 0) "+" else ""}₹$deltaAmount: ${reason.trim()}")
                .filter { it.isNotBlank() }
                .joinToString(" | ")
                .take(400)

            db.collection("payroll_records").document(payroll.id).update(
                mapOf(
                    "adjustmentsAmount" to newAdjustments,
                    "adjustmentNotes" to combinedNotes,
                    "netPayable" to newNet,
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            writeAudit(
                actorUid = adminUid,
                actorRole = "ADMIN",
                action = "PAYROLL_POST_LOCK_ADJUSTMENT",
                targetCollection = "payroll_records",
                targetId = payroll.id,
                previousValue = "net=₹${payroll.netPayable}, adjustments=₹${payroll.adjustmentsAmount}",
                newValue = "net=₹$newNet, adjustments=₹$newAdjustments, status=$newStatus",
                reason = reason.trim(),
                summary = "Post-lock adjustment (${deltaAmount} INR) on ${payroll.nurseName} (${payroll.periodMonth})"
            )
            Result.success(Unit)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun adminRecordManualSalaryPayment(
        payroll: PayrollRecord,
        amount: Long,
        paymentMethod: String,
        paymentDate: String,
        utrReference: String,
        remarks: String
    ): Result<Unit> = try {
        val adminUid = requireUid()
        if (!payroll.locked && payroll.status == "DRAFT") {
            Result.failure(IllegalStateException("Approve & Lock payroll before recording salary payment."))
        } else if (amount <= 0L) {
            Result.failure(IllegalArgumentException("Payment amount must be greater than ₹0."))
        } else {
            val payRef = db.collection("salary_payments").document()
            payRef.set(
                hashMapOf(
                    "payrollId" to payroll.id,
                    "nurseUid" to payroll.nurseUid,
                    "nurseCode" to payroll.nurseCode,
                    "nurseName" to payroll.nurseName,
                    "periodMonth" to payroll.periodMonth,
                    "amount" to amount,
                    "paymentMethod" to paymentMethod,
                    "paymentDate" to paymentDate.ifBlank { todayIso() },
                    "utrReference" to utrReference.trim().take(100),
                    "recordedByAdminUid" to adminUid,
                    "remarks" to remarks.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val newPaid = payroll.paidAmount + amount
            val newStatus = DutyAttendancePolicyEngine.resolveStatusAfterManualPayment(
                netPayable = payroll.netPayable,
                cumulativePaid = newPaid,
                locked = payroll.locked
            )
            db.collection("payroll_records").document(payroll.id).update(
                mapOf(
                    "paidAmount" to newPaid,
                    "status" to newStatus,
                    "lastPaymentDate" to paymentDate.ifBlank { todayIso() },
                    "lastPaymentReference" to utrReference.trim().take(100),
                    "lastPaymentMethod" to paymentMethod,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            notifyUser(
                targetUserId = payroll.nurseUid,
                titleEn = "Salary Payment Recorded (₹$amount)",
                titleHi = "वेतन भुगतान दर्ज हुआ (₹$amount)",
                bodyEn = "₹$amount paid via $paymentMethod for ${payroll.periodMonth} (Ref: ${utrReference.ifBlank { "Recorded" }}). Status: $newStatus. Salary Slip PDF is ready.",
                bodyHi = "${payroll.periodMonth} के लिए $paymentMethod द्वारा ₹$amount का भुगतान दर्ज हुआ। स्थिति: $newStatus। वेतन पर्ची PDF उपलब्ध है।",
                category = "PAYROLL"
            )
            writeAudit(
                actorUid = adminUid,
                actorRole = "ADMIN",
                action = "SALARY_PAYMENT_RECORDED",
                targetCollection = "salary_payments",
                targetId = payRef.id,
                previousValue = "paid=₹${payroll.paidAmount}, status=${payroll.status}",
                newValue = "paid=₹$newPaid, status=$newStatus, method=$paymentMethod, ref=$utrReference",
                reason = remarks.ifBlank { "Manual salary payment recorded by Admin" },
                summary = "Recorded ₹$amount salary payment to ${payroll.nurseName} (${payroll.periodMonth})"
            )
            Result.success(Unit)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- HELPERS ---

    private suspend fun logGeofenceEvent(
        dutyAssignmentId: String,
        attendanceId: String,
        bookingId: String,
        bookingCode: String,
        nurseUid: String,
        nurseName: String,
        patientUid: String,
        patientName: String,
        eventType: String,
        lat: Double?,
        lng: Double?,
        accuracy: Double,
        distance: Double,
        radius: Double,
        note: String
    ) {
        runCatching {
            db.collection("geofence_events").add(
                hashMapOf(
                    "dutyAssignmentId" to dutyAssignmentId,
                    "attendanceId" to attendanceId,
                    "bookingId" to bookingId,
                    "bookingCode" to bookingCode,
                    "nurseUid" to nurseUid,
                    "nurseName" to nurseName,
                    "patientUid" to patientUid,
                    "patientName" to patientName,
                    "eventType" to eventType,
                    "latitude" to lat,
                    "longitude" to lng,
                    "accuracyMeters" to accuracy,
                    "distanceMeters" to distance,
                    "geofenceRadiusMeters" to radius,
                    "durationOutsideMinutes" to 0L,
                    "duringApprovedBreak" to false,
                    "note" to note.take(400),
                    "deviceEpochMs" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun notifyUser(
        targetUserId: String,
        titleEn: String,
        titleHi: String,
        bodyEn: String,
        bodyHi: String,
        category: String,
        relatedBookingId: String = "",
        relatedDutyId: String = ""
    ) {
        if (targetUserId.isBlank()) return
        runCatching {
            db.collection("notifications").add(
                hashMapOf(
                    "userId" to targetUserId,
                    "titleEn" to titleEn.take(155),
                    "titleHi" to titleHi.take(195),
                    "bodyEn" to bodyEn.take(580),
                    "bodyHi" to bodyHi.take(780),
                    "category" to category.take(45),
                    "relatedBookingId" to relatedBookingId,
                    "relatedDutyId" to relatedDutyId,
                    "priority" to "NORMAL",
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun notifyAdminBroadcast(
        title: String,
        body: String,
        category: String,
        dedupeKey: String,
        relatedBookingId: String = "",
        relatedDutyId: String = ""
    ) {
        runCatching {
            val docId = "adm_${dedupeKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(80)}"
            db.collection("notifications").document(docId).set(
                hashMapOf(
                    "userId" to "ADMIN_BROADCAST",
                    "titleEn" to title.take(155),
                    "titleHi" to title.take(195),
                    "bodyEn" to body.take(580),
                    "bodyHi" to body.take(780),
                    "category" to category.take(45),
                    "dedupeKey" to dedupeKey.take(100),
                    "relatedBookingId" to relatedBookingId,
                    "relatedDutyId" to relatedDutyId,
                    "priority" to if (category in setOf("GEOFENCE", "EMERGENCY")) "HIGH" else "NORMAL",
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun writeAudit(
        actorUid: String,
        actorRole: String,
        action: String,
        targetCollection: String,
        targetId: String,
        previousValue: String,
        newValue: String,
        reason: String,
        summary: String
    ) {
        runCatching {
            db.collection("audit_logs").add(
                hashMapOf(
                    "actorUid" to actorUid,
                    "actorRole" to actorRole.take(40),
                    "action" to action.take(100),
                    "targetCollection" to targetCollection.take(80),
                    "targetId" to targetId.take(128),
                    "previousValue" to previousValue.take(400),
                    "newValue" to newValue.take(400),
                    "reason" to reason.take(400),
                    "summary" to summary.take(480),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }
}
