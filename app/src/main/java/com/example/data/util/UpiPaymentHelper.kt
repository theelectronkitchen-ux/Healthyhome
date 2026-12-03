package com.example.data.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.Locale

data class InstalledUpiApp(
    val packageName: String,
    val appName: String,
    val iconBitmap: ImageBitmap?,
    val priority: Int
)

data class UpiPaymentResponse(
    val status: String, // SUCCESS, SUBMITTED, FAILURE, CANCELLED, UNKNOWN
    val txnId: String,
    val approvalRefNo: String,
    val responseCode: String,
    val rawResponse: String
) {
    val bestReference: String
        get() = approvalRefNo.ifBlank { txnId }
}

object UpiPaymentHelper {

    private val popularPackagePriority = mapOf(
        "com.google.android.apps.nbu.paisa.user" to 1, // Google Pay
        "com.phonepe.app" to 2,                        // PhonePe
        "net.one97.paytm" to 3,                        // Paytm
        "in.org.npci.upiapp" to 4,                     // BHIM
        "in.amazon.mShop.android.shopping" to 5,       // Amazon Pay
        "com.dreamplug.androidapp" to 6,               // CRED
        "com.whatsapp" to 7,                           // WhatsApp Pay
        "com.naviapp" to 8,                            // Navi UPI
        "com.csam.icici.bank.imobile" to 9,            // iMobile Pay
        "com.sbi.upi" to 10,                           // BHIM SBI Pay
        "com.hdfcbank.payzapp" to 11,                  // PayZapp
        "com.mobikwik_new" to 12,                      // MobiKwik
        "com.freecharge.android" to 13                 // Freecharge
    )

    fun buildUpiPaymentUri(
        upiId: String,
        payeeName: String,
        amountInr: Long,
        transactionNote: String,
        transactionRef: String
    ): Uri {
        val builder = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", upiId.trim())
            .appendQueryParameter("pn", payeeName.trim().ifBlank { "Healthy Home Healthcare" })
            .appendQueryParameter("tn", transactionNote.trim().take(60))
            .appendQueryParameter("cu", "INR")
        if (transactionRef.isNotBlank()) {
            builder.appendQueryParameter("tr", transactionRef.trim().take(35))
        }
        if (amountInr > 0L) {
            builder.appendQueryParameter("am", String.format(Locale.US, "%.2f", amountInr.toDouble()))
        }
        return builder.build()
    }

    fun buildDirectUpiIntent(upiUri: Uri, packageName: String? = null): Intent {
        return Intent(Intent.ACTION_VIEW, upiUri).apply {
            if (!packageName.isNullOrBlank()) {
                setPackage(packageName)
            }
        }
    }

    fun discoverInstalledUpiApps(context: Context): List<InstalledUpiApp> {
        val pm = context.packageManager
        val probeIntent = Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"))
        val resolved = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    probeIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(probeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val seenPackages = LinkedHashSet<String>()
        val results = mutableListOf<InstalledUpiApp>()

        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (!seenPackages.add(pkg)) continue
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            val icon = runCatching { drawableToImageBitmap(info.loadIcon(pm)) }.getOrNull()
            val priority = popularPackagePriority[pkg] ?: 100
            results += InstalledUpiApp(
                packageName = pkg,
                appName = label,
                iconBitmap = icon,
                priority = priority
            )
        }

        return results.sortedWith(compareBy<InstalledUpiApp> { it.priority }.thenBy { it.appName.lowercase(Locale.US) })
    }

    fun parseUpiResponseString(rawResponse: String?): UpiPaymentResponse {
        val cleaned = rawResponse?.trim().orEmpty()
        if (cleaned.isBlank()) {
            return UpiPaymentResponse(
                status = "CANCELLED",
                txnId = "",
                approvalRefNo = "",
                responseCode = "",
                rawResponse = ""
            )
        }

        val params = mutableMapOf<String, String>()
        cleaned.split("&").forEach { pair ->
            val parts = pair.split("=", limit = 2)
            if (parts.size == 2) {
                params[parts[0].trim().lowercase(Locale.US)] = parts[1].trim()
            }
        }

        val rawStatus = (params["status"] ?: "").uppercase(Locale.US)
        val normalizedStatus = when {
            rawStatus == "SUCCESS" -> "SUCCESS"
            rawStatus == "SUBMITTED" || rawStatus == "PENDING" -> "SUBMITTED"
            rawStatus == "FAILURE" || rawStatus == "FAILED" -> "FAILURE"
            else -> "UNKNOWN"
        }

        return UpiPaymentResponse(
            status = normalizedStatus,
            txnId = params["txnid"].orEmpty(),
            approvalRefNo = params["approvalrefno"] ?: params["txnref"].orEmpty(),
            responseCode = params["responsecode"].orEmpty(),
            rawResponse = cleaned
        )
    }

    fun parseActivityResult(data: Intent?): UpiPaymentResponse {
        val raw = data?.getStringExtra("response")
            ?: data?.getStringExtra("Status")
            ?: ""
        return parseUpiResponseString(raw)
    }

    private fun drawableToImageBitmap(drawable: Drawable?): ImageBitmap? {
        if (drawable == null) return null
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap.asImageBitmap()
        }
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
        val bitmap = Bitmap.createBitmap(width.coerceAtMost(128), height.coerceAtMost(128), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
