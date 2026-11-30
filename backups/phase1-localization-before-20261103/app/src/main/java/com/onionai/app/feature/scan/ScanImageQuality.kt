package com.onionai.app.feature.scan

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Preliminary, uncalibrated image measurements. These values describe the whole RGB image and do not
 * determine whether an image is suitable for inference. Thresholds must be selected from benchmark data.
 */
internal data class PreliminaryImageQualityMetrics(
    /** Source JPEG/bitmap raster dimensions before sampling or EXIF display rotation. */
    val sourceWidthPx: Int,
    val sourceHeightPx: Int,
    /** Dimensions actually processed after bounded BitmapFactory sampling. */
    val sampledWidthPx: Int,
    val sampledHeightPx: Int,
    /** Mean linear-light Rec. 709 luminance, normalized to [0, 1]; an exposure-related scene measure. */
    val meanRelativeLuminance: Double,
    /** Population standard deviation of linear-light luminance, normalized to [0, 1]; global contrast measure. */
    val luminanceStandardDeviation: Double,
    /** Variance of the 4-neighbor Laplacian of 8-bit-equivalent luminance, in gray-level squared. */
    val laplacianVariance: Double
)

internal enum class ImageQualityIssue(val userMessage: String) {
    FILE_NOT_FOUND("The captured image file could not be found."),
    FILE_NOT_READABLE("The captured image file cannot be read."),
    EMPTY_FILE("The captured image file is empty."),
    UNSUPPORTED_OR_UNREADABLE("The file is not a supported, readable RGB image."),
    IMAGE_TOO_SMALL("The image is too small to calculate all preliminary metrics.")
}

internal sealed interface ImageQualityAssessmentResult {
    data class Available(val metrics: PreliminaryImageQualityMetrics) : ImageQualityAssessmentResult
    data class Unavailable(val issue: ImageQualityIssue) : ImageQualityAssessmentResult
}

/**
 * Decodes a bounded, downsampled RGB representation and calculates scene-wide metrics offline.
 * This component performs no pass/fail classification. Its metrics are preliminary and uncalibrated.
 */
internal fun assessSavedImageQuality(file: File): ImageQualityAssessmentResult {
    if (!file.exists()) return unavailable(ImageQualityIssue.FILE_NOT_FOUND)
    if (!file.isFile || !file.canRead()) return unavailable(ImageQualityIssue.FILE_NOT_READABLE)
    if (file.length() == 0L) return unavailable(ImageQualityIssue.EMPTY_FILE)

    try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return unavailable(ImageQualityIssue.UNSUPPORTED_OR_UNREADABLE)
        }

        val sampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight)
        val bitmap = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: return unavailable(ImageQualityIssue.UNSUPPORTED_OR_UNREADABLE)

        return try {
            if (bitmap.width < 3 || bitmap.height < 3) {
                unavailable(ImageQualityIssue.IMAGE_TOO_SMALL)
            } else {
                ImageQualityAssessmentResult.Available(
                    calculateMetrics(bounds.outWidth, bounds.outHeight, bitmap)
                )
            }
        } finally {
            bitmap.recycle()
        }
    } catch (_: SecurityException) {
        return unavailable(ImageQualityIssue.FILE_NOT_READABLE)
    } catch (_: IllegalArgumentException) {
        return unavailable(ImageQualityIssue.UNSUPPORTED_OR_UNREADABLE)
    } catch (_: RuntimeException) {
        return unavailable(ImageQualityIssue.UNSUPPORTED_OR_UNREADABLE)
    }
}

private fun sampleSizeFor(width: Int, height: Int): Int {
    var sampleSize = 1
    while (max(width / sampleSize, height / sampleSize) > MAX_SAMPLED_SIDE_PX) {
        sampleSize *= 2
    }
    return sampleSize
}

private fun calculateMetrics(
    sourceWidth: Int,
    sourceHeight: Int,
    bitmap: Bitmap
): PreliminaryImageQualityMetrics {
    val width = bitmap.width
    val height = bitmap.height
    val colors = IntArray(width * height)
    bitmap.getPixels(colors, 0, width, 0, 0, width, height)

    // One bounded luminance buffer lets both global statistics and the Laplacian use the same pixels.
    val luminance = FloatArray(colors.size)
    var sum = 0.0
    var sumSquared = 0.0
    for (index in colors.indices) {
        val color = colors[index]
        val value = (
            REC709_RED * LINEAR_SRGB[(color shr 16) and 0xff] +
                REC709_GREEN * LINEAR_SRGB[(color shr 8) and 0xff] +
                REC709_BLUE * LINEAR_SRGB[color and 0xff]
            ).toFloat()
        luminance[index] = value
        sum += value
        sumSquared += value * value
    }

    val pixelCount = luminance.size.toDouble()
    val mean = sum / pixelCount
    val contrastVariance = max(0.0, sumSquared / pixelCount - mean * mean)

    var laplacianSum = 0.0
    var laplacianSquaredSum = 0.0
    var laplacianCount = 0
    for (y in 1 until height - 1) {
        val row = y * width
        for (x in 1 until width - 1) {
            val index = row + x
            val laplacian = (
                luminance[index - 1] + luminance[index + 1] +
                    luminance[index - width] + luminance[index + width] -
                    4.0 * luminance[index]
                ) * 255.0
            laplacianSum += laplacian
            laplacianSquaredSum += laplacian * laplacian
            laplacianCount++
        }
    }
    val laplacianMean = laplacianSum / laplacianCount
    val laplacianVariance = max(0.0, laplacianSquaredSum / laplacianCount - laplacianMean * laplacianMean)

    return PreliminaryImageQualityMetrics(
        sourceWidthPx = sourceWidth,
        sourceHeightPx = sourceHeight,
        sampledWidthPx = width,
        sampledHeightPx = height,
        meanRelativeLuminance = mean,
        luminanceStandardDeviation = sqrt(contrastVariance),
        laplacianVariance = laplacianVariance
    )
}

private fun unavailable(issue: ImageQualityIssue) = ImageQualityAssessmentResult.Unavailable(issue)

private const val MAX_SAMPLED_SIDE_PX = 512
private const val REC709_RED = 0.2126
private const val REC709_GREEN = 0.7152
private const val REC709_BLUE = 0.0722

/** Lookup table converts 8-bit sRGB values to linear-light values. */
private val LINEAR_SRGB = DoubleArray(256) { channel ->
    val srgb = channel / 255.0
    if (srgb <= 0.04045) srgb / 12.92 else Math.pow((srgb + 0.055) / 1.055, 2.4)
}
