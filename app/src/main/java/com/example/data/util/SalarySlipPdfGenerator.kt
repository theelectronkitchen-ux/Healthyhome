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
import com.example.data.model.PayrollRecord
import com.example.data.model.outstandingBalance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedSalarySlipPdf(
    val fileName: String,
    val uri: Uri,
    val displayLocation: String
)

/**
 * Phase 10 — Professional A4 Monthly Salary Slip PDF Generator for Healthy Home Healthcare.
 * Includes:
 *  - Original brand logo & company details
 *  - Nurse details (Name, Code, Profession including GDA)
 *  - Period month & slip generation date
 *  - 12-hour & 24-hour Full/Half/Absent breakdown
 *  - Total duty hours & Approved overtime hours
 *  - Base earnings, Overtime, Incentives, Allowances, Adjustments, Deductions & Net Payable
 *  - Separate Approval Status & Payment Status (NEVER falsely marks Paid unless Paid)
 *  - Payment date, method & UTR/reference (when paid)
 * Supports Download (Downloads folder), Share (FileProvider), and Print (Android PrintManager).
 */
object SalarySlipPdfGenerator {
    private const val PAGE_WIDTH = 595   // A4 @ 72 DPI
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private val brandBlue = Color.parseColor("#0A4A8A")
    private val brandPink = Color.parseColor("#D81B60")
    private val inkDark = Color.parseColor("#0F172A")
    private val inkMuted = Color.parseColor("#475569")
    private val surfaceSoft = Color.parseColor("#F1F5F9")
    private val borderGray = Color.parseColor("#CBD5E1")
    private val greenOk = Color.parseColor("#15803D")
    private val amberWarn = Color.parseColor("#B45309")

    fun buildFileName(payroll: PayrollRecord): String {
        val safeCode = payroll.nurseCode.ifBlank { payroll.nurseName }.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val safeMonth = payroll.periodMonth.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return "HealthyHome_SalarySlip_${safeCode}_${safeMonth}.pdf"
    }

    fun formatInr(amount: Long): String {
        val nf = NumberFormat.getNumberInstance(Locale("en", "IN"))
        return "Rs. ${nf.format(amount)}"
    }

    fun renderPdfBytes(
        context: Context,
        payroll: PayrollRecord,
        company: CompanySettings
    ): ByteArray {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        drawSalarySlipPage(context, page.canvas, payroll, company)
        doc.finishPage(page)

        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }

    private fun drawSalarySlipPage(
        context: Context,
        canvas: Canvas,
        payroll: PayrollRecord,
        company: CompanySettings
    ) {
        val companyName = company.companyName.ifBlank { CompanyDefaults.NAME }
        val companyAddr = company.address.ifBlank { CompanyDefaults.ADDRESS }
        val companyPhone = company.phone.ifBlank { CompanyDefaults.PHONE }
        val companyEmail = company.email.ifBlank { CompanyDefaults.EMAIL }
        val genDate = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())

        val paintFill = Paint(Paint.ANTI_ALIAS_FLAG)
        val paintStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val paintText = Paint(Paint.ANTI_ALIAS_FLAG)

        // Top Accent Band
        paintFill.color = brandBlue
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 10f, paintFill)
        paintFill.color = brandPink
        canvas.drawRect(PAGE_WIDTH * 0.68f, 0f, PAGE_WIDTH.toFloat(), 10f, paintFill)

        var y = 32f

        // Brand Logo
        val logoBitmap = runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.img_brand_logo) }.getOrNull()
        if (logoBitmap != null) {
            val dest = RectF(MARGIN, y, MARGIN + 56f, y + 56f)
            canvas.drawBitmap(logoBitmap, Rect(0, 0, logoBitmap.width, logoBitmap.height), dest, null)
        }

        // Company Header
        val headerLeft = MARGIN + 68f
        paintText.color = brandBlue
        paintText.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paintText.textSize = 17f
        canvas.drawText(companyName, headerLeft, y + 16f, paintText)

        paintText.color = inkMuted
        paintText.typeface = Typeface.DEFAULT
        paintText.textSize = 9.5f
        canvas.drawText(companyAddr, headerLeft, y + 31f, paintText)
        canvas.drawText("Phone: $companyPhone  |  Email: $companyEmail", headerLeft, y + 45f, paintText)

        // Right-aligned Title Badge
        paintText.textAlign = Paint.Align.RIGHT
        paintText.color = brandPink
        paintText.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paintText.textSize = 14f
        canvas.drawText("MONTHLY SALARY SLIP", PAGE_WIDTH - MARGIN, y + 18f, paintText)

        paintText.color = inkMuted
        paintText.typeface = Typeface.DEFAULT
        paintText.textSize = 9.5f
        canvas.drawText("Pay Period: ${payroll.periodMonth}", PAGE_WIDTH - MARGIN, y + 34f, paintText)
        canvas.drawText("Generated: $genDate", PAGE_WIDTH - MARGIN, y + 48f, paintText)
        paintText.textAlign = Paint.Align.LEFT

        y += 72f
        paintStroke.color = borderGray
        paintStroke.strokeWidth = 1f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, paintStroke)
        y += 18f

        // Employee & Approval Status Card
        val infoBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 86f)
        paintFill.color = surfaceSoft
        canvas.drawRoundRect(infoBox, 8f, 8f, paintFill)
        paintStroke.color = borderGray
        canvas.drawRoundRect(infoBox, 8f, 8f, paintStroke)

        val col1 = MARGIN + 14f
        val col2 = PAGE_WIDTH / 2f + 10f
        drawKv(canvas, paintText, "Nurse / Staff Name:", payroll.nurseName.ifBlank { "Staff Member" }, col1, y + 22f)
        drawKv(canvas, paintText, "Staff Code:", payroll.nurseCode.ifBlank { payroll.nurseUid.take(8) }, col1, y + 42f)
        drawKv(canvas, paintText, "Profession:", payroll.nurseProfession.ifBlank { "Healthcare Staff" }, col1, y + 62f)

        val approvalLabel = if (payroll.locked || payroll.status in setOf("APPROVED", "PARTIALLY_PAID", "PAID")) {
            "APPROVED & LOCKED"
        } else {
            "DRAFT / PENDING APPROVAL"
        }
        val payLabel = when (payroll.status.uppercase(Locale.US)) {
            "PAID" -> "PAID"
            "PARTIALLY_PAID" -> "PARTIALLY PAID"
            "APPROVED" -> "UNPAID (APPROVED)"
            else -> "UNPAID (DRAFT)"
        }
        drawKv(canvas, paintText, "Approval Status:", approvalLabel, col2, y + 22f)
        drawKv(
            canvas,
            paintText,
            "Payment Status:",
            payLabel,
            col2,
            y + 42f,
            valueColor = if (payroll.status == "PAID") greenOk else amberWarn
        )
        drawKv(
            canvas,
            paintText,
            "Paid / Balance:",
            "${formatInr(payroll.paidAmount)} / ${formatInr(payroll.outstandingBalance)}",
            col2,
            y + 62f
        )

        y += 106f

        // Section 1: Duty & Attendance Summary
        y = drawSectionHeader(canvas, paintFill, paintText, "ATTENDANCE & DUTY SUMMARY", y)
        val total12hFull = if (payroll.duty12hFullDays > 0 || payroll.duty24hFullDays > 0) payroll.duty12hFullDays else payroll.approvedFullDays
        val total12hHalf = if (payroll.duty12hHalfDays > 0 || payroll.duty24hHalfDays > 0) payroll.duty12hHalfDays else payroll.approvedHalfDays

        y = drawTableRow(canvas, paintStroke, paintText, "12-Hour Shifts (Full / Half Days)", "$total12hFull Full  |  $total12hHalf Half", "Rate: ${formatInr(payroll.dailyRate12Hour.takeIf { it > 0 } ?: payroll.dailyRate)}/day", y)
        y = drawTableRow(canvas, paintStroke, paintText, "24-Hour Continuous Shifts (Full / Half Days)", "${payroll.duty24hFullDays} Full  |  ${payroll.duty24hHalfDays} Half", "Rate: ${formatInr(payroll.dailyRate24Hour.takeIf { it > 0 } ?: payroll.dailyRate)}/24h", y)
        y = drawTableRow(canvas, paintStroke, paintText, "Absent Duties", "${payroll.absentDays} day(s)", "Half-Day Rate: ${formatInr(payroll.halfDayRate)}", y)
        y = drawTableRow(
            canvas,
            paintStroke,
            paintText,
            "Total Duty Hours / Approved Overtime",
            String.format(Locale.US, "%.1f hrs", payroll.totalDutyHours),
            String.format(Locale.US, "OT: %.1f hrs @ %s/hr", payroll.approvedOvertimeHours, formatInr(payroll.overtimeHourlyRate)),
            y
        )

        y += 16f

        // Section 2: Earnings & Deductions Breakdown
        y = drawSectionHeader(canvas, paintFill, paintText, "EARNINGS, ADJUSTMENTS & DEDUCTIONS", y)
        val baseEarnings = if (payroll.baseDutyEarnings > 0L) payroll.baseDutyEarnings else {
            (payroll.netPayable - payroll.overtimeAmount - payroll.incentives - payroll.allowances - payroll.adjustmentsAmount + payroll.deductions).coerceAtLeast(0L)
        }
        y = drawMoneyRow(canvas, paintStroke, paintText, "Base Duty Earnings (Historical Shift Rates)", formatInr(baseEarnings), y)
        y = drawMoneyRow(canvas, paintStroke, paintText, "Approved Overtime Earnings", formatInr(payroll.overtimeAmount), y)
        if (payroll.incentives != 0L) {
            y = drawMoneyRow(canvas, paintStroke, paintText, "Incentives", formatInr(payroll.incentives), y)
        }
        if (payroll.allowances != 0L) {
            y = drawMoneyRow(canvas, paintStroke, paintText, "Allowances", formatInr(payroll.allowances), y)
        }
        if (payroll.adjustmentsAmount != 0L) {
            val adjLabel = if (payroll.adjustmentNotes.isNotBlank()) "Audited Adjustment (${payroll.adjustmentNotes.take(35)})" else "Audited Post-Lock Adjustment"
            y = drawMoneyRow(canvas, paintStroke, paintText, adjLabel, formatInr(payroll.adjustmentsAmount), y)
        }
        if (payroll.deductions > 0L) {
            y = drawMoneyRow(canvas, paintStroke, paintText, "Approved Deductions", "- ${formatInr(payroll.deductions)}", y, valueColor = Color.parseColor("#B91C1C"))
        }

        // Net Payable Box
        y += 8f
        val netBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 40f)
        paintFill.color = brandBlue
        canvas.drawRoundRect(netBox, 8f, 8f, paintFill)

        paintText.color = Color.WHITE
        paintText.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paintText.textSize = 13f
        canvas.drawText("NET PAYABLE SALARY", MARGIN + 16f, y + 25f, paintText)
        paintText.textAlign = Paint.Align.RIGHT
        paintText.textSize = 15f
        canvas.drawText(formatInr(payroll.netPayable), PAGE_WIDTH - MARGIN - 16f, y + 26f, paintText)
        paintText.textAlign = Paint.Align.LEFT

        y += 58f

        // Section 3: Payment Details
        y = drawSectionHeader(canvas, paintFill, paintText, "PAYMENT RECORD DETAILS", y)
        y = drawMoneyRow(canvas, paintStroke, paintText, "Total Amount Paid", formatInr(payroll.paidAmount), y)
        y = drawMoneyRow(canvas, paintStroke, paintText, "Balance Remaining", formatInr(payroll.outstandingBalance), y)
        if (payroll.lastPaymentDate.isNotBlank() || payroll.lastPaymentReference.isNotBlank()) {
            y = drawMoneyRow(
                canvas,
                paintStroke,
                paintText,
                "Last Payment Date / Method",
                "${payroll.lastPaymentDate.ifBlank { "-" }} (${payroll.lastPaymentMethod.ifBlank { "-" }})",
                y
            )
            y = drawMoneyRow(
                canvas,
                paintStroke,
                paintText,
                "Payment Reference / UTR",
                payroll.lastPaymentReference.ifBlank { "-" },
                y
            )
        }
        if (payroll.adminNotes.isNotBlank()) {
            y += 10f
            paintText.color = inkMuted
            paintText.typeface = Typeface.DEFAULT
            paintText.textSize = 9.5f
            canvas.drawText("Admin Remarks: ${payroll.adminNotes.take(100)}", MARGIN, y, paintText)
        }

        // Footer Note
        paintText.color = inkMuted
        paintText.typeface = Typeface.DEFAULT
        paintText.textSize = 8.5f
        paintText.textAlign = Paint.Align.CENTER
        canvas.drawText(
            "Computer-generated Monthly Salary Slip • $companyName • Ranchi, Jharkhand",
            PAGE_WIDTH / 2f,
            PAGE_HEIGHT - 30f,
            paintText
        )
        canvas.drawText(
            "Approved breaks are never auto-deducted. Salary approval does not constitute payment until payment is recorded.",
            PAGE_WIDTH / 2f,
            PAGE_HEIGHT - 18f,
            paintText
        )
    }

    private fun drawKv(
        canvas: Canvas,
        paint: Paint,
        label: String,
        value: String,
        x: Float,
        y: Float,
        valueColor: Int = inkDark
    ) {
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 9.5f
        paint.typeface = Typeface.DEFAULT
        paint.color = inkMuted
        canvas.drawText(label, x, y, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = valueColor
        canvas.drawText(value.take(30), x + 98f, y, paint)
    }

    private fun drawSectionHeader(canvas: Canvas, fill: Paint, text: Paint, title: String, startY: Float): Float {
        fill.color = Color.parseColor("#E0ECFA")
        canvas.drawRect(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + 22f, fill)
        text.color = brandBlue
        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        text.textSize = 10f
        text.textAlign = Paint.Align.LEFT
        canvas.drawText(title, MARGIN + 10f, startY + 15f, text)
        return startY + 28f
    }

    private fun drawTableRow(
        canvas: Canvas,
        stroke: Paint,
        text: Paint,
        left: String,
        mid: String,
        right: String,
        startY: Float
    ): Float {
        text.textSize = 9.5f
        text.typeface = Typeface.DEFAULT
        text.color = inkDark
        text.textAlign = Paint.Align.LEFT
        canvas.drawText(left, MARGIN + 8f, startY + 13f, text)

        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(mid, MARGIN + 240f, startY + 13f, text)

        text.typeface = Typeface.DEFAULT
        text.color = inkMuted
        text.textAlign = Paint.Align.RIGHT
        canvas.drawText(right, PAGE_WIDTH - MARGIN - 8f, startY + 13f, text)
        text.textAlign = Paint.Align.LEFT

        stroke.color = Color.parseColor("#E2E8F0")
        canvas.drawLine(MARGIN, startY + 21f, PAGE_WIDTH - MARGIN, startY + 21f, stroke)
        return startY + 24f
    }

    private fun drawMoneyRow(
        canvas: Canvas,
        stroke: Paint,
        text: Paint,
        label: String,
        amount: String,
        startY: Float,
        valueColor: Int = inkDark
    ): Float {
        text.textSize = 10f
        text.typeface = Typeface.DEFAULT
        text.color = inkDark
        text.textAlign = Paint.Align.LEFT
        canvas.drawText(label, MARGIN + 8f, startY + 14f, text)

        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        text.color = valueColor
        text.textAlign = Paint.Align.RIGHT
        canvas.drawText(amount, PAGE_WIDTH - MARGIN - 8f, startY + 14f, text)
        text.textAlign = Paint.Align.LEFT

        stroke.color = Color.parseColor("#E2E8F0")
        canvas.drawLine(MARGIN, startY + 22f, PAGE_WIDTH - MARGIN, startY + 22f, stroke)
        return startY + 25f
    }

    suspend fun saveToDownloads(
        context: Context,
        payroll: PayrollRecord,
        company: CompanySettings
    ): Result<SavedSalarySlipPdf> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = buildFileName(payroll)
            val bytes = renderPdfBytes(context, payroll, company)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/HealthyHome")
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create PDF in Downloads")
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                SavedSalarySlipPdf(fileName, uri, "Downloads/HealthyHome/$fileName")
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "HealthyHome")
                dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { it.write(bytes) }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                SavedSalarySlipPdf(fileName, uri, file.absolutePath)
            }
        }
    }

    suspend fun shareSalarySlip(
        context: Context,
        payroll: PayrollRecord,
        company: CompanySettings
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = buildFileName(payroll)
            val bytes = renderPdfBytes(context, payroll, company)
            val cacheDir = File(context.cacheDir, "salary_slips").apply { mkdirs() }
            val file = File(cacheDir, fileName)
            FileOutputStream(file).use { it.write(bytes) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Salary Slip - ${payroll.nurseName} (${payroll.periodMonth})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(Intent.createChooser(intent, "Share Salary Slip PDF"))
            }
        }
    }

    fun printSalarySlip(
        context: Context,
        payroll: PayrollRecord,
        company: CompanySettings
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = buildFileName(payroll)
        val adapter = object : PrintDocumentAdapter() {
            private var pdfBytes: ByteArray? = null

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
                pdfBytes = renderPdfBytes(context, payroll, company)
                val info = PrintDocumentInfo.Builder(jobName)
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
                runCatching {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        out.write(pdfBytes ?: renderPdfBytes(context, payroll, company))
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback.onWriteFailed(err.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
    }
}
