package com.onionai.app.feature.scan

import android.graphics.Bitmap
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanImageQualityAssessmentTest {
    @Test
    fun readableImageReportsSourceDimensionsAndUsesBoundedSample() {
        val file = writePng(640, 480) { _, _ -> gray(128) }
        try {
            val metrics = availableMetrics(file)
            assertEquals(640, metrics.sourceWidthPx)
            assertEquals(480, metrics.sourceHeightPx)
            assertTrue(maxOf(metrics.sampledWidthPx, metrics.sampledHeightPx) <= 512)
            assertTrue(metrics.meanRelativeLuminance in 0.0..1.0)
            assertTrue(metrics.luminanceStandardDeviation.isFinite())
            assertTrue(metrics.laplacianVariance.isFinite())
        } finally {
            file.delete()
        }
    }

    @Test
    fun missingEmptyAndCorruptImagesReturnExplicitFailuresWithoutMeasurements() {
        val cacheDir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val missing = File(cacheDir, "missing-${UUID.randomUUID()}.png")
        val empty = File.createTempFile("onionai-empty-", ".png", cacheDir)
        val corrupt = File.createTempFile("onionai-corrupt-", ".png", cacheDir)
        corrupt.writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        try {
            assertUnavailable(missing, ImageQualityIssue.FILE_NOT_FOUND)
            assertUnavailable(empty, ImageQualityIssue.EMPTY_FILE)
            assertUnavailable(corrupt, ImageQualityIssue.UNSUPPORTED_OR_UNREADABLE)
        } finally {
            empty.delete()
            corrupt.delete()
        }
    }

    @Test
    fun smallReadableImageReportsWhyAllMetricsCannotBeCalculated() {
        val file = writePng(2, 2) { _, _ -> gray(100) }
        try {
            assertUnavailable(file, ImageQualityIssue.IMAGE_TOO_SMALL)
        } finally {
            file.delete()
        }
    }

    @Test
    fun brighterFixtureHasHigherMeanRelativeLuminance() {
        val dim = writePng(64, 64) { _, _ -> gray(32) }
        val bright = writePng(64, 64) { _, _ -> gray(220) }
        try {
            assertTrue(availableMetrics(bright).meanRelativeLuminance > availableMetrics(dim).meanRelativeLuminance)
        } finally {
            dim.delete()
            bright.delete()
        }
    }

    @Test
    fun checkerboardHasMoreGlobalLuminanceContrastThanUniformFixture() {
        val uniform = writePng(64, 64) { _, _ -> gray(128) }
        val checkerboard = writePng(64, 64) { x, y -> gray(if ((x / 8 + y / 8) % 2 == 0) 0 else 255) }
        try {
            assertTrue(
                availableMetrics(checkerboard).luminanceStandardDeviation >
                    availableMetrics(uniform).luminanceStandardDeviation
            )
        } finally {
            uniform.delete()
            checkerboard.delete()
        }
    }

    @Test
    fun sharpEdgeFixtureHasHigherLaplacianVarianceThanBlurredVersion() {
        val sharpPixels = IntArray(80 * 80) { index ->
            val x = index % 80
            val y = index / 80
            if (x in 24..55 && y in 24..55) gray(255) else gray(0)
        }
        val blurredPixels = boxBlur(sharpPixels, 80, 80, radius = 4)
        val sharp = writePng(80, 80) { x, y -> sharpPixels[y * 80 + x] }
        val blurred = writePng(80, 80) { x, y -> blurredPixels[y * 80 + x] }
        try {
            assertTrue(
                availableMetrics(sharp).laplacianVariance >
                    availableMetrics(blurred).laplacianVariance
            )
        } finally {
            sharp.delete()
            blurred.delete()
        }
    }

    private fun availableMetrics(file: File): PreliminaryImageQualityMetrics =
        when (val result = assessSavedImageQuality(file)) {
            is ImageQualityAssessmentResult.Available -> result.metrics
            is ImageQualityAssessmentResult.Unavailable -> throw AssertionError(
                "Expected metrics for ${file.name}, got ${result.issue}"
            )
        }

    private fun assertUnavailable(file: File, expected: ImageQualityIssue) {
        val result = assessSavedImageQuality(file)
        assertTrue("Expected an explicit unavailable result", result is ImageQualityAssessmentResult.Unavailable)
        assertEquals(expected, (result as ImageQualityAssessmentResult.Unavailable).issue)
        assertFalse("Unavailable results must not expose fabricated measurements", result is ImageQualityAssessmentResult.Available)
    }

    private fun writePng(width: Int, height: Int, pixel: (Int, Int) -> Int): File {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height) { index -> pixel(index % width, index / width) }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        val file = File.createTempFile(
            "onionai-quality-",
            ".png",
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        )
        try {
            FileOutputStream(file).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
            }
        } finally {
            bitmap.recycle()
        }
        return file
    }

    private fun boxBlur(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray =
        IntArray(pixels.size) { index ->
            val x = index % width
            val y = index / width
            var sum = 0
            var count = 0
            for (dy in -radius..radius) {
                for (dx in -radius..radius) {
                    val sourceX = (x + dx).coerceIn(0, width - 1)
                    val sourceY = (y + dy).coerceIn(0, height - 1)
                    sum += pixels[sourceY * width + sourceX] and 0xff
                    count++
                }
            }
            gray(sum / count)
        }

    private fun gray(value: Int): Int =
        (0xff shl 24) or (value shl 16) or (value shl 8) or value
}
