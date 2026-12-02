package com.example.ui.screens.pdf

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CodeType
import com.example.ui.theme.studioCardBorder
import com.example.util.OfflineExportHelper
import com.example.util.OfflineOcrHelper
import com.example.util.PdfToolsEngine
import com.example.util.QrGenerator
import com.example.util.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PdfSecurityOcrWorkspace(
    tool: PdfToolType,
    onSaveToHistory: (content: String, format: String, type: CodeType, title: String) -> Unit
) {
    when (tool) {
        PdfToolType.PROTECT_PDF -> ProtectPdfPanel()
        PdfToolType.SIGN_PDF -> SignPdfPanel()
        PdfToolType.IMAGE_TO_TEXT -> ImageToTextPanel(onSaveToHistory = onSaveToHistory)
        else -> {}
    }
}

@Composable
private fun ProtectPdfPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var allowPrint by remember { mutableStateOf(true) }
    var allowCopy by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var outputFile by remember { mutableStateOf<File?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedName = PdfToolsEngine.getFileDisplayName(context, uri)
            outputFile = null
            errorMsg = null
        }
    }

    val passwordsMatch = password.isNotBlank() && password == confirmPassword

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = studioCardBorder(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Protect PDF", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                OutlinedButton(
                    onClick = { picker.launch(arrayOf("application/pdf")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("protect_pdf_pick_button")
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(selectedName.ifBlank { "Select PDF Document" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Document Password") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password"
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("protect_pdf_password_input")
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm Password") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    isError = confirmPassword.isNotEmpty() && !passwordsMatch,
                    supportingText = {
                        if (confirmPassword.isNotEmpty() && !passwordsMatch) {
                            Text("Passwords do not match")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("protect_pdf_confirm_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Allow Printing", fontSize = 13.sp)
                    Switch(checked = allowPrint, onCheckedChange = { allowPrint = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Allow Text Copying", fontSize = 13.sp)
                    Switch(checked = allowCopy, onCheckedChange = { allowCopy = it })
                }

                Button(
                    onClick = {
                        val src = selectedUri ?: return@Button
                        scope.launch {
                            isProcessing = true
                            errorMsg = null
                            outputFile = null
                            try {
                                val base = selectedName.substringBeforeLast('.').ifBlank { "protected" }
                                val out = PdfToolsEngine.makeWorkOutputFile(context, "${base}_protected.pdf")
                                outputFile = PdfToolsEngine.protectPdf(
                                    context = context,
                                    uri = src,
                                    userPassword = password,
                                    ownerPassword = password,
                                    allowPrint = allowPrint,
                                    allowCopy = allowCopy,
                                    outputFile = out
                                )
                            } catch (e: Exception) {
                                errorMsg = e.message ?: "Failed to encrypt PDF"
                            } finally {
                                isProcessing = false
                            }
                        }
                    },
                    enabled = selectedUri != null && passwordsMatch && !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("protect_pdf_execute_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Encrypting...")
                    } else {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Encrypt PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (errorMsg != null) ErrorBanner(errorMsg!!)
        outputFile?.let { file ->
            PdfResultOutputCard(outputFile = file, mimeType = "application/pdf", summaryText = "128-bit password encrypted")
        }
    }
}

@Composable
private fun SignPdfPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf("") }
    var totalPages by remember { mutableIntStateOf(0) }
    var selectedPageIdx by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Normalized strokes [0f..1f]
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var padSize by remember { mutableStateOf(IntSize(1, 1)) }
    var inkColor by remember { mutableStateOf(Color(0xFF0F172A)) }
    var sigCenterX by remember { mutableFloatStateOf(0.72f) }
    var sigCenterY by remember { mutableFloatStateOf(0.84f) }
    var sigNormWidth by remember { mutableFloatStateOf(0.28f) }

    var isProcessing by remember { mutableStateOf(false) }
    var outputFile by remember { mutableStateOf<File?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedName = PdfToolsEngine.getFileDisplayName(context, uri)
            selectedPageIdx = 0
            outputFile = null
            errorMsg = null
            scope.launch {
                totalPages = try {
                    PdfToolsEngine.getPdfPageCount(context, uri)
                } catch (_: Exception) {
                    0
                }
            }
        }
    }

    LaunchedEffect(selectedUri, selectedPageIdx) {
        val src = selectedUri ?: return@LaunchedEffect
        pageBitmap = try {
            PdfToolsEngine.renderSinglePdfPage(context, src, selectedPageIdx, maxWidth = 900)
        } catch (_: Exception) {
            null
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = studioCardBorder(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Sign PDF", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                OutlinedButton(
                    onClick = { picker.launch(arrayOf("application/pdf")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_pdf_pick_button")
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(selectedName.ifBlank { "Select PDF Document" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                // Signature Pad
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Draw Signature", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(Color(0xFF0F172A), Color(0xFF1D4ED8), Color(0xFFDC2626)).forEach { col ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { inkColor = col },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(if (inkColor == col) 2.5.dp else 1.dp, Color.Gray, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (inkColor == col) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                strokes.clear()
                                currentStroke = emptyList()
                            },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", fontSize = 11.sp)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .onSizeChanged { padSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = padSize.width.coerceAtLeast(1).toFloat()
                                    val h = padSize.height.coerceAtLeast(1).toFloat()
                                    currentStroke = listOf(Offset((offset.x / w).coerceIn(0f, 1f), (offset.y / h).coerceIn(0f, 1f)))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val w = padSize.width.coerceAtLeast(1).toFloat()
                                    val h = padSize.height.coerceAtLeast(1).toFloat()
                                    currentStroke = currentStroke + Offset(
                                        (change.position.x / w).coerceIn(0f, 1f),
                                        (change.position.y / h).coerceIn(0f, 1f)
                                    )
                                },
                                onDragEnd = {
                                    if (currentStroke.isNotEmpty()) {
                                        strokes.add(currentStroke)
                                        currentStroke = emptyList()
                                    }
                                },
                                onDragCancel = { currentStroke = emptyList() }
                            )
                        }
                        .testTag("sign_pdf_pad")
                ) {
                    if (strokes.isEmpty() && currentStroke.isEmpty()) {
                        Text(
                            text = "Sign here with your finger",
                            fontSize = 12.sp,
                            color = Color.Gray.copy(alpha = 0.7f),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val allStrokes = if (currentStroke.isNotEmpty()) strokes + listOf(currentStroke) else strokes
                        for (s in allStrokes) {
                            if (s.size == 1) {
                                drawCircle(inkColor, radius = 3.dp.toPx(), center = Offset(s[0].x * size.width, s[0].y * size.height))
                            } else if (s.size > 1) {
                                val path = Path().apply {
                                    moveTo(s[0].x * size.width, s[0].y * size.height)
                                    for (i in 1 until s.size) {
                                        lineTo(s[i].x * size.width, s[i].y * size.height)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = inkColor,
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }

                if (totalPages > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Target Page: ${selectedPageIdx + 1} / $totalPages", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { if (selectedPageIdx > 0) selectedPageIdx-- },
                                enabled = selectedPageIdx > 0,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Prev") }
                            OutlinedButton(
                                onClick = { if (selectedPageIdx < totalPages - 1) selectedPageIdx++ },
                                enabled = selectedPageIdx < totalPages - 1,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Next") }
                        }
                    }
                }

                pageBitmap?.let { bmp ->
                    Text("Tap anywhere on the page preview to move signature:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.55f, 1.6f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(ratio)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    sigCenterX = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.12f, 0.88f)
                                    sigCenterY = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                                }
                            }
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "PDF Page Preview",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val boxW = size.width * sigNormWidth
                            val boxH = boxW * 0.42f
                            val left = (sigCenterX * size.width - boxW / 2f).coerceIn(0f, size.width - boxW)
                            val top = (sigCenterY * size.height - boxH / 2f).coerceIn(0f, size.height - boxH)
                            drawRect(
                                color = Color(0xFF2563EB).copy(alpha = 0.14f),
                                topLeft = Offset(left, top),
                                size = androidx.compose.ui.geometry.Size(boxW, boxH)
                            )
                            drawRect(
                                color = Color(0xFF2563EB),
                                topLeft = Offset(left, top),
                                size = androidx.compose.ui.geometry.Size(boxW, boxH),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                }

                Text("Signature Width: ${(sigNormWidth * 100).toInt()}%", fontSize = 12.sp)
                Slider(value = sigNormWidth, onValueChange = { sigNormWidth = it }, valueRange = 0.15f..0.55f)

                Button(
                    onClick = {
                        val src = selectedUri ?: return@Button
                        scope.launch {
                            isProcessing = true
                            errorMsg = null
                            outputFile = null
                            try {
                                val sigBmp = withContext(Dispatchers.Default) {
                                    renderSignatureBitmap(strokes.toList(), inkColor.toArgb())
                                }
                                val base = selectedName.substringBeforeLast('.').ifBlank { "signed" }
                                val out = PdfToolsEngine.makeWorkOutputFile(context, "${base}_signed.pdf")
                                outputFile = PdfToolsEngine.signPdf(
                                    context = context,
                                    uri = src,
                                    pageIndex = selectedPageIdx,
                                    signatureBitmap = sigBmp,
                                    normCenterX = sigCenterX,
                                    normCenterY = sigCenterY,
                                    normWidth = sigNormWidth,
                                    outputFile = out
                                )
                                sigBmp.recycle()
                            } catch (e: Exception) {
                                errorMsg = e.message ?: "Failed to sign PDF"
                            } finally {
                                isProcessing = false
                            }
                        }
                    },
                    enabled = selectedUri != null && strokes.isNotEmpty() && !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_pdf_execute_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Signing PDF...")
                    } else {
                        Text("Embed Signature & Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (errorMsg != null) ErrorBanner(errorMsg!!)
        outputFile?.let { file ->
            PdfResultOutputCard(outputFile = file, mimeType = "application/pdf", summaryText = "Signed page ${selectedPageIdx + 1}")
        }
    }
}

private fun renderSignatureBitmap(strokes: List<List<Offset>>, colorArgb: Int): Bitmap {
    val w = 640
    val h = 260
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    bmp.eraseColor(android.graphics.Color.TRANSPARENT)
    val canvas = AndroidCanvas(bmp)
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = AndroidPaint.Style.STROKE
        strokeWidth = 9f
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }
    for (s in strokes) {
        if (s.size == 1) {
            canvas.drawCircle(s[0].x * w, s[0].y * h, 5f, paint)
        } else if (s.size > 1) {
            val path = AndroidPath().apply {
                moveTo(s[0].x * w, s[0].y * h)
                for (i in 1 until s.size) {
                    lineTo(s[i].x * w, s[i].y * h)
                }
            }
            canvas.drawPath(path, paint)
        }
    }
    return bmp
}

@Composable
private fun ImageToTextPanel(
    onSaveToHistory: (content: String, format: String, type: CodeType, title: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var extractedText by remember { mutableStateOf("") }
    var statsLabel by remember { mutableStateOf("") }
    var isScanning by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            extractedText = ""
            errorMsg = null
            scope.launch {
                isScanning = true
                try {
                    val ocr = OfflineOcrHelper.recognizeTextFromUri(context, uri)
                    extractedText = ocr.fullText
                    statsLabel = if (ocr.fullText.isBlank()) {
                        "No readable text detected in this image"
                    } else {
                        "${ocr.blockCount} block(s) • ${ocr.lineCount} line(s) • ${ocr.fullText.length} chars"
                    }
                } catch (e: Exception) {
                    errorMsg = e.message ?: "OCR scan failed"
                } finally {
                    isScanning = false
                }
            }
        }
    }

    val saveTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { destUri ->
        if (destUri != null && extractedText.isNotBlank()) {
            scope.launch {
                val ok = OfflineExportHelper.writeTextToUri(context, destUri, extractedText)
                ShareHelper.showToast(context, if (ok) "Saved extracted text" else "Failed to save .txt")
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = studioCardBorder(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Image to Text (Offline OCR)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                Button(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("image_to_text_pick_button")
                ) {
                    Icon(Icons.Default.Image, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (selectedUri == null) "Pick Image for OCR" else "Pick Another Image", fontWeight = FontWeight.Bold)
                }

                if (isScanning) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Recognizing text offline...", fontSize = 13.sp)
                    }
                }

                if (statsLabel.isNotBlank()) {
                    Text(statsLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                }

                if (extractedText.isNotBlank() || (!isScanning && selectedUri != null)) {
                    OutlinedTextField(
                        value = extractedText,
                        onValueChange = { extractedText = it },
                        label = { Text("Extracted Text") },
                        minLines = 5,
                        maxLines = 12,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("image_to_text_result_input")
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { ShareHelper.copyToClipboard(context, extractedText, "OCR Text") },
                            enabled = extractedText.isNotBlank(),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy", fontSize = 12.sp)
                        }
                        FilledTonalButton(
                            onClick = { ShareHelper.shareText(context, extractedText, "Share Extracted Text") },
                            enabled = extractedText.isNotBlank(),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share", fontSize = 12.sp)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { saveTxtLauncher.launch("ocr_text_${System.currentTimeMillis()}.txt") },
                            enabled = extractedText.isNotBlank(),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save .TXT", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val qr = withContext(Dispatchers.Default) {
                                        QrGenerator.generateQrBitmap(extractedText.take(1500), size = 700)
                                    }
                                    if (qr != null) {
                                        ShareHelper.saveBitmapToGalleryAsync(context, qr, "OCR_QR")
                                        onSaveToHistory(extractedText, "OCR_TEXT", CodeType.TEXT, "Image to Text OCR")
                                    }
                                }
                            },
                            enabled = extractedText.isNotBlank(),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save QR", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        if (errorMsg != null) ErrorBanner(errorMsg!!)
    }
}
