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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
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
import com.onionai.app.R
import com.onionai.app.core.localization.UiError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun ScanPlaceholderScreen(
    viewModel: ScanViewModel,
    modifier: Modifier = Modifier,
    onInspectionClosed: () -> Unit = {},
    onInspectionCompleted: () -> Unit = onInspectionClosed,
    previewMode: Boolean = false,
    initialFlashOn: Boolean = false
) {
    val context = LocalContext.current
    val appLocale = LocalConfiguration.current.locales[0]
    val integerFormat = java.text.NumberFormat.getIntegerInstance(appLocale)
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
    var previewError by remember { mutableStateOf<UiError?>(null) }
    var previewReady by remember { mutableStateOf(false) }
    var previewRetryKey by remember { mutableIntStateOf(0) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var flashAvailable by remember { mutableStateOf(false) }
    var flashEnabled by rememberSaveable { mutableStateOf(initialFlashOn) }
    var captureInProgress by remember { mutableStateOf(false) }
    var captureMessage by remember { mutableIntStateOf(0) }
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
            title = { Text(stringResource(R.string.scan_title), fontWeight = FontWeight.Bold) },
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
                ) { Text(stringResource(R.string.scan_abandon)) }
                Button(
                    onClick = {
                        coroutineScope.launch {
                            statusUpdateInProgress = true
                            val completed = viewModel.completeInspection()
                            statusUpdateInProgress = false
                            if (completed) onInspectionCompleted()
                        }
                    },
                    enabled = !statusUpdateInProgress,
                    modifier = Modifier.weight(1f).testTag("finish_inspection")
                ) { Text(stringResource(if (statusUpdateInProgress) R.string.scan_saving else R.string.scan_finish)) }
            }
            viewModel.statusErrorMessage?.let { error ->
                Text(stringResource(error.messageRes), color = onionAIColorScheme().error)
            }
        }

        if (!viewModel.isInspectionLoaded) {
            Text(stringResource(R.string.scan_loading), color = onionAIColorScheme().onSurfaceVariant)
        } else if (viewModel.inspectionMissing) {
            Text(
                stringResource(R.string.scan_unavailable),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                color = onionAIColorScheme().error
            )
        } else if (viewModel.isInspectionReadOnly) {
            val statusResource = when (viewModel.inspectionStatus) {
                "COMPLETED" -> R.string.status_completed
                "ABANDONED" -> R.string.status_abandoned
                else -> R.string.status_in_progress
            }
            Text(stringResource(R.string.scan_read_only, stringResource(statusResource)), color = onionAIColorScheme().onSurfaceVariant)
            Text(
                context.resources.getQuantityString(
                    R.plurals.scan_saved_capture_count,
                    viewModel.captures.size,
                    integerFormat.format(viewModel.captures.size)
                ),
                modifier = Modifier.fillMaxWidth().testTag("capture_count"),
                textAlign = TextAlign.Center,
                color = onionAIColorScheme().onSurfaceVariant
            )
            if (viewModel.captures.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(viewModel.captures, key = { _, item -> item.id }) { index, item ->
                        OutlinedButton(onClick = { reviewing = item }) {
                            Text(stringResource(R.string.scan_review_capture, integerFormat.format(index + 1), integerFormat.format(item.width), integerFormat.format(item.height)))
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
                            Text(stringResource(message.messageRes), textAlign = TextAlign.Center)
                            Button(onClick = {
                                previewError = null
                                previewReady = false
                                previewRetryKey++
                            }) { Text(stringResource(R.string.scan_retry_preview)) }
                        }
                    }
                }
            }
            Text(
                text = when {
                    previewError != null -> stringResource(R.string.scan_camera_unavailable)
                    previewReady -> stringResource(R.string.scan_camera_active)
                    else -> stringResource(R.string.scan_camera_starting)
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
                ) { Text(stringResource(if (flashEnabled) R.string.scan_flash_on else R.string.scan_flash_off)) }
                Button(
                    onClick = {
                        val useCase = imageCapture ?: return@Button
                        if (!previewReady || captureInProgress) return@Button
                        val directory = File(context.filesDir, "inspection-captures/${viewModel.sessionId}")
                        if (!directory.exists() && !directory.mkdirs()) {
                            viewModel.failCapture(null, UiError.CAPTURE_STORAGE_CREATE)
                            captureMessage = 0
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
                        captureMessage = R.string.scan_capturing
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
                                            viewModel.failCapture(null, UiError.CAPTURE_IMAGE_UNREADABLE)
                                            captureMessage = 0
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
                                                captureMessage = R.string.scan_capture_saved
                                            } catch (_: Exception) {
                                                val removed = withContext(Dispatchers.IO) {
                                                    output.delete() || !output.exists()
                                                }
                                                viewModel.failCapture(
                                                    null,
                                                    if (removed) UiError.CAPTURE_HISTORY_SAVE
                                                    else UiError.CAPTURE_HISTORY_SAVE_AND_CLEANUP
                                                )
                                                captureMessage = 0
                                            }
                                        }
                                        captureInProgress = false
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    coroutineScope.launch {
                                        withContext(Dispatchers.IO) { output.delete() }
                                        captureInProgress = false
                                        captureMessage = 0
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
                    Text(stringResource(if (captureInProgress) R.string.scan_capturing else R.string.scan_capture_button))
                }
            }
            Text(
                text = if (flashAvailable) {
                    context.getString(R.string.scan_session_count, viewModel.sessionId.take(8), integerFormat.format(viewModel.captures.size))
                } else {
                    context.getString(R.string.scan_flash_unavailable_count, integerFormat.format(viewModel.captures.size))
                },
                modifier = Modifier.fillMaxWidth().testTag("capture_count"),
                textAlign = TextAlign.Center,
                color = onionAIColorScheme().onSurfaceVariant
            )
            if (captureMessage != 0) Text(stringResource(captureMessage), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            viewModel.captureErrorMessage?.let { Text(stringResource(it.messageRes), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = onionAIColorScheme().error) }
            if (viewModel.captures.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(viewModel.captures, key = { _, item -> item.id }) { index, item ->
                        OutlinedButton(onClick = { reviewing = item }) {
                            Text(stringResource(R.string.scan_review_capture, integerFormat.format(index + 1), integerFormat.format(item.width), integerFormat.format(item.height)))
                        }
                    }
                }
            }
            Text(
                text = stringResource(R.string.scan_private_local_no_analysis),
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
                    text = stringResource(R.string.scan_camera_permission_needed),
                    textAlign = TextAlign.Center,
                    color = onionAIColorScheme().onSurface,
                    fontSize = 18.sp
                )
                if (showPermissionRationale || permissionDenied) {
                    Text(
                        text = if (openSettingsForPermission) {
                            context.getString(R.string.scan_camera_permission_disabled)
                        } else {
                            context.getString(R.string.scan_camera_permission_request)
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
                    Text(stringResource(if (openSettingsForPermission || activity == null) R.string.scan_open_app_settings else R.string.scan_allow_camera))
                }
            }
        }
    }

    if (showAbandonConfirmation) {
        AlertDialog(
            onDismissRequest = { showAbandonConfirmation = false },
            title = { Text(stringResource(R.string.scan_abandon_question)) },
            text = { Text(stringResource(R.string.scan_abandon_explanation)) },
            dismissButton = {
                TextButton(onClick = { showAbandonConfirmation = false }) { Text(stringResource(R.string.action_cancel)) }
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
                ) { Text(stringResource(R.string.scan_abandon)) }
            }
        )
    }

    if (viewModel.statusErrorMessage != null && !viewModel.isInspectionInProgress) {
        Text(
            stringResource(viewModel.statusErrorMessage!!.messageRes),
            modifier = Modifier.padding(16.dp),
            color = onionAIColorScheme().error
        )
    }

    reviewing?.let { capture ->
        AlertDialog(
            onDismissRequest = { reviewing = null },
            title = { Text(stringResource(R.string.scan_captured_image)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    reviewBitmap?.let { bitmap ->
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.scan_captured_image_accessibility),
                            modifier = Modifier.fillMaxWidth().height(260.dp)
                        )
                    } ?: Text(stringResource(if (reviewImageLoading) R.string.scan_image_loading else R.string.scan_image_preview_unavailable))
                    Text(stringResource(R.string.scan_rotation, capture.width, capture.height, capture.exifRotationDegrees))
                    Text(stringResource(R.string.scan_quality_metrics_title))
                    Text(stringResource(R.string.scan_quality_uncalibrated))
                    when (val assessment = reviewQualityResult) {
                        null -> Text(stringResource(R.string.scan_metrics_calculating))
                        is ImageQualityAssessmentResult.Unavailable ->
                            Text(stringResource(R.string.scan_metrics_unavailable, stringResource(assessment.issue.messageRes)))
                        is ImageQualityAssessmentResult.Available -> {
                            val metrics = assessment.metrics
                            Text(
                                stringResource(R.string.scan_decoded_raster, metrics.sourceWidthPx, metrics.sourceHeightPx, metrics.sampledWidthPx, metrics.sampledHeightPx)
                            )
                            Text(
                                stringResource(R.string.scan_mean_luminance, formatQualityMetric(metrics.meanRelativeLuminance, appLocale))
                            )
                            Text(
                                stringResource(R.string.scan_luminance_contrast, formatQualityMetric(metrics.luminanceStandardDeviation, appLocale))
                            )
                            Text(
                                stringResource(R.string.scan_sharpness, formatQualityMetric(metrics.laplacianVariance, appLocale))
                            )
                        }
                    }
                    Text(stringResource(R.string.scan_metric_limit))
                    Text(stringResource(R.string.scan_not_assessed))
                }
            },
            confirmButton = { TextButton(onClick = { reviewing = null }) { Text(stringResource(R.string.action_close)) } }
        )
    }
}

private fun formatQualityMetric(value: Double, locale: java.util.Locale): String = java.text.NumberFormat.getNumberInstance(locale).apply {
    minimumFractionDigits = 3
    maximumFractionDigits = 3
}.format(value)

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
            Text(stringResource(R.string.scan_live_preview), color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.scan_camera_device_only), color = Color(0xFFB6C5BD), fontSize = 13.sp)
        }
    }
}

@Composable
private fun CameraPreview(
    lifecycleOwner: LifecycleOwner,
    retryKey: Int,
    modifier: Modifier = Modifier,
    onPreviewReady: (ImageCapture, Boolean) -> Unit,
    onPreviewError: (UiError) -> Unit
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
                        currentOnPreviewError(UiError.CAMERA_UNAVAILABLE)
                    } else {
                        val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                        useCasesBound = true
                        currentOnPreviewReady(imageCapture, camera.cameraInfo.hasFlashUnit())
                    }
                } catch (_: Exception) {
                    currentOnPreviewError(UiError.CAMERA_START)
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

