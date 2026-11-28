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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.QrRecordEntity
import com.example.data.UserPreferences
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
import com.example.ui.localization.AppLanguage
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
  // Collect ONLY root navigation & theme state here so high-frequency state changes
  // (typing, sliders, scan pulses, scroll toggles, toasts, downloads) stay scoped to their leaf composables.
  val prefs by viewModel.preferences.collectAsStateWithLifecycle()
  val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
  val overlay by viewModel.activeOverlay.collectAsStateWithLifecycle()

  val systemDark = isSystemInDarkTheme()
  val resolvedThemeId = remember(prefs.appearanceMode, prefs.selectedThemeId, systemDark) {
    when {
      prefs.appearanceMode == ThemeAppearanceMode.DARK -> QrThemeId.MIDNIGHT
      prefs.appearanceMode == ThemeAppearanceMode.LIGHT && prefs.selectedThemeId == QrThemeId.MIDNIGHT -> QrThemeId.AZURE
      prefs.selectedThemeId != null -> prefs.selectedThemeId!!
      systemDark -> QrThemeId.MIDNIGHT
      else -> QrThemeId.AZURE
    }
  }

  QrStudioTheme(
    selectedThemeId = prefs.selectedThemeId,
    appearanceMode = prefs.appearanceMode,
    language = prefs.language,
  ) {
    val palette = qrPalette
    val reducedMotion = isReducedMotion
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val shareRecordImage: (QrRecordEntity) -> Unit = remember(context, viewModel, scope) {
      { rec ->
        scope.launch {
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
            AnimatedContent(
              targetState = destination,
              transitionSpec = {
                if (reducedMotion) {
                  fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                  when {
                    initialState is RootDestination.Onboarding || targetState is RootDestination.Onboarding -> {
                      val enterDur = 260
                      val exitDur = 180
                      val enteringApp = targetState !is RootDestination.Onboarding
                      (fadeIn(tween(enterDur, easing = EaseOutEasing)) +
                        scaleIn(
                          tween(enterDur, easing = EaseOutEasing),
                          initialScale = if (enteringApp) 0.97f else 1.02f,
                        )) togetherWith
                        (fadeOut(tween(exitDur, easing = EaseOutEasing)) +
                          scaleOut(
                            tween(exitDur, easing = EaseOutEasing),
                            targetScale = if (enteringApp) 1.02f else 0.97f,
                          ))
                    }

                    initialState is RootDestination.Tab && targetState is RootDestination.Tab -> {
                      val dur = QrMotion.TAB_TRANSITION_MS
                      val forward = (targetState as RootDestination.Tab).tab.index >=
                        (initialState as RootDestination.Tab).tab.index
                      val enter = slideInHorizontally(tween(dur, easing = EaseOutEasing)) {
                        if (forward) 36 else -36
                      } + fadeIn(tween(dur, easing = EaseOutEasing))
                      val exit = slideOutHorizontally(tween(dur, easing = EaseOutEasing)) {
                        if (forward) -28 else 28
                      } + fadeOut(tween((dur * 0.65f).toInt(), easing = EaseOutEasing))
                      enter togetherWith exit
                    }

                    initialState is RootDestination.Tab && targetState is RootDestination.Overlay -> {
                      val enterDur = QrMotion.OVERLAY_ENTER_MS
                      val exitDur = 160
                      (slideInVertically(tween(enterDur, easing = EaseOutEasing)) { it / 16 } +
                        fadeIn(tween(enterDur, easing = EaseOutEasing))) togetherWith
                        fadeOut(tween(exitDur, easing = EaseOutEasing))
                    }

                    initialState is RootDestination.Overlay && targetState is RootDestination.Tab -> {
                      val enterDur = 200
                      val exitDur = QrMotion.OVERLAY_EXIT_MS
                      fadeIn(tween(enterDur, easing = EaseOutEasing)) togetherWith
                        (slideOutVertically(tween(exitDur, easing = EaseOutEasing)) { it / 16 } +
                          fadeOut(tween(exitDur, easing = EaseOutEasing)))
                    }

                    else -> QrMotion.crossfadeSpec(reducedMotion = false, durationMs = 180)
                  }
                }
              },
              label = "rootNavigationTransition",
            ) { dest ->
              CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                when (dest) {
                  RootDestination.Onboarding -> OnboardingScreen(
                    onFinish = viewModel::completeOnboarding,
                  )

                  is RootDestination.Tab -> when (dest.tab) {
                    MainTab.HOME -> HomeRoute(
                      viewModel = viewModel,
                      language = prefs.language,
                      onShareRecord = shareRecordImage,
                    )

                    MainTab.CREATE -> CreateRoute(
                      viewModel = viewModel,
                      language = prefs.language,
                    )

                    MainTab.SCAN -> ScanRoute(
                      viewModel = viewModel,
                      vibrationEnabled = prefs.scannerVibration,
                      soundEnabled = prefs.scannerSound,
                    )

                    MainTab.HISTORY -> HistoryRoute(
                      viewModel = viewModel,
                      language = prefs.language,
                      onShareRecord = shareRecordImage,
                    )
                  }

                  is RootDestination.Overlay -> when (dest.overlay) {
                    ActiveOverlay.DESIGN_STUDIO -> DesignStudioRoute(
                      viewModel = viewModel,
                      language = prefs.language,
                    )

                    ActiveOverlay.COLLECTIONS -> CollectionsRoute(viewModel = viewModel)

                    ActiveOverlay.TEMPLATES -> TemplatesRoute(
                      viewModel = viewModel,
                      language = prefs.language,
                    )

                    ActiveOverlay.BATCH -> BatchRoute(viewModel = viewModel)

                    ActiveOverlay.SETTINGS -> SettingsRoute(
                      viewModel = viewModel,
                      prefs = prefs,
                    )

                    ActiveOverlay.NONE -> Unit
                  }
                }
              }
            }

            AnimatedVisibility(
              visible = destination is RootDestination.Tab,
              enter = slideInVertically(tween(if (reducedMotion) 0 else 200, easing = EaseOutEasing)) { it } +
                fadeIn(tween(if (reducedMotion) 0 else 160)),
              exit = slideOutVertically(tween(if (reducedMotion) 0 else 160, easing = EaseOutEasing)) { it } +
                fadeOut(tween(if (reducedMotion) 0 else 120)),
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .renderInSharedTransitionScopeOverlay(zIndexInOverlay = 2f),
            ) {
              DynamicIslandHost(
                viewModel = viewModel,
                currentTab = currentTab,
              )
            }
          }
        }
      }

      // Scoped modal hosts so sheet/download/toast updates never recompose main tabs
      ThemeSheetHost(viewModel = viewModel, resolvedThemeId = resolvedThemeId, language = prefs.language)
      ScanResultHost(viewModel = viewModel, language = prefs.language)
      ExportSheetHost(viewModel = viewModel, language = prefs.language)
      UpdateSheetHost(viewModel = viewModel)
      ToastBannerHost(viewModel = viewModel, modifier = Modifier.align(Alignment.TopCenter))
    }
  }
}

@Composable
private fun HomeRoute(
  viewModel: MainViewModel,
  language: AppLanguage,
  onShareRecord: (QrRecordEntity) -> Unit,
) {
  val context = LocalContext.current
  val homeSearch by viewModel.homeSearchQuery.collectAsStateWithLifecycle()
  val allRecords by viewModel.allRecords.collectAsStateWithLifecycle()
  val createdRecords by viewModel.createdRecords.collectAsStateWithLifecycle()
  val scannedRecords by viewModel.scannedRecords.collectAsStateWithLifecycle()
  val favoriteRecords by viewModel.favoriteRecords.collectAsStateWithLifecycle()
  val collections by viewModel.collectionsWithItems.collectAsStateWithLifecycle()
  val updateSheetState by viewModel.updateSheetState.collectAsStateWithLifecycle()

  HomeScreen(
    searchQuery = homeSearch,
    onSearchChange = viewModel::setHomeSearch,
    allRecords = allRecords,
    createdRecords = createdRecords,
    scannedRecords = scannedRecords,
    favoriteRecords = favoriteRecords,
    collections = collections,
    language = language,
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
    onShareRecord = onShareRecord,
    onCopyRecord = { rec ->
      copyText(context, rec.name, rec.rawPayload)
      viewModel.showToast("Copied to clipboard")
    },
    onToggleFavorite = viewModel::toggleFavorite,
    onDeleteRecord = { rec -> viewModel.deleteRecord(rec.id) },
  )
}

@Composable
private fun CreateRoute(
  viewModel: MainViewModel,
  language: AppLanguage,
) {
  val createState by viewModel.createState.collectAsStateWithLifecycle()
  val templates by viewModel.allTemplates.collectAsStateWithLifecycle()

  CreateScreen(
    state = createState,
    templates = templates,
    language = language,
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
}

@Composable
private fun ScanRoute(
  viewModel: MainViewModel,
  vibrationEnabled: Boolean,
  soundEnabled: Boolean,
) {
  val context = LocalContext.current
  val scanState by viewModel.scanState.collectAsStateWithLifecycle()
  val scannedRecords by viewModel.scannedRecords.collectAsStateWithLifecycle()
  val createdRecords by viewModel.createdRecords.collectAsStateWithLifecycle()
  val galleryRequestNonce by viewModel.galleryScanRequestNonce.collectAsStateWithLifecycle()

  ScanScreen(
    scanState = scanState,
    scannedCount = scannedRecords.size,
    createdCount = createdRecords.size,
    vibrationEnabled = vibrationEnabled,
    soundEnabled = soundEnabled,
    galleryRequestNonce = galleryRequestNonce,
    onCodesDetected = viewModel::onCodesDetected,
    onSelectMultiChoice = viewModel::selectMultiScanChoice,
    onDismissMultiChoice = viewModel::dismissScanResult,
    onGalleryImagePicked = { uri -> viewModel.decodeGalleryImage(context, uri) },
    onToggleCameraFacing = viewModel::toggleCameraFacing,
  )
}

@Composable
private fun HistoryRoute(
  viewModel: MainViewModel,
  language: AppLanguage,
  onShareRecord: (QrRecordEntity) -> Unit,
) {
  val context = LocalContext.current
  val allRecords by viewModel.allRecords.collectAsStateWithLifecycle()
  val collections by viewModel.collectionsWithItems.collectAsStateWithLifecycle()
  val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
  val historySearch by viewModel.historySearchQuery.collectAsStateWithLifecycle()

  HistoryScreen(
    allRecords = allRecords,
    collections = collections,
    filter = historyFilter,
    searchQuery = historySearch,
    language = language,
    onSearchChange = viewModel::setHistorySearch,
    onOpenRecord = viewModel::openRecordResult,
    onEditRecord = viewModel::editSavedQr,
    onRenameRecord = viewModel::renameRecord,
    onDuplicateRecord = viewModel::duplicateRecord,
    onShareRecord = onShareRecord,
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

@Composable
private fun DesignStudioRoute(
  viewModel: MainViewModel,
  language: AppLanguage,
) {
  val createState by viewModel.createState.collectAsStateWithLifecycle()

  DesignStudioScreen(
    payload = createState.payload,
    design = createState.design,
    readability = createState.readability,
    language = language,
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
}

@Composable
private fun CollectionsRoute(viewModel: MainViewModel) {
  val collections by viewModel.collectionsWithItems.collectAsStateWithLifecycle()
  val allRecords by viewModel.allRecords.collectAsStateWithLifecycle()

  CollectionsScreen(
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
}

@Composable
private fun TemplatesRoute(
  viewModel: MainViewModel,
  language: AppLanguage,
) {
  val templates by viewModel.allTemplates.collectAsStateWithLifecycle()
  val createState by viewModel.createState.collectAsStateWithLifecycle()

  TemplatesScreen(
    templates = templates,
    selectedTemplateId = createState.selectedTemplateId,
    language = language,
    onApplyTemplate = { tpl ->
      viewModel.applyTemplate(tpl)
      viewModel.selectTab(MainTab.CREATE)
    },
    onDeleteCustomTemplate = viewModel::deleteCustomTemplate,
    onBack = viewModel::closeOverlay,
  )
}

@Composable
private fun BatchRoute(viewModel: MainViewModel) {
  val batchState by viewModel.batchState.collectAsStateWithLifecycle()

  BatchScreen(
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
}

@Composable
private fun SettingsRoute(
  viewModel: MainViewModel,
  prefs: UserPreferences,
) {
  val storageBytes by viewModel.storageBytes.collectAsStateWithLifecycle()
  val updateSheetState by viewModel.updateSheetState.collectAsStateWithLifecycle()

  SettingsScreen(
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
}

@Composable
private fun DynamicIslandHost(
  viewModel: MainViewModel,
  currentTab: MainTab,
) {
  val islandToolsVisible by viewModel.islandToolsVisible.collectAsStateWithLifecycle()
  val createState by viewModel.createState.collectAsStateWithLifecycle()
  val scanState by viewModel.scanState.collectAsStateWithLifecycle()
  val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()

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

@Composable
private fun ThemeSheetHost(
  viewModel: MainViewModel,
  resolvedThemeId: QrThemeId,
  language: AppLanguage,
) {
  val isThemeSheetVisible by viewModel.isThemeSheetVisible.collectAsStateWithLifecycle()
  if (isThemeSheetVisible) {
    ThemePickerSheet(
      selectedThemeId = resolvedThemeId,
      language = language,
      onSelectTheme = { id ->
        viewModel.selectTheme(id)
        viewModel.setThemeSheetVisible(false)
      },
      onDismiss = { viewModel.setThemeSheetVisible(false) },
    )
  }
}

@Composable
private fun ScanResultHost(
  viewModel: MainViewModel,
  language: AppLanguage,
) {
  val scanState by viewModel.scanState.collectAsStateWithLifecycle()
  scanState.activeResult?.let { parsed ->
    ScanResultSheet(
      result = parsed,
      language = language,
      onSaveResult = { viewModel.saveScanResultToHistory(parsed) },
      onToast = { msg -> viewModel.showToast(msg) },
      onDismiss = viewModel::dismissScanResult,
    )
  }
}

@Composable
private fun ExportSheetHost(
  viewModel: MainViewModel,
  language: AppLanguage,
) {
  val exportState by viewModel.exportState.collectAsStateWithLifecycle()
  if (exportState.isVisible) {
    ExportSheet(
      state = exportState,
      language = language,
      onUpdateConfig = viewModel::updateExportConfig,
      onSaveToGallery = viewModel::exportSaveToGallery,
      onExportToCache = viewModel::exportToCacheAndRun,
      onSaveToSafUri = viewModel::saveFileToSafUri,
      onDismiss = viewModel::closeExportSheet,
    )
  }
}

@Composable
private fun UpdateSheetHost(viewModel: MainViewModel) {
  val updateSheetState by viewModel.updateSheetState.collectAsStateWithLifecycle()
  if (updateSheetState.isVisible) {
    val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()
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
}

@Composable
private fun ToastBannerHost(
  viewModel: MainViewModel,
  modifier: Modifier = Modifier,
) {
  val toast by viewModel.toast.collectAsStateWithLifecycle()
  QrToastHost(toast = toast, modifier = modifier)
}
