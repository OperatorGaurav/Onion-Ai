package com.onionai.app.feature.scan

import android.graphics.Bitmap
import android.media.ExifInterface
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ScanImageOrientationTest {
    @Test
    fun portraitJpegWithoutExifRotationKeepsPortraitReviewOrientation() {
        val file = createJpeg(320, 480, ExifInterface.ORIENTATION_NORMAL)
        try {
            val metadata = readSavedImageMetadata(file)!!
            assertEquals(320, metadata.width)
            assertEquals(480, metadata.height)
            assertEquals(0, metadata.exifRotationDegrees)

            val reviewBitmap = decodeReviewImage(file)!!
            assertEquals(320, reviewBitmap.width)
            assertEquals(480, reviewBitmap.height)
            reviewBitmap.recycle()
        } finally {
            file.delete()
        }
    }

    @Test
    fun landscapeJpegWithoutExifRotationKeepsLandscapeReviewOrientation() {
        val file = createJpeg(480, 320, ExifInterface.ORIENTATION_NORMAL)
        try {
            val metadata = readSavedImageMetadata(file)!!
            assertEquals(480, metadata.width)
            assertEquals(320, metadata.height)
            assertEquals(0, metadata.exifRotationDegrees)

            val reviewBitmap = decodeReviewImage(file)!!
            assertEquals(480, reviewBitmap.width)
            assertEquals(320, reviewBitmap.height)
            reviewBitmap.recycle()
        } finally {
            file.delete()
        }
    }

    @Test
    fun rotatedLandscapeJpegRecordsExifRotationAndReviewDecodesUprightWithoutChangingFile() {
        val file = createJpeg(480, 320, ExifInterface.ORIENTATION_ROTATE_90)
        try {
            val originalBytes = file.readBytes()
            val metadata = readSavedImageMetadata(file)!!
            assertEquals(480, metadata.width)
            assertEquals(320, metadata.height)
            assertEquals(90, metadata.exifRotationDegrees)

            val reviewBitmap = decodeReviewImage(file)
            assertNotNull(reviewBitmap)
            assertEquals(320, reviewBitmap!!.width)
            assertEquals(480, reviewBitmap.height)
            reviewBitmap.recycle()
            assertArrayEquals("Review decoding must not rewrite the captured JPEG", originalBytes, file.readBytes())
        } finally {
            file.delete()
        }
    }

    private fun createJpeg(width: Int, height: Int, orientation: Int): File {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("onionai-orientation-", ".jpg", context.cacheDir)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            FileOutputStream(file).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, output)
            }
        } finally {
            bitmap.recycle()
        }
        ExifInterface(file.absolutePath).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            saveAttributes()
        }
        return file
    }
}
