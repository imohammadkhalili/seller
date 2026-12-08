package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.CurrencyUnit
import com.example.model.InvoicePdfData
import java.io.File
import java.io.FileOutputStream

/**
 * Generates clean, printable multi-page A4 Persian RTL PDF invoices using Android's PdfDocument,
 * styled with the bundled Yekan typeface, Sky-Blue-to-Mint header gradient, and Store Profile branding.
 */
object InvoicePdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun generateAndGetUri(
        context: Context,
        invoice: InvoicePdfData,
        currencyLabel: String,
        usePersianDigits: Boolean,
        storeName: String = "",
        storePhone: String = "",
        storeAddress: String = "",
        storeLogoPath: String = ""
    ): Uri {
        val pdfDocument = PdfDocument()
        val baseTypeface = ResourcesCompat.getFont(context, R.font.yekan) ?: Typeface.DEFAULT
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)
        val allowDec = invoice.currency == CurrencyUnit.USD

        val primaryColor = Color.rgb(59, 123, 246)
        val mintAccent = Color.rgb(56, 198, 136)
        val darkText = Color.rgb(20, 27, 52)
        val mutedText = Color.rgb(107, 119, 148)
        val softBg = Color.rgb(244, 246, 250)
        val headerRowBg = Color.rgb(229, 244, 242)
        val borderColor = Color.rgb(224, 232, 245)
        val dangerColor = Color.rgb(224, 72, 104)

        val rightEdge = PAGE_WIDTH - MARGIN
        val contentWidth = PAGE_WIDTH - (MARGIN * 2)

        val logoBitmap: Bitmap? = if (storeLogoPath.isNotBlank()) {
            val f = File(storeLogoPath)
            if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() else null
        } else null

        var pageNumber = 1
        var currentPage = pdfDocument.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        )
        var canvas: Canvas = currentPage.canvas

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 9.5f
            typeface = baseTypeface
            textAlign = Paint.Align.CENTER
        }
        val footerBaseText = if (storeName.isNotBlank()) {
            "$storeName  •  از خرید شما سپاسگزاریم"
        } else {
            "صادر شده توسط اپلیکیشن Seller  •  از خرید شما سپاسگزاریم"
        }

        fun drawPageFooter(targetCanvas: Canvas, pgNum: Int) {
            val pgLabel = PricingEngine.formatCount(pgNum, usePersianDigits)
            targetCanvas.drawText(
                "$footerBaseText  •  صفحه $pgLabel",
                MARGIN + (contentWidth / 2f),
                PAGE_HEIGHT - 26f,
                footerPaint
            )
        }

        val colRowX = rightEdge - 10f
        val colNameX = rightEdge - 42f
        val colQtyX = MARGIN + 225f
        val colUnitX = MARGIN + 170f
        val colTotalX = MARGIN + 82f

        val colHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 10.5f
            typeface = boldTypeface
            textAlign = Paint.Align.RIGHT
        }

        fun drawItemsTableHeader(targetCanvas: Canvas, topY: Float): Float {
            val headerRect = RectF(MARGIN, topY, rightEdge, topY + 28f)
            val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = headerRowBg }
            targetCanvas.drawRoundRect(headerRect, 8f, 8f, tableHeaderBg)

            val headerTextY = topY + 18f
            targetCanvas.drawText("ردیف", colRowX, headerTextY, colHeaderPaint)
            targetCanvas.drawText("نام کالا", colNameX, headerTextY, colHeaderPaint)
            targetCanvas.drawText("تعداد", colQtyX, headerTextY, colHeaderPaint)
            targetCanvas.drawText("فی ($currencyLabel)", colUnitX, headerTextY, colHeaderPaint)
            targetCanvas.drawText("مبلغ کل", colTotalX, headerTextY, colHeaderPaint)
            return topY + 34f
        }

        fun startNextPage(includeTableHeader: Boolean): Float {
            drawPageFooter(canvas, pageNumber)
            pdfDocument.finishPage(currentPage)
            pageNumber += 1
            currentPage = pdfDocument.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            canvas = currentPage.canvas
            val headerTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedText
                textSize = 10f
                typeface = boldTypeface
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(
                "ادامه فاکتور شماره ${invoice.invoiceId}",
                rightEdge,
                MARGIN + 12f,
                headerTitle
            )
            var nextY = MARGIN + 24f
            if (includeTableHeader) {
                nextY = drawItemsTableHeader(canvas, nextY)
            }
            return nextY
        }

        // 1. Header Banner with clean 2-shade monochromatic blue gradient
        val hasStoreContact = storePhone.isNotBlank() || storeAddress.isNotBlank()
        val bannerHeight = if (hasStoreContact) 104f else 84f
        val bannerRect = RectF(MARGIN, MARGIN, rightEdge, MARGIN + bannerHeight)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                MARGIN,
                MARGIN,
                rightEdge,
                MARGIN + bannerHeight,
                intArrayOf(Color.rgb(47, 111, 237), Color.rgb(98, 152, 250)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(bannerRect, 16f, 16f, bannerPaint)

        var textRightAnchor = rightEdge - 18f
        if (logoBitmap != null) {
            val logoSize = 58f
            val logoRight = rightEdge - 16f
            val logoLeft = logoRight - logoSize
            val logoTop = MARGIN + (bannerHeight - logoSize) / 2f
            val logoRect = RectF(logoLeft, logoTop, logoRight, logoTop + logoSize)

            val logoBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(logoRect, 12f, 12f, logoBgPaint)

            val innerRect = RectF(logoLeft + 3f, logoTop + 3f, logoRight - 3f, logoTop + logoSize - 3f)
            canvas.save()
            val clipPath = Path().apply { addRoundRect(innerRect, 10f, 10f, Path.Direction.CW) }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(logoBitmap, null, innerRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()

            textRightAnchor = logoLeft - 14f
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = boldTypeface
            textAlign = Paint.Align.RIGHT
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(240, 255, 255, 255)
            textSize = 10.5f
            typeface = baseTypeface
            textAlign = Paint.Align.RIGHT
        }
        val metaLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f
            typeface = baseTypeface
            textAlign = Paint.Align.LEFT
        }

        val effectiveStoreTitle = storeName.trim().ifBlank { "Seller" }
        val dateDisplay = JalaliCalendar.formatDateForDisplay(invoice.saleDate, usePersianDigits)
        val timeDisplay = JalaliCalendar.formatTimeForDisplay(invoice.saleTime, usePersianDigits)

        canvas.drawText(
            if (storeName.isNotBlank()) effectiveStoreTitle else "فاکتور فروش Seller",
            textRightAnchor,
            MARGIN + 34f,
            titlePaint
        )
        canvas.drawText(
            if (storeName.isNotBlank()) "فاکتور رسمی فروش کالا" else "رسید رسمی فروش کالا",
            textRightAnchor,
            MARGIN + 54f,
            subtitlePaint
        )

        if (hasStoreContact) {
            val phoneFormatted = if (storePhone.isNotBlank()) {
                val ph = if (usePersianDigits) PricingEngine.toPersianDigits(storePhone) else storePhone
                "تلفن: $ph"
            } else ""
            val addrFormatted = if (storeAddress.isNotBlank()) storeAddress.take(46) else ""
            val contactLine = listOf(phoneFormatted, addrFormatted)
                .filter { it.isNotBlank() }
                .joinToString("  •  ")
            canvas.drawText(contactLine, textRightAnchor, MARGIN + 82f, subtitlePaint)
        }

        canvas.drawText("شماره فاکتور: ${invoice.invoiceId}", MARGIN + 18f, MARGIN + 34f, metaLeftPaint)
        canvas.drawText("تاریخ: $dateDisplay   ساعت: $timeDisplay", MARGIN + 18f, MARGIN + 56f, metaLeftPaint)

        var y = MARGIN + bannerHeight + 18f

        // 2. Customer Info Box (if available)
        val hasCustomerInfo = invoice.customerName.isNotBlank() ||
            invoice.customerPhone.isNotBlank() ||
            invoice.customerAddress.isNotBlank()
        if (hasCustomerInfo) {
            val boxHeight = if (invoice.customerAddress.isNotBlank()) 68f else 46f
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderColor
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val custRect = RectF(MARGIN, y, rightEdge, y + boxHeight)
            canvas.drawRoundRect(custRect, 12f, 12f, boxPaint)
            canvas.drawRoundRect(custRect, 12f, 12f, strokePaint)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 11.5f
                typeface = boldTypeface
                textAlign = Paint.Align.RIGHT
            }
            val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedText
                textSize = 10.5f
                typeface = baseTypeface
                textAlign = Paint.Align.RIGHT
            }

            val nameStr = invoice.customerName.ifBlank { "مشتری" }
            val phonePart = if (invoice.customerPhone.isNotBlank()) {
                val ph = if (usePersianDigits) PricingEngine.toPersianDigits(invoice.customerPhone) else invoice.customerPhone
                "   •   تماس: $ph"
            } else ""
            canvas.drawText("خریدار: $nameStr$phonePart", rightEdge - 14f, y + 24f, labelPaint)
            if (invoice.customerAddress.isNotBlank()) {
                canvas.drawText("آدرس: ${invoice.customerAddress.take(75)}", rightEdge - 14f, y + 48f, infoPaint)
            }
            y += boxHeight + 16f
        }

        // 3. Items Table with Full Multi-Page Pagination
        y = drawItemsTableHeader(canvas, y)

        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 10.5f
            typeface = baseTypeface
            textAlign = Paint.Align.RIGHT
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            strokeWidth = 0.8f
        }

        invoice.items.forEachIndexed { idx, item ->
            if (y > PAGE_HEIGHT - 86f) {
                y = startNextPage(includeTableHeader = true)
            }
            val rowNum = PricingEngine.formatCount(idx + 1, usePersianDigits)
            val qtyStr = PricingEngine.formatCount(item.quantity, usePersianDigits)
            val unitStr = PricingEngine.formatMoney(item.unitFinalSalePrice, usePersianDigits, allowDec)
            val rowTotalStr = PricingEngine.formatMoney(item.grossSalePrice, usePersianDigits, allowDec)

            canvas.drawText(rowNum, colRowX, y + 14f, rowPaint)
            canvas.drawText(item.productName.take(32), colNameX, y + 14f, rowPaint)
            canvas.drawText(qtyStr, colQtyX, y + 14f, rowPaint)
            canvas.drawText(unitStr, colUnitX, y + 14f, rowPaint)
            canvas.drawText(rowTotalStr, colTotalX, y + 14f, rowPaint)

            y += 24f
            canvas.drawLine(MARGIN, y, rightEdge, y, dividerPaint)
            y += 6f
        }

        y += 12f

        // 4. Financial Summary Box (auto-moves to next page if insufficient vertical space)
        val summaryRows = mutableListOf<Triple<String, String, Int>>()
        summaryRows.add(
            Triple(
                "جمع کل کالاها:",
                "${PricingEngine.formatMoney(invoice.grossSubtotal, usePersianDigits, allowDec)} $currencyLabel",
                darkText
            )
        )
        if (invoice.totalDiscount > 0.0) {
            summaryRows.add(
                Triple(
                    "تخفیف اعمال‌شده:",
                    "-${PricingEngine.formatMoney(invoice.totalDiscount, usePersianDigits, allowDec)} $currencyLabel",
                    mintAccent
                )
            )
        }
        summaryRows.add(
            Triple(
                "مبلغ نهایی قابل پرداخت:",
                "${PricingEngine.formatMoney(invoice.finalTotal, usePersianDigits, allowDec)} $currencyLabel",
                primaryColor
            )
        )
        if (invoice.cashPaid > 0.0) {
            summaryRows.add(
                Triple(
                    "پرداخت نقدی:",
                    "${PricingEngine.formatMoney(invoice.cashPaid, usePersianDigits, allowDec)} $currencyLabel",
                    darkText
                )
            )
        }
        if (invoice.nonCashPaid > 0.0) {
            summaryRows.add(
                Triple(
                    "پرداخت غیرنقدی:",
                    "${PricingEngine.formatMoney(invoice.nonCashPaid, usePersianDigits, allowDec)} $currencyLabel",
                    darkText
                )
            )
        }
        if (invoice.debtAmount > 0.0) {
            summaryRows.add(
                Triple(
                    "مانده بدهی (نسیه):",
                    "${PricingEngine.formatMoney(invoice.debtAmount, usePersianDigits, allowDec)} $currencyLabel",
                    dangerColor
                )
            )
        }

        val summaryBoxHeight = 20f + (summaryRows.size * 24f)
        val neededBottomSpace = summaryBoxHeight + (if (invoice.customerNote.isNotBlank()) 52f else 36f)
        if (y + neededBottomSpace > PAGE_HEIGHT - 36f) {
            y = startNextPage(includeTableHeader = false)
        }

        val summaryRect = RectF(MARGIN, y, rightEdge, y + summaryBoxHeight)
        val summaryBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg }
        val summaryBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRoundRect(summaryRect, 12f, 12f, summaryBgPaint)
        canvas.drawRoundRect(summaryRect, 12f, 12f, summaryBorderPaint)

        var sy = y + 26f
        summaryRows.forEach { (label, value, valueColor) ->
            val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkText
                textSize = 11.5f
                typeface = boldTypeface
                textAlign = Paint.Align.RIGHT
            }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = valueColor
                textSize = 12f
                typeface = boldTypeface
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText(label, rightEdge - 16f, sy, lblPaint)
            canvas.drawText(value, MARGIN + 16f, sy, valPaint)
            sy += 24f
        }

        y += summaryBoxHeight + 18f

        if (invoice.customerNote.isNotBlank()) {
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedText
                textSize = 10.5f
                typeface = baseTypeface
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("یادداشت: ${invoice.customerNote}", rightEdge, y, notePaint)
        }

        drawPageFooter(canvas, pageNumber)
        pdfDocument.finishPage(currentPage)
        logoBitmap?.recycle()

        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val safeId = invoice.invoiceId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "Seller_Invoice_$safeId.pdf")
        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }
}
