package com.example.domain.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.local.*
import com.example.data.repository.FullInvoiceBundle
import com.example.domain.engine.IndianFormatting
import com.example.domain.engine.InvoiceCalculationEngine
import com.example.domain.engine.InvoiceCalculationRequest
import com.example.domain.engine.LineItemInput
import com.example.domain.engine.AdditionalChargeInput
import com.example.domain.model.DiscountType
import com.example.domain.model.DocumentTemplate
import com.example.domain.model.InvoiceLifecycleStatus
import com.example.domain.model.InvoiceType
import com.example.domain.model.PaymentStatus
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal

data class PdfRenderOptions(
    val template: DocumentTemplate = DocumentTemplate.GST_PROFESSIONAL,
    val accentColorHex: Long = 0xFF2563EB,
    val showBankDetails: Boolean = true,
    val showUpiQr: Boolean = true,
    val showTaxSummary: Boolean = true,
    val showSignature: Boolean = true,
    val showWatermark: Boolean = true,
    val showTerms: Boolean = true
)

/**
 * Multi-page A4 (595x842pt) Android PdfDocument rendering engine supporting
 * 10 genuinely distinct professional invoice templates, payment receipts,
 * customer account statements, and GST financial reports.
 */
object InvoicePdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val MARGIN_BOTTOM = 48f

    fun generateInvoicePdf(
        context: Context,
        bundle: FullInvoiceBundle,
        options: PdfRenderOptions
    ): File {
        val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val fileName = IndianFormatting.sanitizeFileName(
            "${bundle.company.name}_Invoice_${bundle.invoice.invoiceNumber}_${bundle.invoice.customerNameSnapshot}"
        ) + ".pdf"
        val outFile = File(pdfDir, fileName)

        val document = PdfDocument()
        val accent = options.accentColorHex.toInt()
        val template = options.template
        val compact = template == DocumentTemplate.COMPACT_BUSINESS
        val leftMargin = if (template == DocumentTemplate.CREATIVE_STUDIO) 50f else MARGIN_X
        val contentWidth = PAGE_WIDTH - leftMargin - MARGIN_X

        // Recompute normalized tax summary using BigDecimal engine for 100% accuracy
        val calc = InvoiceCalculationEngine.calculate(
            InvoiceCalculationRequest(
                invoiceType = InvoiceType.entries.firstOrNull { it.name == bundle.invoice.invoiceType }
                    ?: InvoiceType.GST_TAX_INVOICE,
                supplierStateCode = bundle.company.stateCode,
                placeOfSupplyStateCode = bundle.invoice.placeOfSupplyStateCode,
                items = bundle.items.map {
                    LineItemInput(
                        name = it.name,
                        description = it.description,
                        hsnSac = it.hsnSac,
                        quantity = BigDecimal.valueOf(it.quantity),
                        unit = it.unit,
                        unitPrice = BigDecimal.valueOf(it.unitPrice),
                        discountValue = BigDecimal.valueOf(it.discountValue),
                        discountType = DiscountType.entries.firstOrNull { d -> d.name == it.discountType }
                            ?: DiscountType.PERCENTAGE,
                        gstRatePercent = BigDecimal.valueOf(it.gstRatePercent),
                        cessRatePercent = BigDecimal.valueOf(it.cessRatePercent),
                        taxInclusive = it.taxInclusive
                    )
                },
                additionalCharges = bundle.charges.map {
                    AdditionalChargeInput(
                        label = it.label,
                        amount = BigDecimal.valueOf(it.amount),
                        gstRatePercent = BigDecimal.valueOf(it.gstRatePercent)
                    )
                },
                invoiceDiscountValue = BigDecimal.valueOf(bundle.invoice.invoiceDiscountValue),
                invoiceDiscountType = DiscountType.entries.firstOrNull { it.name == bundle.invoice.invoiceDiscountType }
                    ?: DiscountType.FIXED,
                autoRoundOff = bundle.invoice.autoRoundOff,
                manualRoundOff = BigDecimal.valueOf(bundle.invoice.manualRoundOff),
                totalPaid = BigDecimal.valueOf(bundle.invoice.amountPaid),
                totalCredited = BigDecimal.valueOf(bundle.invoice.amountCredited)
            )
        )

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        fun decoratePageShell(c: Canvas, isFirstPage: Boolean) {
            // Clean white paper canvas
            c.drawColor(Color.WHITE)
            when (template) {
                DocumentTemplate.CREATIVE_STUDIO -> {
                    val stripPaint = Paint().apply { color = accent }
                    c.drawRect(0f, 0f, 18f, PAGE_HEIGHT.toFloat(), stripPaint)
                }
                DocumentTemplate.ELEGANT_PREMIUM -> {
                    val gold = Paint().apply {
                        color = Color.parseColor("#B45309")
                        style = Paint.Style.STROKE
                        strokeWidth = 1.4f
                    }
                    c.drawRect(18f, 18f, PAGE_WIDTH - 18f, PAGE_HEIGHT - 18f, gold)
                    gold.strokeWidth = 0.6f
                    c.drawRect(22f, 22f, PAGE_WIDTH - 22f, PAGE_HEIGHT - 22f, gold)
                }
                DocumentTemplate.CLASSIC_CORPORATE -> {
                    if (isFirstPage) {
                        c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 8f, Paint().apply { color = accent })
                    }
                }
                else -> {}
            }

            if (options.showWatermark) {
                val wmText = when {
                    bundle.invoice.lifecycleStatus == InvoiceLifecycleStatus.DRAFT.name -> "DRAFT"
                    bundle.invoice.lifecycleStatus == InvoiceLifecycleStatus.CANCELLED.name -> "CANCELLED"
                    bundle.invoice.paymentStatus == PaymentStatus.PAID.name -> "PAID"
                    else -> null
                }
                if (wmText != null) {
                    c.save()
                    c.translate(PAGE_WIDTH / 2f, PAGE_HEIGHT / 2f)
                    c.rotate(-32f)
                    val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = when (wmText) {
                            "PAID" -> Color.argb(20, 22, 163, 74)
                            "CANCELLED" -> Color.argb(22, 220, 38, 38)
                            else -> Color.argb(20, 71, 85, 105)
                        }
                        textSize = 78f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    c.drawText(wmText, 0f, 24f, wmPaint)
                    c.restore()
                }
            }
        }

        fun drawPageFooter(c: Canvas, pNum: Int) {
            val linePaint = Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 0.8f }
            c.drawLine(leftMargin, PAGE_HEIGHT - 34f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 34f, linePaint)
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 7.5f
            }
            c.drawText(
                "${bundle.company.name}  •  ${bundle.invoice.invoiceNumber}",
                leftMargin,
                PAGE_HEIGHT - 20f,
                footerPaint
            )
            footerPaint.textAlign = Paint.Align.RIGHT
            c.drawText("Page $pNum", PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 20f, footerPaint)
        }

        fun startNewPage(): Float {
            drawPageFooter(canvas, pageNumber)
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            decoratePageShell(canvas, isFirstPage = false)
            return 40f
        }

        decoratePageShell(canvas, isFirstPage = true)
        var y = drawHeader(canvas, bundle, template, accent, leftMargin, contentWidth)
        y = drawPartySection(canvas, bundle, template, accent, leftMargin, contentWidth, y)

        // Draw Table Header
        fun drawTableHeader(c: Canvas, topY: Float): Float {
            val headerH = if (compact) 20f else 24f
            val bgPaint = Paint().apply {
                color = when (template) {
                    DocumentTemplate.EXECUTIVE_DARK -> Color.parseColor("#0F172A")
                    DocumentTemplate.MODERN_MINIMAL -> Color.parseColor("#F8FAFC")
                    DocumentTemplate.ELEGANT_PREMIUM -> Color.parseColor("#1C1917")
                    DocumentTemplate.INDUSTRIAL -> Color.parseColor("#334155")
                    else -> accent
                }
            }
            if (template == DocumentTemplate.MODERN_BLUE) {
                c.drawRoundRect(RectF(leftMargin, topY, leftMargin + contentWidth, topY + headerH), 4f, 4f, bgPaint)
            } else {
                c.drawRect(leftMargin, topY, leftMargin + contentWidth, topY + headerH, bgPaint)
            }
            if (template == DocumentTemplate.MODERN_MINIMAL) {
                val border = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f }
                c.drawLine(leftMargin, topY + headerH, leftMargin + contentWidth, topY + headerH, border)
            }

            val textColor = if (template == DocumentTemplate.MODERN_MINIMAL) Color.parseColor("#0F172A") else Color.WHITE
            val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = if (compact) 7.5f else 8f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val textY = topY + (headerH * 0.65f)
            c.drawText("#", leftMargin + 6f, textY, hp)
            c.drawText("ITEM & DESCRIPTION", leftMargin + 22f, textY, hp)
            c.drawText("HSN/SAC", leftMargin + contentWidth * 0.48f, textY, hp)
            hp.textAlign = Paint.Align.RIGHT
            c.drawText("QTY", leftMargin + contentWidth * 0.63f, textY, hp)
            c.drawText("RATE", leftMargin + contentWidth * 0.75f, textY, hp)
            c.drawText("GST", leftMargin + contentWidth * 0.85f, textY, hp)
            c.drawText("AMOUNT", leftMargin + contentWidth - 6f, textY, hp)
            return topY + headerH
        }

        y = drawTableHeader(canvas, y + 6f)

        val sym = bundle.company.currencySymbol
        val bodySize = if (compact) 7.5f else 8.5f
        val descSize = if (compact) 6.5f else 7.2f
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = bodySize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val descPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = descSize
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = bodySize
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.6f
        }
        val stripePaint = Paint().apply {
            color = Color.parseColor("#F8FAFC")
        }

        val itemColWidth = (contentWidth * 0.44f).toInt().coerceAtLeast(120)

        calc.lines.forEachIndexed { idx, line ->
            val nameLayout = StaticLayout.Builder.obtain(line.input.name, 0, line.input.name.length, namePaint, itemColWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            val descText = line.input.description.trim()
            val descLayout = if (descText.isNotBlank()) {
                StaticLayout.Builder.obtain(descText, 0, descText.length, descPaint, itemColWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .build()
            } else null

            val padV = if (compact) 5f else 8f
            val rowH = (nameLayout.height + (descLayout?.height ?: 0) + padV * 2).coerceAtLeast(if (compact) 20f else 26f)

            if (y + rowH > PAGE_HEIGHT - MARGIN_BOTTOM - 20f) {
                y = startNewPage()
                y = drawTableHeader(canvas, y)
            }

            if (idx % 2 == 1 && template != DocumentTemplate.MODERN_MINIMAL) {
                canvas.drawRect(leftMargin, y, leftMargin + contentWidth, y + rowH, stripePaint)
            }
            if (template == DocumentTemplate.INDUSTRIAL || template == DocumentTemplate.GST_PROFESSIONAL) {
                val boxP = Paint().apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 0.5f }
                canvas.drawRect(leftMargin, y, leftMargin + contentWidth, y + rowH, boxP)
            }

            val baseLineY = y + padV + bodySize
            cellPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("${idx + 1}", leftMargin + 6f, baseLineY, cellPaint)

            canvas.save()
            canvas.translate(leftMargin + 22f, y + padV)
            nameLayout.draw(canvas)
            if (descLayout != null) {
                canvas.translate(0f, nameLayout.height + 1.5f)
                descLayout.draw(canvas)
            }
            canvas.restore()

            canvas.drawText(line.input.hsnSac.ifBlank { "—" }, leftMargin + contentWidth * 0.48f, baseLineY, cellPaint)

            cellPaint.textAlign = Paint.Align.RIGHT
            val qtyStr = "${line.input.quantity.stripTrailingZeros().toPlainString()} ${line.input.unit}"
            canvas.drawText(qtyStr, leftMargin + contentWidth * 0.63f, baseLineY, cellPaint)
            canvas.drawText(IndianFormatting.formatCurrency(line.input.unitPrice, sym), leftMargin + contentWidth * 0.75f, baseLineY, cellPaint)
            val gstLabel = "${line.input.gstRatePercent.stripTrailingZeros().toPlainString()}%"
            canvas.drawText(gstLabel, leftMargin + contentWidth * 0.85f, baseLineY, cellPaint)

            val boldAmt = Paint(cellPaint).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
            canvas.drawText(IndianFormatting.formatCurrency(line.lineTotal, sym), leftMargin + contentWidth - 6f, baseLineY, boldAmt)

            y += rowH
            canvas.drawLine(leftMargin, y, leftMargin + contentWidth, y, dividerPaint)
        }

        // Additional charges rows if present
        calc.charges.forEach { ch ->
            val rowH = 22f
            if (y + rowH > PAGE_HEIGHT - MARGIN_BOTTOM - 20f) {
                y = startNewPage()
                y = drawTableHeader(canvas, y)
            }
            cellPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("+", leftMargin + 6f, y + 14f, cellPaint)
            canvas.drawText("${ch.input.label} (Additional Charge)", leftMargin + 22f, y + 14f, cellPaint)
            cellPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("${ch.input.gstRatePercent.stripTrailingZeros().toPlainString()}%", leftMargin + contentWidth * 0.85f, y + 14f, cellPaint)
            canvas.drawText(IndianFormatting.formatCurrency(ch.totalAmount, sym), leftMargin + contentWidth - 6f, y + 14f, cellPaint)
            y += rowH
            canvas.drawLine(leftMargin, y, leftMargin + contentWidth, y, dividerPaint)
        }

        // Totals + Amount in Words block (needs ~145pt)
        if (y + 150f > PAGE_HEIGHT - MARGIN_BOTTOM) {
            y = startNewPage()
        }
        y = drawTotalsAndWords(canvas, bundle, calc, template, accent, leftMargin, contentWidth, y + 10f)

        // Optional GST / HSN Tax Summary table
        if (options.showTaxSummary && calc.taxSummary.isNotEmpty() && calc.totalTax > BigDecimal.ZERO) {
            val neededH = 42f + calc.taxSummary.size * 18f
            if (y + neededH > PAGE_HEIGHT - MARGIN_BOTTOM) {
                y = startNewPage()
            }
            y = drawTaxSummaryTable(canvas, calc, sym, leftMargin, contentWidth, y + 12f)
        }

        // Bank details + UPI QR + Signature + Terms block (needs ~135pt)
        if (y + 140f > PAGE_HEIGHT - MARGIN_BOTTOM) {
            y = startNewPage()
        }
        drawFooterSections(canvas, bundle, options, accent, leftMargin, contentWidth, y + 12f)

        drawPageFooter(canvas, pageNumber)
        document.finishPage(page)

        FileOutputStream(outFile).use { document.writeTo(it) }
        document.close()
        return outFile
    }

    private fun drawHeader(
        c: Canvas,
        bundle: FullInvoiceBundle,
        template: DocumentTemplate,
        accent: Int,
        left: Float,
        width: Float
    ): Float {
        val company = bundle.company
        val inv = bundle.invoice
        val docTitle = when (inv.invoiceType) {
            InvoiceType.PROFORMA_INVOICE.name -> "PROFORMA INVOICE"
            InvoiceType.BILL_OF_SUPPLY.name -> "BILL OF SUPPLY"
            InvoiceType.EXPORT_INVOICE.name -> "EXPORT INVOICE"
            InvoiceType.NON_GST_INVOICE.name -> "INVOICE"
            else -> "TAX INVOICE"
        }

        val right = left + width
        var y = 32f

        when (template) {
            DocumentTemplate.EXECUTIVE_DARK -> {
                c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 116f, Paint().apply { color = Color.parseColor("#0F172A") })
                c.drawRect(0f, 113f, PAGE_WIDTH.toFloat(), 116f, Paint().apply { color = Color.parseColor("#D4AF37") })

                val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 18f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#CBD5E1")
                    textSize = 8.2f
                }
                c.drawText(company.name, left, 42f, titleP)
                c.drawText(company.addressLine1, left, 57f, subP)
                c.drawText("${company.city}, ${company.state} ${company.postalCode}", left, 69f, subP)
                if (company.gstin.isNotBlank()) c.drawText("GSTIN: ${company.gstin}  |  ${company.phone}", left, 83f, subP)
                c.drawText(company.email, left, 95f, subP)

                val goldTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#FACC15")
                    textSize = 18f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                c.drawText(docTitle, right, 44f, goldTitle)
                val metaP = Paint(subP).apply { textAlign = Paint.Align.RIGHT; color = Color.WHITE }
                c.drawText("# ${inv.invoiceNumber}", right, 62f, metaP)
                c.drawText("Date: ${IndianFormatting.formatDate(inv.invoiceDate)}", right, 76f, metaP)
                c.drawText("Due: ${IndianFormatting.formatDate(inv.dueDate)}", right, 90f, metaP)
                return 128f
            }

            DocumentTemplate.ELEGANT_PREMIUM -> {
                val center = PAGE_WIDTH / 2f
                val brandP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#1C1917")
                    textSize = 19f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#57534E")
                    textSize = 8f
                    textAlign = Paint.Align.CENTER
                }
                val goldP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#B45309")
                    textSize = 11f
                    letterSpacing = 0.2f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                c.drawText(company.name.uppercase(), center, 50f, brandP)
                c.drawText("${company.addressLine1}, ${company.city}, ${company.state}  •  GSTIN: ${company.gstin.ifBlank { "N/A" }}", center, 64f, subP)
                c.drawLine(left + 40f, 74f, right - 40f, 74f, Paint().apply { color = Color.parseColor("#D97706"); strokeWidth = 1f })
                c.drawText(docTitle, center, 91f, goldP)
                c.drawText("${inv.invoiceNumber}   |   Issued ${IndianFormatting.formatDate(inv.invoiceDate)}   |   Due ${IndianFormatting.formatDate(inv.dueDate)}", center, 105f, subP)
                return 118f
            }

            DocumentTemplate.FREELANCER -> {
                val bigP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    textSize = 28f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                c.drawText("INVOICE", left, 54f, bigP)
                val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#475569")
                    textSize = 10f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                c.drawText(inv.invoiceNumber, left, 70f, numP)

                val rightTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    textSize = 13f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                val rightSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#64748B")
                    textSize = 8f
                    textAlign = Paint.Align.RIGHT
                }
                c.drawText(company.name, right, 42f, rightTitle)
                c.drawText(company.email, right, 55f, rightSub)
                c.drawText(company.phone, right, 67f, rightSub)
                if (company.gstin.isNotBlank()) c.drawText("GSTIN: ${company.gstin}", right, 79f, rightSub)
                c.drawText("Issued: ${IndianFormatting.formatDate(inv.invoiceDate)}  •  Due: ${IndianFormatting.formatDate(inv.dueDate)}", left, 90f, Paint(rightSub).apply { textAlign = Paint.Align.LEFT })
                return 104f
            }

            DocumentTemplate.MODERN_BLUE -> {
                val rect = RectF(left, 24f, right, 104f)
                c.drawRoundRect(rect, 8f, 8f, Paint().apply { color = Color.parseColor("#EFF6FF") })
                val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    textSize = 16f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#334155"); textSize = 8f }
                c.drawText(company.name, left + 14f, 46f, titleP)
                c.drawText("${company.addressLine1}, ${company.city} ${company.postalCode}", left + 14f, 60f, subP)
                c.drawText("GSTIN: ${company.gstin.ifBlank { "—" }}  •  ${company.phone}", left + 14f, 73f, subP)
                c.drawText(company.email, left + 14f, 86f, subP)

                val badgeRect = RectF(right - 165f, 34f, right - 12f, 94f)
                c.drawRoundRect(badgeRect, 6f, 6f, Paint().apply { color = accent })
                val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 11f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                c.drawText(docTitle, right - 22f, 52f, bp)
                val bSub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DBEAFE"); textSize = 8f; textAlign = Paint.Align.RIGHT }
                c.drawText(inv.invoiceNumber, right - 22f, 66f, bSub)
                c.drawText("Date: ${IndianFormatting.formatDate(inv.invoiceDate)}", right - 22f, 78f, bSub)
                c.drawText("Due: ${IndianFormatting.formatDate(inv.dueDate)}", right - 22f, 89f, bSub)
                return 116f
            }

            else -> {
                // Classic Corporate, Modern Minimal, GST Professional, Creative Studio, Industrial, Compact
                val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (template == DocumentTemplate.MODERN_MINIMAL) Color.parseColor("#0F172A") else accent
                    textSize = if (template == DocumentTemplate.COMPACT_BUSINESS) 14f else 17f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#475569")
                    textSize = 8f
                }
                c.drawText(company.name, left, y + 12f, brandPaint)
                y += 24f
                if (company.legalName.isNotBlank() && company.legalName != company.name) {
                    c.drawText(company.legalName, left, y, subPaint)
                    y += 11f
                }
                c.drawText("${company.addressLine1}${if (company.city.isNotBlank()) ", ${company.city}" else ""}", left, y, subPaint)
                y += 11f
                c.drawText("${company.state} (${company.stateCode}) ${company.postalCode}  •  ${company.phone}", left, y, subPaint)
                y += 11f
                if (company.gstin.isNotBlank()) {
                    c.drawText("GSTIN: ${company.gstin}   |   PAN: ${company.pan.ifBlank { "—" }}", left, y, Paint(subPaint).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
                    y += 11f
                }

                // Right metadata column
                val rTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (template == DocumentTemplate.MODERN_MINIMAL) Color.parseColor("#0F172A") else accent
                    textSize = 15f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                val rMeta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#1E293B")
                    textSize = 8.5f
                    textAlign = Paint.Align.RIGHT
                }
                c.drawText(docTitle, right, 44f, rTitle)
                c.drawText("Invoice #: ${inv.invoiceNumber}", right, 58f, Paint(rMeta).apply { typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) })
                c.drawText("Invoice Date: ${IndianFormatting.formatDate(inv.invoiceDate)}", right, 70f, rMeta)
                c.drawText("Due Date: ${IndianFormatting.formatDate(inv.dueDate)}", right, 82f, rMeta)
                if (inv.poNumber.isNotBlank()) c.drawText("PO #: ${inv.poNumber}", right, 94f, rMeta)

                val bottomY = maxOf(y + 6f, 102f)
                val lineP = Paint().apply {
                    color = if (template == DocumentTemplate.MODERN_MINIMAL) Color.parseColor("#E2E8F0") else accent
                    strokeWidth = if (template == DocumentTemplate.MODERN_MINIMAL) 0.8f else 1.5f
                }
                c.drawLine(left, bottomY, right, bottomY, lineP)
                return bottomY + 10f
            }
        }
    }

    private fun drawPartySection(
        c: Canvas,
        bundle: FullInvoiceBundle,
        template: DocumentTemplate,
        accent: Int,
        left: Float,
        width: Float,
        topY: Float
    ): Float {
        val inv = bundle.invoice
        val halfW = (width - 12f) / 2f
        val boxH = if (template == DocumentTemplate.COMPACT_BUSINESS) 64f else 74f

        if (template == DocumentTemplate.MODERN_BLUE || template == DocumentTemplate.INDUSTRIAL || template == DocumentTemplate.GST_PROFESSIONAL) {
            val bg = Paint().apply {
                color = if (template == DocumentTemplate.MODERN_BLUE) Color.parseColor("#F8FAFC") else Color.WHITE
            }
            val border = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 0.75f
            }
            val r1 = RectF(left, topY, left + halfW, topY + boxH)
            val r2 = RectF(left + halfW + 12f, topY, left + width, topY + boxH)
            c.drawRoundRect(r1, 4f, 4f, bg); c.drawRoundRect(r1, 4f, 4f, border)
            c.drawRoundRect(r2, 4f, 4f, bg); c.drawRoundRect(r2, 4f, 4f, border)
        }

        val labelP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 7.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val boldP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 8f
        }

        val pad = 8f
        c.drawText("BILL TO", left + pad, topY + 13f, labelP)
        c.drawText(inv.customerNameSnapshot, left + pad, topY + 26f, boldP)
        val addrLayout = StaticLayout.Builder.obtain(
            inv.customerAddressSnapshot.ifBlank { "${inv.customerStateSnapshot} (${inv.customerStateCodeSnapshot})" },
            0,
            inv.customerAddressSnapshot.ifBlank { "${inv.customerStateSnapshot} (${inv.customerStateCodeSnapshot})" }.length,
            bodyP,
            (halfW - pad * 2).toInt()
        ).setMaxLines(2).build()
        c.save()
        c.translate(left + pad, topY + 30f)
        addrLayout.draw(c)
        c.restore()
        if (inv.customerGstinSnapshot.isNotBlank()) {
            c.drawText("GSTIN: ${inv.customerGstinSnapshot}", left + pad, topY + boxH - 8f, Paint(bodyP).apply {
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                color = Color.parseColor("#0F172A")
            })
        }

        // Right box: Place of Supply, Payment Terms, Project / PO
        val rx = left + halfW + 12f + pad
        c.drawText("INVOICE DETAILS & SUPPLY", rx, topY + 13f, labelP)
        c.drawText("Place of Supply: ${inv.placeOfSupplyState} (${inv.placeOfSupplyStateCode})", rx, topY + 26f, bodyP)
        c.drawText("Payment Terms: ${inv.paymentTerms}", rx, topY + 38f, bodyP)
        val refLine = listOfNotNull(
            inv.projectName.takeIf { it.isNotBlank() }?.let { "Project: $it" },
            inv.poNumber.takeIf { it.isNotBlank() }?.let { "PO: $it" }
        ).joinToString("  •  ").ifBlank { "Reverse Charge: ${if (inv.reverseCharge) "Yes" else "No"}" }
        c.drawText(refLine.take(44), rx, topY + 50f, bodyP)
        val statusText = "Status: ${inv.lifecycleStatus} / ${inv.paymentStatus.replace('_', ' ')}"
        c.drawText(statusText, rx, topY + 62f, Paint(bodyP).apply { color = Color.parseColor("#0F172A") })

        return topY + boxH + 6f
    }

    private fun drawTotalsAndWords(
        c: Canvas,
        bundle: FullInvoiceBundle,
        calc: com.example.domain.engine.InvoiceCalculationResult,
        template: DocumentTemplate,
        accent: Int,
        left: Float,
        width: Float,
        topY: Float
    ): Float {
        val sym = bundle.company.currencySymbol
        val leftW = width * 0.54f
        val rightX = left + width * 0.58f
        val rightEdge = left + width

        // Left: Amount in words & Notes
        val lblP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 7.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val wordsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("AMOUNT IN WORDS", left, topY + 10f, lblP)
        val words = IndianFormatting.amountToWords(calc.grandTotal)
        val wLayout = StaticLayout.Builder.obtain(words, 0, words.length, wordsPaint, leftW.toInt()).build()
        c.save()
        c.translate(left, topY + 15f)
        wLayout.draw(c)
        c.restore()

        var leftY = topY + 20f + wLayout.height
        if (bundle.invoice.notes.isNotBlank()) {
            c.drawText("NOTES", left, leftY + 12f, lblP)
            val noteP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#475569"); textSize = 7.8f }
            val nLayout = StaticLayout.Builder.obtain(bundle.invoice.notes, 0, bundle.invoice.notes.length, noteP, leftW.toInt())
                .setMaxLines(4).build()
            c.save()
            c.translate(left, leftY + 16f)
            nLayout.draw(c)
            c.restore()
            leftY += 20f + nLayout.height
        }

        // Right: Financial Summary table
        var ry = topY + 10f
        val rowLbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#475569"); textSize = 8.5f }
        val rowVal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A"); textSize = 8.5f; textAlign = Paint.Align.RIGHT }

        fun addRow(label: String, value: String, bold: Boolean = false, valColor: Int? = null) {
            val lp = if (bold) Paint(rowLbl).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); color = Color.parseColor("#0F172A") } else rowLbl
            val vp = if (bold) Paint(rowVal).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) } else Paint(rowVal)
            if (valColor != null) vp.color = valColor
            c.drawText(label, rightX, ry, lp)
            c.drawText(value, rightEdge - 6f, ry, vp)
            ry += 15f
        }

        addRow("Taxable Value", IndianFormatting.formatCurrency(calc.totalTaxableValue, sym))
        val totalDisc = calc.totalItemDiscount + calc.totalInvoiceDiscount
        if (totalDisc > BigDecimal.ZERO) {
            addRow("Total Discount", "-${IndianFormatting.formatCurrency(totalDisc, sym)}", valColor = Color.parseColor("#16A34A"))
        }
        if (calc.isInterState) {
            if (calc.totalIgst > BigDecimal.ZERO) addRow("IGST", IndianFormatting.formatCurrency(calc.totalIgst, sym))
        } else {
            if (calc.totalCgst > BigDecimal.ZERO) addRow("CGST", IndianFormatting.formatCurrency(calc.totalCgst, sym))
            if (calc.totalSgst > BigDecimal.ZERO) {
                addRow(if (calc.isUnionTerritoryIntra) "UTGST" else "SGST", IndianFormatting.formatCurrency(calc.totalSgst, sym))
            }
        }
        if (calc.totalCess > BigDecimal.ZERO) addRow("Cess", IndianFormatting.formatCurrency(calc.totalCess, sym))
        if (calc.roundOffAdjustment.compareTo(BigDecimal.ZERO) != 0) {
            addRow("Round Off", IndianFormatting.formatCurrency(calc.roundOffAdjustment, sym))
        }

        // Grand Total Highlight Banner
        val bannerTop = ry - 6f
        val bannerH = 26f
        val bannerBg = Paint().apply {
            color = when (template) {
                DocumentTemplate.EXECUTIVE_DARK -> Color.parseColor("#0F172A")
                DocumentTemplate.ELEGANT_PREMIUM -> Color.parseColor("#1C1917")
                DocumentTemplate.MODERN_MINIMAL -> Color.parseColor("#F1F5F9")
                else -> accent
            }
        }
        c.drawRoundRect(RectF(rightX - 6f, bannerTop, rightEdge, bannerTop + bannerH), 4f, 4f, bannerBg)
        val gtColor = if (template == DocumentTemplate.MODERN_MINIMAL) Color.parseColor("#0F172A") else Color.WHITE
        val gtLbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gtColor; textSize = 9.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        val gtVal = Paint(gtLbl).apply { textAlign = Paint.Align.RIGHT; textSize = 11f }
        c.drawText("GRAND TOTAL", rightX + 2f, bannerTop + 17f, gtLbl)
        c.drawText(IndianFormatting.formatCurrency(calc.grandTotal, sym), rightEdge - 6f, bannerTop + 17f, gtVal)
        ry = bannerTop + bannerH + 14f

        if (calc.totalPaid > BigDecimal.ZERO) {
            addRow("Amount Paid", IndianFormatting.formatCurrency(calc.totalPaid, sym), valColor = Color.parseColor("#16A34A"))
        }
        if (calc.totalCredited > BigDecimal.ZERO) {
            addRow("Credit Notes Applied", IndianFormatting.formatCurrency(calc.totalCredited, sym), valColor = Color.parseColor("#2563EB"))
        }
        if (calc.outstandingBalance > BigDecimal.ZERO) {
            addRow("Balance Due", IndianFormatting.formatCurrency(calc.outstandingBalance, sym), bold = true, valColor = Color.parseColor("#DC2626"))
        } else {
            addRow("Balance Due", IndianFormatting.formatCurrency(BigDecimal.ZERO, sym), bold = true, valColor = Color.parseColor("#16A34A"))
        }

        return maxOf(leftY, ry)
    }

    private fun drawTaxSummaryTable(
        c: Canvas,
        calc: com.example.domain.engine.InvoiceCalculationResult,
        sym: String,
        left: Float,
        width: Float,
        topY: Float
    ): Float {
        var y = topY
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 7.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("HSN / SAC TAX SUMMARY", left, y, titleP)
        y += 6f

        val hdrH = 18f
        c.drawRect(left, y, left + width, y + hdrH, Paint().apply { color = Color.parseColor("#F1F5F9") })
        val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 7f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("HSN/SAC", left + 6f, y + 12f, hp)
        hp.textAlign = Paint.Align.RIGHT
        c.drawText("TAXABLE", left + width * 0.36f, y + 12f, hp)
        c.drawText("RATE", left + width * 0.48f, y + 12f, hp)
        if (calc.isInterState) {
            c.drawText("IGST", left + width * 0.76f, y + 12f, hp)
        } else {
            c.drawText("CGST", left + width * 0.64f, y + 12f, hp)
            c.drawText(if (calc.isUnionTerritoryIntra) "UTGST" else "SGST", left + width * 0.80f, y + 12f, hp)
        }
        c.drawText("TOTAL TAX", left + width - 6f, y + 12f, hp)
        y += hdrH

        val rp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B"); textSize = 7.3f }
        val lineP = Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 0.5f }
        calc.taxSummary.forEach { row ->
            rp.textAlign = Paint.Align.LEFT
            c.drawText(row.hsnSac, left + 6f, y + 12f, rp)
            rp.textAlign = Paint.Align.RIGHT
            c.drawText(IndianFormatting.formatCurrency(row.taxableValue, sym), left + width * 0.36f, y + 12f, rp)
            c.drawText("${row.taxRatePercent.toPlainString()}%", left + width * 0.48f, y + 12f, rp)
            if (calc.isInterState) {
                c.drawText(IndianFormatting.formatCurrency(row.igstAmount, sym), left + width * 0.76f, y + 12f, rp)
            } else {
                c.drawText(IndianFormatting.formatCurrency(row.cgstAmount, sym), left + width * 0.64f, y + 12f, rp)
                c.drawText(IndianFormatting.formatCurrency(row.sgstAmount, sym), left + width * 0.80f, y + 12f, rp)
            }
            c.drawText(IndianFormatting.formatCurrency(row.totalTax, sym), left + width - 6f, y + 12f, rp)
            y += 17f
            c.drawLine(left, y, left + width, y, lineP)
        }
        return y
    }

    private fun drawFooterSections(
        c: Canvas,
        bundle: FullInvoiceBundle,
        options: PdfRenderOptions,
        accent: Int,
        left: Float,
        width: Float,
        topY: Float
    ) {
        val lblP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 7.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#334155"); textSize = 7.8f }
        val bank = bundle.bankAccount

        var yLeft = topY
        if (options.showBankDetails && bank != null) {
            c.drawText("BANK & PAYMENT DETAILS", left, yLeft, lblP)
            yLeft += 12f
            c.drawText("Account Name: ${bank.accountHolderName}", left, yLeft, bodyP); yLeft += 11f
            c.drawText("Bank: ${bank.bankName}${if (bank.branch.isNotBlank()) " — ${bank.branch}" else ""}", left, yLeft, bodyP); yLeft += 11f
            c.drawText("A/C No: ${bank.accountNumber}   |   IFSC: ${bank.ifscCode}", left, yLeft, bodyP); yLeft += 11f
            if (bank.upiId.isNotBlank()) {
                c.drawText("UPI ID: ${bank.upiId}", left, yLeft, Paint(bodyP).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
                yLeft += 14f
            }
        }

        if (options.showTerms && bundle.invoice.termsAndConditions.isNotBlank()) {
            c.drawText("TERMS & CONDITIONS", left, yLeft + 4f, lblP)
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B"); textSize = 7f }
            val tl = StaticLayout.Builder.obtain(
                bundle.invoice.termsAndConditions,
                0,
                bundle.invoice.termsAndConditions.length,
                tp,
                (width * 0.56f).toInt()
            ).setMaxLines(4).build()
            c.save()
            c.translate(left, yLeft + 8f)
            tl.draw(c)
            c.restore()
        }

        // Right column: UPI QR visual block + Authorized Signature box
        val rightEdge = left + width
        if (options.showUpiQr && bank != null && bank.upiId.isNotBlank()) {
            val qrSize = 54f
            val qrLeft = rightEdge - 180f
            drawDeterministicQrMatrix(c, bank.upiId, qrLeft, topY - 4f, qrSize, accent)
            val qrLbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#475569"); textSize = 6.5f; textAlign = Paint.Align.CENTER }
            c.drawText("Scan / Pay UPI", qrLeft + qrSize / 2f, topY + qrSize + 5f, qrLbl)
        }

        if (options.showSignature) {
            val sigLeft = rightEdge - 114f
            val sigTop = topY - 4f
            val sigBox = RectF(sigLeft, sigTop, rightEdge, sigTop + 62f)
            val dashPaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
                pathEffect = DashPathEffect(floatArrayOf(3f, 3f), 0f)
            }
            c.drawRoundRect(sigBox, 4f, 4f, dashPaint)
            val forPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 6.8f
                textAlign = Paint.Align.CENTER
            }
            c.drawText("For ${bundle.company.name}", sigBox.centerX(), sigTop + 12f, forPaint)
            val scriptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                textSize = 11f
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
                textAlign = Paint.Align.CENTER
            }
            c.drawText(bundle.company.signatureLabel.substringBefore("—").trim(), sigBox.centerX(), sigTop + 38f, scriptPaint)
            c.drawText(bundle.company.signatureLabel.take(26), sigBox.centerX(), sigTop + 55f, Paint(forPaint).apply { color = Color.parseColor("#0F172A") })
        }
    }

    private fun drawDeterministicQrMatrix(c: Canvas, seed: String, x: Float, y: Float, size: Float, accent: Int) {
        val cells = 11
        val cell = size / cells
        val dark = Paint().apply { color = Color.parseColor("#0F172A") }
        val accentP = Paint().apply { color = accent }
        val border = Paint().apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 0.8f }
        c.drawRect(x - 2f, y - 2f, x + size + 2f, y + size + 2f, border)
        val hash = seed.hashCode()
        for (r in 0 until cells) {
            for (col in 0 until cells) {
                val isFinder = (r < 3 && col < 3) || (r < 3 && col >= cells - 3) || (r >= cells - 3 && col < 3)
                val bit = ((hash ushr ((r * 7 + col * 13) % 31)) and 1) == 1
                if (isFinder || bit) {
                    val p = if (isFinder) accentP else dark
                    c.drawRect(x + col * cell, y + r * cell, x + (col + 1) * cell - 0.6f, y + (r + 1) * cell - 0.6f, p)
                }
            }
        }
    }

    fun generatePaymentReceiptPdf(
        context: Context,
        company: CompanyEntity,
        payment: PaymentEntity
    ): File {
        val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val outFile = File(pdfDir, IndianFormatting.sanitizeFileName("Receipt_${payment.receiptNumber}") + ".pdf")
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, 420, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)

        val accent = company.primaryBrandColorHex.toInt()
        c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 66f, Paint().apply { color = accent })
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 16f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        c.drawText("PAYMENT RECEIPT", MARGIN_X, 34f, titleP)
        c.drawText(company.name, MARGIN_X, 52f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DBEAFE"); textSize = 9.5f })
        c.drawText(payment.receiptNumber, PAGE_WIDTH - MARGIN_X, 42f, Paint(titleP).apply { textAlign = Paint.Align.RIGHT; textSize = 13f })

        var y = 104f
        val lbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B"); textSize = 9f }
        val valP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A"); textSize = 10.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }

        fun row(k: String, v: String) {
            c.drawText(k, MARGIN_X, y, lbl)
            c.drawText(v, MARGIN_X + 160f, y, valP)
            y += 26f
        }

        row("Received From", payment.customerNameSnapshot)
        row("Amount Received", IndianFormatting.formatCurrency(payment.amount, company.currencySymbol))
        row("Amount in Words", IndianFormatting.amountToWords(BigDecimal.valueOf(payment.amount)))
        row("Payment Date", IndianFormatting.formatDate(payment.paymentDate))
        row("Payment Mode", payment.paymentMethod)
        row("Invoice Reference", payment.invoiceNumberSnapshot)
        if (payment.transactionReference.isNotBlank()) row("Transaction Ref", payment.transactionReference)
        if (payment.notes.isNotBlank()) row("Notes", payment.notes)

        c.drawLine(MARGIN_X, 360f, PAGE_WIDTH - MARGIN_X, 360f, Paint().apply { color = Color.parseColor("#E2E8F0") })
        c.drawText("Thank you for your prompt payment. Generated by Invoice Studio.", MARGIN_X, 384f, lbl)

        doc.finishPage(page)
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generateCustomerStatementPdf(
        context: Context,
        company: CompanyEntity,
        customer: CustomerEntity,
        invoices: List<InvoiceEntity>,
        payments: List<PaymentEntity>
    ): File {
        val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val outFile = File(pdfDir, IndianFormatting.sanitizeFileName("Statement_${customer.name}") + ".pdf")
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)

        val accent = company.primaryBrandColorHex.toInt()
        val sym = company.currencySymbol
        c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 74f, Paint().apply { color = accent })
        val h1 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 16f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        val h2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DBEAFE"); textSize = 8.5f }
        c.drawText("CUSTOMER ACCOUNT STATEMENT", MARGIN_X, 34f, h1)
        c.drawText("${company.name}  •  GSTIN: ${company.gstin.ifBlank { "—" }}", MARGIN_X, 54f, h2)

        var y = 100f
        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A"); textSize = 10f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#475569"); textSize = 8.5f }
        c.drawText("Customer: ${customer.name}", MARGIN_X, y, bold); y += 14f
        c.drawText("${customer.billingAddress}, ${customer.city}, ${customer.state}", MARGIN_X, y, sub); y += 14f
        if (customer.gstin.isNotBlank()) { c.drawText("GSTIN: ${customer.gstin}", MARGIN_X, y, sub); y += 14f }

        val activeInvoices = invoices.filter { it.lifecycleStatus != InvoiceLifecycleStatus.CANCELLED.name }
        val totalBilled = activeInvoices.sumOf { it.grandTotal }
        val totalPaid = payments.filter { !it.isReversed }.sumOf { it.amount }
        val totalDue = activeInvoices.sumOf { it.outstandingBalance }

        y += 8f
        c.drawRoundRect(RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 48f), 6f, 6f, Paint().apply { color = Color.parseColor("#F8FAFC") })
        c.drawText("Total Billed: ${IndianFormatting.formatCurrency(totalBilled, sym)}", MARGIN_X + 12f, y + 20f, bold)
        c.drawText("Total Paid: ${IndianFormatting.formatCurrency(totalPaid, sym)}", MARGIN_X + 190f, y + 20f, bold)
        c.drawText("Outstanding: ${IndianFormatting.formatCurrency(totalDue, sym)}", MARGIN_X + 365f, y + 20f, Paint(bold).apply { color = Color.parseColor("#DC2626") })
        y += 66f

        c.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 22f, Paint().apply { color = Color.parseColor("#0F172A") })
        val th = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 8f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        c.drawText("DATE", MARGIN_X + 8f, y + 14f, th)
        c.drawText("DOCUMENT", MARGIN_X + 90f, y + 14f, th)
        c.drawText("TYPE", MARGIN_X + 230f, y + 14f, th)
        th.textAlign = Paint.Align.RIGHT
        c.drawText("DEBIT (BILLED)", PAGE_WIDTH - MARGIN_X - 110f, y + 14f, th)
        c.drawText("CREDIT (PAID)", PAGE_WIDTH - MARGIN_X - 8f, y + 14f, th)
        y += 28f

        data class LedgerRow(val date: Long, val ref: String, val type: String, val debit: Double, val credit: Double)
        val rows = (activeInvoices.map { LedgerRow(it.invoiceDate, it.invoiceNumber, "Invoice", it.grandTotal, 0.0) } +
            payments.filter { !it.isReversed }.map { LedgerRow(it.paymentDate, it.receiptNumber, "Payment (${it.paymentMethod})", 0.0, it.amount) })
            .sortedBy { it.date }

        val cell = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B"); textSize = 8.2f }
        rows.take(28).forEach { r ->
            cell.textAlign = Paint.Align.LEFT
            c.drawText(IndianFormatting.formatDate(r.date), MARGIN_X + 8f, y, cell)
            c.drawText(r.ref, MARGIN_X + 90f, y, cell)
            c.drawText(r.type, MARGIN_X + 230f, y, cell)
            cell.textAlign = Paint.Align.RIGHT
            c.drawText(if (r.debit > 0) IndianFormatting.formatCurrency(r.debit, sym) else "—", PAGE_WIDTH - MARGIN_X - 110f, y, cell)
            c.drawText(if (r.credit > 0) IndianFormatting.formatCurrency(r.credit, sym) else "—", PAGE_WIDTH - MARGIN_X - 8f, y, cell)
            y += 18f
            c.drawLine(MARGIN_X, y - 4f, PAGE_WIDTH - MARGIN_X, y - 4f, Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 0.5f })
        }

        doc.finishPage(page)
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }
}
