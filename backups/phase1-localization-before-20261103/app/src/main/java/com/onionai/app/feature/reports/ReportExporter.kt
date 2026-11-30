package com.onionai.app.feature.reports

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.onionai.app.core.database.ReportRecord
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ReportExportFormat { PDF, DOCX, JPG }

object ReportExporter {
    private const val WIDTH = 595
    private const val HEIGHT = 842
    private val green = Color.rgb(7, 91, 50)

    fun write(report: ReportRecord, format: ReportExportFormat, page: Int, output: OutputStream) {
        when (format) {
            ReportExportFormat.PDF -> writePdf(report, output)
            ReportExportFormat.DOCX -> writeDocx(report, output)
            ReportExportFormat.JPG -> writeJpg(report, page.coerceIn(1, 2), output)
        }
    }

    private fun pageLines(report: ReportRecord, page: Int): List<String> = if (page == 1) listOf(
        "ONION QUALITY INSPECTION & GRADING ASSESSMENT REPORT", "Report No. ${report.reportNumber}",
        "Inspection date: ${report.inspectionAtMillis}    Generated: ${report.generatedAtMillis}",
        "Inspection ID: ${report.inspectionId}", "Lot / Batch: ${report.lotId.ifBlank { "Not provided" }}",
        "Operator: ${report.operator.ifBlank { "Not recorded" }}", "Policy version: ${report.policyVersion}",
        "1. Sample information", "Sample size: Not recorded", "Photographs: See original inspection captures",
        "2. Grading summary", "Assigned grade: Not assessed", "No grading result is stored for this inspection.",
        "3. Quality assessment", "Visual parameters: Not assessed", "Physical measurements: Not recorded",
        "Laboratory / pesticide testing: Not assessed", "4. Defect observations", "Not recorded in saved inspection data",
        "5. Grading decision", "No grading decision recorded. Saved inspection has capture metadata only.",
        "Reference: Fruits and Vegetables Grading and Marking Rules, 2004, Schedule XIX (Onions).",
        "This OnionAI assessment record is not an official AGMARK certificate. No official grade equivalence is asserted."
    ) else listOf(
        "ONIONAI ONION QUALITY ASSESSMENT", "${report.reportNumber}   •   Page 2 of 2",
        "6. Supporting inspection photographs", "Images remain linked to the source inspection and are not embedded here.",
        "7. Assessment limitations", "No laboratory analysis, pesticide compliance, internal condition, calibrated measurement, or unsaved observation is claimed.",
        "8. Remarks", report.remarks.ifBlank { "No additional remarks." },
        "Assessment status: Not assessed where source findings are unavailable."
    )

    private fun drawPage(canvas: Canvas, report: ReportRecord, page: Int) {
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 12f }
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = green; textSize = 17f; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
        canvas.drawText("OnionAI", 42f, 46f, title)
        canvas.drawLine(42f, 60f, 553f, 60f, Paint().apply { color = green; strokeWidth = 2f })
        var y = 92f
        pageLines(report, page).forEachIndexed { i, text ->
            val p = if (i == 0) title else paint
            val max = if (i == 0) 48 else 76
            text.chunked(max).forEach { line ->
                if (y > 785f) return@forEach
                canvas.drawText(line, 42f, y, p)
                y += if (i == 0) 27f else 23f
            }
        }
        canvas.drawLine(42f, 805f, 553f, 805f, Paint().apply { color = Color.LTGRAY })
        canvas.drawText("OnionAI assessment • Page $page of 2", 210f, 824f, paint)
    }

    private fun writePdf(report: ReportRecord, output: OutputStream) {
        val pdf = PdfDocument()
        try {
            (1..2).forEach { pageNumber ->
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, pageNumber).create())
                drawPage(page.canvas, report, pageNumber)
                pdf.finishPage(page)
            }
            pdf.writeTo(output)
        } finally { pdf.close() }
    }

    private fun writeJpg(report: ReportRecord, page: Int, output: OutputStream) {
        val bitmap = Bitmap.createBitmap(WIDTH * 3, HEIGHT * 3, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap).apply { scale(3f, 3f) }
            drawPage(canvas, report, page)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output)
        } finally { bitmap.recycle() }
    }

    private fun writeDocx(report: ReportRecord, output: OutputStream) {
        val all = (pageLines(report, 1) + "" + pageLines(report, 2)).joinToString("") { line ->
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
