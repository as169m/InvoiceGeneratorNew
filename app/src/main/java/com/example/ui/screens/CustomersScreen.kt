package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CustomerEntity
import com.example.domain.engine.IndianFormatting
import com.example.domain.model.IndianStates
import com.example.domain.pdf.ExportAndShareHelper
import com.example.domain.pdf.InvoicePdfGenerator
import com.example.ui.components.*
import com.example.ui.theme.FinanceError
import com.example.ui.theme.FinanceSuccess
import com.example.ui.theme.JetBrainsMono
import com.example.ui.viewmodel.InvoiceStudioUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CustomersScreen(
    state: InvoiceStudioUiState,
    onSaveCustomer: (CustomerEntity) -> Unit,
    onOpenCustomerDetail: (Long) -> Unit
) {
    val company = state.activeCompany
    val sym = company?.currencySymbol ?: "₹"
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val customerTotals = remember(state.invoices) {
        state.invoices
            .filter { it.lifecycleStatus != "CANCELLED" }
            .groupBy { it.customerId }
            .mapValues { (_, list) ->
                list.sumOf { it.grandTotal } to list.sumOf { it.outstandingBalance }
            }
    }

    val filtered = remember(state.customers, query, filterMode, customerTotals) {
        state.customers.filter { c ->
            val matchQ = query.isBlank() ||
                c.name.contains(query, ignoreCase = true) ||
                c.gstin.contains(query, ignoreCase = true) ||
                c.city.contains(query, ignoreCase = true) ||
                c.phone.contains(query, ignoreCase = true)
            val matchF = when (filterMode) {
                "BUSINESS" -> c.customerType == "BUSINESS"
                "INDIVIDUAL" -> c.customerType == "INDIVIDUAL"
                "DUES" -> (customerTotals[c.id]?.second ?: 0.0) > 0.0
                else -> true
            }
            matchQ && matchF
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Customers", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("${state.customers.size} clients in ${company?.name ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalButton(
                onClick = { editingCustomer = null; showAddDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("add_customer_button")
            ) {
                Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add")
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search name, GSTIN, city, mobile…") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "All", "BUSINESS" to "Business", "INDIVIDUAL" to "Individual", "DUES" to "With Dues").forEach { (key, lbl) ->
                FilterChip(selected = filterMode == key, onClick = { filterMode = key }, label = { Text(lbl) })
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.PeopleOutline,
                    title = "No customers found",
                    subtitle = "Add business or individual customers with GSTIN and billing addresses.",
                    actionLabel = "Add Customer",
                    onAction = { editingCustomer = null; showAddDialog = true }
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { cust ->
                    val (billed, due) = customerTotals[cust.id] ?: (0.0 to 0.0)
                    FintechCard(
                        onClick = { onOpenCustomerDetail(cust.id) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cust.name.take(2).uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cust.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${cust.city.ifBlank { cust.state }} • ${cust.gstin.ifBlank { cust.customerType }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MoneyText(amount = billed, symbol = sym, fontSize = 14.sp, compact = true)
                                if (due > 0) {
                                    Text(
                                        "Due ${IndianFormatting.formatCompactCurrency(due, sym)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMono,
                                        color = FinanceError
                                    )
                                } else {
                                    Text("Settled", style = MaterialTheme.typography.labelSmall, color = FinanceSuccess)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && company != null) {
        CustomerFormDialog(
            companyId = company.id,
            existing = editingCustomer,
            defaultStateCode = company.stateCode,
            defaultStateName = company.state,
            onDismiss = { showAddDialog = false },
            onSave = { onSaveCustomer(it); showAddDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    customerId: Long,
    state: InvoiceStudioUiState,
    onBack: () -> Unit,
    onSaveCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onPreviewInvoice: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val company = state.activeCompany ?: return
    val sym = company.currencySymbol
    val customer = state.customers.firstOrNull { it.id == customerId } ?: return
    val custInvoices = remember(state.invoices, customerId) { state.invoices.filter { it.customerId == customerId } }
    val custPayments = remember(state.payments, customerId) { state.payments.filter { it.customerId == customerId } }
    val custQuotes = remember(state.quotations, customerId) { state.quotations.filter { it.customerId == customerId } }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }

    val activeInvs = custInvoices.filter { it.lifecycleStatus != "CANCELLED" }
    val totalBilled = activeInvs.sumOf { it.grandTotal }
    val totalPaid = custPayments.filter { !it.isReversed }.sumOf { it.amount }
    val totalDue = activeInvs.sumOf { it.outstandingBalance }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(customer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(customer.gstin.ifBlank { "${customer.city}, ${customer.state}" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { showEditDialog = true }) { Icon(Icons.Default.Edit, contentDescription = "Edit Customer") }
                    IconButton(
                        onClick = {
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    InvoicePdfGenerator.generateCustomerStatementPdf(context, company, customer, custInvoices, custPayments)
                                }
                                ExportAndShareHelper.shareFile(context, file, "application/pdf", "Statement — ${customer.name}")
                            }
                        }
                    ) { Icon(Icons.Default.PictureAsPdf, contentDescription = "Export Statement PDF") }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Financial summary header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniStatCard("Billed", totalBilled, sym, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                MiniStatCard("Paid", totalPaid, sym, FinanceSuccess, Modifier.weight(1f))
                MiniStatCard("Due", totalDue, sym, if (totalDue > 0) FinanceError else FinanceSuccess, Modifier.weight(1f))
            }

            TabRow(selectedTabIndex = selectedTab) {
                listOf("Overview", "Invoices (${custInvoices.size})", "Payments (${custPayments.size})", "Quotes (${custQuotes.size})").forEachIndexed { idx, title ->
                    Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title, maxLines = 1, style = MaterialTheme.typography.labelMedium) })
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            FintechCard {
                                Text("Contact & Tax Information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                DetailKvRow("Type", customer.customerType)
                                DetailKvRow("Contact Person", customer.contactPerson.ifBlank { "—" })
                                DetailKvRow("Mobile", customer.phone.ifBlank { "—" })
                                DetailKvRow("Email", customer.email.ifBlank { "—" })
                                DetailKvRow("GSTIN", customer.gstin.ifBlank { "Unregistered" })
                                DetailKvRow("Place of Supply", "${customer.state} (${customer.stateCode})")
                                DetailKvRow("Billing Address", "${customer.billingAddress}, ${customer.city} ${customer.postalCode}")
                                DetailKvRow("Payment Terms", "Net ${customer.defaultPaymentTermsDays} Days")
                            }
                        }
                        item {
                            Button(
                                onClick = {
                                    scope.launch {
                                        val file = withContext(Dispatchers.IO) {
                                            InvoicePdfGenerator.generateCustomerStatementPdf(context, company, customer, custInvoices, custPayments)
                                        }
                                        ExportAndShareHelper.shareFile(context, file, "application/pdf", "Account Statement — ${customer.name}")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Export & Share Account Statement PDF")
                            }
                        }
                        if (custInvoices.isEmpty()) {
                            item {
                                OutlinedButton(
                                    onClick = { onDeleteCustomer(customer); onBack() },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FinanceError)
                                ) { Text("Delete Customer") }
                            }
                        }
                    }

                    1 -> {
                        items(custInvoices, key = { it.id }) { inv ->
                            val (lbl, tone) = badgeToneForInvoice(inv.lifecycleStatus, inv.paymentStatus)
                            FintechCard(onClick = { onPreviewInvoice(inv.id) }, contentPadding = PaddingValues(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(inv.invoiceNumber, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                                            StatusBadge(lbl, tone)
                                        }
                                        Text(IndianFormatting.formatDate(inv.invoiceDate), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    MoneyText(amount = inv.grandTotal, symbol = sym)
                                }
                            }
                        }
                    }

                    2 -> {
                        items(custPayments, key = { it.id }) { pay ->
                            FintechCard(contentPadding = PaddingValues(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text(pay.receiptNumber, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                                        Text("${pay.paymentMethod} • ${IndianFormatting.formatDate(pay.paymentDate)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    MoneyText(amount = pay.amount, symbol = sym, color = if (pay.isReversed) FinanceError else FinanceSuccess)
                                }
                            }
                        }
                    }

                    3 -> {
                        items(custQuotes, key = { it.id }) { q ->
                            FintechCard(contentPadding = PaddingValues(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text(q.quotationNumber, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                                        Text("Valid till ${IndianFormatting.formatDate(q.validUntilDate)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        MoneyText(amount = q.grandTotal, symbol = sym)
                                        StatusBadge(q.status, BadgeTone.INFO)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        CustomerFormDialog(
            companyId = company.id,
            existing = customer,
            defaultStateCode = company.stateCode,
            defaultStateName = company.state,
            onDismiss = { showEditDialog = false },
            onSave = { onSaveCustomer(it); showEditDialog = false }
        )
    }
}

@Composable
private fun MiniStatCard(label: String, amount: Double, sym: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    FintechCard(modifier = modifier, contentPadding = PaddingValues(10.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        MoneyText(amount = amount, symbol = sym, fontSize = 13.sp, color = color, compact = true)
    }
}

@Composable
private fun DetailKvRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.widthIn(max = 210.dp))
    }
}

@Composable
fun CustomerFormDialog(
    companyId: Long,
    existing: CustomerEntity?,
    defaultStateCode: String,
    defaultStateName: String,
    onDismiss: () -> Unit,
    onSave: (CustomerEntity) -> Unit
) {
    var customerType by remember { mutableStateOf(existing?.customerType ?: "BUSINESS") }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var contactPerson by remember { mutableStateOf(existing?.contactPerson ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var email by remember { mutableStateOf(existing?.email ?: "") }
    var gstin by remember { mutableStateOf(existing?.gstin ?: "") }
    var billingAddress by remember { mutableStateOf(existing?.billingAddress ?: "") }
    var city by remember { mutableStateOf(existing?.city ?: "") }
    var stateCode by remember { mutableStateOf(existing?.stateCode ?: defaultStateCode) }
    var stateName by remember { mutableStateOf(existing?.state ?: defaultStateName) }
    var postalCode by remember { mutableStateOf(existing?.postalCode ?: "") }

    val gstinValid = gstin.isBlank() || IndianFormatting.isValidGstin(gstin)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Customer" else "Edit Customer") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = customerType == "BUSINESS", onClick = { customerType = "BUSINESS" }, label = { Text("Business") })
                        FilterChip(selected = customerType == "INDIVIDUAL", onClick = { customerType = "INDIVIDUAL" }, label = { Text("Individual") })
                    }
                }
                item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Customer / Company Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = contactPerson, onValueChange = { contactPerson = it }, label = { Text("Contact Person") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    OutlinedTextField(
                        value = gstin,
                        onValueChange = {
                            gstin = it.uppercase()
                            IndianFormatting.extractStateCodeFromGstin(gstin)?.let { code ->
                                stateCode = code
                                IndianStates.byCode(code)?.let { st -> stateName = st.name }
                            }
                        },
                        label = { Text("GSTIN (Auto-detects State)") },
                        isError = !gstinValid,
                        supportingText = {
                            if (!gstinValid) Text("Enter valid 15-character GSTIN (e.g. 29AABCA4821F1Z5)")
                            else Text("State: $stateName ($stateCode)")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item { OutlinedTextField(value = billingAddress, onValueChange = { billingAddress = it }, label = { Text("Billing Address") }, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = postalCode, onValueChange = { postalCode = it }, label = { Text("PIN Code") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && gstinValid,
                onClick = {
                    onSave(
                        (existing ?: CustomerEntity(companyId = companyId, name = name.trim())).copy(
                            customerType = customerType,
                            name = name.trim(),
                            businessName = if (customerType == "BUSINESS") name.trim() else "",
                            contactPerson = contactPerson.trim(),
                            phone = phone.trim(),
                            email = email.trim(),
                            gstin = gstin.trim(),
                            billingAddress = billingAddress.trim(),
                            shippingAddress = billingAddress.trim(),
                            city = city.trim(),
                            state = stateName,
                            stateCode = stateCode,
                            postalCode = postalCode.trim()
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
