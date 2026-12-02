package com.example.ui.screens.pdf

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.studioCardBorder
import com.example.util.PdfToolsEngine
import com.example.util.ShareHelper
import kotlinx.coroutines.launch
import java.io.File

enum class PdfToolCategory(val label: String) {
    ALL("All Tools"),
    CONVERT("Convert"),
    ORGANIZE("Organize & Edit"),
    SECURITY_OCR("Security & OCR")
}

enum class PdfToolType(
    val title: String,
    val subtitle: String,
    val category: PdfToolCategory,
    val icon: ImageVector,
    val accentColor: Color
) {
    PDF_TO_WORD(
        title = "PDF to Word",
        subtitle = "Convert PDF to .docx",
        category = PdfToolCategory.CONVERT,
        icon = Icons.Default.Description,
        accentColor = Color(0xFF2563EB)
    ),
    PDF_TO_JPG(
        title = "PDF to JPG",
        subtitle = "Export pages as JPG",
        category = PdfToolCategory.CONVERT,
        icon = Icons.Default.Collections,
        accentColor = Color(0xFF0891B2)
    ),
    WORD_TO_PDF(
        title = "Word to PDF",
        subtitle = "Convert .docx to PDF",
        category = PdfToolCategory.CONVERT,
        icon = Icons.Default.PictureAsPdf,
        accentColor = Color(0xFF1D4ED8)
    ),
    IMAGE_TO_TEXT(
        title = "Image to Text",
        subtitle = "Offline OCR text scan",
        category = PdfToolCategory.SECURITY_OCR,
        icon = Icons.Default.ImageSearch,
        accentColor = Color(0xFF059669)
    ),
    JPG_TO_PDF(
        title = "JPG to PDF",
        subtitle = "Photos to multi-page PDF",
        category = PdfToolCategory.CONVERT,
        icon = Icons.Default.AutoFixHigh,
        accentColor = Color(0xFF0D9488)
    ),
    PDF_TO_EXCEL(
        title = "PDF to Excel",
        subtitle = "Extract tables to .xlsx",
        category = PdfToolCategory.CONVERT,
        icon = Icons.Default.TableChart,
        accentColor = Color(0xFF16A34A)
    ),
    PDF_TO_PPT(
        title = "PDF to PPT",
        subtitle = "PDF pages to .pptx slides",
        category = PdfToolCategory.CONVERT,
        icon = Icons.Default.Slideshow,
        accentColor = Color(0xFFEA580C)
    ),
    PPT_TO_PDF(
        title = "PPT to PDF",
        subtitle = "Convert .pptx to PDF",
        category = PdfToolCategory.CONVERT,
        icon = Icons.Default.PictureAsPdf,
        accentColor = Color(0xFFDC2626)
    ),
    MERGE_PDF(
        title = "Merge PDF",
        subtitle = "Combine multiple PDFs",
        category = PdfToolCategory.ORGANIZE,
        icon = Icons.AutoMirrored.Filled.MergeType,
        accentColor = Color(0xFF7C3AED)
    ),
    SPLIT_PDF(
        title = "Split PDF",
        subtitle = "Extract ranges or all pages",
        category = PdfToolCategory.ORGANIZE,
        icon = Icons.AutoMirrored.Filled.CallSplit,
        accentColor = Color(0xFF9333EA)
    ),
    ORGANIZE_PDF(
        title = "Organize PDF",
        subtitle = "Reorder & duplicate pages",
        category = PdfToolCategory.ORGANIZE,
        icon = Icons.Default.ViewModule,
        accentColor = Color(0xFF4F46E5)
    ),
    ROTATE_PDF(
        title = "Rotate PDF Pages",
        subtitle = "Rotate any page 90°/180°",
        category = PdfToolCategory.ORGANIZE,
        icon = Icons.AutoMirrored.Filled.RotateRight,
        accentColor = Color(0xFF0284C7)
    ),
    DELETE_PAGES(
        title = "Delete PDF Pages",
        subtitle = "Remove unwanted pages",
        category = PdfToolCategory.ORGANIZE,
        icon = Icons.Default.DeleteSweep,
        accentColor = Color(0xFFE11D48)
    ),
    ADD_WATERMARK(
        title = "Add Watermark",
        subtitle = "Stamp text across pages",
        category = PdfToolCategory.ORGANIZE,
        icon = Icons.Default.WaterDrop,
        accentColor = Color(0xFF0EA5E9)
    ),
    PROTECT_PDF(
        title = "Protect PDF",
        subtitle = "Encrypt with password",
        category = PdfToolCategory.SECURITY_OCR,
        icon = Icons.Default.Lock,
        accentColor = Color(0xFFD97706)
    ),
    SIGN_PDF(
        title = "Sign PDF",
        subtitle = "Draw & place signature",
        category = PdfToolCategory.SECURITY_OCR,
        icon = Icons.Default.Draw,
        accentColor = Color(0xFF6366F1)
    )
}

@Composable
fun PdfResultOutputCard(
    outputFile: File,
    mimeType: String,
    summaryText: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(mimeType)
    ) { destUri: Uri? ->
        if (destUri != null) {
            scope.launch {
                val ok = PdfToolsEngine.copyFileToUri(context, outputFile, destUri)
                ShareHelper.showToast(
                    context,
                    if (ok) "Saved ${outputFile.name}" else "Failed to save file"
                )
            }
        }
    }

    val sizeKb = (outputFile.length() / 1024L).coerceAtLeast(1L)
    val sizeLabel = if (sizeKb >= 1024L) {
        String.format(java.util.Locale.US, "%.2f MB", sizeKb / 1024.0)
    } else {
        "$sizeKb KB"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = studioCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("pdf_result_output_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = outputFile.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$summaryText • $sizeLabel",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { saveLauncher.launch(outputFile.name) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pdf_output_save_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save File", fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = { PdfToolsEngine.shareFile(context, outputFile, mimeType) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pdf_output_share_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", fontSize = 13.sp)
                }
            }
        }
    }
}
