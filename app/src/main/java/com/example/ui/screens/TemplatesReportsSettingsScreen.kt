package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BankAccountEntity
import com.example.data.local.CompanyEntity
import com.example.domain.engine.IndianFormatting
import com.example.domain.model.*
import com.example.domain.pdf.ExportAndShareHelper
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.InvoiceStudioUiState

// =========================================================================
// 10-TEMPLATE GALLERY SCREEN
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateGalleryScreen(
    state: InvoiceStudioUiState,
    onBack: () -> Unit,
    onSetDefaultTemplate: (DocumentTemplate) -> Unit,
    onPreviewTemplateOnLatestInvoice: (DocumentTemplate) -> Unit
) {
    val activeDefault = state.activeCompany?.defaultTemplateId ?: "gst_professional"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Invoice Templates", fontWeight = FontWeight.Bold)
                        Text("10 Distinct Print-Ready A4 PDF Designs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }
            )
        }
    ) { inner ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(inner).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(DocumentTemplate.entries) { tpl ->
                val isDefault = tpl.id == activeDefault
                val accent = Color(tpl.defaultAccentHex)
                Surface(
                    onClick = { onPreviewTemplateOnLatestInvoice(tpl) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isDefault) 2.dp else 1.dp,
                        color = if (isDefault) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        // Miniature visual layout thumbnail unique to each template
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                        ) {
                            TemplateThumbnailMock(tpl, accent)
                            if (isDefault) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                                ) {
                                    Text("DEFAULT", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(tpl.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(tpl.tagline, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!isDefault) {
                                OutlinedButton(
                                    onClick = { onSetDefaultTemplate(tpl) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).height(32.dp)
                                ) { Text("Set Default", fontSize = 10.sp) }
                            } else {
                                FilledTonalButton(
                                    onClick = { onPreviewTemplateOnLatestInvoice(tpl) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).height(32.dp)
                                ) { Text("Preview PDF", fontSize = 10.sp) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateThumbnailMock(tpl: DocumentTemplate, accent: Color) {
    Column(modifier = Modifier.fillMaxSize()) {
        when (tpl) {
            DocumentTemplate.EXECUTIVE_DARK -> {
                Box(modifier = Modifier.fillMaxWidth().height(30.dp).background(Color(0xFF0F172A))) {
                    Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(Color(0xFFD4AF37)))
                }
            }
            DocumentTemplate.CREATIVE_STUDIO -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.width(12.dp).fillMaxHeight().background(accent))
                    Column(modifier = Modifier.weight(1f).padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(modifier = Modifier.width(56.dp).height(8.dp).background(accent, RoundedCornerShape(2.dp)))
                        Box(modifier = Modifier.fillMaxWidth().height(12.dp).background(accent.copy(alpha = 0.18f), RoundedCornerShape(2.dp)))
                        repeat(3) { Box(modifier = Modifier.fillMaxWidth().height(5.dp).background(Color(0xFFE2E8F0))) }
                    }
                }
                return
            }
            DocumentTemplate.ELEGANT_PREMIUM -> {
                Box(modifier = Modifier.fillMaxSize().padding(5.dp).background(Color.White)) {
                    Surface(modifier = Modifier.fillMaxSize(), border = BorderStroke(1.dp, Color(0xFFB45309)), color = Color.White) {
                        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(modifier = Modifier.width(50.dp).height(6.dp).background(Color(0xFF1C1917)))
                            Box(modifier = Modifier.fillMaxWidth(0.7f).height(1.dp).background(Color(0xFFB45309)))
                            repeat(3) { Box(modifier = Modifier.fillMaxWidth().height(5.dp).background(Color(0xFFF5F5F4))) }
                        }
                    }
                }
                return
            }
            else -> {
                Box(modifier = Modifier.fillMaxWidth().height(if (tpl == DocumentTemplate.MODERN_MINIMAL) 4.dp else 18.dp).background(if (tpl == DocumentTemplate.MODERN_MINIMAL) Color(0xFFE2E8F0) else accent))
            }
        }
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(modifier = Modifier.width(46.dp).height(7.dp).background(Color(0xFF334155), RoundedCornerShape(2.dp)))
                Box(modifier = Modifier.width(34.dp).height(7.dp).background(accent.copy(alpha = 0.7f), RoundedCornerShape(2.dp)))
            }
            Box(modifier = Modifier.fillMaxWidth().height(11.dp).background(accent.copy(alpha = 0.15f), RoundedCornerShape(2.dp)))
            repeat(if (tpl == DocumentTemplate.COMPACT_BUSINESS) 4 else 3) {
                Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(Color(0xFFE2E8F0), RoundedCornerShape(2.dp)))
            }
            Box(modifier = Modifier.align(Alignment.End).width(44.dp).height(9.dp).background(accent, RoundedCornerShape(2.dp)))
        }
    }
}

// =========================================================================
// REPORTS & GST ANALYTICS SCREEN
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    state: InvoiceStudioUiState,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val company = state.activeCompany ?: return
    val sym = company.currencySymbol
    var selectedTab by remember { mutableIntStateOf(0) }

    val issuedInvoices = remember(state.invoices) { state.invoices.filter { it.lifecycleStatus == "ISSUED" } }
    val totalTaxable = issuedInvoices.sumOf { it.totalTaxableValue }
    val totalCgst = issuedInvoices.sumOf { it.totalCgst }
    val totalSgst = issuedInvoices.sumOf { it.totalSgst }
    val totalIgst = issuedInvoices.sumOf { it.totalIgst }
    val totalGst = issuedInvoices.sumOf { it.totalTax }

    val hsnSummary = remember(state.allInvoiceItems, issuedInvoices) {
        val validIds = issuedInvoices.map { it.id }.toSet()
        state.allInvoiceItems
            .filter { it.invoiceId in validIds }
            .groupBy { it.hsnSac.ifBlank { "Unspecified" } }
            .map { (hsn, items) ->
                Triple(
                    hsn,
                    items.sumOf { it.taxableValue },
                    items.sumOf { it.cgstAmount + it.sgstAmount + it.igstAmount + it.cessAmount }
                )
            }
            .sortedByDescending { it.second }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reports & GST Analytics", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    IconButton(
                        onClick = {
                            val csv = ExportAndShareHelper.exportInvoicesToCsv(context, company, issuedInvoices)
                            ExportAndShareHelper.shareFile(context, csv, "text/csv", "${company.name} Sales & GST Report")
                        }
                    ) { Icon(Icons.Default.FileDownload, contentDescription = "Export CSV") }
                }
            )
        }
    ) { inner ->
        Column(modifier = Modifier.fillMaxSize().padding(inner).background(MaterialTheme.colorScheme.background)) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp) {
                listOf("Sales Summary", "GST & HSN", "Aging", "Top Customers", "Audit Trail").forEachIndexed { idx, t ->
                    Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(t) })
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            FintechCard {
                                Text("Revenue vs Cash Collection Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                ReportKvRow("Total Issued Revenue", state.metrics.totalInvoiced, sym)
                                ReportKvRow("Actual Cash Collected", state.metrics.totalCollected, sym, FinanceSuccess)
                                ReportKvRow("Total Outstanding Receivable", state.metrics.totalOutstanding, sym, FinanceWarning)
                                ReportKvRow("Overdue Amount", state.metrics.overdueAmount, sym, FinanceError)
                                ReportKvRow("Credit Notes Issued", state.adjustmentNotes.filter { it.noteType == "CREDIT_NOTE" }.sumOf { it.totalAmount }, sym)
                            }
                        }
                        item {
                            FintechCard {
                                Text("Monthly Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                MonthlyRevenueChart(state.metrics.monthlySeries, sym)
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        val csv = ExportAndShareHelper.exportInvoicesToCsv(context, company, issuedInvoices)
                                        ExportAndShareHelper.shareFile(context, csv, "text/csv", "${company.name} Invoice Register")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Export Sales CSV") }
                                OutlinedButton(
                                    onClick = {
                                        val csv = ExportAndShareHelper.exportPaymentsToCsv(context, company, state.payments)
                                        ExportAndShareHelper.shareFile(context, csv, "text/csv", "${company.name} Payment Register")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Payments CSV") }
                            }
                        }
                    }

                    1 -> {
                        item {
                            FintechCard {
                                Text("GST Liability Summary (FY ${company.financialYear})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(10.dp))
                                ReportKvRow("Total Taxable Turnover", totalTaxable, sym)
                                ReportKvRow("CGST Output", totalCgst, sym)
                                ReportKvRow("SGST / UTGST Output", totalSgst, sym)
                                ReportKvRow("IGST Output", totalIgst, sym)
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                ReportKvRow("Total GST Tax", totalGst, sym, MaterialTheme.colorScheme.primary)
                            }
                        }
                        item { SectionHeader("HSN / SAC Wise Breakdown") }
                        items(hsnSummary) { (hsn, taxable, tax) ->
                            FintechCard(contentPadding = PaddingValues(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("HSN/SAC: $hsn", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                                        Text("Taxable: ${IndianFormatting.formatCurrency(taxable, sym)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("GST Tax", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        MoneyText(amount = tax, symbol = sym, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            FintechCard {
                                Text("Outstanding Receivables Aging", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(12.dp))
                                AgingBreakdownSection(state.metrics.agingBuckets, sym)
                            }
                        }
                    }

                    3 -> {
                        items(state.metrics.topCustomers) { c ->
                            FintechCard(contentPadding = PaddingValues(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.customerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Outstanding: ${IndianFormatting.formatCurrency(c.outstanding, sym)}", style = MaterialTheme.typography.bodySmall, color = if (c.outstanding > 0) FinanceError else FinanceSuccess)
                                    }
                                    MoneyText(amount = c.totalBilled, symbol = sym, fontSize = 15.sp)
                                }
                            }
                        }
                    }

                    4 -> {
                        items(state.auditLogs, key = { it.id }) { log ->
                            FintechCard(contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.action.replace('_', ' '), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(IndianFormatting.formatDate(log.timestamp, "dd MMM, HH:mm"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(log.summary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportKvRow(label: String, value: Double, sym: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MoneyText(amount = value, symbol = sym, fontSize = 14.sp, color = color)
    }
}

// =========================================================================
// COMPANIES & BANK ACCOUNTS MANAGEMENT
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompaniesScreen(
    state: InvoiceStudioUiState,
    onBack: () -> Unit,
    onSwitchCompany: (Long) -> Unit,
    onSaveCompany: (CompanyEntity, BankAccountEntity?) -> Unit,
    onToggleArchive: (CompanyEntity) -> Unit,
    onSaveBank: (BankAccountEntity) -> Unit,
    onDeleteBank: (Long) -> Unit
) {
    var editingCompany by remember { mutableStateOf<CompanyEntity?>(null) }
    var showCompanyDialog by remember { mutableStateOf(false) }
    var showBankDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Companies & Banking", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    FilledTonalButton(onClick = { editingCompany = null; showCompanyDialog = true }, modifier = Modifier.padding(end = 8.dp)) {
                        Icon(Icons.Default.AddBusiness, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SectionHeader("Business Profiles (${state.companies.size})") }
            items(state.companies, key = { it.id }) { comp ->
                val isActive = comp.id == state.activeCompany?.id
                FintechCard(contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color(comp.primaryBrandColorHex)),
                            contentAlignment = Alignment.Center
                        ) { Text(comp.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(comp.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (isActive) StatusBadge("Active", BadgeTone.SUCCESS)
                                if (comp.isArchived) StatusBadge("Archived", BadgeTone.NEUTRAL)
                            }
                            Text("GSTIN: ${comp.gstin.ifBlank { "—" }} • Prefix: ${comp.invoicePrefix}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!isActive && !comp.isArchived) {
                            Button(onClick = { onSwitchCompany(comp.id) }, shape = RoundedCornerShape(10.dp)) { Text("Switch To") }
                        }
                        OutlinedButton(onClick = { editingCompany = comp; showCompanyDialog = true }, shape = RoundedCornerShape(10.dp)) { Text("Edit") }
                        if (!isActive) {
                            TextButton(onClick = { onToggleArchive(comp) }) { Text(if (comp.isArchived) "Restore" else "Archive") }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Bank Accounts (${state.activeCompany?.name ?: ""})",
                    actionLabel = "+ Add Bank",
                    onActionClick = { showBankDialog = true }
                )
            }

            items(state.bankAccounts, key = { it.id }) { bank ->
                FintechCard(contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bank.bankName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("A/C: ${bank.accountNumber} • IFSC: ${bank.ifscCode}", fontFamily = JetBrainsMono, style = MaterialTheme.typography.bodySmall)
                            if (bank.upiId.isNotBlank()) {
                                Text("UPI: ${bank.upiId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (state.bankAccounts.size > 1) {
                            IconButton(onClick = { onDeleteBank(bank.id) }) {
                                Icon(Icons.Default.DeleteOutline, "Delete bank", tint = FinanceError)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCompanyDialog) {
        CompanyFormDialog(
            existing = editingCompany,
            onDismiss = { showCompanyDialog = false },
            onSave = { comp, bank -> onSaveCompany(comp, bank); showCompanyDialog = false }
        )
    }

    if (showBankDialog && state.activeCompany != null) {
        var bankName by remember { mutableStateOf("") }
        var holder by remember { mutableStateOf(state.activeCompany.name) }
        var acNo by remember { mutableStateOf("") }
        var ifsc by remember { mutableStateOf("") }
        var upi by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBankDialog = false },
            title = { Text("Add Bank Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = holder, onValueChange = { holder = it }, label = { Text("Account Holder Name") }, singleLine = true)
                    OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name*") }, singleLine = true)
                    OutlinedTextField(value = acNo, onValueChange = { acNo = it }, label = { Text("Account Number*") }, singleLine = true)
                    OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase() }, label = { Text("IFSC Code*") }, singleLine = true)
                    OutlinedTextField(value = upi, onValueChange = { upi = it }, label = { Text("UPI ID (for QR)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = bankName.isNotBlank() && acNo.isNotBlank() && ifsc.isNotBlank(),
                    onClick = {
                        onSaveBank(
                            BankAccountEntity(
                                companyId = state.activeCompany.id,
                                accountHolderName = holder.trim(),
                                bankName = bankName.trim(),
                                accountNumber = acNo.trim(),
                                ifscCode = ifsc.trim(),
                                upiId = upi.trim(),
                                isPrimary = state.bankAccounts.isEmpty()
                            )
                        )
                        showBankDialog = false
                    }
                ) { Text("Add Bank") }
            },
            dismissButton = { TextButton(onClick = { showBankDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CompanyFormDialog(
    existing: CompanyEntity?,
    onDismiss: () -> Unit,
    onSave: (CompanyEntity, BankAccountEntity?) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var gstin by remember { mutableStateOf(existing?.gstin ?: "") }
    var email by remember { mutableStateOf(existing?.email ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var address by remember { mutableStateOf(existing?.addressLine1 ?: "") }
    var city by remember { mutableStateOf(existing?.city ?: "") }
    var stateCode by remember { mutableStateOf(existing?.stateCode ?: "29") }
    var stateName by remember { mutableStateOf(existing?.state ?: "Karnataka") }
    var prefix by remember { mutableStateOf(existing?.invoicePrefix ?: "INV") }
    var bankName by remember { mutableStateOf("") }
    var accountNo by remember { mutableStateOf("") }
    var ifsc by remember { mutableStateOf("") }
    var upi by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Company Profile" else "Edit Company") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Company Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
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
                        label = { Text("GSTIN (Optional)") },
                        supportingText = { Text("State: $stateName ($stateCode)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item { OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address Line 1") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = prefix, onValueChange = { prefix = it.uppercase() }, label = { Text("Inv Prefix") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                if (existing == null) {
                    item { Text("Primary Bank & UPI (Optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                    item { OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = accountNo, onValueChange = { accountNo = it }, label = { Text("Account Number") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase() }, label = { Text("IFSC Code") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = upi, onValueChange = { upi = it }, label = { Text("UPI ID") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val comp = (existing ?: CompanyEntity(name = name.trim())).copy(
                        name = name.trim(),
                        legalName = name.trim(),
                        gstin = gstin.trim(),
                        email = email.trim(),
                        phone = phone.trim(),
                        addressLine1 = address.trim(),
                        city = city.trim(),
                        state = stateName,
                        stateCode = stateCode,
                        invoicePrefix = prefix.trim().ifBlank { "INV" }
                    )
                    val bank = if (existing == null && bankName.isNotBlank() && accountNo.isNotBlank()) {
                        BankAccountEntity(
                            companyId = 0,
                            accountHolderName = name.trim(),
                            bankName = bankName.trim(),
                            accountNumber = accountNo.trim(),
                            ifscCode = ifsc.trim(),
                            upiId = upi.trim()
                        )
                    } else null
                    onSave(comp, bank)
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// =========================================================================
// SETTINGS & NOTIFICATIONS SCREENS
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: InvoiceStudioUiState,
    onBack: () -> Unit,
    onThemeChange: (ThemePreference) -> Unit,
    onAccentChange: (AccentPreset) -> Unit,
    onSaveReminderTemplate: (String) -> Unit
) {
    var reminderDraft by remember(state.preferences.reminderTemplate) { mutableStateOf(state.preferences.reminderTemplate) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Preferences", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                FintechCard {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text("Theme Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { mode ->
                            FilterChip(
                                selected = state.preferences.themePreference == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Accent Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccentPreset.entries.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.primaryHex))
                                    .clickable { onAccentChange(preset) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.preferences.accentPreset == preset) {
                                    Icon(Icons.Default.Check, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            item {
                FintechCard {
                    Text("Payment Reminder Template", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Placeholders: {customer}, {invoice_number}, {outstanding}, {due_date}, {upi_id}, {company}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reminderDraft,
                        onValueChange = { reminderDraft = it },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { onSaveReminderTemplate(reminderDraft) }, shape = RoundedCornerShape(10.dp)) {
                        Text("Save Template")
                    }
                }
            }

            item {
                FintechCard {
                    Text("About Invoice Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Version 1.0.0 • Offline-First Multi-Company Billing Engine", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("All calculations use decimal-safe BigDecimal arithmetic and local Room SQLite multi-tenant isolation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    state: InvoiceStudioUiState,
    onBack: () -> Unit,
    onOpenInvoice: (Long) -> Unit
) {
    val context = LocalContext.current
    val company = state.activeCompany
    val sym = company?.currencySymbol ?: "₹"
    val now = System.currentTimeMillis()
    val actionable = remember(state.invoices) {
        state.invoices.filter { it.lifecycleStatus == "ISSUED" && it.outstandingBalance > 0.0 }
            .sortedBy { it.dueDate }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reminders & Activity", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { SectionHeader("Payment Reminders (${actionable.size})") }
            if (actionable.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.CheckCircleOutline,
                        title = "All caught up!",
                        subtitle = "No unpaid or overdue invoices require reminders right now."
                    )
                }
            } else {
                items(actionable, key = { it.id }) { inv ->
                    val isOverdue = inv.dueDate < now
                    FintechCard(onClick = { onOpenInvoice(inv.id) }, contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(inv.invoiceNumber, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                                    StatusBadge(if (isOverdue) "Overdue" else "Upcoming", if (isOverdue) BadgeTone.ERROR else BadgeTone.WARNING)
                                }
                                Text(inv.customerNameSnapshot, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("Due ${IndianFormatting.formatDate(inv.dueDate)} • Bal ${IndianFormatting.formatCurrency(inv.outstandingBalance, sym)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            FilledTonalButton(
                                onClick = {
                                    val upi = state.bankAccounts.firstOrNull()?.upiId ?: ""
                                    val msg = state.preferences.reminderTemplate
                                        .replace("{customer}", inv.customerNameSnapshot)
                                        .replace("{invoice_number}", inv.invoiceNumber)
                                        .replace("{outstanding}", IndianFormatting.formatCurrency(inv.outstandingBalance, sym))
                                        .replace("{due_date}", IndianFormatting.formatDate(inv.dueDate))
                                        .replace("{upi_id}", upi.ifBlank { "bank transfer" })
                                        .replace("{company}", company?.name ?: "Invoice Studio")
                                    ExportAndShareHelper.sharePaymentReminderText(context, msg, "Payment Reminder: ${inv.invoiceNumber}")
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) { Text("Send") }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(6.dp)); SectionHeader("Recent Audit Activity") }
            items(state.auditLogs.take(15), key = { it.id }) { log ->
                FintechCard(contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.entityRef, fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(IndianFormatting.formatDate(log.timestamp, "dd MMM, HH:mm"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
