package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class OcrResult(
    val fullText: String,
    val blockCount: Int,
    val lineCount: Int
)

object OfflineOcrHelper {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizeTextFromUri(context: Context, uri: Uri): OcrResult {
        val bitmap = withContext(Dispatchers.IO) {
            BitmapUtils.decodeSampledBitmapFromUri(context, uri, 2048)
        } ?: throw IllegalStateException("Could not decode selected image")
        return try {
            recognizeTextFromBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun recognizeTextFromBitmap(bitmap: Bitmap): OcrResult {
        val image = InputImage.fromBitmap(bitmap, 0)
        return suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    if (cont.isActive) {
                        val blocks = visionText.textBlocks
                        val lineCount = blocks.sumOf { it.lines.size }
                        cont.resume(
                            OcrResult(
                                fullText = visionText.text.trim(),
                                blockCount = blocks.size,
                                lineCount = lineCount
                            )
                        )
                    }
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) {
                        cont.resumeWithException(e)
                    }
                }
        }
    }
}
