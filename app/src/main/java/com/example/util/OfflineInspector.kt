package com.example.util

import android.net.Uri
import com.example.data.model.CodeType
import java.util.Locale

enum class OfflineVerdict {
    SAFE,
    CAUTION,
    WARNING,
    INFO
}

data class OfflineInspectionResult(
    val verdict: OfflineVerdict,
    val headline: String,
    val category: String,
    val findings: List<String>,
    val cleanUrl: String? = null,
    val strippedTrackersCount: Int = 0,
    val gs1Country: String? = null,
    val checkDigitValid: Boolean? = null,
    val aamvaFields: Map<String, String> = emptyMap()
)

object OfflineInspector {

    private val shortenerDomains = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd",
        "buff.ly", "rebrand.ly", "rb.gy", "cutt.ly", "shorturl.at", "t.ly"
    )

    private val trackingParamPrefixes = listOf("utm_", "mtm_", "pk_", "ga_")
    private val trackingParamNames = setOf(
        "fbclid", "gclid", "dclid", "gbraid", "wbraid", "yclid", "msclkid",
        "mc_cid", "mc_eid", "igshid", "igsh", "si", "ref", "ref_src",
        "_hsenc", "_hsmi", "spm", "wickedid", "oly_enc_id", "oly_anon_id"
    )

    fun inspect(parsed: ParsedBarcodeResult): OfflineInspectionResult {
        return when (parsed.type) {
            CodeType.URL -> inspectUrl(parsed.url ?: parsed.rawValue)
            CodeType.WIFI -> inspectWifi(parsed)
            CodeType.BARCODE -> inspectBarcode(parsed)
            CodeType.ID_CARD -> inspectIdCard(parsed)
            CodeType.CONTACT -> inspectContact(parsed)
            CodeType.EMAIL -> OfflineInspectionResult(
                verdict = OfflineVerdict.INFO,
                headline = "Direct Email Link",
                category = "Email Address",
                findings = listOfNotNull(
                    parsed.email?.let { "Recipient: $it" },
                    "Ready to compose locally in your email client"
                )
            )
            CodeType.PHONE -> OfflineInspectionResult(
                verdict = OfflineVerdict.INFO,
                headline = "Phone Dialer Action",
                category = "Telephone",
                findings = listOfNotNull(
                    parsed.phone?.let { "Number: $it" },
                    if ((parsed.phone?.length ?: 0) <= 6) "Short code or premium service number — verify before calling" else "Opens system dialer without placing call automatically"
                )
            )
            CodeType.SMS -> OfflineInspectionResult(
                verdict = OfflineVerdict.CAUTION,
                headline = "Pre-filled SMS Trigger",
                category = "SMS Message",
                findings = listOfNotNull(
                    parsed.smsNumber?.takeIf { it.isNotBlank() }?.let { "Recipient: $it" },
                    parsed.smsBody?.takeIf { it.isNotBlank() }?.let { "Message length: ${it.length} chars" },
                    "Always review recipient & message before hitting Send"
                )
            )
            else -> {
                val len = parsed.rawValue.length
                val isJson = parsed.rawValue.trim().let {
                    (it.startsWith("{") && it.endsWith("}")) || (it.startsWith("[") && it.endsWith("]"))
                }
                val isBase64Like = len >= 16 && len % 4 == 0 && parsed.rawValue.trim().matches(Regex("^[A-Za-z0-9+/=_-]+$"))
                val findings = mutableListOf("Payload size: $len characters (${parsed.rawValue.toByteArray(Charsets.UTF_8).size} bytes)")
                if (isJson) findings.add("Structured JSON payload detected")
                else if (isBase64Like) findings.add("Looks like an encoded Base64 / token string")
                OfflineInspectionResult(
                    verdict = OfflineVerdict.INFO,
                    headline = if (isJson) "Structured Data" else "Local Text Payload",
                    category = parsed.format,
                    findings = findings
                )
            }
        }
    }

    fun inspectUrl(rawUrl: String): OfflineInspectionResult {
        val trimmed = rawUrl.trim()
        val lower = trimmed.lowercase(Locale.US)
        val findings = mutableListOf<String>()
        var verdict = OfflineVerdict.SAFE

        if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("intent:")) {
            return OfflineInspectionResult(
                verdict = OfflineVerdict.WARNING,
                headline = "Potentially Unsafe Scheme",
                category = "Script / Intent URI",
                findings = listOf(
                    "Uses non-web URI scheme (${trimmed.substringBefore(':')}:)",
                    "Do not open unless you trust the source"
                )
            )
        }

        val normalized = if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            "https://$trimmed"
        } else trimmed

        val uri = try { Uri.parse(normalized) } catch (_: Exception) { null }
        val host = uri?.host?.lowercase(Locale.US).orEmpty()

        if (lower.startsWith("http://")) {
            verdict = OfflineVerdict.CAUTION
            findings.add("Unencrypted HTTP connection (no TLS/HTTPS)")
        } else {
            findings.add("Uses encrypted HTTPS transport")
        }

        if (trimmed.substringBefore("?").contains("@")) {
            verdict = OfflineVerdict.WARNING
            findings.add("Contains '@' credential/redirect syntax — common phishing trick")
        }

        if (host.startsWith("xn--") || host.contains(".xn--")) {
            verdict = OfflineVerdict.WARNING
            findings.add("Internationalized Punycode domain (xn--) — verify spelling carefully")
        }

        val ipv4Regex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
        if (ipv4Regex.matches(host) || host.startsWith("[")) {
            verdict = OfflineVerdict.WARNING
            findings.add("Points directly to raw IP address ($host) instead of a named domain")
        }

        if (shortenerDomains.any { host == it || host.endsWith(".$it") }) {
            if (verdict == OfflineVerdict.SAFE) verdict = OfflineVerdict.CAUTION
            findings.add("Shortened link ($host) masks the final destination URL")
        }

        if (host.split(".").size >= 4) {
            if (verdict == OfflineVerdict.SAFE) verdict = OfflineVerdict.CAUTION
            findings.add("Deep subdomain chain ($host) — verify root domain")
        }

        val pathLower = (uri?.path ?: "").lowercase(Locale.US)
        if (listOf(".apk", ".exe", ".msi", ".bat", ".sh", ".dmg").any { pathLower.endsWith(it) }) {
            verdict = OfflineVerdict.WARNING
            findings.add("Links directly to an executable/installer file")
        }

        val (cleanUrl, strippedCount) = stripUrlTrackers(normalized)
        if (strippedCount > 0) {
            findings.add("Detected $strippedCount tracking parameter${if (strippedCount == 1) "" else "s"} that can be stripped offline")
        }

        val headline = when (verdict) {
            OfflineVerdict.SAFE -> "No Obvious Local Red Flags"
            OfflineVerdict.CAUTION -> "Review Link Before Opening"
            OfflineVerdict.WARNING -> "Suspicious URL Characteristics"
            OfflineVerdict.INFO -> "Web Link"
        }

        return OfflineInspectionResult(
            verdict = verdict,
            headline = headline,
            category = if (host.isNotBlank()) host else "Web Link",
            findings = findings,
            cleanUrl = if (strippedCount > 0) cleanUrl else null,
            strippedTrackersCount = strippedCount
        )
    }

    fun stripUrlTrackers(rawUrl: String): Pair<String, Int> {
        val trimmed = rawUrl.trim()
        val qIdx = trimmed.indexOf('?')
        if (qIdx == -1) return Pair(trimmed, 0)

        val hashIdx = trimmed.indexOf('#', startIndex = qIdx)
        val base = trimmed.substring(0, qIdx)
        val query = if (hashIdx != -1) trimmed.substring(qIdx + 1, hashIdx) else trimmed.substring(qIdx + 1)
        val fragment = if (hashIdx != -1) trimmed.substring(hashIdx) else ""

        if (query.isBlank()) return Pair(trimmed, 0)

        var stripped = 0
        val kept = mutableListOf<String>()
        for (pair in query.split("&")) {
            if (pair.isBlank()) continue
            val key = pair.substringBefore("=").lowercase(Locale.US)
            val isTracker = key in trackingParamNames || trackingParamPrefixes.any { key.startsWith(it) }
            if (isTracker) {
                stripped++
            } else {
                kept.add(pair)
            }
        }

        val rebuilt = buildString {
            append(base)
            if (kept.isNotEmpty()) {
                append('?')
                append(kept.joinToString("&"))
            }
            append(fragment)
        }
        return Pair(rebuilt, stripped)
    }

    private fun inspectWifi(parsed: ParsedBarcodeResult): OfflineInspectionResult {
        val enc = (parsed.wifiEncryption ?: "").uppercase(Locale.US)
        val pass = parsed.wifiPassword.orEmpty()
        val findings = mutableListOf<String>()

        val (verdict, headline) = when {
            enc.contains("OPEN") || enc.contains("NONE") || enc == "NOPASS" -> {
                findings.add("Open network with no Wi-Fi encryption")
                OfflineVerdict.WARNING to "Unencrypted Open Wi-Fi"
            }
            enc.contains("WEP") -> {
                findings.add("WEP security is outdated and easily cracked")
                OfflineVerdict.CAUTION to "Weak WEP Security"
            }
            pass.length in 1..7 -> {
                findings.add("Short Wi-Fi passphrase (${pass.length} characters)")
                OfflineVerdict.CAUTION to "WPA Network (Short Password)"
            }
            else -> {
                findings.add("Encrypted ${parsed.wifiEncryption ?: "WPA"} network (${pass.length} char password)")
                OfflineVerdict.SAFE to "Secured Wi-Fi Network"
            }
        }
        parsed.wifiSsid?.takeIf { it.isNotBlank() }?.let {
            findings.add(0, "Network SSID: $it")
        }

        return OfflineInspectionResult(
            verdict = verdict,
            headline = headline,
            category = "Wi-Fi Credentials",
            findings = findings
        )
    }

    private fun inspectBarcode(parsed: ParsedBarcodeResult): OfflineInspectionResult {
        val raw = parsed.rawValue.trim()
        val digitsOnly = raw.all { it.isDigit() }
        val checkValid = if (digitsOnly && (raw.length == 8 || raw.length == 12 || raw.length == 13)) {
            verifyGs1CheckDigit(raw)
        } else null

        val normalizedEan13 = if (digitsOnly && raw.length == 12) "0$raw" else raw
        val country = if (digitsOnly && (normalizedEan13.length == 13)) lookupGs1Country(normalizedEan13) else null

        val findings = mutableListOf<String>()
        if (checkValid == true) {
            findings.add("GS1 check digit verified mathematically (Valid)")
        } else if (checkValid == false) {
            findings.add("Check digit mismatch — barcode may be misread or non-standard")
        }
        if (country != null) {
            findings.add("GS1 Prefix Region: $country")
        }
        findings.add("Format: ${parsed.format} (${raw.length} characters)")

        return OfflineInspectionResult(
            verdict = if (checkValid == false) OfflineVerdict.CAUTION else OfflineVerdict.INFO,
            headline = when {
                normalizedEan13.startsWith("978") || normalizedEan13.startsWith("979") -> "ISBN Book / Publication Barcode"
                country != null -> "Retail GS1 Product Barcode"
                else -> "${parsed.format} Barcode"
            },
            category = country ?: parsed.format,
            findings = findings,
            gs1Country = country,
            checkDigitValid = checkValid
        )
    }

    fun verifyGs1CheckDigit(code: String): Boolean? {
        if (!code.all { it.isDigit() } || code.length !in listOf(8, 12, 13)) return null
        val body = code.dropLast(1)
        val expected = QrGenerator.computeGs1CheckDigit(body)
        return (code.last() - '0') == expected
    }

    fun lookupGs1Country(ean13OrUpc12: String): String? {
        val digits = ean13OrUpc12.trim()
        if (!digits.all { it.isDigit() }) return null
        val ean13 = when (digits.length) {
            12 -> "0$digits"
            13 -> digits
            else -> return null
        }
        val p3 = ean13.substring(0, 3).toIntOrNull() ?: return null
        return when (p3) {
            in 0..19, in 30..39, in 60..139 -> "USA & Canada"
            in 20..29 -> "In-Store / Restricted Circulation"
            in 40..49 -> "Store-Internal Coupon / Restricted"
            in 50..59 -> "GS1 US Coupons"
            in 300..379 -> "France & Monaco"
            380 -> "Bulgaria"
            383 -> "Slovenia"
            385 -> "Croatia"
            387 -> "Bosnia & Herzegovina"
            in 400..440 -> "Germany"
            in 450..459, in 490..499 -> "Japan"
            in 460..469 -> "Russia"
            470 -> "Kyrgyzstan"
            471 -> "Taiwan"
            474 -> "Estonia"
            475 -> "Latvia"
            476 -> "Azerbaijan"
            477 -> "Lithuania"
            478 -> "Uzbekistan"
            479 -> "Sri Lanka"
            480 -> "Philippines"
            481 -> "Belarus"
            482 -> "Ukraine"
            484 -> "Moldova"
            485 -> "Armenia"
            486 -> "Georgia"
            487 -> "Kazakhstan"
            489 -> "Hong Kong"
            in 500..509 -> "United Kingdom"
            in 520..521 -> "Greece"
            528 -> "Lebanon"
            529 -> "Cyprus"
            530 -> "Albania"
            531 -> "North Macedonia"
            535 -> "Malta"
            539 -> "Ireland"
            in 540..549 -> "Belgium & Luxembourg"
            560 -> "Portugal"
            569 -> "Iceland"
            in 570..579 -> "Denmark"
            590 -> "Poland"
            594 -> "Romania"
            599 -> "Hungary"
            in 600..601 -> "South Africa"
            608 -> "Bahrain"
            609 -> "Mauritius"
            611 -> "Morocco"
            613 -> "Algeria"
            616 -> "Kenya"
            619 -> "Tunisia"
            621 -> "Syria"
            622 -> "Egypt"
            624 -> "Libya"
            625 -> "Jordan"
            626 -> "Iran"
            627 -> "Kuwait"
            628 -> "Saudi Arabia"
            629 -> "United Arab Emirates"
            in 640..649 -> "Finland"
            in 690..699 -> "China"
            in 700..709 -> "Norway"
            729 -> "Israel"
            in 730..739 -> "Sweden"
            740 -> "Guatemala"
            741 -> "El Salvador"
            742 -> "Honduras"
            743 -> "Nicaragua"
            744 -> "Costa Rica"
            745 -> "Panama"
            746 -> "Dominican Republic"
            750 -> "Mexico"
            in 754..755 -> "Canada"
            759 -> "Venezuela"
            in 760..769 -> "Switzerland & Liechtenstein"
            in 770..771 -> "Colombia"
            773 -> "Uruguay"
            775 -> "Peru"
            777 -> "Bolivia"
            in 778..779 -> "Argentina"
            780 -> "Chile"
            784 -> "Paraguay"
            786 -> "Ecuador"
            in 789..790 -> "Brazil"
            in 800..839 -> "Italy, San Marino & Vatican"
            in 840..849 -> "Spain & Andorra"
            850 -> "Cuba"
            858 -> "Slovakia"
            859 -> "Czech Republic"
            860 -> "Serbia"
            865 -> "Mongolia"
            867 -> "North Korea"
            in 868..869 -> "Turkey"
            in 870..879 -> "Netherlands"
            880 -> "South Korea"
            884 -> "Cambodia"
            885 -> "Thailand"
            888 -> "Singapore"
            890 -> "India"
            893 -> "Vietnam"
            896 -> "Pakistan"
            899 -> "Indonesia"
            in 900..919 -> "Austria"
            in 930..939 -> "Australia"
            in 940..949 -> "New Zealand"
            955 -> "Malaysia"
            958 -> "Macau"
            977 -> "ISSN Serial Publications"
            in 978..979 -> "ISBN Books"
            else -> "Global GS1 ($p3)"
        }
    }

    private fun inspectIdCard(parsed: ParsedBarcodeResult): OfflineInspectionResult {
        val fields = parseAamvaOfflineFields(parsed.rawValue)
        val findings = if (fields.isNotEmpty()) {
            fields.entries.take(6).map { "${it.key}: ${it.value}" }
        } else {
            listOf("Document data stored locally on device")
        }
        return OfflineInspectionResult(
            verdict = OfflineVerdict.INFO,
            headline = "Offline ID / License Decoder",
            category = "ID Document",
            findings = findings,
            aamvaFields = fields
        )
    }

    fun parseAamvaOfflineFields(raw: String): Map<String, String> {
        val map = linkedMapOf<String, String>()
        val keyLabels = listOf(
            "DAC" to "First Name",
            "DCS" to "Last Name",
            "DAD" to "Middle Name",
            "DAQ" to "ID / License #",
            "DBB" to "Date of Birth",
            "DBA" to "Expiry Date",
            "DBD" to "Issue Date",
            "DAG" to "Street",
            "DAI" to "City",
            "DAJ" to "State / Province",
            "DAK" to "Postal Code",
            "DCG" to "Country"
        )
        val lines = raw.split('\n', '\r', '\u001e')
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.length <= 3) continue
            val code = trimmed.substring(0, 3)
            val label = keyLabels.firstOrNull { it.first == code }?.second
            if (label != null) {
                val value = trimmed.substring(3).trim()
                if (value.isNotBlank() && !map.containsKey(label)) {
                    map[label] = value
                }
            }
        }
        return map
    }

    private fun inspectContact(parsed: ParsedBarcodeResult): OfflineInspectionResult {
        val details = buildList {
            parsed.contactName?.takeIf { it.isNotBlank() }?.let { add("Name: $it") }
            parsed.contactOrg?.takeIf { it.isNotBlank() }?.let { add("Organization: $it") }
            parsed.phone?.takeIf { it.isNotBlank() }?.let { add("Phone: $it") }
            parsed.email?.takeIf { it.isNotBlank() }?.let { add("Email: $it") }
        }
        return OfflineInspectionResult(
            verdict = OfflineVerdict.INFO,
            headline = "vCard Contact Card",
            category = "Contact",
            findings = if (details.isEmpty()) listOf("Contact payload ready to import") else details
        )
    }
}
