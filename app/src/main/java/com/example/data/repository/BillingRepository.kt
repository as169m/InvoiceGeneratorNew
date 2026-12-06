package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.*
import com.example.domain.engine.AdditionalChargeInput
import com.example.domain.engine.IndianFormatting
import com.example.domain.engine.InvoiceCalculationEngine
import com.example.domain.engine.InvoiceCalculationRequest
import com.example.domain.engine.LineItemInput
import com.example.domain.model.AdjustmentType
import com.example.domain.model.DiscountType
import com.example.domain.model.InvoiceLifecycleStatus
import com.example.domain.model.InvoiceType
import com.example.domain.model.QuotationStatus
import com.example.domain.model.RecurringFrequency
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

data class FullInvoiceBundle(
    val company: CompanyEntity,
    val bankAccount: BankAccountEntity?,
    val invoice: InvoiceEntity,
    val items: List<InvoiceItemEntity>,
    val charges: List<InvoiceChargeEntity>,
    val payments: List<PaymentEntity>,
    val adjustments: List<AdjustmentNoteEntity>
)

class BillingRepository(
    private val db: InvoiceStudioDatabase
) {
    private val dao = db.dao()

    suspend fun ensureSeeded() {
        SeedDataProvider.seedIfEmpty(dao)
    }

    fun observeAllCompanies(): Flow<List<CompanyEntity>> = dao.observeAllCompanies()
    fun observeBankAccounts(companyId: Long): Flow<List<BankAccountEntity>> = dao.observeBankAccounts(companyId)
    fun observeCustomers(companyId: Long): Flow<List<CustomerEntity>> = dao.observeCustomers(companyId)
    fun observeProducts(companyId: Long): Flow<List<ProductEntity>> = dao.observeProducts(companyId)
    fun observeInvoices(companyId: Long): Flow<List<InvoiceEntity>> = dao.observeInvoices(companyId)
    fun observeAllInvoiceItems(companyId: Long): Flow<List<InvoiceItemEntity>> = dao.observeAllInvoiceItemsForCompany(companyId)
    fun observePayments(companyId: Long): Flow<List<PaymentEntity>> = dao.observePayments(companyId)
    fun observeQuotations(companyId: Long): Flow<List<QuotationEntity>> = dao.observeQuotations(companyId)
    fun observeAdjustmentNotes(companyId: Long): Flow<List<AdjustmentNoteEntity>> = dao.observeAdjustmentNotes(companyId)
    fun observeRecurringInvoices(companyId: Long): Flow<List<RecurringInvoiceEntity>> = dao.observeRecurringInvoices(companyId)
    fun observeAuditLogs(companyId: Long): Flow<List<AuditLogEntity>> = dao.observeAuditLogs(companyId)

    suspend fun getFullInvoiceBundle(invoiceId: Long): FullInvoiceBundle? {
        val invoice = dao.getInvoiceById(invoiceId) ?: return null
        val company = dao.getCompanyById(invoice.companyId) ?: return null
        val banks = dao.getBankAccountsSync(company.id)
        val bank = banks.firstOrNull { it.id == invoice.bankAccountId } ?: banks.firstOrNull()
        val items = dao.getInvoiceItemsSync(invoiceId)
        val charges = dao.getInvoiceChargesSync(invoiceId)
        val payments = dao.getPaymentsForInvoiceSync(invoiceId)
        val adjustments = dao.getAdjustmentsForInvoiceSync(invoiceId)
        return FullInvoiceBundle(company, bank, invoice, items, charges, payments, adjustments)
    }

    suspend fun saveCompany(company: CompanyEntity, initialBank: BankAccountEntity? = null): Long {
        return db.withTransaction {
            val isNew = company.id == 0L
            val id = if (isNew) dao.insertCompany(company) else {
                dao.updateCompany(company)
                company.id
            }
            if (initialBank != null && initialBank.accountNumber.isNotBlank()) {
                dao.insertBankAccount(initialBank.copy(companyId = id))
            }
            dao.insertAuditLog(
                AuditLogEntity(
                    companyId = id,
                    action = if (isNew) "COMPANY_CREATED" else "COMPANY_UPDATED",
                    entityType = "COMPANY",
                    entityRef = company.name,
                    summary = if (isNew) "Created business profile ${company.name}" else "Updated profile settings for ${company.name}"
                )
            )
            id
        }
    }

    suspend fun toggleArchiveCompany(company: CompanyEntity): Boolean {
        dao.updateCompany(company.copy(isArchived = !company.isArchived))
        dao.insertAuditLog(
            AuditLogEntity(
                companyId = company.id,
                action = if (company.isArchived) "COMPANY_RESTORED" else "COMPANY_ARCHIVED",
                entityType = "COMPANY",
                entityRef = company.name,
                summary = if (company.isArchived) "Restored company ${company.name}" else "Archived company ${company.name}"
            )
        )
        return true
    }

    suspend fun saveBankAccount(account: BankAccountEntity): Long = dao.insertBankAccount(account)
    suspend fun deleteBankAccount(id: Long) = dao.deleteBankAccount(id)

    suspend fun saveCustomer(customer: CustomerEntity): Long {
        val isNew = customer.id == 0L
        val id = if (isNew) dao.insertCustomer(customer) else {
            dao.updateCustomer(customer)
            customer.id
        }
        dao.insertAuditLog(
            AuditLogEntity(
                companyId = customer.companyId,
                action = if (isNew) "CUSTOMER_CREATED" else "CUSTOMER_UPDATED",
                entityType = "CUSTOMER",
                entityRef = customer.name,
                summary = "${if (isNew) "Added" else "Updated"} customer ${customer.name}"
            )
        )
        return id
    }

    suspend fun deleteCustomer(customer: CustomerEntity) {
        dao.deleteCustomer(customer.id)
        dao.insertAuditLog(
            AuditLogEntity(
                companyId = customer.companyId,
                action = "CUSTOMER_DELETED",
                entityType = "CUSTOMER",
                entityRef = customer.name,
                summary = "Removed customer ${customer.name}"
            )
        )
    }

    suspend fun saveProduct(product: ProductEntity): Long {
        return if (product.id == 0L) dao.insertProduct(product) else {
            dao.updateProduct(product)
            product.id
        }
    }

    suspend fun deleteProduct(id: Long) = dao.deleteProduct(id)

    suspend fun saveInvoice(
        company: CompanyEntity,
        customer: CustomerEntity,
        existingInvoiceId: Long?,
        invoiceType: InvoiceType,
        lifecycleStatus: InvoiceLifecycleStatus,
        customInvoiceNumber: String?,
        invoiceDate: Long,
        dueDate: Long,
        poNumber: String,
        referenceNumber: String,
        projectName: String,
        placeOfSupplyState: String,
        placeOfSupplyStateCode: String,
        reverseCharge: Boolean,
        items: List<LineItemInput>,
        charges: List<AdditionalChargeInput>,
        invoiceDiscountValue: BigDecimal,
        invoiceDiscountType: DiscountType,
        autoRoundOff: Boolean,
        manualRoundOff: BigDecimal,
        templateId: String,
        accentColorHex: Long,
        bankAccountId: Long?,
        paymentTerms: String,
        notes: String,
        termsAndConditions: String,
        sourceQuotationId: Long? = null
    ): Long {
        return db.withTransaction {
            val existing = existingInvoiceId?.let { dao.getInvoiceById(it) }
            val existingPaid = existing?.amountPaid ?: 0.0
            val existingCredited = existing?.amountCredited ?: 0.0

            val calc = InvoiceCalculationEngine.calculate(
                InvoiceCalculationRequest(
                    invoiceType = invoiceType,
                    supplierStateCode = company.stateCode,
                    placeOfSupplyStateCode = placeOfSupplyStateCode,
                    items = items,
                    additionalCharges = charges,
                    invoiceDiscountValue = invoiceDiscountValue,
                    invoiceDiscountType = invoiceDiscountType,
                    autoRoundOff = autoRoundOff,
                    manualRoundOff = manualRoundOff,
                    totalPaid = BigDecimal.valueOf(existingPaid),
                    totalCredited = BigDecimal.valueOf(existingCredited)
                )
            )

            val payStatus = InvoiceCalculationEngine.derivePaymentStatus(
                lifecycleStatus = lifecycleStatus,
                grandTotal = calc.grandTotal,
                totalPaid = BigDecimal.valueOf(existingPaid),
                totalCredited = BigDecimal.valueOf(existingCredited),
                dueDateEpochMillis = dueDate
            )

            // Allocate sequential invoice number atomically when creating a new invoice
            val freshCompany = dao.getCompanyById(company.id) ?: company
            val finalNumber: String
            if (existing != null) {
                finalNumber = existing.invoiceNumber
            } else if (!customInvoiceNumber.isNullOrBlank()) {
                finalNumber = customInvoiceNumber.trim()
                dao.updateCompany(freshCompany.copy(nextInvoiceSeq = freshCompany.nextInvoiceSeq + 1))
            } else {
                finalNumber = IndianFormatting.formatInvoiceNumber(
                    prefix = freshCompany.invoicePrefix,
                    financialYear = freshCompany.financialYear,
                    sequence = freshCompany.nextInvoiceSeq,
                    includeFy = freshCompany.includeFyInNumber
                )
                dao.updateCompany(freshCompany.copy(nextInvoiceSeq = freshCompany.nextInvoiceSeq + 1))
            }

            val fullAddr = listOf(customer.billingAddress, customer.city, customer.state, customer.postalCode)
                .filter { it.isNotBlank() }
                .joinToString(", ")

            val entity = InvoiceEntity(
                id = existing?.id ?: 0L,
                companyId = company.id,
                customerId = customer.id,
                customerNameSnapshot = customer.name,
                customerGstinSnapshot = customer.gstin,
                customerAddressSnapshot = fullAddr,
                customerStateSnapshot = customer.state,
                customerStateCodeSnapshot = customer.stateCode,
                invoiceNumber = finalNumber,
                invoiceType = invoiceType.name,
                lifecycleStatus = lifecycleStatus.name,
                paymentStatus = payStatus.name,
                invoiceDate = invoiceDate,
                dueDate = dueDate,
                financialYear = freshCompany.financialYear,
                poNumber = poNumber,
                referenceNumber = referenceNumber,
                projectName = projectName,
                placeOfSupplyState = placeOfSupplyState,
                placeOfSupplyStateCode = placeOfSupplyStateCode,
                reverseCharge = reverseCharge,
                invoiceDiscountValue = invoiceDiscountValue.toDouble(),
                invoiceDiscountType = invoiceDiscountType.name,
                autoRoundOff = autoRoundOff,
                manualRoundOff = manualRoundOff.toDouble(),
                subtotal = calc.grossSubtotal.toDouble(),
                totalDiscount = (calc.totalItemDiscount + calc.totalInvoiceDiscount).toDouble(),
                totalTaxableValue = calc.totalTaxableValue.toDouble(),
                totalAdditionalCharges = calc.totalAdditionalCharges.toDouble(),
                totalCgst = calc.totalCgst.toDouble(),
                totalSgst = calc.totalSgst.toDouble(),
                totalIgst = calc.totalIgst.toDouble(),
                totalCess = calc.totalCess.toDouble(),
                totalTax = calc.totalTax.toDouble(),
                roundOffAdjustment = calc.roundOffAdjustment.toDouble(),
                grandTotal = calc.grandTotal.toDouble(),
                amountPaid = existingPaid,
                amountCredited = existingCredited,
                outstandingBalance = calc.outstandingBalance.toDouble(),
                templateId = templateId,
                accentColorHex = accentColorHex,
                bankAccountId = bankAccountId,
                paymentTerms = paymentTerms,
                notes = notes,
                termsAndConditions = termsAndConditions,
                sourceQuotationId = sourceQuotationId ?: existing?.sourceQuotationId,
                revisionNumber = (existing?.revisionNumber ?: 0) + 1,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )

            val savedId = if (existing == null) dao.insertInvoice(entity) else {
                dao.updateInvoice(entity)
                existing.id
            }

            dao.deleteInvoiceItems(savedId)
            dao.insertInvoiceItems(
                calc.lines.mapIndexed { index, line ->
                    InvoiceItemEntity(
                        invoiceId = savedId,
                        sortOrder = index,
                        name = line.input.name,
                        description = line.input.description,
                        hsnSac = line.input.hsnSac,
                        quantity = line.input.quantity.toDouble(),
                        unit = line.input.unit,
                        unitPrice = line.input.unitPrice.toDouble(),
                        discountValue = line.input.discountValue.toDouble(),
                        discountType = line.input.discountType.name,
                        gstRatePercent = line.input.gstRatePercent.toDouble(),
                        cessRatePercent = line.input.cessRatePercent.toDouble(),
                        taxInclusive = line.input.taxInclusive,
                        taxableValue = line.taxableValue.toDouble(),
                        cgstAmount = line.cgstAmount.toDouble(),
                        sgstAmount = line.sgstAmount.toDouble(),
                        igstAmount = line.igstAmount.toDouble(),
                        cessAmount = line.cessAmount.toDouble(),
                        lineTotal = line.lineTotal.toDouble()
                    )
                }
            )

            dao.deleteInvoiceCharges(savedId)
            if (calc.charges.isNotEmpty()) {
                dao.insertInvoiceCharges(
                    calc.charges.map { ch ->
                        InvoiceChargeEntity(
                            invoiceId = savedId,
                            label = ch.input.label,
                            amount = ch.taxableAmount.toDouble(),
                            gstRatePercent = ch.input.gstRatePercent.toDouble(),
                            taxAmount = ch.totalTaxAmount.toDouble(),
                            totalAmount = ch.totalAmount.toDouble()
                        )
                    }
                )
            }

            dao.insertAuditLog(
                AuditLogEntity(
                    companyId = company.id,
                    action = when {
                        existing == null && lifecycleStatus == InvoiceLifecycleStatus.DRAFT -> "DRAFT_CREATED"
                        existing == null -> "INVOICE_ISSUED"
                        else -> "INVOICE_REVISED"
                    },
                    entityType = "INVOICE",
                    entityRef = finalNumber,
                    summary = "${if (existing == null) "Created" else "Updated"} invoice $finalNumber (${IndianFormatting.formatCurrency(calc.grandTotal, company.currencySymbol)}) for ${customer.name}"
                )
            )
            savedId
        }
    }

    suspend fun updateInvoiceTemplate(invoiceId: Long, templateId: String, accentHex: Long) {
        val inv = dao.getInvoiceById(invoiceId) ?: return
        dao.updateInvoice(inv.copy(templateId = templateId, accentColorHex = accentHex, updatedAt = System.currentTimeMillis()))
    }

    suspend fun issueDraftInvoice(invoiceId: Long) {
        db.withTransaction {
            val inv = dao.getInvoiceById(invoiceId) ?: return@withTransaction
            val payStatus = InvoiceCalculationEngine.derivePaymentStatus(
                lifecycleStatus = InvoiceLifecycleStatus.ISSUED,
                grandTotal = BigDecimal.valueOf(inv.grandTotal),
                totalPaid = BigDecimal.valueOf(inv.amountPaid),
                totalCredited = BigDecimal.valueOf(inv.amountCredited),
                dueDateEpochMillis = inv.dueDate
            )
            dao.updateInvoice(
                inv.copy(
                    lifecycleStatus = InvoiceLifecycleStatus.ISSUED.name,
                    paymentStatus = payStatus.name,
                    updatedAt = System.currentTimeMillis()
                )
            )
            dao.insertAuditLog(
                AuditLogEntity(
                    companyId = inv.companyId,
                    action = "INVOICE_ISSUED",
                    entityType = "INVOICE",
                    entityRef = inv.invoiceNumber,
                    summary = "Finalized & issued draft invoice ${inv.invoiceNumber}"
                )
            )
        }
    }

    suspend fun cancelInvoice(invoiceId: Long) {
        db.withTransaction {
            val inv = dao.getInvoiceById(invoiceId) ?: return@withTransaction
            dao.updateInvoice(
                inv.copy(
                    lifecycleStatus = InvoiceLifecycleStatus.CANCELLED.name,
                    outstandingBalance = 0.0,
                    updatedAt = System.currentTimeMillis()
                )
            )
            dao.insertAuditLog(
                AuditLogEntity(
                    companyId = inv.companyId,
                    action = "INVOICE_CANCELLED",
                    entityType = "INVOICE",
                    entityRef = inv.invoiceNumber,
                    summary = "Voided / cancelled invoice ${inv.invoiceNumber}"
                )
            )
        }
    }

    suspend fun deleteDraftInvoice(invoiceId: Long) {
        dao.deleteDraftInvoice(invoiceId)
    }

    suspend fun duplicateInvoice(invoiceId: Long): Long? {
        return db.withTransaction {
            val orig = dao.getInvoiceById(invoiceId) ?: return@withTransaction null
            val company = dao.getCompanyById(orig.companyId) ?: return@withTransaction null
            val items = dao.getInvoiceItemsSync(invoiceId)
            val charges = dao.getInvoiceChargesSync(invoiceId)

            val newNum = IndianFormatting.formatInvoiceNumber(
                prefix = company.invoicePrefix,
                financialYear = company.financialYear,
                sequence = company.nextInvoiceSeq,
                includeFy = company.includeFyInNumber
            )
            dao.updateCompany(company.copy(nextInvoiceSeq = company.nextInvoiceSeq + 1))

            val now = System.currentTimeMillis()
            val newInvId = dao.insertInvoice(
                orig.copy(
                    id = 0L,
                    invoiceNumber = newNum,
                    lifecycleStatus = InvoiceLifecycleStatus.DRAFT.name,
                    paymentStatus = "UNPAID",
                    invoiceDate = now,
                    dueDate = now + company.defaultPaymentTermsDays * 86_400_000L,
                    amountPaid = 0.0,
                    amountCredited = 0.0,
                    outstandingBalance = orig.grandTotal,
                    revisionNumber = 1,
                    createdAt = now,
                    updatedAt = now
                )
            )
            dao.insertInvoiceItems(items.map { it.copy(id = 0L, invoiceId = newInvId) })
            if (charges.isNotEmpty()) {
                dao.insertInvoiceCharges(charges.map { it.copy(id = 0L, invoiceId = newInvId) })
            }
            dao.insertAuditLog(
                AuditLogEntity(
                    companyId = company.id,
                    action = "INVOICE_DUPLICATED",
                    entityType = "INVOICE",
                    entityRef = newNum,
                    summary = "Duplicated ${orig.invoiceNumber} as draft $newNum"
                )
            )
            newInvId
        }
    }

    suspend fun recordPayment(
        company: CompanyEntity,
        customer: CustomerEntity,
        invoice: InvoiceEntity?,
        amount: Double,
        paymentMethod: String,
        transactionReference: String,
        paymentDate: Long,
        notes: String
    ): Long {
        return db.withTransaction {
            val freshCompany = dao.getCompanyById(company.id) ?: company
            val receiptNum = IndianFormatting.formatInvoiceNumber(
                prefix = freshCompany.receiptPrefix,
                financialYear = freshCompany.financialYear,
                sequence = freshCompany.nextReceiptSeq,
                includeFy = freshCompany.includeFyInNumber
            )
            dao.updateCompany(freshCompany.copy(nextReceiptSeq = freshCompany.nextReceiptSeq + 1))

            val paymentId = dao.insertPayment(
                PaymentEntity(
                    companyId = company.id,
                    customerId = customer.id,
                    customerNameSnapshot = customer.name,
                    invoiceId = invoice?.id,
                    invoiceNumberSnapshot = invoice?.invoiceNumber ?: "Advance / On Account",
                    receiptNumber = receiptNum,
                    paymentDate = paymentDate,
                    amount = amount,
                    paymentMethod = paymentMethod,
                    transactionReference = transactionReference,
                    notes = notes
                )
            )

            if (invoice != null) {
                recalculateInvoiceSettlement(invoice.id)
            }

            dao.insertAuditLog(
                AuditLogEntity(
                    companyId = company.id,
                    action = "PAYMENT_RECORDED",
                    entityType = "PAYMENT",
                    entityRef = receiptNum,
                    summary = "Recorded ${IndianFormatting.formatCurrency(amount, company.currencySymbol)} via $paymentMethod from ${customer.name}"
                )
            )
            paymentId
        }
    }

    suspend fun reversePayment(paymentId: Long, reason: String) {
        db.withTransaction {
            val pay = dao.getPaymentById(paymentId) ?: return@withTransaction
            if (pay.isReversed) return@withTransaction
            dao.updatePayment(pay.copy(isReversed = true, reversalReason = reason.ifBlank { "Reversed by user" }))
            if (pay.invoiceId != null) {
                recalculateInvoiceSettlement(pay.invoiceId)
            }
            dao.insertAuditLog(
                AuditLogEntity(
                    companyId = pay.companyId,
                    action = "PAYMENT_REVERSED",
                    entityType = "PAYMENT",
                    entityRef = pay.receiptNumber,
                    summary = "Reversed receipt ${pay.receiptNumber} (${reason.ifBlank { "Correction" }})"
                )
            )
        }
    }

    private suspend fun recalculateInvoiceSettlement(invoiceId: Long) {
        val inv = dao.getInvoiceById(invoiceId) ?: return
        val validPaid = dao.getPaymentsForInvoiceSync(invoiceId)
            .filter { !it.isReversed }
            .sumOf { it.amount }
        val credits = dao.getAdjustmentsForInvoiceSync(invoiceId)
            .filter { it.noteType == AdjustmentType.CREDIT_NOTE.name }
            .sumOf { it.totalAmount }

        val grand = BigDecimal.valueOf(inv.grandTotal)
        val paidBd = BigDecimal.valueOf(validPaid)
        val creditBd = BigDecimal.valueOf(credits)
        val outstanding = (grand - paidBd - creditBd).max(BigDecimal.ZERO)
        val lifecycle = InvoiceLifecycleStatus.entries.firstOrNull { it.name == inv.lifecycleStatus }
            ?: InvoiceLifecycleStatus.ISSUED
        val status = InvoiceCalculationEngine.derivePaymentStatus(
            lifecycleStatus = lifecycle,
            grandTotal = grand,
            totalPaid = paidBd,
            totalCredited = creditBd,
            dueDateEpochMillis = inv.dueDate
        )
        dao.updateInvoice(
            inv.copy(
                amountPaid = paidBd.toDouble(),
                amountCredited = creditBd.toDouble(),
                outstandingBalance = outstanding.toDouble(),
                paymentStatus = status.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    // Quotations
    suspend fun createQuotation(
        company: CompanyEntity,
        customer: CustomerEntity,
        items: List<LineItemInput>,
        validDays: Int,
        notes: String
    ): Long {
        return db.withTransaction {
            val freshCompany = dao.getCompanyById(company.id) ?: company
            val qtnNumber = IndianFormatting.formatInvoiceNumber(
                prefix = freshCompany.quotationPrefix,
                financialYear = freshCompany.financialYear,
                sequence = freshCompany.nextQuotationSeq,
                includeFy = freshCompany.includeFyInNumber
            )
            dao.updateCompany(freshCompany.copy(nextQuotationSeq = freshCompany.nextQuotationSeq + 1))

            val calc = InvoiceCalculationEngine.calculate(
                InvoiceCalculationRequest(
                    invoiceType = InvoiceType.GST_TAX_INVOICE,
                    supplierStateCode = freshCompany.stateCode,
                    placeOfSupplyStateCode = customer.stateCode,
                    items = items,
                    autoRoundOff = freshCompany.autoRoundOff
                )
            )
            val now = System.currentTimeMillis()
            val qtnId = dao.insertQuotation(
                QuotationEntity(
                    companyId = company.id,
                    customerId = customer.id,
                    customerNameSnapshot = customer.name,
                    quotationNumber = qtnNumber,
                    quotationDate = now,
                    validUntilDate = now + validDays * 86_400_000L,
                    status = QuotationStatus.SENT.name,
                    placeOfSupplyState = customer.state,
                    placeOfSupplyStateCode = customer.stateCode,
                    subtotal = calc.totalTaxableValue.toDouble(),
                    totalTax = calc.totalTax.toDouble(),
                    grandTotal = calc.grandTotal.toDouble(),
                    notes = notes
                )
            )
            dao.insertQuotationItems(
                calc.lines.map { l ->
                    QuotationItemEntity(
                        quotationId = qtnId,
                        name = l.input.name,
                        description = l.input.description,
                        hsnSac = l.input.hsnSac,
                        quantity = l.input.quantity.toDouble(),
                        unit = l.input.unit,
                        unitPrice = l.input.unitPrice.toDouble(),
                        gstRatePercent = l.input.gstRatePercent.toDouble(),
                        lineTotal = l.lineTotal.toDouble()
                    )
                }
            )
            dao.insertAuditLog(
                AuditLogEntity(
                    companyId = company.id,
                    action = "QUOTATION_CREATED",
                    entityType = "QUOTATION",
                    entityRef = qtnNumber,
                    summary = "Created quotation $qtnNumber for ${customer.name}"
                )
            )
            qtnId
        }
    }

    suspend fun updateQuotationStatus(quotationId: Long, status: QuotationStatus) {
        val qtn = dao.getQuotationById(quotationId) ?: return
        dao.updateQuotation(qtn.copy(status = status.name))
    }

    suspend fun convertQuotationToInvoice(quotationId: Long): Long? {
        return db.withTransaction {
            val qtn = dao.getQuotationById(quotationId) ?: return@withTransaction null
            if (qtn.convertedInvoiceId != null) return@withTransaction qtn.convertedInvoiceId

            val company = dao.getCompanyById(qtn.companyId) ?: return@withTransaction null
            val customer = dao.getCustomerById(qtn.customerId) ?: return@withTransaction null
            val qItems = dao.getQuotationItemsSync(quotationId)
            val banks = dao.getBankAccountsSync(company.id)

            val now = System.currentTimeMillis()
            val invId = saveInvoice(
                company = company,
                customer = customer,
                existingInvoiceId = null,
                invoiceType = InvoiceType.GST_TAX_INVOICE,
                lifecycleStatus = InvoiceLifecycleStatus.ISSUED,
                customInvoiceNumber = null,
                invoiceDate = now,
                dueDate = now + company.defaultPaymentTermsDays * 86_400_000L,
                poNumber = "",
                referenceNumber = qtn.quotationNumber,
                projectName = "From ${qtn.quotationNumber}",
                placeOfSupplyState = qtn.placeOfSupplyState,
                placeOfSupplyStateCode = qtn.placeOfSupplyStateCode,
                reverseCharge = false,
                items = qItems.map {
                    LineItemInput(
                        name = it.name,
                        description = it.description,
                        hsnSac = it.hsnSac,
                        quantity = BigDecimal.valueOf(it.quantity),
                        unit = it.unit,
                        unitPrice = BigDecimal.valueOf(it.unitPrice),
                        gstRatePercent = BigDecimal.valueOf(it.gstRatePercent)
                    )
                },
                charges = emptyList(),
                invoiceDiscountValue = BigDecimal.ZERO,
                invoiceDiscountType = DiscountType.FIXED,
                autoRoundOff = company.autoRoundOff,
                manualRoundOff = BigDecimal.ZERO,
                templateId = company.defaultTemplateId,
                accentColorHex = company.primaryBrandColorHex,
                bankAccountId = banks.firstOrNull()?.id,
                paymentTerms = "Net ${company.defaultPaymentTermsDays} Days",
                notes = qtn.notes.ifBlank { company.defaultNotes },
                termsAndConditions = company.defaultTerms,
                sourceQuotationId = qtn.id
            )

            dao.updateQuotation(qtn.copy(status = QuotationStatus.CONVERTED.name, convertedInvoiceId = invId))
            invId
        }
    }

    // Credit & Debit Notes
    suspend fun createAdjustmentNote(
        company: CompanyEntity,
        invoice: InvoiceEntity,
        type: AdjustmentType,
        taxableAmount: Double,
        gstRatePercent: Double,
        reason: String
    ): Long {
        return db.withTransaction {
            val freshCompany = dao.getCompanyById(company.id) ?: company
            val prefix = if (type == AdjustmentType.CREDIT_NOTE) freshCompany.creditNotePrefix else "DN"
            val noteNum = IndianFormatting.formatInvoiceNumber(
                prefix = prefix,
                financialYear = freshCompany.financialYear,
                sequence = freshCompany.nextCreditNoteSeq,
                includeFy = freshCompany.includeFyInNumber
            )
            dao.updateCompany(freshCompany.copy(nextCreditNoteSeq = freshCompany.nextCreditNoteSeq + 1))

            val tax = BigDecimal.valueOf(taxableAmount)
                .multiply(BigDecimal.valueOf(gstRatePercent))
                .divide(BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP)
                .toDouble()
            val total = BigDecimal.valueOf(taxableAmount + tax)
                .setScale(2, java.math.RoundingMode.HALF_UP)
                .toDouble()

            val noteId = dao.insertAdjustmentNote(
                AdjustmentNoteEntity(
                    companyId = company.id,
                    customerId = invoice.customerId,
                    customerNameSnapshot = invoice.customerNameSnapshot,
                    invoiceId = invoice.id,
                    invoiceNumberSnapshot = invoice.invoiceNumber,
                    noteType = type.name,
                    noteNumber = noteNum,
                    noteDate = System.currentTimeMillis(),
                    taxableAmount = taxableAmount,
                    taxAmount = tax,
                    totalAmount = total,
                    reason = reason
                )
            )
            if (type == AdjustmentType.CREDIT_NOTE) {
                recalculateInvoiceSettlement(invoice.id)
            }
            dao.insertAuditLog(
                AuditLogEntity(
                    companyId = company.id,
                    action = if (type == AdjustmentType.CREDIT_NOTE) "CREDIT_NOTE_ISSUED" else "DEBIT_NOTE_ISSUED",
                    entityType = type.name,
                    entityRef = noteNum,
                    summary = "Issued ${type.label} $noteNum (${IndianFormatting.formatCurrency(total, company.currencySymbol)}) against ${invoice.invoiceNumber}"
                )
            )
            noteId
        }
    }

    // Recurring Invoices
    suspend fun saveRecurringSchedule(schedule: RecurringInvoiceEntity): Long {
        return if (schedule.id == 0L) dao.insertRecurringInvoice(schedule) else {
            dao.updateRecurringInvoice(schedule)
            schedule.id
        }
    }

    suspend fun deleteRecurringSchedule(id: Long) = dao.deleteRecurringInvoice(id)

    suspend fun runRecurringScheduleNow(schedule: RecurringInvoiceEntity): Long? {
        return db.withTransaction {
            val company = dao.getCompanyById(schedule.companyId) ?: return@withTransaction null
            val customer = dao.getCustomerById(schedule.customerId) ?: return@withTransaction null
            val banks = dao.getBankAccountsSync(company.id)
            val now = System.currentTimeMillis()
            val invId = saveInvoice(
                company = company,
                customer = customer,
                existingInvoiceId = null,
                invoiceType = InvoiceType.GST_TAX_INVOICE,
                lifecycleStatus = if (schedule.autoIssue) InvoiceLifecycleStatus.ISSUED else InvoiceLifecycleStatus.DRAFT,
                customInvoiceNumber = null,
                invoiceDate = now,
                dueDate = now + company.defaultPaymentTermsDays * 86_400_000L,
                poNumber = "",
                referenceNumber = "RECUR-${schedule.id}",
                projectName = schedule.title,
                placeOfSupplyState = customer.state,
                placeOfSupplyStateCode = customer.stateCode,
                reverseCharge = false,
                items = listOf(
                    LineItemInput(
                        name = schedule.title,
                        description = schedule.itemSummary,
                        hsnSac = "998314",
                        quantity = BigDecimal.ONE,
                        unit = "Month",
                        unitPrice = BigDecimal.valueOf(schedule.baseAmount),
                        gstRatePercent = BigDecimal.valueOf(schedule.gstRatePercent)
                    )
                ),
                charges = emptyList(),
                invoiceDiscountValue = BigDecimal.ZERO,
                invoiceDiscountType = DiscountType.FIXED,
                autoRoundOff = company.autoRoundOff,
                manualRoundOff = BigDecimal.ZERO,
                templateId = company.defaultTemplateId,
                accentColorHex = company.primaryBrandColorHex,
                bankAccountId = banks.firstOrNull()?.id,
                paymentTerms = "Net ${company.defaultPaymentTermsDays} Days",
                notes = company.defaultNotes,
                termsAndConditions = company.defaultTerms
            )
            val freq = RecurringFrequency.entries.firstOrNull { it.name == schedule.frequency } ?: RecurringFrequency.MONTHLY
            dao.updateRecurringInvoice(
                schedule.copy(
                    lastRunDate = now,
                    nextRunDate = now + freq.intervalDays * 86_400_000L
                )
            )
            invId
        }
    }
}
