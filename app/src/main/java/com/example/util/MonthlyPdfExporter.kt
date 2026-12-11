package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.DashboardSummary
import com.example.data.model.MonthlyRecord
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MonthlyPdfExporter {

    private const val PAGE_WIDTH = 595   // A4 width in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842  // A4 height in PostScript points
    private const val MARGIN = 36f

    fun buildMonthlyPdf(
        context: Context,
        record: MonthlyRecord,
        summary: DashboardSummary
    ): PdfDocument {
        val document = PdfDocument()
        val bengaliRegular = ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.DEFAULT
        val bengaliBold = Typeface.create(bengaliRegular, Typeface.BOLD)

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        val colorPrimary = Color.parseColor("#0B6E4F")
        val colorPrimaryDark = Color.parseColor("#064E3B")
        val colorMintBg = Color.parseColor("#ECFDF5")
        val colorSurface = Color.parseColor("#F8FAFC")
        val colorBorder = Color.parseColor("#D1E7DD")
        val colorTextDark = Color.parseColor("#0F1F1A")
        val colorTextMuted = Color.parseColor("#4B635A")
        val colorDanger = Color.parseColor("#C62828")
        val colorGold = Color.parseColor("#B45309")

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bengaliBold
            color = Color.WHITE
            textSize = 20f
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bengaliRegular
            color = Color.parseColor("#D1FAE5")
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bengaliBold
            color = colorPrimaryDark
            textSize = 13.5f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bengaliRegular
            color = colorTextDark
            textSize = 10.5f
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bengaliBold
            color = colorTextDark
            textSize = 10.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bengaliRegular
            color = colorTextMuted
            textSize = 9.5f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = colorBorder
        }

        // --- Header Banner ---
        fillPaint.color = colorPrimary
        canvas.drawRoundRect(
            RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 82f),
            12f,
            12f,
            fillPaint
        )
        val monthTitle = BengaliFormat.monthYearLabel(record.month, record.year)
        val dateStr = BengaliFormat.toBengaliDigits(
            SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())
        )
        canvas.drawText("টাকার হিসাব — মাসিক আর্থিক রিপোর্ট", MARGIN + 18f, MARGIN + 34f, titlePaint)
        canvas.drawText("ব্যবহারকারী: সাইম  •  মাস: $monthTitle", MARGIN + 18f, MARGIN + 55f, subtitlePaint)
        canvas.drawText("রিপোর্ট তৈরির তারিখ: $dateStr", MARGIN + 18f, MARGIN + 71f, subtitlePaint)

        var y = MARGIN + 100f
        val contentWidth = PAGE_WIDTH - (MARGIN * 2)

        // --- Executive KPI Cards Row (4 cards) ---
        val cardGap = 8f
        val cardW = (contentWidth - cardGap * 3) / 4f
        val cardH = 58f
        val kpis = listOf(
            Triple("মোট বেতন", BengaliFormat.formatTaka(record.salary), colorPrimaryDark),
            Triple("মোট খরচ", BengaliFormat.formatTaka(record.totalLivingExpenses), colorTextDark),
            Triple("মোট জমানো", BengaliFormat.formatTaka(record.totalKept), colorPrimary),
            Triple(
                "বাকি টাকা",
                BengaliFormat.formatTaka(record.remainingBalance),
                if (record.remainingBalance < 0L) colorDanger else colorGold
            )
        )
        kpis.forEachIndexed { idx, (label, value, accentColor) ->
            val left = MARGIN + idx * (cardW + cardGap)
            val rect = RectF(left, y, left + cardW, y + cardH)
            fillPaint.color = colorMintBg
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

            canvas.drawText(label, left + 10f, y + 20f, mutedPaint)
            val valPaint = Paint(bodyBoldPaint).apply {
                color = accentColor
                textSize = 13.5f
            }
            canvas.drawText(value, left + 10f, y + 43f, valPaint)
        }
        y += cardH + 22f

        // --- Section 1: Expense & Allocation Breakdown Table ---
        canvas.drawText("১. বেতন ও খরচের সম্পূর্ণ বিবরণ ($monthTitle)", MARGIN, y, sectionPaint)
        y += 10f

        val col1X = MARGIN + 10f
        val col2X = PAGE_WIDTH - MARGIN - 110f
        val col3X = PAGE_WIDTH - MARGIN - 12f
        val rightAlignBody = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightAlignBold = Paint(bodyBoldPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightAlignMuted = Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT }

        // Table Header
        fillPaint.color = colorPrimaryDark
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f), 6f, 6f, fillPaint)
        val thPaint = Paint(bodyBoldPaint).apply { color = Color.WHITE }
        val thRightPaint = Paint(thPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("খাত", col1X, y + 16f, thPaint)
        canvas.drawText("বেতনের %", col2X, y + 16f, thRightPaint)
        canvas.drawText("পরিমাণ (৳)", col3X, y + 16f, thRightPaint)
        y += 24f

        val salaryBase = record.salary.coerceAtLeast(1L).toDouble()
        val breakdownRows = listOf(
            Triple("রুম ভাড়া", record.rent, false),
            Triple("মেস ও খাবার", record.messFood, false),
            Triple("বাড়িতে পাঠানো", record.sentHome, false),
            Triple("অন্যান্য খরচ", record.effectiveOtherExpenses, false),
            Triple("নিয়মিত সঞ্চয়", record.savings, false),
            Triple("বেঁচে যাওয়া টাকা → সঞ্চয়ে", record.leftoverToSavings, false),
            Triple("বিনিয়োগ", record.investment, false),
            Triple("এই মাসের মোট জমানো (সঞ্চয় + বিনিয়োগ)", record.totalKept, true),
            Triple("চূড়ান্ত বাকি টাকা", record.remainingBalance, true)
        )

        breakdownRows.forEachIndexed { idx, (label, amount, isHighlight) ->
            val rowH = 22f
            if (isHighlight) {
                fillPaint.color = colorMintBg
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, fillPaint)
            } else if (idx % 2 == 1) {
                fillPaint.color = colorSurface
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, fillPaint)
            }
            canvas.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)

            val pct = (amount.toDouble() / salaryBase) * 100.0
            val labelP = if (isHighlight) bodyBoldPaint else bodyPaint
            val amountP = if (isHighlight) {
                Paint(rightAlignBold).apply {
                    color = if (amount < 0L) colorDanger else colorPrimaryDark
                }
            } else {
                rightAlignBody
            }
            canvas.drawText(label, col1X, y + 15f, labelP)
            canvas.drawText(BengaliFormat.formatPercent(pct, 1), col2X, y + 15f, rightAlignMuted)
            canvas.drawText(BengaliFormat.formatTaka(amount), col3X, y + 15f, amountP)
            y += rowH
        }
        y += 20f

        // --- Section 2: Custom Variable Expense Items (if any) ---
        if (record.customExpenses.isNotEmpty()) {
            if (y > PAGE_HEIGHT - 170f) {
                drawFooter(canvas, pageNumber, mutedPaint)
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN + 10f
            }

            canvas.drawText("২. অন্যান্য অতিরিক্ত খরচের খাতসমূহ", MARGIN, y, sectionPaint)
            y += 10f

            fillPaint.color = Color.parseColor("#0F766E")
            canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f), 6f, 6f, fillPaint)
            canvas.drawText("খরচের খাত", col1X, y + 15f, thPaint)
            canvas.drawText("বিবরণ", MARGIN + 175f, y + 15f, thPaint)
            canvas.drawText("পরিমাণ (৳)", col3X, y + 15f, thRightPaint)
            y += 22f

            record.customExpenses.forEachIndexed { idx, item ->
                if (y > PAGE_HEIGHT - 90f) {
                    drawFooter(canvas, pageNumber, mutedPaint)
                    document.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    y = MARGIN + 10f
                }
                val rowH = 21f
                if (idx % 2 == 1) {
                    fillPaint.color = colorSurface
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, fillPaint)
                }
                canvas.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)
                canvas.drawText(item.category, col1X, y + 14.5f, bodyBoldPaint)
                val desc = if (item.note.isBlank()) "—" else item.note.take(40)
                canvas.drawText(desc, MARGIN + 175f, y + 14.5f, mutedPaint)
                canvas.drawText(BengaliFormat.formatTaka(item.amount), col3X, y + 14.5f, rightAlignBody)
                y += rowH
            }
            y += 18f
        }

        // --- Section 3: Cumulative Savings & Goals Summary ---
        if (y > PAGE_HEIGHT - 190f) {
            drawFooter(canvas, pageNumber, mutedPaint)
            document.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            page = document.startPage(pageInfo)
            canvas = page.canvas
            y = MARGIN + 10f
        }

        val goalsHeadingNum = if (record.customExpenses.isNotEmpty()) "৩" else "২"
        canvas.drawText("$goalsHeadingNum. সর্বমোট সঞ্চয় ও লক্ষ্যের সারসংক্ষেপ", MARGIN, y, sectionPaint)
        y += 12f

        val boxRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 116f)
        fillPaint.color = colorMintBg
        canvas.drawRoundRect(boxRect, 10f, 10f, fillPaint)
        canvas.drawRoundRect(boxRect, 10f, 10f, strokePaint)

        val line1Y = y + 20f
        canvas.drawText(
            "সর্বমোট সঞ্চয়: ${BengaliFormat.formatTaka(summary.totalSavings)}",
            MARGIN + 14f,
            line1Y,
            bodyBoldPaint
        )
        canvas.drawText(
            "সর্বমোট বিনিয়োগ: ${BengaliFormat.formatTaka(summary.totalInvestment)}",
            MARGIN + 200f,
            line1Y,
            bodyBoldPaint
        )
        canvas.drawText(
            "মোট জমানো: ${BengaliFormat.formatTaka(summary.totalKept)}",
            PAGE_WIDTH - MARGIN - 14f,
            line1Y,
            rightAlignBold
        )

        // Emergency fund progress bar
        val barLeft = MARGIN + 14f
        val barWidth = contentWidth - 28f
        val efLabelY = y + 44f
        canvas.drawText(
            "জরুরি তহবিল: ${BengaliFormat.formatTaka(summary.emergencyCurrent)} / ${BengaliFormat.formatTaka(summary.emergencyGoal)} (${BengaliFormat.formatPercent(summary.emergencyPercent, 1)}) • বাকি ${BengaliFormat.formatTaka(summary.emergencyRemaining)}",
            barLeft,
            efLabelY,
            bodyPaint
        )
        drawProgressBar(
            canvas = canvas,
            left = barLeft,
            top = efLabelY + 6f,
            width = barWidth,
            height = 9f,
            fraction = (summary.emergencyPercent / 100.0).toFloat().coerceIn(0f, 1f),
            trackColor = colorBorder,
            fillColor = colorPrimary
        )

        // Long-term goal progress bar
        val ltLabelY = y + 84f
        canvas.drawText(
            "দীর্ঘমেয়াদী লক্ষ্য: ${BengaliFormat.formatTaka(summary.longTermCurrent)} / ${BengaliFormat.formatTaka(summary.longTermGoal)} (${BengaliFormat.formatPercent(summary.longTermPercent, 2)})",
            barLeft,
            ltLabelY,
            bodyPaint
        )
        drawProgressBar(
            canvas = canvas,
            left = barLeft,
            top = ltLabelY + 6f,
            width = barWidth,
            height = 9f,
            fraction = (summary.longTermPercent / 100.0).toFloat().coerceIn(0f, 1f),
            trackColor = colorBorder,
            fillColor = colorGold
        )

        y += 132f

        // --- Note Box (if present) ---
        if (record.note.isNotBlank() && y < PAGE_HEIGHT - 75f) {
            val noteRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f)
            fillPaint.color = Color.parseColor("#FFFBEB")
            canvas.drawRoundRect(noteRect, 8f, 8f, fillPaint)
            val noteBorder = Paint(strokePaint).apply { color = Color.parseColor("#FDE68A") }
            canvas.drawRoundRect(noteRect, 8f, 8f, noteBorder)
            canvas.drawText("মাসের নোট:", MARGIN + 12f, y + 18f, bodyBoldPaint)
            canvas.drawText(record.note.take(88), MARGIN + 12f, y + 36f, bodyPaint)
        }

        drawFooter(canvas, pageNumber, mutedPaint)
        document.finishPage(page)
        return document
    }

    private fun drawProgressBar(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        fraction: Float,
        trackColor: Int,
        fillColor: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        paint.color = trackColor
        canvas.drawRoundRect(RectF(left, top, left + width, top + height), height / 2f, height / 2f, paint)
        if (fraction > 0f) {
            paint.color = fillColor
            val fillW = (width * fraction).coerceAtLeast(height)
            canvas.drawRoundRect(RectF(left, top, left + fillW, top + height), height / 2f, height / 2f, paint)
        }
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int, mutedPaint: Paint) {
        val footerY = PAGE_HEIGHT - 22f
        val linePaint = Paint().apply {
            color = Color.parseColor("#D1E7DD")
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN, footerY - 12f, PAGE_WIDTH - MARGIN, footerY - 12f, linePaint)
        canvas.drawText("টাকার হিসাব • সাইমের ব্যক্তিগত আর্থিক প্রতিবেদন", MARGIN, footerY, mutedPaint)
        val rightMuted = Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(
            "পৃষ্ঠা ${BengaliFormat.toBengaliDigits(pageNumber.toString())}",
            PAGE_WIDTH - MARGIN,
            footerY,
            rightMuted
        )
    }

    fun writeMonthlyPdfToStream(
        context: Context,
        record: MonthlyRecord,
        summary: DashboardSummary,
        outputStream: OutputStream
    ) {
        val doc = buildMonthlyPdf(context, record, summary)
        try {
            doc.writeTo(outputStream)
        } finally {
            doc.close()
        }
    }

    fun printMonthlyPdf(
        context: Context,
        record: MonthlyRecord,
        summary: DashboardSummary
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "টাকার_হিসাব_${record.year}_${record.month.toString().padStart(2, '0')}"

        val adapter = object : PrintDocumentAdapter() {
            private var generatedDoc: PdfDocument? = null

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
                generatedDoc?.close()
                generatedDoc = buildMonthlyPdf(context, record, summary)
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(generatedDoc?.pages?.size ?: 1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        generatedDoc?.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    generatedDoc?.close()
                    generatedDoc = null
                }
            }

            override fun onFinish() {
                generatedDoc?.close()
                generatedDoc = null
            }
        }

        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
