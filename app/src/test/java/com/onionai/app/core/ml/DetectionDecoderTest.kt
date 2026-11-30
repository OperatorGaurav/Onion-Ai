package com.onionai.app.core.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionDecoderTest {

    private val classCount = 6

    /** Builds a channels-first [1, 10, n] output; each box = (cx, cy, w, h, classId, score) in 0..1. */
    private fun output(vararg boxes: FloatArray): Array<Array<FloatArray>> {
        val rows = Array(4 + classCount) { FloatArray(boxes.size) }
        boxes.forEachIndexed { i, b ->
            for (k in 0..3) rows[k][i] = b[k]
            rows[4 + b[4].toInt()][i] = b[5]
        }
        return arrayOf(rows)
    }

    @Test
    fun letterboxedBoxIsMappedBackToTheOriginalPhoto() {
        // 800x400 photo -> scale 0.52, resized 416x208, vertical padding 104 each side
        val letterbox = LetterboxInfo(800, 400, 416)
        // box in the middle of the model input, 104x104 model pixels = 0.25 x 0.25 of the input
        val result = DetectionDecoder.decode(output(floatArrayOf(0.5f, 0.5f, 0.25f, 0.25f, 3f, 0.9f)), classCount, letterbox)

        assertEquals(1, result.size)
        assertEquals(3, result[0].classId)
        assertEquals(0.9f, result[0].score, 1e-6f)
        val box = result[0].box
        assertEquals(0.375f, box[0], 1e-3f)
        assertEquals(0.25f, box[1], 1e-3f)
        assertEquals(0.625f, box[2], 1e-3f)
        assertEquals(0.75f, box[3], 1e-3f)
    }

    @Test
    fun lowConfidenceBoxesAreDropped() {
        val letterbox = LetterboxInfo(416, 416, 416)
        val result = DetectionDecoder.decode(output(floatArrayOf(0.5f, 0.5f, 0.2f, 0.2f, 2f, 0.1f)), classCount, letterbox)
        assertTrue(result.isEmpty())
    }

    @Test
    fun overlappingBoxesOfTheSameClassAreMerged() {
        val letterbox = LetterboxInfo(416, 416, 416)
        val result = DetectionDecoder.decode(
            output(
                floatArrayOf(0.50f, 0.50f, 0.30f, 0.30f, 4f, 0.90f),
                floatArrayOf(0.51f, 0.51f, 0.30f, 0.30f, 4f, 0.60f),
                floatArrayOf(0.20f, 0.20f, 0.10f, 0.10f, 5f, 0.70f)
            ),
            classCount,
            letterbox
        )
        assertEquals(2, result.size)
        assertEquals(4, result[0].classId)
        assertEquals(5, result[1].classId)
    }

    @Test
    fun pixelCoordinatesAreAlsoAccepted() {
        val letterbox = LetterboxInfo(416, 416, 416)
        // same box as normalized 0.5,0.5,0.25,0.25 but in pixels
        val result = DetectionDecoder.decode(output(floatArrayOf(208f, 208f, 104f, 104f, 3f, 0.8f)), classCount, letterbox)
        assertEquals(1, result.size)
        assertEquals(0.375f, result[0].box[0], 1e-3f)
        assertEquals(0.625f, result[0].box[2], 1e-3f)
    }
}
