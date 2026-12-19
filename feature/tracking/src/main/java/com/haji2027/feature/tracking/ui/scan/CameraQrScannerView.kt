package com.haji2027.feature.tracking.ui.scan

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.haji2027.core.designsystem.theme.AccentHajjGreen
import com.haji2027.core.designsystem.theme.BackgroundSoftSky
import com.haji2027.core.designsystem.theme.BorderSubtle
import com.haji2027.core.designsystem.theme.HajjDimens
import com.haji2027.core.designsystem.theme.MutedTextSlate
import com.haji2027.core.designsystem.theme.PrimaryDarkNavy
import com.haji2027.core.designsystem.theme.PrimaryTrustBlue
import com.haji2027.core.designsystem.theme.SurfaceWhite
import com.haji2027.core.designsystem.theme.TypographyButton
import com.haji2027.core.designsystem.theme.TypographyElderlyBody
import com.haji2027.core.designsystem.theme.TypographyElderlyTitle
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Komponen Pemindai QR Kamera berbasis CameraX dan ML Kit Barcode Scanning.
 * Dilengkapi overlay kotak bidik khas haji, izin akses terintegrasi, dan kontrol sentuh ramah lansia.
 */
@Composable
fun CameraQrScannerView(
    onQrDetected: (qrString: String) -> Unit,
    modifier: Modifier = Modifier,
    isPaused: Boolean = false,
    onRescanRequested: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    if (!hasCameraPermission) {
        CameraPermissionRequestView(
            onRequestPermission = {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            },
            modifier = modifier
        )
    } else {
        CameraPreviewWithOverlay(
            onQrDetected = onQrDetected,
            isPaused = isPaused,
            onRescanRequested = onRescanRequested,
            modifier = modifier
        )
    }
}

/**
 * Tampilan permintaan izin kamera dengan penjelasan ramah lansia.
 */
@Composable
private fun CameraPermissionRequestView(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
            .background(SurfaceWhite)
            .border(2.dp, BorderSubtle, RoundedCornerShape(HajjDimens.CardCornerRadius))
            .padding(HajjDimens.SpaceLarge),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "Izin Kamera",
                tint = PrimaryTrustBlue,
                modifier = Modifier.size(HajjDimens.IconHero)
            )

            Spacer(modifier = Modifier.height(HajjDimens.SpaceMedium))

            Text(
                text = "Izin Kamera Diperlukan",
                style = TypographyElderlyTitle,
                color = PrimaryDarkNavy,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(HajjDimens.SpaceSmall))

            Text(
                text = "Aplikasi memerlukan izin kamera untuk memindai kode QR pelacakan keluarga secara langsung.",
                style = TypographyElderlyBody,
                color = MutedTextSlate,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(HajjDimens.SpaceLarge))

            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HajjDimens.MinTouchTargetSize),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTrustBlue),
                shape = RoundedCornerShape(HajjDimens.CardCornerRadius)
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(HajjDimens.IconSmall)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Beri Izin Kamera",
                    style = TypographyButton
                )
            }
        }
    }
}

/**
 * Surface CameraX PreviewView beserta visual Viewfinder overlay dan ML Kit Barcode Analyzer.
 */
@Composable
private fun CameraPreviewWithOverlay(
    onQrDetected: (qrString: String) -> Unit,
    isPaused: Boolean,
    onRescanRequested: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasDetectedInternal by remember { mutableStateOf(false) }
    var isFlashlightOn by remember { mutableStateOf(false) }
    var cameraControl by remember { mutableStateOf<androidx.camera.core.CameraControl?>(null) }

    LaunchedEffect(isPaused) {
        if (!isPaused) {
            hasDetectedInternal = false
        }
    }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(lifecycleOwner) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HajjDimens.CardCornerRadius))
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    setOnTouchListener { view, event ->
                        when (event.action) {
                            MotionEvent.ACTION_DOWN -> true
                            MotionEvent.ACTION_UP -> {
                                val factory = meteringPointFactory
                                val point = factory.createPoint(event.x, event.y)
                                val action = FocusMeteringAction.Builder(point)
                                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                    .build()
                                cameraControl?.startFocusAndMetering(action)
                                view.performClick()
                                true
                            }
                            else -> false
                        }
                    }
                }

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()

                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    val barcodeOptions = BarcodeScannerOptions.Builder()
                        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                        .build()
                    val barcodeScanner = BarcodeScanning.getClient(barcodeOptions)

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        @OptIn(ExperimentalGetImage::class)
                        val mediaImage = imageProxy.image
                        if (mediaImage != null && !isPaused && !hasDetectedInternal) {
                            val inputImage = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.imageInfo.rotationDegrees
                            )
                            barcodeScanner.process(inputImage)
                                .addOnSuccessListener { barcodes ->
                                    for (barcode in barcodes) {
                                        val rawValue = barcode.rawValue
                                        if (!rawValue.isNullOrBlank() && !hasDetectedInternal && !isPaused) {
                                            hasDetectedInternal = true
                                            ContextCompat.getMainExecutor(ctx).execute {
                                                onQrDetected(rawValue)
                                            }
                                            break
                                        }
                                    }
                                }
                                .addOnFailureListener { e ->
                                    Log.e("CameraQrScanner", "ML Kit barcode scan failure", e)
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                }
                        } else {
                            imageProxy.close()
                        }
                    }

                    try {
                        cameraProvider.unbindAll()
                        val camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageAnalysis
                        )
                        cameraControl = camera.cameraControl
                    } catch (e: Exception) {
                        Log.e("CameraQrScanner", "Gagal mengikat lifecycle kamera", e)
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Overlay Viewfinder
        ViewfinderOverlay(
            modifier = Modifier.fillMaxSize()
        )

        // Tombol Lampu Kilat (Senter) di pojok atas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HajjDimens.SpaceSmall),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(
                onClick = {
                    val targetTorch = !isFlashlightOn
                    cameraControl?.enableTorch(targetTorch)
                    isFlashlightOn = targetTorch
                },
                modifier = Modifier
                    .size(HajjDimens.MinTouchTargetSize)
                    .clip(CircleShape)
                    .background(Color(0x80000000))
            ) {
                Icon(
                    imageVector = if (isFlashlightOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = if (isFlashlightOn) "Matikan Senter" else "Nyalakan Senter",
                    tint = if (isFlashlightOn) Color(0xFFFACC15) else SurfaceWhite
                )
            }
        }

        // Teks Petunjuk untuk Lansia di bagian bawah
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = HajjDimens.SpaceMedium, vertical = HajjDimens.SpaceSmall),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = Color(0xCC0C4A6E),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Text(
                    text = if (isPaused || hasDetectedInternal) {
                        "Kode QR Berhasil Terdeteksi"
                    } else {
                        "Arahkan kamera ke Kode QR Jemaah Haji"
                    },
                    style = TypographyElderlyBody.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = SurfaceWhite,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    textAlign = TextAlign.Center
                )
            }

            if (isPaused || hasDetectedInternal) {
                Button(
                    onClick = {
                        hasDetectedInternal = false
                        onRescanRequested?.invoke()
                    },
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentHajjGreen),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Pindai Ulang",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pindai Ulang",
                        style = TypographyButton.copy(fontSize = 14.sp)
                    )
                }
            }
        }
    }
}

/**
 * Overlay kotak bidik pemindaian dengan sudut hijau khas tema haji.
 */
@Composable
private fun ViewfinderOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val minDim = size.minDimension
        val boxWidth = (minDim * 0.70f).coerceIn(180.dp.toPx(), 280.dp.toPx())
        val boxHeight = boxWidth
        val left = (size.width - boxWidth) / 2f
        val top = ((size.height - boxHeight) / 2f) - 20.dp.toPx()
        val right = left + boxWidth
        val bottom = top + boxHeight
        val cornerRadiusPx = 16.dp.toPx()

        val cutoutPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(left, top, right, bottom),
                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                )
            )
        }

        // Gelapkan area di luar kotak bidik
        clipPath(cutoutPath, clipOp = ClipOp.Difference) {
            drawRect(color = Color(0x8A000000))
        }

        // Gambar 4 sudut hijau (AccentHajjGreen)
        val cornerLength = 32.dp.toPx()
        val strokeWidth = 5.dp.toPx()
        val cornerColor = AccentHajjGreen

        // Pojok Kiri Atas
        drawLine(cornerColor, Offset(left, top + cornerLength), Offset(left, top), strokeWidth, StrokeCap.Round)
        drawLine(cornerColor, Offset(left, top), Offset(left + cornerLength, top), strokeWidth, StrokeCap.Round)

        // Pojok Kanan Atas
        drawLine(cornerColor, Offset(right - cornerLength, top), Offset(right, top), strokeWidth, StrokeCap.Round)
        drawLine(cornerColor, Offset(right, top), Offset(right, top + cornerLength), strokeWidth, StrokeCap.Round)

        // Pojok Kiri Bawah
        drawLine(cornerColor, Offset(left, bottom - cornerLength), Offset(left, bottom), strokeWidth, StrokeCap.Round)
        drawLine(cornerColor, Offset(left, bottom), Offset(left + cornerLength, bottom), strokeWidth, StrokeCap.Round)

        // Pojok Kanan Bawah
        drawLine(cornerColor, Offset(right - cornerLength, bottom), Offset(right, bottom), strokeWidth, StrokeCap.Round)
        drawLine(cornerColor, Offset(right, bottom), Offset(right, bottom - cornerLength), strokeWidth, StrokeCap.Round)
    }
}
