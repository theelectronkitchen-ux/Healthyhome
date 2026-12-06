package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object DutyShiftType {
    const val HOURS_12 = "12_HOURS"
    const val HOURS_24 = "24_HOURS"

    fun label(code: String): String = when (code) {
        HOURS_24 -> "24-Hour Continuous Duty"
        else -> "12-Hour Duty"
    }
}

object DutyAssignmentStatus {
    const val ASSIGNED = "ASSIGNED"
    const val ACTIVE = "ACTIVE"
    const val COMPLETED = "COMPLETED"
    const val CANCELLED = "CANCELLED"
}

object GeofenceEventType {
    const val CHECK_IN = "CHECK_IN"
    const val CHECK_OUT = "CHECK_OUT"
    const val UNAUTHORIZED_EXIT = "UNAUTHORIZED_EXIT"
    const val RE_ENTRY = "RE_ENTRY"
    const val APPROVED_BREAK_EXIT = "APPROVED_BREAK_EXIT"
    const val EMERGENCY_EXIT = "EMERGENCY_EXIT"
    const val GPS_DISABLED = "GPS_DISABLED"
    const val PERMISSION_DENIED = "PERMISSION_DENIED"
    const val MONITORING_GAP = "MONITORING_GAP"
    const val LOCATION_PING = "LOCATION_PING"
}

object BreakRequestType {
    const val APPROVED_BREAK = "APPROVED_BREAK"
    const val EMERGENCY_EXIT = "EMERGENCY_EXIT"
}

object LocationChangeStatus {
    const val APPLIED_DIRECT = "APPLIED_DIRECT"
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
}

@Keep
@IgnoreExtraProperties
data class DutyAssignment(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val bookingCode: String = "",
    val nurseUid: String = "",
    val nurseName: String = "",
    val nurseCode: String = "",
    val nurseProfession: String = "",
    val patientUid: String = "",
    val patientName: String = "",
    val serviceName: String = "",
    val approvedServiceAddress: String = "",
    val patientLatitude: Double? = null,
    val patientLongitude: Double? = null,
    val geofenceRadiusMeters: Double = 100.0,
    val scheduledStartDateTime: String = "", // YYYY-MM-DD HH:mm
    val scheduledEndDateTime: String = "",   // YYYY-MM-DD HH:mm
    val scheduledStartEpochMs: Long = 0L,
    val scheduledEndEpochMs: Long = 0L,
    val dutyType: String = DutyShiftType.HOURS_12,
    val applicableDailyRateInr: Long = 0L,
    val applicableHalfDayRateInr: Long = 0L,
    val applicableOvertimeHourlyRateInr: Long = 0L,
    val assignmentStatus: String = DutyAssignmentStatus.ASSIGNED,
    val assignedByAdminUid: String = "",
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GeofenceEvent(
    @DocumentId val id: String = "",
    val dutyAssignmentId: String = "",
    val attendanceId: String = "",
    val bookingId: String = "",
    val bookingCode: String = "",
    val nurseUid: String = "",
    val nurseName: String = "",
    val patientUid: String = "",
    val patientName: String = "",
    val eventType: String = GeofenceEventType.LOCATION_PING,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Double = 0.0,
    val distanceMeters: Double = 0.0,
    val geofenceRadiusMeters: Double = 100.0,
    val durationOutsideMinutes: Long = 0L,
    val duringApprovedBreak: Boolean = false,
    val note: String = "",
    val deviceEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DutyBreakRequest(
    @DocumentId val id: String = "",
    val dutyAssignmentId: String = "",
    val attendanceId: String = "",
    val bookingId: String = "",
    val bookingCode: String = "",
    val nurseUid: String = "",
    val nurseName: String = "",
    val patientUid: String = "",
    val patientName: String = "",
    val requestType: String = BreakRequestType.APPROVED_BREAK,
    val reason: String = "",
    val requestedMinutes: Long = 30L,
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val adminClassification: String = "", // AUTHORIZED_EMERGENCY, UNEXCUSED_EXIT, PAID_BREAK
    val adminRemarks: String = "",
    val reviewedByAdminUid: String = "",
    val startEpochMs: Long = 0L,
    val endEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookingLocationChangeRequest(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val bookingCode: String = "",
    val patientUid: String = "",
    val patientName: String = "",
    val assignedNurseUid: String = "",
    val assignedNurseName: String = "",
    val nurseAssignedAtRequest: Boolean = false,
    val previousAddress: String = "",
    val previousLatitude: Double? = null,
    val previousLongitude: Double? = null,
    val requestedAddress: String = "",
    val requestedHouseNo: String = "",
    val requestedStreet: String = "",
    val requestedArea: String = "",
    val requestedLandmark: String = "",
    val requestedCity: String = "",
    val requestedPinCode: String = "",
    val requestedLatitude: Double? = null,
    val requestedLongitude: Double? = null,
    val requestedLocationSource: String = "MANUAL",
    val reason: String = "",
    val status: String = LocationChangeStatus.PENDING,
    val adminRemarks: String = "",
    val reviewedByAdminUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeviceFcmToken(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "PATIENT",
    val token: String = "",
    val platform: String = "ANDROID",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class StructuredServiceLocation(
    val houseNo: String = "",
    val street: String = "",
    val area: String = "",
    val landmark: String = "",
    val city: String = "Ranchi",
    val pinCode: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationSource: String = "MANUAL" // GPS, MAP_PIN, MANUAL
) {
    fun formattedAddress(): String {
        val parts = listOf(
            houseNo.trim(),
            street.trim(),
            area.trim(),
            landmark.trim().takeIf { it.isNotEmpty() }?.let { "Near $it" }.orEmpty(),
            city.trim(),
            pinCode.trim().takeIf { it.isNotEmpty() }?.let { "PIN $it" }.orEmpty()
        ).filter { it.isNotBlank() }
        return parts.joinToString(", ")
    }

    fun mapsUrl(): String = if (latitude != null && longitude != null) {
        "https://maps.google.com/?q=$latitude,$longitude"
    } else ""

    fun hasCoordinates(): Boolean = latitude != null && longitude != null &&
        latitude in -90.0..90.0 && longitude in -180.0..180.0
}
