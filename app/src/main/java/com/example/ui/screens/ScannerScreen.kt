package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.IdCardData
import com.example.ui.components.BatchReviewDialog
import com.example.ui.components.CameraPreviewView
import com.example.ui.components.IdCardResultDialog
import com.example.ui.components.ScanMode
import com.example.ui.components.ScannerOverlay
import com.example.util.BitmapUtils
import androidx.compose.runtime.DisposableEffect
import com.example.util.ParsedBarcodeResult
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.launch

@Composable
fun ScannerScreen(
    isTorchOn: Boolean,
    isFrontCamera: Boolean,
    zoomRatio: Float,
    onToggleTorch: () -> Unit,
    onSwitchCamera: () -> Unit,
    onZoomChange: (Float) -> Unit,
    onBarcodeDetected: (Barcode) -> Unit,
    onImageSelected: (Bitmap) -> Unit,
    onBack: () -> Unit,
    scanMode: ScanMode = ScanMode.SINGLE,
    onScanModeChange: (ScanMode) -> Unit = {},
    batchItems: List<ParsedBarcodeResult> = emptyList(),
    lastBatchFeedback: String? = null,
    onDeleteBatchItem: (Int) -> Unit = {},
    onSaveBatchAll: () -> Unit = {},
    onClearBatch: () -> Unit = {},
    onCaptureIdCardBitmap: (Bitmap) -> Unit = {},
    activeIdCard: IdCardData? = null,
    isIdCardAnalyzing: Boolean = false,
    onSaveIdCard: (IdCardData) -> Unit = {},
    onDismissIdCard: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showBatchDialog by remember { mutableStateOf(false) }
    var captureFrameProvider by remember { mutableStateOf<(() -> Bitmap?)?>(null) }
    var highlightTrigger by remember { mutableStateOf(0L) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bitmap = BitmapUtils.decodeSampledBitmapFromUri(context, uri, maxDimension = 1600)
                if (bitmap != null) {
                    if (scanMode == ScanMode.ID_CARD) {
                        onCaptureIdCardBitmap(bitmap)
                    } else {
                        onImageSelected(bitmap)
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCameraPermission) {
            // Live CameraX Feed
            CameraPreviewView(
                isTorchOn = isTorchOn,
                isFrontCamera = isFrontCamera,
                zoomRatio = zoomRatio,
                onBarcodeDetected = { barcode ->
                    highlightTrigger = System.currentTimeMillis()
                    try {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    onBarcodeDetected(barcode)
                },
                isBatchMode = scanMode == ScanMode.BATCH,
                isScanPaused = showBatchDialog || activeIdCard != null || isIdCardAnalyzing,
                onCaptureReady = { provider ->
                    captureFrameProvider = provider
                }
            )

            // Scanning Overlay with corners, laser line, zoom slider, mode selector, batch badge
            ScannerOverlay(
                isTorchOn = isTorchOn,
                onToggleTorch = onToggleTorch,
                onSwitchCamera = onSwitchCamera,
                onPickImage = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onBack = onBack,
                zoomRatio = zoomRatio,
                onZoomChange = onZoomChange,
                scanMode = scanMode,
                onScanModeChange = onScanModeChange,
                batchCount = batchItems.size,
                onOpenBatchReview = { showBatchDialog = true },
                lastScannedFeedback = lastBatchFeedback,
                highlightTrigger = highlightTrigger,
                onCaptureIdCard = {
                    val frameBmp = captureFrameProvider?.invoke()
                    if (frameBmp != null) {
                        onCaptureIdCardBitmap(frameBmp)
                    } else {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                }
            )

            // ID Card AI Analyzing Loading Overlay
            if (isIdCardAnalyzing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.75f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF38BDF8),
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Scanning ID Card Locally...",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Extracting document type, name, ID number, and dates",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Batch Review Dialog
            if (showBatchDialog) {
                BatchReviewDialog(
                    items = batchItems,
                    onDismiss = { showBatchDialog = false },
                    onDeleteItem = { index -> onDeleteBatchItem(index) },
                    onSaveAll = { onSaveBatchAll() },
                    onClearAll = { onClearBatch() }
                )
            }

            // ID Card Result Dialog
            if (activeIdCard != null) {
                IdCardResultDialog(
                    idCardData = activeIdCard,
                    onDismiss = onDismissIdCard,
                    onSaveToHistory = onSaveIdCard
                )
            }
        } else {
            // Permission Request Fallback State
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(Color(0xFF1E293B), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = Color(0xFF60A5FA),
                        modifier = Modifier.size(40.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Camera Permission Needed",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "To scan QR codes, barcodes, and ID cards with your device camera in real-time, please grant camera permission.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.testTag("grant_camera_permission_button")
                ) {
                    Text("Grant Permission")
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("scan_from_gallery_fallback_button")
                ) {
                    Icon(imageVector = Icons.Default.Image, contentDescription = null)
                    Text(" Scan from Gallery", color = Color.White)
                }

                Spacer(modifier = Modifier.height(12.dp))

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.1f), CircleShape)
                        .testTag("scanner_denied_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
