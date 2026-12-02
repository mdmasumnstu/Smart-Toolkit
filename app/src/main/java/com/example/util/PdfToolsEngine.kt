package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.min

data class PdfPagePlan(
    val originalIndex: Int, // 0-based
    val extraRotationDegrees: Int = 0
)

object PdfToolsEngine {

    @Volatile
    private var pdfBoxInitialized = false

    fun ensureInitialized(context: Context) {
        if (!pdfBoxInitialized) {
            synchronized(this) {
                if (!pdfBoxInitialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    pdfBoxInitialized = true
                }
            }
        }
    }

    fun getFileDisplayName(context: Context, uri: Uri): String {
        var name: String? = null
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) name = cursor.getString(idx)
                    }
                }
        } catch (_: Exception) {}
        return name ?: uri.lastPathSegment?.substringAfterLast('/') ?: "document"
    }

    fun copyUriToTempFile(context: Context, uri: Uri, prefix: String = "doc", suffix: String = ".tmp"): File {
        val dir = File(context.cacheDir, "pdf_work").apply { mkdirs() }
        val temp = File.createTempFile(prefix, suffix, dir)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { out ->
                input.copyTo(out)
            }
        } ?: throw IllegalStateException("Unable to read selected file")
        return temp
    }

    suspend fun getPdfPageCount(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val tmp = copyUriToTempFile(context, uri, "cnt_", ".pdf")
        try {
            ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
        } finally {
            tmp.delete()
        }
    }

    suspend fun renderPdfThumbnails(
        context: Context,
        uri: Uri,
        maxWidth: Int = 260,
        maxPages: Int = 60
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val tmp = copyUriToTempFile(context, uri, "thumb_", ".pdf")
        val bitmaps = mutableListOf<Bitmap>()
        try {
            ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = min(renderer.pageCount, maxPages)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val scale = maxWidth.toFloat() / page.width.coerceAtLeast(1)
                            val w = maxWidth.coerceAtLeast(60)
                            val h = (page.height * scale).toInt().coerceAtLeast(80)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmaps.add(bmp)
                        }
                    }
                }
            }
        } finally {
            tmp.delete()
        }
        bitmaps
    }

    suspend fun renderSinglePdfPage(
        context: Context,
        uri: Uri,
        pageIndex: Int,
        maxWidth: Int = 1080
    ): Bitmap? = withContext(Dispatchers.IO) {
        val tmp = copyUriToTempFile(context, uri, "page_", ".pdf")
        try {
            ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = maxWidth.toFloat() / page.width.coerceAtLeast(1)
                        val w = maxWidth.coerceAtLeast(120)
                        val h = (page.height * scale).toInt().coerceAtLeast(160)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        } finally {
            tmp.delete()
        }
    }

    /**
     * Converts every page of a PDF into JPEG files inside cacheDir/exports/pdf_jpgs.
     */
    suspend fun pdfToJpgFiles(
        context: Context,
        uri: Uri,
        targetWidth: Int = 1440,
        quality: Int = 92
    ): List<File> = withContext(Dispatchers.IO) {
        val tmp = copyUriToTempFile(context, uri, "tojpg_", ".pdf")
        val exportDir = File(context.cacheDir, "exports/pdf_jpgs").apply {
            mkdirs()
            listFiles()?.forEach { it.delete() }
        }
        val outputFiles = mutableListOf<File>()
        try {
            ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                            val w = targetWidth
                            val h = (page.height * scale).toInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val jpgFile = File(exportDir, "page_${i + 1}.jpg")
                            FileOutputStream(jpgFile).use { fos ->
                                bmp.compress(Bitmap.CompressFormat.JPEG, quality, fos)
                            }
                            bmp.recycle()
                            outputFiles.add(jpgFile)
                        }
                    }
                }
            }
        } finally {
            tmp.delete()
        }
        outputFiles
    }

    suspend fun zipFilesToUri(files: List<File>, context: Context, outputUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(outputUri)?.use { os ->
                    ZipOutputStream(os).use { zos ->
                        for (f in files) {
                            zos.putNextEntry(ZipEntry(f.name))
                            f.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                } ?: return@withContext false
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }

    suspend fun imagesToPdf(
        context: Context,
        imageUris: List<Uri>,
        outputFile: File,
        marginPx: Int = 36
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            // Standard A4-like 72*2 ~ 144 DPI canvas: 1190 x 1684
            val pageW = 1190
            val pageH = 1684
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            imageUris.forEachIndexed { idx, uri ->
                val bmp = BitmapUtils.decodeSampledBitmapFromUri(context, uri, 1800)
                    ?: throw IllegalStateException("Unable to decode image #${idx + 1}")
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
                    val page = doc.startPage(pageInfo)
                    page.canvas.drawColor(Color.WHITE)

                    val availW = (pageW - marginPx * 2).toFloat()
                    val availH = (pageH - marginPx * 2).toFloat()
                    val scale = min(availW / bmp.width.coerceAtLeast(1), availH / bmp.height.coerceAtLeast(1))
                    val drawW = (bmp.width * scale).toInt()
                    val drawH = (bmp.height * scale).toInt()
                    val left = (pageW - drawW) / 2
                    val top = (pageH - drawH) / 2
                    page.canvas.drawBitmap(
                        bmp,
                        null,
                        Rect(left, top, left + drawW, top + drawH),
                        paint
                    )
                    doc.finishPage(page)
                } finally {
                    bmp.recycle()
                }
            }

            FileOutputStream(outputFile).use { fos ->
                doc.writeTo(fos)
                fos.flush()
            }
            outputFile
        } finally {
            doc.close()
        }
    }

    suspend fun mergePdfs(
        context: Context,
        uris: List<Uri>,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val tempInputs = mutableListOf<File>()
        try {
            val merger = PDFMergerUtility()
            uris.forEachIndexed { index, uri ->
                val tmp = copyUriToTempFile(context, uri, "merge_${index}_", ".pdf")
                tempInputs.add(tmp)
                merger.addSource(tmp)
            }
            FileOutputStream(outputFile).use { fos ->
                merger.destinationStream = fos
                merger.mergeDocuments(MemoryUsageSetting.setupTempFileOnly())
            }
            outputFile
        } finally {
            tempInputs.forEach { it.delete() }
        }
    }

    /**
     * Parses expressions like "1-3, 5, 7-9" into 0-based page indices.
     */
    fun parsePageRange(rangeText: String, totalPages: Int): List<Int> {
        if (totalPages <= 0) return emptyList()
        val result = mutableListOf<Int>()
        val parts = rangeText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        for (part in parts) {
            if (part.contains("-")) {
                val bounds = part.split("-").map { it.trim().toIntOrNull() }
                if (bounds.size == 2 && bounds[0] != null && bounds[1] != null) {
                    val start = bounds[0]!!.coerceIn(1, totalPages)
                    val end = bounds[1]!!.coerceIn(1, totalPages)
                    if (start <= end) {
                        for (p in start..end) result.add(p - 1)
                    } else {
                        for (p in start downTo end) result.add(p - 1)
                    }
                }
            } else {
                val p = part.toIntOrNull()
                if (p != null && p in 1..totalPages) {
                    result.add(p - 1)
                }
            }
        }
        return result
    }

    suspend fun splitPdfByPages(
        context: Context,
        uri: Uri,
        zeroBasedPages: List<Int>,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val tmp = copyUriToTempFile(context, uri, "split_", ".pdf")
        try {
            PDDocument.load(tmp).use { src ->
                PDDocument().use { dst ->
                    for (idx in zeroBasedPages) {
                        if (idx in 0 until src.numberOfPages) {
                            dst.importPage(src.getPage(idx))
                        }
                    }
                    dst.save(outputFile)
                }
            }
            outputFile
        } finally {
            tmp.delete()
        }
    }

    suspend fun splitPdfEveryPageToZip(
        context: Context,
        uri: Uri,
        zipOutputFile: File
    ): File = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val tmp = copyUriToTempFile(context, uri, "splitall_", ".pdf")
        val workDir = File(context.cacheDir, "exports/split_pages").apply {
            mkdirs()
            listFiles()?.forEach { it.delete() }
        }
        try {
            val pageFiles = mutableListOf<File>()
            PDDocument.load(tmp).use { src ->
                for (i in 0 until src.numberOfPages) {
                    val outPage = File(workDir, "page_${i + 1}.pdf")
                    PDDocument().use { single ->
                        single.importPage(src.getPage(i))
                        single.save(outPage)
                    }
                    pageFiles.add(outPage)
                }
            }
            FileOutputStream(zipOutputFile).use { fos ->
                ZipOutputStream(fos).use { zos ->
                    for (pf in pageFiles) {
                        zos.putNextEntry(ZipEntry(pf.name))
                        pf.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            zipOutputFile
        } finally {
            tmp.delete()
        }
    }

    suspend fun applyPagePlan(
        context: Context,
        uri: Uri,
        plan: List<PdfPagePlan>,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val tmp = copyUriToTempFile(context, uri, "plan_", ".pdf")
        try {
            PDDocument.load(tmp).use { src ->
                PDDocument().use { dst ->
                    for (item in plan) {
                        if (item.originalIndex in 0 until src.numberOfPages) {
                            val imported: PDPage = dst.importPage(src.getPage(item.originalIndex))
                            if (item.extraRotationDegrees != 0) {
                                val nextRot = (imported.rotation + item.extraRotationDegrees) % 360
                                imported.rotation = if (nextRot < 0) nextRot + 360 else nextRot
                            }
                        }
                    }
                    dst.save(outputFile)
                }
            }
            outputFile
        } finally {
            tmp.delete()
        }
    }

    suspend fun addWatermark(
        context: Context,
        uri: Uri,
        watermarkText: String,
        opacity: Float,
        fontSize: Float,
        colorRgb: Triple<Float, Float, Float>,
        diagonal: Boolean,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val tmp = copyUriToTempFile(context, uri, "wm_", ".pdf")
        try {
            PDDocument.load(tmp).use { doc ->
                val font = PDType1Font.HELVETICA_BOLD
                val safeText = watermarkText.replace("\n", " ").trim().ifEmpty { "CONFIDENTIAL" }
                val textWidth = (font.getStringWidth(safeText) / 1000f) * fontSize

                for (page in doc.pages) {
                    val box = page.cropBox ?: page.mediaBox
                    val cx = box.lowerLeftX + box.width / 2f
                    val cy = box.lowerLeftY + box.height / 2f

                    PDPageContentStream(
                        doc,
                        page,
                        PDPageContentStream.AppendMode.APPEND,
                        true,
                        true
                    ).use { cs ->
                        val gs = PDExtendedGraphicsState()
                        gs.nonStrokingAlphaConstant = opacity.coerceIn(0.08f, 0.95f)
                        cs.setGraphicsStateParameters(gs)
                        cs.setNonStrokingColor(colorRgb.first, colorRgb.second, colorRgb.third)
                        cs.beginText()
                        cs.setFont(font, fontSize)
                        val angleRad = if (diagonal) Math.toRadians(45.0) else 0.0
                        val cosA = kotlin.math.cos(angleRad).toFloat()
                        val sinA = kotlin.math.sin(angleRad).toFloat()
                        val tx = cx - (textWidth / 2f) * cosA
                        val ty = cy - (textWidth / 2f) * sinA
                        val matrix = Matrix(cosA, sinA, -sinA, cosA, tx, ty)
                        cs.setTextMatrix(matrix)
                        cs.showText(safeText)
                        cs.endText()
                    }
                }
                doc.save(outputFile)
            }
            outputFile
        } finally {
            tmp.delete()
        }
    }

    suspend fun protectPdf(
        context: Context,
        uri: Uri,
        userPassword: String,
        ownerPassword: String,
        allowPrint: Boolean,
        allowCopy: Boolean,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val tmp = copyUriToTempFile(context, uri, "prot_", ".pdf")
        try {
            PDDocument.load(tmp).use { doc ->
                val ap = AccessPermission().apply {
                    setCanPrint(allowPrint)
                    setCanExtractContent(allowCopy)
                    setCanModify(false)
                    setCanAssembleDocument(false)
                }
                val effectiveOwner = ownerPassword.ifBlank { userPassword }
                val policy = StandardProtectionPolicy(effectiveOwner, userPassword, ap).apply {
                    encryptionKeyLength = 128
                }
                doc.protect(policy)
                doc.save(outputFile)
            }
            outputFile
        } finally {
            tmp.delete()
        }
    }

    suspend fun signPdf(
        context: Context,
        uri: Uri,
        pageIndex: Int,
        signatureBitmap: Bitmap,
        normCenterX: Float,
        normCenterY: Float,
        normWidth: Float,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        ensureInitialized(context)
        val tmp = copyUriToTempFile(context, uri, "sign_", ".pdf")
        try {
            PDDocument.load(tmp).use { doc ->
                val targetIdx = pageIndex.coerceIn(0, (doc.numberOfPages - 1).coerceAtLeast(0))
                val page = doc.getPage(targetIdx)
                val box = page.cropBox ?: page.mediaBox
                val pdImage = LosslessFactory.createFromImage(doc, signatureBitmap)

                val sigW = (box.width * normWidth.coerceIn(0.12f, 0.7f))
                val aspect = signatureBitmap.height.toFloat() / signatureBitmap.width.coerceAtLeast(1)
                val sigH = sigW * aspect

                // Android UI Y is top-down; PDF coordinate Y is bottom-up
                val pdfCenterX = box.lowerLeftX + (box.width * normCenterX.coerceIn(0.1f, 0.9f))
                val pdfCenterY = box.lowerLeftY + (box.height * (1f - normCenterY.coerceIn(0.1f, 0.9f)))
                val x = (pdfCenterX - sigW / 2f).coerceIn(box.lowerLeftX, box.upperRightX - sigW)
                val y = (pdfCenterY - sigH / 2f).coerceIn(box.lowerLeftY, box.upperRightY - sigH)

                PDPageContentStream(
                    doc,
                    page,
                    PDPageContentStream.AppendMode.APPEND,
                    true,
                    true
                ).use { cs ->
                    cs.drawImage(pdImage, x, y, sigW, sigH)
                }
                doc.save(outputFile)
            }
            outputFile
        } finally {
            tmp.delete()
        }
    }

    fun makeWorkOutputFile(context: Context, fileName: String): File {
        val dir = File(context.cacheDir, "exports/pdf_studio").apply {
            mkdirs()
        }
        return File(dir, fileName)
    }

    suspend fun copyFileToUri(context: Context, sourceFile: File, destUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                    out.flush()
                } ?: return@withContext false
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }

    fun shareFile(context: Context, file: File, mimeType: String, title: String = "Share Document") {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(android.content.Intent.createChooser(intent, title))
        } catch (e: Exception) {
            ShareHelper.showToast(context, "Unable to share file: ${e.message}")
        }
    }
}
