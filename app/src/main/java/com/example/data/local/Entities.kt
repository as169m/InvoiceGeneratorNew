package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "companies")
data class CompanyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val legalName: String = "",
    val businessType: String = "Private Limited",
    val gstin: String = "",
    val pan: String = "",
    val cin: String = "",
    val udyamNumber: String = "",
    val email: String = "",
    val phone: String = "",
    val website: String = "",
    val addressLine1: String = "",
    val addressLine2: String = "",
    val city: String = "",
    val state: String = "Karnataka",
    val stateCode: String = "29",
    val postalCode: String = "",
    val country: String = "India",
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val financialYear: String = "26-27",
    val invoicePrefix: String = "INV",
    val nextInvoiceSeq: Int = 1,
    val quotationPrefix: String = "QTN",
    val nextQuotationSeq: Int = 1,
    val creditNotePrefix: String = "CN",
    val nextCreditNoteSeq: Int = 1,
    val receiptPrefix: String = "RCPT",
    val nextReceiptSeq: Int = 1,
    val includeFyInNumber: Boolean = true,
    val defaultPaymentTermsDays: Int = 15,
    val autoRoundOff: Boolean = true,
    val defaultTemplateId: String = "gst_professional",
    val primaryBrandColorHex: Long = 0xFF2563EB,
    val secondaryBrandColorHex: Long = 0xFF7C3AED,
    val logoUri: String = "",
    val signatureLabel: String = "Authorized Signatory",
    val defaultNotes: String = "Thank you for your business!",
    val defaultTerms: String = "1. Payment is due within the agreed credit period.\n2. Interest @18% p.a. will be charged on overdue invoices.\n3. All disputes are subject to local jurisdiction.",
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bank_accounts",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("companyId")]
)
data class BankAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val accountHolderName: String,
    val bankName: String,
    val branch: String = "",
    val accountNumber: String,
    val ifscCode: String,
    val swiftCode: String = "",
    val upiId: String = "",
    val isPrimary: Boolean = true
)

@Entity(
    tableName = "customers",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("companyId"), Index("name")]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val customerType: String = "BUSINESS", // BUSINESS or INDIVIDUAL
    val name: String,
    val businessName: String = "",
    val contactPerson: String = "",
    val email: String = "",
    val phone: String = "",
    val gstin: String = "",
    val pan: String = "",
    val billingAddress: String = "",
    val shippingAddress: String = "",
    val city: String = "",
    val state: String = "Karnataka",
    val stateCode: String = "29",
    val postalCode: String = "",
    val country: String = "India",
    val openingBalance: Double = 0.0,
    val creditLimit: Double = 0.0,
    val defaultPaymentTermsDays: Int = 15,
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("companyId"), Index("name")]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val itemType: String = "SERVICE", // PRODUCT or SERVICE
    val name: String,
    val sku: String = "",
    val description: String = "",
    val category: String = "General",
    val hsnSac: String = "",
    val unit: String = "Nos",
    val sellingPrice: Double,
    val purchasePrice: Double = 0.0,
    val defaultDiscount: Double = 0.0,
    val discountType: String = "PERCENTAGE",
    val gstRatePercent: Double = 18.0,
    val cessRatePercent: Double = 0.0,
    val taxInclusive: Boolean = false,
    val isActive: Boolean = true
)

@Entity(
    tableName = "invoices",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("companyId"),
        Index("customerId"),
        Index("invoiceDate"),
        Index("dueDate"),
        Index(value = ["companyId", "invoiceNumber"], unique = true)
    ]
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val customerId: Long,
    val customerNameSnapshot: String,
    val customerGstinSnapshot: String = "",
    val customerAddressSnapshot: String = "",
    val customerStateSnapshot: String = "",
    val customerStateCodeSnapshot: String = "",
    val invoiceNumber: String,
    val invoiceType: String = "GST_TAX_INVOICE",
    val lifecycleStatus: String = "ISSUED", // DRAFT, ISSUED, CANCELLED
    val paymentStatus: String = "UNPAID",   // UNPAID, PARTIALLY_PAID, PAID, OVERDUE
    val invoiceDate: Long,
    val dueDate: Long,
    val financialYear: String = "26-27",
    val poNumber: String = "",
    val referenceNumber: String = "",
    val projectName: String = "",
    val placeOfSupplyState: String = "Karnataka",
    val placeOfSupplyStateCode: String = "29",
    val reverseCharge: Boolean = false,
    val invoiceDiscountValue: Double = 0.0,
    val invoiceDiscountType: String = "FIXED",
    val autoRoundOff: Boolean = true,
    val manualRoundOff: Double = 0.0,
    val subtotal: Double = 0.0,
    val totalDiscount: Double = 0.0,
    val totalTaxableValue: Double = 0.0,
    val totalAdditionalCharges: Double = 0.0,
    val totalCgst: Double = 0.0,
    val totalSgst: Double = 0.0,
    val totalIgst: Double = 0.0,
    val totalCess: Double = 0.0,
    val totalTax: Double = 0.0,
    val roundOffAdjustment: Double = 0.0,
    val grandTotal: Double = 0.0,
    val amountPaid: Double = 0.0,
    val amountCredited: Double = 0.0,
    val outstandingBalance: Double = 0.0,
    val templateId: String = "gst_professional",
    val accentColorHex: Long = 0xFF2563EB,
    val bankAccountId: Long? = null,
    val paymentTerms: String = "Net 15 Days",
    val notes: String = "",
    val termsAndConditions: String = "",
    val sourceQuotationId: Long? = null,
    val revisionNumber: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "invoice_items",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("invoiceId")]
)
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val sortOrder: Int = 0,
    val productId: Long? = null,
    val name: String,
    val description: String = "",
    val hsnSac: String = "",
    val quantity: Double = 1.0,
    val unit: String = "Nos",
    val unitPrice: Double = 0.0,
    val discountValue: Double = 0.0,
    val discountType: String = "PERCENTAGE",
    val gstRatePercent: Double = 18.0,
    val cessRatePercent: Double = 0.0,
    val taxInclusive: Boolean = false,
    val taxableValue: Double = 0.0,
    val cgstAmount: Double = 0.0,
    val sgstAmount: Double = 0.0,
    val igstAmount: Double = 0.0,
    val cessAmount: Double = 0.0,
    val lineTotal: Double = 0.0
)

@Entity(
    tableName = "invoice_charges",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("invoiceId")]
)
data class InvoiceChargeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val label: String,
    val amount: Double,
    val gstRatePercent: Double = 0.0,
    val taxAmount: Double = 0.0,
    val totalAmount: Double = 0.0
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("companyId"), Index("customerId"), Index("invoiceId"), Index("paymentDate")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val customerId: Long,
    val customerNameSnapshot: String,
    val invoiceId: Long?,
    val invoiceNumberSnapshot: String = "",
    val receiptNumber: String,
    val paymentDate: Long,
    val amount: Double,
    val paymentMethod: String = "UPI",
    val transactionReference: String = "",
    val notes: String = "",
    val isReversed: Boolean = false,
    val reversalReason: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "quotations",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("companyId"), Index("customerId")]
)
data class QuotationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val customerId: Long,
    val customerNameSnapshot: String,
    val quotationNumber: String,
    val quotationDate: Long,
    val validUntilDate: Long,
    val status: String = "SENT", // DRAFT, SENT, ACCEPTED, REJECTED, EXPIRED, CONVERTED
    val placeOfSupplyState: String = "Karnataka",
    val placeOfSupplyStateCode: String = "29",
    val subtotal: Double = 0.0,
    val totalTax: Double = 0.0,
    val grandTotal: Double = 0.0,
    val notes: String = "",
    val convertedInvoiceId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "quotation_items",
    foreignKeys = [
        ForeignKey(
            entity = QuotationEntity::class,
            parentColumns = ["id"],
            childColumns = ["quotationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("quotationId")]
)
data class QuotationItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quotationId: Long,
    val name: String,
    val description: String = "",
    val hsnSac: String = "",
    val quantity: Double = 1.0,
    val unit: String = "Nos",
    val unitPrice: Double = 0.0,
    val gstRatePercent: Double = 18.0,
    val lineTotal: Double = 0.0
)

@Entity(
    tableName = "adjustment_notes",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("companyId"), Index("invoiceId")]
)
data class AdjustmentNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val customerId: Long,
    val customerNameSnapshot: String,
    val invoiceId: Long,
    val invoiceNumberSnapshot: String,
    val noteType: String = "CREDIT_NOTE", // CREDIT_NOTE or DEBIT_NOTE
    val noteNumber: String,
    val noteDate: Long,
    val taxableAmount: Double,
    val taxAmount: Double,
    val totalAmount: Double,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "recurring_invoices",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("companyId"), Index("customerId")]
)
data class RecurringInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val customerId: Long,
    val customerNameSnapshot: String,
    val title: String,
    val frequency: String = "MONTHLY",
    val itemSummary: String,
    val baseAmount: Double,
    val gstRatePercent: Double = 18.0,
    val nextRunDate: Long,
    val lastRunDate: Long? = null,
    val autoIssue: Boolean = true,
    val isActive: Boolean = true
)

@Entity(
    tableName = "audit_logs",
    indices = [Index("companyId"), Index("timestamp")]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val action: String,
    val entityType: String,
    val entityRef: String,
    val summary: String,
    val timestamp: Long = System.currentTimeMillis()
)
