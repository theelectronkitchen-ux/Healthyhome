package com.example.data.util

import com.example.data.model.AttendanceRecord
import com.example.data.model.CaregiverProfile
import com.example.data.model.DutyShiftType
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure, deterministic policy engine for Healthy Home Healthcare:
 *  - 100-meter Haversine GPS geofencing (never classifies unknown location as confirmed exit)
 *  - 12-Hour Duty Attendance Policy (6h minimum, combined 15-minute grace without early-arrival offset)
 *  - 24-Hour Continuous Multi-Day Duty Policy (no midnight split, no 15-min grace; 12h half, 24h full, 36h=1F+1H, 96h=4F)
 *  - Automated Daily Payroll Engine (historical rates preserved, approved overtime only, no auto-deductions,
 *    duplicate duty deduplication, strict Approval != Paid separation)
 */
object DutyAttendancePolicyEngine {

    const val DEFAULT_GEOFENCE_RADIUS_METERS = 100.0
    const val TWELVE_HOUR_ABSENT_THRESHOLD_MINUTES = 360L    // < 6 hours -> ABSENT
    const val TWELVE_HOUR_FULL_DAY_MIN_MINUTES = 705L        // 12h - 15m combined grace = 705m
    const val TWELVE_HOUR_COMBINED_GRACE_MINUTES = 15L
    const val TWENTY_FOUR_HOUR_HALF_MINUTES = 720L           // 12 hours
    const val TWENTY_FOUR_HOUR_FULL_MINUTES = 1440L          // 24 hours

    enum class GeofenceStatus {
        INSIDE,
        OUTSIDE,
        UNKNOWN_LOCATION
    }

    data class GeofenceCheckResult(
        val status: GeofenceStatus,
        val distanceMeters: Double?,
        val radiusMeters: Double,
        val detail: String
    ) {
        val isInside: Boolean get() = status == GeofenceStatus.INSIDE
        val isConfirmedOutside: Boolean get() = status == GeofenceStatus.OUTSIDE
    }

    data class AttendanceEvaluation(
        val dutyType: String,
        val dayType: String, // FULL_DAY, HALF_DAY, ABSENT
        val elapsedMinutes: Long,
        val lateArrivalMinutes: Long,
        val earlyCheckoutMinutes: Long,
        val combinedGraceUsedMinutes: Long,
        val fullDaysCredit: Long,
        val halfDaysCredit: Long,
        val rawOvertimeMinutes: Long,
        val reviewFlagged: Boolean,
        val reviewFlagReason: String
    )

    data class MonthlyPayrollComputation(
        val periodMonth: String,
        val deduplicatedRecordCount: Int,
        val duty12hFullDays: Long,
        val duty12hHalfDays: Long,
        val duty24hFullDays: Long,
        val duty24hHalfDays: Long,
        val totalFullDays: Long,
        val totalHalfDays: Long,
        val absentDays: Long,
        val totalDutyHours: Double,
        val approvedOvertimeHours: Double,
        val baseDutyEarnings: Long,
        val overtimeAmount: Long,
        val netPayable: Long,
        val flaggedUnauthorizedExits: Long
    )

    fun haversineDistanceMeters(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Double {
        val earthRadiusMeters = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusMeters * c
    }

    /**
     * Evaluates whether the nurse's GPS coordinates are within the patient's approved geofence radius.
     * Unknown or missing coordinates return UNKNOWN_LOCATION and MUST NEVER be classified as a confirmed exit.
     */
    fun evaluateGeofence(
        nurseLatitude: Double?,
        nurseLongitude: Double?,
        patientLatitude: Double?,
        patientLongitude: Double?,
        radiusMeters: Double = DEFAULT_GEOFENCE_RADIUS_METERS
    ): GeofenceCheckResult {
        val safeRadius = if (radiusMeters > 0.0) radiusMeters else DEFAULT_GEOFENCE_RADIUS_METERS
        if (nurseLatitude == null || nurseLongitude == null ||
            nurseLatitude !in -90.0..90.0 || nurseLongitude !in -180.0..180.0
        ) {
            return GeofenceCheckResult(
                status = GeofenceStatus.UNKNOWN_LOCATION,
                distanceMeters = null,
                radiusMeters = safeRadius,
                detail = "Nurse GPS location is currently unavailable."
            )
        }
        if (patientLatitude == null || patientLongitude == null ||
            patientLatitude !in -90.0..90.0 || patientLongitude !in -180.0..180.0
        ) {
            return GeofenceCheckResult(
                status = GeofenceStatus.UNKNOWN_LOCATION,
                distanceMeters = null,
                radiusMeters = safeRadius,
                detail = "Patient approved service GPS coordinates are not set."
            )
        }
        val dist = haversineDistanceMeters(nurseLatitude, nurseLongitude, patientLatitude, patientLongitude)
        return if (dist <= safeRadius) {
            GeofenceCheckResult(
                status = GeofenceStatus.INSIDE,
                distanceMeters = dist,
                radiusMeters = safeRadius,
                detail = "Inside approved ${safeRadius.toInt()}m service zone (${dist.toInt()}m away)."
            )
        } else {
            GeofenceCheckResult(
                status = GeofenceStatus.OUTSIDE,
                distanceMeters = dist,
                radiusMeters = safeRadius,
                detail = "Outside approved ${safeRadius.toInt()}m service zone (${dist.toInt()}m away)."
            )
        }
    }

    /**
     * Phase 6 — 12-Hour Duty Attendance Policy:
     *  - Worked < 6 hours (< 360 min) -> ABSENT (0 full, 0 half)
     *  - Combined 15-minute grace shared across Late Check-In + Early Check-Out
     *  - Early arrival CANNOT offset early check-out; extra late stay CANNOT offset late check-in
     *    because both lateArrival and earlyCheckout are clamped at >= 0 independently.
     *  - Full Day iff elapsed >= 705 min (11h 45m) AND (late + early) <= 15 min
     *  - Otherwise (worked >= 6h but exceeded grace / shortfall) -> HALF_DAY (0 full, 1 half)
     *  - Approved break time remains included in elapsedMinutes (NOT subtracted).
     */
    fun evaluate12HourDuty(
        scheduledStartEpochMs: Long,
        scheduledEndEpochMs: Long,
        checkInEpochMs: Long,
        checkOutEpochMs: Long
    ): AttendanceEvaluation {
        val elapsedMinutes = ((checkOutEpochMs - checkInEpochMs) / 60_000L).coerceAtLeast(0L)
        val hasSchedule = scheduledStartEpochMs > 0L && scheduledEndEpochMs > scheduledStartEpochMs

        val lateMinutes = if (hasSchedule) {
            ((checkInEpochMs - scheduledStartEpochMs) / 60_000L).coerceAtLeast(0L)
        } else 0L

        val earlyMinutes = if (hasSchedule) {
            ((scheduledEndEpochMs - checkOutEpochMs) / 60_000L).coerceAtLeast(0L)
        } else 0L

        val combinedGraceUsed = lateMinutes + earlyMinutes
        val rawOvertimeMinutes = if (hasSchedule) {
            ((checkOutEpochMs - scheduledEndEpochMs) / 60_000L).coerceAtLeast(0L)
        } else {
            (elapsedMinutes - 720L).coerceAtLeast(0L)
        }

        return when {
            elapsedMinutes < TWELVE_HOUR_ABSENT_THRESHOLD_MINUTES -> AttendanceEvaluation(
                dutyType = DutyShiftType.HOURS_12,
                dayType = "ABSENT",
                elapsedMinutes = elapsedMinutes,
                lateArrivalMinutes = lateMinutes,
                earlyCheckoutMinutes = earlyMinutes,
                combinedGraceUsedMinutes = combinedGraceUsed,
                fullDaysCredit = 0L,
                halfDaysCredit = 0L,
                rawOvertimeMinutes = 0L,
                reviewFlagged = false,
                reviewFlagReason = ""
            )

            combinedGraceUsed <= TWELVE_HOUR_COMBINED_GRACE_MINUTES &&
                elapsedMinutes >= TWELVE_HOUR_FULL_DAY_MIN_MINUTES -> AttendanceEvaluation(
                dutyType = DutyShiftType.HOURS_12,
                dayType = "FULL_DAY",
                elapsedMinutes = elapsedMinutes,
                lateArrivalMinutes = lateMinutes,
                earlyCheckoutMinutes = earlyMinutes,
                combinedGraceUsedMinutes = combinedGraceUsed,
                fullDaysCredit = 1L,
                halfDaysCredit = 0L,
                rawOvertimeMinutes = rawOvertimeMinutes,
                reviewFlagged = false,
                reviewFlagReason = ""
            )

            else -> AttendanceEvaluation(
                dutyType = DutyShiftType.HOURS_12,
                dayType = "HALF_DAY",
                elapsedMinutes = elapsedMinutes,
                lateArrivalMinutes = lateMinutes,
                earlyCheckoutMinutes = earlyMinutes,
                combinedGraceUsedMinutes = combinedGraceUsed,
                fullDaysCredit = 0L,
                halfDaysCredit = 1L,
                rawOvertimeMinutes = 0L,
                reviewFlagged = false,
                reviewFlagReason = ""
            )
        }
    }

    /**
     * Phase 7 — 24-Hour Continuous Multi-Day Duty Policy:
     *  - Continuous check-in to check-out across midnight (NO midnight splitting, NO 15-min grace rule).
     *  - < 12h (< 720 min): ABSENT + flagged for Admin review
     *  - 12h to 23h59m: 1 Half Day
     *  - Every complete 24h (1440 min): +1 Full Day
     *  - Additional remainder >= 12h (720 min): +1 Half Day
     *    (e.g., 36h = 1 Full + 1 Half; 48h = 2 Full; 96h Dec 6 8AM -> Dec 10 8AM = 4 Full Days)
     */
    fun evaluate24HourContinuousDuty(
        checkInEpochMs: Long,
        checkOutEpochMs: Long
    ): AttendanceEvaluation {
        val elapsedMinutes = ((checkOutEpochMs - checkInEpochMs) / 60_000L).coerceAtLeast(0L)
        if (elapsedMinutes < TWENTY_FOUR_HOUR_HALF_MINUTES) {
            return AttendanceEvaluation(
                dutyType = DutyShiftType.HOURS_24,
                dayType = "ABSENT",
                elapsedMinutes = elapsedMinutes,
                lateArrivalMinutes = 0L,
                earlyCheckoutMinutes = 0L,
                combinedGraceUsedMinutes = 0L,
                fullDaysCredit = 0L,
                halfDaysCredit = 0L,
                rawOvertimeMinutes = 0L,
                reviewFlagged = true,
                reviewFlagReason = "24-hour continuous duty duration (${elapsedMinutes / 60}h ${elapsedMinutes % 60}m) is under 12 hours — Admin review required."
            )
        }

        val fullDays = elapsedMinutes / TWENTY_FOUR_HOUR_FULL_MINUTES
        val remainderMinutes = elapsedMinutes % TWENTY_FOUR_HOUR_FULL_MINUTES
        val halfDays = if (remainderMinutes >= TWENTY_FOUR_HOUR_HALF_MINUTES) 1L else 0L
        val dayType = if (fullDays > 0L) "FULL_DAY" else "HALF_DAY"

        return AttendanceEvaluation(
            dutyType = DutyShiftType.HOURS_24,
            dayType = dayType,
            elapsedMinutes = elapsedMinutes,
            lateArrivalMinutes = 0L,
            earlyCheckoutMinutes = 0L,
            combinedGraceUsedMinutes = 0L,
            fullDaysCredit = fullDays,
            halfDaysCredit = halfDays,
            rawOvertimeMinutes = 0L,
            reviewFlagged = false,
            reviewFlagReason = ""
        )
    }

    fun evaluateDuty(
        dutyType: String,
        scheduledStartEpochMs: Long,
        scheduledEndEpochMs: Long,
        checkInEpochMs: Long,
        checkOutEpochMs: Long
    ): AttendanceEvaluation = when (dutyType) {
        DutyShiftType.HOURS_24 -> evaluate24HourContinuousDuty(checkInEpochMs, checkOutEpochMs)
        else -> evaluate12HourDuty(scheduledStartEpochMs, scheduledEndEpochMs, checkInEpochMs, checkOutEpochMs)
    }

    /**
     * Calculates earnings for a single attendance record using its preserved historical rates.
     * Overtime is ONLY paid if Admin approved it (approvedOvertimeMinutes > 0).
     * Unauthorized exits and approved breaks are NEVER automatically deducted.
     */
    fun calculateSingleDutyEarnings(
        dutyType: String,
        fullDaysCredit: Long,
        halfDaysCredit: Long,
        dailyRate12Hour: Long,
        dailyRate24Hour: Long,
        halfDayRate: Long,
        overtimeHourlyRate: Long,
        approvedOvertimeMinutes: Long
    ): Pair<Long, Long> {
        val fullRate = when (dutyType) {
            DutyShiftType.HOURS_24 -> dailyRate24Hour.coerceAtLeast(0L)
            else -> dailyRate12Hour.coerceAtLeast(0L)
        }
        val effectiveHalfRate = when {
            halfDayRate > 0L -> halfDayRate
            fullRate > 0L -> fullRate / 2L
            else -> 0L
        }
        val base = (fullDaysCredit.coerceAtLeast(0L) * fullRate) +
            (halfDaysCredit.coerceAtLeast(0L) * effectiveHalfRate)
        val overtime = if (approvedOvertimeMinutes > 0L && overtimeHourlyRate > 0L) {
            ((approvedOvertimeMinutes / 60.0) * overtimeHourlyRate).roundToLong().coerceAtLeast(0L)
        } else 0L
        return base to overtime
    }

    /**
     * Resolves applicable rates for a nurse without hardcoded default salary amounts.
     * Falls back to legacy `dailySalaryRate` only if configured (> 0) for backward compatibility.
     */
    fun resolveNurseRates(nurse: CaregiverProfile?): NurseRateBundle {
        if (nurse == null) return NurseRateBundle(0L, 0L, 0L, 0L)
        val r12 = when {
            nurse.dailyRate12Hour > 0L -> nurse.dailyRate12Hour
            nurse.dailySalaryRate > 0L -> nurse.dailySalaryRate
            else -> 0L
        }
        val r24 = when {
            nurse.dailyRate24Hour > 0L -> nurse.dailyRate24Hour
            nurse.dailySalaryRate > 0L -> nurse.dailySalaryRate
            else -> 0L
        }
        val rHalf = when {
            nurse.halfDayRate > 0L -> nurse.halfDayRate
            r12 > 0L -> r12 / 2L
            else -> 0L
        }
        val rOt = nurse.overtimeHourlyRate.coerceAtLeast(0L)
        return NurseRateBundle(r12, r24, rHalf, rOt)
    }

    data class NurseRateBundle(
        val rate12Hour: Long,
        val rate24Hour: Long,
        val halfDayRate: Long,
        val overtimeHourlyRate: Long
    )

    /**
     * Deduplicates attendance records and computes the monthly payroll summary.
     * Uses each attendance record's preserved historical rates when present, falling back
     * to the nurse's configured rates only for older records predating historical rate capture.
     */
    fun computeMonthlyPayroll(
        periodMonth: String,
        records: List<AttendanceRecord>,
        nurse: CaregiverProfile?,
        incentives: Long = 0L,
        allowances: Long = 0L,
        adjustmentsAmount: Long = 0L,
        deductions: Long = 0L
    ): MonthlyPayrollComputation {
        val monthRecords = records.filter {
            it.shiftDate.startsWith(periodMonth) &&
                it.dayType != "REJECTED" &&
                it.attendanceStatus != "CANCELLED"
        }

        // Prevent duplicate duty payment for the same duty assignment or booking+date+checkIn
        val deduplicated = monthRecords
            .sortedByDescending { it.updatedAt?.seconds ?: it.checkOutEpochMs }
            .distinctBy { rec ->
                if (rec.dutyAssignmentId.isNotBlank()) {
                    "DUTY:${rec.dutyAssignmentId}"
                } else {
                    "SHIFT:${rec.bookingId}:${rec.shiftDate}:${rec.checkInTime}"
                }
            }

        val fallbackRates = resolveNurseRates(nurse)
        var d12Full = 0L
        var d12Half = 0L
        var d24Full = 0L
        var d24Half = 0L
        var absentCount = 0L
        var totalMinutes = 0L
        var totalApprovedOtMinutes = 0L
        var totalBaseEarnings = 0L
        var totalOvertimeEarnings = 0L
        var totalUnauthorizedExits = 0L

        for (rec in deduplicated) {
            totalUnauthorizedExits += rec.unauthorizedExitCount.coerceAtLeast(0L)
            if (rec.attendanceStatus == "CHECKED_IN" && rec.checkOutTime.isBlank()) {
                // Active ongoing duty is not finalized into payable days yet
                continue
            }
            val is24h = rec.dutyType == DutyShiftType.HOURS_24
            val fullCredits = when {
                rec.fullDaysCredit > 0L -> rec.fullDaysCredit
                rec.dayType == "FULL_DAY" -> 1L
                else -> 0L
            }
            val halfCredits = when {
                rec.halfDaysCredit > 0L -> rec.halfDaysCredit
                rec.dayType == "HALF_DAY" -> 1L
                else -> 0L
            }
            if (rec.dayType == "ABSENT" || (fullCredits == 0L && halfCredits == 0L)) {
                absentCount += 1L
            }
            if (is24h) {
                d24Full += fullCredits
                d24Half += halfCredits
            } else {
                d12Full += fullCredits
                d12Half += halfCredits
            }

            totalMinutes += if (rec.elapsedMinutes > 0L) {
                rec.elapsedMinutes
            } else {
                // Legacy record fallback estimate
                (fullCredits * if (is24h) 1440L else 720L) + (halfCredits * if (is24h) 720L else 360L)
            }

            val approvedOtMin = if (rec.overtimeApproved) rec.approvedOvertimeMinutes.coerceAtLeast(0L) else 0L
            totalApprovedOtMinutes += approvedOtMin

            val r12 = if (rec.appliedDailyRate12h > 0L) rec.appliedDailyRate12h else fallbackRates.rate12Hour
            val r24 = if (rec.appliedDailyRate24h > 0L) rec.appliedDailyRate24h else fallbackRates.rate24Hour
            val rHalf = if (rec.appliedHalfDayRate > 0L) rec.appliedHalfDayRate else fallbackRates.halfDayRate
            val rOt = if (rec.appliedOvertimeHourlyRate > 0L) rec.appliedOvertimeHourlyRate else fallbackRates.overtimeHourlyRate

            val (base, ot) = calculateSingleDutyEarnings(
                dutyType = rec.dutyType,
                fullDaysCredit = fullCredits,
                halfDaysCredit = halfCredits,
                dailyRate12Hour = r12,
                dailyRate24Hour = r24,
                halfDayRate = rHalf,
                overtimeHourlyRate = rOt,
                approvedOvertimeMinutes = approvedOtMin
            )
            totalBaseEarnings += base
            totalOvertimeEarnings += ot
        }

        val netPayable = (totalBaseEarnings + totalOvertimeEarnings + incentives + allowances + adjustmentsAmount - deductions)
            .coerceAtLeast(0L)

        return MonthlyPayrollComputation(
            periodMonth = periodMonth,
            deduplicatedRecordCount = deduplicated.size,
            duty12hFullDays = d12Full,
            duty12hHalfDays = d12Half,
            duty24hFullDays = d24Full,
            duty24hHalfDays = d24Half,
            totalFullDays = d12Full + d24Full,
            totalHalfDays = d12Half + d24Half,
            absentDays = absentCount,
            totalDutyHours = (totalMinutes / 60.0),
            approvedOvertimeHours = (totalApprovedOtMinutes / 60.0),
            baseDutyEarnings = totalBaseEarnings,
            overtimeAmount = totalOvertimeEarnings,
            netPayable = netPayable,
            flaggedUnauthorizedExits = totalUnauthorizedExits
        )
    }

    /**
     * Workflow transition helper:
     *  - Approving & locking sets status = "APPROVED" (NEVER "PAID"!)
     *  - Recording manual payment transitions to "PARTIALLY_PAID" or "PAID"
     */
    fun resolveStatusAfterApproval(): String = "APPROVED"

    fun resolveStatusAfterManualPayment(netPayable: Long, cumulativePaid: Long, locked: Boolean): String = when {
        cumulativePaid <= 0L -> if (locked) "APPROVED" else "DRAFT"
        netPayable > 0L && cumulativePaid >= netPayable -> "PAID"
        else -> "PARTIALLY_PAID"
    }
}
