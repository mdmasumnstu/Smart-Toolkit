package com.example.ui.screens

import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CodeType
import com.example.ui.theme.VibrantAmber
import com.example.ui.theme.VibrantCyan
import com.example.ui.theme.VibrantIndigo
import com.example.ui.theme.VibrantTeal
import com.example.ui.theme.VibrantViolet
import com.example.ui.theme.colorfulCardBorder
import com.example.ui.theme.colorfulCardBrush
import com.example.ui.theme.studioCardBorder
import com.example.util.OfflineInspector
import com.example.util.QrGenerator
import com.example.util.ShareHelper
import com.example.util.SupportedBarcodeFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.log2

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineToolsScreen(
    onSaveToHistory: (content: String, format: String, type: CodeType, title: String) -> Unit,
    onBack: () -> Unit,
    initialTabIndex: Int? = null,
    onConsumeInitialTab: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(initialTabIndex?.coerceIn(0, 3) ?: 0) }
    val tabs = listOf(
        Triple("Password Gen", Icons.Default.Lock, VibrantViolet),
        Triple("URL Cleaner", Icons.Default.CleaningServices, VibrantTeal),
        Triple("GS1 & Check Digit", Icons.Default.QrCodeScanner, VibrantAmber),
        Triple("Base64 & Hash", Icons.Default.Fingerprint, VibrantIndigo)
    )
    val activeColor = tabs[selectedTab].third

    LaunchedEffect(initialTabIndex) {
        if (initialTabIndex != null) {
            selectedTab = initialTabIndex.coerceIn(0, tabs.lastIndex)
            onConsumeInitialTab()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(
                                    Brush.linearGradient(listOf(activeColor, VibrantCyan)),
                                    RoundedCornerShape(9.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.OfflineBolt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Offline Toolkit",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("offline_tools_back_button")) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp,
                containerColor = Color.Transparent,
                contentColor = activeColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                tabs.forEachIndexed { index, (label, icon, accent) ->
                    val isSel = selectedTab == index
                    Tab(
                        selected = isSel,
                        onClick = { selectedTab = index },
                        selectedContentColor = accent,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSel) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        },
                        modifier = Modifier.testTag("offline_tool_tab_$index")
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                when (selectedTab) {
                    0 -> OfflinePasswordTool(onSaveToHistory = onSaveToHistory)
                    1 -> OfflineUrlCleanerTool(onSaveToHistory = onSaveToHistory)
                    2 -> OfflineGs1Tool()
                    3 -> OfflineHashAndBase64Tool()
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun OfflinePasswordTool(
    onSaveToHistory: (content: String, format: String, type: CodeType, title: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var length by remember { mutableFloatStateOf(16f) }
    var useUpper by remember { mutableStateOf(true) }
    var useLower by remember { mutableStateOf(true) }
    var useDigits by remember { mutableStateOf(true) }
    var useSymbols by remember { mutableStateOf(true) }
    var avoidAmbiguous by remember { mutableStateOf(true) }
    var password by remember { mutableStateOf("") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }

    fun regenerate() {
        password = generateSecurePassword(
            length = length.toInt(),
            upper = useUpper,
            lower = useLower,
            digits = useDigits,
            symbols = useSymbols,
            avoidAmbiguous = avoidAmbiguous
        )
    }

    LaunchedEffect(Unit) { regenerate() }

    LaunchedEffect(password) {
        qrBitmap = if (password.isNotBlank()) {
            withContext(Dispatchers.Default) {
                QrGenerator.generateQrBitmap(password, size = 560)
            }
        } else null
    }

    val poolSize = remember(useUpper, useLower, useDigits, useSymbols) {
        (if (useUpper) 26 else 0) + (if (useLower) 26 else 0) + (if (useDigits) 10 else 0) + (if (useSymbols) 20 else 0)
    }.coerceAtLeast(10)
    val entropyBits = (length * log2(poolSize.toDouble())).toInt()

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = colorfulCardBorder(VibrantViolet),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorfulCardBrush(VibrantViolet, VibrantIndigo))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Cryptographic Password & Key Generator",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = password,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("generated_password_text")
                    )
                    IconButton(
                        onClick = { ShareHelper.copyToClipboard(context, password, "Generated Password") },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy password")
                    }
                    IconButton(
                        onClick = { regenerate() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("regenerate_password_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Regenerate password")
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Length: ${length.toInt()} chars", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = "~$entropyBits bits entropy",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (entropyBits >= 80) Color(0xFF10B981) else Color(0xFFF59E0B)
                    )
                }
                LinearProgressIndicator(
                    progress = { (entropyBits / 128f).coerceIn(0.1f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (entropyBits >= 80) Color(0xFF10B981) else Color(0xFFF59E0B)
                )
                Slider(
                    value = length,
                    onValueChange = {
                        length = it
                        regenerate()
                    },
                    valueRange = 8f..48f
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = useUpper, onClick = { useUpper = !useUpper; regenerate() }, label = { Text("A-Z") })
                FilterChip(selected = useLower, onClick = { useLower = !useLower; regenerate() }, label = { Text("a-z") })
                FilterChip(selected = useDigits, onClick = { useDigits = !useDigits; regenerate() }, label = { Text("0-9") })
                FilterChip(selected = useSymbols, onClick = { useSymbols = !useSymbols; regenerate() }, label = { Text("!@#") })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Avoid ambiguous (0/O, 1/l/I)", fontSize = 13.sp)
                Switch(checked = avoidAmbiguous, onCheckedChange = { avoidAmbiguous = it; regenerate() })
            }

            qrBitmap?.let { bmp ->
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, Color.LightGray.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = "Password QR Code", modifier = Modifier.fillMaxSize())
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                val saved = ShareHelper.saveBitmapToGalleryAsync(context, bmp, "Password_QR")
                                if (saved) {
                                    onSaveToHistory(password, "QR Code", CodeType.TEXT, "Generated Key QR")
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save QR", fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = { scope.launch { ShareHelper.shareBitmapAsync(context, bmp) } },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share QR", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineUrlCleanerTool(
    onSaveToHistory: (content: String, format: String, type: CodeType, title: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var inputUrl by remember { mutableStateOf("") }

    val (cleanedUrl, strippedCount) = remember(inputUrl) {
        if (inputUrl.isBlank()) "" to 0 else OfflineInspector.stripUrlTrackers(inputUrl)
    }
    val safety = remember(inputUrl) {
        if (inputUrl.isBlank()) null else OfflineInspector.inspectUrl(inputUrl)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = colorfulCardBorder(VibrantTeal),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorfulCardBrush(VibrantTeal, VibrantCyan))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "URL Privacy & Tracker Stripper",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = inputUrl,
                onValueChange = { inputUrl = it },
                label = { Text("Paste URL") },
                placeholder = { Text("https://example.com/item?utm_source=ads&id=42") },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("url_cleaner_input")
            )

            if (safety != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (strippedCount > 0) "Removed $strippedCount tracker(s)" else "No tracking parameters found",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (strippedCount > 0) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = cleanedUrl,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                        safety.findings.forEach { note ->
                            Text("• $note", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { ShareHelper.copyToClipboard(context, cleanedUrl, "Clean URL") },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("url_cleaner_copy_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Clean", fontSize = 13.sp)
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                val bmp = withContext(Dispatchers.Default) {
                                    QrGenerator.generateQrBitmap(cleanedUrl, size = 700)
                                }
                                if (bmp != null) {
                                    val saved = ShareHelper.saveBitmapToGalleryAsync(context, bmp, "Clean_URL_QR")
                                    if (saved) {
                                        onSaveToHistory(cleanedUrl, "QR Code", CodeType.URL, "Clean URL QR")
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save as QR", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineGs1Tool() {
    var codeInput by remember { mutableStateOf("") }
    var selectedFormat by remember { mutableStateOf(SupportedBarcodeFormat.EAN_13) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val validation = remember(selectedFormat, codeInput) {
        QrGenerator.validateBarcodeInput(selectedFormat, codeInput)
    }
    val country = remember(selectedFormat, validation.normalizedContent, validation.isValid) {
        if (validation.isValid && selectedFormat in listOf(SupportedBarcodeFormat.EAN_13, SupportedBarcodeFormat.UPC_A)) {
            OfflineInspector.lookupGs1Country(validation.normalizedContent)
        } else null
    }

    LaunchedEffect(validation.isValid, validation.normalizedContent, selectedFormat) {
        previewBitmap = if (validation.isValid) {
            withContext(Dispatchers.Default) {
                QrGenerator.generateBarcodeBitmap(validation.normalizedContent, selectedFormat, width = 760, height = 280)
            }
        } else null
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = colorfulCardBorder(VibrantAmber),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorfulCardBrush(VibrantAmber, VibrantCyan))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "GS1 Check-Digit & Country Lookup",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(SupportedBarcodeFormat.EAN_13, SupportedBarcodeFormat.UPC_A, SupportedBarcodeFormat.EAN_8).forEach { fmt ->
                    FilterChip(
                        selected = selectedFormat == fmt,
                        onClick = { selectedFormat = fmt },
                        label = { Text(fmt.displayName) }
                    )
                }
            }

            OutlinedTextField(
                value = codeInput,
                onValueChange = { ch -> if (ch.all { it.isDigit() }) codeInput = ch },
                label = { Text("Enter ${selectedFormat.displayName} digits") },
                placeholder = { Text(selectedFormat.hintText) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gs1_tool_input")
            )

            if (codeInput.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = (if (validation.isValid) Color(0xFF10B981) else Color(0xFFF59E0B)).copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (validation.isValid) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (validation.isValid) Color(0xFF10B981) else Color(0xFFF59E0B),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(validation.message, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        if (validation.isValid) {
                            Text("Full Code: ${validation.normalizedContent}", fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                        }
                        if (country != null) {
                            Text("GS1 Registration Region: $country", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            previewBitmap?.let { bmp ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, Color.LightGray.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "GS1 Barcode Preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflineHashAndBase64Tool() {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }

    val base64Encoded = remember(inputText) {
        if (inputText.isEmpty()) "" else Base64.encodeToString(inputText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }
    val base64Decoded = remember(inputText) {
        if (inputText.isBlank()) "" else try {
            String(Base64.decode(inputText.trim(), Base64.DEFAULT), Charsets.UTF_8)
        } catch (_: Exception) {
            "Not valid Base64"
        }
    }
    val sha256 = remember(inputText) {
        if (inputText.isEmpty()) "" else digestHex(inputText, "SHA-256")
    }
    val md5 = remember(inputText) {
        if (inputText.isEmpty()) "" else digestHex(inputText, "MD5")
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = colorfulCardBorder(VibrantIndigo),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorfulCardBrush(VibrantIndigo, VibrantViolet))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Base64 & Cryptographic Hasher",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("Input Text / Payload") },
                placeholder = { Text("Enter text or Base64 string...") },
                minLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hash_tool_input")
            )

            if (inputText.isNotEmpty()) {
                val byteLen = inputText.toByteArray(Charsets.UTF_8).size
                Text(
                    text = "${inputText.length} characters • $byteLen UTF-8 bytes",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ToolOutputRow("Base64 Encoded", base64Encoded) {
                    ShareHelper.copyToClipboard(context, base64Encoded, "Base64")
                }
                ToolOutputRow("Base64 Decoded", base64Decoded) {
                    ShareHelper.copyToClipboard(context, base64Decoded, "Decoded Text")
                }
                ToolOutputRow("SHA-256", sha256) {
                    ShareHelper.copyToClipboard(context, sha256, "SHA-256")
                }
                ToolOutputRow("MD5", md5) {
                    ShareHelper.copyToClipboard(context, md5, "MD5")
                }
            }
        }
    }
}

@Composable
private fun ToolOutputRow(label: String, value: String, onCopy: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(value, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
            IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun generateSecurePassword(
    length: Int,
    upper: Boolean,
    lower: Boolean,
    digits: Boolean,
    symbols: Boolean,
    avoidAmbiguous: Boolean
): String {
    var upperSet = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    var lowerSet = "abcdefghijkmnopqrstuvwxyz"
    var digitSet = "23456789"
    if (!avoidAmbiguous) {
        upperSet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        lowerSet = "abcdefghijklmnopqrstuvwxyz"
        digitSet = "0123456789"
    }
    val symbolSet = "!@#$%^&*()-_=+[]{}"

    val pool = buildString {
        if (upper) append(upperSet)
        if (lower) append(lowerSet)
        if (digits) append(digitSet)
        if (symbols) append(symbolSet)
    }.ifEmpty { lowerSet + digitSet }

    val rnd = SecureRandom()
    return buildString(length) {
        repeat(length) {
            append(pool[rnd.nextInt(pool.length)])
        }
    }
}

private fun digestHex(text: String, algorithm: String): String {
    val bytes = MessageDigest.getInstance(algorithm).digest(text.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
}
