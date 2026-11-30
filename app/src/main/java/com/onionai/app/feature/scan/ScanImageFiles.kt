package com.onionai.app.feature.scan

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.File
import java.io.IOException

/** JPEG raster dimensions and the clockwise rotation specified by its EXIF orientation. */
internal data class SavedImageMetadata(
    val width: Int,
    val height: Int,
    val exifRotationDegrees: Int
)

internal fun readSavedImageMetadata(file: File): SavedImageMetadata? {
    if (!file.isFile || file.length() == 0L) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    return try {
        val exif = ExifInterface(file.absolutePath)
        SavedImageMetadata(
            width = bounds.outWidth,
            height = bounds.outHeight,
            exifRotationDegrees = exif.rotationDegrees()
        )
    } catch (_: IOException) {
        null
    }
}

internal fun decodeReviewImage(file: File): Bitmap? {
    val metadata = readSavedImageMetadata(file) ?: return null
    val sampleSize = maxOf(1, maxOf(metadata.width, metadata.height) / 1000)
    val bitmap = BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = sampleSize }
    ) ?: return null

    if (metadata.exifRotationDegrees == 0) return bitmap
    val rotated = Bitmap.createBitmap(
        bitmap,
        0,
        0,
        bitmap.width,
        bitmap.height,
        Matrix().apply { postRotate(metadata.exifRotationDegrees.toFloat()) },
        true
    )
    if (rotated !== bitmap) bitmap.recycle()
    return rotated
}

private fun ExifInterface.rotationDegrees(): Int = when (
    getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
) {
    ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> 90
    ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
    ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> 270
    else -> 0
}
