package com.example.ui.screens

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.AiUiState
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Composable
fun VisionEyeScreen(
    aiUiState: AiUiState,
    visionResult: String?,
    isTorchOn: Boolean,
    hasFlashlight: Boolean,
    onToggleTorch: () -> Unit,
    onAnalyzeBitmap: (Bitmap, Boolean) -> Unit,
    onPictureSaved: (String) -> Unit,
    onDecodeUri: (android.net.Uri) -> Bitmap?,
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )

    var pendingReadTextMode by remember { mutableStateOf(false) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let {
                onDecodeUri(it)?.let { bmp ->
                    onAnalyzeBitmap(bmp, pendingReadTextMode)
                }
            }
        }
    )

    val hdPreviewSelector = remember {
        ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(
                ResolutionStrategy(
                    Size(1920, 1440),
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                )
            )
            .build()
    }

    val hdCaptureSelector = remember {
        ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
            .build()
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setResolutionSelector(hdCaptureSelector)
            .setJpegQuality(98)
            .build()
    }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var useBackCamera by remember { mutableStateOf(true) }
    var linearZoom by remember { mutableFloatStateOf(0f) }
    var exposurePercent by remember { mutableFloatStateOf(0.5f) }
    var tapFocusOffset by remember { mutableStateOf<Offset?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var savedBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tapFocusOffset) {
        if (tapFocusOffset != null) {
            delay(1300L)
            tapFocusOffset = null
        }
    }

    DisposableEffect(lifecycleOwner, hasCameraPermission, useBackCamera) {
        if (!hasCameraPermission) {
            return@DisposableEffect onDispose {}
        }
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val listener = Runnable {
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder()
                    .setResolutionSelector(hdPreviewSelector)
                    .build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                val desiredSelector = if (useBackCamera) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                }
                val selector = if (provider.hasCamera(desiredSelector)) {
                    desiredSelector
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider.unbindAll()
                val camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageCapture
                )
                boundCamera = camera
                cameraError = null
                camera.cameraControl.setLinearZoom(linearZoom)

                // Trigger center auto-focus right after binding for immediate sharpness
                val centerPoint = previewView.meteringPointFactory.createPoint(
                    previewView.width.coerceAtLeast(1) / 2f,
                    previewView.height.coerceAtLeast(1) / 2f
                )
                camera.cameraControl.startFocusAndMetering(
                    FocusMeteringAction.Builder(centerPoint, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                )
            } catch (e: Exception) {
                cameraError = "Camera preview unavailable on this device. Use Pick Photo below."
            }
        }
        providerFuture.addListener(listener, executor)
        onDispose {
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            boundCamera = null
        }
    }

    val triggerCenterFocus: () -> Unit = {
        boundCamera?.let { cam ->
            val cx = previewView.width.coerceAtLeast(1) / 2f
            val cy = previewView.height.coerceAtLeast(1) / 2f
            tapFocusOffset = Offset(cx, cy)
            val point = previewView.meteringPointFactory.createPoint(cx, cy)
            val action = FocusMeteringAction.Builder(
                point,
                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
            )
                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                .build()
            cam.cameraControl.startFocusAndMetering(action)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val isAnalyzing = aiUiState is AiUiState.Loading || aiUiState is AiUiState.Streaming

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Vision Eye · HD Camera",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Tap preview to sharpen focus, adjust zoom/brightness, or capture.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hasCameraPermission && cameraError == null) {
                    IconButton(
                        onClick = triggerCenterFocus,
                        modifier = Modifier.testTag("vision_focus_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = "Auto-focus camera",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { useBackCamera = !useBackCamera },
                        modifier = Modifier.testTag("vision_switch_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cameraswitch,
                            contentDescription = "Switch front or rear camera",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (hasFlashlight && useBackCamera) {
                    IconButton(
                        onClick = onToggleTorch,
                        modifier = Modifier.testTag("vision_torch_button")
                    ) {
                        Icon(
                            imageVector = if (isTorchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                            contentDescription = if (isTorchOn) "Turn off flashlight" else "Turn on flashlight",
                            tint = if (isTorchOn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // HD Camera Preview with Tap-to-Focus Reticle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission && cameraError == null) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(boundCamera) {
                            detectTapGestures { offset ->
                                tapFocusOffset = offset
                                boundCamera?.let { cam ->
                                    val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                                    val action = FocusMeteringAction.Builder(
                                        point,
                                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
                                    )
                                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                        .build()
                                    cam.cameraControl.startFocusAndMetering(action)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                )

                tapFocusOffset?.let { pos ->
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color(0xFF38BDF8),
                            radius = 34.dp.toPx(),
                            center = pos,
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = cameraError ?: "Allow camera access so Kairo can act as eyes, take crisp pictures, and read labels aloud.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!hasCameraPermission) {
                        Button(
                            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("grant_camera_button")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(stringResource(R.string.vision_grant_camera))
                        }
                    }
                }
            }

            if (isAnalyzing) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text(
                            text = "Analyzing HD scene for spoken readout…",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Camera Clarity Controls: Zoom & Exposure Brightness
        if (hasCameraPermission && cameraError == null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ZoomIn,
                            contentDescription = "Zoom",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Slider(
                            value = linearZoom,
                            onValueChange = { z ->
                                linearZoom = z
                                boundCamera?.cameraControl?.setLinearZoom(z)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vision_zoom_slider")
                        )
                        Icon(
                            imageVector = Icons.Default.Brightness6,
                            contentDescription = "Exposure brightness",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Slider(
                            value = exposurePercent,
                            onValueChange = { pct ->
                                exposurePercent = pct
                                val range = boundCamera?.cameraInfo?.exposureState?.exposureCompensationRange
                                if (range != null) {
                                    val idx = (range.lower + (range.upper - range.lower) * pct).roundToInt()
                                        .coerceIn(range.lower, range.upper)
                                    boundCamera?.cameraControl?.setExposureCompensationIndex(idx)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("vision_exposure_slider")
                        )
                    }
                }
            }
        }

        savedBanner?.let { banner ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Spoken Scene Output Card
        visionResult?.let { resultText ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .testTag("vision_result_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SPOKEN DESCRIPTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = { onSpeakText(resultText) },
                            modifier = Modifier.testTag("vision_replay_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Repeat spoken description",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = resultText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        }

        // Tactile High-Contrast Shutter Buttons
        val captureAction: (Boolean) -> Unit = { readText ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (hasCameraPermission && cameraError == null) {
                imageCapture.takePicture(
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            val bmp = imageProxyToRotatedBitmap(image)
                            image.close()
                            if (bmp != null) {
                                onAnalyzeBitmap(bmp, readText)
                            }
                        }

                        override fun onError(exception: ImageCaptureException) {
                            pendingReadTextMode = readText
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    }
                )
            } else {
                pendingReadTextMode = readText
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        }

        val savePictureAction: () -> Unit = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (hasCameraPermission && cameraError == null) {
                imageCapture.takePicture(
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            val bmp = imageProxyToRotatedBitmap(image)
                            image.close()
                            if (bmp != null) {
                                val savedMsg = saveBitmapToPictures(context, bmp)
                                savedBanner = savedMsg
                                onPictureSaved(savedMsg)
                            }
                        }

                        override fun onError(exception: ImageCaptureException) {
                            savedBanner = "Could not capture picture: ${exception.localizedMessage ?: "camera busy"}"
                        }
                    }
                )
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { captureAction(false) },
                enabled = !isAnalyzing,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("vision_describe_button")
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null)
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = stringResource(R.string.vision_describe_scene),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            FilledTonalButton(
                onClick = { captureAction(true) },
                enabled = !isAnalyzing,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("vision_read_button")
            ) {
                Icon(Icons.Default.DocumentScanner, contentDescription = null)
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = stringResource(R.string.vision_read_text),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilledTonalButton(
                onClick = savePictureAction,
                enabled = !isAnalyzing,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("vision_save_picture_button")
            ) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null)
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.vision_take_photo))
            }

            OutlinedButton(
                onClick = {
                    pendingReadTextMode = false
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isAnalyzing,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("vision_pick_photo_button")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.vision_pick_photo))
            }
        }
    }
}

private fun saveBitmapToPictures(context: Context, bitmap: Bitmap): String {
    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val fileName = "Kairo_$timestamp.jpg"
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Kairo")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return "Failed to allocate media store photo entry."
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 98, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "HD picture saved to Pictures/Kairo ($fileName)."
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Kairo")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 98, out)
            }
            "HD picture saved (${file.name})."
        }
    } catch (e: Exception) {
        "Unable to save picture: ${e.localizedMessage ?: "storage error"}"
    }
}

private fun imageProxyToRotatedBitmap(image: ImageProxy): Bitmap? {
    return try {
        val bitmap = image.toBitmap()
        val rotation = image.imageInfo.rotationDegrees
        if (rotation == 0) {
            bitmap
        } else {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }
    } catch (_: Exception) {
        null
    }
}
