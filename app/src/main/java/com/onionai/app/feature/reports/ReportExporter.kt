package com.onionai.app.feature.reports

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextUtils
import android.text.TextPaint
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ReportExportFormat { PDF, DOCX, JPG }

private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val PAGE_LEFT = 42
private const val PAGE_RIGHT = 553
private const val CONTENT_TOP = 76
private const val CONTENT_BOTTOM = 780
private const val CONTENT_WIDTH = PAGE_RIGHT - PAGE_LEFT
private const val FIELD_LABEL_WIDTH = 155
private const val MAX_REPORT_PAGES = 2
private const val MAX_PHOTO_HEIGHT = 188
private val forest = Color.rgb(7, 91, 50)
private val ruleGray = Color.rgb(218, 224, 219)

private sealed interface RenderBlock {
    data class Text(val text: String, val size: Float, val bold: Boolean, val color: Int = Color.DKGRAY) : RenderBlock
    data class Field(val label: String, val value: String) : RenderBlock
    data class Photo(val caption: String, val bitmap: Bitmap) : RenderBlock
}

private data class PositionedText(val text: String, val size: Float, val bold: Boolean, val top: Int, val height: Int, val fieldLabel: String? = null, val fieldValue: String? = null, val color: Int = Color.DKGRAY)
private data class PositionedPhoto(val caption: String, val bitmap: Bitmap, val top: Int, val width: Int, val height: Int)
private data class RenderPage(val texts: List<PositionedText>, val photos: List<PositionedPhoto>)

object ReportExporter {
    fun write(context: Context, model: ReportDocumentModel, format: ReportExportFormat, output: OutputStream) {
        when (format) {
            ReportExportFormat.PDF -> writePdf(context, model, output)
            ReportExportFormat.DOCX -> writeDocx(context, model, output)
            ReportExportFormat.JPG -> throw IllegalArgumentException("Use forEachJpgPage to write one image per report page")
        }
    }

    fun forEachJpgPage(context: Context, model: ReportDocumentModel, writePage: (pageNumber: Int, bitmap: Bitmap) -> Unit) {
        val pages = buildPages(context, model)
        try {
            pages.forEachIndexed { index, page ->
                val bitmap = Bitmap.createBitmap(PAGE_WIDTH * 3, PAGE_HEIGHT * 3, Bitmap.Config.ARGB_8888)
                try {
                    Canvas(bitmap).apply { scale(3f, 3f) }.let { drawPage(it, model, page, index + 1, pages.size) }
                    writePage(index + 1, bitmap)
                } finally { bitmap.recycle() }
            }
        } finally { pages.flatMap { it.photos }.map { it.bitmap }.distinct().forEach { it.recycle() } }
    }

    fun renderJpgPages(context: Context, model: ReportDocumentModel): List<Bitmap> {
        val pages = buildPages(context, model)
        return try { pages.mapIndexed { index, page ->
        Bitmap.createBitmap(PAGE_WIDTH * 3, PAGE_HEIGHT * 3, Bitmap.Config.ARGB_8888).also { bitmap ->
            Canvas(bitmap).apply { scale(3f, 3f) }.let { drawPage(it, model, page, index + 1, pages.size) }
        }
        } } finally { pages.flatMap { it.photos }.map { it.bitmap }.distinct().forEach { it.recycle() } }
    }

    private fun blocks(context: Context, model: ReportDocumentModel): List<RenderBlock> {
        val output = mutableListOf<RenderBlock>()
        output += RenderBlock.Text(model.title, 18f, true, forest)
        output += RenderBlock.Text(model.subtitle, 10f, false)
        model.blocks.forEach { block ->
            when (block) {
                is ReportDocumentBlock.Heading -> output += RenderBlock.Text(block.text, 13f, true, forest)
                is ReportDocumentBlock.Paragraph -> output += RenderBlock.Text(block.text, 10.5f, false)
                is ReportDocumentBlock.Field -> output += RenderBlock.Field(block.label, block.value)
                is ReportDocumentBlock.Assessment -> {
                    val emphasizeResult = block.result.length <= 100
                    output += RenderBlock.Text(block.result, if (emphasizeResult) 13f else 10.5f, emphasizeResult, if (emphasizeResult) forest else Color.DKGRAY)
                    output += RenderBlock.Text(block.detail, 9.5f, false)
                }
                is ReportDocumentBlock.Photo -> {
                    val source = decodePhoto(block.capture.filePath)
                    if (source == null) {
                        output += RenderBlock.Text(context.getString(com.onionai.app.R.string.report_photo_unavailable), 10f, false)
                    } else {
                        val rotated = rotate(source, block.capture.exifRotationDegrees)
                        if (rotated !== source) source.recycle()
                        output += RenderBlock.Photo(block.caption, rotated)
                    }
                }
            }
        }
        return output
    }

    private fun buildPages(context: Context, model: ReportDocumentModel): List<RenderPage> {
        val pages = mutableListOf<RenderPage>()
        var texts = mutableListOf<PositionedText>()
        var photos = mutableListOf<PositionedPhoto>()
        var y = CONTENT_TOP
        var truncated = false
        fun hasContent() = texts.isNotEmpty() || photos.isNotEmpty()
        fun finishPage(): Boolean {
            if (!hasContent()) return true
            if (pages.size >= MAX_REPORT_PAGES) { truncated = true; return false }
            pages += RenderPage(texts.toList(), photos.toList())
            texts = mutableListOf(); photos = mutableListOf(); y = CONTENT_TOP
            return true
        }
        fun contentBottom() = if (pages.size == MAX_REPORT_PAGES - 1) CONTENT_BOTTOM - 26 else CONTENT_BOTTOM
        fun moveToNextPage(): Boolean {
            if (pages.size >= MAX_REPORT_PAGES - 1) { truncated = true; return false }
            return if (hasContent()) finishPage() else pages.size < MAX_REPORT_PAGES
        }

        for (block in blocks(context, model)) {
            if (truncated) break
            when (block) {
                is RenderBlock.Text -> {
                    val layout = makeLayout(block.text, textPaint(block.size, block.bold), CONTENT_WIDTH)
                    var line = 0
                    while (line < layout.lineCount) {
                        val nextHeight = layout.getLineBottom(line) - layout.getLineTop(line)
                        if (contentBottom() - y < nextHeight && !moveToNextPage()) { truncated = true; break }
                        val first = line
                        var groupHeight = 0
                        while (line < layout.lineCount) {
                            val lineHeight = layout.getLineBottom(line) - layout.getLineTop(line)
                            if (groupHeight + lineHeight > contentBottom() - y && line > first) break
                            if (lineHeight > contentBottom() - y && line == first) { truncated = true; break }
                            groupHeight += lineHeight
                            line++
                        }
                        if (line == first) { truncated = true; break }
                        val start = layout.getLineStart(first)
                        val end = layout.getLineEnd(line - 1)
                        texts += PositionedText(block.text.substring(start, end).trimEnd(), block.size, block.bold, y, groupHeight, color = block.color)
                        y += groupHeight + if (block.bold) 9 else 5
                    }
                    y += if (block.bold) 4 else 0
                }
                is RenderBlock.Field -> {
                    val labelLayout = makeLayout(block.label, textPaint(9.3f, false), FIELD_LABEL_WIDTH)
                    val valueLayout = makeLayout(block.value, textPaint(10.2f, true), CONTENT_WIDTH - FIELD_LABEL_WIDTH - 12)
                    val height = maxOf(labelLayout.height, valueLayout.height)
                    if (height > CONTENT_BOTTOM - CONTENT_TOP - 30) {
                        val joined = "${block.label}: ${block.value}"
                        val layout = makeLayout(joined, textPaint(9.5f, false), CONTENT_WIDTH)
                        var line = 0
                        while (line < layout.lineCount && !truncated) {
                            val nextHeight = layout.getLineBottom(line) - layout.getLineTop(line)
                            if (contentBottom() - y < nextHeight && !moveToNextPage()) { truncated = true; break }
                            val first = line
                            var groupHeight = 0
                            while (line < layout.lineCount) {
                                val lineHeight = layout.getLineBottom(line) - layout.getLineTop(line)
                                if (groupHeight + lineHeight > contentBottom() - y && line > first) break
                                groupHeight += lineHeight; line++
                            }
                            val start = layout.getLineStart(first)
                            val end = layout.getLineEnd(line - 1)
                            texts += PositionedText(joined.substring(start, end).trimEnd(), 9.5f, false, y, groupHeight)
                            y += groupHeight + 5
                        }
                    } else {
                        if (y + height > contentBottom() && !moveToNextPage()) { truncated = true; break }
                        texts += PositionedText("", 10.2f, true, y, height, block.label, block.value)
                        y += height + 7
                    }
                }
                is RenderBlock.Photo -> {
                    val captionLayout = makeLayout(block.caption, textPaint(9.5f, true), CONTENT_WIDTH)
                    val maxImageHeight = minOf(MAX_PHOTO_HEIGHT, CONTENT_BOTTOM - CONTENT_TOP - captionLayout.height - 20)
                    val factor = minOf(CONTENT_WIDTH.toFloat() / block.bitmap.width, maxImageHeight.toFloat() / block.bitmap.height, 1f)
                    val imageW = (block.bitmap.width * factor).toInt().coerceAtLeast(1)
                    val imageH = (block.bitmap.height * factor).toInt().coerceAtLeast(1)
                    if (y + captionLayout.height + imageH + 18 > contentBottom() && !moveToNextPage()) { truncated = true; break }
                    texts += PositionedText(block.caption, 9.5f, true, y, captionLayout.height)
                    y += captionLayout.height + 6
                    photos += PositionedPhoto(block.caption, block.bitmap, y, imageW, imageH)
                    y += imageH + 10
                }
            }
        }
        if (hasContent()) {
            if (truncated) {
                val notice = context.getString(com.onionai.app.R.string.report_content_shortened)
                val noticeHeight = makeLayout(notice, textPaint(8f, false), CONTENT_WIDTH).height
                if (y + noticeHeight <= CONTENT_BOTTOM - 4) texts += PositionedText(notice, 8f, false, y + 2, noticeHeight)
            }
            pages += RenderPage(texts.toList(), photos.toList())
        }
        if (pages.isEmpty()) pages += RenderPage(listOf(PositionedText(model.title, 18f, true, CONTENT_TOP, 24)), emptyList())
        check(pages.size <= MAX_REPORT_PAGES) { "Inspection reports may not exceed two pages" }
        return pages
    }

    private fun textPaint(size: Float, bold: Boolean) = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textSize = size; color = Color.DKGRAY
        typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun makeLayout(text: String, paint: TextPaint, width: Int) = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false)
        .setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY)
        .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NORMAL).build()

    private fun drawPage(canvas: Canvas, model: ReportDocumentModel, page: RenderPage, pageNumber: Int, pageCount: Int) {
        canvas.drawColor(Color.WHITE)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = forest; textSize = 15f; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
        canvas.drawText("OnionAI", PAGE_LEFT.toFloat(), 39f, headerPaint)
        canvas.drawLine(PAGE_LEFT.toFloat(), 51f, PAGE_RIGHT.toFloat(), 51f, Paint().apply { color = forest; strokeWidth = 1.5f })
        page.texts.forEach { item ->
            val paint = textPaint(item.size, item.bold).apply { color = item.color }
            if (item.fieldLabel != null) {
                canvas.save(); canvas.translate(PAGE_LEFT.toFloat(), item.top.toFloat())
                makeLayout(item.fieldLabel, textPaint(9.3f, false).apply { color = Color.GRAY }, FIELD_LABEL_WIDTH).draw(canvas)
                canvas.translate((FIELD_LABEL_WIDTH + 12).toFloat(), 0f)
                makeLayout(item.fieldValue.orEmpty(), textPaint(10.2f, true), CONTENT_WIDTH - FIELD_LABEL_WIDTH - 12).draw(canvas)
                canvas.restore()
                canvas.drawLine(PAGE_LEFT.toFloat(), (item.top + item.height + 3).toFloat(), PAGE_RIGHT.toFloat(), (item.top + item.height + 3).toFloat(), Paint().apply { color = ruleGray; strokeWidth = .6f })
            } else makeLayout(item.text, paint, CONTENT_WIDTH).also { layout ->
                canvas.save(); canvas.translate(PAGE_LEFT.toFloat(), item.top.toFloat()); layout.draw(canvas); canvas.restore()
                if (item.bold && item.size == 13f) canvas.drawLine(PAGE_LEFT.toFloat(), (item.top + item.height + 3).toFloat(), PAGE_RIGHT.toFloat(), (item.top + item.height + 3).toFloat(), Paint().apply { color = ruleGray; strokeWidth = .8f })
            }
        }
        page.photos.forEach { image ->
            val left = PAGE_LEFT + (CONTENT_WIDTH - image.width) / 2
            canvas.drawBitmap(image.bitmap, null, RectF(left.toFloat(), image.top.toFloat(), (left + image.width).toFloat(), (image.top + image.height).toFloat()), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
        canvas.drawLine(PAGE_LEFT.toFloat(), 805f, PAGE_RIGHT.toFloat(), 805f, Paint().apply { color = Color.LTGRAY })
        val footer = if (pageCount > 1) {
            "${model.pageFooter} · ${model.pageNumberFormat.replace("%1${'$'}s", pageNumber.toString()).replace("%2${'$'}s", pageCount.toString())}"
        } else model.pageFooter
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 7.2f }
        val footerFit = TextUtils.ellipsize(footer, TextPaint(footerPaint), CONTENT_WIDTH.toFloat(), TextUtils.TruncateAt.END).toString()
        canvas.drawText(footerFit, PAGE_LEFT.toFloat(), 824f, footerPaint)
    }

    private fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        val angle = ((degrees % 360) + 360) % 360
        if (angle == 0) return bitmap
        val matrix = Matrix().apply { postRotate(angle.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun decodePhoto(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth / (sample * 2), bounds.outHeight / (sample * 2)) >= 1200) sample *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun writePdf(context: Context, model: ReportDocumentModel, output: OutputStream) {
        val pages = buildPages(context, model)
        check(pages.isNotEmpty() && pages.size <= MAX_REPORT_PAGES)
        val pdf = PdfDocument()
        try {
            pages.forEachIndexed { index, content ->
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create())
                drawPage(page.canvas, model, content, index + 1, pages.size)
                pdf.finishPage(page)
            }
            pdf.writeTo(output)
        } finally {
            pdf.close()
            pages.flatMap { it.photos }.map { it.bitmap }.distinct().forEach { it.recycle() }
        }
    }

    private fun writeDocx(context: Context, model: ReportDocumentModel, output: OutputStream) {
        val pages = buildPages(context, model)
        val photos = pages.flatMap { it.photos }.distinctBy { it.bitmap }.mapIndexed { index, photo ->
            val bytes = ByteArrayOutputStream().also { photo.bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }.toByteArray()
            Triple(photo.bitmap, "rIdPhoto${index + 1}", bytes)
        }
        val photoIds = photos.associate { it.first to it.second }
        val body = buildString {
            pages.forEachIndexed { pageIndex, page ->
                if (pageIndex > 0) append("<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>")
                page.texts.forEach { item ->
                    val bold = if (item.bold) "<w:rPr><w:b/></w:rPr>" else ""
                        if (item.fieldLabel != null) {
                            append("<w:tbl><w:tblPr><w:tblBorders><w:insideH w:val=\"single\" w:sz=\"4\"/><w:bottom w:val=\"single\" w:sz=\"4\"/></w:tblBorders></w:tblPr><w:tr>")
                            append("<w:tc><w:p><w:r><w:rPr><w:b/></w:rPr><w:t>${xml(item.fieldLabel)}</w:t></w:r></w:p></w:tc>")
                            append("<w:tc><w:p><w:r><w:t xml:space=\"preserve\">${xml(item.fieldValue.orEmpty())}</w:t></w:r></w:p></w:tc></w:tr></w:tbl>")
                        } else append("<w:p><w:r>$bold<w:t xml:space=\"preserve\">${xml(item.text)}</w:t></w:r></w:p>")
                }
                page.photos.forEach { image ->
                    val maxWidthEmu = 5_600_000L
                    val width = image.width * 12700L
                    val height = image.height * 12700L
                    val scale = minOf(1.0, maxWidthEmu.toDouble() / width)
                    append(imageDrawing(photoIds.getValue(image.bitmap), (width * scale).toLong(), (height * scale).toLong(), pageIndex * 1000 + page.photos.indexOf(image) + 1))
                }
                val footer = if (pages.size > 1) {
                    "${model.pageFooter} · ${model.pageNumberFormat.replace("%1${'$'}s", (pageIndex + 1).toString()).replace("%2${'$'}s", pages.size.toString())}"
                } else model.pageFooter
                append("<w:p><w:r><w:t>${xml(footer)}</w:t></w:r></w:p>")
            }
        }
        try {
            ZipOutputStream(output).use { zip ->
                entry(zip, "[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Default Extension="jpg" ContentType="image/jpeg"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>""")
                entry(zip, "_rels/.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>""")
                val imageRelationships = photos.mapIndexed { index, photo -> "<Relationship Id=\"${photo.second}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"media/image${index + 1}.jpg\"/>" }.joinToString("")
                entry(zip, "word/_rels/document.xml.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">$imageRelationships</Relationships>""")
                val sect = "<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1020\" w:right=\"1020\" w:bottom=\"1020\" w:left=\"1020\"/></w:sectPr>"
                entry(zip, "word/document.xml", """<?xml version="1.0" encoding="UTF-8"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"><w:body>$body$sect</w:body></w:document>""")
                photos.forEachIndexed { index, photo -> zip.putNextEntry(ZipEntry("word/media/image${index + 1}.jpg")); zip.write(photo.third); zip.closeEntry() }
            }
        } finally { pages.flatMap { it.photos }.map { it.bitmap }.distinct().forEach { it.recycle() } }
    }

    private fun imageDrawing(id: String, cx: Long, cy: Long, drawingId: Int) = """<w:p><w:r><w:drawing><wp:inline><wp:extent cx="$cx" cy="$cy"/><wp:docPr id="$drawingId" name="Inspection photo"/><a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture"><pic:pic><pic:nvPicPr><pic:cNvPr id="$drawingId" name="Inspection photo"/><pic:cNvPicPr/></pic:nvPicPr><pic:blipFill><a:blip r:embed="$id"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill><pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>"""

    private fun entry(zip: ZipOutputStream, name: String, content: String) { zip.putNextEntry(ZipEntry(name)); zip.write(content.toByteArray(Charsets.UTF_8)); zip.closeEntry() }
    private fun xml(value: String) = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
