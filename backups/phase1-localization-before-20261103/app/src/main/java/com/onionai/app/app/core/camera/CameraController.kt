package com.onionai.app.core.camera

import android.graphics.Bitmap

/**
 * Interface for camera operations.
 * Implementation will be provided in Phase 3 (CameraX integration).
 * This stub establishes the contract between the Android UI layer and camera implementation.
 * Uses generic SurfaceProvider to avoid CameraX dependency in Phase 1.
 */
interface CameraController {
    /**
     * Starts the camera preview.
     * @param surfaceProvider Generic surface provider (PreviewView.SurfaceProvider in Phase 3)
     */
    fun startPreview(surfaceProvider: Any)

    /**
     * Stops the camera preview and releases resources.
     */
    fun stopPreview()

    /**
     * Captures a still image.
     * @param onImageCaptured Callback with captured Bitmap
     * @param onError Callback for capture errors
     */
    fun captureImage(
        onImageCaptured: (Bitmap) -> Unit,
        onError: (Throwable) -> Unit
    )

    /**
     * Sets the flash mode.
     * @param mode Flash mode: OFF, ON, AUTO, TORCH
     */
    fun setFlashMode(mode: FlashMode)

    /**
     * Gets the current flash mode.
     */
    fun getFlashMode(): FlashMode

    /**
     * Checks if camera is available and permissions granted.
     */
    fun isCameraReady(): Boolean

    /**
     * Releases all camera resources.
     */
    fun release()
}

enum class FlashMode {
    OFF,
    ON,
    AUTO,
    TORCH
}