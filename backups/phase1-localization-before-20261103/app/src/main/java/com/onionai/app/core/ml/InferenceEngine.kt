package com.onionai.app.core.ml

import android.graphics.Bitmap
import android.util.Size

/**
 * Interface for on-device AI inference.
 * Implementation will be provided in Phase 5b (Mobile AI Integration).
 * This stub establishes the contract between the Android UI layer and ML inference runtime.
 * 
 * The interface is designed to be runtime-agnostic (ONNX Runtime, LiteRT/TFLite, etc.)
 * Runtime selection will be based on measured benchmarks when the model exists.
 */
interface InferenceEngine {
    /**
     * Runs inference on the input image.
     * @param inputImage Preprocessed input image (already resized/normalized per model spec)
     * @return ModelOutput containing raw detection results
     */
    fun analyze(inputImage: Bitmap): ModelOutput

    /**
     * Warms up the model (loads into memory, runs dummy inference).
     * Should be called during app startup or before first inference.
     */
    fun warmup()

    /**
     * Releases model resources and runtime.
     */
    fun release()

    /**
     * Gets model metadata (version, input spec, classes, etc.)
     */
    fun getModelMetadata(): ModelMetadata

    /**
     * Gets the input specification required by the model.
     */
    fun getInputSpec(): InputSpec
}

/**
 * Raw model output - contains only what the model directly produces.
 * Post-processing (measurements, calibration, uncertainty) happens separately
 * in the image pipeline (mobile/core/image) to keep the AI contract stable.
 */
data class ModelOutput(
    val boxes: List<FloatArray>,      // [x1, y1, x2, y2] normalized 0-1 per detection
    val masks: List<Bitmap>?,         // Segmentation masks (same order as boxes), nullable
    val scores: List<Float>,          // Confidence per detection
    val classIds: List<Int>,          // Class index per detection
    val classNames: List<String>      // ["onion", "sprout", "rot", "damage", "skin_defect"]
)

/**
 * Model input specification for preprocessing.
 */
data class InputSpec(
    val inputSize: Size,              // Required input dimensions (e.g., 640x640)
    val mean: FloatArray,             // Normalization mean (e.g., ImageNet)
    val std: FloatArray,              // Normalization std (e.g., ImageNet)
    val letterbox: Boolean            // Whether to letterbox/pad or stretch
)

/**
 * Model metadata for versioning and compatibility.
 */
data class ModelMetadata(
    val modelVersion: String,         // e.g., "yolo11n-seg-onion-v1"
    val inputSize: Size,              // Expected input size
    val classes: List<String>,        // Class names in order
    val isSegmentation: Boolean,      // True for instance segmentation models
    val runtime: String               // "ONNX", "LiteRT", etc.
)