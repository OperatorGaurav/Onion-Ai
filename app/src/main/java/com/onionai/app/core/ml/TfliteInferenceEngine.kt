package com.onionai.app.core.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.util.Size
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * Runs the YOLOv8n onion model (assets/onion_model.tflite) on the phone.
 * Model facts (from the exported file): input 416x416 RGB float 0..1,
 * output = 4 box numbers + 6 class scores for each of 3549 candidate boxes.
 *
 * analyze() blocks, so call it from a background thread (the ViewModel does).
 */
class TfliteInferenceEngine(
    context: Context,
    private val modelAssetName: String = DEFAULT_MODEL_ASSET,
    private val classNames: List<String> = DEFAULT_CLASS_NAMES,
    private val confidenceThreshold: Float = 0.25f,
    private val iouThreshold: Float = 0.45f
) : InferenceEngine {

    private val appContext = context.applicationContext
    private var interpreter: Interpreter? = null
    private var inputSize = DEFAULT_INPUT_SIZE
    private var inputChannelsFirst = true

    @Synchronized
    private fun ensureLoaded(): Interpreter {
        interpreter?.let { return it }
        val options = Interpreter.Options().apply { setNumThreads(4) }
        val created = Interpreter(loadModelFile(), options)
        val inputShape = created.getInputTensor(0).shape() // [1,3,H,W] or [1,H,W,3]
        inputChannelsFirst = inputShape.size == 4 && inputShape[1] == 3
        inputSize = if (inputChannelsFirst) inputShape[2] else inputShape[1]
        interpreter = created
        return created
    }

    private fun loadModelFile(): MappedByteBuffer =
        appContext.assets.openFd(modelAssetName).use { fd ->
            FileInputStream(fd.fileDescriptor).channel.use { channel ->
                channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
            }
        }

    @Synchronized
    override fun analyze(inputImage: Bitmap): ModelOutput {
        val model = ensureLoaded()
        val letterbox = LetterboxInfo(inputImage.width, inputImage.height, inputSize)
        val input = buildInput(inputImage, letterbox)

        val outShape = model.getOutputTensor(0).shape() // [1,10,3549] (or [1,3549,10])
        val output = Array(1) { Array(outShape[1]) { FloatArray(outShape[2]) } }
        model.run(input, output)

        val detections = DetectionDecoder.decode(
            output = output,
            classCount = classNames.size,
            letterbox = letterbox,
            confidenceThreshold = confidenceThreshold,
            iouThreshold = iouThreshold
        )
        return ModelOutput(
            boxes = detections.map { it.box },
            masks = null,
            scores = detections.map { it.score },
            classIds = detections.map { it.classId },
            classNames = detections.map { detection ->
                classNames.getOrElse(detection.classId) { "class_${detection.classId}" }
            }
        )
    }

    /** Fits the photo into a square (grey padding), then writes RGB values 0..1 for the model. */
    private fun buildInput(source: Bitmap, letterbox: LetterboxInfo): ByteBuffer {
        val size = inputSize
        val square = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(square)
        canvas.drawColor(Color.rgb(114, 114, 114))
        val left = letterbox.padX.toInt()
        val top = letterbox.padY.toInt()
        canvas.drawBitmap(
            source,
            null,
            Rect(left, top, left + letterbox.resizedWidth, top + letterbox.resizedHeight),
            Paint(Paint.FILTER_BITMAP_FLAG)
        )
        val pixels = IntArray(size * size)
        square.getPixels(pixels, 0, size, 0, 0, size, size)
        square.recycle()

        val buffer = ByteBuffer.allocateDirect(4 * 3 * size * size).order(ByteOrder.nativeOrder())
        val floats = buffer.asFloatBuffer()
        if (inputChannelsFirst) {
            for (channel in 0 until 3) {
                val shift = 16 - 8 * channel // R=16, G=8, B=0
                for (p in pixels) floats.put(((p shr shift) and 0xFF) / 255f)
            }
        } else {
            for (p in pixels) {
                floats.put(((p shr 16) and 0xFF) / 255f)
                floats.put(((p shr 8) and 0xFF) / 255f)
                floats.put((p and 0xFF) / 255f)
            }
        }
        buffer.rewind()
        return buffer
    }

    override fun warmup() {
        ensureLoaded()
    }

    @Synchronized
    override fun release() {
        interpreter?.close()
        interpreter = null
    }

    override fun getModelMetadata(): ModelMetadata =
        ModelMetadata(
            modelVersion = "yolov8n-onion-v3-50epochs",
            inputSize = Size(inputSize, inputSize),
            classes = classNames,
            isSegmentation = false,
            runtime = "LiteRT"
        )

    override fun getInputSpec(): InputSpec =
        InputSpec(
            inputSize = Size(inputSize, inputSize),
            mean = floatArrayOf(0f, 0f, 0f),
            std = floatArrayOf(1f, 1f, 1f),
            letterbox = true
        )

    companion object {
        const val DEFAULT_MODEL_ASSET = "onion_model.tflite"
        const val DEFAULT_INPUT_SIZE = 416

        /** Same order as the training data.yaml. "0" and "1" are unnamed classes in the dataset. */
        val DEFAULT_CLASS_NAMES = listOf("0", "1", "damaged", "healthy", "rotten", "sprouted")
    }
}
