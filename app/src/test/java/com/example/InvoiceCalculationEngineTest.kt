package com.example

import com.example.domain.engine.*
import com.example.domain.model.DiscountType
import com.example.domain.model.InvoiceLifecycleStatus
import com.example.domain.model.InvoiceType
import com.example.domain.model.PaymentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class InvoiceCalculationEngineTest {

    @Test
    fun `intra-state GST splits equally into CGST and SGST`() {
        val result = InvoiceCalculationEngine.calculate(
            InvoiceCalculationRequest(
                invoiceType = InvoiceType.GST_TAX_INVOICE,
                supplierStateCode = "29",
                placeOfSupplyStateCode = "29",
                items = listOf(
                    LineItemInput(
                        name = "Design Consulting",
                        hsnSac = "998391",
                        quantity = BigDecimal("2"),
                        unitPrice = BigDecimal("10000.00"),
                        gstRatePercent = BigDecimal("18")
                    )
                ),
                autoRoundOff = false
            )
        )

        assertFalse(result.isInterState)
        assertEquals(BigDecimal("20000.00"), result.totalTaxableValue)
        assertEquals(BigDecimal("1800.00"), result.totalCgst)
        assertEquals(BigDecimal("1800.00"), result.totalSgst)
        assertEquals(BigDecimal("0.00"), result.totalIgst)
        assertEquals(BigDecimal("23600.00"), result.grandTotal)
    }

    @Test
    fun `inter-state GST applies IGST only`() {
        val result = InvoiceCalculationEngine.calculate(
            InvoiceCalculationRequest(
                invoiceType = InvoiceType.GST_TAX_INVOICE,
                supplierStateCode = "29",
                placeOfSupplyStateCode = "27",
                items = listOf(
                    LineItemInput(
                        name = "Interior Package",
                        hsnSac = "998391",
                        quantity = BigDecimal("1"),
                        unitPrice = BigDecimal("50000.00"),
                        gstRatePercent = BigDecimal("18")
                    )
                ),
                autoRoundOff = false
            )
        )

        assertTrue(result.isInterState)
        assertEquals(BigDecimal("0.00"), result.totalCgst)
        assertEquals(BigDecimal("0.00"), result.totalSgst)
        assertEquals(BigDecimal("9000.00"), result.totalIgst)
        assertEquals(BigDecimal("59000.00"), result.grandTotal)
    }

    @Test
    fun `tax inclusive pricing extracts base and tax cleanly`() {
        val result = InvoiceCalculationEngine.calculate(
            InvoiceCalculationRequest(
                invoiceType = InvoiceType.GST_TAX_INVOICE,
                supplierStateCode = "29",
                placeOfSupplyStateCode = "29",
                items = listOf(
                    LineItemInput(
                        name = "Retail Fixture",
                        quantity = BigDecimal("1"),
                        unitPrice = BigDecimal("1180.00"),
                        gstRatePercent = BigDecimal("18"),
                        taxInclusive = true
                    )
                ),
                autoRoundOff = false
            )
        )

        assertEquals(BigDecimal("1000.00"), result.totalTaxableValue)
        assertEquals(BigDecimal("90.00"), result.totalCgst)
        assertEquals(BigDecimal("90.00"), result.totalSgst)
        assertEquals(BigDecimal("1180.00"), result.grandTotal)
    }

    @Test
    fun `item discount, proportional invoice discount, taxable charges, and auto round-off`() {
        val result = InvoiceCalculationEngine.calculate(
            InvoiceCalculationRequest(
                invoiceType = InvoiceType.GST_TAX_INVOICE,
                supplierStateCode = "27",
                placeOfSupplyStateCode = "27",
                items = listOf(
                    LineItemInput(
                        name = "Valve A",
                        quantity = BigDecimal("3"),
                        unitPrice = BigDecimal("100.33"),
                        discountValue = BigDecimal("10"),
                        discountType = DiscountType.PERCENTAGE,
                        gstRatePercent = BigDecimal("18")
                    )
                ),
                additionalCharges = listOf(
                    AdditionalChargeInput(label = "Shipping", amount = BigDecimal("50.00"), gstRatePercent = BigDecimal("18"))
                ),
                invoiceDiscountValue = BigDecimal("20.00"),
                invoiceDiscountType = DiscountType.FIXED,
                autoRoundOff = true,
                totalPaid = BigDecimal("200.00"),
                totalCredited = BigDecimal("50.00")
            )
        )

        // Gross = 300.99, 10% item disc = 30.10, net = 270.89, inv disc = 20.00 -> item taxable = 250.89
        // Charge taxable = 50.00 -> total taxable = 300.89
        // Tax 18% split 9% + 9% -> totalBeforeRoundOff = 355.05 -> rounded = 355.00 (roundOff = -0.05)
        assertEquals(BigDecimal("300.89"), result.totalTaxableValue)
        assertEquals(BigDecimal("355.00"), result.grandTotal)
        assertEquals(BigDecimal("-0.05"), result.roundOffAdjustment)
        assertEquals(BigDecimal("105.00"), result.outstandingBalance)
    }

    @Test
    fun `payment status derivation distinguishes overdue, partial, paid, and unpaid`() {
        val now = 1_700_000_000_000L
        val pastDue = now - 86_400_000L
        val futureDue = now + 86_400_000L

        assertEquals(
            PaymentStatus.PAID,
            InvoiceCalculationEngine.derivePaymentStatus(
                InvoiceLifecycleStatus.ISSUED, BigDecimal("1000.00"), BigDecimal("1000.00"), BigDecimal.ZERO, pastDue, now
            )
        )
        assertEquals(
            PaymentStatus.PARTIALLY_PAID,
            InvoiceCalculationEngine.derivePaymentStatus(
                InvoiceLifecycleStatus.ISSUED, BigDecimal("1000.00"), BigDecimal("400.00"), BigDecimal.ZERO, futureDue, now
            )
        )
        assertEquals(
            PaymentStatus.OVERDUE,
            InvoiceCalculationEngine.derivePaymentStatus(
                InvoiceLifecycleStatus.ISSUED, BigDecimal("1000.00"), BigDecimal("0.00"), BigDecimal.ZERO, pastDue, now
            )
        )
    }

    @Test
    fun `Indian currency, amount in words, GSTIN validation, and invoice numbering`() {
        assertEquals("₹12,45,680.50", IndianFormatting.formatCurrency(1245680.50))
        assertEquals(
            "Two Lakh Forty Five Thousand Six Hundred Eighty Rupees and Fifty Paise Only",
            IndianFormatting.amountToWords(BigDecimal("245680.50"))
        )
        assertEquals("Rupees Zero Only", IndianFormatting.amountToWords(BigDecimal.ZERO))

        assertTrue(IndianFormatting.isValidGstin("29AABCA4821F1Z5"))
        assertFalse(IndianFormatting.isValidGstin("99INVALIDGSTIN1"))
        assertEquals("29", IndianFormatting.extractStateCodeFromGstin("29AABCA4821F1Z5"))
        assertEquals("ADS/26-27/007", IndianFormatting.formatInvoiceNumber("ADS", "26-27", 7, 3, true))
    }
}
