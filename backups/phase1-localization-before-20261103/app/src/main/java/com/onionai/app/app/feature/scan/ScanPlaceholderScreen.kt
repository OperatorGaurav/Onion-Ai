@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.onionai.app.feature.scan

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.onionai.app.ui.theme.onionAIColorScheme
import com.onionai.app.ui.theme.OnionAITheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

@Composable
fun ScanPlaceholderScreen(
    viewModel: ScanViewModel,
    modifier: Modifier = Modifier,
    onInspectionClosed: () -> Unit = {},
    previewMode: Boolean = false
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    var permissionGranted by rememberSaveable {
        mutableStateOf(previewMode || (
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        ))
    }
    var permissionRequestAttempted by rememberSaveable { mutableStateOf(false) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var showPermissionRationale by rememberSaveable { mutableStateOf(false) }
    var openSettingsForPermission by rememberSaveable { mutableStateOf(false) }
    var previewError by remember { mutableStateOf<String?>(null) }
    var previewReady by remember { mutableStateOf(false) }
    var previewRetryKey by remember { mutableIntStateOf(0) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var flashAvailable by remember { mutableStateOf(false) }
    var flashEnabled by rememberSaveable { mutableStateOf(false) }
    var captureInProgress by remember { mutableStateOf(false) }
    var captureMessage by remember { mutableStateOf<String?>(null) }
    var reviewing by remember { mutableStateOf<CapturedImage?>(null) }
    var reviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var reviewImageLoading by remember { mutableStateOf(false) }
    var reviewQualityResult by remember { mutableStateOf<ImageQualityAssessmentResult?>(null) }
    var showAbandonConfirmation by rememberSaveable { mutableStateOf(false) }
    var statusUpdateInProgress by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        permissionDenied = !granted
        if (granted) {
            showPermissionRationale = false
            openSettingsForPermission = false
            previewError = null
            previewReady = false
        } else {
            val shouldExplain = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
            } == true
            showPermissionRationale = shouldExplain
            openSettingsForPermission = !shouldExplain
        }
    }

    LaunchedEffect(viewModel.isInspectionLoaded, viewModel.inspectionStatus) {
        if (previewMode) return@LaunchedEffect
        if (!viewModel.isInspectionInProgress) return@LaunchedEffect
        if (!permissionGranted) {
            when {
                activity == null -> permissionDenied = true
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA) ->
                    showPermissionRationale = true
                !permissionRequestAttempted -> {
                    permissionRequestAttempted = true
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                }
                else -> openSettingsForPermission = true
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        if (previewMode) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val isGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                permissionGranted = isGranted
                if (isGranted) {
                    permissionDenied = false
                    showPermissionRationale = false
                    openSettingsForPermission = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(reviewing?.filePath) {
        val filePath = reviewing?.filePath
        reviewBitmap = null
        reviewQualityResult = null
        reviewImageLoading = filePath != null
        if (filePath != null) {
            try {
                reviewBitmap = withContext(Dispatchers.IO) {
                    decodeReviewImage(File(filePath))
                }
            } finally {
                reviewImageLoading = false
            }
            reviewQualityResult = withContext(Dispatchers.IO) {
                assessSavedImageQuality(File(filePath))
            }
        }
    }

    LaunchedEffect(viewModel.sessionId) {
        viewModel.observeInspection().collect(viewModel::updateInspection)
    }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TopAppBar(
            title = { Text("Scan", fontWeight = FontWeight.Bold) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = onionAIColorScheme().primaryContainer
            )
        )

        if (viewModel.isInspectionInProgress) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showAbandonConfirmation = true },
                    enabled = !statusUpdateInProgress,
                    modifier = Modifier.weight(1f).testTag("abandon_inspection")
                ) { Text("Abandon Inspection") }
                Button(
                    onClick = {
                        coroutineScope.launch {
                            statusUpdateInProgress = true
                            val completed = viewModel.completeInspection()
                            statusUpdateInProgress = false
                            if (completed) onInspectionClosed()
                        }
                    },
                    enabled = !statusUpdateInProgress,
                    modifier = Modifier.weight(1f).testTag("finish_inspection")
                ) { Text(if (statusUpdateInProgress) "Saving…" else "Finish Inspection") }
            }
            viewModel.statusErrorMessage?.let { message ->
                Text(message, color = onionAIColorScheme().error)
            }
        }

        if (!viewModel.isInspectionLoaded) {
            Text("Loading inspection…", color = onionAIColorScheme().onSurfaceVariant)
        } else if (viewModel.inspectionMissing) {
            Text(
                "This inspection is unavailable. Return to History and select a saved inspection.",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = onionAIColorScheme().error
            )
        } else if (viewModel.isInspectionReadOnly) {
            val statusLabel = viewModel.inspectionStatus.orEmpty()
                .lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase)
            Text("$statusLabel · read-only review", color = onionAIColorScheme().onSurfaceVariant)
            Text(
                "${viewModel.captures.size} capture(s) saved for this inspection",
                modifier = Modifier.fillMaxWidth().testTag("capture_count"),
                textAlign = TextAlign.Center,
                color = onionAIColorScheme().onSurfaceVariant
            )
            if (viewModel.captures.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(viewModel.captures, key = { _, item -> item.id }) { index, item ->
                        OutlinedButton(onClick = { reviewing = item }) {
                            Text("Review ${index + 1} · ${item.width}×${item.height}")
                        }
                    }
                }
            }
        } else if (permissionGranted) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(onionAIColorScheme().surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                if (previewMode) {
                    CameraSurfacePlaceholder(Modifier.fillMaxSize())
                } else {
                    CameraPreview(
                        lifecycleOwner = lifecycleOwner,
                        retryKey = previewRetryKey,
                        modifier = Modifier.fillMaxSize(),
                        onPreviewReady = { useCase, hasFlash ->
                            previewError = null
                            imageCapture = useCase
                            flashAvailable = hasFlash
                            previewReady = true
                        },
                        onPreviewError = {
                            previewReady = false
                            imageCapture = null
                            previewError = it
                        }
                    )
                }
                previewError?.let { message ->
                    Card(modifier = Modifier.padding(20.dp)) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(message, textAlign = TextAlign.Center)
                            Button(onClick = {
                                previewError = null
                                previewReady = false
                                previewRetryKey++
                            }) { Text("Retry preview") }
                        }
                    }
                }
            }
            Text(
                text = when {
                    previewError != null -> "Camera unavailable"
                    previewReady -> "Live camera preview active"
                    else -> "Starting live camera preview…"
                },
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = onionAIColorScheme().onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { flashEnabled = !flashEnabled },
                    enabled = previewReady && flashAvailable && !captureInProgress,
                    modifier = Modifier.weight(1f)
                ) { Text(if (flashEnabled) "Flash: On" else "Flash: Off") }
                Button(
                    onClick = {
                        val useCase = imageCapture ?: return@Button
                        if (!previewReady || captureInProgress) return@Button
                        val directory = File(context.filesDir, "inspection-captures/${viewModel.sessionId}")
                        if (!directory.exists() && !directory.mkdirs()) {
                            viewModel.failCapture(null, "Could not create private image storage. Try again.")
                            captureMessage = null
                            return@Button
                        }
                        val id = UUID.randomUUID().toString()
                        val output = File(directory, "capture-$id.jpg")
                        val capturedAt = System.currentTimeMillis()
                        val rotation = context.displayRotation()
                        useCase.targetRotation = rotation
                        useCase.flashMode = if (flashEnabled && flashAvailable) {
                            ImageCapture.FLASH_MODE_ON
                        } else {
                            ImageCapture.FLASH_MODE_OFF
                        }
                        captureInProgress = true
                        viewModel.clearCaptureError()
                        captureMessage = "Capturing image…"
                        val outputOptions = ImageCapture.OutputFileOptions.Builder(output).build()
                        useCase.takePicture(
                            outputOptions,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                    coroutineScope.launch {
                                        val metadata = withContext(Dispatchers.IO) {
                                            readSavedImageMetadata(output)
                                        }
                                        if (metadata == null) {
                                            withContext(Dispatchers.IO) { output.delete() }
                                            viewModel.failCapture(null, "The camera returned an unreadable image. Try again.")
                                            captureMessage = null
                                        } else {
                                            val capture = CapturedImage(
                                                id = id,
                                                filePath = output.absolutePath,
                                                capturedAtMillis = capturedAt,
                                                width = metadata.width,
                                                height = metadata.height,
                                                exifRotationDegrees = metadata.exifRotationDegrees
                                            )
                                            try {
                                                viewModel.persistCapture(capture)
                                                captureMessage = "Capture ${viewModel.captures.size} saved on this device."
                                            } catch (_: Exception) {
                                                val removed = withContext(Dispatchers.IO) {
                                                    output.delete() || !output.exists()
                                                }
                                                viewModel.failCapture(
                                                    null,
                                                    if (removed) {
                                                        "The image was captured but could not be saved to inspection history. " +
                                                            "The new file was removed; try again."
                                                    } else {
                                                        "The image was captured but could not be saved to inspection history, " +
                                                            "and its file could not be removed. It is not counted as a saved capture."
                                                    }
                                                )
                                                captureMessage = null
                                            }
                                        }
                                        captureInProgress = false
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    coroutineScope.launch {
                                        withContext(Dispatchers.IO) { output.delete() }
                                        captureInProgress = false
                                        captureMessage = null
                                        viewModel.failCapture(null)
                                    }
                                }
                            }
                        )
                    },
                    enabled = previewReady && imageCapture != null && viewModel.isInspectionInProgress &&
                        !captureInProgress,
                    modifier = Modifier.weight(1f).testTag("capture_button")
                ) {
                    Text(if (captureInProgress) "Capturing…" else "Capture photo")
                }
            }
            Text(
                text = if (flashAvailable) {
                    "Session ${viewModel.sessionId.take(8)} · ${viewModel.captures.size} capture(s)"
                } else {
                    "Flash unavailable on this camera · ${viewModel.captures.size} capture(s)"
                },
                modifier = Modifier.fillMaxWidth().testTag("capture_count"),
                textAlign = TextAlign.Center,
                color = onionAIColorScheme().onSurfaceVariant
            )
            captureMessage?.let { Text(it, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
            viewModel.captureErrorMessage?.let { Text(it, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = onionAIColorScheme().error) }
            if (viewModel.captures.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(viewModel.captures, key = { _, item -> item.id }) { index, item ->
                        OutlinedButton(onClick = { reviewing = item }) {
                            Text("Review ${index + 1} · ${item.width}×${item.height}")
                        }
                    }
                }
            }
            Text(
                text = "Images are stored privately on this device. No analysis has been performed.",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = onionAIColorScheme().onSurfaceVariant,
                fontSize = 12.sp
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Camera access is needed to show the live preview.",
                    textAlign = TextAlign.Center,
                    color = onionAIColorScheme().onSurface,
                    fontSize = 18.sp
                )
                if (showPermissionRationale || permissionDenied) {
                    Text(
                        text = if (openSettingsForPermission) {
                            "Camera permission is disabled. Enable it in app settings, then return here."
                        } else {
                            "Allow camera access to continue. You can change this permission in app settings at any time."
                        },
                        modifier = Modifier.padding(top = 12.dp),
                        textAlign = TextAlign.Center,
                        color = onionAIColorScheme().onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        if (openSettingsForPermission || activity == null) {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                        } else {
                            showPermissionRationale = false
                            permissionRequestAttempted = true
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(52.dp)
                ) {
                    Text(if (openSettingsForPermission || activity == null) "Open app settings" else "Allow camera access")
                }
            }
        }
    }

    if (showAbandonConfirmation) {
        AlertDialog(
            onDismissRequest = { showAbandonConfirmation = false },
            title = { Text("Abandon inspection?") },
            text = { Text("Saved images and metadata will be kept. This inspection will become read-only.") },
            dismissButton = {
                TextButton(onClick = { showAbandonConfirmation = false }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    enabled = !statusUpdateInProgress,
                    modifier = Modifier.testTag("confirm_abandon"),
                    onClick = {
                        showAbandonConfirmation = false
                        coroutineScope.launch {
                            statusUpdateInProgress = true
                            val abandoned = viewModel.abandonInspection()
                            statusUpdateInProgress = false
                            if (abandoned) onInspectionClosed()
                        }
                    }
                ) { Text("Abandon Inspection") }
            }
        )
    }

    if (viewModel.statusErrorMessage != null && !viewModel.isInspectionInProgress) {
        Text(
            viewModel.statusErrorMessage.orEmpty(),
            modifier = Modifier.padding(16.dp),
            color = onionAIColorScheme().error
        )
    }

    reviewing?.let { capture ->
        AlertDialog(
            onDismissRequest = { reviewing = null },
            title = { Text("Captured image") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    reviewBitmap?.let { bitmap ->
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Captured inspection image",
                            modifier = Modifier.fillMaxWidth().height(260.dp)
                        )
                    } ?: Text(if (reviewImageLoading) "Loading image…" else "Image preview unavailable.")
                    Text("${capture.width} × ${capture.height} · ${capture.exifRotationDegrees}° rotation")
                    Text("Preliminary image-quality metrics")
                    Text("Uncalibrated measurements only. No validated pass/fail thresholds are configured.")
                    when (val assessment = reviewQualityResult) {
                        null -> Text("Calculating metrics…")
                        is ImageQualityAssessmentResult.Unavailable ->
                            Text("Image metrics unavailable: ${assessment.issue.userMessage}")
                        is ImageQualityAssessmentResult.Available -> {
                            val metrics = assessment.metrics
                            Text(
                                "Decoded raster: ${metrics.sourceWidthPx} × ${metrics.sourceHeightPx} px " +
                                    "(processed sample ${metrics.sampledWidthPx} × ${metrics.sampledHeightPx} px)."
                            )
                            Text(
                                "Mean relative luminance: ${formatQualityMetric(metrics.meanRelativeLuminance)} " +
                                    "(linear-light Rec. 709, 0–1)."
                            )
                            Text(
                                "Luminance contrast (standard deviation): " +
                                    "${formatQualityMetric(metrics.luminanceStandardDeviation)} (0–1)."
                            )
                            Text(
                                "Sharpness indicator (Laplacian variance): " +
                                    "${formatQualityMetric(metrics.laplacianVariance)} 8-bit gray-level². " +
                                    "Higher values often reflect more edges or fine detail; scene texture and noise also affect it."
                            )
                        }
                    }
                    Text("Metric calculation does not determine whether an image is suitable for AI analysis.")
                    Text(
                        "Not assessed: onion visibility or identity, onion count, individual occlusion, " +
                            "and framing or occupancy. These require a validated onion detector."
                    )
                }
            },
            confirmButton = { TextButton(onClick = { reviewing = null }) { Text("Close") } }
        )
    }
}

private fun formatQualityMetric(value: Double): String = String.format(Locale.ROOT, "%.3f", value)

@Composable
private fun CameraSurfacePlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(Color(0xFF19231F)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("◉", color = Color(0xFF7DFFB0), fontSize = 42.sp)
            Text("Live camera preview", color = Color.White, fontWeight = FontWeight.SemiBold)
            Text("CameraX starts on a device", color = Color(0xFFB6C5BD), fontSize = 13.sp)
        }
    }
}

@Composable
private fun CameraPreview(
    lifecycleOwner: LifecycleOwner,
    retryKey: Int,
    modifier: Modifier = Modifier,
    onPreviewReady: (ImageCapture, Boolean) -> Unit,
    onPreviewError: (String) -> Unit
) {
    val context = LocalContext.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val currentOnPreviewReady by rememberUpdatedState(onPreviewReady)
    val currentOnPreviewError by rememberUpdatedState(onPreviewError)

    AndroidView(factory = { previewView }, modifier = modifier.testTag("camera_preview"))

    DisposableEffect(lifecycleOwner, previewView, retryKey) {
        var disposed = false
        var useCasesBound = false
        var cameraProvider: ProcessCameraProvider? = null
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        val imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setTargetRotation(previewView.display?.rotation ?: Surface.ROTATION_0)
            .build()
        val selector = CameraSelector.DEFAULT_BACK_CAMERA
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            if (!disposed) {
                try {
                    val provider = providerFuture.get()
                    cameraProvider = provider
                    if (!provider.hasCamera(selector)) {
                        currentOnPreviewError("No rear camera is available on this device.")
                    } else {
                        val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                        useCasesBound = true
                        currentOnPreviewReady(imageCapture, camera.cameraInfo.hasFlashUnit())
                    }
                } catch (_: Exception) {
                    currentOnPreviewError(
                        "The camera could not start. Close other camera apps and retry the preview."
                    )
                }
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            disposed = true
            if (useCasesBound) cameraProvider?.unbind(preview, imageCapture)
        }
    }
}

private fun android.content.Context.displayRotation(): Int =
    (this as? Activity)?.window?.decorView?.display?.rotation ?: Surface.ROTATION_0

