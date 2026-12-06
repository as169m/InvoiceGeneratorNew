package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.InvoiceEntity
import com.example.ui.components.CompanySwitcherSheet
import com.example.ui.screens.*
import com.example.ui.theme.InvoiceStudioTheme
import com.example.ui.viewmodel.InvoiceStudioViewModel

private object AppRoutes {
    const val DASHBOARD = "dashboard"
    const val INVOICES = "invoices"
    const val CUSTOMERS = "customers"
    const val PAYMENTS = "payments"
    const val MORE = "more"
    const val INVOICE_BUILDER = "invoice_builder/{invoiceId}"
    const val INVOICE_PREVIEW = "invoice_preview/{invoiceId}"
    const val CUSTOMER_DETAIL = "customer_detail/{customerId}"
    const val PRODUCTS = "products"
    const val QUOTATIONS = "quotations"
    const val ADJUSTMENTS = "adjustments"
    const val RECURRING = "recurring"
    const val TEMPLATES = "templates"
    const val REPORTS = "reports"
    const val COMPANIES = "companies"
    const val SETTINGS = "settings"
    const val NOTIFICATIONS = "notifications"

    fun invoiceBuilder(id: Long = -1L) = "invoice_builder/$id"
    fun invoicePreview(id: Long) = "invoice_preview/$id"
    fun customerDetail(id: Long) = "customer_detail/$id"
}

private data class BottomTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val BOTTOM_TABS = listOf(
    BottomTabItem(AppRoutes.DASHBOARD, "Dashboard", Icons.Filled.SpaceDashboard, Icons.Outlined.SpaceDashboard),
    BottomTabItem(AppRoutes.INVOICES, "Invoices", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    BottomTabItem(AppRoutes.CUSTOMERS, "Customers", Icons.Filled.People, Icons.Outlined.PeopleOutline),
    BottomTabItem(AppRoutes.PAYMENTS, "Payments", Icons.Filled.Payments, Icons.Outlined.Payments),
    BottomTabItem(AppRoutes.MORE, "More", Icons.Filled.GridView, Icons.Outlined.GridView)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: InvoiceStudioViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            InvoiceStudioTheme(
                themePreference = state.preferences.themePreference,
                accentPreset = state.preferences.accentPreset
            ) {
                InvoiceStudioApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun InvoiceStudioApp(viewModel: InvoiceStudioViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    var showCompanySwitcher by remember { mutableStateOf(false) }
    var recordPaymentTarget by remember { mutableStateOf<InvoiceEntity?>(null) }
    var showRecordPaymentDialog by remember { mutableStateOf(false) }
    var creditNoteTarget by remember { mutableStateOf<InvoiceEntity?>(null) }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearMessage()
        }
    }

    val isTopLevelTab = BOTTOM_TABS.any { it.route == currentRoute }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        floatingActionButton = {
            if (currentRoute == AppRoutes.DASHBOARD || currentRoute == AppRoutes.INVOICES) {
                ExtendedFloatingActionButton(
                    onClick = { navController.navigate(AppRoutes.invoiceBuilder(-1L)) },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Create Invoice") },
                    text = { Text("New Invoice", fontWeight = FontWeight.SemiBold) },
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_new_invoice")
                )
            }
        },
        bottomBar = {
            if (isTopLevelTab) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    BOTTOM_TABS.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(AppRoutes.DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag("nav_tab_${tab.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        } else {
            NavHost(
                navController = navController,
                startDestination = AppRoutes.DASHBOARD,
                modifier = Modifier.padding(if (isTopLevelTab) innerPadding else PaddingValues(0.dp))
            ) {
                composable(AppRoutes.DASHBOARD) {
                    DashboardScreen(
                        state = state,
                        onSwitchCompanyClick = { showCompanySwitcher = true },
                        onDateFilterChange = viewModel::setDateFilter,
                        onCreateInvoice = { navController.navigate(AppRoutes.invoiceBuilder(-1L)) },
                        onOpenInvoicePreview = { id -> navController.navigate(AppRoutes.invoicePreview(id)) },
                        onOpenInvoicesTab = { navController.navigate(AppRoutes.INVOICES) },
                        onOpenCustomersTab = { navController.navigate(AppRoutes.CUSTOMERS) },
                        onOpenPaymentsTab = { navController.navigate(AppRoutes.PAYMENTS) },
                        onOpenQuotations = { navController.navigate(AppRoutes.QUOTATIONS) },
                        onOpenReports = { navController.navigate(AppRoutes.REPORTS) },
                        onOpenTemplates = { navController.navigate(AppRoutes.TEMPLATES) },
                        onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) }
                    )
                }

                composable(AppRoutes.INVOICES) {
                    InvoicesScreen(
                        state = state,
                        onCreateInvoice = { navController.navigate(AppRoutes.invoiceBuilder(-1L)) },
                        onEditInvoice = { id -> navController.navigate(AppRoutes.invoiceBuilder(id)) },
                        onPreviewInvoice = { id -> navController.navigate(AppRoutes.invoicePreview(id)) },
                        onRecordPaymentForInvoice = { inv ->
                            recordPaymentTarget = inv
                            showRecordPaymentDialog = true
                        },
                        onIssueDraft = viewModel::issueDraft,
                        onDuplicateInvoice = { id ->
                            viewModel.duplicateInvoice(id) { newId ->
                                navController.navigate(AppRoutes.invoiceBuilder(newId))
                            }
                        },
                        onCancelInvoice = viewModel::cancelInvoice,
                        onDeleteDraft = viewModel::deleteDraft,
                        onCreateCreditNote = { inv -> creditNoteTarget = inv }
                    )
                }

                composable(AppRoutes.CUSTOMERS) {
                    CustomersScreen(
                        state = state,
                        onSaveCustomer = { viewModel.saveCustomer(it) },
                        onOpenCustomerDetail = { id -> navController.navigate(AppRoutes.customerDetail(id)) }
                    )
                }

                composable(AppRoutes.PAYMENTS) {
                    PaymentsScreen(
                        state = state,
                        onOpenRecordPayment = {
                            recordPaymentTarget = null
                            showRecordPaymentDialog = true
                        },
                        onReversePayment = viewModel::reversePayment
                    )
                }

                composable(AppRoutes.MORE) {
                    MoreHubScreen(
                        state = state,
                        onSwitchCompany = { showCompanySwitcher = true },
                        onOpenCompanies = { navController.navigate(AppRoutes.COMPANIES) },
                        onOpenProducts = { navController.navigate(AppRoutes.PRODUCTS) },
                        onOpenQuotations = { navController.navigate(AppRoutes.QUOTATIONS) },
                        onOpenAdjustments = { navController.navigate(AppRoutes.ADJUSTMENTS) },
                        onOpenRecurring = { navController.navigate(AppRoutes.RECURRING) },
                        onOpenTemplates = { navController.navigate(AppRoutes.TEMPLATES) },
                        onOpenReports = { navController.navigate(AppRoutes.REPORTS) },
                        onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                        onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) }
                    )
                }

                composable(
                    route = AppRoutes.INVOICE_BUILDER,
                    arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
                ) { backStack ->
                    val invId = backStack.arguments?.getLong("invoiceId") ?: -1L
                    InvoiceBuilderScreen(
                        state = state,
                        viewModel = viewModel,
                        editInvoiceId = invId.takeIf { it > 0L },
                        onBack = { navController.popBackStack() },
                        onSavedAndPreview = { savedId ->
                            navController.popBackStack()
                            navController.navigate(AppRoutes.invoicePreview(savedId))
                        }
                    )
                }

                composable(
                    route = AppRoutes.INVOICE_PREVIEW,
                    arguments = listOf(navArgument("invoiceId") { type = NavType.LongType })
                ) { backStack ->
                    val invId = backStack.arguments?.getLong("invoiceId") ?: return@composable
                    InvoicePreviewScreen(
                        invoiceId = invId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onEditInvoice = { id -> navController.navigate(AppRoutes.invoiceBuilder(id)) },
                        onRecordPayment = { inv ->
                            recordPaymentTarget = inv
                            showRecordPaymentDialog = true
                        }
                    )
                }

                composable(
                    route = AppRoutes.CUSTOMER_DETAIL,
                    arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                ) { backStack ->
                    val custId = backStack.arguments?.getLong("customerId") ?: return@composable
                    CustomerDetailScreen(
                        customerId = custId,
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSaveCustomer = { viewModel.saveCustomer(it) },
                        onDeleteCustomer = viewModel::deleteCustomer,
                        onPreviewInvoice = { id -> navController.navigate(AppRoutes.invoicePreview(id)) }
                    )
                }

                composable(AppRoutes.PRODUCTS) {
                    ProductsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSaveProduct = viewModel::saveProduct,
                        onDeleteProduct = viewModel::deleteProduct
                    )
                }

                composable(AppRoutes.QUOTATIONS) {
                    QuotationsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onCreateQuotation = viewModel::createQuotation,
                        onUpdateStatus = viewModel::updateQuotationStatus,
                        onConvertToInvoice = { qId ->
                            viewModel.convertQuotationToInvoice(qId) { newInvId ->
                                navController.navigate(AppRoutes.invoicePreview(newInvId))
                            }
                        }
                    )
                }

                composable(AppRoutes.ADJUSTMENTS) {
                    AdjustmentNotesScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onCreateNote = viewModel::createAdjustmentNote
                    )
                }

                composable(AppRoutes.RECURRING) {
                    RecurringInvoicesScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSaveSchedule = viewModel::saveRecurringSchedule,
                        onToggleActive = viewModel::toggleRecurringActive,
                        onRunNow = { rec ->
                            viewModel.runRecurringNow(rec) { newInvId ->
                                navController.navigate(AppRoutes.invoicePreview(newInvId))
                            }
                        },
                        onDeleteSchedule = viewModel::deleteRecurringSchedule
                    )
                }

                composable(AppRoutes.TEMPLATES) {
                    TemplateGalleryScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSetDefaultTemplate = viewModel::setDefaultCompanyTemplate,
                        onPreviewTemplateOnLatestInvoice = { tpl ->
                            val latest = state.invoices.firstOrNull()
                            if (latest != null) {
                                viewModel.updateInvoiceTemplate(latest.id, tpl, tpl.defaultAccentHex)
                                navController.navigate(AppRoutes.invoicePreview(latest.id))
                            } else {
                                viewModel.setDefaultCompanyTemplate(tpl)
                            }
                        }
                    )
                }

                composable(AppRoutes.REPORTS) {
                    ReportsScreen(state = state, onBack = { navController.popBackStack() })
                }

                composable(AppRoutes.COMPANIES) {
                    CompaniesScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSwitchCompany = viewModel::switchCompany,
                        onSaveCompany = { c, b -> viewModel.saveCompany(c, b, switchToIt = true) },
                        onToggleArchive = viewModel::toggleArchiveCompany,
                        onSaveBank = viewModel::saveBankAccount,
                        onDeleteBank = viewModel::deleteBankAccount
                    )
                }

                composable(AppRoutes.SETTINGS) {
                    SettingsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onThemeChange = viewModel::setThemePreference,
                        onAccentChange = viewModel::setAccentPreset,
                        onSaveReminderTemplate = viewModel::setReminderTemplate
                    )
                }

                composable(AppRoutes.NOTIFICATIONS) {
                    NotificationsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenInvoice = { id -> navController.navigate(AppRoutes.invoicePreview(id)) }
                    )
                }
            }
        }
    }

    if (showCompanySwitcher) {
        CompanySwitcherSheet(
            companies = state.companies,
            activeCompanyId = state.activeCompany?.id,
            onSelect = viewModel::switchCompany,
            onAddNew = { navController.navigate(AppRoutes.COMPANIES) },
            onDismiss = { showCompanySwitcher = false }
        )
    }

    if (showRecordPaymentDialog) {
        RecordPaymentDialog(
            state = state,
            preselectedInvoice = recordPaymentTarget,
            onDismiss = { showRecordPaymentDialog = false },
            onSave = { cust, inv, amt, method, ref, date, notes ->
                viewModel.recordPayment(cust, inv, amt, method, ref, date, notes)
                showRecordPaymentDialog = false
            }
        )
    }

    creditNoteTarget?.let { inv ->
        IssueAdjustmentNoteDialog(
            invoices = state.invoices.filter { it.lifecycleStatus == "ISSUED" },
            preselectedInvoice = inv,
            onDismiss = { creditNoteTarget = null },
            onSave = { target, type, amt, gst, reason ->
                viewModel.createAdjustmentNote(target, type, amt, gst, reason)
                creditNoteTarget = null
            }
        )
    }
}
