package com.example.data.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.CompanyDefaults
import com.example.data.model.CompanySettings
import com.example.data.model.ServiceBooking
import com.example.data.model.ServicePricingEngine
import com.example.data.model.ServicePricingModel
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InvoicePricingSnapshot(
    val originalServiceAmount: Long,
    val discountAmount: Long,
    val discountCouponCode: String,
    val taxableAmount: Long,
    val showGstRow: Boolean,
    val gstRatePercent: Double,
    val gstAmount: Long,
    val additionalCharges: Long,
    val travelChargesIncluded: Boolean,
    val finalPayableAmount: Long,
    val pricingModel: ServicePricingModel?,
    val unitPrice: Long,
    val quantity: Long,
    val pricingVersion: Long
)

data class SavedInvoicePdf(
    val fileName: String,
    val uri: Uri,
    val displayLocation: String
)

/**
 * Pure deterministic formatting and pricing-snapshot extraction for healthcare invoices.
 * Always preserves historical amounts stored on the booking record and never marks
 * unverified payments as PAID.
 */
object InvoicePdfFormatter {

    fun buildInvoiceNumber(booking: ServiceBooking): String {
        val raw = booking.bookingCode
            .ifBlank { booking.id.take(10) }
            .ifBlank { "BOOKING" }
            .trim()
            .uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9-]"), "")
        return if (raw.startsWith("INV-")) raw else "INV-$raw"
    }

    fun buildInvoiceFileName(booking: ServiceBooking): String {
        val safeCode = booking.bookingCode
            .ifBlank { booking.id.take(10) }
            .ifBlank { "Booking" }
            .trim()
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return "HealthyHome_Invoice_${safeCode}.pdf"
    }

    fun isVerifiedPaid(booking: ServiceBooking): Boolean =
        booking.paymentStatus.trim().equals("PAID", ignoreCase = true)

    fun resolveInvoiceTitle(booking: ServiceBooking): String =
        if (isVerifiedPaid(booking)) "TAX INVOICE / RECEIPT" else "PROFORMA INVOICE"

    fun resolvePaymentStatusDisplay(paymentStatus: String): String =
        when (paymentStatus.trim().uppercase(Locale.US)) {
            "PAID" -> "PAID (VERIFIED)"
            "PENDING_VERIFICATION" -> "PENDING VERIFICATION (NOT PAID)"
            "PARTIALLY_PAID" -> "PARTIALLY PAID"
            "REFUNDED" -> "REFUNDED"
            else -> "UNPAID"
        }

    fun extractHistoricalPricing(booking: ServiceBooking): InvoicePricingSnapshot {
        val hasSnapshot = booking.pricingVersion > 0L
        val originalAmount = if (hasSnapshot && booking.originalServiceAmount > 0L) {
            booking.originalServiceAmount
        } else {
            booking.serviceAmount.coerceAtLeast(0L)
        }
        val discountAmount = booking.discount.coerceAtLeast(0L)
        val taxableAmount = if (hasSnapshot && booking.taxableAmount >= 0L) {
            booking.taxableAmount
        } else {
            (originalAmount - discountAmount).coerceAtLeast(0L)
        }
        val showGst = booking.gstApplicable && (booking.gstRatePercent > 0.0 || booking.gstAmount > 0L)
        val modelObj = if (booking.pricingModel.isNotBlank() && booking.quantity > 0L) {
            ServicePricingModel.fromCode(booking.pricingModel)
        } else {
            null
        }
        return InvoicePricingSnapshot(
            originalServiceAmount = originalAmount,
            discountAmount = discountAmount,
            discountCouponCode = booking.discountCouponCode.trim(),
            taxableAmount = taxableAmount,
            showGstRow = showGst,
            gstRatePercent = if (showGst) booking.gstRatePercent else 0.0,
            gstAmount = if (showGst) booking.gstAmount.coerceAtLeast(0L) else 0L,
            additionalCharges = booking.additionalCharges.coerceAtLeast(0L),
            travelChargesIncluded = booking.travelChargesIncluded,
            finalPayableAmount = booking.finalAmount.coerceAtLeast(0L),
            pricingModel = modelObj,
            unitPrice = booking.unitPrice.coerceAtLeast(0L),
            quantity = booking.quantity.coerceAtLeast(0L),
            pricingVersion = booking.pricingVersion.coerceAtLeast(0L)
        )
    }

    fun formatInr(amount: Long): String {
        val formatter = NumberFormat.getIntegerInstance(Locale("en", "IN"))
        return "Rs. ${formatter.format(amount)}"
    }
}

/**
 * Generates clean A4 (595x842 pt) healthcare invoices using Android's native PdfDocument API
 * with zero storage permissions (MediaStore Downloads on API 29+, app external docs on API 24-28),
 * native Share sheet via FileProvider, and Android PrintManager support.
 */
object InvoicePdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)

    // Official Healthy Home Healthcare brand colors
    private val BRAND_BLUE = Color.parseColor("#0876C9")
    private val BRAND_PINK = Color.parseColor("#E60073")
    private val TEXT_DARK = Color.parseColor("#172B43")
    private val TEXT_MUTED = Color.parseColor("#5A6B7F")
    private val SURFACE_LIGHT = Color.parseColor("#F4F8FC")
    private val BORDER_LIGHT = Color.parseColor("#D5E1EE")
    private val STATUS_PAID_BG = Color.parseColor("#E3F7EC")
    private val STATUS_PAID_FG = Color.parseColor("#0E7A43")
    private val STATUS_PENDING_BG = Color.parseColor("#FFF4DE")
    private val STATUS_PENDING_FG = Color.parseColor("#9A5B00")
    private val STATUS_UNPAID_BG = Color.parseColor("#FDECEC")
    private val STATUS_UNPAID_FG = Color.parseColor("#B3261E")

    suspend fun generateInvoicePdfBytes(
        context: Context,
        booking: ServiceBooking,
        companySettings: CompanySettings,
        generatedAt: Date = Date()
    ): ByteArray = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            drawA4InvoicePage(
                context = context,
                canvas = canvas,
                booking = booking,
                companySettings = companySettings,
                generatedAt = generatedAt
            )

            document.finishPage(page)
            val out = ByteArrayOutputStream()
            document.writeTo(out)
            out.toByteArray()
        } finally {
            document.close()
        }
    }

    suspend fun downloadInvoicePdf(
        context: Context,
        booking: ServiceBooking,
        companySettings: CompanySettings
    ): Result<SavedInvoicePdf> = withContext(Dispatchers.IO) {
        try {
            val bytes = generateInvoicePdfBytes(context, booking, companySettings)
            val fileName = InvoicePdfFormatter.buildInvoiceFileName(booking)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/HealthyHome")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to create PDF in Downloads folder."))

                try {
                    resolver.openOutputStream(uri)?.use { stream ->
                        stream.write(bytes)
                        stream.flush()
                    } ?: throw IllegalStateException("Unable to write PDF file stream.")

                    val completeValues = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    resolver.update(uri, completeValues, null, null)
                } catch (e: Exception) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw e
                }

                Result.success(
                    SavedInvoicePdf(
                        fileName = fileName,
                        uri = uri,
                        displayLocation = "Downloads/HealthyHome/$fileName"
                    )
                )
            } else {
                val targetDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir, "invoices").apply {
                    mkdirs()
                }
                val outFile = File(targetDir, fileName)
                FileOutputStream(outFile).use { it.write(bytes) }
                val shareFile = writeCacheShareFile(context, fileName, bytes)
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
                Result.success(
                    SavedInvoicePdf(
                        fileName = fileName,
                        uri = uri,
                        displayLocation = outFile.name
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to save Invoice PDF.", e))
        }
    }

    suspend fun createShareablePdfUri(
        context: Context,
        booking: ServiceBooking,
        companySettings: CompanySettings
    ): Result<Pair<Uri, String>> = withContext(Dispatchers.IO) {
        try {
            val bytes = generateInvoicePdfBytes(context, booking, companySettings)
            val fileName = InvoicePdfFormatter.buildInvoiceFileName(booking)
            val file = writeCacheShareFile(context, fileName, bytes)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            Result.success(uri to fileName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to prepare Invoice PDF.", e))
        }
    }

    fun buildShareIntent(pdfUri: Uri, booking: ServiceBooking): Intent {
        val invoiceNo = InvoicePdfFormatter.buildInvoiceNumber(booking)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdfUri)
            putExtra(Intent.EXTRA_SUBJECT, "Healthy Home Healthcare Invoice $invoiceNo")
            putExtra(
                Intent.EXTRA_TEXT,
                "Invoice $invoiceNo for booking ${booking.bookingCode} (${booking.serviceName}) — ${InvoicePdfFormatter.resolvePaymentStatusDisplay(booking.paymentStatus)}."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share Invoice PDF")
    }

    fun buildViewPdfIntent(pdfUri: Uri): Intent {
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(pdfUri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    suspend fun startPrintJob(
        context: Context,
        booking: ServiceBooking,
        companySettings: CompanySettings
    ): Result<Unit> {
        return try {
            val bytes = generateInvoicePdfBytes(context, booking, companySettings)
            val fileName = InvoicePdfFormatter.buildInvoiceFileName(booking)
            val invoiceNo = InvoicePdfFormatter.buildInvoiceNumber(booking)
            withContext(Dispatchers.Main) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    ?: return@withContext Result.failure(IllegalStateException("Print service is unavailable on this device."))

                val adapter = object : PrintDocumentAdapter() {
                    override fun onLayout(
                        oldAttributes: PrintAttributes?,
                        newAttributes: PrintAttributes,
                        cancellationSignal: CancellationSignal?,
                        callback: LayoutResultCallback,
                        extras: Bundle?
                    ) {
                        if (cancellationSignal?.isCanceled == true) {
                            callback.onLayoutCancelled()
                            return
                        }
                        val info = PrintDocumentInfo.Builder(fileName)
                            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                            .setPageCount(1)
                            .build()
                        callback.onLayoutFinished(info, true)
                    }

                    override fun onWrite(
                        pages: Array<out PageRange>,
                        destination: ParcelFileDescriptor,
                        cancellationSignal: CancellationSignal?,
                        callback: WriteResultCallback
                    ) {
                        try {
                            FileOutputStream(destination.fileDescriptor).use { out ->
                                out.write(bytes)
                                out.flush()
                            }
                            if (cancellationSignal?.isCanceled == true) {
                                callback.onWriteCancelled()
                            } else {
                                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                            }
                        } catch (e: Exception) {
                            callback.onWriteFailed(e.localizedMessage ?: "Failed to print invoice PDF")
                        }
                    }
                }

                val attrs = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                printManager.print("HealthyHome_$invoiceNo", adapter, attrs)
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to start print preview.", e))
        }
    }

    private fun writeCacheShareFile(context: Context, fileName: String, bytes: ByteArray): File {
        val dir = File(context.cacheDir, "documents/invoices").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        return file
    }

    private fun drawA4InvoicePage(
        context: Context,
        canvas: Canvas,
        booking: ServiceBooking,
        companySettings: CompanySettings,
        generatedAt: Date
    ) {
        val companyName = companySettings.companyName.ifBlank { CompanyDefaults.NAME }
        val tagline = companySettings.tagline.ifBlank { CompanyDefaults.TAGLINE }
        val address = companySettings.address.ifBlank { CompanyDefaults.ADDRESS }
        val phone = companySettings.phone.ifBlank { CompanyDefaults.PHONE }
        val email = companySettings.email.ifBlank { CompanyDefaults.EMAIL }
        val website = companySettings.website.ifBlank { CompanyDefaults.WEBSITE }

        val invoiceNo = InvoicePdfFormatter.buildInvoiceNumber(booking)
        val invoiceTitle = InvoicePdfFormatter.resolveInvoiceTitle(booking)
        val paymentStatusLabel = InvoicePdfFormatter.resolvePaymentStatusDisplay(booking.paymentStatus)
        val pricing = InvoicePdfFormatter.extractHistoricalPricing(booking)

        val generatedDateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(generatedAt)
        val bookedDateStr = booking.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(it)
        } ?: booking.startDate.ifBlank { "-" }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = BORDER_LIGHT
        }

        // White page background
        canvas.drawColor(Color.WHITE)

        // Top dual-tone brand ribbon (Royal Blue + Magenta Pink)
        fillPaint.color = BRAND_BLUE
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 10f, fillPaint)
        fillPaint.color = BRAND_PINK
        canvas.drawRect(0f, 10f, PAGE_WIDTH.toFloat(), 14f, fillPaint)

        var y = 34f

        // --- HEADER: LOGO + COMPANY DETAILS (LEFT) & INVOICE TITLE/META (RIGHT) ---
        val logoSize = 62f
        val logoRect = RectF(MARGIN_X, y, MARGIN_X + logoSize, y + logoSize)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(logoRect, 10f, 10f, fillPaint)
        canvas.drawRoundRect(logoRect, 10f, 10f, strokePaint)

        val logoBitmap = decodeScaledLogo(context, 160)
        if (logoBitmap != null) {
            val inset = 4f
            val dst = fitInsideRect(logoBitmap.width, logoBitmap.height, RectF(logoRect.left + inset, logoRect.top + inset, logoRect.right - inset, logoRect.bottom - inset))
            canvas.drawBitmap(logoBitmap, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            logoBitmap.recycle()
        }

        val companyTextX = MARGIN_X + logoSize + 12f
        val companyMaxWidth = 250f
        val companyNamePaint = textPaint(15f, BRAND_BLUE, bold = true)
        val taglinePaint = textPaint(9f, BRAND_PINK, bold = true)
        val metaSmallPaint = textPaint(8.5f, TEXT_MUTED, bold = false)
        val metaValuePaint = textPaint(9.5f, TEXT_DARK, bold = true)

        var leftY = y + 14f
        canvas.drawText(companyName, companyTextX, leftY, companyNamePaint)
        leftY += 13f
        canvas.drawText(tagline, companyTextX, leftY, taglinePaint)
        leftY += 13f
        for (line in wrapText(address, metaSmallPaint, companyMaxWidth).take(2)) {
            canvas.drawText(line, companyTextX, leftY, metaSmallPaint)
            leftY += 11f
        }
        canvas.drawText("Phone: $phone  |  Email: $email", companyTextX, leftY, metaSmallPaint)
        leftY += 11f
        if (website.isNotBlank()) {
            canvas.drawText(website, companyTextX, leftY, metaSmallPaint)
            leftY += 11f
        }

        // Right-aligned Invoice Metadata Block
        val rightEdge = PAGE_WIDTH - MARGIN_X
        val titleRightPaint = textPaint(13.5f, TEXT_DARK, bold = true, align = Paint.Align.RIGHT)
        val metaRightLabelPaint = textPaint(8.5f, TEXT_MUTED, bold = false, align = Paint.Align.RIGHT)
        val metaRightValuePaint = textPaint(9.5f, TEXT_DARK, bold = true, align = Paint.Align.RIGHT)

        var rightY = y + 14f
        canvas.drawText(invoiceTitle, rightEdge, rightY, titleRightPaint)
        rightY += 15f
        canvas.drawText("Invoice No: $invoiceNo", rightEdge, rightY, metaRightValuePaint)
        rightY += 12f
        canvas.drawText("Generated: $generatedDateStr", rightEdge, rightY, metaRightLabelPaint)
        rightY += 12f
        canvas.drawText("Booking ID: ${booking.bookingCode.ifBlank { booking.id }}", rightEdge, rightY, metaRightValuePaint)
        rightY += 16f

        // Truthful Payment Status Badge Pill
        val (badgeBg, badgeFg) = when (booking.paymentStatus.trim().uppercase(Locale.US)) {
            "PAID" -> STATUS_PAID_BG to STATUS_PAID_FG
            "PENDING_VERIFICATION", "PARTIALLY_PAID" -> STATUS_PENDING_BG to STATUS_PENDING_FG
            else -> STATUS_UNPAID_BG to STATUS_UNPAID_FG
        }
        val badgeTextPaint = textPaint(8.5f, badgeFg, bold = true)
        val badgeTextWidth = badgeTextPaint.measureText(paymentStatusLabel)
        val badgeRect = RectF(rightEdge - badgeTextWidth - 18f, rightY - 11f, rightEdge, rightY + 6f)
        fillPaint.color = badgeBg
        canvas.drawRoundRect(badgeRect, 8f, 8f, fillPaint)
        canvas.drawText(paymentStatusLabel, badgeRect.left + 9f, rightY + 1f, badgeTextPaint)

        y = maxOf(leftY, rightY + 12f) + 10f

        // Section divider
        canvas.drawLine(MARGIN_X, y, rightEdge, y, strokePaint)
        y += 14f

        // --- TWO-COLUMN INFO CARDS: PATIENT DETAILS & SERVICE SCHEDULE ---
        val colGap = 14f
        val colWidth = (CONTENT_WIDTH - colGap) / 2f
        val leftColX = MARGIN_X
        val rightColX = MARGIN_X + colWidth + colGap

        val bodyPaint = textPaint(9f, TEXT_DARK, bold = false)
        val labelBoldPaint = textPaint(8.5f, BRAND_BLUE, bold = true)

        val patientAddressLines = wrapText(
            booking.serviceAddress.ifBlank { "Address on file" },
            bodyPaint,
            colWidth - 20f
        ).take(3)
        val shiftLines = wrapText(
            "${booking.startDate.ifBlank { "-" }}  |  ${booking.preferredShift.ifBlank { "-" }}",
            bodyPaint,
            colWidth - 20f
        ).take(2)
        val nurseLine = if (booking.assignedNurseName.isNotBlank()) {
            "Caregiver: ${booking.assignedNurseName}${if (booking.assignedNurseCode.isNotBlank()) " (${booking.assignedNurseCode})" else ""}"
        } else {
            "Booking Status: ${booking.status}"
        }

        val infoBoxHeight = maxOf(96f, 58f + (patientAddressLines.size * 12f))
        val leftBox = RectF(leftColX, y, leftColX + colWidth, y + infoBoxHeight)
        val rightBox = RectF(rightColX, y, rightColX + colWidth, y + infoBoxHeight)

        fillPaint.color = SURFACE_LIGHT
        canvas.drawRoundRect(leftBox, 8f, 8f, fillPaint)
        canvas.drawRoundRect(rightBox, 8f, 8f, fillPaint)
        canvas.drawRoundRect(leftBox, 8f, 8f, strokePaint)
        canvas.drawRoundRect(rightBox, 8f, 8f, strokePaint)

        // Left Card: Patient Info
        var pY = y + 16f
        canvas.drawText("BILLED TO (PATIENT)", leftColX + 10f, pY, labelBoldPaint)
        pY += 15f
        canvas.drawText(booking.patientName.ifBlank { "Patient" }, leftColX + 10f, pY, metaValuePaint)
        pY += 13f
        canvas.drawText("Mobile: ${booking.patientMobile.ifBlank { "-" }}", leftColX + 10f, pY, bodyPaint)
        pY += 13f
        for (addrLine in patientAddressLines) {
            canvas.drawText(addrLine, leftColX + 10f, pY, metaSmallPaint)
            pY += 11.5f
        }

        // Right Card: Booking & Service Info
        var sY = y + 16f
        canvas.drawText("BOOKING & SERVICE DETAILS", rightColX + 10f, sY, labelBoldPaint)
        sY += 15f
        canvas.drawText("Booked On: $bookedDateStr", rightColX + 10f, sY, bodyPaint)
        sY += 13f
        for (sl in shiftLines) {
            canvas.drawText(sl, rightColX + 10f, sY, bodyPaint)
            sY += 12f
        }
        canvas.drawText("Duration: ${booking.durationDays.coerceAtLeast(1L)} day(s)", rightColX + 10f, sY, bodyPaint)
        sY += 13f
        canvas.drawText(nurseLine.take(44), rightColX + 10f, sY, metaSmallPaint)

        y += infoBoxHeight + 18f

        // --- SERVICE LINE-ITEMS TABLE ---
        val headerHeight = 26f
        val tableHeaderRect = RectF(MARGIN_X, y, rightEdge, y + headerHeight)
        fillPaint.color = BRAND_BLUE
        canvas.drawRoundRect(tableHeaderRect, 6f, 6f, fillPaint)

        val thLeft = textPaint(9f, Color.WHITE, bold = true)
        val thRight = textPaint(9f, Color.WHITE, bold = true, align = Paint.Align.RIGHT)

        val colDescX = MARGIN_X + 10f
        val colPlanX = MARGIN_X + 255f
        val colRateX = rightEdge - 105f
        val colAmtX = rightEdge - 10f

        val thTextY = y + 16.5f
        canvas.drawText("SERVICE DESCRIPTION", colDescX, thTextY, thLeft)
        canvas.drawText("PLAN / QTY", colPlanX, thTextY, thLeft)
        canvas.drawText("UNIT RATE", colRateX, thTextY, thRight)
        canvas.drawText("AMOUNT", colAmtX, thTextY, thRight)

        y += headerHeight

        val planDesc = if (pricing.pricingModel != null) {
            when (pricing.pricingModel) {
                ServicePricingModel.FIXED -> "Fixed Package"
                ServicePricingModel.DAILY -> "Daily x ${pricing.quantity} day(s)"
                ServicePricingModel.WEEKLY -> "Weekly x ${pricing.quantity} wk(s)"
                ServicePricingModel.MONTHLY -> "Monthly x ${pricing.quantity} mo(s)"
            }
        } else {
            "${booking.durationDays.coerceAtLeast(1L)} day(s)"
        }
        val unitRateLabel = if (pricing.unitPrice > 0L) InvoicePdfFormatter.formatInr(pricing.unitPrice) else "-"

        val serviceTitleLines = wrapText(booking.serviceName.ifBlank { "Home Healthcare Service" }, metaValuePaint, 235f).take(2)
        val extraDetailLine = buildString {
            if (booking.medicalRequirements.isNotBlank()) append("Note: ${booking.medicalRequirements.take(55)}")
            else if (pricing.travelChargesIncluded) append("Home visit travel charges included")
        }

        val rowHeight = 22f + (serviceTitleLines.size * 13f) + if (extraDetailLine.isNotBlank()) 12f else 0f
        val itemRowRect = RectF(MARGIN_X, y, rightEdge, y + rowHeight)
        fillPaint.color = Color.WHITE
        canvas.drawRect(itemRowRect, fillPaint)
        canvas.drawRect(itemRowRect, strokePaint)

        var rowY = y + 16f
        for (line in serviceTitleLines) {
            canvas.drawText(line, colDescX, rowY, metaValuePaint)
            rowY += 13f
        }
        if (extraDetailLine.isNotBlank()) {
            canvas.drawText(extraDetailLine, colDescX, rowY, metaSmallPaint)
        }

        val midRowY = y + 18f
        canvas.drawText(planDesc, colPlanX, midRowY, bodyPaint)
        canvas.drawText(unitRateLabel, colRateX, midRowY, textPaint(9f, TEXT_DARK, bold = false, align = Paint.Align.RIGHT))
        canvas.drawText(
            InvoicePdfFormatter.formatInr(pricing.originalServiceAmount),
            colAmtX,
            midRowY,
            metaRightValuePaint
        )

        y += rowHeight + 16f

        // --- FINANCIAL SUMMARY BLOCK (RIGHT-ALIGNED TABLE) ---
        val summaryLeft = MARGIN_X + 225f
        val summaryLabelPaint = textPaint(9.5f, TEXT_MUTED, bold = false)
        val summaryValuePaint = textPaint(9.5f, TEXT_DARK, bold = true, align = Paint.Align.RIGHT)

        fun drawSummaryRow(label: String, value: String, valueColor: Int = TEXT_DARK) {
            canvas.drawText(label, summaryLeft, y, summaryLabelPaint)
            val valPaint = textPaint(9.5f, valueColor, bold = true, align = Paint.Align.RIGHT)
            canvas.drawText(value, rightEdge - 8f, y, valPaint)
            y += 16f
        }

        drawSummaryRow("Service Subtotal", InvoicePdfFormatter.formatInr(pricing.originalServiceAmount))

        if (pricing.discountAmount > 0L) {
            val couponTag = pricing.discountCouponCode.takeIf { it.isNotBlank() }?.let { " [$it]" }.orEmpty()
            drawSummaryRow(
                "Discount$couponTag",
                "- ${InvoicePdfFormatter.formatInr(pricing.discountAmount)}",
                STATUS_PAID_FG
            )
            drawSummaryRow("Taxable Service Amount", InvoicePdfFormatter.formatInr(pricing.taxableAmount))
        }

        if (pricing.showGstRow) {
            val rateStr = ServicePricingEngine.formatRate(pricing.gstRatePercent)
            drawSummaryRow(
                "GST ($rateStr% Exclusive)",
                "+ ${InvoicePdfFormatter.formatInr(pricing.gstAmount)}"
            )
        }

        if (pricing.additionalCharges > 0L) {
            drawSummaryRow("Additional Charges", "+ ${InvoicePdfFormatter.formatInr(pricing.additionalCharges)}")
        }

        if (pricing.travelChargesIncluded) {
            drawSummaryRow("Travel Charges", "Included (Rs. 0)", STATUS_PAID_FG)
        }

        y += 4f
        val totalBarRect = RectF(summaryLeft - 10f, y - 14f, rightEdge, y + 14f)
        fillPaint.color = BRAND_BLUE
        canvas.drawRoundRect(totalBarRect, 8f, 8f, fillPaint)
        canvas.drawText("FINAL PAYABLE AMOUNT", summaryLeft, y + 4f, textPaint(10f, Color.WHITE, bold = true))
        canvas.drawText(
            InvoicePdfFormatter.formatInr(pricing.finalPayableAmount),
            rightEdge - 10f,
            y + 5f,
            textPaint(12.5f, Color.WHITE, bold = true, align = Paint.Align.RIGHT)
        )

        y += 30f

        // --- PAYMENT & VERIFICATION SUMMARY BOX ---
        val payBoxLines = buildList {
            add("Payment Method: ${booking.paymentMethod.ifBlank { "UPI" }}")
            add("Payment Status: $paymentStatusLabel")
            if (booking.upiReference.isNotBlank()) {
                add("UPI / UTR Reference: ${booking.upiReference}")
            }
            if (booking.paymentNotes.isNotBlank()) {
                add("Verification Notes: ${booking.paymentNotes.take(90)}")
            }
            if (pricing.pricingVersion > 0L) {
                add("Historical Pricing Lock: Snapshot v${pricing.pricingVersion} (original booking rates preserved)")
            }
        }
        val payBoxHeight = 26f + (payBoxLines.size * 13.5f)
        val payBoxRect = RectF(MARGIN_X, y, rightEdge, y + payBoxHeight)
        fillPaint.color = SURFACE_LIGHT
        canvas.drawRoundRect(payBoxRect, 8f, 8f, fillPaint)
        canvas.drawRoundRect(payBoxRect, 8f, 8f, strokePaint)

        var py = y + 16f
        canvas.drawText("PAYMENT & VERIFICATION DETAILS", MARGIN_X + 10f, py, labelBoldPaint)
        py += 14f
        for (line in payBoxLines) {
            canvas.drawText(line, MARGIN_X + 10f, py, bodyPaint)
            py += 13f
        }

        if (!InvoicePdfFormatter.isVerifiedPaid(booking)) {
            y += payBoxHeight + 12f
            val noticeRect = RectF(MARGIN_X, y, rightEdge, y + 28f)
            fillPaint.color = STATUS_PENDING_BG
            canvas.drawRoundRect(noticeRect, 6f, 6f, fillPaint)
            canvas.drawText(
                "Note: This invoice is NOT a paid receipt until payment is verified by Healthy Home Healthcare.",
                MARGIN_X + 10f,
                y + 17f,
                textPaint(8.5f, STATUS_PENDING_FG, bold = true)
            )
        }

        // --- PAGE FOOTER ---
        val footerY = PAGE_HEIGHT - 46f
        canvas.drawLine(MARGIN_X, footerY, rightEdge, footerY, strokePaint)
        val footerCenter = textPaint(8.5f, TEXT_MUTED, bold = false, align = Paint.Align.CENTER)
        canvas.drawText(
            "$companyName  •  $phone  •  $email",
            PAGE_WIDTH / 2f,
            footerY + 15f,
            footerCenter
        )
        canvas.drawText(
            "Computer-generated invoice • Historical booking prices are preserved as locked at booking time.",
            PAGE_WIDTH / 2f,
            footerY + 27f,
            textPaint(8f, TEXT_MUTED, bold = false, align = Paint.Align.CENTER)
        )
        // Bottom brand accent line
        fillPaint.color = BRAND_BLUE
        canvas.drawRect(0f, PAGE_HEIGHT - 6f, PAGE_WIDTH * 0.65f, PAGE_HEIGHT.toFloat(), fillPaint)
        fillPaint.color = BRAND_PINK
        canvas.drawRect(PAGE_WIDTH * 0.65f, PAGE_HEIGHT - 6f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), fillPaint)
    }

    private fun decodeScaledLogo(context: Context, maxDim: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, R.drawable.img_brand_logo, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeResource(context.resources, R.drawable.img_brand_logo, opts)
        }.getOrNull()
    }

    private fun fitInsideRect(srcW: Int, srcH: Int, target: RectF): RectF {
        if (srcW <= 0 || srcH <= 0) return target
        val scale = minOf(target.width() / srcW.toFloat(), target.height() / srcH.toFloat())
        val drawW = srcW * scale
        val drawH = srcH * scale
        val left = target.left + (target.width() - drawW) / 2f
        val top = target.top + (target.height() - drawH) / 2f
        return RectF(left, top, left + drawW, top + drawH)
    }

    private fun textPaint(
        sizeSp: Float,
        color: Int,
        bold: Boolean,
        align: Paint.Align = Paint.Align.LEFT
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sizeSp
        this.color = color
        textAlign = align
        typeface = if (bold) Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        else Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val cleaned = text.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isEmpty()) return emptyList()
        val words = cleaned.split(" ")
        val lines = mutableListOf<String>()
        val current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current.clear()
                current.append(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines += current.toString()
                    current.clear()
                }
                current.append(word)
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }
}
