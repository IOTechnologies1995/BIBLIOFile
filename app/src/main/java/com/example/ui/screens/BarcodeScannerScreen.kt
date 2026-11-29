package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.BiblioPrimaryButton
import com.example.ui.components.BiblioSecondaryButton
import com.example.ui.components.BiblioSurfaceCard
import com.example.ui.theme.LocalBiblioThemeSpec
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

private const val SCANNER_TAG = "BarcodeScannerScreen"

@Composable
fun BarcodeScannerScreen(
    isLookingUp: Boolean,
    lookupError: String?,
    onClearError: () -> Unit,
    onBarcodeSubmitted: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val spec = LocalBiblioThemeSpec.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var manualCode by remember { mutableStateOf("") }
    var lastScannedCode by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Allow rescanning if the previous lookup ended in an error
    LaunchedEffect(lookupError) {
        if (lookupError != null) {
            lastScannedCode = null
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("scanner_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.editor_cancel)
                        )
                    }
                    Text(
                        text = stringResource(R.string.scanner_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                }

                if (hasCameraPermission && boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                    IconButton(
                        onClick = {
                            val next = !torchEnabled
                            torchEnabled = next
                            boundCamera?.cameraControl?.enableTorch(next)
                        },
                        modifier = Modifier.testTag("scanner_torch_button")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                            contentDescription = stringResource(R.string.scanner_toggle_torch),
                            tint = if (torchEnabled) spec.cyanAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.scanner_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Camera Viewfinder OR Permission Card
            if (hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(spec.cardCornerRadius))
                        .border(
                            width = spec.borderWidth.coerceAtLeast(1.5.dp),
                            color = spec.cyanAccent,
                            shape = RoundedCornerShape(spec.cardCornerRadius)
                        )
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    CameraBarcodePreview(
                        isPaused = isLookingUp || lastScannedCode != null,
                        onCameraBound = { cam -> boundCamera = cam },
                        onBarcodeDetected = { rawValue ->
                            if (!isLookingUp && lastScannedCode != rawValue) {
                                lastScannedCode = rawValue
                                manualCode = rawValue
                                onClearError()
                                onBarcodeSubmitted(rawValue)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    ScannerReticleOverlay(
                        accentColor = spec.cyanAccent,
                        isScanning = !isLookingUp,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isLookingUp) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.80f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                CircularProgressIndicator(color = spec.cyanAccent)
                                Text(
                                    text = stringResource(R.string.scanner_looking_up),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (!lastScannedCode.isNullOrBlank()) {
                                    Text(
                                        text = "Code: $lastScannedCode",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = spec.monoFont,
                                        color = spec.cyanAccent
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                BiblioSurfaceCard(
                    contentPadding = PaddingValues(20.dp),
                    highlightAccent = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = null,
                            tint = spec.cyanAccent,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = stringResource(R.string.scanner_permission_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.scanner_permission_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    BiblioPrimaryButton(
                        text = stringResource(R.string.scanner_grant_permission),
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        leadingIcon = {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.testTag("scanner_request_permission_button")
                    )
                }
                Spacer(Modifier.weight(1f))
            }

            // Lookup error banner with retry
            if (lookupError != null) {
                BiblioSurfaceCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = lookupError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(8.dp))
                    BiblioSecondaryButton(
                        text = "Scan Again",
                        onClick = {
                            lastScannedCode = null
                            onClearError()
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("scanner_retry_button")
                    )
                }
            }

            // Manual UPC / ISBN Lookup Card
            BiblioSurfaceCard(contentPadding = PaddingValues(14.dp)) {
                Text(
                    text = "MANUAL UPC / ISBN LOOKUP",
                    style = MaterialTheme.typography.labelSmall,
                    color = spec.cyanAccent,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualCode,
                        onValueChange = { input ->
                            manualCode = input.filter { it.isDigit() || it == 'X' || it == 'x' || it == '-' }.take(17)
                            if (lookupError != null) onClearError()
                        },
                        placeholder = { Text(stringResource(R.string.scanner_manual_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (manualCode.isNotBlank() && !isLookingUp) {
                                    lastScannedCode = manualCode.trim()
                                    onBarcodeSubmitted(manualCode.trim())
                                }
                            }
                        ),
                        shape = RoundedCornerShape(spec.buttonCornerRadius),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scanner_manual_code_input")
                    )
                    BiblioPrimaryButton(
                        text = stringResource(R.string.scanner_lookup_button),
                        enabled = manualCode.isNotBlank() && !isLookingUp,
                        onClick = {
                            lastScannedCode = manualCode.trim()
                            onClearError()
                            onBarcodeSubmitted(manualCode.trim())
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .width(120.dp)
                            .testTag("scanner_manual_lookup_button")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraBarcodePreview(
    isPaused: Boolean,
    onCameraBound: (Camera) -> Unit,
    onBarcodeDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    var pausedState by remember { mutableStateOf(isPaused) }
    pausedState = isPaused

    DisposableEffect(Unit) {
        onDispose {
            try {
                scanner.close()
            } catch (e: Exception) {
                Log.w(SCANNER_TAG, "Error closing barcode scanner", e)
            }
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener(
                {
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            if (pausedState) {
                                imageProxy.close()
                                return@setAnalyzer
                            }
                            val mediaImage = imageProxy.image
                            if (mediaImage == null) {
                                imageProxy.close()
                                return@setAnalyzer
                            }
                            val inputImage = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.imageInfo.rotationDegrees
                            )
                            scanner.process(inputImage)
                                .addOnSuccessListener { barcodes ->
                                    val code = barcodes.firstNotNullOfOrNull { it.rawValue?.trim() }
                                    if (!code.isNullOrBlank()) {
                                        ContextCompat.getMainExecutor(ctx).execute {
                                            onBarcodeDetected(code)
                                        }
                                    }
                                }
                                .addOnFailureListener { err ->
                                    Log.w(SCANNER_TAG, "Barcode analysis frame failed", err)
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                }
                        }

                        cameraProvider.unbindAll()
                        val camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                        onCameraBound(camera)
                    } catch (e: Exception) {
                        Log.e(SCANNER_TAG, "Failed to bind CameraX barcode scanner", e)
                    }
                },
                ContextCompat.getMainExecutor(ctx)
            )
            previewView
        }
    )
}

@Composable
private fun ScannerReticleOverlay(
    accentColor: Color,
    isScanning: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "scanline")
    val scanProgress by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanline_y"
    )

    Canvas(modifier = modifier) {
        val boxW = size.width * 0.80f
        val boxH = (size.height * 0.34f).coerceIn(130.dp.toPx(), 230.dp.toPx())
        val left = (size.width - boxW) / 2f
        val top = (size.height - boxH) / 2f
        val right = left + boxW
        val bottom = top + boxH

        // Darkened matte perimeter framing
        val scrim = Color.Black.copy(alpha = 0.45f)
        drawRect(scrim, Offset(0f, 0f), Size(size.width, top))
        drawRect(scrim, Offset(0f, bottom), Size(size.width, size.height - bottom))
        drawRect(scrim, Offset(0f, top), Size(left, boxH))
        drawRect(scrim, Offset(right, top), Size(size.width - right, boxH))

        // Reticle border
        drawRoundRect(
            color = accentColor.copy(alpha = 0.45f),
            topLeft = Offset(left, top),
            size = Size(boxW, boxH),
            cornerRadius = CornerRadius(6.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Corner brackets
        val cornerLen = 22.dp.toPx()
        val stroke = 3.5.dp.toPx()
        // Top-left
        drawLine(accentColor, Offset(left, top), Offset(left + cornerLen, top), stroke)
        drawLine(accentColor, Offset(left, top), Offset(left, top + cornerLen), stroke)
        // Top-right
        drawLine(accentColor, Offset(right - cornerLen, top), Offset(right, top), stroke)
        drawLine(accentColor, Offset(right, top), Offset(right, top + cornerLen), stroke)
        // Bottom-left
        drawLine(accentColor, Offset(left, bottom), Offset(left + cornerLen, bottom), stroke)
        drawLine(accentColor, Offset(left, bottom - cornerLen), Offset(left, bottom), stroke)
        // Bottom-right
        drawLine(accentColor, Offset(right - cornerLen, bottom), Offset(right, bottom), stroke)
        drawLine(accentColor, Offset(right, bottom - cornerLen), Offset(right, bottom), stroke)

        // Animated cyan laser scanline
        if (isScanning) {
            val lineY = top + boxH * scanProgress
            drawLine(
                color = accentColor.copy(alpha = 0.90f),
                start = Offset(left + 10.dp.toPx(), lineY),
                end = Offset(right - 10.dp.toPx(), lineY),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}
