package com.example.domain.model

enum class InvoiceType(val label: String, val taxEnabled: Boolean) {
    GST_TAX_INVOICE("GST Tax Invoice", true),
    NON_GST_INVOICE("Non-GST Invoice", false),
    BILL_OF_SUPPLY("Bill of Supply", false),
    PROFORMA_INVOICE("Proforma Invoice", true),
    EXPORT_INVOICE("Export Invoice", false)
}

enum class InvoiceLifecycleStatus(val label: String) {
    DRAFT("Draft"),
    ISSUED("Issued"),
    CANCELLED("Cancelled")
}

enum class PaymentStatus(val label: String) {
    UNPAID("Unpaid"),
    PARTIALLY_PAID("Partial"),
    PAID("Paid"),
    OVERDUE("Overdue")
}

enum class DiscountType(val label: String, val symbol: String) {
    PERCENTAGE("Percentage", "%"),
    FIXED("Fixed", "₹")
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    NEFT("NEFT"),
    RTGS("RTGS"),
    IMPS("IMPS"),
    CASH("Cash"),
    CHEQUE("Cheque"),
    CREDIT_CARD("Credit Card"),
    DEBIT_CARD("Debit Card"),
    OTHER("Other")
}

enum class QuotationStatus(val label: String) {
    DRAFT("Draft"),
    SENT("Sent"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected"),
    EXPIRED("Expired"),
    CONVERTED("Converted")
}

enum class AdjustmentType(val label: String, val prefix: String) {
    CREDIT_NOTE("Credit Note", "CN"),
    DEBIT_NOTE("Debit Note", "DN")
}

enum class RecurringFrequency(val label: String, val intervalDays: Int) {
    WEEKLY("Weekly", 7),
    MONTHLY("Monthly", 30),
    QUARTERLY("Quarterly", 90),
    HALF_YEARLY("Half-Yearly", 182),
    YEARLY("Yearly", 365)
}

enum class DocumentTemplate(
    val id: String,
    val displayName: String,
    val tagline: String,
    val defaultAccentHex: Long,
    val category: String
) {
    CLASSIC_CORPORATE(
        "classic_corporate",
        "Classic Corporate",
        "Traditional navy header, structured grid & banking footer",
        0xFF1E3A8A,
        "Corporate"
    ),
    MODERN_MINIMAL(
        "modern_minimal",
        "Modern Minimal",
        "Pure white canvas, crisp hairlines & prominent total",
        0xFF0F172A,
        "Minimal"
    ),
    EXECUTIVE_DARK(
        "executive_dark",
        "Executive Dark",
        "Obsidian navy banner with champagne gold typography",
        0xFF0B1120,
        "Executive"
    ),
    GST_PROFESSIONAL(
        "gst_professional",
        "GST Professional",
        "India tax invoice with HSN/SAC & CGST/SGST/IGST summary",
        0xFF2563EB,
        "GST India"
    ),
    FREELANCER(
        "freelancer",
        "Freelancer",
        "Oversized editorial heading & prominent UPI payment block",
        0xFF7C3AED,
        "Creative"
    ),
    CREATIVE_STUDIO(
        "creative_studio",
        "Creative Studio",
        "Asymmetric side accent strip with contemporary styling",
        0xFF0D9488,
        "Creative"
    ),
    INDUSTRIAL(
        "industrial",
        "Industrial",
        "Table-heavy PO, delivery & unit specification layout",
        0xFF334155,
        "Wholesale"
    ),
    ELEGANT_PREMIUM(
        "elegant_premium",
        "Elegant Premium",
        "Double-rule gold borders & centered luxury wordmark",
        0xFFB45309,
        "Luxury"
    ),
    COMPACT_BUSINESS(
        "compact_business",
        "Compact Business",
        "High-density layout engineered for 20+ line items",
        0xFF1D4ED8,
        "Retail"
    ),
    MODERN_BLUE(
        "modern_blue",
        "Modern Blue",
        "Rounded blue info cards & highlighted amount due ribbon",
        0xFF2563EB,
        "Modern"
    );

    companion object {
        fun fromId(id: String): DocumentTemplate =
            entries.firstOrNull { it.id == id } ?: GST_PROFESSIONAL
    }
}

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AccentPreset(val label: String, val primaryHex: Long, val secondaryHex: Long) {
    ROYAL_BLUE("Royal Blue", 0xFF2563EB, 0xFF7C3AED),
    DEEP_INDIGO("Deep Indigo", 0xFF4F46E5, 0xFF0EA5E9),
    EMERALD("Emerald", 0xFF059669, 0xFF0D9488),
    SLATE_NAVY("Executive Navy", 0xFF1E3A8A, 0xFFD97706),
    AMBER_GOLD("Champagne Gold", 0xFFB45309, 0xFF1E293B),
    CRIMSON("Ruby Red", 0xFFDC2626, 0xFF7C3AED);

    companion object {
        fun fromName(name: String): AccentPreset =
            entries.firstOrNull { it.name == name } ?: ROYAL_BLUE
    }
}

enum class DateFilterPreset(val label: String) {
    ALL_TIME("All Time"),
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    THIS_WEEK("This Week"),
    FINANCIAL_YEAR("FY 26-27")
}

data class IndianState(val code: String, val name: String, val isUnionTerritory: Boolean = false)

object IndianStates {
    val all: List<IndianState> = listOf(
        IndianState("01", "Jammu and Kashmir", true),
        IndianState("02", "Himachal Pradesh"),
        IndianState("03", "Punjab"),
        IndianState("04", "Chandigarh", true),
        IndianState("05", "Uttarakhand"),
        IndianState("06", "Haryana"),
        IndianState("07", "Delhi", true),
        IndianState("08", "Rajasthan"),
        IndianState("09", "Uttar Pradesh"),
        IndianState("10", "Bihar"),
        IndianState("11", "Sikkim"),
        IndianState("12", "Arunachal Pradesh"),
        IndianState("13", "Nagaland"),
        IndianState("14", "Manipur"),
        IndianState("15", "Mizoram"),
        IndianState("16", "Tripura"),
        IndianState("17", "Meghalaya"),
        IndianState("18", "Assam"),
        IndianState("19", "West Bengal"),
        IndianState("20", "Jharkhand"),
        IndianState("21", "Odisha"),
        IndianState("22", "Chhattisgarh"),
        IndianState("23", "Madhya Pradesh"),
        IndianState("24", "Gujarat"),
        IndianState("26", "Dadra & Nagar Haveli and Daman & Diu", true),
        IndianState("27", "Maharashtra"),
        IndianState("29", "Karnataka"),
        IndianState("30", "Goa"),
        IndianState("31", "Lakshadweep", true),
        IndianState("32", "Kerala"),
        IndianState("33", "Tamil Nadu"),
        IndianState("34", "Puducherry", true),
        IndianState("35", "Andaman and Nicobar Islands", true),
        IndianState("36", "Telangana"),
        IndianState("37", "Andhra Pradesh"),
        IndianState("38", "Ladakh", true)
    )

    fun byCode(code: String): IndianState? = all.firstOrNull { it.code == code.padStart(2, '0') }

    fun byName(name: String): IndianState? =
        all.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    val standardUnits: List<String> = listOf(
        "Nos", "PCS", "KG", "Gram", "Litre", "Meter", "Sq.ft", "Sq.m",
        "Rft", "Box", "Set", "Hour", "Day", "Month", "Job"
    )

    val standardGstRates: List<Double> = listOf(0.0, 5.0, 12.0, 18.0, 28.0)
}
