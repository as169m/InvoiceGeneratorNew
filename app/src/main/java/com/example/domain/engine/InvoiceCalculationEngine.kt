package com.example.domain.engine

import com.example.domain.model.DiscountType
import com.example.domain.model.IndianStates
import com.example.domain.model.InvoiceLifecycleStatus
import com.example.domain.model.InvoiceType
import com.example.domain.model.PaymentStatus
import java.math.BigDecimal
import java.math.RoundingMode

data class LineItemInput(
    val id: String = "",
    val name: String,
    val description: String = "",
    val hsnSac: String = "",
    val quantity: BigDecimal,
    val unit: String = "Nos",
    val unitPrice: BigDecimal,
    val discountValue: BigDecimal = BigDecimal.ZERO,
    val discountType: DiscountType = DiscountType.PERCENTAGE,
    val gstRatePercent: BigDecimal = BigDecimal.ZERO,
    val cessRatePercent: BigDecimal = BigDecimal.ZERO,
    val taxInclusive: Boolean = false
)

data class AdditionalChargeInput(
    val id: String = "",
    val label: String,
    val amount: BigDecimal,
    val gstRatePercent: BigDecimal = BigDecimal.ZERO
)

data class InvoiceCalculationRequest(
    val invoiceType: InvoiceType = InvoiceType.GST_TAX_INVOICE,
    val supplierStateCode: String,
    val placeOfSupplyStateCode: String,
    val items: List<LineItemInput>,
    val additionalCharges: List<AdditionalChargeInput> = emptyList(),
    val invoiceDiscountValue: BigDecimal = BigDecimal.ZERO,
    val invoiceDiscountType: DiscountType = DiscountType.FIXED,
    val autoRoundOff: Boolean = true,
    val manualRoundOff: BigDecimal = BigDecimal.ZERO,
    val totalPaid: BigDecimal = BigDecimal.ZERO,
    val totalCredited: BigDecimal = BigDecimal.ZERO
)

data class CalculatedLineItem(
    val input: LineItemInput,
    val grossAmount: BigDecimal,
    val itemDiscountAmount: BigDecimal,
    val netBeforeInvoiceDiscount: BigDecimal,
    val allocatedInvoiceDiscount: BigDecimal,
    val taxableValue: BigDecimal,
    val cgstRate: BigDecimal,
    val cgstAmount: BigDecimal,
    val sgstRate: BigDecimal,
    val sgstAmount: BigDecimal,
    val igstRate: BigDecimal,
    val igstAmount: BigDecimal,
    val cessAmount: BigDecimal,
    val totalTaxAmount: BigDecimal,
    val lineTotal: BigDecimal
)

data class CalculatedCharge(
    val input: AdditionalChargeInput,
    val taxableAmount: BigDecimal,
    val cgstAmount: BigDecimal,
    val sgstAmount: BigDecimal,
    val igstAmount: BigDecimal,
    val totalTaxAmount: BigDecimal,
    val totalAmount: BigDecimal
)

data class TaxSummaryRow(
    val hsnSac: String,
    val taxRatePercent: BigDecimal,
    val taxableValue: BigDecimal,
    val cgstAmount: BigDecimal,
    val sgstAmount: BigDecimal,
    val igstAmount: BigDecimal,
    val cessAmount: BigDecimal,
    val totalTax: BigDecimal
)

data class InvoiceCalculationResult(
    val isInterState: Boolean,
    val isUnionTerritoryIntra: Boolean,
    val lines: List<CalculatedLineItem>,
    val charges: List<CalculatedCharge>,
    val taxSummary: List<TaxSummaryRow>,
    val grossSubtotal: BigDecimal,
    val totalItemDiscount: BigDecimal,
    val totalInvoiceDiscount: BigDecimal,
    val totalTaxableValue: BigDecimal,
    val totalAdditionalCharges: BigDecimal,
    val totalCgst: BigDecimal,
    val totalSgst: BigDecimal,
    val totalIgst: BigDecimal,
    val totalCess: BigDecimal,
    val totalTax: BigDecimal,
    val totalBeforeRoundOff: BigDecimal,
    val roundOffAdjustment: BigDecimal,
    val grandTotal: BigDecimal,
    val totalPaid: BigDecimal,
    val totalCredited: BigDecimal,
    val outstandingBalance: BigDecimal
)

/**
 * Centralized decimal-safe financial calculation engine using BigDecimal (HALF_UP).
 * Guarantees zero floating-point drift across invoices, quotations, credit notes, and PDFs.
 */
object InvoiceCalculationEngine {

    private val HUNDRED = BigDecimal("100")
    private val TWO = BigDecimal("2")
    private val ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

    fun calculate(request: InvoiceCalculationRequest): InvoiceCalculationResult {
        val taxEnabled = request.invoiceType.taxEnabled
        val supplierCode = request.supplierStateCode.trim().padStart(2, '0')
        val posCode = request.placeOfSupplyStateCode.trim().ifBlank { supplierCode }.padStart(2, '0')
        val isInterState = supplierCode.isNotBlank() && posCode.isNotBlank() && supplierCode != posCode
        val isUtIntra = !isInterState && (IndianStates.byCode(posCode)?.isUnionTerritory == true)

        // Pass 1: compute gross, item discount, and pre-invoice-discount net/base
        data class IntermediateLine(
            val input: LineItemInput,
            val gross: BigDecimal,
            val itemDiscount: BigDecimal,
            val netAfterItemDiscount: BigDecimal
        )

        val intermediates = request.items.map { item ->
            val qty = item.quantity.max(BigDecimal.ZERO)
            val rate = item.unitPrice.max(BigDecimal.ZERO)
            val gross = qty.multiply(rate).scale2()
            val itemDisc = computeDiscount(gross, item.discountValue, item.discountType)
            val net = (gross - itemDisc).max(BigDecimal.ZERO).scale2()
            IntermediateLine(item, gross, itemDisc, net)
        }

        val netSum = intermediates.fold(ZERO) { acc, l -> acc + l.netAfterItemDiscount }
        val totalInvoiceDiscount = computeDiscount(netSum, request.invoiceDiscountValue, request.invoiceDiscountType)

        // Pass 2: allocate invoice-level discount proportionately & compute taxes
        var remainingInvoiceDiscount = totalInvoiceDiscount
        val calculatedLines = intermediates.mapIndexed { idx, inter ->
            val allocated = if (netSum.compareTo(BigDecimal.ZERO) <= 0 || totalInvoiceDiscount.compareTo(BigDecimal.ZERO) <= 0) {
                ZERO
            } else if (idx == intermediates.lastIndex) {
                remainingInvoiceDiscount.max(BigDecimal.ZERO).scale2()
            } else {
                val share = totalInvoiceDiscount
                    .multiply(inter.netAfterItemDiscount)
                    .divide(netSum, 2, RoundingMode.HALF_UP)
                remainingInvoiceDiscount = (remainingInvoiceDiscount - share).max(BigDecimal.ZERO)
                share
            }

            val discountedAmount = (inter.netAfterItemDiscount - allocated).max(BigDecimal.ZERO).scale2()
            val effectiveGstRate = if (taxEnabled) inter.input.gstRatePercent.max(BigDecimal.ZERO) else BigDecimal.ZERO
            val effectiveCessRate = if (taxEnabled) inter.input.cessRatePercent.max(BigDecimal.ZERO) else BigDecimal.ZERO
            val combinedRate = effectiveGstRate + effectiveCessRate

            val taxableValue: BigDecimal
            val cgstRate: BigDecimal
            val sgstRate: BigDecimal
            val igstRate: BigDecimal
            val cgstAmt: BigDecimal
            val sgstAmt: BigDecimal
            val igstAmt: BigDecimal
            val cessAmt: BigDecimal

            if (!taxEnabled || combinedRate.compareTo(BigDecimal.ZERO) == 0) {
                taxableValue = discountedAmount
                cgstRate = BigDecimal.ZERO
                sgstRate = BigDecimal.ZERO
                igstRate = BigDecimal.ZERO
                cgstAmt = ZERO
                sgstAmt = ZERO
                igstAmt = ZERO
                cessAmt = ZERO
            } else {
                taxableValue = if (inter.input.taxInclusive) {
                    val divisor = BigDecimal.ONE + combinedRate.divide(HUNDRED, 6, RoundingMode.HALF_UP)
                    discountedAmount.divide(divisor, 2, RoundingMode.HALF_UP)
                } else {
                    discountedAmount
                }

                if (isInterState) {
                    cgstRate = BigDecimal.ZERO
                    sgstRate = BigDecimal.ZERO
                    igstRate = effectiveGstRate
                    cgstAmt = ZERO
                    sgstAmt = ZERO
                    igstAmt = taxableValue.multiply(igstRate).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                } else {
                    val halfRate = effectiveGstRate.divide(TWO, 4, RoundingMode.HALF_UP)
                    cgstRate = halfRate
                    sgstRate = halfRate
                    igstRate = BigDecimal.ZERO
                    cgstAmt = taxableValue.multiply(halfRate).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                    sgstAmt = taxableValue.multiply(halfRate).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                    igstAmt = ZERO
                }

                cessAmt = if (effectiveCessRate.compareTo(BigDecimal.ZERO) > 0) {
                    taxableValue.multiply(effectiveCessRate).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                } else {
                    ZERO
                }
            }

            val totalTax = (cgstAmt + sgstAmt + igstAmt + cessAmt).scale2()
            val lineTotal = (taxableValue + totalTax).scale2()

            CalculatedLineItem(
                input = inter.input,
                grossAmount = inter.gross,
                itemDiscountAmount = inter.itemDiscount,
                netBeforeInvoiceDiscount = inter.netAfterItemDiscount,
                allocatedInvoiceDiscount = allocated,
                taxableValue = taxableValue,
                cgstRate = cgstRate,
                cgstAmount = cgstAmt,
                sgstRate = sgstRate,
                sgstAmount = sgstAmt,
                igstRate = igstRate,
                igstAmount = igstAmt,
                cessAmount = cessAmt,
                totalTaxAmount = totalTax,
                lineTotal = lineTotal
            )
        }

        // Pass 3: Additional charges with independent GST support
        val calculatedCharges = request.additionalCharges.map { ch ->
            val base = ch.amount.max(BigDecimal.ZERO).scale2()
            val gstRate = if (taxEnabled) ch.gstRatePercent.max(BigDecimal.ZERO) else BigDecimal.ZERO
            val cgst: BigDecimal
            val sgst: BigDecimal
            val igst: BigDecimal
            if (gstRate.compareTo(BigDecimal.ZERO) == 0) {
                cgst = ZERO; sgst = ZERO; igst = ZERO
            } else if (isInterState) {
                cgst = ZERO; sgst = ZERO
                igst = base.multiply(gstRate).divide(HUNDRED, 2, RoundingMode.HALF_UP)
            } else {
                val half = gstRate.divide(TWO, 4, RoundingMode.HALF_UP)
                cgst = base.multiply(half).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                sgst = base.multiply(half).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                igst = ZERO
            }
            val tax = (cgst + sgst + igst).scale2()
            CalculatedCharge(
                input = ch,
                taxableAmount = base,
                cgstAmount = cgst,
                sgstAmount = sgst,
                igstAmount = igst,
                totalTaxAmount = tax,
                totalAmount = (base + tax).scale2()
            )
        }

        val grossSubtotal = calculatedLines.fold(ZERO) { a, l -> a + l.grossAmount }
        val totalItemDiscount = calculatedLines.fold(ZERO) { a, l -> a + l.itemDiscountAmount }
        val lineTaxable = calculatedLines.fold(ZERO) { a, l -> a + l.taxableValue }
        val chargeTaxable = calculatedCharges.fold(ZERO) { a, c -> a + c.taxableAmount }
        val totalTaxable = (lineTaxable + chargeTaxable).scale2()

        val totalCgst = (calculatedLines.fold(ZERO) { a, l -> a + l.cgstAmount } +
            calculatedCharges.fold(ZERO) { a, c -> a + c.cgstAmount }).scale2()
        val totalSgst = (calculatedLines.fold(ZERO) { a, l -> a + l.sgstAmount } +
            calculatedCharges.fold(ZERO) { a, c -> a + c.sgstAmount }).scale2()
        val totalIgst = (calculatedLines.fold(ZERO) { a, l -> a + l.igstAmount } +
            calculatedCharges.fold(ZERO) { a, c -> a + c.igstAmount }).scale2()
        val totalCess = calculatedLines.fold(ZERO) { a, l -> a + l.cessAmount }.scale2()
        val totalTax = (totalCgst + totalSgst + totalIgst + totalCess).scale2()

        val totalBeforeRoundOff = (totalTaxable + totalTax).scale2()
        val roundOff = if (request.autoRoundOff) {
            val rounded = totalBeforeRoundOff.setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP)
            (rounded - totalBeforeRoundOff).scale2()
        } else {
            request.manualRoundOff.scale2()
        }

        val grandTotal = (totalBeforeRoundOff + roundOff).max(BigDecimal.ZERO).scale2()
        val paid = request.totalPaid.max(BigDecimal.ZERO).scale2()
        val credited = request.totalCredited.max(BigDecimal.ZERO).scale2()
        val outstanding = (grandTotal - paid - credited).max(BigDecimal.ZERO).scale2()

        // Tax summary grouped by (HSN/SAC, Tax Rate)
        val taxSummary = calculatedLines
            .groupBy { Pair(it.input.hsnSac.ifBlank { "—" }, if (taxEnabled) it.input.gstRatePercent.stripTrailingZeros() else BigDecimal.ZERO) }
            .map { (key, rows) ->
                val tVal = rows.fold(ZERO) { a, r -> a + r.taxableValue }
                val c = rows.fold(ZERO) { a, r -> a + r.cgstAmount }
                val s = rows.fold(ZERO) { a, r -> a + r.sgstAmount }
                val i = rows.fold(ZERO) { a, r -> a + r.igstAmount }
                val cs = rows.fold(ZERO) { a, r -> a + r.cessAmount }
                TaxSummaryRow(
                    hsnSac = key.first,
                    taxRatePercent = key.second,
                    taxableValue = tVal,
                    cgstAmount = c,
                    sgstAmount = s,
                    igstAmount = i,
                    cessAmount = cs,
                    totalTax = (c + s + i + cs).scale2()
                )
            }
            .sortedBy { it.taxRatePercent }

        return InvoiceCalculationResult(
            isInterState = isInterState,
            isUnionTerritoryIntra = isUtIntra,
            lines = calculatedLines,
            charges = calculatedCharges,
            taxSummary = taxSummary,
            grossSubtotal = grossSubtotal,
            totalItemDiscount = totalItemDiscount,
            totalInvoiceDiscount = totalInvoiceDiscount,
            totalTaxableValue = totalTaxable,
            totalAdditionalCharges = chargeTaxable,
            totalCgst = totalCgst,
            totalSgst = totalSgst,
            totalIgst = totalIgst,
            totalCess = totalCess,
            totalTax = totalTax,
            totalBeforeRoundOff = totalBeforeRoundOff,
            roundOffAdjustment = roundOff,
            grandTotal = grandTotal,
            totalPaid = paid,
            totalCredited = credited,
            outstandingBalance = outstanding
        )
    }

    fun derivePaymentStatus(
        lifecycleStatus: InvoiceLifecycleStatus,
        grandTotal: BigDecimal,
        totalPaid: BigDecimal,
        totalCredited: BigDecimal,
        dueDateEpochMillis: Long,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): PaymentStatus {
        val settled = (totalPaid + totalCredited).scale2()
        val outstanding = (grandTotal - settled).max(BigDecimal.ZERO).scale2()
        return when {
            grandTotal.compareTo(BigDecimal.ZERO) > 0 && outstanding.compareTo(BigDecimal.ZERO) == 0 ->
                PaymentStatus.PAID
            settled.compareTo(BigDecimal.ZERO) > 0 && outstanding.compareTo(BigDecimal.ZERO) > 0 ->
                if (lifecycleStatus == InvoiceLifecycleStatus.ISSUED && dueDateEpochMillis < nowEpochMillis) {
                    PaymentStatus.OVERDUE
                } else {
                    PaymentStatus.PARTIALLY_PAID
                }
            lifecycleStatus == InvoiceLifecycleStatus.ISSUED && dueDateEpochMillis < nowEpochMillis && outstanding.compareTo(BigDecimal.ZERO) > 0 ->
                PaymentStatus.OVERDUE
            else -> PaymentStatus.UNPAID
        }
    }

    private fun computeDiscount(base: BigDecimal, value: BigDecimal, type: DiscountType): BigDecimal {
        if (base.compareTo(BigDecimal.ZERO) <= 0 || value.compareTo(BigDecimal.ZERO) <= 0) return ZERO
        val raw = when (type) {
            DiscountType.PERCENTAGE -> {
                val clamped = value.min(HUNDRED)
                base.multiply(clamped).divide(HUNDRED, 2, RoundingMode.HALF_UP)
            }
            DiscountType.FIXED -> value.min(base).scale2()
        }
        return raw.min(base).scale2()
    }

    private fun BigDecimal.scale2(): BigDecimal = this.setScale(2, RoundingMode.HALF_UP)
}
