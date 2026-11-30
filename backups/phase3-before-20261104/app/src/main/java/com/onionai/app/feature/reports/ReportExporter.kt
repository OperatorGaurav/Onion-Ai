package com.onionai.app.feature.reports

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.content.Context
import com.onionai.app.core.database.ReportRecord
import com.onionai.app.R
import java.io.OutputStream
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ReportExportFormat { PDF, DOCX, JPG }

object ReportExporter {
    private const val WIDTH = 595
    private const val HEIGHT = 842
    private val green = Color.rgb(7, 91, 50)

    fun write(context: Context, report: ReportRecord, format: ReportExportFormat, page: Int, output: OutputStream, datePattern: String = "dd/MM/yyyy") {
        when (format) {
            ReportExportFormat.PDF -> writePdf(context, report, output, datePattern)
            ReportExportFormat.DOCX -> writeDocx(context, report, output, datePattern)
            ReportExportFormat.JPG -> writeJpg(context, report, page.coerceIn(1, 2), output, datePattern)
        }
    }

    private fun pageLines(context: Context, report: ReportRecord, page: Int, datePattern: String): List<String> {
        val locale = context.resources.configuration.locales[0] ?: Locale.ENGLISH
        val inspectionDate = java.text.SimpleDateFormat("$datePattern HH:mm", locale).format(Date(report.inspectionAtMillis))
        val generatedDate = java.text.SimpleDateFormat("$datePattern HH:mm", locale).format(Date(report.generatedAtMillis))
        return if (page == 1) listOf(
            context.getString(R.string.report_document_title),
            context.getString(R.string.report_number_date, report.reportNumber, inspectionDate, generatedDate),
            "${context.getString(R.string.report_inspection_id)}: ${report.inspectionId}",
            "${context.getString(R.string.report_lot_batch)}: ${report.lotId.ifBlank { context.getString(R.string.report_not_in_source) }}",
            "${context.getString(R.string.report_operator)}: ${report.operator.ifBlank { context.getString(R.string.report_not_in_source) }}",
            "${context.getString(R.string.report_policy_version)}: ${report.policyVersion}",
            context.getString(R.string.report_section_sample),
            "${context.getString(R.string.report_sample_size)}: ${context.getString(R.string.report_not_in_source)}",
            "${context.getString(R.string.report_photographs)}: ${context.getString(R.string.report_linked_captures)}",
            context.getString(R.string.report_section_grading),
            "${context.getString(R.string.report_assigned_grade)}: ${context.getString(R.string.reports_not_assessed)}",
            context.getString(R.string.report_no_result),
            context.getString(R.string.report_section_quality),
            "${context.getString(R.string.report_visual_parameters)}: ${context.getString(R.string.reports_not_assessed)}",
            "${context.getString(R.string.report_physical_measurements)}: ${context.getString(R.string.report_not_in_source)}",
            "${context.getString(R.string.report_lab_pesticide)}: ${context.getString(R.string.reports_not_assessed)}",
            context.getString(R.string.report_section_defects),
            context.getString(R.string.report_not_in_source),
            context.getString(R.string.report_section_decision),
            context.getString(R.string.report_no_decision),
            context.getString(R.string.report_capture_metadata_only),
            context.getString(R.string.report_disclaimer)
        ) else listOf(
            "OnionAI",
            context.getString(R.string.report_page_footer, 2, 2),
            context.getString(R.string.report_section_photographs),
            context.getString(R.string.report_photos_history),
            context.getString(R.string.report_section_limits),
            context.getString(R.string.report_limits_text),
            context.getString(R.string.report_remarks),
            report.remarks.ifBlank { context.getString(R.string.report_no_remarks) },
            context.getString(R.string.reports_not_assessed)
        )
    }

    private fun drawPage(context: Context, canvas: Canvas, report: ReportRecord, page: Int, datePattern: String) {
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 12f }
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = green; textSize = 17f; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
        canvas.drawText("OnionAI", 42f, 46f, title)
        canvas.drawLine(42f, 60f, 553f, 60f, Paint().apply { color = green; strokeWidth = 2f })
        var y = 92f
        pageLines(context, report, page, datePattern).forEachIndexed { i, text ->
            val p = if (i == 0) title else paint
            val max = if (i == 0) 48 else 76
            text.chunked(max).forEach { line ->
                if (y > 785f) return@forEach
                canvas.drawText(line, 42f, y, p)
                y += if (i == 0) 27f else 23f
            }
        }
        canvas.drawLine(42f, 805f, 553f, 805f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText(context.getString(R.string.report_page_footer, page, 2), 210f, 824f, paint)
    }

    private fun writePdf(context: Context, report: ReportRecord, output: OutputStream, datePattern: String) {
        val pdf = PdfDocument()
        try {
            (1..2).forEach { pageNumber ->
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, pageNumber).create())
                drawPage(context, page.canvas, report, pageNumber, datePattern)
                pdf.finishPage(page)
            }
            pdf.writeTo(output)
        } finally { pdf.close() }
    }

    private fun writeJpg(context: Context, report: ReportRecord, page: Int, output: OutputStream, datePattern: String) {
        val bitmap = Bitmap.createBitmap(WIDTH * 3, HEIGHT * 3, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap).apply { scale(3f, 3f) }
            drawPage(context, canvas, report, page, datePattern)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output)
        } finally { bitmap.recycle() }
    }

    private fun writeDocx(context: Context, report: ReportRecord, output: OutputStream, datePattern: String) {
        val all = (pageLines(context, report, 1, datePattern) + "" + pageLines(context, report, 2, datePattern)).joinToString("") { line ->
            "<w:p><w:r><w:t xml:space=\"preserve\">${xml(line)}</w:t></w:r></w:p>"
        }
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry("[Content_Types].xml")); zip.write("""<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>""".toByteArray()); zip.closeEntry()
            zip.putNextEntry(ZipEntry("_rels/.rels")); zip.write("""<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>""".toByteArray()); zip.closeEntry()
            zip.putNextEntry(ZipEntry("word/document.xml")); zip.write("""<?xml version="1.0" encoding="UTF-8"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$all<w:sectPr><w:pgSz w:w="11906" w:h="16838"/></w:sectPr></w:body></w:document>""".toByteArray()); zip.closeEntry()
        }
    }

    private fun xml(value: String) = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
