package com.example.util

import android.content.Context
import com.example.data.repository.ScanRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DecimalFormat

object DataMinimizationHelper {

    suspend fun getCacheSizeBytes(context: Context): Long = withContext(Dispatchers.IO) {
        var size = 0L
        try {
            val cacheDir = context.cacheDir
            if (cacheDir != null && cacheDir.exists()) {
                size += getFolderSize(cacheDir)
            }
            val extCache = context.externalCacheDir
            if (extCache != null && extCache.exists()) {
                size += getFolderSize(extCache)
            }
        } catch (_: Exception) {}
        size
    }

    private fun getFolderSize(dir: File): Long {
        var size = 0L
        val files = dir.listFiles() ?: return 0L
        for (f in files) {
            size += if (f.isDirectory) getFolderSize(f) else f.length()
        }
        return size
    }

    suspend fun cleanCacheDirectory(context: Context): Long = withContext(Dispatchers.IO) {
        val before = getCacheSizeBytes(context)
        try {
            val cacheDir = context.cacheDir
            if (cacheDir != null && cacheDir.exists()) {
                cacheDir.listFiles()?.forEach { file ->
                    deleteRecursive(file)
                }
            }
            val extCache = context.externalCacheDir
            if (extCache != null && extCache.exists()) {
                extCache.listFiles()?.forEach { file ->
                    deleteRecursive(file)
                }
            }
        } catch (_: Exception) {}
        val after = getCacheSizeBytes(context)
        (before - after).coerceAtLeast(0L)
    }

    private fun deleteRecursive(fileOrDir: File) {
        if (fileOrDir.isDirectory) {
            fileOrDir.listFiles()?.forEach { deleteRecursive(it) }
        }
        fileOrDir.delete()
    }

    suspend fun applyDataMinimization(
        context: Context,
        scanRepository: ScanRepository,
        retentionLimit: Int
    ) = withContext(Dispatchers.IO) {
        try {
            // 1. Purge non-favorite history exceeding retention limit
            scanRepository.trimHistory(retentionLimit)
            // 2. Clean temporary files created during photo translations or OCR
            cleanCacheDirectory(context)
        } catch (_: Exception) {}
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0.0 KB"
        val units = arrayOf("B", "KB", "MB", "GB")
        var digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        if (digitGroups >= units.size) digitGroups = units.size - 1
        val df = DecimalFormat("#,##0.#")
        return "${df.format(bytes / Math.pow(1024.0, digitGroups.toDouble()))} ${units[digitGroups]}"
    }
}
