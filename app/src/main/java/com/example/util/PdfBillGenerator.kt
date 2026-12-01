package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.ClientEntity
import com.example.data.model.LaborBillingMode
import com.example.data.model.MaterialEntity
import com.example.data.model.OrganizationEntity
import com.example.data.model.ProjectEntity
import java.io.File
import java.io.FileOutputStream

/**
 * PRD CT-C9: Native A4 PDF Bill Ledger (বিল খতিয়ান) generator and Android Share utility.
 * Uses android.graphics.pdf.PdfDocument with zero third-party dependency overhead.
 */
object PdfBillGenerator {

    fun generateProjectBillPdf(
        context: Context,
        organization: OrganizationEntity?,
        project: ProjectEntity,
        client: ClientEntity?,
        summary: ProjectClientBillSummary,
        materials: List<MaterialEntity>,
        useEnglish: Boolean,
        useEnglishNums: Boolean
    ): File {
        val billsDir = File(context.cacheDir, "bills").apply { mkdirs() }
        // Keep cache tidy by pruning older generated PDFs beyond the latest 10
        billsDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".pdf") }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(10)
            ?.forEach { runCatching { it.delete() } }

        val safeName = project.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(billsDir, "bill_ledger_${safeName}_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val headerBgPaint = Paint().apply { color = Color.parseColor("#1E3A8A") }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subtitlePaint = Paint().apply {
                color = Color.parseColor("#DBEAFE")
                textSize = 11f
                isAntiAlias = true
            }
            val sectionPaint = Paint().apply {
                color = Color.parseColor("#1E3A8A")
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#1E293B")
                textSize = 11f
                isAntiAlias = true
            }
            val boldPaint = Paint().apply {
                color = Color.parseColor("#0F172A")
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }
            val cardBgPaint = Paint().apply { color = Color.parseColor("#F1F5F9") }

            // Top Header Band
            canvas.drawRect(0f, 0f, 595f, 92f, headerBgPaint)
            val orgTitle = organization?.name?.ifBlank { null } ?: if (useEnglish) "Project Khata" else "প্রজেক্ট খাতা"
            canvas.drawText(orgTitle, 36f, 38f, titlePaint)
            val orgSub = listOfNotNull(
                organization?.address?.takeIf { it.isNotBlank() },
                organization?.phone?.takeIf { it.isNotBlank() }
            ).joinToString(" • ").ifBlank {
                if (useEnglish) "Construction Billing & Site Ledger" else "নির্মাণ হিসাব ও বিল খতিয়ান"
            }
            canvas.drawText(orgSub, 36f, 58f, subtitlePaint)
            val docLabel = if (useEnglish) {
                "BILL LEDGER • Date: ${BanglaFormatter.formatBanglaDate(BanglaFormatter.todayIsoDate(), useEnglishNums)}"
            } else {
                "বিল খতিয়ান • তারিখ: ${BanglaFormatter.formatBanglaDate(BanglaFormatter.todayIsoDate(), useEnglishNums)}"
            }
            canvas.drawText(docLabel, 36f, 76f, subtitlePaint)

            var y = 122f

            // Project & Client Information
            canvas.drawText(if (useEnglish) "1. Project & Client Summary" else "১. প্রজেক্ট ও ক্লায়েন্টের তথ্য", 36f, y, sectionPaint)
            y += 18f
            canvas.drawText("${if (useEnglish) "Project" else "প্রজেক্ট"}: ${project.name}", 36f, y, boldPaint)
            y += 16f
            canvas.drawText("${if (useEnglish) "Site Address" else "সাইট ঠিকানা"}: ${project.siteAddress}", 36f, y, bodyPaint)
            y += 16f
            if (project.buildingSpec.isNotBlank()) {
                canvas.drawText("${if (useEnglish) "Structure" else "ভবনের বিবরণ"}: ${project.buildingSpec}", 36f, y, bodyPaint)
                y += 16f
            }
            val scopeLabel = if (useEnglish) project.materialScope.englishLabel else project.materialScope.banglaLabel
            val typeLabel = if (useEnglish) project.type.englishLabel else project.type.banglaLabel
            canvas.drawText("${if (useEnglish) "Contract Type" else "চুক্তির ধরন"}: $typeLabel • $scopeLabel", 36f, y, bodyPaint)
            y += 16f
            canvas.drawText(
                "${if (useEnglish) "Client" else "ক্লায়েন্ট"}: ${client?.name ?: "-"} (${client?.mobile ?: "-"})",
                36f, y, bodyPaint
            )
            y += 14f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 22f

            // Billing Breakdown Box
            canvas.drawText(if (useEnglish) "2. Financial Bill Breakdown" else "২. বিলের বিস্তারিত হিসাব", 36f, y, sectionPaint)
            y += 14f

            val boxTop = y
            canvas.drawRect(36f, boxTop, 559f, boxTop + 168f, cardBgPaint)
            y = boxTop + 24f

            fun drawRow(label: String, value: String, isBold: Boolean = false) {
                val paint = if (isBold) boldPaint else bodyPaint
                canvas.drawText(label, 50f, y, paint)
                val width = paint.measureText(value)
                canvas.drawText(value, 545f - width, y, paint)
                y += 20f
            }

            val laborLabel = when {
                summary.isPerHeadBilling -> {
                    val units = ClientBillCalculator.formatHeadUnits(summary.effectiveHeadUnits, useEnglishNums)
                    val rate = BanglaFormatter.formatTaka(summary.perHeadRate, useEnglishNums)
                    if (useEnglish) "Labor Bill ($units head-days x $rate)"
                    else "লেবার বিল (মাথা পিছু: $units জন × $rate)"
                }
                project.laborBillingMode == LaborBillingMode.SETTLEMENT -> {
                    if (useEnglish) "Labor Bill (Settlement: ${summary.settlementStages} stages)"
                    else "লেবার বিল (সেটেলমেন্ট: ${BanglaFormatter.toBanglaDigits(summary.settlementStages, useEnglishNums)} ধাপ)"
                }
                else -> if (useEnglish) "Labor Bill" else "লেবার বিল"
            }

            drawRow(laborLabel, BanglaFormatter.formatTaka(summary.clientLaborBill, useEnglishNums))
            drawRow(
                if (useEnglish) "Construction Materials Cost" else "মালামাল বাবদ মোট ব্যয়",
                BanglaFormatter.formatTaka(summary.materialsAmount, useEnglishNums)
            )
            drawRow(
                if (useEnglish) "Approved Site Expenses" else "অনুমোদিত সাইট খরচ",
                BanglaFormatter.formatTaka(summary.approvedSiteExpenses, useEnglishNums)
            )
            canvas.drawLine(50f, y - 8f, 545f, y - 8f, linePaint)
            drawRow(
                if (useEnglish) "Total Billable Amount" else "মোট বিলযোগ্য পরিমাণ",
                BanglaFormatter.formatTaka(summary.totalClientBillable, useEnglishNums),
                isBold = true
            )
            drawRow(
                if (useEnglish) "Less: Advance & Client Payments Received" else "বাদ: অ্যাডভান্স ও জমাকৃত কিস্তি",
                BanglaFormatter.formatTaka(summary.recordedClientPayments + project.advancePaymentAmount, useEnglishNums)
            )
            val netBalance = (summary.totalClientBillable - (summary.recordedClientPayments + project.advancePaymentAmount)).coerceAtLeast(0.0)
            drawRow(
                if (useEnglish) "Net Balance Payable" else "নিট বকেয়া / প্রাপ্য বিল",
                BanglaFormatter.formatTaka(netBalance, useEnglishNums),
                isBold = true
            )

            y = boxTop + 194f

            // Recent Materials Table (up to 10 items)
            if (materials.isNotEmpty()) {
                canvas.drawText(
                    if (useEnglish) "3. Delivered Materials Summary" else "৩. মালামাল সরবরাহের তালিকা",
                    36f, y, sectionPaint
                )
                y += 18f
                materials.take(10).forEach { m ->
                    if (y < 755f) {
                        val line = "${BanglaFormatter.formatBanglaDate(m.deliveryDate, useEnglishNums)} • ${m.itemName} (${BanglaFormatter.toBanglaDigits(m.quantity.toInt(), useEnglishNums)} ${m.unit})"
                        canvas.drawText(line.take(64), 36f, y, bodyPaint)
                        val amtText = BanglaFormatter.formatTaka(m.totalAmount, useEnglishNums)
                        canvas.drawText(amtText, 559f - bodyPaint.measureText(amtText), y, bodyPaint)
                        y += 16f
                    }
                }
            }

            // Footer Signature Lines
            val footerY = 780f
            canvas.drawLine(36f, footerY, 210f, footerY, linePaint)
            canvas.drawLine(385f, footerY, 559f, footerY, linePaint)
            canvas.drawText(
                if (useEnglish) "Contractor Signature" else "ঠিকাদারের স্বাক্ষর",
                36f, footerY + 16f, bodyPaint
            )
            canvas.drawText(
                if (useEnglish) "Client / Owner Signature" else "ক্লায়েন্টের স্বাক্ষর",
                385f, footerY + 16f, bodyPaint
            )

            pdf.finishPage(page)
            FileOutputStream(outFile).use { stream ->
                pdf.writeTo(stream)
            }
        } finally {
            pdf.close()
        }
        return outFile
    }

    fun sharePdf(context: Context, pdfFile: File, title: String): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}
