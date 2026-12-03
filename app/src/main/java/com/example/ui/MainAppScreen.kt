package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AppBottomBar
import com.example.ui.components.AppDrawer
import com.example.ui.components.AppStudioBackground
import com.example.ui.components.ScanMode
import com.example.ui.navigation.AppScreen
import com.example.ui.screens.CreateQrScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IdPhotoMakerScreen
import com.example.ui.screens.MyQrScreen
import com.example.ui.screens.OfflineToolsScreen
import com.example.ui.screens.PdfStudioScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import kotlinx.coroutines.launch

@Composable
fun MainAppScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val allScans by viewModel.allScans.collectAsStateWithLifecycle()
    val recentScans by viewModel.recentScans.collectAsStateWithLifecycle()
    val pendingPdfTool by viewModel.pendingPdfTool.collectAsStateWithLifecycle()
    val pendingOfflineToolTab by viewModel.pendingOfflineToolTab.collectAsStateWithLifecycle()

    val activeResult by viewModel.activeResult.collectAsStateWithLifecycle()
    val activeScanItem by viewModel.activeScanItem.collectAsStateWithLifecycle()

    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val isFrontCamera by viewModel.isFrontCamera.collectAsStateWithLifecycle()
    val zoomRatio by viewModel.zoomRatio.collectAsStateWithLifecycle()

    val scanMode by viewModel.scanMode.collectAsStateWithLifecycle()
    val batchItems by viewModel.batchItems.collectAsStateWithLifecycle()
    val lastBatchFeedback by viewModel.lastBatchFeedback.collectAsStateWithLifecycle()

    val activeIdCard by viewModel.activeIdCard.collectAsStateWithLifecycle()
    val isIdCardAnalyzing by viewModel.isIdCardAnalyzing.collectAsStateWithLifecycle()

    val aiAnalysis by viewModel.aiAnalysis.collectAsStateWithLifecycle()
    val isAiAnalyzing by viewModel.isAiAnalyzing.collectAsStateWithLifecycle()

    val scanErrorMessage by viewModel.scanErrorMessage.collectAsStateWithLifecycle()
    val pendingAutoOpenUrl by viewModel.pendingAutoOpenUrl.collectAsStateWithLifecycle()

    LaunchedEffect(currentScreen, activeResult) {
        if (currentScreen == AppScreen.RESULT_DETAIL && activeResult == null) {
            viewModel.navigateTo(AppScreen.HOME)
        }
    }

    // Handle back button
    BackHandler(enabled = drawerState.isOpen || currentScreen != AppScreen.HOME) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.navigateBack()
        }
    }

    // Error alert (e.g. image without QR code)
    if (scanErrorMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearErrorMessage() },
            title = { Text("Scan Failed") },
            text = { Text(scanErrorMessage!!) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearErrorMessage() }) {
                    Text("OK")
                }
            }
        )
    }

    val showBottomBar = currentScreen in listOf(
        AppScreen.HOME,
        AppScreen.HISTORY,
        AppScreen.FAVORITES,
        AppScreen.MY_QR
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawer(
                currentScreen = currentScreen,
                onNavigate = { screen ->
                    viewModel.navigateTo(screen)
                },
                onCloseDrawer = {
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (showBottomBar) {
                    AppBottomBar(
                        currentScreen = currentScreen,
                        onNavigate = { screen -> viewModel.navigateTo(screen) }
                    )
                }
            },
            modifier = modifier.fillMaxSize()
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (showBottomBar) paddingValues.calculateBottomPadding() else Dp(0f))
            ) {
                if (currentScreen != AppScreen.SCANNER) {
                    AppStudioBackground()
                }
                Crossfade(targetState = currentScreen, label = "screen_crossfade") { screen ->
                    when (screen) {
                        AppScreen.HOME -> {
                            HomeScreen(
                                recentScans = recentScans,
                                allScans = allScans,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onNavigate = { target ->
                                    if (target == AppScreen.SCANNER) {
                                        viewModel.setScanMode(ScanMode.SINGLE)
                                    }
                                    viewModel.navigateTo(target)
                                },
                                onOpenScanItem = { viewModel.openSavedItem(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onImageSelected = { bitmap -> viewModel.scanImageBitmap(bitmap) },
                                onStartBatchScan = {
                                    viewModel.setScanMode(ScanMode.BATCH)
                                    viewModel.navigateTo(AppScreen.SCANNER)
                                },
                                onStartIdScan = {
                                    viewModel.setScanMode(ScanMode.ID_CARD)
                                    viewModel.navigateTo(AppScreen.SCANNER)
                                },
                                onOpenPdfTool = { tool -> viewModel.openPdfTool(tool) },
                                onOpenOfflineToolTab = { tabIndex -> viewModel.openOfflineToolTab(tabIndex) }
                            )
                        }

                        AppScreen.SCANNER -> {
                            ScannerScreen(
                                isTorchOn = isTorchOn,
                                isFrontCamera = isFrontCamera,
                                zoomRatio = zoomRatio,
                                onToggleTorch = { viewModel.toggleTorch() },
                                onSwitchCamera = { viewModel.switchCamera() },
                                onZoomChange = { viewModel.setZoomRatio(it) },
                                onBarcodeDetected = { barcode -> viewModel.onBarcodeDetected(barcode) },
                                onImageSelected = { bitmap -> viewModel.scanImageBitmap(bitmap) },
                                onBack = { viewModel.navigateBack() },
                                scanMode = scanMode,
                                onScanModeChange = { viewModel.setScanMode(it) },
                                batchItems = batchItems,
                                lastBatchFeedback = lastBatchFeedback,
                                onDeleteBatchItem = { viewModel.removeBatchItem(it) },
                                onSaveBatchAll = { viewModel.saveAllBatchToHistory() },
                                onClearBatch = { viewModel.clearBatch() },
                                onCaptureIdCardBitmap = { viewModel.analyzeIdCardBitmap(it) },
                                activeIdCard = activeIdCard,
                                isIdCardAnalyzing = isIdCardAnalyzing,
                                onSaveIdCard = { viewModel.saveIdCardToHistory(it) },
                                onDismissIdCard = { viewModel.clearActiveIdCard() }
                            )
                        }

                        AppScreen.RESULT_DETAIL -> {
                            activeResult?.let { result ->
                                ResultScreen(
                                    result = result,
                                    scanItem = activeScanItem,
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onDelete = { viewModel.deleteScan(it) },
                                    onBack = { viewModel.navigateBack() },
                                    aiAnalysis = aiAnalysis,
                                    isAiAnalyzing = isAiAnalyzing,
                                    onAnalyzeWithAi = { viewModel.analyzeActiveResultWithAi() },
                                    pendingAutoOpenUrl = pendingAutoOpenUrl,
                                    onConsumePendingAutoOpenUrl = { viewModel.consumePendingAutoOpenUrl() }
                                )
                            }
                        }

                        AppScreen.CREATE_QR -> {
                            CreateQrScreen(
                                onSaveToHistory = { content, format, type, title ->
                                    viewModel.saveCreatedQr(content, format, type, title)
                                },
                                onBack = { viewModel.navigateBack() }
                            )
                        }

                        AppScreen.ID_PHOTO_MAKER -> {
                            IdPhotoMakerScreen(
                                onBack = { viewModel.navigateBack() }
                            )
                        }

                        AppScreen.HISTORY -> {
                            val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()
                            val historySearchQuery by viewModel.historySearchQuery.collectAsStateWithLifecycle()
                            val historyTypeFilter by viewModel.historyTypeFilter.collectAsStateWithLifecycle()
                            HistoryScreen(
                                items = historyItems,
                                searchQuery = historySearchQuery,
                                selectedTypeFilter = historyTypeFilter,
                                onSearchChange = { viewModel.setHistorySearchQuery(it) },
                                onTypeFilterChange = { viewModel.setHistoryTypeFilter(it) },
                                onImportItems = { items -> viewModel.importHistoryItems(items) },
                                onOpenItem = { viewModel.openSavedItem(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onDeleteItem = { viewModel.deleteScan(it) },
                                onRestoreItem = { viewModel.restoreScan(it) },
                                onClearAll = { viewModel.clearAllHistory() },
                                onBack = { viewModel.navigateBack() }
                            )
                        }

                        AppScreen.FAVORITES -> {
                            val favoriteScans by viewModel.favoriteScans.collectAsStateWithLifecycle()
                            FavoritesScreen(
                                items = favoriteScans,
                                onOpenItem = { viewModel.openSavedItem(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onDeleteItem = { viewModel.deleteScan(it) },
                                onRestoreItem = { viewModel.restoreScan(it) },
                                onBack = { viewModel.navigateBack() }
                            )
                        }

                        AppScreen.MY_QR -> {
                            val myProfile by viewModel.myProfile.collectAsStateWithLifecycle()
                            MyQrScreen(
                                profile = myProfile,
                                onSaveProfile = { profile ->
                                    viewModel.settingsManager.saveMyProfile(profile)
                                },
                                onBack = { viewModel.navigateBack() }
                            )
                        }

                        AppScreen.SETTINGS -> {
                            SettingsScreen(
                                settingsManager = viewModel.settingsManager,
                                onClearAllHistory = { viewModel.clearAllHistory() },
                                onBack = { viewModel.navigateBack() }
                            )
                        }

                        AppScreen.OFFLINE_TOOLS -> {
                            OfflineToolsScreen(
                                onSaveToHistory = { content, format, type, title ->
                                    viewModel.saveCreatedQr(content, format, type, title)
                                },
                                onBack = { viewModel.navigateBack() },
                                initialTabIndex = pendingOfflineToolTab,
                                onConsumeInitialTab = { viewModel.consumePendingOfflineToolTab() }
                            )
                        }

                        AppScreen.PDF_STUDIO -> {
                            PdfStudioScreen(
                                onSaveToHistory = { content, format, type, title ->
                                    viewModel.saveCreatedQr(content, format, type, title)
                                },
                                onBack = { viewModel.navigateBack() },
                                initialTool = pendingPdfTool,
                                onConsumeInitialTool = { viewModel.consumePendingPdfTool() }
                            )
                        }
                    }
                }
            }
        }
    }
}
