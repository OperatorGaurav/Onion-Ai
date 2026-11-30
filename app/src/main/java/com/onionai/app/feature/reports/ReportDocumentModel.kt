package com.onionai.app.feature.reports

import android.content.Context
import com.onionai.app.R
import com.onionai.app.core.database.CaptureRecord
import com.onionai.app.core.database.ReportRecord
import com.onionai.app.feature.result.AnalysisStore
import com.onionai.app.feature.result.detectionLabelRes
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ReportDocumentBlock {
    data class Heading(val text: String, val level: Int = 1) : ReportDocumentBlock
    data class Paragraph(val text: String) : ReportDocumentBlock
    data class Field(val label: String, val value: String) : ReportDocumentBlock
    data class Assessment(val result: String, val detail: String) : ReportDocumentBlock
    data class Photo(val capture: CaptureRecord, val caption: String) : ReportDocumentBlock
}

data class ReportDocumentModel(
    val reportId: String,
    val reportNumber: String,
    val title: String,
    val subtitle: String,
    val blocks: List<ReportDocumentBlock>,
    val pageSize: String,
    val dateFormat: String,
    val pageFooter: String,
    val pageNumberFormat: String
)

/** Builds the semantic content once; Compose, PDF, DOCX and JPG render these same blocks. */
fun buildReportDocument(
    context: Context,
    report: ReportRecord,
    options: ReportExportOptions,
    captures: List<CaptureRecord>
): ReportDocumentModel {
    val locale = context.resources.configuration.locales[0] ?: Locale.ENGLISH
    fun text(id: Int, vararg args: Any) = context.getString(id, *args)
    val inspectionDate = SimpleDateFormat("${options.dateFormat} HH:mm", locale).format(Date(report.inspectionAtMillis))
    val generatedDate = SimpleDateFormat("${options.dateFormat} HH:mm", locale).format(Date(report.generatedAtMillis))
    val availableCaptures = captures.filter { java.io.File(it.filePath).isFile }.sortedBy { it.capturedAtMillis }
    val blocks = mutableListOf<ReportDocumentBlock>(
        ReportDocumentBlock.Heading(text(R.string.report_section_inspection)),
        ReportDocumentBlock.Field(text(R.string.report_id), report.reportNumber),
        ReportDocumentBlock.Field(text(R.string.report_inspection_id), report.inspectionId),
        ReportDocumentBlock.Field(text(R.string.report_inspection_date), inspectionDate),
        ReportDocumentBlock.Field(text(R.string.report_generated_date), generatedDate)
    )
    if (report.lotId.isNotBlank()) blocks += ReportDocumentBlock.Field(text(R.string.report_lot_batch), report.lotId.trim())
    if (report.operator.isNotBlank()) blocks += ReportDocumentBlock.Field(text(R.string.report_operator), report.operator.trim())
    if (report.policyVersion.isNotBlank() && !report.policyVersion.equals("Not recorded", ignoreCase = true)) {
        blocks += ReportDocumentBlock.Field(text(R.string.report_policy_version), report.policyVersion.trim())
    }
    blocks += ReportDocumentBlock.Heading(text(R.string.report_section_assessment))
    val analysis = AnalysisStore.load(context, report.inspectionId)
    blocks += if (analysis == null) {
        ReportDocumentBlock.Assessment(
            result = text(R.string.report_model_result_unavailable),
            detail = text(R.string.report_model_result_detail)
        )
    } else {
        val numbers = NumberFormat.getIntegerInstance(locale)
        val summaryText = if (analysis.totalDetections == 0) {
            text(R.string.report_model_result_none)
        } else {
            analysis.detectionCounts.entries.joinToString(" · ") { (label, count) ->
                val name = detectionLabelRes(label)?.let { text(it) } ?: text(R.string.result_class_other, label)
                "$name: ${numbers.format(count)}"
            }
        }
        val average = analysis.averageConfidence?.let { numbers.format(Math.round(it * 100)) + "%" } ?: "—"
        ReportDocumentBlock.Assessment(
            result = summaryText,
            detail = text(
                R.string.report_model_result_summary_detail,
                numbers.format(analysis.analyzedPhotoCount),
                average,
                numbers.format(analysis.lowConfidenceCount)
            )
        )
    }
    if (options.includeInspectionPhotos && availableCaptures.isNotEmpty()) {
        blocks += ReportDocumentBlock.Heading(text(R.string.report_section_evidence))
        blocks += ReportDocumentBlock.Field(text(R.string.report_images_captured), availableCaptures.size.toString())
        val latest = availableCaptures.last()
        val captureDate = SimpleDateFormat("${options.dateFormat} HH:mm", locale).format(Date(latest.capturedAtMillis))
        blocks += ReportDocumentBlock.Photo(latest, text(R.string.report_latest_image_caption, captureDate, availableCaptures.size))
    }
    if (report.remarks.isNotBlank()) {
        blocks += ReportDocumentBlock.Heading(text(R.string.report_remarks))
        blocks += ReportDocumentBlock.Paragraph(report.remarks.trim())
    }
    return ReportDocumentModel(
        reportId = report.id,
        reportNumber = report.reportNumber,
        title = text(R.string.report_document_title),
        subtitle = text(R.string.report_document_subtitle),
        blocks = blocks,
        pageSize = options.pageSize,
        dateFormat = options.dateFormat,
        pageFooter = text(R.string.report_footer),
        pageNumberFormat = text(R.string.report_page_number, "%1${'$'}s", "%2${'$'}s")
    )
}
