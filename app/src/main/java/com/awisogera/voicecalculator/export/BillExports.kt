package com.awasigogera.voicecalculator.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.Executors

enum class ExportFormat(val extension: String, val mime: String) {
    TEXT("txt", "text/plain"), PDF("pdf", "application/pdf"), CSV("csv", "text/csv"),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
}

object BillExports {
    suspend fun save(context: Context, uri: Uri, document: BillDocument, format: ExportFormat) =
        withContext(Dispatchers.IO) {
            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Could not open export destination")
            output.use { write(it, document, format) }
        }

    suspend fun share(context: Context, document: BillDocument, format: ExportFormat): Intent =
        withContext(Dispatchers.IO) {
            if (format == ExportFormat.TEXT) return@withContext Intent(Intent.ACTION_SEND).apply {
                type = format.mime
                putExtra(Intent.EXTRA_TEXT, document.plainText())
            }
            val root = File(context.cacheDir, "bill-exports")
            val cutoff = System.currentTimeMillis() - 86_400_000L
            root.listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.deleteRecursively() }
            val folder = File(root, UUID.randomUUID().toString())
            if (!folder.mkdirs()) throw IOException("Could not create export directory")
            val file = File(folder, "${document.fileName}.${format.extension}")
            try {
                file.outputStream().use { write(it, document, format) }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.exports", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = format.mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newUri(context.contentResolver, file.name, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } catch (error: Exception) {
                folder.deleteRecursively()
                throw error
            }
        }

    private fun write(output: OutputStream, document: BillDocument, format: ExportFormat) = when (format) {
        ExportFormat.TEXT -> output.write(document.plainText().toByteArray(Charsets.UTF_8))
        ExportFormat.PDF -> BillPdf.a4(document).write(output)
        ExportFormat.CSV -> SpreadsheetWriter.csv(document, output)
        ExportFormat.XLSX -> SpreadsheetWriter.xlsx(document, output)
    }
}

class BillPrintAdapter(private val document: BillDocument, private val errorMessage: String) : PrintDocumentAdapter() {
    // The print framework serializes requests. Keep layout and PDF work off the UI thread.
    private val worker = Executors.newSingleThreadExecutor()
    private var layout: BillPdf? = null

    override fun onFinish() {
        worker.shutdown()
        super.onFinish()
    }

    override fun onLayout(
        oldAttributes: PrintAttributes?, newAttributes: PrintAttributes, cancellationSignal: CancellationSignal,
        callback: LayoutResultCallback, extras: Bundle?
    ) {
        worker.execute { prepare(oldAttributes, newAttributes, cancellationSignal, callback) }
    }

    private fun prepare(
        oldAttributes: PrintAttributes?, newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal, callback: LayoutResultCallback
    ) {
        layout = null
        if (cancellationSignal.isCanceled) {
            callback.onLayoutCancelled()
            return
        }
        try {
            val media = newAttributes.mediaSize ?: PrintAttributes.MediaSize.ISO_A4
            val margins = newAttributes.minMargins ?: PrintAttributes.Margins.NO_MARGINS
            val width = points(media.widthMils)
            val height = points(media.heightMils)
            val bounds = Rect(maxOf(24, points(margins.leftMils)), maxOf(24, points(margins.topMils)),
                width - maxOf(24, points(margins.rightMils)), height - maxOf(24, points(margins.bottomMils)))
            val printable = BillPdf(document, width, height, bounds)
            if (cancellationSignal.isCanceled) {
                callback.onLayoutCancelled()
                return
            }
            layout = printable
            val info = PrintDocumentInfo.Builder("${document.fileName}.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(printable.pageCount).build()
            callback.onLayoutFinished(info, oldAttributes != newAttributes)
        } catch (_: Exception) {
            if (cancellationSignal.isCanceled) callback.onLayoutCancelled() else callback.onLayoutFailed(errorMessage)
        }
    }

    override fun onWrite(
        pages: Array<out PageRange>, destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal, callback: WriteResultCallback
    ) {
        worker.execute { writePages(pages, destination, cancellationSignal, callback) }
    }

    private fun writePages(
        pages: Array<out PageRange>, destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal, callback: WriteResultCallback
    ) {
        val printable = layout
        try {
            val selected = printable?.let { pdf -> (0 until pdf.pageCount).filter { page ->
                pages.any { page in it.start..it.end }
            } }.orEmpty()
            ParcelFileDescriptor.AutoCloseOutputStream(destination).use { output ->
                if (printable != null && selected.isNotEmpty()) {
                    val indices = selected.toSet()
                    printable.write(output, { it in indices }, { cancellationSignal.isCanceled })
                }
            }
            when {
                cancellationSignal.isCanceled -> callback.onWriteCancelled()
                selected.isEmpty() -> callback.onWriteFailed(errorMessage)
                else -> callback.onWriteFinished(selected.map { PageRange(it, it) }.toTypedArray())
            }
        } catch (_: Exception) {
            if (cancellationSignal.isCanceled) callback.onWriteCancelled() else callback.onWriteFailed(errorMessage)
        }
    }

    private fun points(mils: Int) = mils * 72 / 1000
}
