package com.onionai.app.core.ml

import kotlin.math.max
import kotlin.math.min

/** One detected onion: box is [x1, y1, x2, y2], normalized 0..1 on the original photo. */
data class Detection(
    val box: FloatArray,
    val score: Float,
    val classId: Int
)

/**
 * How a photo was fitted into the square model input (letterbox: keep aspect ratio, pad the rest).
 * Used to map boxes from model space back to the original photo.
 */
data class LetterboxInfo(
    val originalWidth: Int,
    val originalHeight: Int,
    val inputSize: Int
) {
    val scale: Float = min(inputSize.toFloat() / originalWidth, inputSize.toFloat() / originalHeight)
    val resizedWidth: Int = max(1, Math.round(originalWidth * scale))
    val resizedHeight: Int = max(1, Math.round(originalHeight * scale))
    val padX: Float = (inputSize - resizedWidth) / 2f
    val padY: Float = (inputSize - resizedHeight) / 2f
}

/**
 * Pure Kotlin (no Android classes) so it can be unit tested on a computer.
 *
 * Understands the YOLOv8 "detect" output of Ultralytics: for every candidate box there are
 * 4 numbers (centre x, centre y, width, height) followed by one score per class.
 * The output tensor is [1, 4 + classCount, candidates] (channels first), but
 * [1, candidates, 4 + classCount] is accepted too.
 */
object DetectionDecoder {

    fun decode(
        output: Array<Array<FloatArray>>,
        classCount: Int,
        letterbox: LetterboxInfo,
        confidenceThreshold: Float = 0.25f,
        iouThreshold: Float = 0.45f,
        maxDetections: Int = 100
    ): List<Detection> {
        val rows = 4 + classCount
        val data = output[0]
        val channelsFirst = data.size == rows
        val candidates = if (channelsFirst) data[0].size else data.size
        require(channelsFirst || (data.isNotEmpty() && data[0].size == rows)) {
            "Unexpected model output shape: expected $rows values per box"
        }

        fun value(channel: Int, index: Int): Float =
            if (channelsFirst) data[channel][index] else data[index][channel]

        // Some exports give box coordinates in pixels, newer ones normalized to 0..1.
        var maxCoordinate = 0f
        for (i in 0 until candidates) {
            maxCoordinate = max(maxCoordinate, max(value(0, i), value(1, i)))
        }
        val coordinateDivisor = if (maxCoordinate > 2f) letterbox.inputSize.toFloat() else 1f

        val input = letterbox.inputSize.toFloat()
        val found = ArrayList<Detection>()
        for (i in 0 until candidates) {
            var bestClass = -1
            var bestScore = 0f
            for (c in 0 until classCount) {
                val score = value(4 + c, i)
                if (score > bestScore) {
                    bestScore = score
                    bestClass = c
                }
            }
            if (bestClass < 0 || bestScore < confidenceThreshold) continue

            val cx = value(0, i) / coordinateDivisor * input
            val cy = value(1, i) / coordinateDivisor * input
            val w = value(2, i) / coordinateDivisor * input
            val h = value(3, i) / coordinateDivisor * input

            // model space -> original photo (undo padding and scaling), then normalize 0..1
            val x1 = ((cx - w / 2f - letterbox.padX) / letterbox.scale / letterbox.originalWidth).coerceIn(0f, 1f)
            val y1 = ((cy - h / 2f - letterbox.padY) / letterbox.scale / letterbox.originalHeight).coerceIn(0f, 1f)
            val x2 = ((cx + w / 2f - letterbox.padX) / letterbox.scale / letterbox.originalWidth).coerceIn(0f, 1f)
            val y2 = ((cy + h / 2f - letterbox.padY) / letterbox.scale / letterbox.originalHeight).coerceIn(0f, 1f)
            if (x2 <= x1 || y2 <= y1) continue
            found += Detection(floatArrayOf(x1, y1, x2, y2), bestScore, bestClass)
        }
        return nonMaxSuppression(found, iouThreshold, maxDetections)
    }

    /** Keeps the strongest box and drops overlapping boxes of the same class. */
    fun nonMaxSuppression(
        detections: List<Detection>,
        iouThreshold: Float,
        maxDetections: Int
    ): List<Detection> {
        val kept = ArrayList<Detection>()
        for (candidate in detections.sortedByDescending { it.score }) {
            val overlaps = kept.any {
                it.classId == candidate.classId && iou(it.box, candidate.box) > iouThreshold
            }
            if (!overlaps) kept += candidate
            if (kept.size >= maxDetections) break
        }
        return kept
    }

    fun iou(a: FloatArray, b: FloatArray): Float {
        val interW = max(0f, min(a[2], b[2]) - max(a[0], b[0]))
        val interH = max(0f, min(a[3], b[3]) - max(a[1], b[1]))
        val inter = interW * interH
        val union = (a[2] - a[0]) * (a[3] - a[1]) + (b[2] - b[0]) * (b[3] - b[1]) - inter
        return if (union <= 0f) 0f else inter / union
    }
}
