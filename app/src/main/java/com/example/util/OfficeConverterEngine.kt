package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.min

object OfficeConverterEngine {

    private fun xmlEscape(text: String): String {
        val sb = StringBuilder(text.length + 16)
        for (ch in text) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> {
                    // Strip control chars invalid in XML 1.0
                    if (ch == '\t' || ch == '\n' || ch == '\r' || ch.code >= 0x20) {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }

    // -------------------------------------------------------------------------
    // 1. PDF TO WORD (.docx)
    // -------------------------------------------------------------------------
    suspend fun pdfToWordDocx(
        context: Context,
        pdfUri: Uri,
        outputFile: File,
        embedPageImagesForScanned: Boolean = true
    ): File = withContext(Dispatchers.IO) {
        PdfToolsEngine.ensureInitialized(context)
        val tmpPdf = PdfToolsEngine.copyUriToTempFile(context, pdfUri, "p2w_", ".pdf")
        try {
            val pageTexts = mutableListOf<String>()
            PDDocument.load(tmpPdf).use { doc ->
                val stripper = PDFTextStripper()
                for (p in 1..doc.numberOfPages) {
                    stripper.startPage = p
                    stripper.endPage = p
                    pageTexts.add(stripper.getText(doc).trim())
                }
            }

            // Render images for pages that have no extractable text (e.g., scanned PDFs)
            val pageImages = mutableMapOf<Int, ByteArray>()
            val pageImageDims = mutableMapOf<Int, Pair<Int, Int>>()
            if (embedPageImagesForScanned) {
                ParcelFileDescriptor.open(tmpPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            val textLen = pageTexts.getOrNull(i)?.length ?: 0
                            if (textLen < 15) {
                                renderer.openPage(i).use { page ->
                                    val w = 1080
                                    val h = (page.height * (w.toFloat() / page.width.coerceAtLeast(1))).toInt().coerceAtLeast(1)
                                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                    bmp.eraseColor(Color.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    val baos = ByteArrayOutputStream()
                                    bmp.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                                    bmp.recycle()
                                    pageImages[i] = baos.toByteArray()
                                    pageImageDims[i] = w to h
                                }
                            }
                        }
                    }
                }
            }

            FileOutputStream(outputFile).use { fos ->
                ZipOutputStream(fos).use { zos ->
                    // [Content_Types].xml
                    writeZipEntry(
                        zos,
                        "[Content_Types].xml",
                        """
                        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                          <Default Extension="xml" ContentType="application/xml"/>
                          <Default Extension="jpg" ContentType="image/jpeg"/>
                          <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                          <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
                        </Types>
                        """.trimIndent()
                    )

                    // _rels/.rels
                    writeZipEntry(
                        zos,
                        "_rels/.rels",
                        """
                        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
                        </Relationships>
                        """.trimIndent()
                    )

                    // word/styles.xml
                    writeZipEntry(
                        zos,
                        "word/styles.xml",
                        """
                        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                        <w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                          <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
                            <w:name w:val="Normal"/>
                            <w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/><w:sz w:val="22"/></w:rPr>
                          </w:style>
                          <w:style w:type="paragraph" w:styleId="Heading2">
                            <w:name w:val="heading 2"/>
                            <w:pPr><w:spacing w:before="160" w:after="80"/></w:pPr>
                            <w:rPr><w:b/><w:color w:val="1E40AF"/><w:sz w:val="26"/></w:rPr>
                          </w:style>
                        </w:styles>
                        """.trimIndent()
                    )

                    // word/_rels/document.xml.rels
                    val docRels = buildString {
                        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                        append("""<Relationship Id="rIdStyles" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
                        pageImages.keys.sorted().forEach { idx ->
                            append("""<Relationship Id="rIdImg$idx" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/page_${idx + 1}.jpg"/>""")
                        }
                        append("</Relationships>")
                    }
                    writeZipEntry(zos, "word/_rels/document.xml.rels", docRels)

                    // Media entries
                    pageImages.forEach { (idx, bytes) ->
                        zos.putNextEntry(ZipEntry("word/media/page_${idx + 1}.jpg"))
                        zos.write(bytes)
                        zos.closeEntry()
                    }

                    // word/document.xml
                    val docXml = buildString {
                        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                        append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"><w:body>""")

                        val total = maxOf(pageTexts.size, pageImages.size)
                        for (i in 0 until total) {
                            if (i > 0) {
                                append("""<w:p><w:r><w:br w:type="page"/></w:r></w:p>""")
                            }
                            append("""<w:p><w:pPr><w:pStyle w:val="Heading2"/></w:pPr><w:r><w:t>Page ${i + 1}</w:t></w:r></w:p>""")

                            val text = pageTexts.getOrNull(i).orEmpty()
                            if (text.isNotBlank()) {
                                val lines = text.split("\n")
                                for (line in lines) {
                                    val clean = line.trimEnd()
                                    if (clean.isEmpty()) {
                                        append("<w:p/>")
                                    } else {
                                        append("""<w:p><w:r><w:t xml:space="preserve">${xmlEscape(clean)}</w:t></w:r></w:p>""")
                                    }
                                }
                            }

                            val dims = pageImageDims[i]
                            if (dims != null) {
                                val maxEmuW = 5400000L // ~5.9 inches
                                val emuH = (maxEmuW * dims.second) / dims.first.coerceAtLeast(1)
                                val docPrId = i + 1
                                append(
                                    """
                                    <w:p><w:r><w:drawing><wp:inline>
                                      <wp:extent cx="$maxEmuW" cy="$emuH"/>
                                      <wp:docPr id="$docPrId" name="PageImage$docPrId"/>
                                      <a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
                                        <pic:pic>
                                          <pic:nvPicPr><pic:cNvPr id="$docPrId" name="page_${i + 1}.jpg"/><pic:cNvPicPr/></pic:nvPicPr>
                                          <pic:blipFill><a:blip r:embed="rIdImg$i"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>
                                          <pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$maxEmuW" cy="$emuH"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>
                                        </pic:pic>
                                      </a:graphicData></a:graphic>
                                    </wp:inline></w:drawing></w:r></w:p>
                                    """.trimIndent()
                                )
                            }
                        }

                        append("""<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1080" w:right="1080" w:bottom="1080" w:left="1080"/></w:sectPr>""")
                        append("</w:body></w:document>")
                    }
                    writeZipEntry(zos, "word/document.xml", docXml)
                }
            }
            outputFile
        } finally {
            tmpPdf.delete()
        }
    }

    // -------------------------------------------------------------------------
    // 2. PDF TO EXCEL (.xlsx)
    // -------------------------------------------------------------------------
    suspend fun pdfToExcelXlsx(
        context: Context,
        pdfUri: Uri,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        PdfToolsEngine.ensureInitialized(context)
        val tmpPdf = PdfToolsEngine.copyUriToTempFile(context, pdfUri, "p2x_", ".pdf")
        try {
            val pagesLines = mutableListOf<List<List<String>>>()
            PDDocument.load(tmpPdf).use { doc ->
                val stripper = PDFTextStripper()
                for (p in 1..doc.numberOfPages) {
                    stripper.startPage = p
                    stripper.endPage = p
                    val raw = stripper.getText(doc)
                    val rows = raw.lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .map { line ->
                            when {
                                line.contains("\t") -> line.split("\t").map { it.trim() }
                                line.contains("|") -> line.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                                Regex("\\s{2,}").containsMatchIn(line) -> line.split(Regex("\\s{2,}")).map { it.trim() }
                                else -> listOf(line)
                            }
                        }
                    pagesLines.add(rows.ifEmpty { listOf(listOf("(No extractable text on Page $p)")) })
                }
            }

            if (pagesLines.isEmpty()) {
                pagesLines.add(listOf(listOf("Empty PDF")))
            }

            FileOutputStream(outputFile).use { fos ->
                ZipOutputStream(fos).use { zos ->
                    val contentTypes = buildString {
                        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
                        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
                        append("""<Default Extension="xml" ContentType="application/xml"/>""")
                        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
                        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
                        pagesLines.indices.forEach { idx ->
                            append("""<Override PartName="/xl/worksheets/sheet${idx + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
                        }
                        append("</Types>")
                    }
                    writeZipEntry(zos, "[Content_Types].xml", contentTypes)

                    writeZipEntry(
                        zos,
                        "_rels/.rels",
                        """
                        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                        </Relationships>
                        """.trimIndent()
                    )

                    writeZipEntry(
                        zos,
                        "xl/styles.xml",
                        """
                        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                          <fonts count="1"><font><sz val="11"/><name val="Calibri"/></font></fonts>
                          <fills count="1"><fill><patternFill patternType="none"/></fill></fills>
                          <borders count="1"><border/></borders>
                          <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
                          <cellXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/></cellXfs>
                        </styleSheet>
                        """.trimIndent()
                    )

                    val wbXml = buildString {
                        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""")
                        pagesLines.indices.forEach { idx ->
                            append("""<sheet name="Page_${idx + 1}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
                        }
                        append("</sheets></workbook>")
                    }
                    writeZipEntry(zos, "xl/workbook.xml", wbXml)

                    val wbRels = buildString {
                        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                        pagesLines.indices.forEach { idx ->
                            append("""<Relationship Id="rId${idx + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${idx + 1}.xml"/>""")
                        }
                        append("""<Relationship Id="rIdStyles" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
                        append("</Relationships>")
                    }
                    writeZipEntry(zos, "xl/_rels/workbook.xml.rels", wbRels)

                    pagesLines.forEachIndexed { sheetIdx, rows ->
                        val sheetXml = buildString {
                            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
                            rows.forEachIndexed { rIdx, cols ->
                                val rowNum = rIdx + 1
                                append("""<row r="$rowNum">""")
                                cols.forEachIndexed { cIdx, cellVal ->
                                    val ref = "${colIndexToLetters(cIdx)}$rowNum"
                                    append("""<c r="$ref" t="inlineStr"><is><t xml:space="preserve">${xmlEscape(cellVal)}</t></is></c>""")
                                }
                                append("</row>")
                            }
                            append("</sheetData></worksheet>")
                        }
                        writeZipEntry(zos, "xl/worksheets/sheet${sheetIdx + 1}.xml", sheetXml)
                    }
                }
            }
            outputFile
        } finally {
            tmpPdf.delete()
        }
    }

    private fun colIndexToLetters(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        }
        return sb.toString()
    }

    // -------------------------------------------------------------------------
    // 3. PDF TO PPT (.pptx)
    // -------------------------------------------------------------------------
    suspend fun pdfToPptPptx(
        context: Context,
        pdfUri: Uri,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        val tmpPdf = PdfToolsEngine.copyUriToTempFile(context, pdfUri, "p2p_", ".pdf")
        try {
            val slidesBytes = mutableListOf<ByteArray>()
            val slidesDims = mutableListOf<Pair<Int, Int>>()
            ParcelFileDescriptor.open(tmpPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val targetW = 1280
                            val targetH = (page.height * (targetW.toFloat() / page.width.coerceAtLeast(1))).toInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val baos = ByteArrayOutputStream()
                            bmp.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                            bmp.recycle()
                            slidesBytes.add(baos.toByteArray())
                            slidesDims.add(targetW to targetH)
                        }
                    }
                }
            }
            if (slidesBytes.isEmpty()) throw IllegalStateException("PDF contains no renderable pages")

            val slideCx = 12192000L // 16:9 widescreen width in EMU
            val slideCy = 6858000L  // 16:9 widescreen height in EMU

            FileOutputStream(outputFile).use { fos ->
                ZipOutputStream(fos).use { zos ->
                    val contentTypes = buildString {
                        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
                        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
                        append("""<Default Extension="xml" ContentType="application/xml"/>""")
                        append("""<Default Extension="jpg" ContentType="image/jpeg"/>""")
                        append("""<Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>""")
                        append("""<Override PartName="/ppt/slideMasters/slideMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml"/>""")
                        append("""<Override PartName="/ppt/slideLayouts/slideLayout1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml"/>""")
                        append("""<Override PartName="/ppt/theme/theme1.xml" ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>""")
                        slidesBytes.indices.forEach { idx ->
                            append("""<Override PartName="/ppt/slides/slide${idx + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>""")
                        }
                        append("</Types>")
                    }
                    writeZipEntry(zos, "[Content_Types].xml", contentTypes)

                    writeZipEntry(
                        zos,
                        "_rels/.rels",
                        """
                        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
                        </Relationships>
                        """.trimIndent()
                    )

                    val presXml = buildString {
                        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                        append("""<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">""")
                        append("""<p:sldMasterIdLst><p:sldMasterId id="2147483648" r:id="rIdMaster"/></p:sldMasterIdLst>""")
                        append("<p:sldIdLst>")
                        slidesBytes.indices.forEach { idx ->
                            append("""<p:sldId id="${256 + idx}" r:id="rIdSlide${idx + 1}"/>""")
                        }
                        append("</p:sldIdLst>")
                        append("""<p:sldSz cx="$slideCx" cy="$slideCy"/><p:notesSz cx="6858000" cy="9144000"/>""")
                        append("</p:presentation>")
                    }
                    writeZipEntry(zos, "ppt/presentation.xml", presXml)

                    val presRels = buildString {
                        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                        append("""<Relationship Id="rIdMaster" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="slideMasters/slideMaster1.xml"/>""")
                        append("""<Relationship Id="rIdTheme" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="theme/theme1.xml"/>""")
                        slidesBytes.indices.forEach { idx ->
                            append("""<Relationship Id="rIdSlide${idx + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${idx + 1}.xml"/>""")
                        }
                        append("</Relationships>")
                    }
                    writeZipEntry(zos, "ppt/_rels/presentation.xml.rels", presRels)

                    writeZipEntry(
                        zos,
                        "ppt/theme/theme1.xml",
                        """
                        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                        <a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="Office Theme">
                          <a:themeElements>
                            <a:clrScheme name="Office">
                              <a:dk1><a:sysClr val="windowText" lastClr="000000"/></a:dk1><a:lt1><a:sysClr val="window" lastClr="FFFFFF"/></a:lt1>
                              <a:dk2><a:srgbClr val="1F497D"/></a:dk2><a:lt2><a:srgbClr val="EEECE1"/></a:lt2>
                              <a:accent1><a:srgbClr val="4F81BD"/></a:accent1><a:accent2><a:srgbClr val="C0504D"/></a:accent2>
                              <a:accent3><a:srgbClr val="9BBB59"/></a:accent3><a:accent4><a:srgbClr val="8064A2"/></a:accent4>
                              <a:accent5><a:srgbClr val="4BACC6"/></a:accent5><a:accent6><a:srgbClr val="F79646"/></a:accent6>
                              <a:hlink><a:srgbClr val="0000FF"/></a:hlink><a:folHlink><a:srgbClr val="800080"/></a:folHlink>
                            </a:clrScheme>
                            <a:fontScheme name="Office"><a:majorFont><a:latin typeface="Calibri"/></a:majorFont><a:minorFont><a:latin typeface="Calibri"/></a:minorFont></a:fontScheme>
                            <a:fmtScheme name="Office"><a:fillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:fillStyleLst><a:lnStyleLst><a:ln w="9525"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln></a:lnStyleLst><a:effectStyleLst><a:effectStyle><a:effectLst/></a:effectStyle></a:effectStyleLst><a:bgFillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:bgFillStyleLst></a:fmtScheme>
                          </a:themeElements>
                        </a:theme>
                        """.trimIndent()
                    )

                    writeZipEntry(
                        zos,
                        "ppt/slideMasters/slideMaster1.xml",
                        """
                        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                        <p:sldMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
                          <p:cSld><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr/></p:spTree></p:cSld>
                          <p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/>
                          <p:sldLayoutIdLst><p:sldLayoutId id="2147483649" r:id="rId1"/></p:sldLayoutIdLst>
                        </p:sldMaster>
                        """.trimIndent()
                    )

                    writeZipEntry(
                        zos,
                        "ppt/slideMasters/_rels/slideMaster1.xml.rels",
                        """
                        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
                          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="../theme/theme1.xml"/>
                        </Relationships>
                        """.trimIndent()
                    )

                    writeZipEntry(
                        zos,
                        "ppt/slideLayouts/slideLayout1.xml",
                        """
                        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                        <p:sldLayout xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" type="blank">
                          <p:cSld><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr/></p:spTree></p:cSld>
                        </p:sldLayout>
                        """.trimIndent()
                    )

                    writeZipEntry(
                        zos,
                        "ppt/slideLayouts/_rels/slideLayout1.xml.rels",
                        """
                        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="../slideMasters/slideMaster1.xml"/>
                        </Relationships>
                        """.trimIndent()
                    )

                    slidesBytes.forEachIndexed { idx, jpgBytes ->
                        val num = idx + 1
                        val (w, h) = slidesDims[idx]
                        val scale = min(slideCx.toDouble() / w, slideCy.toDouble() / h)
                        val picW = (w * scale).toLong()
                        val picH = (h * scale).toLong()
                        val offX = (slideCx - picW) / 2L
                        val offY = (slideCy - picH) / 2L

                        zos.putNextEntry(ZipEntry("ppt/media/slide$num.jpg"))
                        zos.write(jpgBytes)
                        zos.closeEntry()

                        writeZipEntry(
                            zos,
                            "ppt/slides/_rels/slide$num.xml.rels",
                            """
                            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                              <Relationship Id="rIdLayout" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
                              <Relationship Id="rIdImg" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="../media/slide$num.jpg"/>
                            </Relationships>
                            """.trimIndent()
                        )

                        writeZipEntry(
                            zos,
                            "ppt/slides/slide$num.xml",
                            """
                            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                            <p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
                              <p:cSld>
                                <p:spTree>
                                  <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
                                  <p:grpSpPr/>
                                  <p:pic>
                                    <p:nvPicPr><p:cNvPr id="2" name="Page $num"/><p:cNvPicPr/><p:nvPr/></p:nvPicPr>
                                    <p:blipFill><a:blip r:embed="rIdImg"/><a:stretch><a:fillRect/></a:stretch></p:blipFill>
                                    <p:spPr><a:xfrm><a:off x="$offX" y="$offY"/><a:ext cx="$picW" cy="$picH"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr>
                                  </p:pic>
                                </p:spTree>
                              </p:cSld>
                            </p:sld>
                            """.trimIndent()
                        )
                    }
                }
            }
            outputFile
        } finally {
            tmpPdf.delete()
        }
    }

    // -------------------------------------------------------------------------
    // 4. WORD (.docx / .txt) TO PDF
    // -------------------------------------------------------------------------
    private data class WordBlock(
        val text: String,
        val isHeading: Boolean = false,
        val isBold: Boolean = false,
        val pageBreakBefore: Boolean = false
    )

    suspend fun wordToPdf(
        context: Context,
        wordUri: Uri,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(wordUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not open selected Word document")

        val blocks = mutableListOf<WordBlock>()
        val mediaImages = mutableListOf<Bitmap>()

        val isZip = rawBytes.size >= 4 && rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()
        if (isZip) {
            var docXmlBytes: ByteArray? = null
            ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        docXmlBytes = zis.readBytes()
                    } else if (entry.name.startsWith("word/media/") && !entry.isDirectory) {
                        val imgBytes = zis.readBytes()
                        BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)?.let { mediaImages.add(it) }
                    }
                    entry = zis.nextEntry
                }
            }
            val xml = docXmlBytes ?: throw IllegalStateException("Invalid .docx file (missing word/document.xml)")
            blocks.addAll(parseDocxDocumentXml(xml))
        } else {
            // Fallback for plain text / UTF-8 documents
            val text = String(rawBytes, Charsets.UTF_8)
            text.lines().forEach { line ->
                blocks.add(WordBlock(text = line))
            }
        }

        if (blocks.isEmpty() && mediaImages.isEmpty()) {
            blocks.add(WordBlock("(Empty document)"))
        }

        val doc = PdfDocument()
        try {
            val pageW = 1190
            val pageH = 1684
            val margin = 84
            val contentW = pageW - margin * 2

            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = 24f
                typeface = Typeface.SANS_SERIF
            }
            val boldPaint = TextPaint(bodyPaint).apply {
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 34f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            var pageNum = 1
            var currentPage = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            currentPage.canvas.drawColor(Color.WHITE)
            var cursorY = margin.toFloat()

            fun nextPage() {
                doc.finishPage(currentPage)
                pageNum++
                currentPage = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                currentPage.canvas.drawColor(Color.WHITE)
                cursorY = margin.toFloat()
            }

            for (block in blocks) {
                if (block.pageBreakBefore && cursorY > margin + 20f) {
                    nextPage()
                }
                if (block.text.isBlank()) {
                    cursorY += 18f
                    if (cursorY > pageH - margin) nextPage()
                    continue
                }
                val paint = when {
                    block.isHeading -> headingPaint
                    block.isBold -> boldPaint
                    else -> bodyPaint
                }
                val layout = StaticLayout.Builder.obtain(block.text, 0, block.text.length, paint, contentW)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(6f, 1.15f)
                    .build()

                if (cursorY + layout.height > pageH - margin) {
                    nextPage()
                }
                currentPage.canvas.save()
                currentPage.canvas.translate(margin.toFloat(), cursorY)
                layout.draw(currentPage.canvas)
                currentPage.canvas.restore()
                cursorY += layout.height + if (block.isHeading) 18f else 12f
            }

            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            for (img in mediaImages) {
                val scale = min(contentW.toFloat() / img.width.coerceAtLeast(1), 700f / img.height.coerceAtLeast(1))
                val drawW = (img.width * scale).toInt()
                val drawH = (img.height * scale).toInt()
                if (cursorY + drawH > pageH - margin) nextPage()
                currentPage.canvas.drawBitmap(
                    img,
                    null,
                    Rect(margin, cursorY.toInt(), margin + drawW, cursorY.toInt() + drawH),
                    bmpPaint
                )
                cursorY += drawH + 18f
                img.recycle()
            }

            doc.finishPage(currentPage)
            FileOutputStream(outputFile).use { fos ->
                doc.writeTo(fos)
                fos.flush()
            }
            outputFile
        } finally {
            doc.close()
        }
    }

    private fun parseDocxDocumentXml(xmlBytes: ByteArray): List<WordBlock> {
        val blocks = mutableListOf<WordBlock>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var inParagraph = false
        var isHeading = false
        var isBold = false
        var pageBreak = false
        val pText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = parser.name?.substringAfter(':')
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "p" -> {
                        inParagraph = true
                        isHeading = false
                        isBold = false
                        pageBreak = false
                        pText.clear()
                    }
                    "pStyle" -> if (inParagraph) {
                        val style = parser.getAttributeValue(null, "w:val")
                            ?: parser.getAttributeValue(null, "val")
                        if (style != null && (style.contains("Heading", true) || style.contains("Title", true))) {
                            isHeading = true
                        }
                    }
                    "b" -> if (inParagraph) isBold = true
                    "br" -> if (inParagraph) {
                        val brType = parser.getAttributeValue(null, "w:type")
                            ?: parser.getAttributeValue(null, "type")
                        if (brType == "page") pageBreak = true else pText.append("\n")
                    }
                    "tab" -> if (inParagraph) pText.append("    ")
                    "t" -> if (inParagraph) {
                        pText.append(parser.nextText())
                    }
                }
                XmlPullParser.END_TAG -> if (tag == "p" && inParagraph) {
                    blocks.add(
                        WordBlock(
                            text = pText.toString(),
                            isHeading = isHeading,
                            isBold = isBold,
                            pageBreakBefore = pageBreak
                        )
                    )
                    inParagraph = false
                }
            }
            event = parser.next()
        }
        return blocks
    }

    // -------------------------------------------------------------------------
    // 5. PPT (.pptx) TO PDF
    // -------------------------------------------------------------------------
    private data class ParsedSlide(
        val index: Int,
        val paragraphs: List<String>,
        val images: List<Bitmap>
    )

    suspend fun pptToPdf(
        context: Context,
        pptUri: Uri,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(pptUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not open PowerPoint file")

        val slideXmls = mutableMapOf<Int, ByteArray>()
        val slideRels = mutableMapOf<Int, Map<String, String>>()
        val mediaBytes = mutableMapOf<String, ByteArray>()

        val slideRegex = Regex("^ppt/slides/slide(\\d+)\\.xml$")
        val relsRegex = Regex("^ppt/slides/_rels/slide(\\d+)\\.xml\\.rels$")

        ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                val sMatch = slideRegex.matchEntire(name)
                val rMatch = relsRegex.matchEntire(name)
                when {
                    sMatch != null -> slideXmls[sMatch.groupValues[1].toInt()] = zis.readBytes()
                    rMatch != null -> slideRels[rMatch.groupValues[1].toInt()] = parseSlideRels(zis.readBytes())
                    name.startsWith("ppt/media/") && !entry.isDirectory -> mediaBytes[name] = zis.readBytes()
                }
                entry = zis.nextEntry
            }
        }

        if (slideXmls.isEmpty()) {
            throw IllegalStateException("No slides found inside .pptx file")
        }

        val slides = slideXmls.keys.sorted().map { num ->
            val xml = slideXmls[num]!!
            val rels = slideRels[num].orEmpty()
            val (paragraphs, relIds) = parsePptSlideXml(xml)
            val imgs = relIds.mapNotNull { rid ->
                val target = rels[rid]?.removePrefix("../")
                val mediaPath = if (target != null) "ppt/$target" else null
                val bytes = mediaPath?.let { mediaBytes[it] }
                bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            }
            ParsedSlide(num, paragraphs, imgs)
        }

        val doc = PdfDocument()
        try {
            val pageW = 1280
            val pageH = 720
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 36f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(51, 65, 85)
                textSize = 23f
                typeface = Typeface.SANS_SERIF
            }
            val accentPaint = Paint().apply {
                color = Color.rgb(37, 99, 235)
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(148, 163, 184)
                textSize = 18f
            }
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            slides.forEachIndexed { idx, slide ->
                val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create())
                val canvas: Canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                // Top accent bar
                canvas.drawRect(0f, 0f, pageW.toFloat(), 12f, accentPaint)

                val margin = 64
                var y = 56f
                val hasImgs = slide.images.isNotEmpty()
                val textWidth = if (hasImgs && slide.paragraphs.isNotEmpty()) (pageW * 0.54f).toInt() else pageW - margin * 2

                slide.paragraphs.forEachIndexed { pIdx, para ->
                    if (y < pageH - 60) {
                        val paint = if (pIdx == 0) titlePaint else bodyPaint
                        val display = if (pIdx == 0) para else "• $para"
                        val layout = StaticLayout.Builder.obtain(display, 0, display.length, paint, textWidth)
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .setLineSpacing(4f, 1.15f)
                            .build()
                        canvas.save()
                        canvas.translate(margin.toFloat(), y)
                        layout.draw(canvas)
                        canvas.restore()
                        y += layout.height + if (pIdx == 0) 24f else 12f
                    }
                }

                if (hasImgs) {
                    val img = slide.images.first()
                    val imgLeft = if (slide.paragraphs.isNotEmpty()) (pageW * 0.62f).toInt() else margin
                    val availW = (pageW - imgLeft - margin).toFloat()
                    val availH = (pageH - 120).toFloat()
                    val scale = min(availW / img.width.coerceAtLeast(1), availH / img.height.coerceAtLeast(1))
                    val drawW = (img.width * scale).toInt()
                    val drawH = (img.height * scale).toInt()
                    val top = ((pageH - drawH) / 2).coerceAtLeast(48)
                    canvas.drawBitmap(img, null, Rect(imgLeft, top, imgLeft + drawW, top + drawH), bmpPaint)
                    slide.images.forEach { it.recycle() }
                }

                canvas.drawText("Slide ${idx + 1} / ${slides.size}", pageW - 160f, pageH - 28f, footerPaint)
                doc.finishPage(page)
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

    private fun parseSlideRels(bytes: ByteArray): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var ev = parser.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG && parser.name?.substringAfter(':') == "Relationship") {
                val id = parser.getAttributeValue(null, "Id")
                val target = parser.getAttributeValue(null, "Target")
                if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                    map[id] = target
                }
            }
            ev = parser.next()
        }
        return map
    }

    private fun parsePptSlideXml(bytes: ByteArray): Pair<List<String>, List<String>> {
        val paragraphs = mutableListOf<String>()
        val imageRelIds = mutableListOf<String>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var inPara = false
        val pText = StringBuilder()
        var ev = parser.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            val tag = parser.name?.substringAfter(':')
            when (ev) {
                XmlPullParser.START_TAG -> when (tag) {
                    "p" -> {
                        inPara = true
                        pText.clear()
                    }
                    "t" -> if (inPara) {
                        pText.append(parser.nextText())
                    }
                    "blip" -> {
                        val embed = parser.getAttributeValue(null, "r:embed")
                            ?: parser.getAttributeValue(null, "embed")
                        if (!embed.isNullOrBlank()) imageRelIds.add(embed)
                    }
                }
                XmlPullParser.END_TAG -> if (tag == "p" && inPara) {
                    val str = pText.toString().trim()
                    if (str.isNotEmpty()) paragraphs.add(str)
                    inPara = false
                }
            }
            ev = parser.next()
        }
        return paragraphs to imageRelIds
    }

    private fun writeZipEntry(zos: ZipOutputStream, entryName: String, content: String) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }
}
