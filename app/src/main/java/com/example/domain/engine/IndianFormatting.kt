package com.example.domain.engine

import com.example.domain.model.IndianStates
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object IndianFormatting {

    private val ONES = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    )
    private val TENS = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    )

    private val GSTIN_REGEX = Regex("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$")

    /**
     * Formats an amount using Indian numbering commas: e.g. ₹12,45,680.50
     */
    fun formatCurrency(amount: Double, symbol: String = "₹"): String {
        return formatCurrency(BigDecimal.valueOf(amount), symbol)
    }

    fun formatCurrency(amount: BigDecimal, symbol: String = "₹"): String {
        val scaled = amount.setScale(2, RoundingMode.HALF_UP)
        val isNegative = scaled.signum() < 0
        val abs = scaled.abs()
        val parts = abs.toPlainString().split(".")
        val intPart = parts[0]
        val decPart = parts.getOrElse(1) { "00" }.padEnd(2, '0').take(2)

        val formattedInt = if (intPart.length <= 3) {
            intPart
        } else {
            val lastThree = intPart.takeLast(3)
            val rest = intPart.dropLast(3)
            val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
            "$groupedRest,$lastThree"
        }
        val sign = if (isNegative) "-" else ""
        return "$sign$symbol$formattedInt.$decPart"
    }

    fun formatCompactCurrency(amount: Double, symbol: String = "₹"): String {
        val abs = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            abs >= 1_00_00_000.0 -> String.format(Locale.US, "%s%s%.2f Cr", sign, symbol, abs / 1_00_00_000.0)
            abs >= 1_00_000.0 -> String.format(Locale.US, "%s%s%.2f L", sign, symbol, abs / 1_00_000.0)
            abs >= 1_000.0 -> String.format(Locale.US, "%s%s%.1f K", sign, symbol, abs / 1_000.0)
            else -> formatCurrency(amount, symbol)
        }
    }

    /**
     * Converts a monetary amount into Indian numbering words (Crore, Lakh, Thousand, Paise).
     */
    fun amountToWords(amount: BigDecimal, currencyName: String = "Rupees", subUnitName: String = "Paise"): String {
        val scaled = amount.abs().setScale(2, RoundingMode.HALF_UP)
        val whole = scaled.toLong()
        val paise = scaled.remainder(BigDecimal.ONE).multiply(BigDecimal("100")).toInt()

        if (whole == 0L && paise == 0) {
            return "$currencyName Zero Only"
        }

        val wholeWords = if (whole > 0L) "${convertWholeNumber(whole)} $currencyName" else ""
        val paiseWords = if (paise > 0) "${convertUnderThousand(paise)} $subUnitName" else ""

        return when {
            wholeWords.isNotBlank() && paiseWords.isNotBlank() -> "$wholeWords and $paiseWords Only"
            wholeWords.isNotBlank() -> "$wholeWords Only"
            else -> "$paiseWords Only"
        }.trim()
    }

    private fun convertWholeNumber(n: Long): String {
        if (n == 0L) return "Zero"
        val sb = StringBuilder()
        var rem = n

        val crores = rem / 1_00_00_000L
        rem %= 1_00_00_000L
        if (crores > 0) {
            sb.append(convertWholeNumber(crores)).append(" Crore ")
        }

        val lakhs = (rem / 1_00_000L).toInt()
        rem %= 1_00_000L
        if (lakhs > 0) {
            sb.append(convertUnderThousand(lakhs)).append(" Lakh ")
        }

        val thousands = (rem / 1_000L).toInt()
        rem %= 1_000L
        if (thousands > 0) {
            sb.append(convertUnderThousand(thousands)).append(" Thousand ")
        }

        if (rem > 0) {
            sb.append(convertUnderThousand(rem.toInt()))
        }
        return sb.toString().trim()
    }

    private fun convertUnderThousand(n: Int): String {
        val sb = StringBuilder()
        val hundreds = n / 100
        val rest = n % 100
        if (hundreds > 0) {
            sb.append(ONES[hundreds]).append(" Hundred")
            if (rest > 0) sb.append(" ")
        }
        if (rest > 0) {
            if (rest < 20) {
                sb.append(ONES[rest])
            } else {
                sb.append(TENS[rest / 10])
                val unit = rest % 10
                if (unit > 0) sb.append(" ").append(ONES[unit])
            }
        }
        return sb.toString().trim()
    }

    fun isValidGstin(gstin: String): Boolean {
        val cleaned = gstin.trim().uppercase(Locale.US)
        if (!GSTIN_REGEX.matches(cleaned)) return false
        val stateCode = cleaned.substring(0, 2)
        return IndianStates.byCode(stateCode) != null
    }

    fun extractStateCodeFromGstin(gstin: String): String? {
        val cleaned = gstin.trim().uppercase(Locale.US)
        if (cleaned.length < 2) return null
        val code = cleaned.substring(0, 2)
        return if (IndianStates.byCode(code) != null) code else null
    }

    fun formatInvoiceNumber(
        prefix: String,
        financialYear: String,
        sequence: Int,
        padding: Int = 3,
        includeFy: Boolean = true
    ): String {
        val cleanPrefix = prefix.trim().ifBlank { "INV" }
        val seq = sequence.toString().padStart(padding.coerceIn(3, 6), '0')
        return if (includeFy && financialYear.isNotBlank()) {
            "$cleanPrefix/$financialYear/$seq"
        } else {
            "$cleanPrefix-$seq"
        }
    }

    fun sanitizeFileName(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(120)
            .ifBlank { "Invoice_Document" }
    }

    fun formatDate(epochMillis: Long, pattern: String = "dd MMM yyyy"): String {
        val sdf = SimpleDateFormat(pattern, Locale.US)
        return sdf.format(Date(epochMillis))
    }
}
