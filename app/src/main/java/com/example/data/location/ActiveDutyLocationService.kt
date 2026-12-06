package com.example.data.location

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.GeofenceEventType
import com.example.data.notifications.LocalNotificationDispatcher
import com.example.data.util.DutyAttendancePolicyEngine
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ActiveDutyMonitoringState(
    val isActive: Boolean = false,
    val dutyAssignmentId: String = "",
    val attendanceId: String = "",
    val bookingId: String = "",
    val bookingCode: String = "",
    val nurseUid: String = "",
    val nurseName: String = "",
    val patientUid: String = "",
    val patientName: String = "",
    val patientLatitude: Double? = null,
    val patientLongitude: Double? = null,
    val radiusMeters: Double = DutyAttendancePolicyEngine.DEFAULT_GEOFENCE_RADIUS_METERS,
    val lastNurseLatitude: Double? = null,
    val lastNurseLongitude: Double? = null,
    val lastDistanceMeters: Double? = null,
    val lastAccuracyMeters: Double = 0.0,
    val geofenceStatus: DutyAttendancePolicyEngine.GeofenceStatus = DutyAttendancePolicyEngine.GeofenceStatus.UNKNOWN_LOCATION,
    val gpsEnabled: Boolean = true,
    val permissionGranted: Boolean = true,
    val approvedBreakActive: Boolean = false,
    val outsideSinceEpochMs: Long? = null,
    val lastUpdateEpochMs: Long = 0L,
    val statusNote: String = "Monitoring idle"
)

/**
 * Foreground Location Service active ONLY during an active checked-in nurse duty.
 * - Monitors nurse position against the Patient's approved 100m geofence center
 * - Detects & records unauthorized exits (>100m without approved break/emergency)
 * - Detects re-entry and records exact duration spent outside
 * - Detects GPS disabled / permission revocation / monitoring gaps without EVER
 *   falsely classifying unknown locations as confirmed exits
 * - Persists active session metadata in SharedPreferences for START_STICKY recovery
 */
class ActiveDutyLocationService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var fusedClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null
    private var gapWatchdogJob: Job? = null
    private var gpsReceiverRegistered = false

    private var currentConfig: ActiveSessionConfig? = null
    private var isCurrentlyOutside = false
    private var outsideStartEpochMs: Long? = null
    private var lastExitAlertEpochMs: Long = 0L
    private var lastGapAlertEpochMs: Long = 0L
    private var lastValidLocationEpochMs: Long = 0L

    private val gpsStatusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == LocationManager.PROVIDERS_CHANGED_ACTION) {
                val enabled = isLocationServiceEnabled()
                _monitoringState.value = _monitoringState.value.copy(
                    gpsEnabled = enabled,
                    geofenceStatus = if (!enabled) DutyAttendancePolicyEngine.GeofenceStatus.UNKNOWN_LOCATION
                    else _monitoringState.value.geofenceStatus,
                    statusNote = if (enabled) "GPS restored — resuming 100m monitoring"
                    else "GPS disabled — location unknown (logged as monitoring gap)"
                )
                if (!enabled) {
                    val cfg = currentConfig ?: return
                    recordGeofenceEvent(
                        cfg = cfg,
                        eventType = GeofenceEventType.GPS_DISABLED,
                        lat = null,
                        lng = null,
                        accuracy = 0.0,
                        distance = 0.0,
                        durationOutsideMinutes = 0L,
                        note = "Device GPS / Location Services turned off during active duty."
                    )
                    incrementAttendanceCounter(cfg.attendanceId, "monitoringGapCount")
                    notifyAdminMonitoringIssue(
                        cfg = cfg,
                        title = "GPS Disabled During Duty (${cfg.bookingCode})",
                        body = "${cfg.nurseName}'s device GPS was turned off during active duty for ${cfg.patientName}. Location is unknown (not classified as confirmed exit).",
                        dedupeKey = "gps_off_${cfg.attendanceId}"
                    )
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        LocalNotificationDispatcher.ensureChannels(this)
        runCatching {
            registerReceiver(gpsStatusReceiver, IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION))
            gpsReceiverRegistered = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                clearSavedSession(this)
                stopMonitoringAndSelf()
                return START_NOT_STICKY
            }

            ACTION_UPDATE_BREAK -> {
                val active = intent.getBooleanExtra(EXTRA_APPROVED_BREAK, false)
                currentConfig = currentConfig?.copy(approvedBreakActive = active)?.also { saveSession(this, it) }
                _monitoringState.value = _monitoringState.value.copy(
                    approvedBreakActive = active,
                    statusNote = if (active) "Approved break active — unauthorized exit alerts suppressed"
                    else "Active duty monitoring resumed (100m geofence)"
                )
                return START_STICKY
            }

            ACTION_UPDATE_CENTER -> {
                val newLat = intent.getDoubleExtra(EXTRA_PATIENT_LAT, Double.NaN)
                val newLng = intent.getDoubleExtra(EXTRA_PATIENT_LNG, Double.NaN)
                if (!newLat.isNaN() && !newLng.isNaN()) {
                    currentConfig = currentConfig?.copy(
                        patientLatitude = newLat,
                        patientLongitude = newLng
                    )?.also { saveSession(this, it) }
                    _monitoringState.value = _monitoringState.value.copy(
                        patientLatitude = newLat,
                        patientLongitude = newLng,
                        statusNote = "Geofence center updated to approved service location"
                    )
                }
                return START_STICKY
            }

            ACTION_START -> {
                val cfg = ActiveSessionConfig.fromIntent(intent)
                if (cfg != null) {
                    currentConfig = cfg
                    saveSession(this, cfg)
                    startMonitoring(cfg)
                    return START_STICKY
                }
            }

            null -> {
                // Process restarted via START_STICKY — recover persisted active duty session
                val restored = loadSavedSession(this)
                if (restored != null) {
                    currentConfig = restored
                    startMonitoring(restored)
                    return START_STICKY
                }
            }
        }
        stopMonitoringAndSelf()
        return START_NOT_STICKY
    }

    private fun startMonitoring(cfg: ActiveSessionConfig) {
        val notification = buildForegroundNotification(
            "Active Duty Monitoring (${cfg.bookingCode})",
            "Monitoring 100m service zone for ${cfg.patientName}"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        lastValidLocationEpochMs = System.currentTimeMillis()
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        _monitoringState.value = ActiveDutyMonitoringState(
            isActive = true,
            dutyAssignmentId = cfg.dutyAssignmentId,
            attendanceId = cfg.attendanceId,
            bookingId = cfg.bookingId,
            bookingCode = cfg.bookingCode,
            nurseUid = cfg.nurseUid,
            nurseName = cfg.nurseName,
            patientUid = cfg.patientUid,
            patientName = cfg.patientName,
            patientLatitude = cfg.patientLatitude,
            patientLongitude = cfg.patientLongitude,
            radiusMeters = cfg.radiusMeters,
            gpsEnabled = isLocationServiceEnabled(),
            permissionGranted = hasFine || hasCoarse,
            approvedBreakActive = cfg.approvedBreakActive,
            lastUpdateEpochMs = System.currentTimeMillis(),
            statusNote = if (hasFine || hasCoarse) "Active 100m geofence monitoring running"
            else "Location permission denied — monitoring gap logged"
        )

        if (!hasFine && !hasCoarse) {
            recordGeofenceEvent(
                cfg = cfg,
                eventType = GeofenceEventType.PERMISSION_DENIED,
                lat = null,
                lng = null,
                accuracy = 0.0,
                distance = 0.0,
                durationOutsideMinutes = 0L,
                note = "Location permission missing while duty is active."
            )
            incrementAttendanceCounter(cfg.attendanceId, "monitoringGapCount")
            return
        }

        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, LOCATION_INTERVAL_MS)
            .setMinUpdateIntervalMillis(MIN_UPDATE_INTERVAL_MS)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                handleNewLocation(loc)
            }
        }
        locationCallback = callback
        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (se: SecurityException) {
            Log.e(TAG, "Location permission revoked: ${se.message}")
            _monitoringState.value = _monitoringState.value.copy(
                permissionGranted = false,
                geofenceStatus = DutyAttendancePolicyEngine.GeofenceStatus.UNKNOWN_LOCATION,
                statusNote = "Location permission revoked"
            )
            recordGeofenceEvent(
                cfg = cfg,
                eventType = GeofenceEventType.PERMISSION_DENIED,
                lat = null,
                lng = null,
                accuracy = 0.0,
                distance = 0.0,
                durationOutsideMinutes = 0L,
                note = "Location permission revoked during active duty."
            )
        }

        // Watchdog for silent monitoring gaps (> 4 minutes with no location fix)
        gapWatchdogJob?.cancel()
        gapWatchdogJob = serviceScope.launch {
            while (isActive) {
                delay(60_000L)
                val activeCfg = currentConfig ?: break
                val now = System.currentTimeMillis()
                val elapsedSinceFix = now - lastValidLocationEpochMs
                if (elapsedSinceFix > MONITORING_GAP_THRESHOLD_MS && (now - lastGapAlertEpochMs) > GAP_ALERT_COOLDOWN_MS) {
                    lastGapAlertEpochMs = now
                    _monitoringState.value = _monitoringState.value.copy(
                        geofenceStatus = DutyAttendancePolicyEngine.GeofenceStatus.UNKNOWN_LOCATION,
                        statusNote = "Monitoring gap detected (${elapsedSinceFix / 60_000L}m without GPS fix)"
                    )
                    recordGeofenceEvent(
                        cfg = activeCfg,
                        eventType = GeofenceEventType.MONITORING_GAP,
                        lat = null,
                        lng = null,
                        accuracy = 0.0,
                        distance = 0.0,
                        durationOutsideMinutes = 0L,
                        note = "No GPS update received for ${elapsedSinceFix / 60_000L} minutes. Location unknown."
                    )
                    incrementAttendanceCounter(activeCfg.attendanceId, "monitoringGapCount")
                }
            }
        }
    }

    private fun handleNewLocation(location: Location) {
        val cfg = currentConfig ?: return
        val now = System.currentTimeMillis()
        lastValidLocationEpochMs = now

        val evaluation = DutyAttendancePolicyEngine.evaluateGeofence(
            nurseLatitude = location.latitude,
            nurseLongitude = location.longitude,
            patientLatitude = cfg.patientLatitude,
            patientLongitude = cfg.patientLongitude,
            radiusMeters = cfg.radiusMeters
        )

        val dist = evaluation.distanceMeters ?: 0.0
        val acc = location.accuracy.toDouble()

        when (evaluation.status) {
            DutyAttendancePolicyEngine.GeofenceStatus.OUTSIDE -> {
                if (!isCurrentlyOutside) {
                    isCurrentlyOutside = true
                    outsideStartEpochMs = now
                    if (cfg.approvedBreakActive) {
                        recordGeofenceEvent(
                            cfg = cfg,
                            eventType = GeofenceEventType.APPROVED_BREAK_EXIT,
                            lat = location.latitude,
                            lng = location.longitude,
                            accuracy = acc,
                            distance = dist,
                            durationOutsideMinutes = 0L,
                            note = "Exited ${cfg.radiusMeters.toInt()}m zone during Approved Break (${dist.toInt()}m away). Alert suppressed."
                        )
                    } else if (now - lastExitAlertEpochMs >= EXIT_ALERT_COOLDOWN_MS) {
                        lastExitAlertEpochMs = now
                        recordGeofenceEvent(
                            cfg = cfg,
                            eventType = GeofenceEventType.UNAUTHORIZED_EXIT,
                            lat = location.latitude,
                            lng = location.longitude,
                            accuracy = acc,
                            distance = dist,
                            durationOutsideMinutes = 0L,
                            note = "Moved outside approved ${cfg.radiusMeters.toInt()}m service zone (${dist.toInt()}m away) without approved break."
                        )
                        incrementAttendanceCounter(cfg.attendanceId, "unauthorizedExitCount")
                        LocalNotificationDispatcher.showNotification(
                            context = applicationContext,
                            channelId = LocalNotificationDispatcher.CHANNEL_GEOFENCE_ALERTS,
                            title = "Outside 100m Duty Zone",
                            body = "You are ${dist.toInt()}m away from ${cfg.patientName}'s approved location. Return or request an Approved Break / Emergency Exit.",
                            dedupeKey = "nurse_exit_${cfg.attendanceId}"
                        )
                        notifyAdminMonitoringIssue(
                            cfg = cfg,
                            title = "Unauthorized Geofence Exit (${cfg.bookingCode})",
                            body = "${cfg.nurseName} moved ${dist.toInt()}m outside ${cfg.patientName}'s approved 100m zone without an approved break.",
                            dedupeKey = "admin_exit_${cfg.attendanceId}_${now / 300_000L}"
                        )
                    }
                }
            }

            DutyAttendancePolicyEngine.GeofenceStatus.INSIDE -> {
                if (isCurrentlyOutside) {
                    val outSince = outsideStartEpochMs ?: now
                    val outsideMinutes = ((now - outSince) / 60_000L).coerceAtLeast(1L)
                    isCurrentlyOutside = false
                    outsideStartEpochMs = null
                    recordGeofenceEvent(
                        cfg = cfg,
                        eventType = GeofenceEventType.RE_ENTRY,
                        lat = location.latitude,
                        lng = location.longitude,
                        accuracy = acc,
                        distance = dist,
                        durationOutsideMinutes = outsideMinutes,
                        note = "Re-entered approved ${cfg.radiusMeters.toInt()}m service zone after ${outsideMinutes}m outside."
                    )
                }
            }

            DutyAttendancePolicyEngine.GeofenceStatus.UNKNOWN_LOCATION -> {
                // Never treat unknown coordinates as confirmed exit
            }
        }

        _monitoringState.value = _monitoringState.value.copy(
            lastNurseLatitude = location.latitude,
            lastNurseLongitude = location.longitude,
            lastDistanceMeters = evaluation.distanceMeters,
            lastAccuracyMeters = acc,
            geofenceStatus = evaluation.status,
            gpsEnabled = true,
            permissionGranted = true,
            outsideSinceEpochMs = outsideStartEpochMs,
            lastUpdateEpochMs = now,
            statusNote = evaluation.detail
        )
    }

    private fun recordGeofenceEvent(
        cfg: ActiveSessionConfig,
        eventType: String,
        lat: Double?,
        lng: Double?,
        accuracy: Double,
        distance: Double,
        durationOutsideMinutes: Long,
        note: String
    ) {
        serviceScope.launch {
            runCatching {
                val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
                val payload = hashMapOf<String, Any?>(
                    "dutyAssignmentId" to cfg.dutyAssignmentId,
                    "attendanceId" to cfg.attendanceId,
                    "bookingId" to cfg.bookingId,
                    "bookingCode" to cfg.bookingCode,
                    "nurseUid" to cfg.nurseUid,
                    "nurseName" to cfg.nurseName,
                    "patientUid" to cfg.patientUid,
                    "patientName" to cfg.patientName,
                    "eventType" to eventType,
                    "latitude" to lat,
                    "longitude" to lng,
                    "accuracyMeters" to accuracy,
                    "distanceMeters" to distance,
                    "geofenceRadiusMeters" to cfg.radiusMeters,
                    "durationOutsideMinutes" to durationOutsideMinutes,
                    "duringApprovedBreak" to cfg.approvedBreakActive,
                    "note" to note,
                    "deviceEpochMs" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                db.collection("geofence_events").add(payload)
            }.onFailure { err ->
                Log.w(TAG, "Failed logging geofence event: ${err.message}")
            }
        }
    }

    private fun incrementAttendanceCounter(attendanceId: String, field: String) {
        if (attendanceId.isBlank()) return
        serviceScope.launch {
            runCatching {
                val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
                db.collection("attendance").document(attendanceId).update(
                    mapOf(
                        field to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
    }

    private fun notifyAdminMonitoringIssue(
        cfg: ActiveSessionConfig,
        title: String,
        body: String,
        dedupeKey: String
    ) {
        serviceScope.launch {
            runCatching {
                val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
                val docId = "alert_${dedupeKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(80)}"
                db.collection("notifications").document(docId).set(
                    mapOf(
                        "userId" to "ADMIN_BROADCAST",
                        "titleEn" to title,
                        "titleHi" to title,
                        "bodyEn" to body,
                        "bodyHi" to body,
                        "category" to "GEOFENCE",
                        "dedupeKey" to dedupeKey,
                        "relatedBookingId" to cfg.bookingId,
                        "relatedDutyId" to cfg.dutyAssignmentId,
                        "priority" to "HIGH",
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
    }

    private fun isLocationServiceEnabled(): Boolean {
        val lm = getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return runCatching {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    private fun buildForegroundNotification(title: String, text: String): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, LocalNotificationDispatcher.CHANNEL_ACTIVE_DUTY_SERVICE)
            .setSmallIcon(R.drawable.img_brand_logo)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pi)
            .build()
    }

    private fun stopMonitoringAndSelf() {
        gapWatchdogJob?.cancel()
        locationCallback?.let { runCatching { fusedClient.removeLocationUpdates(it) } }
        locationCallback = null
        currentConfig = null
        isCurrentlyOutside = false
        outsideStartEpochMs = null
        _monitoringState.value = ActiveDutyMonitoringState()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        gapWatchdogJob?.cancel()
        locationCallback?.let { runCatching { fusedClient.removeLocationUpdates(it) } }
        if (gpsReceiverRegistered) {
            runCatching { unregisterReceiver(gpsStatusReceiver) }
            gpsReceiverRegistered = false
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private data class ActiveSessionConfig(
        val dutyAssignmentId: String,
        val attendanceId: String,
        val bookingId: String,
        val bookingCode: String,
        val nurseUid: String,
        val nurseName: String,
        val patientUid: String,
        val patientName: String,
        val patientLatitude: Double,
        val patientLongitude: Double,
        val radiusMeters: Double,
        val approvedBreakActive: Boolean
    ) {
        companion object {
            fun fromIntent(intent: Intent): ActiveSessionConfig? {
                val attendanceId = intent.getStringExtra(EXTRA_ATTENDANCE_ID).orEmpty()
                val lat = intent.getDoubleExtra(EXTRA_PATIENT_LAT, Double.NaN)
                val lng = intent.getDoubleExtra(EXTRA_PATIENT_LNG, Double.NaN)
                if (attendanceId.isBlank() || lat.isNaN() || lng.isNaN()) return null
                return ActiveSessionConfig(
                    dutyAssignmentId = intent.getStringExtra(EXTRA_DUTY_ID).orEmpty(),
                    attendanceId = attendanceId,
                    bookingId = intent.getStringExtra(EXTRA_BOOKING_ID).orEmpty(),
                    bookingCode = intent.getStringExtra(EXTRA_BOOKING_CODE).orEmpty(),
                    nurseUid = intent.getStringExtra(EXTRA_NURSE_UID).orEmpty(),
                    nurseName = intent.getStringExtra(EXTRA_NURSE_NAME).orEmpty(),
                    patientUid = intent.getStringExtra(EXTRA_PATIENT_UID).orEmpty(),
                    patientName = intent.getStringExtra(EXTRA_PATIENT_NAME).orEmpty(),
                    patientLatitude = lat,
                    patientLongitude = lng,
                    radiusMeters = intent.getDoubleExtra(
                        EXTRA_RADIUS_METERS,
                        DutyAttendancePolicyEngine.DEFAULT_GEOFENCE_RADIUS_METERS
                    ),
                    approvedBreakActive = intent.getBooleanExtra(EXTRA_APPROVED_BREAK, false)
                )
            }
        }
    }

    companion object {
        private const val TAG = "ActiveDutyLocationSvc"
        private const val NOTIFICATION_ID = 4109
        private const val PREFS_NAME = "hhh_active_duty_session"
        private const val LOCATION_INTERVAL_MS = 30_000L
        private const val MIN_UPDATE_INTERVAL_MS = 15_000L
        private const val EXIT_ALERT_COOLDOWN_MS = 3 * 60 * 1000L
        private const val MONITORING_GAP_THRESHOLD_MS = 4 * 60 * 1000L
        private const val GAP_ALERT_COOLDOWN_MS = 10 * 60 * 1000L

        const val ACTION_START = "com.example.action.START_ACTIVE_DUTY"
        const val ACTION_STOP = "com.example.action.STOP_ACTIVE_DUTY"
        const val ACTION_UPDATE_BREAK = "com.example.action.UPDATE_BREAK_STATE"
        const val ACTION_UPDATE_CENTER = "com.example.action.UPDATE_GEOFENCE_CENTER"

        const val EXTRA_DUTY_ID = "duty_id"
        const val EXTRA_ATTENDANCE_ID = "attendance_id"
        const val EXTRA_BOOKING_ID = "booking_id"
        const val EXTRA_BOOKING_CODE = "booking_code"
        const val EXTRA_NURSE_UID = "nurse_uid"
        const val EXTRA_NURSE_NAME = "nurse_name"
        const val EXTRA_PATIENT_UID = "patient_uid"
        const val EXTRA_PATIENT_NAME = "patient_name"
        const val EXTRA_PATIENT_LAT = "patient_lat"
        const val EXTRA_PATIENT_LNG = "patient_lng"
        const val EXTRA_RADIUS_METERS = "radius_meters"
        const val EXTRA_APPROVED_BREAK = "approved_break"

        private val _monitoringState = MutableStateFlow(ActiveDutyMonitoringState())
        val monitoringState: StateFlow<ActiveDutyMonitoringState> = _monitoringState.asStateFlow()

        fun startMonitoring(
            context: Context,
            dutyAssignmentId: String,
            attendanceId: String,
            bookingId: String,
            bookingCode: String,
            nurseUid: String,
            nurseName: String,
            patientUid: String,
            patientName: String,
            patientLat: Double,
            patientLng: Double,
            radiusMeters: Double = DutyAttendancePolicyEngine.DEFAULT_GEOFENCE_RADIUS_METERS,
            approvedBreakActive: Boolean = false
        ) {
            val intent = Intent(context, ActiveDutyLocationService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_DUTY_ID, dutyAssignmentId)
                putExtra(EXTRA_ATTENDANCE_ID, attendanceId)
                putExtra(EXTRA_BOOKING_ID, bookingId)
                putExtra(EXTRA_BOOKING_CODE, bookingCode)
                putExtra(EXTRA_NURSE_UID, nurseUid)
                putExtra(EXTRA_NURSE_NAME, nurseName)
                putExtra(EXTRA_PATIENT_UID, patientUid)
                putExtra(EXTRA_PATIENT_NAME, patientName)
                putExtra(EXTRA_PATIENT_LAT, patientLat)
                putExtra(EXTRA_PATIENT_LNG, patientLng)
                putExtra(EXTRA_RADIUS_METERS, radiusMeters)
                putExtra(EXTRA_APPROVED_BREAK, approvedBreakActive)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun updateBreakState(context: Context, approvedBreakActive: Boolean) {
            if (!_monitoringState.value.isActive) return
            val intent = Intent(context, ActiveDutyLocationService::class.java).apply {
                action = ACTION_UPDATE_BREAK
                putExtra(EXTRA_APPROVED_BREAK, approvedBreakActive)
            }
            context.startService(intent)
        }

        fun updateGeofenceCenter(context: Context, lat: Double, lng: Double) {
            if (!_monitoringState.value.isActive) return
            val intent = Intent(context, ActiveDutyLocationService::class.java).apply {
                action = ACTION_UPDATE_CENTER
                putExtra(EXTRA_PATIENT_LAT, lat)
                putExtra(EXTRA_PATIENT_LNG, lng)
            }
            context.startService(intent)
        }

        fun stopMonitoring(context: Context) {
            val intent = Intent(context, ActiveDutyLocationService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }

        private fun saveSession(context: Context, cfg: ActiveSessionConfig) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean("active", true)
                .putString("dutyId", cfg.dutyAssignmentId)
                .putString("attendanceId", cfg.attendanceId)
                .putString("bookingId", cfg.bookingId)
                .putString("bookingCode", cfg.bookingCode)
                .putString("nurseUid", cfg.nurseUid)
                .putString("nurseName", cfg.nurseName)
                .putString("patientUid", cfg.patientUid)
                .putString("patientName", cfg.patientName)
                .putString("lat", cfg.patientLatitude.toString())
                .putString("lng", cfg.patientLongitude.toString())
                .putString("radius", cfg.radiusMeters.toString())
                .putBoolean("breakActive", cfg.approvedBreakActive)
                .apply()
        }

        private fun loadSavedSession(context: Context): ActiveSessionConfig? {
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!sp.getBoolean("active", false)) return null
            val attendanceId = sp.getString("attendanceId", "").orEmpty()
            val lat = sp.getString("lat", null)?.toDoubleOrNull() ?: return null
            val lng = sp.getString("lng", null)?.toDoubleOrNull() ?: return null
            if (attendanceId.isBlank()) return null
            return ActiveSessionConfig(
                dutyAssignmentId = sp.getString("dutyId", "").orEmpty(),
                attendanceId = attendanceId,
                bookingId = sp.getString("bookingId", "").orEmpty(),
                bookingCode = sp.getString("bookingCode", "").orEmpty(),
                nurseUid = sp.getString("nurseUid", "").orEmpty(),
                nurseName = sp.getString("nurseName", "").orEmpty(),
                patientUid = sp.getString("patientUid", "").orEmpty(),
                patientName = sp.getString("patientName", "").orEmpty(),
                patientLatitude = lat,
                patientLongitude = lng,
                radiusMeters = sp.getString("radius", null)?.toDoubleOrNull()
                    ?: DutyAttendancePolicyEngine.DEFAULT_GEOFENCE_RADIUS_METERS,
                approvedBreakActive = sp.getBoolean("breakActive", false)
            )
        }

        private fun clearSavedSession(context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        }
    }
}
