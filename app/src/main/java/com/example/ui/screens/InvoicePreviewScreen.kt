package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.InvoiceEntity
import com.example.data.repository.FullInvoiceBundle
import com.example.domain.model.AccentPreset
import com.example.domain.model.DocumentTemplate
import com.example.domain.pdf.ExportAndShareHelper
import com.example.domain.pdf.InvoicePdfGenerator
import com.example.domain.pdf.PdfRenderOptions
import com.example.ui.viewmodel.InvoiceStudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicePreviewScreen(
    invoiceId: Long,
    viewModel: InvoiceStudioViewModel,
    onBack: () -> Unit,
    onEditInvoice: (Long) -> Unit,
    onRecordPayment: (InvoiceEntity) -> Unit
) {
    val context = LocalContext.current
    var bundle by remember { mutableStateOf<FullInvoiceBundle?>(null) }
    var options by remember { mutableStateOf(PdfRenderOptions()) }
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var pageBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var currentPage by remember { mutableIntStateOf(0) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var isRendering by remember { mutableStateOf(true) }
    var showCustomizeSheet by remember { mutableStateOf(false) }

    LaunchedEffect(invoiceId) {
        val loaded = viewModel.loadInvoiceBundle(invoiceId)
        bundle = loaded
        if (loaded != null) {
            options = options.copy(
                template = DocumentTemplate.fromId(loaded.invoice.templateId),
                accentColorHex = loaded.invoice.accentColorHex
            )
        }
    }

    LaunchedEffect(bundle, options) {
        val b = bundle ?: return@LaunchedEffect
        isRendering = true
        val (file, bitmaps) = withContext(Dispatchers.IO) {
            val generated = InvoicePdfGenerator.generateInvoicePdf(context, b, options)
            val bmps = ExportAndShareHelper.renderPdfPagesToBitmaps(generated, scale = 2.0f)
            generated to bmps
        }
        pdfFile = file
        pageBitmaps = bitmaps
        if (currentPage >= bitmaps.size) currentPage = 0
        isRendering = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = bundle?.invoice?.invoiceNumber ?: "Invoice Preview",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${options.template.displayName} • A4 PDF",
                            style = MaterialTheme.typography.labelSmall,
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
                    IconButton(onClick = { showCustomizeSheet = true }, modifier = Modifier.testTag("customize_pdf_button")) {
                        Icon(Icons.Default.Tune, contentDescription = "Customize PDF")
                    }
                    IconButton(onClick = { onEditInvoice(invoiceId) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Invoice")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    // Instant 10-Template Switcher Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DocumentTemplate.entries.forEach { tpl ->
                            FilterChip(
                                selected = options.template == tpl,
                                onClick = {
                                    options = options.copy(template = tpl, accentColorHex = tpl.defaultAccentHex)
                                    viewModel.updateInvoiceTemplate(invoiceId, tpl, tpl.defaultAccentHex)
                                },
                                label = { Text(tpl.displayName, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Action Buttons: Print, Share PDF, Record Payment
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                pdfFile?.let { file ->
                                    ExportAndShareHelper.printPdfFile(context, file, "Invoice ${bundle?.invoice?.invoiceNumber ?: ""}")
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("print_pdf_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Print, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Print")
                        }
                        Button(
                            onClick = {
                                pdfFile?.let { file ->
                                    ExportAndShareHelper.shareFile(
                                        context,
                                        file,
                                        "application/pdf",
                                        "Invoice ${bundle?.invoice?.invoiceNumber ?: ""}"
                                    )
                                }
                            },
                            modifier = Modifier.weight(1.2f).testTag("share_pdf_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Share, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share PDF")
                        }
                        val inv = bundle?.invoice
                        if (inv != null && inv.lifecycleStatus == "ISSUED" && inv.outstandingBalance > 0) {
                            FilledTonalButton(
                                onClick = { onRecordPayment(inv) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Payments, null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (isRendering) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(10.dp))
                    Text("Rendering A4 PDF…", style = MaterialTheme.typography.bodySmall)
                }
            } else if (pageBitmaps.isNotEmpty()) {
                val bmp = pageBitmaps[currentPage.coerceIn(0, pageBitmaps.lastIndex)]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, _, zoom, _ ->
                                zoomScale = (zoomScale * zoom).coerceIn(1f, 2.8f)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shadowElevation = 8.dp,
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(595f / 842f)
                            .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Invoice PDF Page ${currentPage + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Zoom & Page navigation floating pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { zoomScale = (zoomScale - 0.3f).coerceAtLeast(1f) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
                        }
                        Text("${(zoomScale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                        IconButton(onClick = { zoomScale = (zoomScale + 0.3f).coerceAtMost(2.8f) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
                        }
                        if (pageBitmaps.size > 1) {
                            VerticalDivider(modifier = Modifier.height(18.dp).padding(horizontal = 4.dp))
                            IconButton(
                                enabled = currentPage > 0,
                                onClick = { currentPage-- },
                                modifier = Modifier.size(36.dp)
                            ) { Icon(Icons.Default.ChevronLeft, contentDescription = "Previous page") }
                            Text("${currentPage + 1}/${pageBitmaps.size}", style = MaterialTheme.typography.labelMedium)
                            IconButton(
                                enabled = currentPage < pageBitmaps.lastIndex,
                                onClick = { currentPage++ },
                                modifier = Modifier.size(36.dp)
                            ) { Icon(Icons.Default.ChevronRight, contentDescription = "Next page") }
                        }
                    }
                }
            }
        }
    }

    if (showCustomizeSheet) {
        ModalBottomSheet(onDismissRequest = { showCustomizeSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Customize PDF Output", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Accent Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AccentPreset.entries.forEach { preset ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(preset.primaryHex))
                                .clickable {
                                    options = options.copy(accentColorHex = preset.primaryHex)
                                    viewModel.updateInvoiceTemplate(invoiceId, options.template, preset.primaryHex)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (options.accentColorHex == preset.primaryHex) {
                                Icon(Icons.Default.Check, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                HorizontalDivider()
                PdfToggleRow("Bank & UPI Details", options.showBankDetails) { options = options.copy(showBankDetails = it) }
                PdfToggleRow("UPI Payment QR Code", options.showUpiQr) { options = options.copy(showUpiQr = it) }
                PdfToggleRow("HSN / SAC GST Summary", options.showTaxSummary) { options = options.copy(showTaxSummary = it) }
                PdfToggleRow("Authorized Signature Box", options.showSignature) { options = options.copy(showSignature = it) }
                PdfToggleRow("Status Watermark (Draft / Paid)", options.showWatermark) { options = options.copy(showWatermark = it) }
                PdfToggleRow("Terms & Conditions", options.showTerms) { options = options.copy(showTerms = it) }
            }
        }
    }
}

@Composable
private fun PdfToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
