package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CodeType
import com.example.ui.screens.pdf.PdfConvertWorkspace
import com.example.ui.screens.pdf.PdfOrganizeWorkspace
import com.example.ui.screens.pdf.PdfSecurityOcrWorkspace
import com.example.ui.screens.pdf.PdfToolCategory
import com.example.ui.screens.pdf.PdfToolType
import com.example.ui.theme.BluePrimary
import com.example.ui.theme.VibrantEmerald
import com.example.ui.theme.VibrantIndigo
import com.example.ui.theme.VibrantViolet
import com.example.ui.theme.colorfulCardBorder
import com.example.ui.theme.colorfulCardBrush

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfStudioScreen(
    onSaveToHistory: (content: String, format: String, type: CodeType, title: String) -> Unit,
    onBack: () -> Unit,
    initialTool: PdfToolType? = null,
    onConsumeInitialTool: () -> Unit = {}
) {
    var activeTool by remember { mutableStateOf(initialTool) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(PdfToolCategory.ALL) }

    LaunchedEffect(initialTool) {
        if (initialTool != null) {
            activeTool = initialTool
            onConsumeInitialTool()
        }
    }

    BackHandler(enabled = activeTool != null) {
        activeTool = null
    }

    val filteredTools = remember(searchQuery, selectedCategory) {
        PdfToolType.entries.filter { tool ->
            val matchesCat = selectedCategory == PdfToolCategory.ALL || tool.category == selectedCategory
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                tool.title.contains(q, ignoreCase = true) ||
                tool.subtitle.contains(q, ignoreCase = true)
            matchesCat && matchesSearch
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = activeTool?.icon ?: Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = activeTool?.accentColor ?: MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = activeTool?.title ?: "PDF & Document Studio",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (activeTool != null) {
                                activeTool = null
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("pdf_studio_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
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
        val selected = activeTool
        if (selected != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                when (selected) {
                    PdfToolType.PDF_TO_WORD,
                    PdfToolType.PDF_TO_JPG,
                    PdfToolType.WORD_TO_PDF,
                    PdfToolType.JPG_TO_PDF,
                    PdfToolType.PDF_TO_EXCEL,
                    PdfToolType.PDF_TO_PPT,
                    PdfToolType.PPT_TO_PDF -> PdfConvertWorkspace(tool = selected)

                    PdfToolType.MERGE_PDF,
                    PdfToolType.SPLIT_PDF,
                    PdfToolType.ORGANIZE_PDF,
                    PdfToolType.ROTATE_PDF,
                    PdfToolType.DELETE_PAGES,
                    PdfToolType.ADD_WATERMARK -> PdfOrganizeWorkspace(tool = selected)

                    PdfToolType.PROTECT_PDF,
                    PdfToolType.SIGN_PDF,
                    PdfToolType.IMAGE_TO_TEXT -> PdfSecurityOcrWorkspace(
                        tool = selected,
                        onSaveToHistory = onSaveToHistory
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(span = { GridItemSpan(2) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search PDF to Word, Merge, Sign, OCR...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_studio_search_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PdfToolCategory.entries.forEach { cat ->
                                val catColor = when (cat) {
                                    PdfToolCategory.ALL -> VibrantIndigo
                                    PdfToolCategory.CONVERT -> BluePrimary
                                    PdfToolCategory.ORGANIZE -> VibrantViolet
                                    PdfToolCategory.SECURITY_OCR -> VibrantEmerald
                                }
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = {
                                        Text(
                                            text = cat.label,
                                            fontWeight = if (selectedCategory == cat) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = catColor,
                                        selectedLabelColor = Color.White,
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                    )
                                )
                            }
                        }
                    }
                }

                items(filteredTools, key = { it.name }) { tool ->
                    Card(
                        onClick = { activeTool = tool },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        border = colorfulCardBorder(tool.accentColor, alpha = 0.36f),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 104.dp)
                            .testTag("pdf_tool_card_${tool.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colorfulCardBrush(tool.accentColor, lerp(tool.accentColor, Color.White, 0.2f)))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                tool.accentColor,
                                                lerp(tool.accentColor, Color(0xFF0F172A), 0.16f)
                                            )
                                        ),
                                        RoundedCornerShape(13.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tool.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = tool.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                item(span = { GridItemSpan(2) }) {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}
