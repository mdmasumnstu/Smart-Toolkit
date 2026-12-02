package com.example.ui.screens.pdf

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.studioCardBorder
import com.example.util.PdfPagePlan
import com.example.util.PdfToolsEngine
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun PdfOrganizeWorkspace(tool: PdfToolType) {
    when (tool) {
        PdfToolType.MERGE_PDF -> MergePdfPanel()
        PdfToolType.SPLIT_PDF -> SplitPdfPanel()
        PdfToolType.ADD_WATERMARK -> WatermarkPdfPanel()
        else -> PageEditorPanel(tool = tool)
    }
}

@Composable
private fun MergePdfPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pdfUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var isProcessing by remember { mutableStateOf(false) }
    var outputFile by remember { mutableStateOf<File?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            pdfUris = pdfUris + uris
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
                Text("Merge PDF", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                FilledTonalButton(
                    onClick = { multiPicker.launch(arrayOf("application/pdf")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("merge_pdf_add_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add PDF Files (${pdfUris.size} selected)")
                }

                pdfUris.forEachIndexed { idx, uri ->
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
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${idx + 1}. ${PdfToolsEngine.getFileDisplayName(context, uri)}",
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val list = pdfUris.toMutableList()
                                        val item = list.removeAt(idx)
                                        list.add(idx - 1, item)
                                        pdfUris = list
                                    }
                                },
                                enabled = idx > 0,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (idx < pdfUris.lastIndex) {
                                        val list = pdfUris.toMutableList()
                                        val item = list.removeAt(idx)
                                        list.add(idx + 1, item)
                                        pdfUris = list
                                    }
                                },
                                enabled = idx < pdfUris.lastIndex,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { pdfUris = pdfUris.toMutableList().also { it.removeAt(idx) } },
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
                                val out = PdfToolsEngine.makeWorkOutputFile(context, "Merged_${System.currentTimeMillis()}.pdf")
                                outputFile = PdfToolsEngine.mergePdfs(context, pdfUris, out)
                            } catch (e: Exception) {
                                errorMsg = e.message ?: "Failed to merge PDFs"
                            } finally {
                                isProcessing = false
                            }
                        }
                    },
                    enabled = pdfUris.size >= 2 && !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("merge_pdf_execute_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Merging...")
                    } else {
                        Text("Merge ${pdfUris.size} PDFs", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (errorMsg != null) ErrorBanner(errorMsg!!)
        outputFile?.let { file ->
            PdfResultOutputCard(outputFile = file, mimeType = "application/pdf", summaryText = "Merged ${pdfUris.size} PDFs")
        }
    }
}

@Composable
private fun SplitPdfPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf("") }
    var pageCount by remember { mutableIntStateOf(0) }
    var splitMode by remember { mutableIntStateOf(0) } // 0 = range to PDF, 1 = every page to ZIP
    var rangeText by remember { mutableStateOf("1-2") }
    var isProcessing by remember { mutableStateOf(false) }
    var outputFile by remember { mutableStateOf<File?>(null) }
    var outputMime by remember { mutableStateOf("application/pdf") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedName = PdfToolsEngine.getFileDisplayName(context, uri)
            outputFile = null
            errorMsg = null
            scope.launch {
                pageCount = try {
                    PdfToolsEngine.getPdfPageCount(context, uri)
                } catch (_: Exception) {
                    0
                }
                if (pageCount > 0) {
                    rangeText = if (pageCount >= 2) "1-${(pageCount / 2).coerceAtLeast(1)}" else "1"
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
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Split PDF", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                OutlinedButton(
                    onClick = { picker.launch(arrayOf("application/pdf")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("split_pdf_pick_button")
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(selectedName.ifBlank { "Select PDF Document" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (pageCount > 0) {
                    Text("Total Pages: $pageCount", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = splitMode == 0,
                        onClick = { splitMode = 0 },
                        label = { Text("Extract Range") }
                    )
                    FilterChip(
                        selected = splitMode == 1,
                        onClick = { splitMode = 1 },
                        label = { Text("All Pages (ZIP)") }
                    )
                }

                if (splitMode == 0) {
                    OutlinedTextField(
                        value = rangeText,
                        onValueChange = { rangeText = it },
                        label = { Text("Page Ranges (e.g. 1-3, 5)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("split_pdf_range_input")
                    )
                }

                Button(
                    onClick = {
                        val src = selectedUri ?: return@Button
                        scope.launch {
                            isProcessing = true
                            errorMsg = null
                            outputFile = null
                            try {
                                val base = selectedName.substringBeforeLast('.').ifBlank { "split" }
                                if (splitMode == 0) {
                                    val pages = PdfToolsEngine.parsePageRange(rangeText, pageCount.coerceAtLeast(100))
                                    if (pages.isEmpty()) throw IllegalArgumentException("Enter valid page numbers (1 to $pageCount)")
                                    val out = PdfToolsEngine.makeWorkOutputFile(context, "${base}_split.pdf")
                                    outputMime = "application/pdf"
                                    outputFile = PdfToolsEngine.splitPdfByPages(context, src, pages, out)
                                } else {
                                    val out = PdfToolsEngine.makeWorkOutputFile(context, "${base}_pages.zip")
                                    outputMime = "application/zip"
                                    outputFile = PdfToolsEngine.splitPdfEveryPageToZip(context, src, out)
                                }
                            } catch (e: Exception) {
                                errorMsg = e.message ?: "Split failed"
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
                        .testTag("split_pdf_execute_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Splitting...")
                    } else {
                        Text(if (splitMode == 0) "Extract Pages to PDF" else "Split Every Page (ZIP)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (errorMsg != null) ErrorBanner(errorMsg!!)
        outputFile?.let { file ->
            PdfResultOutputCard(outputFile = file, mimeType = outputMime, summaryText = "Split completed")
        }
    }
}

private data class EditablePageState(
    val id: Int,
    val originalIndex: Int,
    val rotationDeg: Int = 0,
    val markedDeleted: Boolean = false
)

@Composable
private fun PageEditorPanel(tool: PdfToolType) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember(tool) { mutableStateOf<Uri?>(null) }
    var selectedName by remember(tool) { mutableStateOf("") }
    var thumbs by remember(tool) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var pages by remember(tool) { mutableStateOf<List<EditablePageState>>(emptyList()) }
    var isLoadingThumbs by remember(tool) { mutableStateOf(false) }
    var isProcessing by remember(tool) { mutableStateOf(false) }
    var outputFile by remember(tool) { mutableStateOf<File?>(null) }
    var errorMsg by remember(tool) { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedName = PdfToolsEngine.getFileDisplayName(context, uri)
            outputFile = null
            errorMsg = null
            scope.launch {
                isLoadingThumbs = true
                try {
                    val rendered = PdfToolsEngine.renderPdfThumbnails(context, uri, maxWidth = 220, maxPages = 60)
                    thumbs = rendered
                    pages = rendered.indices.map { idx -> EditablePageState(id = idx, originalIndex = idx) }
                } catch (e: Exception) {
                    errorMsg = e.message ?: "Unable to open PDF"
                } finally {
                    isLoadingThumbs = false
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
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tool.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                OutlinedButton(
                    onClick = { picker.launch(arrayOf("application/pdf")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("page_editor_pick_button")
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(selectedName.ifBlank { "Select PDF Document" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (isLoadingThumbs) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Loading page previews...", fontSize = 12.sp)
                    }
                }

                if (pages.isNotEmpty()) {
                    if (tool == PdfToolType.ROTATE_PDF) {
                        FilledTonalButton(
                            onClick = {
                                pages = pages.map { it.copy(rotationDeg = (it.rotationDeg + 90) % 360) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Rotate All Pages +90°")
                        }
                    }

                    val keptCount = pages.count { !it.markedDeleted }
                    Text(
                        text = if (tool == PdfToolType.DELETE_PAGES) "Keeping $keptCount of ${pages.size} pages" else "${pages.size} page(s) in sequence",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(pages, key = { index, item -> "${item.id}_$index" }) { index, pageState ->
                            val bmp = thumbs.getOrNull(pageState.originalIndex)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (pageState.markedDeleted) Color(0xFFEF4444).copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .width(164.dp)
                                    .border(
                                        width = if (pageState.markedDeleted || pageState.rotationDeg != 0) 2.dp else 1.dp,
                                        color = when {
                                            pageState.markedDeleted -> Color(0xFFEF4444)
                                            pageState.rotationDeg != 0 -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        when (tool) {
                                            PdfToolType.ROTATE_PDF -> {
                                                pages = pages.toMutableList().also {
                                                    it[index] = pageState.copy(rotationDeg = (pageState.rotationDeg + 90) % 360)
                                                }
                                            }
                                            PdfToolType.DELETE_PAGES -> {
                                                pages = pages.toMutableList().also {
                                                    it[index] = pageState.copy(markedDeleted = !pageState.markedDeleted)
                                                }
                                            }
                                            else -> {}
                                        }
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 96.dp, height = 128.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Page ${pageState.originalIndex + 1}",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .size(90.dp, 122.dp)
                                                    .graphicsLayer {
                                                        rotationZ = pageState.rotationDeg.toFloat()
                                                        alpha = if (pageState.markedDeleted) 0.35f else 1f
                                                    }
                                            )
                                        }
                                        if (pageState.markedDeleted) {
                                            Icon(Icons.Default.Delete, contentDescription = "Deleted", tint = Color(0xFFEF4444), modifier = Modifier.size(34.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = buildString {
                                            append("P${pageState.originalIndex + 1}")
                                            if (pageState.rotationDeg != 0) append(" (${pageState.rotationDeg}°)")
                                            if (pageState.markedDeleted) append(" • Del")
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (tool == PdfToolType.ORGANIZE_PDF) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    if (index > 0) {
                                                        val list = pages.toMutableList()
                                                        val item = list.removeAt(index)
                                                        list.add(index - 1, item)
                                                        pages = list
                                                    }
                                                },
                                                enabled = index > 0,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(48.dp)
                                            ) {
                                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move earlier", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (index < pages.lastIndex) {
                                                        val list = pages.toMutableList()
                                                        val item = list.removeAt(index)
                                                        list.add(index + 1, item)
                                                        pages = list
                                                    }
                                                },
                                                enabled = index < pages.lastIndex,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(48.dp)
                                            ) {
                                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move later", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = {
                                                    val nextId = (pages.maxOfOrNull { it.id } ?: 0) + 1
                                                    pages = pages.toMutableList().also {
                                                        it.add(index + 1, pageState.copy(id = nextId))
                                                    }
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(48.dp)
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(17.dp))
                                            }
                                        }
                                    }
                                }
                            }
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
                                    val plan = pages.filter { !it.markedDeleted }
                                        .map { PdfPagePlan(it.originalIndex, it.rotationDeg) }
                                    if (plan.isEmpty()) throw IllegalStateException("At least 1 page must remain in the PDF")
                                    val base = selectedName.substringBeforeLast('.').ifBlank { "edited" }
                                    val out = PdfToolsEngine.makeWorkOutputFile(context, "${base}_${tool.name.lowercase()}.pdf")
                                    outputFile = PdfToolsEngine.applyPagePlan(context, src, plan, out)
                                } catch (e: Exception) {
                                    errorMsg = e.message ?: "Failed to save PDF"
                                } finally {
                                    isProcessing = false
                                }
                            }
                        },
                        enabled = !isProcessing && pages.any { !it.markedDeleted },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("page_editor_save_button")
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Saving PDF...")
                        } else {
                            Text("Save Updated PDF", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (errorMsg != null) ErrorBanner(errorMsg!!)
        outputFile?.let { file ->
            PdfResultOutputCard(outputFile = file, mimeType = "application/pdf", summaryText = "${pages.count { !it.markedDeleted }} page(s) saved")
        }
    }
}

@Composable
private fun WatermarkPdfPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf("") }
    var watermarkText by remember { mutableStateOf("CONFIDENTIAL") }
    var opacity by remember { mutableFloatStateOf(0.28f) }
    var fontSize by remember { mutableFloatStateOf(48f) }
    var diagonal by remember { mutableStateOf(true) }
    var selectedColorIdx by remember { mutableIntStateOf(0) }

    val colorChoices = listOf(
        Triple(0.85f, 0.15f, 0.15f) to Color(0xFFDC2626),
        Triple(0.15f, 0.39f, 0.92f) to Color(0xFF2563EB),
        Triple(0.35f, 0.35f, 0.40f) to Color(0xFF52525B),
        Triple(0.05f, 0.58f, 0.40f) to Color(0xFF059669)
    )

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

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = studioCardBorder(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Add Watermark", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                OutlinedButton(
                    onClick = { picker.launch(arrayOf("application/pdf")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("watermark_pick_button")
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(selectedName.ifBlank { "Select PDF Document" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedTextField(
                    value = watermarkText,
                    onValueChange = { watermarkText = it },
                    label = { Text("Watermark Text") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("watermark_text_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("CONFIDENTIAL", "DRAFT", "COPY", "PAID").forEach { preset ->
                        FilterChip(
                            selected = watermarkText == preset,
                            onClick = { watermarkText = preset },
                            label = { Text(preset, fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Diagonal 45° Stamp", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Switch(checked = diagonal, onCheckedChange = { diagonal = it })
                }

                Text("Opacity: ${(opacity * 100).toInt()}%", fontSize = 12.sp)
                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.10f..0.85f)

                Text("Font Size: ${fontSize.toInt()} pt", fontSize = 12.sp)
                Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 20f..84f)

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Color:", fontSize = 12.sp, modifier = Modifier.padding(end = 4.dp))
                    colorChoices.forEachIndexed { idx, (_, uiColor) ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedColorIdx = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(uiColor)
                                    .border(
                                        width = if (selectedColorIdx == idx) 3.dp else 1.dp,
                                        color = if (selectedColorIdx == idx) MaterialTheme.colorScheme.onSurface else Color.LightGray,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedColorIdx == idx) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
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
                                val base = selectedName.substringBeforeLast('.').ifBlank { "watermarked" }
                                val out = PdfToolsEngine.makeWorkOutputFile(context, "${base}_watermarked.pdf")
                                outputFile = PdfToolsEngine.addWatermark(
                                    context = context,
                                    uri = src,
                                    watermarkText = watermarkText,
                                    opacity = opacity,
                                    fontSize = fontSize,
                                    colorRgb = colorChoices[selectedColorIdx].first,
                                    diagonal = diagonal,
                                    outputFile = out
                                )
                            } catch (e: Exception) {
                                errorMsg = e.message ?: "Failed to add watermark"
                            } finally {
                                isProcessing = false
                            }
                        }
                    },
                    enabled = selectedUri != null && watermarkText.isNotBlank() && !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("watermark_apply_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Applying Watermark...")
                    } else {
                        Text("Apply Watermark", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (errorMsg != null) ErrorBanner(errorMsg!!)
        outputFile?.let { file ->
            PdfResultOutputCard(outputFile = file, mimeType = "application/pdf", summaryText = "Watermark added")
        }
    }
}
