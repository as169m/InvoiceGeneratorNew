package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InvoiceStudioDao {

    // Companies
    @Query("SELECT * FROM companies ORDER BY isArchived ASC, createdAt ASC")
    fun observeAllCompanies(): Flow<List<CompanyEntity>>

    @Query("SELECT * FROM companies WHERE id = :id")
    suspend fun getCompanyById(id: Long): CompanyEntity?

    @Query("SELECT COUNT(*) FROM companies")
    suspend fun countCompanies(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompany(company: CompanyEntity): Long

    @Update
    suspend fun updateCompany(company: CompanyEntity)

    // Bank Accounts
    @Query("SELECT * FROM bank_accounts WHERE companyId = :companyId ORDER BY isPrimary DESC, id ASC")
    fun observeBankAccounts(companyId: Long): Flow<List<BankAccountEntity>>

    @Query("SELECT * FROM bank_accounts WHERE companyId = :companyId ORDER BY isPrimary DESC, id ASC")
    suspend fun getBankAccountsSync(companyId: Long): List<BankAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBankAccount(account: BankAccountEntity): Long

    @Query("DELETE FROM bank_accounts WHERE id = :id")
    suspend fun deleteBankAccount(id: Long)

    // Customers
    @Query("SELECT * FROM customers WHERE companyId = :companyId ORDER BY name ASC")
    fun observeCustomers(companyId: Long): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomer(id: Long)

    // Products & Services
    @Query("SELECT * FROM products WHERE companyId = :companyId ORDER BY name ASC")
    fun observeProducts(companyId: Long): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProduct(id: Long)

    // Invoices
    @Query("SELECT * FROM invoices WHERE companyId = :companyId ORDER BY invoiceDate DESC, id DESC")
    fun observeInvoices(companyId: Long): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE id = :invoiceId")
    suspend fun getInvoiceById(invoiceId: Long): InvoiceEntity?

    @Query("SELECT COUNT(*) FROM invoices WHERE companyId = :companyId")
    suspend fun countInvoicesForCompany(companyId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Query("DELETE FROM invoices WHERE id = :invoiceId AND lifecycleStatus = 'DRAFT'")
    suspend fun deleteDraftInvoice(invoiceId: Long)

    // Invoice Items & Charges
    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId ORDER BY sortOrder ASC, id ASC")
    suspend fun getInvoiceItemsSync(invoiceId: Long): List<InvoiceItemEntity>

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId ORDER BY sortOrder ASC, id ASC")
    fun observeInvoiceItems(invoiceId: Long): Flow<List<InvoiceItemEntity>>

    @Query("SELECT * FROM invoice_items WHERE invoiceId IN (SELECT id FROM invoices WHERE companyId = :companyId)")
    fun observeAllInvoiceItemsForCompany(companyId: Long): Flow<List<InvoiceItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoiceItems(items: List<InvoiceItemEntity>)

    @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteInvoiceItems(invoiceId: Long)

    @Query("SELECT * FROM invoice_charges WHERE invoiceId = :invoiceId ORDER BY id ASC")
    suspend fun getInvoiceChargesSync(invoiceId: Long): List<InvoiceChargeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoiceCharges(charges: List<InvoiceChargeEntity>)

    @Query("DELETE FROM invoice_charges WHERE invoiceId = :invoiceId")
    suspend fun deleteInvoiceCharges(invoiceId: Long)

    // Payments
    @Query("SELECT * FROM payments WHERE companyId = :companyId ORDER BY paymentDate DESC, id DESC")
    fun observePayments(companyId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE invoiceId = :invoiceId ORDER BY paymentDate DESC")
    suspend fun getPaymentsForInvoiceSync(invoiceId: Long): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE id = :id")
    suspend fun getPaymentById(id: Long): PaymentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Update
    suspend fun updatePayment(payment: PaymentEntity)

    // Quotations
    @Query("SELECT * FROM quotations WHERE companyId = :companyId ORDER BY quotationDate DESC, id DESC")
    fun observeQuotations(companyId: Long): Flow<List<QuotationEntity>>

    @Query("SELECT * FROM quotations WHERE id = :id")
    suspend fun getQuotationById(id: Long): QuotationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuotation(quotation: QuotationEntity): Long

    @Update
    suspend fun updateQuotation(quotation: QuotationEntity)

    @Query("DELETE FROM quotations WHERE id = :id")
    suspend fun deleteQuotation(id: Long)

    @Query("SELECT * FROM quotation_items WHERE quotationId = :quotationId ORDER BY id ASC")
    suspend fun getQuotationItemsSync(quotationId: Long): List<QuotationItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuotationItems(items: List<QuotationItemEntity>)

    @Query("DELETE FROM quotation_items WHERE quotationId = :quotationId")
    suspend fun deleteQuotationItems(quotationId: Long)

    // Adjustment Notes (Credit & Debit Notes)
    @Query("SELECT * FROM adjustment_notes WHERE companyId = :companyId ORDER BY noteDate DESC, id DESC")
    fun observeAdjustmentNotes(companyId: Long): Flow<List<AdjustmentNoteEntity>>

    @Query("SELECT * FROM adjustment_notes WHERE invoiceId = :invoiceId")
    suspend fun getAdjustmentsForInvoiceSync(invoiceId: Long): List<AdjustmentNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdjustmentNote(note: AdjustmentNoteEntity): Long

    // Recurring Invoices
    @Query("SELECT * FROM recurring_invoices WHERE companyId = :companyId ORDER BY nextRunDate ASC")
    fun observeRecurringInvoices(companyId: Long): Flow<List<RecurringInvoiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringInvoice(schedule: RecurringInvoiceEntity): Long

    @Update
    suspend fun updateRecurringInvoice(schedule: RecurringInvoiceEntity)

    @Query("DELETE FROM recurring_invoices WHERE id = :id")
    suspend fun deleteRecurringInvoice(id: Long)

    // Audit Logs
    @Query("SELECT * FROM audit_logs WHERE companyId = :companyId ORDER BY timestamp DESC LIMIT 120")
    fun observeAuditLogs(companyId: Long): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity): Long
}
