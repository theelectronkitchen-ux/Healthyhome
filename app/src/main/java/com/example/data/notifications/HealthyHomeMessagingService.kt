package com.example.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

object LocalNotificationDispatcher {
    const val CHANNEL_DUTY_ALERTS = "hhh_duty_alerts"
    const val CHANNEL_GEOFENCE_ALERTS = "hhh_geofence_alerts"
    const val CHANNEL_BOOKING_UPDATES = "hhh_booking_updates"
    const val CHANNEL_PAYROLL_UPDATES = "hhh_payroll_updates"
    const val CHANNEL_ACTIVE_DUTY_SERVICE = "hhh_active_duty_service"

    private val recentDedupeTimestamps = ConcurrentHashMap<String, Long>()
    private const val DEDUPE_WINDOW_MS = 3 * 60 * 1000L // 3 minutes

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val channels = listOf(
            NotificationChannel(
                CHANNEL_ACTIVE_DUTY_SERVICE,
                "Active Duty GPS Monitoring",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Persistent status while a nurse is checked in for active duty."
            },
            NotificationChannel(
                CHANNEL_GEOFENCE_ALERTS,
                "Geofence & Emergency Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for unauthorized geofence exits, GPS interruptions, and emergencies."
            },
            NotificationChannel(
                CHANNEL_DUTY_ALERTS,
                "Duty Assignments & Attendance",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Duty assignments, check-in/out updates, break and correction decisions."
            },
            NotificationChannel(
                CHANNEL_BOOKING_UPDATES,
                "Booking & Location Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Booking approvals, nurse assignment, and service location updates."
            },
            NotificationChannel(
                CHANNEL_PAYROLL_UPDATES,
                "Salary & Payroll Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Salary approvals, payments, and monthly salary slip availability."
            }
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun showNotification(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        dedupeKey: String = ""
    ) {
        ensureChannels(context)

        if (dedupeKey.isNotBlank()) {
            val now = System.currentTimeMillis()
            val last = recentDedupeTimestamps[dedupeKey] ?: 0L
            if (now - last < DEDUPE_WINDOW_MS) return
            recentDedupeTimestamps[dedupeKey] = now
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            (dedupeKey.ifBlank { title }).hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priority = if (channelId == CHANNEL_GEOFENCE_ALERTS) {
            NotificationCompat.PRIORITY_HIGH
        } else {
            NotificationCompat.PRIORITY_DEFAULT
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.img_brand_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(priority)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify((dedupeKey.ifBlank { "$title|$body" }).hashCode(), notification)
        }
    }

    suspend fun syncCurrentFcmToken(context: Context, role: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNullOrBlank()) return
            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            db.collection("device_tokens").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "role" to role,
                    "token" to token,
                    "platform" to "ANDROID",
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }.onFailure { err ->
            Log.w("FcmTokenSync", "Could not sync FCM token: ${err.message}")
        }
    }
}

class HealthyHomeMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        runCatching {
            val dbId = getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
                .collection("device_tokens")
                .document(uid)
                .set(
                    mapOf(
                        "userId" to uid,
                        "token" to token,
                        "platform" to "ANDROID",
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: return
        val category = message.data["category"].orEmpty().uppercase()
        val dedupeKey = message.data["dedupeKey"].orEmpty()

        val channel = when (category) {
            "GEOFENCE", "EMERGENCY", "GPS" -> LocalNotificationDispatcher.CHANNEL_GEOFENCE_ALERTS
            "PAYROLL", "SALARY" -> LocalNotificationDispatcher.CHANNEL_PAYROLL_UPDATES
            "BOOKING", "LOCATION" -> LocalNotificationDispatcher.CHANNEL_BOOKING_UPDATES
            else -> LocalNotificationDispatcher.CHANNEL_DUTY_ALERTS
        }

        LocalNotificationDispatcher.showNotification(
            context = applicationContext,
            channelId = channel,
            title = title,
            body = body,
            dedupeKey = dedupeKey
        )
    }
}
