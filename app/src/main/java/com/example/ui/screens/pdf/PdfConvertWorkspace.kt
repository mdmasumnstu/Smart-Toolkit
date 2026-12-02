package com.example.ui.screens.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.studioCardBorder
import com.example.util.OfficeConverterEngine
import com.example.util.PdfToolsEngine
import com.example.util.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PdfConvertWorkspace(tool: PdfToolType) {
    when (tool) {
        PdfToolType.JPG_TO_PDF -> JpgToPdfPanel()
        PdfToolType.PDF_TO_JPG -> PdfToJpgPanel()
        else -> SingleDocConverterPanel(tool = tool)
    }
}

@Composable
private fun SingleDocConverterPanel(tool: PdfToolType) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember(tool) { mutableStateOf<Uri?>(null) }
    var selectedName by remember(tool) { mutableStateOf("") }
    var pageCount by remember(tool) { mutableIntStateOf(0) }
    var embedScannedImages by remember(tool) { mutableStateOf(true) }
    var isProcessing by remember(tool) { mutableStateOf(false) }
    var errorMsg by remember(tool) { mutableStateOf<String?>(null) }
    var outputFile by remember(tool) { mutableStateOf<File?>(null) }
    var outputSummary by remember(tool) { mutableStateOf("") }

    val acceptedMimeTypes = when (tool) {
        PdfToolType.WORD_TO_PDF -> arrayOf(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "text/plain",
            "*/*"
        )
        PdfToolType.PPT_TO_PDF -> arrayOf(
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "*/*"
        )
        else -> arrayOf("application/pdf")
    }

    val outputMimeType = when (tool) {
        PdfToolType.PDF_TO_WORD -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        PdfToolType.PDF_TO_EXCEL -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        PdfToolType.PDF_TO_PPT -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        else -> "application/pdf"
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedUri = uri
            selectedName = PdfToolsEngine.getFileDisplayName(context, uri)
            outputFile = null
            errorMsg = null
            if (tool in listOf(PdfToolType.PDF_TO_WORD, PdfToolType.PDF_TO_EXCEL, PdfToolType.PDF_TO_PPT)) {
                scope.launch {
                    pageCount = try {
                        PdfToolsEngine.getPdfPageCount(context, uri)
                    } catch (_: Exception) {
                        0
                    }
                }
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
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                OutlinedButton(
                    onClick = { filePicker.launch(acceptedMimeTypes) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pdf_convert_pick_file_button")
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedName.isBlank()) {
                            when (tool) {
                                PdfToolType.WORD_TO_PDF -> "Select Word (.docx / .txt)"
                                PdfToolType.PPT_TO_PDF -> "Select PowerPoint (.pptx)"
                                else -> "Select PDF Document"
                            }
                        } else {
                            selectedName
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (selectedUri != null && pageCount > 0) {
                    Text(
                        text = "$pageCount page(s) detected",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (tool == PdfToolType.PDF_TO_WORD) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Include image fallback for scanned pages", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("Embeds rendered image when page has little text", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = embedScannedImages, onCheckedChange = { embedScannedImages = it })
                    }
                }

                Button(
                    onClick = {
                        val src = selectedUri ?: return@Button
                        scope.launch {
                            isProcessing = true
                            errorMsg = null
                            outputFile = null
                            try {
                                val base = selectedName.substringBeforeLast('.').ifBlank { "converted" }
                                val out = when (tool) {
                                    PdfToolType.PDF_TO_WORD -> {
                                        val dest = PdfToolsEngine.makeWorkOutputFile(context, "${base}_word.docx")
                                        OfficeConverterEngine.pdfToWordDocx(context, src, dest, embedScannedImages)
                                    }
                                    PdfToolType.PDF_TO_EXCEL -> {
                                        val dest = PdfToolsEngine.makeWorkOutputFile(context, "${base}_sheet.xlsx")
                                        OfficeConverterEngine.pdfToExcelXlsx(context, src, dest)
                                    }
                                    PdfToolType.PDF_TO_PPT -> {
                                        val dest = PdfToolsEngine.makeWorkOutputFile(context, "${base}_slides.pptx")
                                        OfficeConverterEngine.pdfToPptPptx(context, src, dest)
                                    }
                                    PdfToolType.WORD_TO_PDF -> {
                                        val dest = PdfToolsEngine.makeWorkOutputFile(context, "${base}_doc.pdf")
                                        OfficeConverterEngine.wordToPdf(context, src, dest)
                                    }
                                    PdfToolType.PPT_TO_PDF -> {
                                        val dest = PdfToolsEngine.makeWorkOutputFile(context, "${base}_slides.pdf")
                                        OfficeConverterEngine.pptToPdf(context, src, dest)
                                    }
                                    else -> throw IllegalStateException("Unsupported conversion")
                                }
                                outputFile = out
                                outputSummary = "Converted offline"
                            } catch (e: Exception) {
                                errorMsg = e.message ?: "Conversion failed"
                            } finally {
                                isProcessing = false
                            }
                        }
                    },
                    enabled = selectedUri != null && !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pdf_convert_execute_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Converting Offline...")
                    } else {
                        Text("Convert Now", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (errorMsg != null) {
            ErrorBanner(errorMsg!!)
        }

        outputFile?.let { file ->
            PdfResultOutputCard(
                outputFile = file,
                mimeType = outputMimeType,
                summaryText = outputSummary
            )
        }
    }
}

@Composable
private fun PdfToJpgPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf("") }
    var quality by remember { mutableIntStateOf(92) }
    var isProcessing by remember { mutableStateOf(false) }
    var jpgFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var previewThumbs by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedName = PdfToolsEngine.getFileDisplayName(context, uri)
            jpgFiles = emptyList()
            previewThumbs = emptyList()
            errorMsg = null
        }
    }

    val zipSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { destUri ->
        if (destUri != null && jpgFiles.isNotEmpty()) {
            scope.launch {
                val ok = PdfToolsEngine.zipFilesToUri(jpgFiles, context, destUri)
                ShareHelper.showToast(context, if (ok) "Saved ${jpgFiles.size} JPGs as ZIP" else "ZIP export failed")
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
                Text("PDF to JPG", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                OutlinedButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pdf_to_jpg_pick_button")
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(selectedName.ifBlank { "Select PDF Document" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = quality == 95,
                        onClick = { quality = 95 },
                        label = { Text("High (95%)") }
                    )
                    FilterChip(
                        selected = quality == 85,
                        onClick = { quality = 85 },
                        label = { Text("Balanced (85%)") }
                    )
                }

                Button(
                    onClick = {
                        val src = selectedUri ?: return@Button
                        scope.launch {
                            isProcessing = true
                            errorMsg = null
                            try {
                                val files = PdfToolsEngine.pdfToJpgFiles(context, src, targetWidth = 1440, quality = quality)
                                val thumbs = withContext(Dispatchers.Default) {
                                    files.take(20).mapNotNull { f ->
                                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                                        BitmapFactory.decodeFile(f.absolutePath, opts)
                                    }
                                }
                                jpgFiles = files
                                previewThumbs = thumbs
                            } catch (e: Exception) {
                                errorMsg = e.message ?: "Failed to render PDF pages"
                            } finally {
                                isProcessing = false
                            }
                        }
                    },
                    enabled = selectedUri != null && !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pdf_to_jpg_convert_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Rendering Pages...")
                    } else {
                        Text("Render Pages to JPG", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (errorMsg != null) ErrorBanner(errorMsg!!)

        if (jpgFiles.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = studioCardBorder(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${jpgFiles.size} Page Image(s) Ready", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(previewThumbs) { idx, bmp ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Page ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 100.dp, height = 140.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Page ${idx + 1}", fontSize = 11.sp)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    var savedCount = 0
                                    withContext(Dispatchers.IO) {
                                        jpgFiles.forEachIndexed { idx, file ->
                                            val bmp = BitmapFactory.decodeFile(file.absolutePath)
                                            if (bmp != null) {
                                                val ok = ShareHelper.saveBitmapToGallery(context, bmp, "PDF_Page_${idx + 1}")
                                                bmp.recycle()
                                                if (ok) savedCount++
                                            }
                                        }
                                    }
                                    ShareHelper.showToast(context, "Saved $savedCount page(s) to Gallery")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save All", fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                val base = selectedName.substringBeforeLast('.').ifBlank { "pdf_pages" }
                                zipSaveLauncher.launch("${base}_jpgs.zip")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export ZIP", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JpgToPdfPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var imageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var isProcessing by remember { mutableStateOf(false) }
    var outputFile by remember { mutableStateOf<File?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(25)
    ) { uris ->
        if (uris.isNotEmpty()) {
            imageUris = imageUris + uris
            outputFile = null
            errorMsg = null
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
                Text("JPG to PDF", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                FilledTonalButton(
                    onClick = {
                        multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("jpg_to_pdf_add_images_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Photos (${imageUris.size} selected)")
                }

                imageUris.forEachIndexed { idx, uri ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Image ${idx + 1}: ${PdfToolsEngine.getFileDisplayName(context, uri)}",
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val mutable = imageUris.toMutableList()
                                        val item = mutable.removeAt(idx)
                                        mutable.add(idx - 1, item)
                                        imageUris = mutable
                                    }
                                },
                                enabled = idx > 0,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (idx < imageUris.lastIndex) {
                                        val mutable = imageUris.toMutableList()
                                        val item = mutable.removeAt(idx)
                                        mutable.add(idx + 1, item)
                                        imageUris = mutable
                                    }
                                },
                                enabled = idx < imageUris.lastIndex,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    imageUris = imageUris.toMutableList().also { it.removeAt(idx) }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        scope.launch {
                            isProcessing = true
                            errorMsg = null
                            outputFile = null
                            try {
                                val out = PdfToolsEngine.makeWorkOutputFile(context, "Images_${System.currentTimeMillis()}.pdf")
                                outputFile = PdfToolsEngine.imagesToPdf(context, imageUris, out)
                            } catch (e: Exception) {
                                errorMsg = e.message ?: "Failed to build PDF"
                            } finally {
                                isProcessing = false
                            }
                        }
                    },
                    enabled = imageUris.isNotEmpty() && !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("jpg_to_pdf_create_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Creating PDF...")
                    } else {
                        Text("Create PDF (${imageUris.size} pages)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (errorMsg != null) ErrorBanner(errorMsg!!)

        outputFile?.let { file ->
            PdfResultOutputCard(
                outputFile = file,
                mimeType = "application/pdf",
                summaryText = "${imageUris.size} page PDF created"
            )
        }
    }
}

@Composable
internal fun ErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.width(10.dp))
            Text(message, color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 13.sp)
        }
    }
}
