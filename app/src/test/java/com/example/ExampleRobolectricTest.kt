package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CodeType
import com.example.data.model.ScanItem
import com.example.util.BarcodeParser
import com.example.util.OfflineExportHelper
import com.example.util.OfflineInspector
import com.example.util.OfflineVerdict
import com.example.util.QrDotStyle
import com.example.util.QrGenerator
import com.example.util.SupportedBarcodeFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Smart QR Scanner & Generator", appName)
    }

    @Test
    fun `parse url string correctly`() {
        val parsed = BarcodeParser.parseRawString("https://example.com/login", "QR_CODE")
        assertEquals(CodeType.URL, parsed.type)
        assertEquals("https://example.com/login", parsed.url)
        assertEquals("example.com", parsed.title)
    }

    @Test
    fun `parse wifi string correctly`() {
        val parsed = BarcodeParser.parseRawString("WIFI:S:MyHomeWifi;T:WPA;P:SuperSecret123;;", "QR_CODE")
        assertEquals(CodeType.WIFI, parsed.type)
        assertEquals("MyHomeWifi", parsed.wifiSsid)
        assertEquals("SuperSecret123", parsed.wifiPassword)
    }

    @Test
    fun `generate qr bitmap returns valid bitmap`() {
        val bitmap = QrGenerator.generateQrBitmap(
            content = "https://example.com",
            size = 200,
            dotStyle = QrDotStyle.SQUARE
        )
        assertNotNull(bitmap)
        assertTrue(bitmap!!.width > 0)
        assertTrue(bitmap.height > 0)
    }

    @Test
    fun `generate qr bitmap for plain text and rounded dots`() {
        val bitmap = QrGenerator.generateQrBitmap(
            content = "Hello, world! This is a test message for ZXing QR code generator.",
            size = 300,
            dotStyle = QrDotStyle.ROUNDED
        )
        assertNotNull(bitmap)
        assertEquals(300, bitmap!!.width)
        assertEquals(300, bitmap.height)
    }

    @Test
    fun `generate qr bitmap returns null for empty string`() {
        val bitmap = QrGenerator.generateQrBitmap(
            content = "",
            size = 200
        )
        org.junit.Assert.assertNull(bitmap)
    }

    @Test
    fun `parse vcard with parameters extracts phone and email`() {
        val vcard = """
            BEGIN:VCARD
            VERSION:3.0
            FN:Jane Doe
            ORG:Acme Corp
            TEL;TYPE=CELL:+15551234567
            EMAIL;TYPE=INTERNET:jane@example.com
            END:VCARD
        """.trimIndent()
        val parsed = BarcodeParser.parseRawString(vcard, "QR_CODE")
        assertEquals(CodeType.CONTACT, parsed.type)
        assertEquals("Jane Doe", parsed.contactName)
        assertEquals("Acme Corp", parsed.contactOrg)
        assertEquals("+15551234567", parsed.phone)
        assertEquals("jane@example.com", parsed.email)
    }

    @Test
    fun `parse uppercase email and geo uris correctly`() {
        val emailParsed = BarcodeParser.parseRawString("MAILTO:user@domain.com?subject=Hi", "QR_CODE")
        assertEquals(CodeType.EMAIL, emailParsed.type)
        assertEquals("user@domain.com", emailParsed.email)

        val geoParsed = BarcodeParser.parseRawString("GEO:37.7749,-122.4194", "QR_CODE")
        assertEquals(CodeType.LOCATION, geoParsed.type)
        assertEquals(37.7749, geoParsed.geoLat!!, 0.0001)
        assertEquals(-122.4194, geoParsed.geoLng!!, 0.0001)
    }

    @Test
    fun `offline barcode validation and multi-format generation`() {
        // 12 digits EAN-13 auto-computes check digit: 400638133393 -> 1 (4006381333931)
        val eanVal = QrGenerator.validateBarcodeInput(SupportedBarcodeFormat.EAN_13, "400638133393")
        assertTrue(eanVal.isValid)
        assertEquals("4006381333931", eanVal.normalizedContent)
        assertEquals(1, eanVal.computedCheckDigit)

        val badEan = QrGenerator.validateBarcodeInput(SupportedBarcodeFormat.EAN_13, "4006381333939")
        assertFalse(badEan.isValid)

        val code128Bmp = QrGenerator.generateBarcodeBitmap("SKU-12345", SupportedBarcodeFormat.CODE_128, 400, 160)
        assertNotNull(code128Bmp)
        assertEquals(400, code128Bmp!!.width)
        assertEquals(160, code128Bmp.height)

        val aztecBmp = QrGenerator.generateBarcodeBitmap("OFFLINE-PASS-01", SupportedBarcodeFormat.AZTEC, 300, 300)
        assertNotNull(aztecBmp)
    }

    @Test
    fun `offline inspector strips trackers and detects url risks`() {
        val (clean, removed) = OfflineInspector.stripUrlTrackers("https://shop.example.com/p/1?id=42&utm_source=ig&fbclid=abc123")
        assertEquals("https://shop.example.com/p/1?id=42", clean)
        assertEquals(2, removed)

        val ipInspection = OfflineInspector.inspectUrl("http://192.168.1.50/login.apk")
        assertEquals(OfflineVerdict.WARNING, ipInspection.verdict)

        assertEquals("Germany", OfflineInspector.lookupGs1Country("4006381333931"))
        assertEquals(true, OfflineInspector.verifyGs1CheckDigit("4006381333931"))
    }

    @Test
    fun `offline json export and import round-trips scan history`() {
        val sample = listOf(
            ScanItem(
                id = 1,
                rawValue = "https://example.org",
                displayTitle = "example.org",
                displaySubtitle = "https://example.org",
                codeFormat = "QR Code",
                codeType = CodeType.URL,
                timestamp = 1700000000000L,
                isFavorite = true
            )
        )
        val json = OfflineExportHelper.exportHistoryToJson(sample)
        val restored = OfflineExportHelper.importHistoryFromJson(json)
        assertEquals(1, restored.size)
        assertEquals("https://example.org", restored[0].rawValue)
        assertEquals(CodeType.URL, restored[0].codeType)
        assertTrue(restored[0].isFavorite)

        val csv = OfflineExportHelper.exportHistoryToCsv(sample)
        assertTrue(csv.contains("Title,Subtitle,Format,Type,Favorite,Timestamp,RawValue"))
        assertTrue(csv.contains("https://example.org"))
    }

    @Test
    fun `pdf page range parser handles ranges single pages and bounds`() {
        val parsed = com.example.util.PdfToolsEngine.parsePageRange("1-3, 5, 8-6, 99", totalPages = 10)
        assertEquals(listOf(0, 1, 2, 4, 7, 6, 5), parsed)
        assertTrue(com.example.util.PdfToolsEngine.parsePageRange("", totalPages = 5).isEmpty())
    }

    @Test
    fun `pdf studio exposes all 16 document and pdf tools`() {
        val titles = com.example.ui.screens.pdf.PdfToolType.entries.map { it.title }
        assertEquals(16, titles.size)
        listOf(
            "PDF to Word", "PDF to JPG", "Word to PDF", "Image to Text",
            "JPG to PDF", "PDF to Excel", "PDF to PPT", "PPT to PDF",
            "Merge PDF", "Split PDF", "Organize PDF", "Rotate PDF Pages",
            "Delete PDF Pages", "Add Watermark", "Protect PDF", "Sign PDF"
        ).forEach { expected ->
            assertTrue("Missing tool: $expected", titles.contains(expected))
        }
    }

    @Test
    fun `offline content analyzer evaluates phishing urls and wifi security`() = kotlinx.coroutines.test.runTest {
        val urlResult = com.example.util.OfflineContentAnalyzer.analyzeContent(
            content = "http://bank-secure-login-verify.example.com",
            type = CodeType.URL
        )
        assertEquals(com.example.util.SecurityRating.DANGEROUS, urlResult.securityLevel)
        assertEquals("Web Link", urlResult.category)

        val wifiResult = com.example.util.OfflineContentAnalyzer.analyzeContent(
            content = "WIFI:S:Guest;T:nopass;;",
            type = CodeType.WIFI
        )
        assertEquals(com.example.util.SecurityRating.CAUTION, wifiResult.securityLevel)
        assertEquals("Wi-Fi Network", wifiResult.category)
    }

    @Test
    fun `offline id card heuristic parser extracts name id number and dates`() {
        val ocrSample = """
            DRIVER LICENSE
            FN: Alex Rivera
            ID: DL98765432
            DOB: 1992-04-18
            EXP: 2029-04-18
        """.trimIndent()
        val card = com.example.util.OfflineContentAnalyzer.parseIdCardHeuristics(ocrSample)
        assertEquals("Driver's License", card.documentType)
        assertEquals("Alex Rivera", card.fullName)
        assertEquals("DL98765432", card.idNumber)
        assertEquals("1992-04-18", card.dateOfBirth)
        assertEquals("2029-04-18", card.expiryDate)
        assertTrue(com.example.ui.navigation.AppScreen.entries.none { it.name == "TRANSLATION" })
    }
}

