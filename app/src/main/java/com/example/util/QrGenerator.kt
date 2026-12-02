package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.EnumMap
import kotlin.math.pow

enum class QrDotStyle {
    SQUARE,
    ROUNDED
}

enum class SupportedBarcodeFormat(
    val displayName: String,
    val zxingFormat: BarcodeFormat,
    val is2D: Boolean,
    val hintText: String,
    val historyFormatLabel: String
) {
    QR_CODE("QR Code", BarcodeFormat.QR_CODE, true, "Any text, URL, Wi-Fi, or vCard", "QR Code"),
    CODE_128("Code 128", BarcodeFormat.CODE_128, false, "Alphanumeric (shipping, inventory, tickets)", "Code 128"),
    EAN_13("EAN-13", BarcodeFormat.EAN_13, false, "12 or 13 digits (retail products)", "EAN-13"),
    UPC_A("UPC-A", BarcodeFormat.UPC_A, false, "11 or 12 digits (North American retail)", "UPC-A"),
    EAN_8("EAN-8", BarcodeFormat.EAN_8, false, "7 or 8 digits (compact retail)", "EAN-8"),
    CODE_39("Code 39", BarcodeFormat.CODE_39, false, "A-Z, 0-9, and - . $ / + % space", "Code 39"),
    ITF("ITF-14", BarcodeFormat.ITF, false, "Even number of digits (cartons/logistics)", "ITF"),
    PDF_417("PDF417", BarcodeFormat.PDF_417, false, "Boarding passes, IDs & dense labels", "PDF417"),
    AZTEC("Aztec", BarcodeFormat.AZTEC, true, "Rail/airline tickets & compact 2D", "Aztec"),
    DATA_MATRIX("Data Matrix", BarcodeFormat.DATA_MATRIX, true, "Electronics, pharma & small labels", "Data Matrix");

    companion object {
        fun fromFormatString(formatStr: String): SupportedBarcodeFormat {
            val norm = formatStr.trim().uppercase()
            return when {
                norm.contains("128") -> CODE_128
                norm.contains("EAN-13") || norm.contains("EAN_13") -> EAN_13
                norm.contains("EAN-8") || norm.contains("EAN_8") -> EAN_8
                norm.contains("UPC-A") || norm.contains("UPC_A") -> UPC_A
                norm.contains("39") -> CODE_39
                norm.contains("ITF") -> ITF
                norm.contains("PDF417") || norm.contains("PDF_417") -> PDF_417
                norm.contains("AZTEC") -> AZTEC
                norm.contains("DATA") -> DATA_MATRIX
                else -> QR_CODE
            }
        }
    }
}

data class BarcodeValidationResult(
    val isValid: Boolean,
    val normalizedContent: String = "",
    val computedCheckDigit: Int? = null,
    val message: String = ""
)

object QrGenerator {

    fun generateQrBitmap(
        content: String,
        size: Int = 800,
        foregroundColor: Int = android.graphics.Color.BLACK,
        backgroundColor: Int = android.graphics.Color.WHITE,
        dotStyle: QrDotStyle = QrDotStyle.SQUARE,
        centerIcon: Bitmap? = null
    ): Bitmap? {
        if (content.isBlank() || size <= 0) return null
        return try {
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.CHARACTER_SET, "UTF-8")
                put(EncodeHintType.ERROR_CORRECTION, if (centerIcon != null) ErrorCorrectionLevel.H else ErrorCorrectionLevel.M)
                put(EncodeHintType.MARGIN, 2)
            }

            // Encode at native module resolution for speed and sharp edges
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
            val matrixW = bitMatrix.width
            val matrixH = bitMatrix.height

            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val bgPaint = Paint().apply {
                color = backgroundColor
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

            val moduleSize = minOf(size.toFloat() / matrixW, size.toFloat() / matrixH)
            val offsetX = (size - matrixW * moduleSize) / 2f
            val offsetY = (size - matrixH * moduleSize) / 2f

            val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = foregroundColor
                style = Paint.Style.FILL
            }

            val logoRadiusRatio = 0.18f
            val logoCenterPx = size / 2f
            val logoHalfBoxPx = size * logoRadiusRatio

            for (mx in 0 until matrixW) {
                for (my in 0 until matrixH) {
                    if (bitMatrix.get(mx, my)) {
                        val left = offsetX + mx * moduleSize
                        val top = offsetY + my * moduleSize
                        val right = left + moduleSize
                        val bottom = top + moduleSize
                        val cx = (left + right) / 2f
                        val cy = (top + bottom) / 2f

                        if (centerIcon != null &&
                            cx >= (logoCenterPx - logoHalfBoxPx) && cx <= (logoCenterPx + logoHalfBoxPx) &&
                            cy >= (logoCenterPx - logoHalfBoxPx) && cy <= (logoCenterPx + logoHalfBoxPx)
                        ) {
                            continue
                        }

                        if (dotStyle == QrDotStyle.ROUNDED) {
                            canvas.drawCircle(cx, cy, moduleSize * 0.44f, fgPaint)
                        } else {
                            canvas.drawRect(left, top, right + 0.5f, bottom + 0.5f, fgPaint)
                        }
                    }
                }
            }

            if (centerIcon != null) {
                val logoTargetSize = (logoHalfBoxPx * 1.8f).toInt().coerceAtLeast(1)
                val left = logoCenterPx - logoTargetSize / 2f
                val top = logoCenterPx - logoTargetSize / 2f

                val badgePadding = (size * 0.012f).coerceAtLeast(6f)
                val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = backgroundColor
                    style = Paint.Style.FILL
                    setShadowLayer(6f, 0f, 2f, 0x44000000)
                }
                val badgeRect = RectF(
                    left - badgePadding,
                    top - badgePadding,
                    left + logoTargetSize + badgePadding,
                    top + logoTargetSize + badgePadding
                )
                canvas.drawRoundRect(badgeRect, badgePadding * 2f, badgePadding * 2f, badgePaint)

                val scaledLogo = Bitmap.createScaledBitmap(centerIcon, logoTargetSize, logoTargetSize, true)
                canvas.drawBitmap(scaledLogo, left, top, null)
                if (scaledLogo !== centerIcon) {
                    scaledLogo.recycle()
                }
            }

            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun generateBarcodeBitmap(
        content: String,
        format: SupportedBarcodeFormat,
        width: Int = 800,
        height: Int = if (format.is2D) 800 else 360,
        foregroundColor: Int = android.graphics.Color.BLACK,
        backgroundColor: Int = android.graphics.Color.WHITE
    ): Bitmap? {
        if (content.isBlank() || width <= 0 || height <= 0) return null
        if (format == SupportedBarcodeFormat.QR_CODE) {
            val size = minOf(width, height)
            return generateQrBitmap(content, size, foregroundColor, backgroundColor)
        }
        val validation = validateBarcodeInput(format, content)
        val payload = if (validation.isValid) validation.normalizedContent else content.trim()
        return try {
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.CHARACTER_SET, "UTF-8")
                put(EncodeHintType.MARGIN, if (format.is2D) 2 else 12)
            }
            val matrix = MultiFormatWriter().encode(
                payload,
                format.zxingFormat,
                width,
                height,
                hints
            )
            val w = matrix.width
            val h = matrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    pixels[offset + x] = if (matrix.get(x, y)) foregroundColor else backgroundColor
                }
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, w, 0, 0, w, h)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun computeGs1CheckDigit(digitsWithoutCheck: String): Int {
        var sum = 0
        val len = digitsWithoutCheck.length
        for (i in digitsWithoutCheck.indices) {
            val d = digitsWithoutCheck[len - 1 - i] - '0'
            sum += if (i % 2 == 0) d * 3 else d
        }
        return (10 - (sum % 10)) % 10
    }

    fun validateBarcodeInput(format: SupportedBarcodeFormat, rawInput: String): BarcodeValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return BarcodeValidationResult(false, message = format.hintText)
        }
        return when (format) {
            SupportedBarcodeFormat.QR_CODE,
            SupportedBarcodeFormat.AZTEC,
            SupportedBarcodeFormat.DATA_MATRIX,
            SupportedBarcodeFormat.PDF_417 -> {
                BarcodeValidationResult(true, normalizedContent = trimmed)
            }
            SupportedBarcodeFormat.CODE_128 -> {
                val asciiOk = trimmed.all { it.code in 32..126 }
                if (!asciiOk) {
                    BarcodeValidationResult(false, message = "Code 128 supports standard ASCII characters only")
                } else {
                    BarcodeValidationResult(true, normalizedContent = trimmed)
                }
            }
            SupportedBarcodeFormat.CODE_39 -> {
                val upper = trimmed.uppercase()
                val allowed = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-. $/+%"
                if (upper.all { it in allowed }) {
                    BarcodeValidationResult(true, normalizedContent = upper)
                } else {
                    BarcodeValidationResult(false, message = "Code 39 allows A-Z, 0-9, space, and - . $ / + %")
                }
            }
            SupportedBarcodeFormat.ITF -> {
                if (!trimmed.all { it.isDigit() }) {
                    BarcodeValidationResult(false, message = "ITF requires numeric digits only")
                } else if (trimmed.length % 2 != 0) {
                    BarcodeValidationResult(false, message = "ITF requires an even number of digits (${trimmed.length} entered)")
                } else {
                    BarcodeValidationResult(true, normalizedContent = trimmed)
                }
            }
            SupportedBarcodeFormat.EAN_13 -> validateFixedGs1(trimmed, expectedLen = 13, label = "EAN-13")
            SupportedBarcodeFormat.UPC_A -> validateFixedGs1(trimmed, expectedLen = 12, label = "UPC-A")
            SupportedBarcodeFormat.EAN_8 -> validateFixedGs1(trimmed, expectedLen = 8, label = "EAN-8")
        }
    }

    private fun validateFixedGs1(digits: String, expectedLen: Int, label: String): BarcodeValidationResult {
        if (!digits.all { it.isDigit() }) {
            return BarcodeValidationResult(false, message = "$label accepts digits (0-9) only")
        }
        val bodyLen = expectedLen - 1
        return when (digits.length) {
            bodyLen -> {
                val check = computeGs1CheckDigit(digits)
                BarcodeValidationResult(
                    isValid = true,
                    normalizedContent = "$digits$check",
                    computedCheckDigit = check,
                    message = "Auto-computed check digit: $check"
                )
            }
            expectedLen -> {
                val expectedCheck = computeGs1CheckDigit(digits.substring(0, bodyLen))
                val actualCheck = digits.last() - '0'
                if (expectedCheck == actualCheck) {
                    BarcodeValidationResult(
                        isValid = true,
                        normalizedContent = digits,
                        computedCheckDigit = expectedCheck,
                        message = "Valid $label check digit ($expectedCheck)"
                    )
                } else {
                    BarcodeValidationResult(
                        isValid = false,
                        computedCheckDigit = expectedCheck,
                        message = "Invalid check digit: expected $expectedCheck instead of $actualCheck"
                    )
                }
            }
            else -> BarcodeValidationResult(
                isValid = false,
                message = "$label requires $bodyLen or $expectedLen digits (${digits.length} entered)"
            )
        }
    }

    /**
     * Computes WCAG 2.1 contrast ratio between foreground and background ARGB colors (1.0 to 21.0).
     */
    fun computeContrastRatio(fgArgb: Int, bgArgb: Int): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(argb: Int): Double {
        fun channel(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = channel(android.graphics.Color.red(argb))
        val g = channel(android.graphics.Color.green(argb))
        val b = channel(android.graphics.Color.blue(argb))
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }
}
