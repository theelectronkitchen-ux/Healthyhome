package com.example.data.util

import android.app.Activity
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
import java.net.URLDecoder
import java.util.Locale

enum class UpiOutcomeStatus {
    SUCCESS,
    PENDING,
    FAILURE,
    CANCELLED,
    UNKNOWN
}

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
    val rawResponse: String,
    val outcomeStatus: UpiOutcomeStatus = when (status.uppercase(Locale.US)) {
        "SUCCESS" -> UpiOutcomeStatus.SUCCESS
        "SUBMITTED", "PENDING" -> UpiOutcomeStatus.PENDING
        "FAILURE", "FAILED" -> UpiOutcomeStatus.FAILURE
        "CANCELLED", "CANCELED" -> UpiOutcomeStatus.CANCELLED
        else -> UpiOutcomeStatus.UNKNOWN
    }
) {
    val bestReference: String
        get() = approvalRefNo.ifBlank { txnId }
}

object UpiPaymentHelper {

    private val vpaRegex = Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z0-9]{2,32}$")
    private val safeTextRegex = Regex("[^a-zA-Z0-9 ]")
    private val alphanumericRegex = Regex("[^a-zA-Z0-9]")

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

    fun isValidUpiVpa(vpa: String): Boolean = vpaRegex.matches(vpa.trim())

    fun sanitizePayeeName(payeeName: String): String {
        return payeeName
            .replace(safeTextRegex, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(50)
            .ifBlank { "Healthy Home Healthcare" }
    }

    fun sanitizeTransactionNote(note: String): String {
        return note
            .replace(safeTextRegex, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(50)
            .ifBlank { "Healthy Home Healthcare" }
    }

    /**
     * Generates a clean, NPCI-safe alphanumeric transaction reference (`tr`, <= 35 chars)
     * that is unique per payment attempt so UPI apps do not reject retries as duplicate `tr`.
     */
    fun generateAttemptTransactionRef(
        bookingCode: String,
        timestampMs: Long = System.currentTimeMillis()
    ): String {
        val base = bookingCode.replace(alphanumericRegex, "").uppercase(Locale.US).take(18).ifBlank { "HHHPAY" }
        val suffix = (timestampMs % 10_000_000L).toString().padStart(7, '0')
        return "${base}T$suffix".take(35)
    }

    fun sanitizeTransactionRef(transactionRef: String): String {
        return transactionRef.replace(alphanumericRegex, "").uppercase(Locale.US).take(35)
    }

    fun formatAmountInr(amountInr: Long): String {
        return String.format(Locale.US, "%.2f", amountInr.toDouble())
    }

    /**
     * Validates patient payment proof before submission.
     * For UPI, allows either a valid UTR / transaction reference (6+ alphanumeric chars)
     * OR an attached payment screenshot (or both) so patients are never blocked when a UTR is hard to locate.
     */
    fun validatePaymentProofInput(
        paymentMethod: String,
        upiReference: String,
        hasScreenshot: Boolean
    ): String? {
        if (!paymentMethod.equals("UPI", ignoreCase = true)) {
            return null
        }
        val cleanRef = upiReference.trim()
        val alnumLen = cleanRef.count { it.isLetterOrDigit() }
        val hasValidUtr = alnumLen >= 6
        if (!hasValidUtr && !hasScreenshot) {
            return if (cleanRef.isNotBlank()) {
                "Enter a valid UPI UTR / Reference (at least 6 characters) or attach your payment screenshot."
            } else {
                "Enter your 12-digit UPI UTR number OR attach a payment screenshot to submit."
            }
        }
        return null
    }

    fun buildUpiPaymentUri(
        upiId: String,
        payeeName: String,
        amountInr: Long,
        transactionNote: String,
        transactionRef: String
    ): Uri {
        val cleanVpa = upiId.trim()
        val cleanPayeeName = sanitizePayeeName(payeeName)
        val cleanNote = sanitizeTransactionNote(transactionNote)
        val cleanRef = sanitizeTransactionRef(transactionRef)

        val builder = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", cleanVpa)
            .appendQueryParameter("pn", cleanPayeeName)
            .appendQueryParameter("tn", cleanNote)
            .appendQueryParameter("cu", "INR")

        if (cleanRef.isNotBlank()) {
            builder.appendQueryParameter("tr", cleanRef)
        }
        if (amountInr > 0L) {
            builder.appendQueryParameter("am", formatAmountInr(amountInr))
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
                rawResponse = "",
                outcomeStatus = UpiOutcomeStatus.CANCELLED
            )
        }

        val params = mutableMapOf<String, String>()
        if (cleaned.contains("=")) {
            cleaned.split("&").forEach { pair ->
                val parts = pair.split("=", limit = 2)
                if (parts.size == 2) {
                    val key = parts[0].trim().lowercase(Locale.US)
                    val decoded = runCatching { URLDecoder.decode(parts[1].trim(), "UTF-8") }
                        .getOrDefault(parts[1].trim())
                    params[key] = decoded
                }
            }
        } else {
            // Some UPI apps return a bare status word (e.g., "SUCCESS" or "FAILURE")
            params["status"] = cleaned
        }

        val rawStatus = (params["status"] ?: params["txnstatus"] ?: "").uppercase(Locale.US)
        val responseCode = (params["responsecode"] ?: params["respcode"] ?: "").trim()
        val txnId = (params["txnid"] ?: "").trim().takeIf { !it.equals("null", ignoreCase = true) }.orEmpty()
        val approvalRef = (params["approvalrefno"] ?: params["txnref"] ?: "")
            .trim()
            .takeIf { !it.equals("null", ignoreCase = true) }
            .orEmpty()

        val outcome = when {
            rawStatus == "SUCCESS" || rawStatus == "SUCCEEDED" -> {
                if (responseCode.isNotBlank() && responseCode != "00" && responseCode != "0") {
                    UpiOutcomeStatus.FAILURE
                } else {
                    UpiOutcomeStatus.SUCCESS
                }
            }
            rawStatus == "SUBMITTED" || rawStatus == "PENDING" || rawStatus == "IN_PROGRESS" -> UpiOutcomeStatus.PENDING
            rawStatus == "FAILURE" || rawStatus == "FAILED" || rawStatus == "DECLINED" -> UpiOutcomeStatus.FAILURE
            rawStatus.contains("CANCEL") || rawStatus == "ABORTED" -> UpiOutcomeStatus.CANCELLED
            responseCode.isNotBlank() && responseCode != "00" && responseCode != "0" -> UpiOutcomeStatus.FAILURE
            else -> UpiOutcomeStatus.UNKNOWN
        }

        val legacyStatus = when (outcome) {
            UpiOutcomeStatus.SUCCESS -> "SUCCESS"
            UpiOutcomeStatus.PENDING -> "SUBMITTED"
            UpiOutcomeStatus.FAILURE -> "FAILURE"
            UpiOutcomeStatus.CANCELLED -> "CANCELLED"
            UpiOutcomeStatus.UNKNOWN -> "UNKNOWN"
        }

        return UpiPaymentResponse(
            status = legacyStatus,
            txnId = txnId,
            approvalRefNo = approvalRef,
            responseCode = responseCode,
            rawResponse = cleaned,
            outcomeStatus = outcome
        )
    }

    fun parseActivityResult(data: Intent?): UpiPaymentResponse {
        return parseActivityResult(resultCode = Activity.RESULT_OK, data = data)
    }

    fun parseActivityResult(resultCode: Int, data: Intent?): UpiPaymentResponse {
        val rawExtra = data?.getStringExtra("response")?.trim().orEmpty()
        if (rawExtra.isNotBlank()) {
            return parseUpiResponseString(rawExtra)
        }

        // Some UPI apps send individual intent extras instead of a combined "response" query string
        val statusExtra = data?.getStringExtra("Status")
            ?: data?.getStringExtra("status")
            ?: ""
        val txnIdExtra = data?.getStringExtra("txnId")
            ?: data?.getStringExtra("txnid")
            ?: ""
        val approvalExtra = data?.getStringExtra("ApprovalRefNo")
            ?: data?.getStringExtra("approvalRefNo")
            ?: data?.getStringExtra("txnRef")
            ?: ""
        val respCodeExtra = data?.getStringExtra("responseCode")
            ?: data?.getStringExtra("responsecode")
            ?: ""

        if (statusExtra.isNotBlank() || txnIdExtra.isNotBlank() || approvalExtra.isNotBlank() || respCodeExtra.isNotBlank()) {
            val synthesized = buildList {
                if (statusExtra.isNotBlank()) add("Status=$statusExtra")
                if (txnIdExtra.isNotBlank()) add("txnId=$txnIdExtra")
                if (approvalExtra.isNotBlank()) add("ApprovalRefNo=$approvalExtra")
                if (respCodeExtra.isNotBlank()) add("responseCode=$respCodeExtra")
            }.joinToString("&")
            return parseUpiResponseString(synthesized)
        }

        if (resultCode == Activity.RESULT_CANCELED) {
            return UpiPaymentResponse(
                status = "CANCELLED",
                txnId = "",
                approvalRefNo = "",
                responseCode = "",
                rawResponse = "",
                outcomeStatus = UpiOutcomeStatus.CANCELLED
            )
        }

        return UpiPaymentResponse(
            status = "UNKNOWN",
            txnId = "",
            approvalRefNo = "",
            responseCode = "",
            rawResponse = "",
            outcomeStatus = UpiOutcomeStatus.UNKNOWN
        )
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
