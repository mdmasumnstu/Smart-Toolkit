package com.example.util

import android.graphics.Bitmap
import android.net.Uri
import com.example.data.model.CodeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class ContentAnalysisResult(
    val summary: String,
    val securityLevel: SecurityRating,
    val securityDetails: String,
    val category: String,
    val keyInsights: List<String>
)

enum class SecurityRating {
    SAFE,
    CAUTION,
    DANGEROUS,
    INFO
}

data class IdCardData(
    val documentType: String = "ID Card",
    val fullName: String = "",
    val idNumber: String = "",
    val dateOfBirth: String = "",
    val expiryDate: String = "",
    val issueDate: String = "",
    val countryOrState: String = "",
    val rawExtractedText: String = ""
)

object OfflineContentAnalyzer {

    suspend fun analyzeContent(content: String, type: CodeType): ContentAnalysisResult = withContext(Dispatchers.Default) {
        val insights = mutableListOf<String>()
        var rating = SecurityRating.SAFE
        var secDetails = "Content structure matches expected format."
        var category = "General"

        when (type) {
            CodeType.URL -> {
                category = "Web Link"
                val urlInspection = OfflineInspector.inspectUrl(content)
                val trimmed = content.trim()
                val normalized = if (!trimmed.contains("://") && !trimmed.startsWith("javascript:", true) && !trimmed.startsWith("data:", true) && !trimmed.startsWith("intent:", true)) {
                    "https://$trimmed"
                } else trimmed
                val parsedUri = try { Uri.parse(normalized) } catch (_: Exception) { null }
                val scheme = parsedUri?.scheme?.uppercase(Locale.US).orEmpty().ifBlank { "WEB" }
                val host = parsedUri?.host.orEmpty().ifBlank { "Unknown" }

                rating = when (urlInspection.verdict) {
                    OfflineVerdict.SAFE -> SecurityRating.SAFE
                    OfflineVerdict.CAUTION -> SecurityRating.CAUTION
                    OfflineVerdict.WARNING -> SecurityRating.DANGEROUS
                    OfflineVerdict.INFO -> SecurityRating.INFO
                }
                secDetails = urlInspection.findings.joinToString(" ").ifBlank {
                    "Standard web URL ($scheme)."
                }
                insights.add("Host: $host")
                insights.add("Protocol: $scheme")
                if (urlInspection.strippedTrackersCount > 0) {
                    insights.add("Contains ${urlInspection.strippedTrackersCount} tracking parameter(s) that can be stripped offline")
                }
                val suspiciousKeywords = listOf("free", "win", "gift", "prize", "urgent", "login-verify", "bank-secure", "apple-id", "update-account")
                if (suspiciousKeywords.any { content.contains(it, ignoreCase = true) }) {
                    rating = SecurityRating.DANGEROUS
                    secDetails = "Matches common phishing or deceptive link keywords. Proceed with extreme caution."
                    insights.add("Suspicious keyword detected in URL structure")
                }
            }
            CodeType.WIFI -> {
                category = "Wi-Fi Network"
                val upper = content.uppercase()
                when {
                    upper.contains("T:WEP") -> {
                        rating = SecurityRating.CAUTION
                        secDetails = "WEP encryption is outdated and easy to crack."
                        insights.add("Encryption: WEP (Weak / Legacy)")
                    }
                    upper.contains("T:NOPASS") || !upper.contains("P:") -> {
                        rating = SecurityRating.CAUTION
                        secDetails = "Open Wi-Fi network with no password encryption."
                        insights.add("Encryption: Open Network")
                    }
                    else -> {
                        rating = SecurityRating.SAFE
                        secDetails = "Standard password-protected Wi-Fi configuration."
                        insights.add("Encryption: WPA / WPA2 / WPA3")
                    }
                }
                insights.add("Wi-Fi network configuration profile")
            }
            CodeType.CONTACT -> {
                category = "Contact (vCard)"
                insights.add("Electronic business card ready for local contact import")
                if (content.contains("EMAIL", ignoreCase = true)) insights.add("Includes email address")
                if (content.contains("TEL", ignoreCase = true)) insights.add("Includes telephone number")
            }
            CodeType.PHONE -> {
                category = "Telephony"
                insights.add("Direct telephone dialer link")
            }
            CodeType.EMAIL -> {
                category = "Electronic Mail"
                insights.add("Pre-formatted email dispatch link")
            }
            CodeType.SMS -> {
                category = "Messaging"
                insights.add("Pre-composed text message payload")
            }
            CodeType.BARCODE -> {
                category = "Retail / GS1 Barcode"
                val digitsOnly = content.filter { it.isDigit() }
                if (digitsOnly.length in listOf(8, 12, 13, 14)) {
                    val country = OfflineInspector.lookupGs1Country(digitsOnly)
                    val validCheck = OfflineInspector.verifyGs1CheckDigit(digitsOnly)
                    insights.add("GS1 Prefix Region: $country")
                    if (validCheck != null) {
                        insights.add(if (validCheck) "Check digit verified (valid)" else "Check digit mismatch")
                        if (!validCheck) rating = SecurityRating.CAUTION
                    }
                } else {
                    insights.add("Alphanumeric or industrial barcode payload")
                }
            }
            CodeType.ID_CARD -> {
                category = "Identity Document"
                rating = SecurityRating.INFO
                secDetails = "Contains structured identification data. Handle carefully to protect privacy."
                insights.add("Identity / AAMVA credential payload")
            }
            else -> {
                rating = SecurityRating.INFO
                insights.add("Plain text (${content.length} characters)")
                insights.add("Processed 100% offline on device")
            }
        }

        ContentAnalysisResult(
            summary = "Offline analysis for ${type.name.replace("_", " ")}: ${content.take(60)}${if (content.length > 60) "..." else ""}",
            securityLevel = rating,
            securityDetails = secDetails,
            category = category,
            keyInsights = insights
        )
    }

    suspend fun analyzeIdCard(bitmap: Bitmap?, textHints: String? = null): IdCardData = withContext(Dispatchers.Default) {
        val rawText = if (bitmap != null) {
            try {
                OfflineOcrHelper.recognizeTextFromBitmap(bitmap).fullText
            } catch (_: Exception) {
                textHints.orEmpty()
            }
        } else {
            textHints.orEmpty()
        }

        val aamva = if (rawText.isNotBlank()) OfflineInspector.parseAamvaOfflineFields(rawText) else emptyMap()
        if (aamva.isNotEmpty()) {
            val fullName = listOfNotNull(
                aamva["First Name"],
                aamva["Middle Name"],
                aamva["Last Name"]
            ).joinToString(" ").ifBlank { "Cardholder" }
            return@withContext IdCardData(
                documentType = "Driver's License / ID",
                fullName = fullName,
                idNumber = aamva["ID / License #"].orEmpty(),
                dateOfBirth = aamva["Date of Birth"].orEmpty(),
                expiryDate = aamva["Expiry Date"].orEmpty(),
                countryOrState = listOfNotNull(aamva["State / Province"], aamva["Country"]).joinToString(", "),
                rawExtractedText = rawText
            )
        }

        parseIdCardHeuristics(rawText)
    }

    internal fun parseIdCardHeuristics(text: String): IdCardData {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }

        var docType = "Identity Document"
        var name = ""
        var idNum = ""
        var dob = ""
        var exp = ""
        var iss = ""
        var authority = ""

        val dateRegex = Regex("""\b(\d{4}[-/]\d{2}[-/]\d{2}|\d{2}[-/]\d{2}[-/]\d{4})\b""")

        for (line in lines) {
            val upper = line.uppercase()
            when {
                upper.contains("DRIVER") || upper.contains("LICENCE") || upper.contains("LICENSE") || upper.startsWith("DL") ->
                    docType = "Driver's License"
                upper.contains("PASSPORT") || upper.startsWith("P<") ->
                    docType = "Passport"
                upper.contains("STUDENT") ->
                    docType = "Student ID"
                upper.contains("NATIONAL") || upper.contains("IDENTITY") || upper.contains("NID") ->
                    docType = "National ID"
            }

            if (name.isBlank() && (upper.startsWith("FN:") || upper.startsWith("FN ") || upper.startsWith("NAME") || upper.startsWith("FULL NAME"))) {
                name = line.substringAfter(":", "").ifBlank { line.substringAfter(" ", "") }.trim()
            }
            if (dob.isBlank() && (upper.contains("DOB") || upper.contains("BIRTH"))) {
                dob = dateRegex.find(line)?.value ?: line.substringAfter(":", "").trim()
            }
            if (exp.isBlank() && (upper.contains("EXP") || upper.contains("VALID UNTIL"))) {
                exp = dateRegex.find(line)?.value ?: line.substringAfter(":", "").trim()
            }
            if (iss.isBlank() && (upper.contains("ISS") || upper.contains("ISSUE"))) {
                iss = dateRegex.find(line)?.value ?: line.substringAfter(":", "").trim()
            }
            if (idNum.isBlank() && (upper.contains("ID:") || upper.contains("ID NO") || upper.contains("NO.") || upper.contains("DL:") || upper.contains("PASSPORT NO"))) {
                idNum = line.substringAfter(":", "").ifBlank { line.substringAfter("NO.", "") }.trim()
            }
        }

        if (name.isBlank() && lines.isNotEmpty()) {
            name = lines.firstOrNull {
                it.length in 5..36 &&
                    !it.any { c -> c.isDigit() } &&
                    !it.uppercase().contains("CARD") &&
                    !it.uppercase().contains("REPUBLIC") &&
                    !it.uppercase().contains("GOVERNMENT")
            }.orEmpty()
        }
        if (idNum.isBlank() && lines.isNotEmpty()) {
            idNum = lines.firstOrNull { it.any { c -> c.isDigit() } && it.length in 6..20 }.orEmpty()
        }

        return IdCardData(
            documentType = docType,
            fullName = name.ifBlank { "Cardholder" },
            idNumber = idNum,
            dateOfBirth = dob,
            expiryDate = exp,
            issueDate = iss,
            countryOrState = authority,
            rawExtractedText = text
        )
    }
}
