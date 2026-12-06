package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.IndianFormatting
import com.example.domain.model.DateFilterPreset
import com.example.domain.pdf.ExportAndShareHelper
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.InvoiceStudioUiState
import java.util.Locale

@Composable
fun DashboardScreen(
    state: InvoiceStudioUiState,
    onSwitchCompanyClick: () -> Unit,
    onDateFilterChange: (DateFilterPreset) -> Unit,
    onCreateInvoice: () -> Unit,
    onOpenInvoicePreview: (Long) -> Unit,
    onOpenInvoicesTab: () -> Unit,
    onOpenCustomersTab: () -> Unit,
    onOpenPaymentsTab: () -> Unit,
    onOpenQuotations: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val context = LocalContext.current
    val company = state.activeCompany
    val sym = company?.currencySymbol ?: "₹"
    val metrics = state.metrics
    val overdueList = remember(state.invoices) {
        val now = System.currentTimeMillis()
        state.invoices.filter { it.lifecycleStatus == "ISSUED" && it.outstandingBalance > 0.0 && it.dueDate < now }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header with Company Switcher & Notifications
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CompanySwitcherPill(company = company, onClick = onSwitchCompanyClick)
                BadgedBox(
                    badge = {
                        if (overdueList.isNotEmpty()) {
                            Badge(containerColor = FinanceError) {
                                Text("${overdueList.size}", color = Color.White)
                            }
                        }
                    }
                ) {
                    FilledTonalIconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("dashboard_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsNone,
                            contentDescription = "Notifications & Reminders"
                        )
                    }
                }
            }
        }

        // Date Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateFilterPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = state.dateFilter == preset,
                        onClick = { onDateFilterChange(preset) },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelMedium) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        }

        // Executive Hero Financial Summary Card
        item {
            val primaryColor = MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B), primaryColor.copy(alpha = 0.85f))
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TOTAL INVOICED REVENUE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8),
                                letterSpacing = 0.8.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            MoneyText(
                                amount = metrics.totalInvoiced,
                                symbol = sym,
                                fontSize = 26.sp,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (metrics.revenueGrowthPercent >= 0) Color(0x3316A34A) else Color(0x33DC2626)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = "Growth",
                                    tint = if (metrics.revenueGrowthPercent >= 0) Color(0xFF4ADE80) else Color(0xFFFCA5A5),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = String.format(Locale.US, "%+.1f%% MoM", metrics.revenueGrowthPercent),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    // Clearly distinguish Cash Collected vs Outstanding vs Overdue
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroMetricItem(
                            label = "Cash Collected",
                            amount = metrics.totalCollected,
                            symbol = sym,
                            accent = Color(0xFF4ADE80),
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetricItem(
                            label = "Outstanding",
                            amount = metrics.totalOutstanding,
                            symbol = sym,
                            accent = Color(0xFFFBBF24),
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetricItem(
                            label = "Overdue",
                            amount = metrics.overdueAmount,
                            symbol = sym,
                            accent = Color(0xFFF87171),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Quick Actions Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Quick Actions")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile("New Invoice", Icons.Default.PostAdd, MaterialTheme.colorScheme.primary, onCreateInvoice, Modifier.weight(1f).testTag("quick_new_invoice"))
                    QuickActionTile("Quotation", Icons.Default.Description, BrandIndigo, onOpenQuotations, Modifier.weight(1f))
                    QuickActionTile("Record Pay", Icons.Default.Payments, FinanceSuccess, onOpenPaymentsTab, Modifier.weight(1f))
                    QuickActionTile("Reports", Icons.Default.BarChart, FinanceWarning, onOpenReports, Modifier.weight(1f))
                }
            }
        }

        // KPI Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMiniCard("Invoices", "${metrics.totalInvoices}", "${metrics.draftCount} drafts", Icons.AutoMirrored.Filled.ReceiptLong, onOpenInvoicesTab, Modifier.weight(1f))
                KpiMiniCard("Customers", "${metrics.totalCustomers}", "${metrics.overdueCount} overdue", Icons.Default.PeopleOutline, onOpenCustomersTab, Modifier.weight(1f))
                KpiMiniCard("Templates", "10", "A4 PDF", Icons.Default.Style, onOpenTemplates, Modifier.weight(1f))
            }
        }

        // Overdue Alerts Banner if any
        if (overdueList.isNotEmpty()) {
            item {
                FintechCard(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = FinanceError, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${overdueList.size} Overdue Invoice${if (overdueList.size > 1) "s" else ""}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = FinanceError
                                )
                                Text(
                                    text = "${overdueList.first().customerNameSnapshot} • ${IndianFormatting.formatCurrency(overdueList.first().outstandingBalance, sym)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                val inv = overdueList.first()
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
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Remind", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Monthly Revenue vs Collections Chart
        item {
            FintechCard {
                SectionHeader(title = "Invoiced vs Cash Collections", actionLabel = "Reports", onActionClick = onOpenReports)
                Spacer(Modifier.height(10.dp))
                MonthlyRevenueChart(points = metrics.monthlySeries, symbol = sym)
            }
        }

        // Invoice Status Distribution + Outstanding Aging
        item {
            FintechCard {
                SectionHeader(title = "Invoice Status Breakdown")
                Spacer(Modifier.height(12.dp))
                StatusDonutChart(
                    paid = metrics.paidCount,
                    partial = metrics.partialCount,
                    unpaid = metrics.unpaidCount,
                    overdue = metrics.overdueCount,
                    draft = metrics.draftCount
                )
            }
        }

        item {
            FintechCard {
                SectionHeader(title = "Outstanding Payment Aging")
                Spacer(Modifier.height(12.dp))
                AgingBreakdownSection(buckets = metrics.agingBuckets, symbol = sym)
            }
        }

        // Recent Invoices
        item {
            SectionHeader(title = "Recent Invoices", actionLabel = "View All", onActionClick = onOpenInvoicesTab)
        }

        if (state.invoices.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "No invoices yet",
                    subtitle = "Create your first GST or non-GST invoice in seconds.",
                    actionLabel = "Create Invoice",
                    onAction = onCreateInvoice
                )
            }
        } else {
            items(state.invoices.take(4), key = { it.id }) { inv ->
                val (badgeLabel, badgeTone) = badgeToneForInvoice(inv.lifecycleStatus, inv.paymentStatus)
                FintechCard(
                    onClick = { onOpenInvoicePreview(inv.id) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = inv.invoiceNumber,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusBadge(label = badgeLabel, tone = badgeTone)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = inv.customerNameSnapshot,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Due ${IndianFormatting.formatDate(inv.dueDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            MoneyText(amount = inv.grandTotal, symbol = sym, fontSize = 15.sp)
                            if (inv.outstandingBalance > 0 && inv.lifecycleStatus == "ISSUED") {
                                Text(
                                    text = "Due ${IndianFormatting.formatCompactCurrency(inv.outstandingBalance, sym)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMono,
                                    color = FinanceError
                                )
                            } else if (inv.paymentStatus == "PAID") {
                                Text(
                                    text = "Settled",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FinanceSuccess
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Customers by Revenue
        if (metrics.topCustomers.isNotEmpty()) {
            item {
                FintechCard {
                    SectionHeader(title = "Top Customers by Revenue", actionLabel = "All", onActionClick = onOpenCustomersTab)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        metrics.topCustomers.forEachIndexed { idx, cust ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = cust.customerName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                MoneyText(amount = cust.totalBilled, symbol = sym, fontSize = 13.sp, compact = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricItem(
    label: String,
    amount: Double,
    symbol: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1), maxLines = 1)
        }
        Spacer(Modifier.height(3.dp))
        MoneyText(
            amount = amount,
            symbol = symbol,
            fontSize = 14.sp,
            color = Color.White,
            compact = true
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FintechCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun KpiMiniCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FintechCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(12.dp)
    ) {
        Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}
