package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExportHelper {

    private fun ensureExportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun exportCsv(
        context: Context,
        fileNamePrefix: String,
        headers: List<String>,
        rows: List<List<String>>,
        shareTitle: String,
    ): Result<File> = runCatching {
        val dir = ensureExportDir(context)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "${fileNamePrefix}_$stamp.csv")
        file.bufferedWriter(Charsets.UTF_8).use { writer ->
            // UTF-8 BOM ensures Excel/Sheets renders Persian/Arabic/CJK characters cleanly
            writer.write("\uFEFF")
            writer.appendLine(headers.joinToString(",") { escapeCsv(it) })
            rows.forEach { row ->
                writer.appendLine(row.joinToString(",") { escapeCsv(it) })
            }
        }
        shareFile(context, file, "text/csv", shareTitle)
        file
    }

    private fun escapeCsv(field: String): String {
        val needsQuotes = field.contains(',') || field.contains('"') || field.contains('\n') || field.contains('\r')
        return if (needsQuotes) "\"${field.replace("\"", "\"\"")}\"" else field
    }

    fun exportPdf(
        context: Context,
        fileNamePrefix: String,
        reportTitle: String,
        subtitle: String,
        lines: List<String>,
        shareTitle: String,
    ): Result<File> = runCatching {
        val dir = ensureExportDir(context)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "${fileNamePrefix}_$stamp.pdf")

        val pageWidth = 595 // A4 width in points (72 dpi)
        val pageHeight = 842
        val margin = 42f
        val contentWidth = pageWidth - margin * 2

        val doc = PdfDocument()
        val brandPaint = Paint().apply {
            color = Color.rgb(18, 92, 178)
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val titlePaint = Paint().apply {
            color = Color.rgb(16, 24, 40)
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(88, 102, 126)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(210, 218, 230)
            strokeWidth = 1f
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            isAntiAlias = true
        }
        val footerPaint = Paint().apply {
            color = Color.rgb(110, 120, 140)
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas

        fun drawHeader() {
            canvas.drawText("epsilon", margin, margin + 6f, brandPaint)
            canvas.drawText(timestamp, pageWidth - margin - 96f, margin + 4f, subPaint)
            canvas.drawText(reportTitle, margin, margin + 28f, titlePaint)
            canvas.drawText(subtitle, margin, margin + 44f, subPaint)
            canvas.drawLine(margin, margin + 54f, pageWidth - margin, margin + 54f, linePaint)
        }

        fun drawFooter(num: Int) {
            canvas.drawLine(margin, pageHeight - 38f, pageWidth - margin, pageHeight - 38f, linePaint)
            canvas.drawText("epsilon Computational Workstation • Reza Zendedel", margin, pageHeight - 22f, footerPaint)
            canvas.drawText("Page $num", pageWidth - margin - 40f, pageHeight - 22f, footerPaint)
        }

        drawHeader()
        var y = margin + 74f

        val wrappedLines = lines.flatMap { wrapLine(it, bodyPaint, contentWidth) }
        for (line in wrappedLines) {
            if (y > pageHeight - 54f) {
                drawFooter(pageNum)
                doc.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                drawHeader()
                y = margin + 74f
            }
            canvas.drawText(line, margin, y, bodyPaint)
            y += 16f
        }
        drawFooter(pageNum)
        doc.finishPage(page)

        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()

        shareFile(context, file, "application/pdf", shareTitle)
        file
    }

    private fun wrapLine(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val result = mutableListOf<String>()
        var remaining = text
        while (remaining.isNotEmpty()) {
            val count = paint.breakText(remaining, true, maxWidth, null)
            if (count <= 0) break
            result.add(remaining.substring(0, count))
            remaining = remaining.substring(count)
        }
        return result
    }
}
