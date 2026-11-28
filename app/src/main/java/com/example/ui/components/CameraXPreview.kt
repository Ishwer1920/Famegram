package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandGold
import com.example.ui.theme.GlassBorderDark
import java.io.File

private const val CAMERAX_TAG = "CameraXLivePreview"

/**
 * Real lifecycle-aware CameraX hardware preview composable.
 * - Binds front or rear camera cleanly via ProcessCameraProvider.
 * - Unbinds hardware immediately when [cameraEnabled] is false or composable disposes.
 * - When camera is off or permission is not yet granted, displays a polished centered circular
 *   avatar / FameGram emblem instead of a broken black surface.
 */
@Composable
fun CameraXLivePreview(
    cameraEnabled: Boolean,
    useFrontCamera: Boolean,
    avatarMediaKey: String,
    displayName: String,
    modifier: Modifier = Modifier,
    showCameraOffLabel: Boolean = true,
    onImageCaptureReady: ((ImageCapture) -> Unit)? = null,
    onCameraHardwareStatus: ((Boolean, String?) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val hasCameraPermission = remember(context, cameraEnabled) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    var hardwareError by remember { mutableStateOf<String?>(null) }

    if (!cameraEnabled || !hasCameraPermission || hardwareError != null) {
        CameraOffAvatarCanvas(
            avatarMediaKey = avatarMediaKey,
            displayName = displayName,
            statusLabel = when {
                !cameraEnabled -> "Camera paused — Audio & session active"
                !hasCameraPermission -> "Grant Camera permission for live preview"
                else -> hardwareError ?: "Camera unavailable on this device"
            },
            showStatusLabel = showCameraOffLabel,
            modifier = modifier
        )
        return
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(useFrontCamera, cameraEnabled, lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                try {
                    val cameraProvider = providerFuture.get()
                    val desiredSelector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    val resolvedSelector = when {
                        cameraProvider.hasCamera(desiredSelector) -> desiredSelector
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> null
                    }

                    if (resolvedSelector == null) {
                        hardwareError = "No camera sensor detected on this device"
                        onCameraHardwareStatus?.invoke(false, hardwareError)
                        return@addListener
                    }

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()

                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        resolvedSelector,
                        preview,
                        imageCapture
                    )
                    hardwareError = null
                    onImageCaptureReady?.invoke(imageCapture)
                    onCameraHardwareStatus?.invoke(true, null)
                } catch (e: Exception) {
                    Log.w(CAMERAX_TAG, "CameraX bind failed: ${e.message}")
                    hardwareError = "Camera preview unavailable"
                    onCameraHardwareStatus?.invoke(false, hardwareError)
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier.fillMaxSize()
    )
}

/**
 * Polished cinematic dark charcoal canvas with centered circular user avatar / FameGram emblem
 * shown whenever the camera is intentionally turned off during a Live Stream or Video Call.
 */
@Composable
fun CameraOffAvatarCanvas(
    avatarMediaKey: String,
    displayName: String,
    statusLabel: String,
    showStatusLabel: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF23222C), Color(0xFF121216), Color(0xFF0A0A0D))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(126.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(BrandGold.copy(alpha = 0.7f), BrandAmber.copy(alpha = 0.3f), Color(0xFF8B5CF6))
                        )
                    )
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF181820),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (avatarMediaKey.isNotBlank()) {
                        MediaArtwork(
                            mediaKey = avatarMediaKey,
                            contentDescription = displayName,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "FG",
                                color = BrandGold,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
            if (showStatusLabel) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = displayName.ifBlank { "FameGram" },
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0x8818181F),
                    border = BorderStroke(1.dp, GlassBorderDark)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideocamOff,
                            contentDescription = null,
                            tint = Color(0xFFB5B2C2),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = statusLabel,
                            color = Color(0xFFC5C2D1),
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Captures a real JPEG photo via CameraX [ImageCapture] into app-private storage and returns its file URI.
 */
fun capturePhotoToAppStorage(
    context: Context,
    imageCapture: ImageCapture,
    onCaptured: (String) -> Unit,
    onError: (String) -> Unit
) {
    val dir = File(context.filesDir, "captured_media").apply { mkdirs() }
    val outFile = File(dir, "fg_photo_${System.currentTimeMillis()}.jpg")
    val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                onCaptured(outFile.toURI().toString())
            }

            override fun onError(exception: ImageCaptureException) {
                onError(exception.message ?: "Failed to capture photo")
            }
        }
    )
}
