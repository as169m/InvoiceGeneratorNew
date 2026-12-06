package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductEntity
import com.example.domain.engine.*
import com.example.domain.model.*
import com.example.ui.components.FintechCard
import com.example.ui.components.MoneyText
import com.example.ui.theme.FinanceSuccess
import com.example.ui.theme.JetBrainsMono
import com.example.ui.viewmodel.InvoiceStudioUiState
import com.example.ui.viewmodel.InvoiceStudioViewModel
import java.math.BigDecimal
import java.util.UUID

private val BUILDER_STEPS = listOf("1. Details", "2. Items", "3. Tax & Charges", "4. Terms", "5. Template")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceBuilderScreen(
    state: InvoiceStudioUiState,
    viewModel: InvoiceStudioViewModel,
    editInvoiceId: Long?,
    onBack: () -> Unit,
    onSavedAndPreview: (Long) -> Unit
) {
    val company = state.activeCompany ?: return
    val sym = company.currencySymbol

    var currentStep by remember { mutableIntStateOf(0) }
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(state.customers.firstOrNull()) }
    var invoiceType by remember { mutableStateOf(InvoiceType.GST_TAX_INVOICE) }
    var customInvoiceNumber by remember {
        mutableStateOf(
            IndianFormatting.formatInvoiceNumber(
                prefix = company.invoicePrefix,
                financialYear = company.financialYear,
                sequence = company.nextInvoiceSeq,
                includeFy = company.includeFyInNumber
            )
        )
    }
    var invoiceDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var paymentTermDays by remember { mutableIntStateOf(company.defaultPaymentTermsDays) }
    var poNumber by remember { mutableStateOf("") }
    var referenceNumber by remember { mutableStateOf("") }
    var projectName by remember { mutableStateOf("") }
    var posStateCode by remember { mutableStateOf(selectedCustomer?.stateCode ?: company.stateCode) }
    var posStateName by remember { mutableStateOf(selectedCustomer?.state ?: company.state) }
    var reverseCharge by remember { mutableStateOf(false) }

    val lineItems = remember { mutableStateListOf<LineItemInput>() }
    val additionalCharges = remember { mutableStateListOf<AdditionalChargeInput>() }

    var invoiceDiscountText by remember { mutableStateOf("") }
    var invoiceDiscountType by remember { mutableStateOf(DiscountType.FIXED) }
    var autoRoundOff by remember { mutableStateOf(company.autoRoundOff) }
    var selectedBankId by remember { mutableStateOf(state.bankAccounts.firstOrNull()?.id) }
    var notes by remember { mutableStateOf(company.defaultNotes) }
    var terms by remember { mutableStateOf(company.defaultTerms) }
    var selectedTemplate by remember { mutableStateOf(DocumentTemplate.fromId(company.defaultTemplateId)) }
    var selectedAccentHex by remember { mutableLongStateOf(company.primaryBrandColorHex) }

    var showCustomerPicker by remember { mutableStateOf(false) }
    var showQuickAddCustomer by remember { mutableStateOf(false) }
    var showProductPicker by remember { mutableStateOf(false) }
    var showCustomItemDialog by remember { mutableStateOf(false) }
    var showAddChargeDialog by remember { mutableStateOf(false) }
    var showPosPicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Load existing invoice if editing
    LaunchedEffect(editInvoiceId) {
        if (editInvoiceId != null && editInvoiceId > 0L) {
            val bundle = viewModel.loadInvoiceBundle(editInvoiceId)
            if (bundle != null) {
                val inv = bundle.invoice
                selectedCustomer = state.customers.firstOrNull { it.id == inv.customerId }
                invoiceType = InvoiceType.entries.firstOrNull { it.name == inv.invoiceType } ?: InvoiceType.GST_TAX_INVOICE
                customInvoiceNumber = inv.invoiceNumber
                invoiceDate = inv.invoiceDate
                paymentTermDays = ((inv.dueDate - inv.invoiceDate) / 86_400_000L).toInt().coerceAtLeast(0)
                poNumber = inv.poNumber
                referenceNumber = inv.referenceNumber
                projectName = inv.projectName
                posStateCode = inv.placeOfSupplyStateCode
                posStateName = inv.placeOfSupplyState
                reverseCharge = inv.reverseCharge
                invoiceDiscountText = if (inv.invoiceDiscountValue > 0) inv.invoiceDiscountValue.toString() else ""
                invoiceDiscountType = DiscountType.entries.firstOrNull { it.name == inv.invoiceDiscountType } ?: DiscountType.FIXED
                autoRoundOff = inv.autoRoundOff
                selectedBankId = inv.bankAccountId
                notes = inv.notes
                terms = inv.termsAndConditions
                selectedTemplate = DocumentTemplate.fromId(inv.templateId)
                selectedAccentHex = inv.accentColorHex
                lineItems.clear()
                lineItems.addAll(
                    bundle.items.map {
                        LineItemInput(
                            id = UUID.randomUUID().toString(),
                            name = it.name,
                            description = it.description,
                            hsnSac = it.hsnSac,
                            quantity = BigDecimal.valueOf(it.quantity),
                            unit = it.unit,
                            unitPrice = BigDecimal.valueOf(it.unitPrice),
                            discountValue = BigDecimal.valueOf(it.discountValue),
                            discountType = DiscountType.entries.firstOrNull { d -> d.name == it.discountType } ?: DiscountType.PERCENTAGE,
                            gstRatePercent = BigDecimal.valueOf(it.gstRatePercent),
                            cessRatePercent = BigDecimal.valueOf(it.cessRatePercent),
                            taxInclusive = it.taxInclusive
                        )
                    }
                )
                additionalCharges.clear()
                additionalCharges.addAll(
                    bundle.charges.map {
                        AdditionalChargeInput(
                            id = UUID.randomUUID().toString(),
                            label = it.label,
                            amount = BigDecimal.valueOf(it.amount),
                            gstRatePercent = BigDecimal.valueOf(it.gstRatePercent)
                        )
                    }
                )
            }
        }
    }

    val calculation by remember(
        invoiceType,
        company.stateCode,
        posStateCode,
        lineItems.toList(),
        additionalCharges.toList(),
        invoiceDiscountText,
        invoiceDiscountType,
        autoRoundOff
    ) {
        derivedStateOf {
            InvoiceCalculationEngine.calculate(
                InvoiceCalculationRequest(
                    invoiceType = invoiceType,
                    supplierStateCode = company.stateCode,
                    placeOfSupplyStateCode = posStateCode,
                    items = lineItems.toList(),
                    additionalCharges = additionalCharges.toList(),
                    invoiceDiscountValue = invoiceDiscountText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    invoiceDiscountType = invoiceDiscountType,
                    autoRoundOff = autoRoundOff
                )
            )
        }
    }

    fun submitInvoice(lifecycle: InvoiceLifecycleStatus) {
        val cust = selectedCustomer
        if (cust == null) {
            validationError = "Please select or add a customer first."
            currentStep = 0
            return
        }
        if (lineItems.isEmpty()) {
            validationError = "Add at least one product or service line item."
            currentStep = 1
            return
        }
        validationError = null
        val dueMillis = invoiceDate + paymentTermDays * 86_400_000L
        viewModel.saveInvoice(
            customer = cust,
            existingInvoiceId = editInvoiceId?.takeIf { it > 0L },
            invoiceType = invoiceType,
            lifecycleStatus = lifecycle,
            customInvoiceNumber = customInvoiceNumber,
            invoiceDate = invoiceDate,
            dueDate = dueMillis,
            poNumber = poNumber,
            referenceNumber = referenceNumber,
            projectName = projectName,
            placeOfSupplyState = posStateName,
            placeOfSupplyStateCode = posStateCode,
            reverseCharge = reverseCharge,
            items = lineItems.toList(),
            charges = additionalCharges.toList(),
            invoiceDiscountValue = invoiceDiscountText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
            invoiceDiscountType = invoiceDiscountType,
            autoRoundOff = autoRoundOff,
            manualRoundOff = BigDecimal.ZERO,
            templateId = selectedTemplate.id,
            accentColorHex = selectedAccentHex,
            bankAccountId = selectedBankId,
            paymentTerms = if (paymentTermDays == 0) "Due on Receipt" else "Net $paymentTermDays Days",
            notes = notes,
            termsAndConditions = terms,
            onSaved = onSavedAndPreview
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (editInvoiceId != null && editInvoiceId > 0L) "Edit Invoice" else "Create Invoice",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$customInvoiceNumber • ${company.name}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { submitInvoice(InvoiceLifecycleStatus.DRAFT) },
                        modifier = Modifier.testTag("save_draft_button")
                    ) {
                        Text("Save Draft")
                    }
                }
            )
        },
        bottomBar = {
            // Sticky Live Financial Total Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "GRAND TOTAL (${lineItems.size} items)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MoneyText(amount = calculation.grandTotal.toDouble(), symbol = sym, fontSize = 19.sp)
                        if (calculation.totalTax > BigDecimal.ZERO) {
                            Text(
                                text = "Incl. Tax ${IndianFormatting.formatCurrency(calculation.totalTax, sym)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FinanceSuccess
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (currentStep > 0) {
                            OutlinedButton(
                                onClick = { currentStep-- },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Back") }
                        }
                        if (currentStep < BUILDER_STEPS.lastIndex) {
                            Button(
                                onClick = { currentStep++ },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("builder_next_step_button")
                            ) {
                                Text("Next")
                            }
                        } else {
                            Button(
                                onClick = { submitInvoice(InvoiceLifecycleStatus.ISSUED) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("issue_invoice_button")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Issue & PDF")
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Step Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BUILDER_STEPS.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = currentStep == idx,
                        onClick = { currentStep = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            validationError?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = err,
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (currentStep) {
                    0 -> {
                        // Step 1: Customer & Invoice Metadata
                        item {
                            FintechCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Customer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    TextButton(onClick = { showQuickAddCustomer = true }) {
                                        Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Quick Add")
                                    }
                                }
                                Surface(
                                    onClick = { showCustomerPicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth().testTag("select_customer_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = selectedCustomer?.name ?: "Select a customer…",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (selectedCustomer != null) {
                                                Text(
                                                    text = "${selectedCustomer!!.city}, ${selectedCustomer!!.state} (${selectedCustomer!!.stateCode}) • ${selectedCustomer!!.gstin.ifBlank { "Unregistered" }}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Pick customer")
                                    }
                                }
                            }
                        }

                        item {
                            FintechCard {
                                Text("Document Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                Text("Invoice Type", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    InvoiceType.entries.forEach { t ->
                                        FilterChip(
                                            selected = invoiceType == t,
                                            onClick = { invoiceType = t },
                                            label = { Text(t.label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = customInvoiceNumber,
                                    onValueChange = { customInvoiceNumber = it },
                                    label = { Text("Invoice Number") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Text("Payment Due Terms", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(0 to "Immediate", 7 to "Net 7", 15 to "Net 15", 30 to "Net 30", 45 to "Net 45").forEach { (days, lbl) ->
                                        FilterChip(
                                            selected = paymentTermDays == days,
                                            onClick = { paymentTermDays = days },
                                            label = { Text(lbl) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    onClick = { showPosPicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Place of Supply (GST Rule)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("$posStateName ($posStateCode) — ${if (posStateCode == company.stateCode) "Intra-State (CGST+SGST)" else "Inter-State (IGST)"}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                        Icon(Icons.Default.EditLocationAlt, null)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = poNumber,
                                        onValueChange = { poNumber = it },
                                        label = { Text("PO Number") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = projectName,
                                        onValueChange = { projectName = it },
                                        label = { Text("Project / Ref") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Reverse Charge Mechanism (RCM)", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = reverseCharge, onCheckedChange = { reverseCharge = it })
                                }
                            }
                        }
                    }

                    1 -> {
                        // Step 2: Line Items
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { showProductPicker = true },
                                    modifier = Modifier.weight(1f).testTag("pick_catalog_item_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Inventory2, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("From Catalog")
                                }
                                OutlinedButton(
                                    onClick = { showCustomItemDialog = true },
                                    modifier = Modifier.weight(1f).testTag("add_custom_item_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Custom Item")
                                }
                            }
                        }

                        if (lineItems.isEmpty()) {
                            item {
                                FintechCard {
                                    Text("No line items added", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Pick saved products/services from your catalog or add a custom billable item.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(calculation.lines) { index, calcLine ->
                                val item = calcLine.input
                                FintechCard(contentPadding = PaddingValues(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            if (item.description.isNotBlank()) {
                                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Text(
                                                "HSN/SAC: ${item.hsnSac.ifBlank { "—" }} • GST ${item.gstRatePercent.stripTrailingZeros().toPlainString()}%${if (item.taxInclusive) " (Incl.)" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMono,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { lineItems.add(item.copy(id = UUID.randomUUID().toString())) }) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate item", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { lineItems.removeAt(index) }) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove item", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Quick Qty stepper
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            FilledTonalIconButton(
                                                onClick = {
                                                    val next = (item.quantity - BigDecimal.ONE).max(BigDecimal.ONE)
                                                    lineItems[index] = item.copy(quantity = next)
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) { Icon(Icons.Default.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(16.dp)) }
                                            Text(
                                                text = "${item.quantity.stripTrailingZeros().toPlainString()} ${item.unit}",
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                fontFamily = JetBrainsMono,
                                                fontWeight = FontWeight.Bold
                                            )
                                            FilledTonalIconButton(
                                                onClick = {
                                                    lineItems[index] = item.copy(quantity = item.quantity + BigDecimal.ONE)
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) { Icon(Icons.Default.Add, contentDescription = "Increase quantity", modifier = Modifier.size(16.dp)) }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                "@ ${IndianFormatting.formatCurrency(item.unitPrice, sym)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMono,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            MoneyText(amount = calcLine.lineTotal.toDouble(), symbol = sym, fontSize = 15.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Step 3: Discounts, Additional Charges & Live Tax Summary
                        item {
                            FintechCard {
                                Text("Invoice-Level Discount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = invoiceDiscountText,
                                        onValueChange = { invoiceDiscountText = it },
                                        label = { Text("Discount Value") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    DiscountType.entries.forEach { dt ->
                                        FilterChip(
                                            selected = invoiceDiscountType == dt,
                                            onClick = { invoiceDiscountType = dt },
                                            label = { Text(dt.symbol) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Automatic Round-Off", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("Rounds final invoice total to nearest rupee", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = autoRoundOff, onCheckedChange = { autoRoundOff = it })
                                }
                            }
                        }

                        item {
                            FintechCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Additional Charges", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    TextButton(onClick = { showAddChargeDialog = true }) {
                                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Charge")
                                    }
                                }
                                if (additionalCharges.isEmpty()) {
                                    Text(
                                        "Add shipping, packaging, installation, or labour charges with independent GST rates.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    additionalCharges.forEachIndexed { idx, ch ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(ch.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                Text("GST ${ch.gstRatePercent.stripTrailingZeros().toPlainString()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                MoneyText(amount = ch.amount.toDouble(), symbol = sym, fontSize = 14.sp)
                                                IconButton(onClick = { additionalCharges.removeAt(idx) }) {
                                                    Icon(Icons.Default.Close, contentDescription = "Remove charge", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            FintechCard {
                                Text("Live Financial Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                SummaryRow("Gross Subtotal", calculation.grossSubtotal.toDouble(), sym)
                                if (calculation.totalItemDiscount + calculation.totalInvoiceDiscount > BigDecimal.ZERO) {
                                    SummaryRow("Total Discount", -(calculation.totalItemDiscount + calculation.totalInvoiceDiscount).toDouble(), sym)
                                }
                                SummaryRow("Taxable Value", calculation.totalTaxableValue.toDouble(), sym)
                                if (calculation.isInterState) {
                                    SummaryRow("IGST", calculation.totalIgst.toDouble(), sym)
                                } else {
                                    SummaryRow("CGST", calculation.totalCgst.toDouble(), sym)
                                    SummaryRow(if (calculation.isUnionTerritoryIntra) "UTGST" else "SGST", calculation.totalSgst.toDouble(), sym)
                                }
                                if (calculation.roundOffAdjustment.compareTo(BigDecimal.ZERO) != 0) {
                                    SummaryRow("Round Off", calculation.roundOffAdjustment.toDouble(), sym)
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Grand Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    MoneyText(amount = calculation.grandTotal.toDouble(), symbol = sym, fontSize = 17.sp)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    IndianFormatting.amountToWords(calculation.grandTotal),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    3 -> {
                        // Step 4: Bank, Notes & Terms
                        item {
                            FintechCard {
                                Text("Bank Account for Payment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                state.bankAccounts.forEach { bank ->
                                    val selected = selectedBankId == bank.id
                                    Surface(
                                        onClick = { selectedBankId = bank.id },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    ) {
                                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${bank.bankName} — ${bank.accountNumber}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text("IFSC: ${bank.ifscCode} • UPI: ${bank.upiId.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (selected) Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            FintechCard {
                                Text("Notes & Terms", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    label = { Text("Customer Notes") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = terms,
                                    onValueChange = { terms = it },
                                    label = { Text("Terms & Conditions") },
                                    minLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    4 -> {
                        // Step 5: Template & Accent Picker
                        item {
                            FintechCard {
                                Text("Select PDF Invoice Template", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Choose from 10 distinct print-ready A4 layouts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(10.dp))
                                DocumentTemplate.entries.forEach { tpl ->
                                    val isSelected = selectedTemplate == tpl
                                    Surface(
                                        onClick = { selectedTemplate = tpl },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            if (isSelected) 1.5.dp else 1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    ) {
                                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(tpl.defaultAccentHex)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(tpl.displayName.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tpl.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(tpl.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (isSelected) Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            FintechCard {
                                Text("Accent Color Override", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    AccentPreset.entries.forEach { preset ->
                                        val isPicked = selectedAccentHex == preset.primaryHex
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Color(preset.primaryHex))
                                                .clickable { selectedAccentHex = preset.primaryHex },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isPicked) Icon(Icons.Default.Check, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Customer Picker Sheet
    if (showCustomerPicker) {
        ModalBottomSheet(onDismissRequest = { showCustomerPicker = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
                Text("Select Customer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                state.customers.forEach { c ->
                    ListItem(
                        headlineContent = { Text(c.name, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text("${c.city}, ${c.state} (${c.stateCode}) • ${c.gstin.ifBlank { "No GSTIN" }}") },
                        modifier = Modifier.clickable {
                            selectedCustomer = c
                            posStateCode = c.stateCode
                            posStateName = c.state
                            paymentTermDays = c.defaultPaymentTermsDays
                            showCustomerPicker = false
                        }
                    )
                }
            }
        }
    }

    // Quick Add Customer Dialog (preserves invoice builder progress!)
    if (showQuickAddCustomer) {
        QuickCustomerDialog(
            companyId = company.id,
            defaultStateCode = company.stateCode,
            defaultStateName = company.state,
            onDismiss = { showQuickAddCustomer = false },
            onSave = { newCust ->
                viewModel.saveCustomer(newCust) { newId ->
                    val saved = newCust.copy(id = newId)
                    selectedCustomer = saved
                    posStateCode = saved.stateCode
                    posStateName = saved.state
                }
                showQuickAddCustomer = false
            }
        )
    }

    // Product Catalog Picker Sheet
    if (showProductPicker) {
        ModalBottomSheet(onDismissRequest = { showProductPicker = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
                Text("Add from Product & Service Catalog", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                state.products.forEach { prod ->
                    ListItem(
                        headlineContent = { Text(prod.name, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text("HSN/SAC ${prod.hsnSac.ifBlank { "—" }} • ${IndianFormatting.formatCurrency(prod.sellingPrice, sym)} / ${prod.unit} • GST ${prod.gstRatePercent.toInt()}%") },
                        trailingContent = { Icon(Icons.Default.AddCircleOutline, contentDescription = "Add") },
                        modifier = Modifier.clickable {
                            lineItems.add(
                                LineItemInput(
                                    id = UUID.randomUUID().toString(),
                                    name = prod.name,
                                    description = prod.description,
                                    hsnSac = prod.hsnSac,
                                    quantity = BigDecimal.ONE,
                                    unit = prod.unit,
                                    unitPrice = BigDecimal.valueOf(prod.sellingPrice),
                                    gstRatePercent = BigDecimal.valueOf(prod.gstRatePercent),
                                    taxInclusive = prod.taxInclusive
                                )
                            )
                            showProductPicker = false
                        }
                    )
                }
            }
        }
    }

    // Custom Line Item Dialog
    if (showCustomItemDialog) {
        CustomLineItemDialog(
            onDismiss = { showCustomItemDialog = false },
            onAdd = { item ->
                lineItems.add(item)
                showCustomItemDialog = false
            }
        )
    }

    // Add Additional Charge Dialog
    if (showAddChargeDialog) {
        AddChargeDialog(
            onDismiss = { showAddChargeDialog = false },
            onAdd = { ch ->
                additionalCharges.add(ch)
                showAddChargeDialog = false
            }
        )
    }

    // Place of Supply State Picker
    if (showPosPicker) {
        ModalBottomSheet(onDismissRequest = { showPosPicker = false }) {
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                item {
                    Text("Place of Supply (Indian States & UTs)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                }
                items(IndianStates.all.size) { i ->
                    val st = IndianStates.all[i]
                    ListItem(
                        headlineContent = { Text("${st.code} — ${st.name}") },
                        trailingContent = { if (st.code == posStateCode) Icon(Icons.Default.Check, null) },
                        modifier = Modifier.clickable {
                            posStateCode = st.code
                            posStateName = st.name
                            showPosPicker = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, amount: Double, symbol: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MoneyText(amount = amount, symbol = symbol, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun QuickCustomerDialog(
    companyId: Long,
    defaultStateCode: String,
    defaultStateName: String,
    onDismiss: () -> Unit,
    onSave: (CustomerEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var gstin by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Add Customer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Customer / Business Name*") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number") }, singleLine = true)
                OutlinedTextField(value = gstin, onValueChange = { gstin = it.uppercase() }, label = { Text("GSTIN (Optional)") }, singleLine = true)
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Billing Address") }, singleLine = true)
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val code = IndianFormatting.extractStateCodeFromGstin(gstin) ?: defaultStateCode
                    val stName = IndianStates.byCode(code)?.name ?: defaultStateName
                    onSave(
                        CustomerEntity(
                            companyId = companyId,
                            name = name.trim(),
                            phone = phone.trim(),
                            gstin = gstin.trim(),
                            billingAddress = address.trim(),
                            city = city.trim(),
                            state = stName,
                            stateCode = code
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CustomLineItemDialog(
    onDismiss: () -> Unit,
    onAdd: (LineItemInput) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var hsn by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("Nos") }
    var rate by remember { mutableStateOf("") }
    var discountPct by remember { mutableStateOf("") }
    var gstRate by remember { mutableDoubleStateOf(18.0) }
    var taxInclusive by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Line Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item / Service Name*") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("Unit Price*") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = hsn, onValueChange = { hsn = it }, label = { Text("HSN/SAC") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = discountPct, onValueChange = { discountPct = it }, label = { Text("Item Discount %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IndianStates.standardGstRates.forEach { r ->
                        FilterChip(selected = gstRate == r, onClick = { gstRate = r }, label = { Text("${r.toInt()}%") })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Price is Tax-Inclusive", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = taxInclusive, onCheckedChange = { taxInclusive = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && (rate.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = {
                    onAdd(
                        LineItemInput(
                            id = UUID.randomUUID().toString(),
                            name = name.trim(),
                            description = description.trim(),
                            hsnSac = hsn.trim(),
                            quantity = qty.toBigDecimalOrNull() ?: BigDecimal.ONE,
                            unit = unit.trim().ifBlank { "Nos" },
                            unitPrice = rate.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                            discountValue = discountPct.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                            discountType = DiscountType.PERCENTAGE,
                            gstRatePercent = BigDecimal.valueOf(gstRate),
                            taxInclusive = taxInclusive
                        )
                    )
                }
            ) { Text("Add Item") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddChargeDialog(
    onDismiss: () -> Unit,
    onAdd: (AdditionalChargeInput) -> Unit
) {
    var label by remember { mutableStateOf("Shipping & Handling") }
    var amount by remember { mutableStateOf("") }
    var gst by remember { mutableDoubleStateOf(18.0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Additional Charge") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Shipping", "Packaging", "Installation", "Labour", "Handling").forEach { preset ->
                        AssistChip(onClick = { label = preset }, label = { Text(preset) })
                    }
                }
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Charge Label") }, singleLine = true)
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IndianStates.standardGstRates.forEach { r ->
                        FilterChip(selected = gst == r, onClick = { gst = r }, label = { Text("GST ${r.toInt()}%") })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = label.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = {
                    onAdd(
                        AdditionalChargeInput(
                            id = UUID.randomUUID().toString(),
                            label = label.trim(),
                            amount = amount.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                            gstRatePercent = BigDecimal.valueOf(gst)
                        )
                    )
                }
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
