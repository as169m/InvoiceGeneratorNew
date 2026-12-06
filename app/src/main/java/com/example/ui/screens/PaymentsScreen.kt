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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CustomerEntity
import com.example.data.local.InvoiceEntity
import com.example.data.local.PaymentEntity
import com.example.domain.engine.IndianFormatting
import com.example.domain.model.PaymentMethod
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
fun PaymentsScreen(
    state: InvoiceStudioUiState,
    onOpenRecordPayment: () -> Unit,
    onReversePayment: (Long, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val company = state.activeCompany
    val sym = company?.currencySymbol ?: "₹"

    var selectedMethod by remember { mutableStateOf("ALL") }
    var reverseTarget by remember { mutableStateOf<PaymentEntity?>(null) }
    var reverseReason by remember { mutableStateOf("") }

    val validPayments = remember(state.payments) { state.payments.filter { !it.isReversed } }
    val totalCollected = remember(validPayments) { validPayments.sumOf { it.amount } }
    val filtered = remember(state.payments, selectedMethod) {
        if (selectedMethod == "ALL") state.payments
        else state.payments.filter { it.paymentMethod.equals(selectedMethod, ignoreCase = true) }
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
                Text("Payments", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("${validPayments.size} valid receipt${if (validPayments.size == 1) "" else "s"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(
                    onClick = {
                        if (company != null && state.payments.isNotEmpty()) {
                            val csv = ExportAndShareHelper.exportPaymentsToCsv(context, company, state.payments)
                            ExportAndShareHelper.shareFile(context, csv, "text/csv", "${company.name} Payment Register")
                        }
                    }
                ) { Icon(Icons.Default.FileDownload, contentDescription = "Export Payments CSV") }
                Button(
                    onClick = onOpenRecordPayment,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("record_payment_button")
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Record")
                }
            }
        }

        // Collection Summary Banner
        FintechCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("TOTAL CASH COLLECTED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    MoneyText(amount = totalCollected, symbol = sym, fontSize = 22.sp, color = FinanceSuccess)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("OUTSTANDING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    MoneyText(amount = state.metrics.totalOutstanding, symbol = sym, fontSize = 16.sp, color = FinanceError)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = selectedMethod == "ALL", onClick = { selectedMethod = "ALL" }, label = { Text("All") })
            listOf("UPI", "NEFT", "RTGS", "IMPS", "Bank Transfer", "Cash", "Cheque").forEach { m ->
                FilterChip(selected = selectedMethod == m, onClick = { selectedMethod = m }, label = { Text(m) })
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.Payments,
                    title = "No payments recorded",
                    subtitle = "Record full, partial, or advance invoice payments and generate PDF receipts.",
                    actionLabel = "Record Payment",
                    onAction = onOpenRecordPayment
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { payment ->
                    FintechCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(payment.receiptNumber, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    StatusBadge(
                                        label = if (payment.isReversed) "Reversed" else payment.paymentMethod,
                                        tone = if (payment.isReversed) BadgeTone.ERROR else BadgeTone.SUCCESS
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(payment.customerNameSnapshot, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Ref: ${payment.invoiceNumberSnapshot} • ${IndianFormatting.formatDate(payment.paymentDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (payment.transactionReference.isNotBlank()) {
                                    Text(
                                        "UTR/Txn: ${payment.transactionReference}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMono,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MoneyText(
                                    amount = payment.amount,
                                    symbol = sym,
                                    fontSize = 15.sp,
                                    color = if (payment.isReversed) FinanceError else FinanceSuccess
                                )
                                Spacer(Modifier.height(6.dp))
                                Row {
                                    IconButton(
                                        onClick = {
                                            if (company != null) {
                                                scope.launch {
                                                    val pdf = withContext(Dispatchers.IO) {
                                                        InvoicePdfGenerator.generatePaymentReceiptPdf(context, company, payment)
                                                    }
                                                    ExportAndShareHelper.shareFile(context, pdf, "application/pdf", "Receipt ${payment.receiptNumber}")
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) { Icon(Icons.Default.PictureAsPdf, contentDescription = "Share Receipt PDF", modifier = Modifier.size(18.dp)) }

                                    if (!payment.isReversed) {
                                        IconButton(
                                            onClick = { reverseTarget = payment; reverseReason = "" },
                                            modifier = Modifier.size(34.dp)
                                        ) { Icon(Icons.Default.Undo, contentDescription = "Reverse Payment", tint = FinanceError, modifier = Modifier.size(18.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reverseTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { reverseTarget = null },
            title = { Text("Reverse Payment Receipt?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reversing ${target.receiptNumber} (${IndianFormatting.formatCurrency(target.amount, sym)}) restores the outstanding balance on ${target.invoiceNumberSnapshot} with a permanent audit record.")
                    OutlinedTextField(
                        value = reverseReason,
                        onValueChange = { reverseReason = it },
                        label = { Text("Reason for reversal") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onReversePayment(target.id, reverseReason); reverseTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = FinanceError)
                ) { Text("Reverse") }
            },
            dismissButton = { TextButton(onClick = { reverseTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun RecordPaymentDialog(
    state: InvoiceStudioUiState,
    preselectedInvoice: InvoiceEntity?,
    onDismiss: () -> Unit,
    onSave: (CustomerEntity, InvoiceEntity?, Double, PaymentMethod, String, Long, String) -> Unit
) {
    val sym = state.activeCompany?.currencySymbol ?: "₹"
    val openInvoices = remember(state.invoices) {
        state.invoices.filter { it.lifecycleStatus == "ISSUED" && it.outstandingBalance > 0.0 }
    }
    var selectedInvoice by remember { mutableStateOf(preselectedInvoice ?: openInvoices.firstOrNull()) }
    var selectedCustomer by remember {
        mutableStateOf(
            state.customers.firstOrNull { it.id == selectedInvoice?.customerId } ?: state.customers.firstOrNull()
        )
    }
    var amountText by remember {
        mutableStateOf(selectedInvoice?.outstandingBalance?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "")
    }
    var method by remember { mutableStateOf(PaymentMethod.UPI) }
    var txnRef by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (openInvoices.isNotEmpty()) {
                    item {
                        Text("Allocate to Invoice", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            openInvoices.forEach { inv ->
                                FilterChip(
                                    selected = selectedInvoice?.id == inv.id,
                                    onClick = {
                                        selectedInvoice = inv
                                        selectedCustomer = state.customers.firstOrNull { it.id == inv.customerId }
                                        amountText = String.format(java.util.Locale.US, "%.2f", inv.outstandingBalance)
                                    },
                                    label = { Text("${inv.invoiceNumber} (${IndianFormatting.formatCompactCurrency(inv.outstandingBalance, sym)})") }
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount Received ($sym)*") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("Payment Method", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { pm ->
                            FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.label) })
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = txnRef,
                        onValueChange = { txnRef = it },
                        label = { Text("UTR / UPI / Cheque Ref") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val amt = amountText.toDoubleOrNull() ?: 0.0
            Button(
                enabled = selectedCustomer != null && amt > 0.0,
                onClick = {
                    selectedCustomer?.let { cust ->
                        onSave(cust, selectedInvoice, amt, method, txnRef.trim(), System.currentTimeMillis(), notes.trim())
                    }
                }
            ) { Text("Save Receipt") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
