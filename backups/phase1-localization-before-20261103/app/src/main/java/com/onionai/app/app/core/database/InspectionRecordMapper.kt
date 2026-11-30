package com.onionai.app.core.database

import com.onionai.app.feature.scan.CapturedImage

fun CaptureRecord.toCapturedImage(): CapturedImage = CapturedImage(
    id = id,
    filePath = filePath,
    capturedAtMillis = capturedAtMillis,
    width = width,
    height = height,
    exifRotationDegrees = exifRotationDegrees
)
