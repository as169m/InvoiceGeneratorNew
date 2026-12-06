package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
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
import com.example.data.local.InvoiceEntity
import com.example.domain.engine.IndianFormatting
import com.example.domain.pdf.ExportAndShareHelper
import com.example.ui.components.*
import com.example.ui.theme.FinanceError
import com.example.ui.theme.FinanceSuccess
import com.example.ui.theme.JetBrainsMono
import com.example.ui.viewmodel.InvoiceStudioUiState

private enum class InvoiceFilterTab(val label: String) {
    ALL("All"),
    DRAFT("Draft"),
    ISSUED("Issued"),
    PAID("Paid"),
    PARTIAL("Partial"),
    UNPAID("Unpaid"),
    OVERDUE("Overdue"),
    CANCELLED("Cancelled")
}

private enum class InvoiceSortMode(val label: String) {
    DATE_DESC("Newest First"),
    AMOUNT_DESC("Highest Amount"),
    DUE_ASC("Due Soonest")
}

@Composable
fun InvoicesScreen(
    state: InvoiceStudioUiState,
    onCreateInvoice: () -> Unit,
    onEditInvoice: (Long) -> Unit,
    onPreviewInvoice: (Long) -> Unit,
    onRecordPaymentForInvoice: (InvoiceEntity) -> Unit,
    onIssueDraft: (Long) -> Unit,
    onDuplicateInvoice: (Long) -> Unit,
    onCancelInvoice: (Long) -> Unit,
    onDeleteDraft: (Long) -> Unit,
    onCreateCreditNote: (InvoiceEntity) -> Unit
) {
    val context = LocalContext.current
    val company = state.activeCompany
    val sym = company?.currencySymbol ?: "₹"

    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf(InvoiceFilterTab.ALL) }
    var sortMode by remember { mutableStateOf(InvoiceSortMode.DATE_DESC) }
    var showSortMenu by remember { mutableStateOf(false) }
    var cancelTarget by remember { mutableStateOf<InvoiceEntity?>(null) }

    val filtered = remember(state.invoices, query, filterTab, sortMode) {
        val now = System.currentTimeMillis()
        state.invoices
            .filter { inv ->
                val matchesSearch = query.isBlank() ||
                    inv.invoiceNumber.contains(query, ignoreCase = true) ||
                    inv.customerNameSnapshot.contains(query, ignoreCase = true) ||
                    inv.poNumber.contains(query, ignoreCase = true) ||
                    inv.projectName.contains(query, ignoreCase = true)
                val matchesTab = when (filterTab) {
                    InvoiceFilterTab.ALL -> true
                    InvoiceFilterTab.DRAFT -> inv.lifecycleStatus == "DRAFT"
                    InvoiceFilterTab.ISSUED -> inv.lifecycleStatus == "ISSUED"
                    InvoiceFilterTab.PAID -> inv.lifecycleStatus == "ISSUED" && inv.paymentStatus == "PAID"
                    InvoiceFilterTab.PARTIAL -> inv.lifecycleStatus == "ISSUED" && inv.paymentStatus == "PARTIALLY_PAID"
                    InvoiceFilterTab.UNPAID -> inv.lifecycleStatus == "ISSUED" && inv.outstandingBalance > 0 && inv.amountPaid == 0.0
                    InvoiceFilterTab.OVERDUE -> inv.lifecycleStatus == "ISSUED" && inv.outstandingBalance > 0 && inv.dueDate < now
                    InvoiceFilterTab.CANCELLED -> inv.lifecycleStatus == "CANCELLED"
                }
                matchesSearch && matchesTab
            }
            .let { list ->
                when (sortMode) {
                    InvoiceSortMode.DATE_DESC -> list.sortedByDescending { it.invoiceDate }
                    InvoiceSortMode.AMOUNT_DESC -> list.sortedByDescending { it.grandTotal }
                    InvoiceSortMode.DUE_ASC -> list.sortedBy { it.dueDate }
                }
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Invoices", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${filtered.size} document${if (filtered.size == 1) "" else "s"} • ${company?.name ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box {
                    FilledTonalIconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.Default.SwapVert, contentDescription = "Sort Invoices")
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        InvoiceSortMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.label) },
                                onClick = { sortMode = mode; showSortMenu = false },
                                trailingIcon = {
                                    if (sortMode == mode) Icon(Icons.Default.Check, contentDescription = null)
                                }
                            )
                        }
                    }
                }
                FilledTonalIconButton(
                    onClick = {
                        if (company != null && filtered.isNotEmpty()) {
                            val csv = ExportAndShareHelper.exportInvoicesToCsv(context, company, filtered)
                            ExportAndShareHelper.shareFile(context, csv, "text/csv", "${company.name} Invoice Register CSV")
                        }
                    }
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = "Export CSV")
                }
            }
        }

        // Search Field
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search invoice #, customer, PO or project…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, contentDescription = "Clear") }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("invoice_search_input")
        )

        Spacer(Modifier.height(10.dp))

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InvoiceFilterTab.entries.forEach { tab ->
                FilterChip(
                    selected = filterTab == tab,
                    onClick = { filterTab = tab },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "No matching invoices",
                    subtitle = if (query.isNotBlank()) "Try clearing your search or status filters." else "Create a professional GST invoice with 10 PDF templates.",
                    actionLabel = "Create Invoice",
                    onAction = onCreateInvoice
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { inv ->
                    InvoiceListItemCard(
                        invoice = inv,
                        symbol = sym,
                        onPreview = { onPreviewInvoice(inv.id) },
                        onEdit = { onEditInvoice(inv.id) },
                        onRecordPayment = { onRecordPaymentForInvoice(inv) },
                        onIssueDraft = { onIssueDraft(inv.id) },
                        onDuplicate = { onDuplicateInvoice(inv.id) },
                        onCreditNote = { onCreateCreditNote(inv) },
                        onRequestCancel = { cancelTarget = inv },
                        onDeleteDraft = { onDeleteDraft(inv.id) },
                        onShareReminder = {
                            val upi = state.bankAccounts.firstOrNull()?.upiId ?: ""
                            val msg = state.preferences.reminderTemplate
                                .replace("{customer}", inv.customerNameSnapshot)
                                .replace("{invoice_number}", inv.invoiceNumber)
                                .replace("{outstanding}", IndianFormatting.formatCurrency(inv.outstandingBalance, sym))
                                .replace("{due_date}", IndianFormatting.formatDate(inv.dueDate))
                                .replace("{upi_id}", upi.ifBlank { "bank transfer" })
                                .replace("{company}", company?.name ?: "Invoice Studio")
                            ExportAndShareHelper.sharePaymentReminderText(context, msg, "Reminder: ${inv.invoiceNumber}")
                        }
                    )
                }
            }
        }
    }

    cancelTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text("Cancel / Void Invoice?") },
            text = { Text("Voiding ${target.invoiceNumber} marks it as Cancelled and preserves its historical sequence number without reuse.") },
            confirmButton = {
                Button(
                    onClick = { onCancelInvoice(target.id); cancelTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = FinanceError)
                ) { Text("Void Invoice") }
            },
            dismissButton = {
                TextButton(onClick = { cancelTarget = null }) { Text("Keep") }
            }
        )
    }
}

@Composable
private fun InvoiceListItemCard(
    invoice: InvoiceEntity,
    symbol: String,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onRecordPayment: () -> Unit,
    onIssueDraft: () -> Unit,
    onDuplicate: () -> Unit,
    onCreditNote: () -> Unit,
    onRequestCancel: () -> Unit,
    onDeleteDraft: () -> Unit,
    onShareReminder: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val (badgeLabel, badgeTone) = badgeToneForInvoice(invoice.lifecycleStatus, invoice.paymentStatus)
    val settledFraction = if (invoice.grandTotal > 0) {
        ((invoice.amountPaid + invoice.amountCredited) / invoice.grandTotal).toFloat().coerceIn(0f, 1f)
    } else 0f

    FintechCard(
        onClick = onPreview,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.testTag("invoice_card_${invoice.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = invoice.invoiceNumber,
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    )
                    StatusBadge(label = badgeLabel, tone = badgeTone)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = invoice.customerNameSnapshot,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${IndianFormatting.formatDate(invoice.invoiceDate)}  •  Due ${IndianFormatting.formatDate(invoice.dueDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    MoneyText(amount = invoice.grandTotal, symbol = symbol, fontSize = 16.sp)
                    if (invoice.outstandingBalance > 0 && invoice.lifecycleStatus == "ISSUED") {
                        Text(
                            text = "Bal ${IndianFormatting.formatCurrency(invoice.outstandingBalance, symbol)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            color = FinanceError
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Invoice Actions")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Preview & Export PDF") }, leadingIcon = { Icon(Icons.Default.PictureAsPdf, null) }, onClick = { menuExpanded = false; onPreview() })
                        if (invoice.lifecycleStatus != "CANCELLED") {
                            DropdownMenuItem(text = { Text("Edit Invoice") }, leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { menuExpanded = false; onEdit() })
                        }
                        if (invoice.lifecycleStatus == "DRAFT") {
                            DropdownMenuItem(text = { Text("Finalize & Issue") }, leadingIcon = { Icon(Icons.Default.CheckCircleOutline, null) }, onClick = { menuExpanded = false; onIssueDraft() })
                        }
                        if (invoice.lifecycleStatus == "ISSUED" && invoice.outstandingBalance > 0) {
                            DropdownMenuItem(text = { Text("Record Payment") }, leadingIcon = { Icon(Icons.Default.Payments, null) }, onClick = { menuExpanded = false; onRecordPayment() })
                            DropdownMenuItem(text = { Text("Send Reminder") }, leadingIcon = { Icon(Icons.Default.NotificationsActive, null) }, onClick = { menuExpanded = false; onShareReminder() })
                        }
                        DropdownMenuItem(text = { Text("Duplicate as Draft") }, leadingIcon = { Icon(Icons.Default.ContentCopy, null) }, onClick = { menuExpanded = false; onDuplicate() })
                        if (invoice.lifecycleStatus == "ISSUED") {
                            DropdownMenuItem(text = { Text("Issue Credit Note") }, leadingIcon = { Icon(Icons.Default.Receipt, null) }, onClick = { menuExpanded = false; onCreditNote() })
                            DropdownMenuItem(text = { Text("Void / Cancel") }, leadingIcon = { Icon(Icons.Default.Block, null, tint = FinanceError) }, onClick = { menuExpanded = false; onRequestCancel() })
                        }
                        if (invoice.lifecycleStatus == "DRAFT") {
                            DropdownMenuItem(text = { Text("Delete Draft") }, leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = FinanceError) }, onClick = { menuExpanded = false; onDeleteDraft() })
                        }
                    }
                }
            }
        }

        if (invoice.lifecycleStatus == "ISSUED" && invoice.grandTotal > 0) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(settledFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (settledFraction >= 0.99f) FinanceSuccess else MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}
