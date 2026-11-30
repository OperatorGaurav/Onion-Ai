package com.onionai.app.feature.reports

import com.onionai.app.core.database.ReportRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReportExportOptionsTest {
    private val report = ReportRecord("report-1", "inspection-1", "ON-1", 100L)

    @Test fun askEveryTimeDoesNotPreselectAFormat() {
        assertNull(defaultExportFormat("ask"))
    }

    @Test fun savedFormatsAreInitialChoicesOnly() {
        assertEquals(ReportExportFormat.PDF, defaultExportFormat("PDF"))
        assertEquals(ReportExportFormat.DOCX, defaultExportFormat("DOCX"))
        assertEquals(ReportExportFormat.JPG, defaultExportFormat("JPG"))
        val options = initialReportExportOptions(report, "DOCX", "app", "en", "dd/MM/yyyy")
        assertEquals(ReportExportFormat.DOCX, options.format)
        assertEquals("A4", options.pageSize)
    }

    @Test fun followAppLanguageResolvesPerReportWithoutMutatingAppLocale() {
        val appLanguage = "en"
        assertEquals("en", resolveReportLanguage("default", "app", appLanguage))
        assertEquals("hi", resolveReportLanguage("hi", "app", appLanguage))
        assertEquals("en", appLanguage)
        assertEquals("hi", resolveReportLanguage("default", "app", "hi"))
        assertEquals("en", resolveReportLanguage("en", "hi", "hi"))
    }

    @Test fun explicitDefaultReportLanguageIsIndependentFromAppLanguage() {
        assertEquals("hi", resolveReportLanguage("default", "hi", "en"))
        assertEquals("en", resolveReportLanguage("default", "en", "hi"))
    }
}
