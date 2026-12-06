package com.example.domain.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.local.CompanyEntity
import com.example.data.local.InvoiceEntity
import com.example.data.local.PaymentEntity
import com.example.domain.engine.IndianFormatting
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ExportAndShareHelper {

    fun renderPdfPagesToBitmaps(pdfFile: File, scale: Float = 2f): List<Bitmap> {
        val result = mutableListOf<Bitmap>()
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        result.add(bmp)
                    }
                }
            }
        }
        return result
    }

    fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }

    fun sharePaymentReminderText(context: Context, text: String, subject: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Send Payment Reminder"))
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun exportInvoicesToCsv(
        context: Context,
        company: CompanyEntity,
        invoices: List<InvoiceEntity>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, IndianFormatting.sanitizeFileName("${company.name}_Invoices_Register") + ".csv")
        val sb = StringBuilder()
        sb.appendLine("Invoice Number,Invoice Date,Due Date,Customer,GSTIN,Place of Supply,Lifecycle Status,Payment Status,Taxable Value,CGST,SGST,IGST,Grand Total,Amount Paid,Outstanding")
        invoices.forEach { inv ->
            sb.appendLine(
                listOf(
                    csvCell(inv.invoiceNumber),
                    csvCell(IndianFormatting.formatDate(inv.invoiceDate)),
                    csvCell(IndianFormatting.formatDate(inv.dueDate)),
                    csvCell(inv.customerNameSnapshot),
                    csvCell(inv.customerGstinSnapshot),
                    csvCell("${inv.placeOfSupplyState} (${inv.placeOfSupplyStateCode})"),
                    csvCell(inv.lifecycleStatus),
                    csvCell(inv.paymentStatus),
                    inv.totalTaxableValue.toString(),
                    inv.totalCgst.toString(),
                    inv.totalSgst.toString(),
                    inv.totalIgst.toString(),
                    inv.grandTotal.toString(),
                    inv.amountPaid.toString(),
                    inv.outstandingBalance.toString()
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString())
        return file
    }

    fun exportPaymentsToCsv(
        context: Context,
        company: CompanyEntity,
        payments: List<PaymentEntity>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, IndianFormatting.sanitizeFileName("${company.name}_Payments_Register") + ".csv")
        val sb = StringBuilder()
        sb.appendLine("Receipt Number,Payment Date,Customer,Invoice Ref,Method,Transaction Ref,Amount,Status")
        payments.forEach { p ->
            sb.appendLine(
                listOf(
                    csvCell(p.receiptNumber),
                    csvCell(IndianFormatting.formatDate(p.paymentDate)),
                    csvCell(p.customerNameSnapshot),
                    csvCell(p.invoiceNumberSnapshot),
                    csvCell(p.paymentMethod),
                    csvCell(p.transactionReference),
                    p.amount.toString(),
                    if (p.isReversed) "REVERSED" else "VALID"
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString())
        return file
    }

    private fun csvCell(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
