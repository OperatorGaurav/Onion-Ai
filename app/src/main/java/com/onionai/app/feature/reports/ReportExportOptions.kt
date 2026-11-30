package com.onionai.app.feature.reports

import com.onionai.app.core.database.ReportRecord
import java.util.Locale

/** Temporary choices for one report export. Nothing in this model is written to Settings or Room. */
data class ReportExportOptions(
    val reportId: String,
    val language: String,
    val format: ReportExportFormat?,
    val includeInspectionPhotos: Boolean,
    val pageSize: String = "A4",
    val dateFormat: String = "dd/MM/yyyy"
)

fun defaultExportFormat(value: String): ReportExportFormat? = when (value.uppercase(Locale.ROOT)) {
    "PDF" -> ReportExportFormat.PDF
    "DOCX" -> ReportExportFormat.DOCX
    "JPG" -> ReportExportFormat.JPG
    else -> null // Ask Every Time
}

/** Resolves the per-export override against the saved report-language setting and app locale. */
fun resolveReportLanguage(choice: String, defaultLanguage: String, appLanguage: String): String {
    val selected = if (choice == "default") defaultLanguage else choice
    return when (selected) {
        "en", "hi" -> selected
        else -> if (appLanguage.lowercase(Locale.ROOT).startsWith("hi")) "hi" else "en"
    }
}

fun initialReportExportOptions(
    report: ReportRecord,
    defaultFormat: String,
    defaultLanguage: String,
    appLanguage: String,
    dateFormat: String
) = ReportExportOptions(
    reportId = report.id,
    language = resolveReportLanguage("default", defaultLanguage, appLanguage),
    format = defaultExportFormat(defaultFormat),
    includeInspectionPhotos = true,
    pageSize = "A4",
    dateFormat = dateFormat
)
