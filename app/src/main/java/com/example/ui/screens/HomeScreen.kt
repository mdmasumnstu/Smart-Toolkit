package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Portrait
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CodeType
import com.example.data.model.ScanItem
import com.example.ui.navigation.AppScreen
import com.example.ui.screens.pdf.PdfToolType
import com.example.ui.theme.BluePrimary
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.VibrantAmber
import com.example.ui.theme.VibrantCyan
import com.example.ui.theme.VibrantEmerald
import com.example.ui.theme.VibrantIndigo
import com.example.ui.theme.VibrantOrange
import com.example.ui.theme.VibrantPink
import com.example.ui.theme.VibrantRose
import com.example.ui.theme.VibrantTeal
import com.example.ui.theme.VibrantViolet
import com.example.ui.theme.colorfulCardBorder
import com.example.ui.theme.colorfulCardBrush
import com.example.ui.theme.studioCardBorder
import com.example.util.BitmapUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HomeSearchEntry(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val keywords: String,
    val icon: ImageVector,
    val accentColor: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    recentScans: List<ScanItem>,
    allScans: List<ScanItem> = recentScans,
    onOpenDrawer: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onOpenScanItem: (ScanItem) -> Unit,
    onToggleFavorite: (ScanItem) -> Unit,
    onImageSelected: (android.graphics.Bitmap) -> Unit,
    onStartBatchScan: () -> Unit = {},
    onStartIdScan: () -> Unit = {},
    onOpenPdfTool: (PdfToolType) -> Unit = { onNavigate(AppScreen.PDF_STUDIO) },
    onOpenOfflineToolTab: (Int) -> Unit = { onNavigate(AppScreen.OFFLINE_TOOLS) }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = searchQuery.isNotBlank()) {
        searchQuery = ""
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bitmap = BitmapUtils.decodeSampledBitmapFromUri(context, uri, 1600)
                if (bitmap != null) {
                    onImageSelected(bitmap)
                }
            }
        }
    }

    val trimmedQuery = searchQuery.trim()
    val isSearching = trimmedQuery.isNotEmpty()

    val searchCatalog = remember(isSearching) {
        if (!isSearching) emptyList()
        else buildList {
            add(
                HomeSearchEntry(
                    id = "scan_qr",
                    title = "Scan QR / Barcode",
                    categoryLabel = "Quick Action",
                    keywords = "scan camera qr barcode reader detector",
                    icon = Icons.Default.CameraAlt,
                    accentColor = BluePrimary,
                    onClick = { onNavigate(AppScreen.SCANNER) }
                )
            )
            add(
                HomeSearchEntry(
                    id = "scan_image",
                    title = "Scan Image",
                    categoryLabel = "Quick Action",
                    keywords = "scan image gallery photo picture qr",
                    icon = Icons.Default.Image,
                    accentColor = VibrantCyan,
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            )
            add(
                HomeSearchEntry(
                    id = "create_qr",
                    title = "Create QR & Barcode",
                    categoryLabel = "Quick Action",
                    keywords = "create generate qr barcode wifi url vcard contact ean upc code128 aztec",
                    icon = Icons.Default.AutoAwesome,
                    accentColor = VibrantViolet,
                    onClick = { onNavigate(AppScreen.CREATE_QR) }
                )
            )
            add(
                HomeSearchEntry(
                    id = "id_card_scan",
                    title = "ID Card Scan",
                    categoryLabel = "Smart Utility",
                    keywords = "id card license passport nid ocr scan",
                    icon = Icons.Default.Badge,
                    accentColor = VibrantEmerald,
                    onClick = onStartIdScan
                )
            )
            add(
                HomeSearchEntry(
                    id = "id_photo_maker",
                    title = "ID Photo Maker",
                    categoryLabel = "Smart Utility",
                    keywords = "id photo passport visa size crop studio background",
                    icon = Icons.Default.Portrait,
                    accentColor = VibrantAmber,
                    onClick = { onNavigate(AppScreen.ID_PHOTO_MAKER) }
                )
            )
            add(
                HomeSearchEntry(
                    id = "batch_scan",
                    title = "Batch Scan",
                    categoryLabel = "Smart Utility",
                    keywords = "batch multi continuous scan queue",
                    icon = Icons.Default.Layers,
                    accentColor = VibrantIndigo,
                    onClick = onStartBatchScan
                )
            )
            add(
                HomeSearchEntry(
                    id = "offline_toolkit",
                    title = "Offline Toolkit",
                    categoryLabel = "Studio",
                    keywords = "offline toolkit utilities",
                    icon = Icons.Default.OfflineBolt,
                    accentColor = BluePrimary,
                    onClick = { onNavigate(AppScreen.OFFLINE_TOOLS) }
                )
            )
            add(
                HomeSearchEntry(
                    id = "pdf_studio",
                    title = "PDF & Document Studio",
                    categoryLabel = "Studio",
                    keywords = "pdf document studio convert edit",
                    icon = Icons.Default.PictureAsPdf,
                    accentColor = VibrantRose,
                    onClick = { onNavigate(AppScreen.PDF_STUDIO) }
                )
            )
            PdfToolType.entries.forEach { tool ->
                add(
                    HomeSearchEntry(
                        id = "pdf_${tool.name.lowercase()}",
                        title = tool.title,
                        categoryLabel = "PDF Studio",
                        keywords = "${tool.title} ${tool.subtitle} ${tool.category.label} pdf document",
                        icon = tool.icon,
                        accentColor = tool.accentColor,
                        onClick = { onOpenPdfTool(tool) }
                    )
                )
            }
            add(
                HomeSearchEntry(
                    id = "offline_password",
                    title = "Password Gen",
                    categoryLabel = "Offline Toolkit",
                    keywords = "password generator key entropy random",
                    icon = Icons.Default.Lock,
                    accentColor = VibrantViolet,
                    onClick = { onOpenOfflineToolTab(0) }
                )
            )
            add(
                HomeSearchEntry(
                    id = "offline_url_cleaner",
                    title = "URL Cleaner",
                    categoryLabel = "Offline Toolkit",
                    keywords = "url cleaner tracker utm fbclid privacy link",
                    icon = Icons.Default.CleaningServices,
                    accentColor = VibrantTeal,
                    onClick = { onOpenOfflineToolTab(1) }
                )
            )
            add(
                HomeSearchEntry(
                    id = "offline_gs1",
                    title = "GS1 & Check Digit",
                    categoryLabel = "Offline Toolkit",
                    keywords = "gs1 check digit ean upc barcode country lookup",
                    icon = Icons.Default.QrCodeScanner,
                    accentColor = VibrantAmber,
                    onClick = { onOpenOfflineToolTab(2) }
                )
            )
            add(
                HomeSearchEntry(
                    id = "offline_hash",
                    title = "Base64 & Hash",
                    categoryLabel = "Offline Toolkit",
                    keywords = "base64 hash sha256 md5 encode decode",
                    icon = Icons.Default.Fingerprint,
                    accentColor = VibrantIndigo,
                    onClick = { onOpenOfflineToolTab(3) }
                )
            )
            add(
                HomeSearchEntry(
                    id = "history",
                    title = "History",
                    categoryLabel = "Library",
                    keywords = "history scan records export csv json backup",
                    icon = Icons.Default.History,
                    accentColor = VibrantViolet,
                    onClick = { onNavigate(AppScreen.HISTORY) }
                )
            )
            add(
                HomeSearchEntry(
                    id = "favorites",
                    title = "Favorites",
                    categoryLabel = "Library",
                    keywords = "favorites starred saved bookmarks",
                    icon = Icons.Default.Favorite,
                    accentColor = VibrantRose,
                    onClick = { onNavigate(AppScreen.FAVORITES) }
                )
            )
            add(
                HomeSearchEntry(
                    id = "my_qr",
                    title = "My QR",
                    categoryLabel = "Profile",
                    keywords = "my qr business card vcard profile",
                    icon = Icons.Default.Person,
                    accentColor = VibrantEmerald,
                    onClick = { onNavigate(AppScreen.MY_QR) }
                )
            )
            add(
                HomeSearchEntry(
                    id = "settings",
                    title = "Settings",
                    categoryLabel = "App",
                    keywords = "settings theme dark light sound haptic privacy",
                    icon = Icons.Default.Settings,
                    accentColor = VibrantTeal,
                    onClick = { onNavigate(AppScreen.SETTINGS) }
                )
            )
        }
    }

    val matchedTools = remember(trimmedQuery, searchCatalog) {
        if (trimmedQuery.isEmpty()) emptyList()
        else searchCatalog.filter { entry ->
            entry.title.contains(trimmedQuery, ignoreCase = true) ||
                entry.categoryLabel.contains(trimmedQuery, ignoreCase = true) ||
                entry.keywords.contains(trimmedQuery, ignoreCase = true)
        }
    }
    val matchedScans = remember(trimmedQuery, allScans) {
        if (trimmedQuery.isEmpty()) emptyList()
        else allScans.filter { scan ->
            scan.displayTitle.contains(trimmedQuery, ignoreCase = true) ||
                scan.displaySubtitle.contains(trimmedQuery, ignoreCase = true) ||
                scan.rawValue.contains(trimmedQuery, ignoreCase = true) ||
                scan.codeFormat.contains(trimmedQuery, ignoreCase = true) ||
                scan.codeType.name.contains(trimmedQuery, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    Brush.linearGradient(listOf(BluePrimary, VibrantViolet, VibrantPink)),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Smart Toolkit",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("home_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Menu Drawer"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onNavigate(AppScreen.SETTINGS) },
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            // Home Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search tools, PDF, QR, scans...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("home_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .testTag("home_search_input")
                )
            }

            if (isSearching) {
                if (matchedTools.isEmpty() && matchedScans.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            border = studioCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp, horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .background(
                                            Brush.linearGradient(listOf(BluePrimary, VibrantViolet)),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No results found",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Try searching for PDF, Merge, Word, QR, ID, Password, or a saved scan",
                                    fontSize = 13.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                FilledTonalButton(
                                    onClick = { searchQuery = "" },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Clear Search", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                } else {
                    if (matchedTools.isNotEmpty()) {
                        item {
                            Text(
                                text = "Tools (${matchedTools.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                        items(matchedTools, key = { it.id }) { entry ->
                            Card(
                                onClick = entry.onClick,
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                                border = colorfulCardBorder(entry.accentColor, alpha = 0.34f),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .testTag("home_search_tool_${entry.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(colorfulCardBrush(entry.accentColor, entry.accentColor))
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(entry.accentColor, entry.accentColor.copy(alpha = 0.74f))
                                                ),
                                                RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = entry.icon,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.categoryLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = entry.accentColor
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(entry.accentColor.copy(alpha = 0.14f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = entry.accentColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (matchedScans.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Saved Scans (${matchedScans.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                        items(matchedScans, key = { "search_scan_${it.id}" }) { scan ->
                            RecentScanCard(
                                scan = scan,
                                onClick = { onOpenScanItem(scan) },
                                onToggleFavorite = { onToggleFavorite(scan) }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            } else {
            // Main Action Cards
            item {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Large Primary Hero Card: [ Scan QR / Barcode ]
                Card(
                    onClick = { onNavigate(AppScreen.SCANNER) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 96.dp)
                        .testTag("home_scan_qr_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.Transparent
                    ),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF1D4ED8),
                                        Color(0xFF7C3AED),
                                        Color(0xFF06B6D4)
                                    )
                                )
                            )
                            .drawBehind {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.12f),
                                    radius = size.height * 0.72f,
                                    center = Offset(size.width * 0.88f, size.height * 0.22f)
                                )
                                drawCircle(
                                    color = Color(0xFFEC4899).copy(alpha = 0.20f),
                                    radius = size.height * 0.52f,
                                    center = Offset(size.width * 0.10f, size.height * 0.92f)
                                )
                            }
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(Color.White.copy(alpha = 0.20f), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Scan QR / Barcode",
                                    color = Color.White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(Color.White.copy(alpha = 0.25f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Two Secondary Cards: [ Scan Image ] and [ Create QR & Barcode ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 104.dp)
                            .testTag("home_scan_image_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        border = colorfulCardBorder(VibrantCyan),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colorfulCardBrush(VibrantCyan, BluePrimary))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        Brush.linearGradient(listOf(VibrantCyan, BluePrimary)),
                                        RoundedCornerShape(13.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Scan Image",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Card(
                        onClick = { onNavigate(AppScreen.CREATE_QR) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 104.dp)
                            .testTag("home_create_qr_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        border = colorfulCardBorder(VibrantViolet),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colorfulCardBrush(VibrantViolet, VibrantPink))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        Brush.linearGradient(listOf(VibrantViolet, VibrantPink)),
                                        RoundedCornerShape(13.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Create QR & Barcode",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Three Smart Utility Cards: [ ID Card Scan ] [ ID Photo Maker ] [ Batch Scan ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        onClick = onStartIdScan,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 98.dp)
                            .testTag("home_id_card_scan_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        border = colorfulCardBorder(VibrantEmerald),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colorfulCardBrush(VibrantEmerald, VibrantTeal))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        Brush.linearGradient(listOf(VibrantEmerald, VibrantTeal)),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Badge,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "ID Card Scan",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Card(
                        onClick = { onNavigate(AppScreen.ID_PHOTO_MAKER) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 98.dp)
                            .testTag("home_id_photo_maker_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        border = colorfulCardBorder(VibrantAmber),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colorfulCardBrush(VibrantAmber, VibrantOrange))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        Brush.linearGradient(listOf(VibrantAmber, VibrantOrange)),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Portrait,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "ID Photo Maker",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Card(
                        onClick = onStartBatchScan,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 98.dp)
                            .testTag("home_batch_scan_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        border = colorfulCardBorder(VibrantIndigo),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colorfulCardBrush(VibrantIndigo, VibrantViolet))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        Brush.linearGradient(listOf(VibrantIndigo, VibrantViolet)),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Batch Scan",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Offline Toolkit Card
                Card(
                    onClick = { onNavigate(AppScreen.OFFLINE_TOOLS) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_offline_toolkit_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = colorfulCardBorder(BluePrimary),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colorfulCardBrush(BluePrimary, VibrantCyan))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    Brush.linearGradient(listOf(BluePrimary, VibrantCyan)),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.OfflineBolt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Offline Toolkit",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(BluePrimary.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = BluePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // PDF & Document Studio Card
                Card(
                    onClick = { onNavigate(AppScreen.PDF_STUDIO) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_pdf_studio_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = colorfulCardBorder(VibrantRose),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colorfulCardBrush(VibrantRose, VibrantOrange))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    Brush.linearGradient(listOf(VibrantRose, VibrantOrange)),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "PDF & Document Studio",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(VibrantRose.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = VibrantRose,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Recent Scans Section Header
            item {
                Spacer(modifier = Modifier.height(28.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Scans",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (recentScans.isNotEmpty()) {
                        TextButton(
                            onClick = { onNavigate(AppScreen.HISTORY) },
                            modifier = Modifier.testTag("home_view_all_history")
                        ) {
                            Text("View All")
                        }
                    }
                }
            }

            // Recent Scans List or Empty State
            if (recentScans.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        border = studioCardBorder(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "No scans yet",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap 'Scan QR / Barcode' or select an image to start scanning instantly",
                                fontSize = 13.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            FilledTonalButton(
                                onClick = { onNavigate(AppScreen.SCANNER) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Scanner", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                items(recentScans, key = { it.id }) { scan ->
                    RecentScanCard(
                        scan = scan,
                        onClick = { onOpenScanItem(scan) },
                        onToggleFavorite = { onToggleFavorite(scan) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun RecentScanCard(
    scan: ScanItem,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    val dateString = remember(scan.timestamp) { dateFormat.format(Date(scan.timestamp)) }

    val icon = getIconForType(scan.codeType)
    val badgeColor = getColorForType(scan.codeType)

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = colorfulCardBorder(badgeColor, alpha = 0.28f),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recent_scan_item_${scan.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorfulCardBrush(badgeColor, badgeColor))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(badgeColor, badgeColor.copy(alpha = 0.72f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scan.displayTitle,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = scan.codeFormat,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = badgeColor
                    )
                    Text(
                        text = " • $dateString",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (scan.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (scan.isFavorite) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

fun getIconForType(type: CodeType): ImageVector {
    return when (type) {
        CodeType.URL -> Icons.Default.Language
        CodeType.PHONE -> Icons.Default.Phone
        CodeType.EMAIL -> Icons.Default.Email
        CodeType.WIFI -> Icons.Default.Wifi
        CodeType.CONTACT -> Icons.Default.Person
        CodeType.SMS -> Icons.Default.Email
        CodeType.LOCATION -> Icons.Default.Language
        CodeType.CALENDAR -> Icons.Default.QrCode
        CodeType.BARCODE -> Icons.Default.QrCodeScanner
        CodeType.ID_CARD -> Icons.Default.Badge
        else -> Icons.Default.TextFields
    }
}

fun getColorForType(type: CodeType): Color {
    return when (type) {
        CodeType.URL -> Color(0xFF0284C7)
        CodeType.PHONE -> Color(0xFF10B981)
        CodeType.EMAIL -> Color(0xFFEA580C)
        CodeType.WIFI -> Color(0xFF8B5CF6)
        CodeType.CONTACT -> Color(0xFFEC4899)
        CodeType.SMS -> Color(0xFF059669)
        CodeType.LOCATION -> Color(0xFFD97706)
        CodeType.CALENDAR -> Color(0xFF6366F1)
        CodeType.BARCODE -> Color(0xFF0D9488)
        CodeType.ID_CARD -> Color(0xFF0284C7)
        else -> Color(0xFF64748B)
    }
}
