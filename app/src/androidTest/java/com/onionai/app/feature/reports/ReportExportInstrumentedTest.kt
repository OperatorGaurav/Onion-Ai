package com.onionai.app.feature.reports

import android.content.Context
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.os.Environment
import android.provider.MediaStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.onionai.app.core.database.CaptureRecord
import com.onionai.app.core.database.ReportRecord
import com.onionai.app.core.database.InspectionRecord
import com.onionai.app.OnionAIApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import kotlinx.coroutines.runBlocking

@RunWith(AndroidJUnit4::class)
class ReportExportInstrumentedTest {
    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun seedReportForVisualAcceptance() = runBlocking {
        val app = context.applicationContext as OnionAIApplication
        val now = System.currentTimeMillis()
        val inspectionId = "phase3-visual-inspection"
        val image = File(context.cacheDir, "phase3-visual-capture.jpg")
        Bitmap.createBitmap(640, 420, Bitmap.Config.ARGB_8888).also { bitmap ->
            Canvas(bitmap).apply {
                drawColor(Color.rgb(239, 205, 145))
                drawCircle(320f, 210f, 150f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(170, 67, 30) })
            }
            image.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bitmap.recycle()
        }
        app.appModule.startupPreferences.markIntroCompleted()
        val dao = app.appModule.database.inspectionDao()
        dao.insertInspection(InspectionRecord(inspectionId, now - 60_000L, "COMPLETED"))
        dao.insertCapture(CaptureRecord("phase3-visual-capture", inspectionId, image.absolutePath, now, 640, 420, 0))
        dao.ensureReportsForCompletedInspections()
    }

    @Test fun englishAndHindiDocumentsExportWithOptionalPhotosAndMultipleJpgPages() {
        val runId = System.currentTimeMillis()
        val source = File(context.cacheDir, "phase3-test-capture.jpg")
        Bitmap.createBitmap(320, 220, Bitmap.Config.ARGB_8888).also { bitmap ->
            Canvas(bitmap).drawColor(Color.rgb(200, 80, 30))
            source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bitmap.recycle()
        }
        val capture = CaptureRecord("cap-1", "inspection-1", source.absolutePath, 1_700_000_000_000L, 320, 220, 0)
        val report = ReportRecord("report-1", "inspection-1", "ON-1", 1_700_000_100_000L, lotId = "LOT-A", remarks = "Inspection evidence captured.")

        listOf("en", "hi").forEach { language ->
            val config = android.content.res.Configuration(context.resources.configuration).apply { setLocale(java.util.Locale.forLanguageTag(language)) }
            val localized = context.createConfigurationContext(config)
            val options = ReportExportOptions(report.id, language, ReportExportFormat.PDF, true)
            val withPhoto = buildReportDocument(localized, report, options, listOf(capture))
            assertTrue(withPhoto.blocks.any { it is ReportDocumentBlock.Photo })
            val pdf = ByteArrayOutputStream()
            ReportExporter.write(localized, withPhoto, ReportExportFormat.PDF, pdf)
            assertTrue(pdf.toByteArray().decodeToString().startsWith("%PDF"))
            val pdfFile = File(context.cacheDir, "report-photo-$language.pdf")
            pdfFile.writeBytes(pdf.toByteArray())
            assertPdfPagesAndContent(pdfFile, expectedPages = 1)
            savePdfForVisualReview("report-photo-$runId-$language.pdf", pdf.toByteArray())

            val docx = ByteArrayOutputStream()
            ReportExporter.write(localized, withPhoto, ReportExportFormat.DOCX, docx)
            val entries = ZipInputStream(ByteArrayInputStream(docx.toByteArray())).use { zip ->
                val found = linkedMapOf<String, ByteArray>()
                while (true) {
                    val entry = zip.nextEntry ?: break
                    found[entry.name] = zip.readBytes()
                }
                found
            }
            assertTrue(entries.containsKey("word/document.xml"))
            assertTrue(entries.containsKey("word/media/image1.jpg"))
            val xml = entries.getValue("word/document.xml").decodeToString()
            assertTrue(xml.contains("<w:tbl>"))
            if (language == "hi") {
                assertTrue(withPhoto.title.any { it in '\u0900'..'\u097f' })
                assertTrue(xml.any { it in '\u0900'..'\u097f' })
            }

            val withoutPhotos = buildReportDocument(localized, report, options.copy(includeInspectionPhotos = false), listOf(capture))
            assertFalse(withoutPhotos.blocks.any { it is ReportDocumentBlock.Photo })
            val noPhotoDocx = ByteArrayOutputStream()
            ReportExporter.write(localized, withoutPhotos, ReportExportFormat.DOCX, noPhotoDocx)
            val hasMedia = ZipInputStream(ByteArrayInputStream(noPhotoDocx.toByteArray())).use { zip ->
                var found = false
                while (true) { val entry = zip.nextEntry ?: break; if (entry.name.startsWith("word/media/")) found = true }
                found
            }
            assertFalse(hasMedia)
            val jpgPages = ReportExporter.renderJpgPages(localized, withPhoto)
            assertTrue("Expected one or two JPG pages", jpgPages.size in 1..2)
            assertTrue(jpgPages.all { it.width >= 1700 && it.height >= 2500 })
            jpgPages.forEach { it.recycle() }
        }
        source.delete()
    }

    @Test fun compactReportOmitsMissingFieldsAndBoundsLongTextToTwoNonblankPages() {
        val locale = context.createConfigurationContext(android.content.res.Configuration(context.resources.configuration).apply { setLocale(java.util.Locale.ENGLISH) })
        val timestamp = 1_700_000_100_000L
        val minimal = ReportRecord("report-minimal", "inspection-minimal", "OAI-00002", timestamp)
        val noPhoto = buildReportDocument(locale, minimal, ReportExportOptions(minimal.id, "en", ReportExportFormat.PDF, false), emptyList())
        assertFalse(noPhoto.blocks.filterIsInstance<ReportDocumentBlock.Field>().any { it.label == locale.getString(com.onionai.app.R.string.report_lot_batch) })
        assertFalse(noPhoto.blocks.filterIsInstance<ReportDocumentBlock.Field>().any { it.value.contains("Not recorded", ignoreCase = true) })
        assertFalse(noPhoto.blocks.any { it is ReportDocumentBlock.Photo })

        val runId = System.currentTimeMillis()
        val directory = File(context.cacheDir, "report-pdf-qa").apply { mkdirs() }
        val standard = File(directory, "normal-no-photo.pdf")
        standard.outputStream().use { ReportExporter.write(locale, noPhoto, ReportExportFormat.PDF, it) }
        assertPdfPagesAndContent(standard, expectedPages = 1)
        savePdfForVisualReview("report-normal-$runId.pdf", standard.readBytes())

        val longAssessment = noPhoto.copy(blocks = noPhoto.blocks.map { block ->
            if (block is ReportDocumentBlock.Assessment) block.copy(result = "Classification detail ".repeat(850)) else block
        })
        val longPdf = File(directory, "long-assessment.pdf")
        longPdf.outputStream().use { ReportExporter.write(locale, longAssessment, ReportExportFormat.PDF, it) }
        assertPdfPagesAndContent(longPdf, expectedPages = 2)
        savePdfForVisualReview("report-long-$runId.pdf", longPdf.readBytes())

        repeat(3) { index ->
            val repeated = File(directory, "consecutive-$index.pdf")
            repeated.outputStream().use { ReportExporter.write(locale, noPhoto, ReportExportFormat.PDF, it) }
            assertPdfPagesAndContent(repeated, expectedPages = 1)
        }
    }

    private fun savePdfForVisualReview(name: String, bytes: ByteArray) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/OnionAI-Report-QA")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create a temporary PDF for visual review")
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            ?: error("Could not write a temporary PDF for visual review")
    }

    private fun assertPdfPagesAndContent(file: File, expectedPages: Int) {
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        PdfRenderer(descriptor).use { renderer ->
            assertTrue("PDF must have 1 or 2 pages", renderer.pageCount in 1..2)
            assertEquals(expectedPages, renderer.pageCount)
            repeat(renderer.pageCount) { index ->
                renderer.openPage(index).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                    page.render(bitmap, null as Rect?, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    var bodyPixels = 0
                    for (y in 60 until page.height - 60 step 3) for (x in 30 until page.width - 30 step 3) {
                        val pixel = bitmap.getPixel(x, y)
                        if (android.graphics.Color.red(pixel) < 245 || android.graphics.Color.green(pixel) < 245 || android.graphics.Color.blue(pixel) < 245) bodyPixels++
                    }
                    assertTrue("Page ${index + 1} must contain report content", bodyPixels > 60)
                    bitmap.recycle()
                }
            }
        }
    }
}
