package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.BillingRepository
import com.example.data.repository.FullInvoiceBundle
import com.example.domain.engine.AdditionalChargeInput
import com.example.domain.engine.LineItemInput
import com.example.domain.model.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class MonthlyChartPoint(
    val monthLabel: String,
    val invoiced: Double,
    val collected: Double
)

data class AgingBucket(
    val label: String,
    val amount: Double,
    val count: Int
)

data class CustomerRevenuePoint(
    val customerId: Long,
    val customerName: String,
    val totalBilled: Double,
    val outstanding: Double
)

data class DashboardMetrics(
    val totalInvoiced: Double = 0.0,
    val totalCollected: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val overdueAmount: Double = 0.0,
    val totalInvoices: Int = 0,
    val paidCount: Int = 0,
    val partialCount: Int = 0,
    val unpaidCount: Int = 0,
    val overdueCount: Int = 0,
    val draftCount: Int = 0,
    val totalCustomers: Int = 0,
    val currentMonthRevenue: Double = 0.0,
    val previousMonthRevenue: Double = 0.0,
    val revenueGrowthPercent: Double = 0.0,
    val monthlySeries: List<MonthlyChartPoint> = emptyList(),
    val agingBuckets: List<AgingBucket> = emptyList(),
    val topCustomers: List<CustomerRevenuePoint> = emptyList()
)

data class InvoiceStudioUiState(
    val isLoading: Boolean = true,
    val preferences: UserAppPreferences = UserAppPreferences(),
    val companies: List<CompanyEntity> = emptyList(),
    val activeCompany: CompanyEntity? = null,
    val bankAccounts: List<BankAccountEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val invoices: List<InvoiceEntity> = emptyList(),
    val allInvoiceItems: List<InvoiceItemEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val quotations: List<QuotationEntity> = emptyList(),
    val adjustmentNotes: List<AdjustmentNoteEntity> = emptyList(),
    val recurringSchedules: List<RecurringInvoiceEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val dateFilter: DateFilterPreset = DateFilterPreset.ALL_TIME,
    val metrics: DashboardMetrics = DashboardMetrics(),
    val snackbarMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class InvoiceStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val db = InvoiceStudioDatabase.getInstance(application)
    val repository = BillingRepository(db)
    private val prefs = PreferencesManager(application)

    private val _dateFilter = MutableStateFlow(DateFilterPreset.ALL_TIME)
    private val _snackbar = MutableStateFlow<String?>(null)
    private val _seeded = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _seeded.value = true
        }
    }

    private val companiesAndPrefs = combine(
        repository.observeAllCompanies(),
        prefs.preferencesFlow,
        _seeded
    ) { companies, userPrefs, seeded ->
        val nonArchived = companies.filter { !it.isArchived }
        val active = nonArchived.firstOrNull { it.id == userPrefs.activeCompanyId }
            ?: nonArchived.firstOrNull()
            ?: companies.firstOrNull()
        Triple(companies, userPrefs, active) to seeded
    }

    val uiState: StateFlow<InvoiceStudioUiState> = companiesAndPrefs
        .flatMapLatest { (triple, seeded) ->
            val (companies, userPrefs, active) = triple
            if (active == null) {
                flowOf(
                    InvoiceStudioUiState(
                        isLoading = !seeded,
                        preferences = userPrefs,
                        companies = companies
                    )
                )
            } else {
                val cid = active.id
                val coreFlow = combine(
                    repository.observeBankAccounts(cid),
                    repository.observeCustomers(cid),
                    repository.observeProducts(cid),
                    repository.observeInvoices(cid),
                    repository.observePayments(cid)
                ) { banks, customers, products, invoices, payments ->
                    CoreData(banks, customers, products, invoices, payments)
                }
                val extFlow = combine(
                    repository.observeQuotations(cid),
                    repository.observeAdjustmentNotes(cid),
                    repository.observeRecurringInvoices(cid),
                    repository.observeAuditLogs(cid),
                    repository.observeAllInvoiceItems(cid)
                ) { quotes, notes, recurring, logs, items ->
                    ExtendedData(quotes, notes, recurring, logs, items)
                }

                combine(coreFlow, extFlow, _dateFilter, _snackbar) { core, ext, filter, snack ->
                    val metrics = computeDashboardMetrics(
                        invoices = core.invoices,
                        payments = core.payments,
                        customers = core.customers,
                        filter = filter
                    )
                    InvoiceStudioUiState(
                        isLoading = false,
                        preferences = userPrefs,
                        companies = companies,
                        activeCompany = active,
                        bankAccounts = core.banks,
                        customers = core.customers,
                        products = core.products,
                        invoices = core.invoices,
                        allInvoiceItems = ext.items,
                        payments = core.payments,
                        quotations = ext.quotes,
                        adjustmentNotes = ext.notes,
                        recurringSchedules = ext.recurring,
                        auditLogs = ext.logs,
                        dateFilter = filter,
                        metrics = metrics,
                        snackbarMessage = snack
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = InvoiceStudioUiState(isLoading = true)
        )

    private data class CoreData(
        val banks: List<BankAccountEntity>,
        val customers: List<CustomerEntity>,
        val products: List<ProductEntity>,
        val invoices: List<InvoiceEntity>,
        val payments: List<PaymentEntity>
    )

    private data class ExtendedData(
        val quotes: List<QuotationEntity>,
        val notes: List<AdjustmentNoteEntity>,
        val recurring: List<RecurringInvoiceEntity>,
        val logs: List<AuditLogEntity>,
        val items: List<InvoiceItemEntity>
    )

    fun showMessage(msg: String) {
        _snackbar.value = msg
    }

    fun clearMessage() {
        _snackbar.value = null
    }

    fun setDateFilter(preset: DateFilterPreset) {
        _dateFilter.value = preset
    }

    fun switchCompany(companyId: Long) {
        viewModelScope.launch {
            prefs.setActiveCompanyId(companyId)
            val name = uiState.value.companies.firstOrNull { it.id == companyId }?.name
            if (name != null) showMessage("Switched workspace to $name")
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { prefs.setThemePreference(theme) }
    }

    fun setAccentPreset(accent: AccentPreset) {
        viewModelScope.launch { prefs.setAccentPreset(accent) }
    }

    fun setReminderTemplate(template: String) {
        viewModelScope.launch {
            prefs.setReminderTemplate(template)
            showMessage("Reminder template saved")
        }
    }

    fun saveCompany(company: CompanyEntity, initialBank: BankAccountEntity? = null, switchToIt: Boolean = true) {
        viewModelScope.launch {
            val id = repository.saveCompany(company, initialBank)
            if (switchToIt) prefs.setActiveCompanyId(id)
            showMessage("${company.name} saved")
        }
    }

    fun setDefaultCompanyTemplate(template: DocumentTemplate) {
        val company = uiState.value.activeCompany ?: return
        viewModelScope.launch {
            repository.saveCompany(company.copy(defaultTemplateId = template.id))
            showMessage("Default template set to ${template.displayName}")
        }
    }

    fun toggleArchiveCompany(company: CompanyEntity) {
        viewModelScope.launch {
            repository.toggleArchiveCompany(company)
            showMessage(if (company.isArchived) "${company.name} restored" else "${company.name} archived")
        }
    }

    fun saveBankAccount(account: BankAccountEntity) {
        viewModelScope.launch {
            repository.saveBankAccount(account)
            showMessage("Bank account saved")
        }
    }

    fun deleteBankAccount(id: Long) {
        viewModelScope.launch {
            repository.deleteBankAccount(id)
            showMessage("Bank account removed")
        }
    }

    fun saveCustomer(customer: CustomerEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveCustomer(customer)
            showMessage("Customer ${customer.name} saved")
            onSaved(id)
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            showMessage("Deleted customer ${customer.name}")
        }
    }

    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.saveProduct(product)
            showMessage("${product.name} saved to catalog")
        }
    }

    fun deleteProduct(id: Long) {
        viewModelScope.launch {
            repository.deleteProduct(id)
            showMessage("Item removed from catalog")
        }
    }

    fun saveInvoice(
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
        onSaved: (Long) -> Unit
    ) {
        val company = uiState.value.activeCompany ?: return
        viewModelScope.launch {
            val id = repository.saveInvoice(
                company = company,
                customer = customer,
                existingInvoiceId = existingInvoiceId,
                invoiceType = invoiceType,
                lifecycleStatus = lifecycleStatus,
                customInvoiceNumber = customInvoiceNumber,
                invoiceDate = invoiceDate,
                dueDate = dueDate,
                poNumber = poNumber,
                referenceNumber = referenceNumber,
                projectName = projectName,
                placeOfSupplyState = placeOfSupplyState,
                placeOfSupplyStateCode = placeOfSupplyStateCode,
                reverseCharge = reverseCharge,
                items = items,
                charges = charges,
                invoiceDiscountValue = invoiceDiscountValue,
                invoiceDiscountType = invoiceDiscountType,
                autoRoundOff = autoRoundOff,
                manualRoundOff = manualRoundOff,
                templateId = templateId,
                accentColorHex = accentColorHex,
                bankAccountId = bankAccountId,
                paymentTerms = paymentTerms,
                notes = notes,
                termsAndConditions = termsAndConditions
            )
            showMessage(if (lifecycleStatus == InvoiceLifecycleStatus.DRAFT) "Draft invoice saved" else "Invoice finalized & issued")
            onSaved(id)
        }
    }

    suspend fun loadInvoiceBundle(invoiceId: Long): FullInvoiceBundle? =
        repository.getFullInvoiceBundle(invoiceId)

    fun updateInvoiceTemplate(invoiceId: Long, template: DocumentTemplate, accentHex: Long) {
        viewModelScope.launch {
            repository.updateInvoiceTemplate(invoiceId, template.id, accentHex)
        }
    }

    fun issueDraft(invoiceId: Long) {
        viewModelScope.launch {
            repository.issueDraftInvoice(invoiceId)
            showMessage("Invoice issued")
        }
    }

    fun cancelInvoice(invoiceId: Long) {
        viewModelScope.launch {
            repository.cancelInvoice(invoiceId)
            showMessage("Invoice cancelled")
        }
    }

    fun deleteDraft(invoiceId: Long) {
        viewModelScope.launch {
            repository.deleteDraftInvoice(invoiceId)
            showMessage("Draft deleted")
        }
    }

    fun duplicateInvoice(invoiceId: Long, onDuplicated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val newId = repository.duplicateInvoice(invoiceId)
            if (newId != null) {
                showMessage("Invoice duplicated as draft")
                onDuplicated(newId)
            }
        }
    }

    fun recordPayment(
        customer: CustomerEntity,
        invoice: InvoiceEntity?,
        amount: Double,
        paymentMethod: PaymentMethod,
        transactionReference: String,
        paymentDate: Long,
        notes: String
    ) {
        val company = uiState.value.activeCompany ?: return
        viewModelScope.launch {
            repository.recordPayment(
                company = company,
                customer = customer,
                invoice = invoice,
                amount = amount,
                paymentMethod = paymentMethod.label,
                transactionReference = transactionReference,
                paymentDate = paymentDate,
                notes = notes
            )
            showMessage("Payment recorded & receipt generated")
        }
    }

    fun reversePayment(paymentId: Long, reason: String) {
        viewModelScope.launch {
            repository.reversePayment(paymentId, reason)
            showMessage("Payment reversed & invoice balance recalculated")
        }
    }

    fun createQuotation(
        customer: CustomerEntity,
        items: List<LineItemInput>,
        validDays: Int,
        notes: String
    ) {
        val company = uiState.value.activeCompany ?: return
        viewModelScope.launch {
            repository.createQuotation(company, customer, items, validDays, notes)
            showMessage("Quotation created")
        }
    }

    fun updateQuotationStatus(quotationId: Long, status: QuotationStatus) {
        viewModelScope.launch {
            repository.updateQuotationStatus(quotationId, status)
            showMessage("Quotation marked as ${status.label}")
        }
    }

    fun convertQuotationToInvoice(quotationId: Long, onConverted: (Long) -> Unit) {
        viewModelScope.launch {
            val invId = repository.convertQuotationToInvoice(quotationId)
            if (invId != null) {
                showMessage("Quotation converted to issued invoice")
                onConverted(invId)
            }
        }
    }

    fun createAdjustmentNote(
        invoice: InvoiceEntity,
        type: AdjustmentType,
        taxableAmount: Double,
        gstRatePercent: Double,
        reason: String
    ) {
        val company = uiState.value.activeCompany ?: return
        viewModelScope.launch {
            repository.createAdjustmentNote(company, invoice, type, taxableAmount, gstRatePercent, reason)
            showMessage("${type.label} issued against ${invoice.invoiceNumber}")
        }
    }

    fun saveRecurringSchedule(schedule: RecurringInvoiceEntity) {
        viewModelScope.launch {
            repository.saveRecurringSchedule(schedule)
            showMessage("Recurring schedule saved")
        }
    }

    fun toggleRecurringActive(schedule: RecurringInvoiceEntity) {
        viewModelScope.launch {
            repository.saveRecurringSchedule(schedule.copy(isActive = !schedule.isActive))
        }
    }

    fun deleteRecurringSchedule(id: Long) {
        viewModelScope.launch {
            repository.deleteRecurringSchedule(id)
            showMessage("Recurring schedule removed")
        }
    }

    fun runRecurringNow(schedule: RecurringInvoiceEntity, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val invId = repository.runRecurringScheduleNow(schedule)
            if (invId != null) {
                showMessage("Generated invoice from ${schedule.title}")
                onCreated(invId)
            }
        }
    }

    private fun computeDashboardMetrics(
        invoices: List<InvoiceEntity>,
        payments: List<PaymentEntity>,
        customers: List<CustomerEntity>,
        filter: DateFilterPreset
    ): DashboardMetrics {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()

        val (startMillis, endMillis) = when (filter) {
            DateFilterPreset.ALL_TIME -> 0L to Long.MAX_VALUE
            DateFilterPreset.THIS_WEEK -> (now - 7L * 86_400_000L) to Long.MAX_VALUE
            DateFilterPreset.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
                cal.timeInMillis to Long.MAX_VALUE
            }
            DateFilterPreset.LAST_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0)
                val thisStart = cal.timeInMillis
                cal.add(Calendar.MONTH, -1)
                cal.timeInMillis to thisStart
            }
            DateFilterPreset.FINANCIAL_YEAR -> {
                val month = cal.get(Calendar.MONTH)
                val fyStartYear = if (month >= Calendar.APRIL) cal.get(Calendar.YEAR) else cal.get(Calendar.YEAR) - 1
                cal.set(fyStartYear, Calendar.APRIL, 1, 0, 0, 0)
                cal.timeInMillis to Long.MAX_VALUE
            }
        }

        val filteredInvoices = invoices.filter { it.invoiceDate in startMillis..endMillis }
        val filteredPayments = payments.filter { !it.isReversed && it.paymentDate in startMillis..endMillis }

        val nonCancelled = filteredInvoices.filter { it.lifecycleStatus != InvoiceLifecycleStatus.CANCELLED.name }
        val issuedNonDraft = nonCancelled.filter { it.lifecycleStatus == InvoiceLifecycleStatus.ISSUED.name }

        val totalInvoiced = issuedNonDraft.sumOf { it.grandTotal }
        val totalCollected = filteredPayments.sumOf { it.amount }
        val totalOutstanding = issuedNonDraft.sumOf { it.outstandingBalance }

        val overdueInvoices = issuedNonDraft.filter { it.outstandingBalance > 0.0 && it.dueDate < now }
        val overdueAmount = overdueInvoices.sumOf { it.outstandingBalance }

        val paidCount = issuedNonDraft.count { it.paymentStatus == PaymentStatus.PAID.name }
        val partialCount = issuedNonDraft.count { it.paymentStatus == PaymentStatus.PARTIALLY_PAID.name }
        val overdueCount = overdueInvoices.size
        val unpaidCount = issuedNonDraft.count { it.outstandingBalance > 0.0 && it.dueDate >= now && it.amountPaid == 0.0 }
        val draftCount = filteredInvoices.count { it.lifecycleStatus == InvoiceLifecycleStatus.DRAFT.name }

        // Current month vs Previous month (always computed on full dataset for growth %)
        val cNow = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }
        val currStart = cNow.timeInMillis
        val cPrev = (cNow.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
        val prevStart = cPrev.timeInMillis

        val allIssued = invoices.filter { it.lifecycleStatus == InvoiceLifecycleStatus.ISSUED.name }
        val currMonthRev = allIssued.filter { it.invoiceDate >= currStart }.sumOf { it.grandTotal }
        val prevMonthRev = allIssued.filter { it.invoiceDate in prevStart until currStart }.sumOf { it.grandTotal }
        val growth = if (prevMonthRev > 0) ((currMonthRev - prevMonthRev) / prevMonthRev) * 100.0 else if (currMonthRev > 0) 100.0 else 0.0

        // 4-month invoiced vs collected chart
        val monthFmt = SimpleDateFormat("MMM", Locale.US)
        val validAllPayments = payments.filter { !it.isReversed }
        val monthlySeries = (3 downTo 0).map { offset ->
            val mStart = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                add(Calendar.MONTH, -offset)
            }
            val mEnd = (mStart.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
            val s = mStart.timeInMillis
            val e = mEnd.timeInMillis
            MonthlyChartPoint(
                monthLabel = monthFmt.format(Date(s)),
                invoiced = allIssued.filter { it.invoiceDate in s until e }.sumOf { it.grandTotal },
                collected = validAllPayments.filter { it.paymentDate in s until e }.sumOf { it.amount }
            )
        }

        // Outstanding Aging Buckets
        val openInvoices = allIssued.filter { it.outstandingBalance > 0.0 }
        fun daysOverdue(inv: InvoiceEntity): Long = ((now - inv.dueDate) / 86_400_000L)
        val notDue = openInvoices.filter { daysOverdue(it) <= 0 }
        val d1to30 = openInvoices.filter { daysOverdue(it) in 1..30 }
        val d31to60 = openInvoices.filter { daysOverdue(it) in 31..60 }
        val d61to90 = openInvoices.filter { daysOverdue(it) in 61..90 }
        val d90plus = openInvoices.filter { daysOverdue(it) > 90 }

        val aging = listOf(
            AgingBucket("Not Yet Due", notDue.sumOf { it.outstandingBalance }, notDue.size),
            AgingBucket("1–30 Days", d1to30.sumOf { it.outstandingBalance }, d1to30.size),
            AgingBucket("31–60 Days", d31to60.sumOf { it.outstandingBalance }, d31to60.size),
            AgingBucket("61–90 Days", d61to90.sumOf { it.outstandingBalance }, d61to90.size),
            AgingBucket("90+ Days", d90plus.sumOf { it.outstandingBalance }, d90plus.size)
        )

        // Top customers
        val topCustomers = allIssued.groupBy { it.customerId to it.customerNameSnapshot }
            .map { (key, list) ->
                CustomerRevenuePoint(
                    customerId = key.first,
                    customerName = key.second,
                    totalBilled = list.sumOf { it.grandTotal },
                    outstanding = list.sumOf { it.outstandingBalance }
                )
            }
            .sortedByDescending { it.totalBilled }
            .take(5)

        return DashboardMetrics(
            totalInvoiced = totalInvoiced,
            totalCollected = totalCollected,
            totalOutstanding = totalOutstanding,
            overdueAmount = overdueAmount,
            totalInvoices = filteredInvoices.size,
            paidCount = paidCount,
            partialCount = partialCount,
            unpaidCount = unpaidCount,
            overdueCount = overdueCount,
            draftCount = draftCount,
            totalCustomers = customers.size,
            currentMonthRevenue = currMonthRev,
            previousMonthRevenue = prevMonthRev,
            revenueGrowthPercent = growth,
            monthlySeries = monthlySeries,
            agingBuckets = aging,
            topCustomers = topCustomers
        )
    }
}
