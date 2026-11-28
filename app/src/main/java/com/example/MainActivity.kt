package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.QrRecordEntity
import com.example.qr.ExportFormat
import com.example.qr.QrExporter
import com.example.ui.ActiveOverlay
import com.example.ui.MainTab
import com.example.ui.MainViewModel
import com.example.ui.components.DynamicIslandNavigation
import com.example.ui.components.LocalAnimatedVisibilityScope
import com.example.ui.components.LocalSharedTransitionScope
import com.example.ui.components.QrMotion
import com.example.ui.components.QrToastHost
import com.example.ui.components.ThemePickerSheet
import com.example.ui.screens.BatchScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.DesignStudioScreen
import com.example.ui.screens.ExportSheet
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ScanResultSheet
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.screens.UpdateBottomSheet
import com.example.ui.screens.copyText
import com.example.ui.theme.EaseOutEasing
import com.example.ui.theme.QrStudioTheme
import com.example.ui.theme.QrThemeId
import com.example.ui.theme.ThemeAppearanceMode
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private sealed interface RootDestination {
  data object Onboarding : RootDestination
  data class Tab(val tab: MainTab) : RootDestination
  data class Overlay(val overlay: ActiveOverlay) : RootDestination
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: MainViewModel = viewModel()
      QrStudioRoot(viewModel = viewModel)
    }
  }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun QrStudioRoot(viewModel: MainViewModel) {
  val prefs by viewModel.preferences.collectAsStateWithLifecycle()
  val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
  val overlay by viewModel.activeOverlay.collectAsStateWithLifecycle()
  val isThemeSheetVisible by viewModel.isThemeSheetVisible.collectAsStateWithLifecycle()
  val islandToolsVisible by viewModel.islandToolsVisible.collectAsStateWithLifecycle()
  val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
  val homeSearch by viewModel.homeSearchQuery.collectAsStateWithLifecycle()
  val historySearch by viewModel.historySearchQuery.collectAsStateWithLifecycle()

  val createState by viewModel.createState.collectAsStateWithLifecycle()
  val scanState by viewModel.scanState.collectAsStateWithLifecycle()
  val batchState by viewModel.batchState.collectAsStateWithLifecycle()
  val exportState by viewModel.exportState.collectAsStateWithLifecycle()
  val toast by viewModel.toast.collectAsStateWithLifecycle()
  val storageBytes by viewModel.storageBytes.collectAsStateWithLifecycle()
  val galleryRequestNonce by viewModel.galleryScanRequestNonce.collectAsStateWithLifecycle()
  val updateSheetState by viewModel.updateSheetState.collectAsStateWithLifecycle()
  val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()

  val allRecords by viewModel.allRecords.collectAsStateWithLifecycle()
  val createdRecords by viewModel.createdRecords.collectAsStateWithLifecycle()
  val scannedRecords by viewModel.scannedRecords.collectAsStateWithLifecycle()
  val favoriteRecords by viewModel.favoriteRecords.collectAsStateWithLifecycle()
  val collections by viewModel.collectionsWithItems.collectAsStateWithLifecycle()
  val templates by viewModel.allTemplates.collectAsStateWithLifecycle()

  val systemDark = isSystemInDarkTheme()
  val resolvedThemeId = when {
    prefs.appearanceMode == ThemeAppearanceMode.DARK -> QrThemeId.MIDNIGHT
    prefs.appearanceMode == ThemeAppearanceMode.LIGHT && prefs.selectedThemeId == QrThemeId.MIDNIGHT -> QrThemeId.AZURE
    prefs.selectedThemeId != null -> prefs.selectedThemeId!!
    systemDark -> QrThemeId.MIDNIGHT
    else -> QrThemeId.AZURE
  }

  QrStudioTheme(
    selectedThemeId = prefs.selectedThemeId,
    appearanceMode = prefs.appearanceMode,
    language = prefs.language,
  ) {
    val palette = qrPalette
    val reducedMotion = isReducedMotion
    val context = LocalContext.current

    fun shareRecordImage(rec: QrRecordEntity) {
      CoroutineScope(Dispatchers.Main).launch {
        val res = QrExporter.exportSingleToCache(
          context = context,
          fileNameBase = rec.name,
          payload = rec.rawPayload,
          design = rec.designConfig(),
          format = ExportFormat.PNG,
          pngResolutionPx = 1024,
        )
        res.shareUri?.let { uri ->
          QrExporter.shareUri(context, uri, "image/png", rec.name)
        } ?: viewModel.showToast("Could not share QR", isError = true)
      }
    }

    val destination: RootDestination = when {
      !prefs.onboardingCompleted -> RootDestination.Onboarding
      overlay != ActiveOverlay.NONE -> RootDestination.Overlay(overlay)
      else -> RootDestination.Tab(currentTab)
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(palette.background),
    ) {
      SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        val sharedScope = this
        CompositionLocalProvider(LocalSharedTransitionScope provides sharedScope) {
          Box(modifier = Modifier.fillMaxSize()) {
            // Unified navigation AnimatedContent so shared elements & crossfades morph cleanly
            // across Onboarding, all 4 primary tabs, and all full-screen overlay destinations.
            AnimatedContent(
              targetState = destination,
              transitionSpec = {
                if (reducedMotion) {
                  fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                  when {
                    // Onboarding -> Main app or replaying Onboarding
                    initialState is RootDestination.Onboarding || targetState is RootDestination.Onboarding -> {
                      val enterDur = 380
                      val exitDur = 240
                      val enteringApp = targetState !is RootDestination.Onboarding
                      (fadeIn(tween(enterDur, easing = EaseOutEasing)) +
                        scaleIn(
                          tween(enterDur, easing = EaseOutEasing),
                          initialScale = if (enteringApp) 0.96f else 1.03f,
                        )) togetherWith
                        (fadeOut(tween(exitDur, easing = EaseOutEasing)) +
                          scaleOut(
                            tween(exitDur, easing = EaseOutEasing),
                            targetScale = if (enteringApp) 1.03f else 0.96f,
                          ))
                    }

                    // Tab -> Tab: directional glide + fluid crossfade
                    initialState is RootDestination.Tab && targetState is RootDestination.Tab -> {
                      val dur = QrMotion.TAB_TRANSITION_MS
                      val forward = (targetState as RootDestination.Tab).tab.index >=
                        (initialState as RootDestination.Tab).tab.index
                      val enter = slideInHorizontally(tween(dur, easing = EaseOutEasing)) {
                        if (forward) 56 else -56
                      } + fadeIn(tween(dur, easing = EaseOutEasing)) + scaleIn(
                        animationSpec = tween(dur, easing = EaseOutEasing),
                        initialScale = 0.985f,
                      )
                      val exit = slideOutHorizontally(tween(dur, easing = EaseOutEasing)) {
                        if (forward) -40 else 40
                      } + fadeOut(tween((dur * 0.65f).toInt(), easing = EaseOutEasing)) + scaleOut(
                        animationSpec = tween(dur, easing = EaseOutEasing),
                        targetScale = 0.985f,
                      )
                      enter togetherWith exit
                    }

                    // Tab -> Overlay: smooth rise + crossfade
                    initialState is RootDestination.Tab && targetState is RootDestination.Overlay -> {
                      val enterDur = QrMotion.OVERLAY_ENTER_MS
                      val exitDur = 220
                      (slideInVertically(tween(enterDur, easing = EaseOutEasing)) { it / 14 } +
                        fadeIn(tween(enterDur, easing = EaseOutEasing)) +
                        scaleIn(tween(enterDur, easing = EaseOutEasing), initialScale = 0.97f)) togetherWith
                        (fadeOut(tween(exitDur, easing = EaseOutEasing)) +
                          scaleOut(tween(exitDur, easing = EaseOutEasing), targetScale = 0.96f))
                    }

                    // Overlay -> Tab: graceful settle back + crossfade
                    initialState is RootDestination.Overlay && targetState is RootDestination.Tab -> {
                      val enterDur = 280
                      val exitDur = QrMotion.OVERLAY_EXIT_MS
                      (fadeIn(tween(enterDur, easing = EaseOutEasing)) +
                        scaleIn(tween(enterDur, easing = EaseOutEasing), initialScale = 0.96f)) togetherWith
                        (slideOutVertically(tween(exitDur, easing = EaseOutEasing)) { it / 14 } +
                          fadeOut(tween(exitDur, easing = EaseOutEasing)) +
                          scaleOut(tween(exitDur, easing = EaseOutEasing), targetScale = 0.97f))
                    }

                    // Overlay -> Overlay: clean crossfade
                    else -> QrMotion.crossfadeSpec(reducedMotion = false, durationMs = 260)
                  }
                }
              },
              label = "rootNavigationTransition",
            ) { dest ->
              CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                when (dest) {
                  RootDestination.Onboarding -> OnboardingScreen(
                    onFinish = { viewModel.completeOnboarding() },
                  )

                  is RootDestination.Tab -> when (dest.tab) {
                    MainTab.HOME -> HomeScreen(
                      searchQuery = homeSearch,
                      onSearchChange = viewModel::setHomeSearch,
                      allRecords = allRecords,
                      createdRecords = createdRecords,
                      scannedRecords = scannedRecords,
                      favoriteRecords = favoriteRecords,
                      collections = collections,
                      language = prefs.language,
                      updateAvailable = updateSheetState.updateAvailable,
                      onOpenUpdates = viewModel::openUpdateSheet,
                      onOpenThemePicker = { viewModel.setThemeSheetVisible(true) },
                      onOpenSettings = { viewModel.openOverlay(ActiveOverlay.SETTINGS) },
                      onNavigateCreate = { type -> viewModel.startNewQr(type) },
                      onNavigateScan = { viewModel.selectTab(MainTab.SCAN) },
                      onScanFromGallery = { viewModel.requestGalleryScan() },
                      onOpenBatch = { viewModel.openOverlay(ActiveOverlay.BATCH) },
                      onOpenTemplates = { viewModel.openOverlay(ActiveOverlay.TEMPLATES) },
                      onOpenCollections = { viewModel.openOverlay(ActiveOverlay.COLLECTIONS) },
                      onOpenRecord = viewModel::openRecordResult,
                      onEditRecord = viewModel::editSavedQr,
                      onShareRecord = ::shareRecordImage,
                      onCopyRecord = { rec ->
                        copyText(context, rec.name, rec.rawPayload)
                        viewModel.showToast("Copied to clipboard")
                      },
                      onToggleFavorite = viewModel::toggleFavorite,
                      onDeleteRecord = { rec -> viewModel.deleteRecord(rec.id) },
                    )

                    MainTab.CREATE -> CreateScreen(
                      state = createState,
                      templates = templates,
                      language = prefs.language,
                      onSelectType = viewModel::selectQrType,
                      onUpdateForm = viewModel::updateForm,
                      onUpdateDesign = viewModel::updateDesign,
                      onApplyTemplate = viewModel::applyTemplate,
                      onGenerateAndSave = { scrollToQr ->
                        viewModel.generateAndValidate(saveIfValid = true) {
                          scrollToQr()
                        }
                      },
                      onOpenDesignStudio = { viewModel.openOverlay(ActiveOverlay.DESIGN_STUDIO) },
                      onOpenExport = {
                        val payload = createState.payload
                        if (payload.isNotBlank()) {
                          viewModel.openExportSheet(
                            title = createState.suggestedTitle.ifBlank { createState.selectedType.labelEn },
                            payload = payload,
                            design = createState.design,
                          )
                        } else {
                          viewModel.generateAndValidate(saveIfValid = false)
                        }
                      },
                      onOpenTemplatesLibrary = { viewModel.openOverlay(ActiveOverlay.TEMPLATES) },
                      onScrollDirectionChanged = viewModel::setIslandToolsVisible,
                    )

                    MainTab.SCAN -> ScanScreen(
                      scanState = scanState,
                      scannedCount = scannedRecords.size,
                      createdCount = createdRecords.size,
                      vibrationEnabled = prefs.scannerVibration,
                      soundEnabled = prefs.scannerSound,
                      galleryRequestNonce = galleryRequestNonce,
                      onCodesDetected = viewModel::onCodesDetected,
                      onSelectMultiChoice = viewModel::selectMultiScanChoice,
                      onDismissMultiChoice = viewModel::dismissScanResult,
                      onGalleryImagePicked = { uri -> viewModel.decodeGalleryImage(context, uri) },
                      onToggleCameraFacing = viewModel::toggleCameraFacing,
                    )

                    MainTab.HISTORY -> HistoryScreen(
                      allRecords = allRecords,
                      collections = collections,
                      filter = historyFilter,
                      searchQuery = historySearch,
                      language = prefs.language,
                      onSearchChange = viewModel::setHistorySearch,
                      onOpenRecord = viewModel::openRecordResult,
                      onEditRecord = viewModel::editSavedQr,
                      onRenameRecord = viewModel::renameRecord,
                      onDuplicateRecord = viewModel::duplicateRecord,
                      onShareRecord = ::shareRecordImage,
                      onCopyRecord = { rec ->
                        copyText(context, rec.name, rec.rawPayload)
                        viewModel.showToast("Copied to clipboard")
                      },
                      onToggleFavorite = viewModel::toggleFavorite,
                      onDeleteRecord = { rec -> viewModel.deleteRecord(rec.id) },
                      onAddToCollection = viewModel::addQrToCollection,
                      onCreateQrClick = { viewModel.selectTab(MainTab.CREATE) },
                      onScanQrClick = { viewModel.selectTab(MainTab.SCAN) },
                      onScrollDirectionChanged = viewModel::setIslandToolsVisible,
                    )
                  }

                  is RootDestination.Overlay -> when (dest.overlay) {
                    ActiveOverlay.DESIGN_STUDIO -> DesignStudioScreen(
                      payload = createState.payload,
                      design = createState.design,
                      readability = createState.readability,
                      language = prefs.language,
                      onUpdateDesign = viewModel::updateDesign,
                      onSaveTemplate = viewModel::saveCustomTemplate,
                      onExport = {
                        val payload = createState.payload.ifBlank { "https://qrstudio.app" }
                        viewModel.openExportSheet(
                          title = createState.suggestedTitle.ifBlank { "QRStudio" },
                          payload = payload,
                          design = createState.design,
                        )
                      },
                      onBack = viewModel::closeOverlay,
                    )

                    ActiveOverlay.COLLECTIONS -> CollectionsScreen(
                      collections = collections,
                      allRecords = allRecords,
                      onCreateCollection = viewModel::createCollection,
                      onRenameCollection = viewModel::renameCollection,
                      onToggleCollectionFavorite = viewModel::toggleCollectionFavorite,
                      onDeleteCollection = viewModel::deleteCollection,
                      onAddQrToCollection = viewModel::addQrToCollection,
                      onRemoveQrFromCollection = viewModel::removeQrFromCollection,
                      onOpenRecord = viewModel::openRecordResult,
                      onBack = viewModel::closeOverlay,
                    )

                    ActiveOverlay.TEMPLATES -> TemplatesScreen(
                      templates = templates,
                      selectedTemplateId = createState.selectedTemplateId,
                      language = prefs.language,
                      onApplyTemplate = { tpl ->
                        viewModel.applyTemplate(tpl)
                        viewModel.selectTab(MainTab.CREATE)
                      },
                      onDeleteCustomTemplate = viewModel::deleteCustomTemplate,
                      onBack = viewModel::closeOverlay,
                    )

                    ActiveOverlay.BATCH -> BatchScreen(
                      state = batchState,
                      onPickCsvUri = viewModel::loadBatchCsv,
                      onLoadSample = viewModel::loadSampleBatchCsv,
                      onSelectColumns = viewModel::setBatchColumns,
                      onUpdateSharedDesign = viewModel::updateBatchSharedDesign,
                      onUpdateRowDesign = viewModel::updateBatchRowDesign,
                      onExportZip = viewModel::exportBatchZip,
                      onExportPdf = viewModel::exportBatchPdf,
                      onExportCsv = viewModel::exportBatchCsv,
                      onSaveFileToUri = viewModel::saveFileToSafUri,
                      onBack = viewModel::closeOverlay,
                    )

                    ActiveOverlay.SETTINGS -> SettingsScreen(
                      preferences = prefs,
                      storageBytes = storageBytes,
                      updateAvailable = updateSheetState.updateAvailable,
                      onOpenThemeSheet = { viewModel.setThemeSheetVisible(true) },
                      onSetAppearanceMode = viewModel::setAppearanceMode,
                      onSetLanguage = viewModel::setLanguage,
                      onSetVibration = viewModel::setScannerVibration,
                      onSetSound = viewModel::setScannerSound,
                      onSetFrontCamera = viewModel::setDefaultFrontCamera,
                      onSetDefaultExportFormat = viewModel::setDefaultExportFormat,
                      onSetDefaultExportResolution = viewModel::setDefaultExportResolution,
                      onClearExportCache = viewModel::clearExportCache,
                      onClearScanned = viewModel::clearScannedHistory,
                      onClearCreated = viewModel::clearCreatedHistory,
                      onClearAllData = viewModel::clearAllLocalData,
                      onOpenUpdateSheet = viewModel::openUpdateSheet,
                      onReplayOnboarding = viewModel::replayOnboarding,
                      onBack = viewModel::closeOverlay,
                    )

                    ActiveOverlay.NONE -> Unit
                  }
                }
              }
            }

            // Dynamic Island Navigation floating above shared element transitions
            AnimatedVisibility(
              visible = destination is RootDestination.Tab,
              enter = slideInVertically(tween(if (reducedMotion) 0 else 300, easing = EaseOutEasing)) { it } +
                fadeIn(tween(if (reducedMotion) 0 else 220)),
              exit = slideOutVertically(tween(if (reducedMotion) 0 else 220, easing = EaseOutEasing)) { it } +
                fadeOut(tween(if (reducedMotion) 0 else 160)),
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .renderInSharedTransitionScopeOverlay(zIndexInOverlay = 2f),
            ) {
              DynamicIslandNavigation(
                currentTab = currentTab,
                toolsVisible = islandToolsVisible,
                currentStyle = createState.design.pixelStyle,
                currentLogo = createState.design.logoPreset,
                onCycleStyle = viewModel::cyclePixelStyle,
                onCycleLogo = viewModel::cycleCenterLogo,
                onGenerateClick = { viewModel.generateAndValidate(saveIfValid = true) },
                flashlightOn = scanState.flashlightOn,
                zoomRatio = scanState.zoomRatio,
                isPaused = scanState.isPaused,
                onToggleFlashlight = viewModel::toggleFlashlight,
                onCycleZoom = viewModel::cycleZoom,
                onOpenGallery = { viewModel.requestGalleryScan() },
                onTogglePause = viewModel::togglePauseScan,
                historyFilter = historyFilter,
                onSelectHistoryFilter = viewModel::setHistoryFilter,
                onSelectTab = viewModel::selectTab,
              )
            }
          }
        }
      }

      // Modal Sheets
      if (isThemeSheetVisible) {
        ThemePickerSheet(
          selectedThemeId = resolvedThemeId,
          language = prefs.language,
          onSelectTheme = { id ->
            viewModel.selectTheme(id)
            viewModel.setThemeSheetVisible(false)
          },
          onDismiss = { viewModel.setThemeSheetVisible(false) },
        )
      }

      scanState.activeResult?.let { parsed ->
        ScanResultSheet(
          result = parsed,
          language = prefs.language,
          onSaveResult = { viewModel.saveScanResultToHistory(parsed) },
          onToast = { msg -> viewModel.showToast(msg) },
          onDismiss = viewModel::dismissScanResult,
        )
      }

      if (exportState.isVisible) {
        ExportSheet(
          state = exportState,
          language = prefs.language,
          onUpdateConfig = viewModel::updateExportConfig,
          onSaveToGallery = viewModel::exportSaveToGallery,
          onExportToCache = viewModel::exportToCacheAndRun,
          onSaveToSafUri = viewModel::saveFileToSafUri,
          onDismiss = viewModel::closeExportSheet,
        )
      }

      if (updateSheetState.isVisible) {
        UpdateBottomSheet(
          state = updateSheetState,
          downloadState = updateDownloadState,
          onSelectTab = viewModel::selectUpdateTab,
          onToggleExpandRelease = viewModel::toggleExpandRelease,
          onRefresh = { viewModel.refreshUpdates(force = true) },
          onStartDownload = viewModel::startUpdateDownload,
          onCancelDownload = viewModel::cancelUpdateDownload,
          onResetDownload = viewModel::resetUpdateDownload,
          onShowToast = { msg -> viewModel.showToast(msg) },
          onDismiss = viewModel::closeUpdateSheet,
        )
      }

      QrToastHost(toast = toast, modifier = Modifier.align(Alignment.TopCenter))
    }
  }
}
