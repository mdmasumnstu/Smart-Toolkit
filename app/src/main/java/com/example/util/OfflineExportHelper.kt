package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.CodeType
import com.example.data.model.ScanItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object OfflineExportHelper {

    fun exportHistoryToCsv(items: List<ScanItem>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return buildString {
            appendLine("Title,Subtitle,Format,Type,Favorite,Timestamp,RawValue")
            for (item in items) {
                append(csvCell(item.displayTitle)).append(',')
                append(csvCell(item.displaySubtitle)).append(',')
                append(csvCell(item.codeFormat)).append(',')
                append(csvCell(item.codeType.name)).append(',')
                append(item.isFavorite).append(',')
                append(csvCell(dateFormat.format(Date(item.timestamp)))).append(',')
                appendLine(csvCell(item.rawValue))
            }
        }
    }

    fun exportBatchToCsv(items: List<ParsedBarcodeResult>): String {
        return buildString {
            appendLine("Index,Format,Type,Title,Subtitle,RawValue")
            items.forEachIndexed { idx, item ->
                append(idx + 1).append(',')
                append(csvCell(item.format)).append(',')
                append(csvCell(item.type.name)).append(',')
                append(csvCell(item.title)).append(',')
                append(csvCell(item.subtitle)).append(',')
                appendLine(csvCell(item.rawValue))
            }
        }
    }

    fun exportHistoryToJson(items: List<ScanItem>): String {
        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            val array = JSONArray()
            for (item in items) {
                array.put(
                    JSONObject().apply {
                        put("rawValue", item.rawValue)
                        put("displayTitle", item.displayTitle)
                        put("displaySubtitle", item.displaySubtitle)
                        put("codeFormat", item.codeFormat)
                        put("codeType", item.codeType.name)
                        put("timestamp", item.timestamp)
                        put("isFavorite", item.isFavorite)
                    }
                )
            }
            put("items", array)
        }
        return root.toString(2)
    }

    fun importHistoryFromJson(jsonText: String): List<ScanItem> {
        val trimmed = jsonText.trim()
        if (trimmed.isEmpty()) return emptyList()
        val array: JSONArray = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).optJSONArray("items") ?: JSONArray()
        }
        val imported = mutableListOf<ScanItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val rawValue = obj.optString("rawValue", "")
            if (rawValue.isBlank()) continue
            val typeStr = obj.optString("codeType", CodeType.TEXT.name)
            val codeType = try {
                CodeType.valueOf(typeStr)
            } catch (_: Exception) {
                CodeType.TEXT
            }
            imported.add(
                ScanItem(
                    rawValue = rawValue,
                    displayTitle = obj.optString("displayTitle", rawValue.take(30)),
                    displaySubtitle = obj.optString("displaySubtitle", ""),
                    codeFormat = obj.optString("codeFormat", "QR Code"),
                    codeType = codeType,
                    timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                    isFavorite = obj.optBoolean("isFavorite", false)
                )
            )
        }
        return imported
    }

    suspend fun writeTextToUri(context: Context, uri: Uri, content: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(content.toByteArray(Charsets.UTF_8))
                    stream.flush()
                } ?: return@withContext false
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }

    suspend fun readTextFromUri(context: Context, uri: Uri): String? {
        return withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    suspend fun shareFileOffline(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String,
        chooserTitle: String = "Export File"
    ) {
        val uri = withContext(Dispatchers.IO) {
            try {
                val exportDir = File(context.cacheDir, "exports")
                exportDir.mkdirs()
                exportDir.listFiles()?.forEach { old ->
                    if (old.name.startsWith("export_")) old.delete()
                }
                val file = File(exportDir, "export_$fileName")
                file.writeText(content, Charsets.UTF_8)
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
        if (uri != null) {
            try {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, chooserTitle))
            } catch (e: Exception) {
                Toast.makeText(context, "Unable to export: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Failed to prepare export file", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun save4x6PrintPdf(context: Context, uri: Uri, sheetBitmap: Bitmap): Boolean {
        return withContext(Dispatchers.IO) {
            val doc = PdfDocument()
            try {
                // 6x4 inch landscape page in PostScript points (72 pt/in = 432 x 288)
                val pageInfo = PdfDocument.PageInfo.Builder(1800, 1200, 1).create()
                val page = doc.startPage(pageInfo)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                val destRect = Rect(0, 0, 1800, 1200)
                page.canvas.drawBitmap(sheetBitmap, null, destRect, paint)
                doc.finishPage(page)

                context.contentResolver.openOutputStream(uri)?.use { out ->
                    doc.writeTo(out)
                    out.flush()
                } ?: return@withContext false
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            } finally {
                doc.close()
            }
        }
    }

    private fun csvCell(value: String): String {
        val escaped = value.replace("\"", "\"\"").replace("\n", " ").replace("\r", "")
        return "\"$escaped\""
    }
}
