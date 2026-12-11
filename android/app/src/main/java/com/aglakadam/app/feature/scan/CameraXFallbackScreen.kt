package com.aglakadam.app.feature.scan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.scanning.BlankFormPrecheck
import com.aglakadam.app.core.scanning.LiveScanGuidance
import com.aglakadam.app.core.scanning.ScanStorage
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette
import java.io.File
import java.util.concurrent.Executors

@Composable
fun CameraXFallbackScreen(
    strings: AppStrings,
    scanStorage: ScanStorage,
    onSpeakGuidance: (String) -> Unit,
    onCapturedBitmap: (Bitmap) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalAglaKadamPalette.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            onSpeakGuidance(strings.cameraPermissionDeniedMsg)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.cameraPermissionTitle,
                color = palette.text,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.cameraPermissionDeniedMsg,
                color = palette.text,
                fontSize = 20.sp,
                lineHeight = 28.sp
            )
            ThinOutlinedButton(
                label = strings.openSettingsButton,
                icon = Icons.Outlined.Settings,
                onClick = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = true,
                accentText = true
            )
            ThinOutlinedButton(
                label = strings.back,
                icon = null,
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth()
            )
        }
        return
    }

    var liveGuidance by remember { mutableStateOf(LiveScanGuidance.HOLD_STEADY) }
    var torchEnabled by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var captureError by remember { mutableStateOf<String?>(null) }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val previewView = remember { PreviewView(context) }

    DisposableEffect(Unit) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            runCatching {
                val cameraProvider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .build()
                imageCapture = capture

                var prevGrid: FloatArray? = null
                var lastCheckMs = 0L
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { imgAnalysis ->
                        imgAnalysis.setAnalyzer(analysisExecutor) { proxy ->
                            val now = System.currentTimeMillis()
                            if (now - lastCheckMs >= 450L) {
                                lastCheckMs = now
                                val plane = proxy.planes.firstOrNull()
                                if (plane != null) {
                                    val buf = plane.buffer
                                    val bytes = ByteArray(buf.remaining())
                                    buf.get(bytes)
                                    val (guidance, grid) = BlankFormPrecheck.analyzeCameraLuma(
                                        lumaPlaneBytes = bytes,
                                        width = proxy.width,
                                        height = proxy.height,
                                        previousSampleHash = prevGrid
                                    )
                                    prevGrid = grid
                                    liveGuidance = guidance
                                }
                            }
                            proxy.close()
                        }
                    }

                cameraProvider.unbindAll()
                boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    capture,
                    analysis
                )
            }.onFailure { err ->
                captureError = err.message ?: "Camera unavailable"
            }
        }
        providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            analysisExecutor.shutdown()
        }
    }

    val guidanceText = when (liveGuidance) {
        LiveScanGuidance.TOO_DARK -> strings.guidanceTooDark
        LiveScanGuidance.MOVE_CLOSER -> strings.guidanceMoveCloser
        LiveScanGuidance.HOLD_STEADY -> strings.guidanceHoldSteady
        LiveScanGuidance.READY_TO_CAPTURE -> strings.guidanceReady
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, palette.accent)
        ) {
            Text(
                text = guidanceText,
                color = palette.readableAccentText,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        }

        captureError?.let { msg ->
            Text(
                text = msg,
                color = palette.readableAccentText,
                fontSize = 20.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThinOutlinedButton(
                label = if (torchEnabled) strings.lightOffLabel else strings.lightOnLabel,
                icon = if (torchEnabled) Icons.Outlined.FlashOff else Icons.Outlined.FlashOn,
                onClick = {
                    val next = !torchEnabled
                    torchEnabled = next
                    boundCamera?.cameraControl?.enableTorch(next)
                },
                modifier = Modifier.weight(0.85f)
            )

            ThinOutlinedButton(
                label = strings.capturePhotoLabel,
                icon = Icons.Outlined.PhotoCamera,
                onClick = {
                    val cap = imageCapture ?: return@ThinOutlinedButton
                    if (isCapturing) return@ThinOutlinedButton
                    isCapturing = true
                    val outFile = File(context.cacheDir, "camerax_${System.currentTimeMillis()}.jpg")
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
                    cap.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                isCapturing = false
                                val bmp = scanStorage.decodeBoundedBitmapFromFile(outFile)
                                outFile.delete()
                                if (bmp != null) {
                                    onCapturedBitmap(bmp)
                                } else {
                                    captureError = strings.guidanceMoveCloser
                                    onSpeakGuidance(strings.guidanceMoveCloser)
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                isCapturing = false
                                captureError = exception.message ?: strings.guidanceMoveCloser
                                onSpeakGuidance(strings.guidanceMoveCloser)
                            }
                        }
                    )
                },
                modifier = Modifier.weight(1.15f),
                accentBorder = true,
                accentText = true
            )
        }

        ThinOutlinedButton(
            label = strings.cancel,
            icon = null,
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
