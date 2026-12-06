package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.domain.engine.IndianFormatting
import com.example.domain.engine.LineItemInput
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.InvoiceStudioUiState
import java.math.BigDecimal

@Composable
fun MoreHubScreen(
    state: InvoiceStudioUiState,
    onSwitchCompany: () -> Unit,
    onOpenCompanies: () -> Unit,
    onOpenProducts: () -> Unit,
    onOpenQuotations: () -> Unit,
    onOpenAdjustments: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val company = state.activeCompany
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Workspace & Tools", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }

        // Active Business Card
        item {
            FintechCard(onClick = onSwitchCompany) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(company?.primaryBrandColorHex ?: 0xFF2563EB)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Apartment, null, tint = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(company?.name ?: "No Company", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${company?.state ?: ""} • GSTIN: ${company?.gstin?.ifBlank { "Non-GST" } ?: "—"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(onClick = onSwitchCompany, shape = RoundedCornerShape(10.dp)) {
                        Text("Switch", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item { SectionHeader("Extended Billing") }
        item {
            FintechCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                MoreMenuRow("Products & Services Catalog", "${state.products.size} saved items", Icons.Default.Inventory2, BrandBlue, onOpenProducts)
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                MoreMenuRow("Quotations & Estimates", "${state.quotations.size} quotes • 1-tap invoice convert", Icons.Default.Description, BrandIndigo, onOpenQuotations)
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                MoreMenuRow("Credit & Debit Notes", "${state.adjustmentNotes.size} adjustment notes", Icons.Default.Receipt, FinanceWarning, onOpenAdjustments)
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                MoreMenuRow("Recurring Invoices", "${state.recurringSchedules.count { it.isActive }} active schedules", Icons.Default.Autorenew, FinanceSuccess, onOpenRecurring)
            }
        }

        item { SectionHeader("Design, Analytics & Business") }
        item {
            FintechCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                MoreMenuRow("10 PDF Invoice Templates", "Preview & set company default layout", Icons.Default.Style, BrandBlue, onOpenTemplates)
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                MoreMenuRow("Financial & GST Reports", "Sales, HSN Tax Summary, Aging & CSV", Icons.Default.BarChart, FinanceSuccess, onOpenReports)
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                MoreMenuRow("Companies & Bank Accounts", "${state.companies.size} profiles • ${state.bankAccounts.size} banks", Icons.Default.AccountBalance, BrandIndigo, onOpenCompanies)
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                MoreMenuRow("Reminders & Audit Center", "${state.auditLogs.size} audit entries", Icons.Default.NotificationsNone, FinanceWarning, onOpenNotifications)
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                MoreMenuRow("App Settings & Theme", "Dark mode, accent color & reminder text", Icons.Default.Settings, FinanceNeutral, onOpenSettings)
            }
        }
    }
}

@Composable
private fun MoreMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// =========================================================================
// PRODUCTS & SERVICES CATALOG
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    state: InvoiceStudioUiState,
    onBack: () -> Unit,
    onSaveProduct: (ProductEntity) -> Unit,
    onDeleteProduct: (Long) -> Unit
) {
    val company = state.activeCompany ?: return
    val sym = company.currencySymbol
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<ProductEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }

    val filtered = remember(state.products, query) {
        state.products.filter {
            query.isBlank() || it.name.contains(query, true) || it.hsnSac.contains(query, true) || it.category.contains(query, true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Products & Services", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    FilledTonalButton(onClick = { editing = null; showForm = true }, modifier = Modifier.padding(end = 8.dp)) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Item")
                    }
                }
            )
        }
    ) { inner ->
        Column(modifier = Modifier.fillMaxSize().padding(inner).background(MaterialTheme.colorScheme.background)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search catalog by name, HSN/SAC or category…") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { prod ->
                    FintechCard(onClick = { editing = prod; showForm = true }, contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusBadge(prod.itemType, if (prod.itemType == "SERVICE") BadgeTone.INFO else BadgeTone.NEUTRAL)
                                }
                                if (prod.description.isNotBlank()) {
                                    Text(prod.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "HSN/SAC ${prod.hsnSac.ifBlank { "—" }} • GST ${prod.gstRatePercent.toInt()}% • ${prod.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMono,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MoneyText(amount = prod.sellingPrice, symbol = sym, fontSize = 15.sp)
                                Text("per ${prod.unit}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        ProductFormDialog(
            companyId = company.id,
            existing = editing,
            onDismiss = { showForm = false },
            onSave = { onSaveProduct(it); showForm = false },
            onDelete = editing?.let { p -> { onDeleteProduct(p.id); showForm = false } }
        )
    }
}

@Composable
private fun ProductFormDialog(
    companyId: Long,
    existing: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var type by remember { mutableStateOf(existing?.itemType ?: "SERVICE") }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var hsn by remember { mutableStateOf(existing?.hsnSac ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "General") }
    var unit by remember { mutableStateOf(existing?.unit ?: "Nos") }
    var price by remember { mutableStateOf(existing?.sellingPrice?.toString() ?: "") }
    var gst by remember { mutableDoubleStateOf(existing?.gstRatePercent ?: 18.0) }
    var taxInc by remember { mutableStateOf(existing?.taxInclusive ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Product / Service" else "Edit Catalog Item") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "SERVICE", onClick = { type = "SERVICE" }, label = { Text("Service") })
                        FilterChip(selected = type == "PRODUCT", onClick = { type = "PRODUCT" }, label = { Text("Product") })
                    }
                }
                item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Selling Price*") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = hsn, onValueChange = { hsn = it }, label = { Text("HSN/SAC") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Text("Unit", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IndianStates.standardUnits.forEach { u ->
                            FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u) })
                        }
                    }
                }
                item {
                    Text("GST Rate", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IndianStates.standardGstRates.forEach { r ->
                            FilterChip(selected = gst == r, onClick = { gst = r }, label = { Text("${r.toInt()}%") })
                        }
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Tax-Inclusive Price", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = taxInc, onCheckedChange = { taxInc = it })
                    }
                }
                if (onDelete != null) {
                    item {
                        TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = FinanceError)) {
                            Text("Remove from Catalog")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && (price.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = {
                    onSave(
                        (existing ?: ProductEntity(companyId = companyId, name = name.trim(), sellingPrice = 0.0)).copy(
                            itemType = type,
                            name = name.trim(),
                            description = desc.trim(),
                            hsnSac = hsn.trim(),
                            category = category.trim(),
                            unit = unit,
                            sellingPrice = price.toDoubleOrNull() ?: 0.0,
                            gstRatePercent = gst,
                            taxInclusive = taxInc
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// =========================================================================
// QUOTATIONS & ESTIMATES
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotationsScreen(
    state: InvoiceStudioUiState,
    onBack: () -> Unit,
    onCreateQuotation: (CustomerEntity, List<LineItemInput>, Int, String) -> Unit,
    onUpdateStatus: (Long, QuotationStatus) -> Unit,
    onConvertToInvoice: (Long) -> Unit
) {
    val sym = state.activeCompany?.currencySymbol ?: "₹"
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quotations & Estimates", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    FilledTonalButton(onClick = { showCreate = true }, modifier = Modifier.padding(end = 8.dp)) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Quote")
                    }
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.quotations.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Description,
                        title = "No quotations yet",
                        subtitle = "Send professional estimates and convert accepted quotes directly into GST invoices.",
                        actionLabel = "Create Quotation",
                        onAction = { showCreate = true }
                    )
                }
            } else {
                items(state.quotations, key = { it.id }) { q ->
                    val tone = when (q.status) {
                        "ACCEPTED", "CONVERTED" -> BadgeTone.SUCCESS
                        "REJECTED", "EXPIRED" -> BadgeTone.ERROR
                        else -> BadgeTone.INFO
                    }
                    FintechCard(contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(q.quotationNumber, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                                    StatusBadge(q.status, tone)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(q.customerNameSnapshot, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Valid till ${IndianFormatting.formatDate(q.validUntilDate)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            MoneyText(amount = q.grandTotal, symbol = sym, fontSize = 16.sp)
                        }
                        if (q.convertedInvoiceId == null) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (q.status != "ACCEPTED") {
                                    OutlinedButton(onClick = { onUpdateStatus(q.id, QuotationStatus.ACCEPTED) }, shape = RoundedCornerShape(10.dp)) {
                                        Text("Accept", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Button(onClick = { onConvertToInvoice(q.id) }, shape = RoundedCornerShape(10.dp)) {
                                    Icon(Icons.Default.Transform, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Convert to Invoice", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateQuotationDialog(
            customers = state.customers,
            onDismiss = { showCreate = false },
            onSave = { c, items, days, notes -> onCreateQuotation(c, items, days, notes); showCreate = false }
        )
    }
}

@Composable
private fun CreateQuotationDialog(
    customers: List<CustomerEntity>,
    onDismiss: () -> Unit,
    onSave: (CustomerEntity, List<LineItemInput>, Int, String) -> Unit
) {
    var selectedCustomer by remember { mutableStateOf(customers.firstOrNull()) }
    var itemName by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var rate by remember { mutableStateOf("") }
    var gst by remember { mutableDoubleStateOf(18.0) }
    var validDays by remember { mutableStateOf("15") }
    var notes by remember { mutableStateOf("Valid for 15 days from issue date.") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Quotation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Customer", style = MaterialTheme.typography.labelSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    customers.forEach { c ->
                        FilterChip(selected = selectedCustomer?.id == c.id, onClick = { selectedCustomer = c }, label = { Text(c.name) })
                    }
                }
                OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text("Item / Scope Title*") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("Rate (₹)*") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IndianStates.standardGstRates.forEach { r ->
                        FilterChip(selected = gst == r, onClick = { gst = r }, label = { Text("GST ${r.toInt()}%") })
                    }
                }
                OutlinedTextField(value = validDays, onValueChange = { validDays = it }, label = { Text("Validity (Days)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
            }
        },
        confirmButton = {
            Button(
                enabled = selectedCustomer != null && itemName.isNotBlank() && (rate.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = {
                    val cust = selectedCustomer ?: return@Button
                    onSave(
                        cust,
                        listOf(
                            LineItemInput(
                                name = itemName.trim(),
                                quantity = qty.toBigDecimalOrNull() ?: BigDecimal.ONE,
                                unitPrice = rate.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                                gstRatePercent = BigDecimal.valueOf(gst)
                            )
                        ),
                        validDays.toIntOrNull() ?: 15,
                        notes.trim()
                    )
                }
            ) { Text("Create Quote") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// =========================================================================
// CREDIT NOTES & DEBIT NOTES
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdjustmentNotesScreen(
    state: InvoiceStudioUiState,
    onBack: () -> Unit,
    onCreateNote: (InvoiceEntity, AdjustmentType, Double, Double, String) -> Unit
) {
    val sym = state.activeCompany?.currencySymbol ?: "₹"
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Credit & Debit Notes", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    FilledTonalButton(onClick = { showCreate = true }, modifier = Modifier.padding(end = 8.dp)) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Issue Note")
                    }
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.adjustmentNotes.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Receipt,
                        title = "No credit or debit notes",
                        subtitle = "Adjust issued invoices cleanly without modifying original invoice totals.",
                        actionLabel = "Issue Credit Note",
                        onAction = { showCreate = true }
                    )
                }
            } else {
                items(state.adjustmentNotes, key = { it.id }) { note ->
                    val isCredit = note.noteType == AdjustmentType.CREDIT_NOTE.name
                    FintechCard(contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(note.noteNumber, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                                    StatusBadge(if (isCredit) "Credit Note" else "Debit Note", if (isCredit) BadgeTone.INFO else BadgeTone.WARNING)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("${note.customerNameSnapshot} • Against ${note.invoiceNumberSnapshot}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(note.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            MoneyText(amount = note.totalAmount, symbol = sym, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        IssueAdjustmentNoteDialog(
            invoices = state.invoices.filter { it.lifecycleStatus == "ISSUED" },
            preselectedInvoice = null,
            onDismiss = { showCreate = false },
            onSave = { inv, type, amt, gst, reason -> onCreateNote(inv, type, amt, gst, reason); showCreate = false }
        )
    }
}

@Composable
fun IssueAdjustmentNoteDialog(
    invoices: List<InvoiceEntity>,
    preselectedInvoice: InvoiceEntity?,
    onDismiss: () -> Unit,
    onSave: (InvoiceEntity, AdjustmentType, Double, Double, String) -> Unit
) {
    var selectedInv by remember { mutableStateOf(preselectedInvoice ?: invoices.firstOrNull()) }
    var noteType by remember { mutableStateOf(AdjustmentType.CREDIT_NOTE) }
    var taxableText by remember { mutableStateOf("") }
    var gstRate by remember { mutableDoubleStateOf(18.0) }
    var reason by remember { mutableStateOf("Billing / quantity adjustment") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Issue Credit / Debit Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdjustmentType.entries.forEach { t ->
                        FilterChip(selected = noteType == t, onClick = { noteType = t }, label = { Text(t.label) })
                    }
                }
                if (invoices.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        invoices.forEach { inv ->
                            FilterChip(selected = selectedInv?.id == inv.id, onClick = { selectedInv = inv }, label = { Text(inv.invoiceNumber) })
                        }
                    }
                }
                OutlinedTextField(value = taxableText, onValueChange = { taxableText = it }, label = { Text("Taxable Adjustment Amount (₹)*") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IndianStates.standardGstRates.forEach { r ->
                        FilterChip(selected = gstRate == r, onClick = { gstRate = r }, label = { Text("GST ${r.toInt()}%") })
                    }
                }
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Adjustment Reason*") })
            }
        },
        confirmButton = {
            val amt = taxableText.toDoubleOrNull() ?: 0.0
            Button(
                enabled = selectedInv != null && amt > 0.0 && reason.isNotBlank(),
                onClick = { selectedInv?.let { onSave(it, noteType, amt, gstRate, reason.trim()) } }
            ) { Text("Issue Note") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// =========================================================================
// RECURRING INVOICES
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringInvoicesScreen(
    state: InvoiceStudioUiState,
    onBack: () -> Unit,
    onSaveSchedule: (RecurringInvoiceEntity) -> Unit,
    onToggleActive: (RecurringInvoiceEntity) -> Unit,
    onRunNow: (RecurringInvoiceEntity) -> Unit,
    onDeleteSchedule: (Long) -> Unit
) {
    val company = state.activeCompany ?: return
    val sym = company.currencySymbol
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recurring Invoices", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    FilledTonalButton(onClick = { showCreate = true }, modifier = Modifier.padding(end = 8.dp)) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Schedule")
                    }
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.recurringSchedules.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Autorenew,
                        title = "No recurring schedules",
                        subtitle = "Automate retainers, subscriptions, and AMC billing with weekly, monthly, or quarterly cycles.",
                        actionLabel = "Create Schedule",
                        onAction = { showCreate = true }
                    )
                }
            } else {
                items(state.recurringSchedules, key = { it.id }) { rec ->
                    FintechCard(contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(rec.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusBadge(if (rec.isActive) rec.frequency else "Paused", if (rec.isActive) BadgeTone.SUCCESS else BadgeTone.NEUTRAL)
                                }
                                Text(rec.customerNameSnapshot, style = MaterialTheme.typography.bodyMedium)
                                Text("Next run: ${IndianFormatting.formatDate(rec.nextRunDate)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = rec.isActive, onCheckedChange = { onToggleActive(rec) })
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            MoneyText(amount = rec.baseAmount * (1.0 + rec.gstRatePercent / 100.0), symbol = sym, fontSize = 15.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(onClick = { onDeleteSchedule(rec.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = FinanceError)
                                }
                                Button(onClick = { onRunNow(rec) }, shape = RoundedCornerShape(10.dp)) {
                                    Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Generate Now")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var selectedCustomer by remember { mutableStateOf(state.customers.firstOrNull()) }
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var frequency by remember { mutableStateOf(RecurringFrequency.MONTHLY) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New Recurring Schedule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.customers.forEach { c ->
                            FilterChip(selected = selectedCustomer?.id == c.id, onClick = { selectedCustomer = c }, label = { Text(c.name) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Schedule Title*") }, singleLine = true)
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Base Amount before GST (₹)*") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RecurringFrequency.entries.forEach { f ->
                            FilterChip(selected = frequency == f, onClick = { frequency = f }, label = { Text(f.label) })
                        }
                    }
                }
            },
            confirmButton = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                Button(
                    enabled = selectedCustomer != null && title.isNotBlank() && amt > 0.0,
                    onClick = {
                        val cust = selectedCustomer ?: return@Button
                        onSaveSchedule(
                            RecurringInvoiceEntity(
                                companyId = company.id,
                                customerId = cust.id,
                                customerNameSnapshot = cust.name,
                                title = title.trim(),
                                frequency = frequency.name,
                                itemSummary = "${title.trim()} (${frequency.label})",
                                baseAmount = amt,
                                gstRatePercent = 18.0,
                                nextRunDate = System.currentTimeMillis() + frequency.intervalDays * 86_400_000L
                            )
                        )
                        showCreate = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}
