package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CollectionWithItems
import com.example.data.PreferencesRepository
import com.example.data.QrCollectionEntity
import com.example.data.QrRecordEntity
import com.example.data.QrRepository
import com.example.data.QrStudioDatabase
import com.example.data.UserPreferences
import com.example.model.BuiltInTemplates
import com.example.model.ParsedQrContent
import com.example.model.QrDesignConfig
import com.example.model.QrFormState
import com.example.model.QrLogoPreset
import com.example.model.QrPayloadEncoder
import com.example.model.QrPayloadParser
import com.example.model.QrPixelStyle
import com.example.model.QrTemplateModel
import com.example.model.QrType
import com.example.qr.BatchQrProcessor
import com.example.qr.BatchRowItem
import com.example.qr.CsvTable
import com.example.qr.ExportFormat
import com.example.qr.ExportResult
import com.example.qr.QrEngine
import com.example.qr.QrExporter
import com.example.qr.QrMatrix
import com.example.qr.QrReadabilityChecker
import com.example.qr.ReadabilityReport
import com.example.ui.localization.AppLanguage
import com.example.ui.theme.QrThemeId
import com.example.ui.theme.ThemeAppearanceMode
import com.example.update.ApkUpdateDownloader
import com.example.update.GitHubUpdateService
import com.example.update.UpdateConfig
import com.example.update.UpdateDownloadState
import com.example.update.UpdateHeroState
import com.example.update.UpdateSheetUiState
import com.example.update.UpdateTab
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

enum class MainTab(val index: Int) {
  HOME(0),
  CREATE(1),
  SCAN(2),
  HISTORY(3),
}

enum class HistoryFilter {
  CREATED,
  SCANNED,
  FAVORITES,
}

enum class ActiveOverlay {
  NONE,
  DESIGN_STUDIO,
  COLLECTIONS,
  TEMPLATES,
  BATCH,
  SETTINGS,
}

data class CreateUiState(
  val selectedType: QrType = QrType.WEBSITE,
  val form: QrFormState = QrFormState(),
  val fieldErrors: Map<String, String> = emptyMap(),
  val payload: String = "",
  val suggestedTitle: String = "",
  val matrix: QrMatrix? = null,
  val design: QrDesignConfig = QrDesignConfig(),
  val readability: ReadabilityReport? = null,
  val editingRecordId: Long? = null,
  val selectedTemplateId: String? = null,
  val shakeNonce: Int = 0,
  val generateAnimationNonce: Int = 0,
)

data class ScanUiState(
  val isPaused: Boolean = false,
  val flashlightOn: Boolean = false,
  val zoomRatio: Float = 1f,
  val isFrontCamera: Boolean = false,
  val activeResult: ParsedQrContent? = null,
  val multiChoices: List<ParsedQrContent> = emptyList(),
  val detectionPulseNonce: Int = 0,
)

data class BatchUiState(
  val fileName: String = "",
  val table: CsvTable? = null,
  val contentColIndex: Int = 0,
  val nameColIndex: Int? = null,
  val items: List<BatchRowItem> = emptyList(),
  val sharedDesign: QrDesignConfig = QrDesignConfig(),
  val isBusy: Boolean = false,
  val lastResult: ExportResult? = null,
)

data class ExportSheetState(
  val isVisible: Boolean = false,
  val title: String = "QRStudio",
  val payload: String = "",
  val design: QrDesignConfig = QrDesignConfig(),
  val initialDesign: QrDesignConfig = QrDesignConfig(),
  val format: ExportFormat = ExportFormat.PNG,
  val pngSizePx: Int = 1024,
  val transparentBg: Boolean = false,
  val pdfPaperLabel: String = "A4",
  val pdfWidthPt: Int = 595,
  val pdfHeightPt: Int = 842,
  val pdfMarginPt: Int = 36,
  val pdfCodesPerPage: Int = 1,
  val isExporting: Boolean = false,
  val progress: Float = 0f,
  val result: ExportResult? = null,
)

data class ToastBanner(
  val message: String,
  val isError: Boolean = false,
  val id: Long = System.currentTimeMillis(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: QrRepository = QrRepository(
    context = application,
    database = QrStudioDatabase.getInstance(application),
    preferencesRepository = PreferencesRepository(application),
  )

  val preferences: StateFlow<UserPreferences> = repository.preferencesRepository.preferences
    .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

  val allRecords: StateFlow<List<QrRecordEntity>> = repository.allRecords
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val createdRecords: StateFlow<List<QrRecordEntity>> = repository.createdRecords
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val scannedRecords: StateFlow<List<QrRecordEntity>> = repository.scannedRecords
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val favoriteRecords: StateFlow<List<QrRecordEntity>> = repository.favoriteRecords
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val collectionsWithItems: StateFlow<List<CollectionWithItems>> = combine(
    repository.collections,
    repository.collectionCrossRefs,
    repository.allRecords,
  ) { cols, refs, records ->
    val recordMap = records.associateBy { it.id }
    cols.map { col ->
      val items = refs
        .filter { it.collectionId == col.id }
        .sortedByDescending { it.addedAt }
        .mapNotNull { recordMap[it.qrRecordId] }
      CollectionWithItems(col, items)
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allTemplates: StateFlow<List<QrTemplateModel>> = repository.customTemplates
    .combine(MutableStateFlow(BuiltInTemplates.all)) { custom, builtIn ->
      builtIn + custom
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BuiltInTemplates.all)

  private val _currentTab = MutableStateFlow(MainTab.HOME)
  val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

  private val _previousTab = MutableStateFlow(MainTab.HOME)
  val previousTab: StateFlow<MainTab> = _previousTab.asStateFlow()

  private val _activeOverlay = MutableStateFlow(ActiveOverlay.NONE)
  val activeOverlay: StateFlow<ActiveOverlay> = _activeOverlay.asStateFlow()

  private val _isThemeSheetVisible = MutableStateFlow(false)
  val isThemeSheetVisible: StateFlow<Boolean> = _isThemeSheetVisible.asStateFlow()

  private val _islandToolsVisible = MutableStateFlow(true)
  val islandToolsVisible: StateFlow<Boolean> = _islandToolsVisible.asStateFlow()

  private val _historyFilter = MutableStateFlow(HistoryFilter.CREATED)
  val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

  private val _homeSearchQuery = MutableStateFlow("")
  val homeSearchQuery: StateFlow<String> = _homeSearchQuery.asStateFlow()

  private val _historySearchQuery = MutableStateFlow("")
  val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

  private val _createState = MutableStateFlow(CreateUiState())
  val createState: StateFlow<CreateUiState> = _createState.asStateFlow()

  private val _scanState = MutableStateFlow(ScanUiState())
  val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

  private val _batchState = MutableStateFlow(BatchUiState())
  val batchState: StateFlow<BatchUiState> = _batchState.asStateFlow()

  private val _exportState = MutableStateFlow(ExportSheetState())
  val exportState: StateFlow<ExportSheetState> = _exportState.asStateFlow()

  private val _toast = MutableStateFlow<ToastBanner?>(null)
  val toast: StateFlow<ToastBanner?> = _toast.asStateFlow()

  private val _storageBytes = MutableStateFlow(0L)
  val storageBytes: StateFlow<Long> = _storageBytes.asStateFlow()

  private val _galleryScanRequestNonce = MutableStateFlow(0)
  val galleryScanRequestNonce: StateFlow<Int> = _galleryScanRequestNonce.asStateFlow()

  private val _updateSheetState = MutableStateFlow(UpdateSheetUiState())
  val updateSheetState: StateFlow<UpdateSheetUiState> = _updateSheetState.asStateFlow()

  private val _updateDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
  val updateDownloadState: StateFlow<UpdateDownloadState> = _updateDownloadState.asStateFlow()

  private var encodeJob: Job? = null
  private var toastJob: Job? = null
  private var updateJob: Job? = null
  private var downloadJob: Job? = null

  init {
    refreshStorageUsage()
    refreshUpdates()
  }

  fun showToast(message: String, isError: Boolean = false) {
    toastJob?.cancel()
    _toast.value = ToastBanner(message = message, isError = isError)
    toastJob = viewModelScope.launch {
      delay(1800)
      _toast.value = null
    }
  }

  fun selectTab(tab: MainTab) {
    if (tab == MainTab.SCAN) {
      val scan = _scanState.value
      if (scan.isPaused && scan.activeResult == null && scan.multiChoices.isEmpty()) {
        _scanState.update { it.copy(isPaused = false) }
      }
    }
    if (tab == _currentTab.value) {
      _islandToolsVisible.value = true
      return
    }
    _previousTab.value = _currentTab.value
    _currentTab.value = tab
    _islandToolsVisible.value = true
  }

  fun setIslandToolsVisible(visible: Boolean) {
    _islandToolsVisible.value = visible
  }

  fun openOverlay(overlay: ActiveOverlay) {
    _activeOverlay.value = overlay
    if (overlay == ActiveOverlay.SETTINGS) refreshStorageUsage()
  }

  fun closeOverlay() {
    _activeOverlay.value = ActiveOverlay.NONE
  }

  fun setThemeSheetVisible(visible: Boolean) {
    _isThemeSheetVisible.value = visible
  }

  fun selectTheme(themeId: QrThemeId) {
    viewModelScope.launch { repository.preferencesRepository.setTheme(themeId) }
  }

  fun setAppearanceMode(mode: ThemeAppearanceMode) {
    viewModelScope.launch { repository.preferencesRepository.setAppearanceMode(mode) }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { repository.preferencesRepository.setLanguage(language) }
  }

  fun completeOnboarding() {
    viewModelScope.launch { repository.preferencesRepository.setOnboardingCompleted(true) }
  }

  fun replayOnboarding() {
    _activeOverlay.value = ActiveOverlay.NONE
    viewModelScope.launch { repository.preferencesRepository.setOnboardingCompleted(false) }
  }

  fun setScannerVibration(enabled: Boolean) {
    viewModelScope.launch { repository.preferencesRepository.setScannerVibration(enabled) }
  }

  fun setScannerSound(enabled: Boolean) {
    viewModelScope.launch { repository.preferencesRepository.setScannerSound(enabled) }
  }

  fun setDefaultFrontCamera(front: Boolean) {
    viewModelScope.launch {
      repository.preferencesRepository.setDefaultFrontCamera(front)
      _scanState.update { it.copy(isFrontCamera = front) }
    }
  }

  fun setDefaultExportFormat(format: ExportFormat) {
    viewModelScope.launch {
      repository.preferencesRepository.setDefaultExportFormat(format)
      _exportState.update { it.copy(format = format) }
    }
  }

  fun setDefaultExportResolution(res: Int) {
    viewModelScope.launch {
      repository.preferencesRepository.setDefaultExportResolution(res)
      _exportState.update { it.copy(pngSizePx = res) }
    }
  }

  fun setHomeSearch(q: String) {
    _homeSearchQuery.value = q
  }

  fun setHistorySearch(q: String) {
    _historySearchQuery.value = q
  }

  fun setHistoryFilter(filter: HistoryFilter) {
    _historyFilter.value = filter
  }

  // --- Create & Design ---

  fun selectQrType(type: QrType) {
    _createState.update {
      it.copy(selectedType = type, fieldErrors = emptyMap())
    }
    recomputeLivePreview()
  }

  fun updateForm(transform: (QrFormState) -> QrFormState) {
    _createState.update { state ->
      state.copy(
        form = transform(state.form),
        fieldErrors = emptyMap(),
      )
    }
    recomputeLivePreview()
  }

  fun updateDesign(transform: (QrDesignConfig) -> QrDesignConfig) {
    _createState.update { state ->
      state.copy(
        design = transform(state.design),
        selectedTemplateId = null,
      )
    }
    recomputeLivePreview()
  }

  fun cyclePixelStyle() {
    val styles = QrPixelStyle.entries
    val current = _createState.value.design.pixelStyle
    val next = styles[(styles.indexOf(current) + 1) % styles.size]
    updateDesign { it.copy(pixelStyle = next) }
    showToast("Style: ${next.label}")
  }

  fun cycleCenterLogo() {
    val presets = listOf(QrLogoPreset.NONE, QrLogoPreset.LINK, QrLogoPreset.WIFI, QrLogoPreset.STAR)
    val current = _createState.value.design.logoPreset
    val nextIdx = presets.indexOf(current).let { if (it < 0) 0 else (it + 1) % presets.size }
    val next = presets[nextIdx]
    updateDesign { it.copy(logoPreset = next) }
    showToast("Logo: ${next.label}")
  }

  fun applyTemplate(template: QrTemplateModel) {
    _createState.update {
      it.copy(design = template.design, selectedTemplateId = template.id)
    }
    recomputeLivePreview()
    showToast("Applied ${template.name}")
  }

  fun saveCustomTemplate(name: String, category: String) {
    if (name.isBlank()) return
    viewModelScope.launch {
      repository.saveCustomTemplate(name, category, _createState.value.design)
      showToast("Saved template \"$name\"")
    }
  }

  fun deleteCustomTemplate(templateId: String) {
    viewModelScope.launch {
      repository.deleteCustomTemplate(templateId)
      showToast("Template deleted")
    }
  }

  fun generateAndValidate(saveIfValid: Boolean = true, onInvalidFirstField: (String) -> Unit = {}) {
    val current = _createState.value
    val result = QrPayloadEncoder.encodeAndValidate(current.selectedType, current.form)
    if (!result.isValid) {
      _createState.update {
        it.copy(
          fieldErrors = result.fieldErrors,
          shakeNonce = it.shakeNonce + 1,
        )
      }
      result.fieldErrors.keys.firstOrNull()?.let(onInvalidFirstField)
      showToast(result.fieldErrors.values.firstOrNull() ?: "Check highlighted fields", isError = true)
      return
    }

    viewModelScope.launch {
      val matrix = withContext(Dispatchers.Default) {
        QrEngine.encode(result.payload, current.design.effectiveErrorCorrectionIsHigh)
      }
      val report = withContext(Dispatchers.Default) {
        QrReadabilityChecker.evaluate(matrix, current.design, result.payload, getApplication(), verifyDecode = true)
      }
      _createState.update {
        it.copy(
          fieldErrors = emptyMap(),
          payload = result.payload,
          suggestedTitle = result.suggestedTitle,
          matrix = matrix,
          readability = report,
          generateAnimationNonce = it.generateAnimationNonce + 1,
        )
      }
      if (saveIfValid) {
        val savedId = repository.saveCreatedQr(
          existingId = current.editingRecordId,
          name = result.suggestedTitle,
          type = current.selectedType,
          payload = result.payload,
          form = current.form,
          design = current.design,
        )
        _createState.update { it.copy(editingRecordId = savedId) }
        refreshStorageUsage()
        showToast("QR saved to history")
      }
    }
  }

  fun startNewQr(type: QrType = QrType.WEBSITE) {
    _createState.value = CreateUiState(selectedType = type)
    selectTab(MainTab.CREATE)
  }

  fun editSavedQr(record: QrRecordEntity) {
    val type = record.typeEnum()
    val form = record.formState().let {
      if (record.formFieldsJson.isBlank()) {
        when (type) {
          QrType.WEBSITE, QrType.APP, QrType.FILE -> it.copy(qrName = record.name, url = record.rawPayload)
          else -> it.copy(qrName = record.name, textBody = record.rawPayload)
        }
      } else it
    }
    val design = record.designConfig()
    _createState.value = CreateUiState(
      selectedType = type,
      form = form,
      payload = record.rawPayload,
      suggestedTitle = record.name,
      design = design,
      editingRecordId = record.id,
    )
    recomputeLivePreview(immediatePayload = record.rawPayload)
    selectTab(MainTab.CREATE)
  }

  private fun recomputeLivePreview(immediatePayload: String? = null) {
    encodeJob?.cancel()
    encodeJob = viewModelScope.launch {
      // Collapse rapid keystrokes / slider drags so typing and design sliders stay 60fps smooth.
      if (immediatePayload == null) {
        delay(65)
      }
      val state = _createState.value
      val validation = QrPayloadEncoder.encodeAndValidate(state.selectedType, state.form)
      val payload = immediatePayload ?: if (validation.isValid) validation.payload else ""
      if (payload.isBlank()) {
        _createState.update {
          it.copy(payload = "", matrix = null, readability = null)
        }
        return@launch
      }

      // Phase 1: fast matrix encode + instant pure-math contrast report (no 512px bitmap allocation)
      val matrix = withContext(Dispatchers.Default) {
        QrEngine.encode(payload, state.design.effectiveErrorCorrectionIsHigh)
      }
      val fastReport = withContext(Dispatchers.Default) {
        QrReadabilityChecker.evaluate(matrix, state.design, payload, getApplication(), verifyDecode = false)
      }
      _createState.update {
        it.copy(
          payload = payload,
          suggestedTitle = validation.suggestedTitle.ifBlank { it.suggestedTitle },
          matrix = matrix,
          readability = fastReport,
        )
      }

      // Phase 2: full bitmap round-trip decode verification only after user pauses editing
      delay(420)
      val verifiedReport = withContext(Dispatchers.Default) {
        QrReadabilityChecker.evaluate(matrix, state.design, payload, getApplication(), verifyDecode = true)
      }
      _createState.update {
        if (it.payload == payload && it.design == state.design) {
          it.copy(readability = verifiedReport)
        } else {
          it
        }
      }
    }
  }

  // --- Scanner ---

  fun togglePauseScan() {
    _scanState.update { it.copy(isPaused = !it.isPaused) }
  }

  fun toggleFlashlight() {
    _scanState.update { it.copy(flashlightOn = !it.flashlightOn) }
  }

  fun cycleZoom() {
    _scanState.update {
      val next = when {
        it.zoomRatio < 1.5f -> 2f
        it.zoomRatio < 2.5f -> 3f
        else -> 1f
      }
      it.copy(zoomRatio = next)
    }
  }

  fun toggleCameraFacing() {
    _scanState.update { it.copy(isFrontCamera = !it.isFrontCamera, flashlightOn = false) }
  }

  fun requestGalleryScan() {
    selectTab(MainTab.SCAN)
    _galleryScanRequestNonce.update { it + 1 }
  }

  fun onCodesDetected(rawValues: List<String>) {
    val clean = rawValues.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (clean.isEmpty()) return
    val state = _scanState.value
    if (state.isPaused || state.activeResult != null || state.multiChoices.isNotEmpty()) return

    val parsed = clean.map { QrPayloadParser.parse(it) }
    if (parsed.size == 1) {
      val first = parsed.first()
      _scanState.update {
        it.copy(
          isPaused = true,
          activeResult = first,
          detectionPulseNonce = it.detectionPulseNonce + 1,
        )
      }
    } else {
      _scanState.update {
        it.copy(
          isPaused = true,
          multiChoices = parsed,
          detectionPulseNonce = it.detectionPulseNonce + 1,
        )
      }
    }
  }

  fun decodeGalleryImage(context: Context, uri: Uri) {
    viewModelScope.launch {
      val codes = withContext(Dispatchers.IO) {
        val found = LinkedHashSet<String>()

        // 1) ML Kit file-path scan (automatically respects EXIF orientation and handles angled/blurry QR)
        try {
          val mlScanner = BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
              .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
              .build()
          )
          try {
            val fileInput = InputImage.fromFilePath(context, uri)
            val mlResults = suspendCancellableCoroutine<List<String>> { cont ->
              mlScanner.process(fileInput)
                .addOnSuccessListener { barcodes ->
                  val raw = barcodes.mapNotNull { b ->
                    b.rawValue?.takeIf { it.isNotBlank() }
                      ?: b.rawBytes?.toString(Charsets.UTF_8)?.takeIf { it.isNotBlank() }
                  }
                  if (cont.isActive) cont.resume(raw)
                }
                .addOnFailureListener {
                  if (cont.isActive) cont.resume(emptyList())
                }
            }
            found.addAll(mlResults)
          } finally {
            mlScanner.close()
          }
        } catch (_: Exception) {
        }

        // 2) ZXing high-res fallback (handles inverted light-on-dark QR & offline devices without Play Services)
        if (found.isEmpty()) {
          val bmp = com.example.qr.QrBitmapRenderer.loadBitmapFromUri(context, uri.toString(), maxDimension = 2048)
          if (bmp != null) {
            try {
              found.addAll(QrEngine.decodeAllFromBitmap(bmp))
            } finally {
              bmp.recycle()
            }
          }
        }

        found.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
      }

      if (codes.isEmpty()) {
        showToast("No QR code found in selected image", isError = true)
      } else {
        val parsed = codes.map { QrPayloadParser.parse(it) }
        if (parsed.size == 1) {
          _scanState.update {
            it.copy(
              isPaused = true,
              activeResult = parsed.first(),
              detectionPulseNonce = it.detectionPulseNonce + 1,
            )
          }
        } else {
          _scanState.update {
            it.copy(
              isPaused = true,
              multiChoices = parsed,
              detectionPulseNonce = it.detectionPulseNonce + 1,
            )
          }
        }
      }
    }
  }

  fun selectMultiScanChoice(parsed: ParsedQrContent) {
    _scanState.update { it.copy(multiChoices = emptyList(), activeResult = parsed) }
  }

  fun dismissScanResult() {
    _scanState.update { it.copy(activeResult = null, multiChoices = emptyList(), isPaused = false) }
  }

  fun saveScanResultToHistory(parsed: ParsedQrContent) {
    viewModelScope.launch {
      runCatching {
        repository.saveScannedQr(parsed.title, parsed.detectedType, parsed.rawPayload)
        refreshStorageUsage()
      }.onSuccess {
        showToast("Saved to scan history")
      }.onFailure {
        showToast("Could not save to history", isError = true)
      }
    }
  }

  // --- History & Collections ---

  fun openRecordResult(record: QrRecordEntity) {
    val parsed = runCatching {
      val base = QrPayloadParser.parse(record.rawPayload)
      if (base.title.isBlank() && record.name.isNotBlank()) {
        base.copy(title = record.name)
      } else {
        base
      }
    }.getOrElse {
      ParsedQrContent(
        detectedType = runCatching { record.typeEnum() }.getOrDefault(QrType.TEXT),
        rawPayload = record.rawPayload,
        title = record.name.ifBlank { "QR Code" },
        summaryLines = listOf("Content" to record.rawPayload.take(120)),
      )
    }
    _scanState.update { it.copy(activeResult = parsed) }
  }

  fun toggleFavorite(record: QrRecordEntity) {
    viewModelScope.launch {
      runCatching { repository.toggleFavorite(record.id, record.isFavorite) }
        .onFailure { showToast("Could not update favorite", isError = true) }
    }
  }

  fun renameRecord(id: Long, newName: String) {
    if (newName.isBlank()) return
    viewModelScope.launch {
      runCatching { repository.renameRecord(id, newName.trim()) }
        .onSuccess { showToast("Renamed") }
        .onFailure { showToast("Could not rename QR", isError = true) }
    }
  }

  fun duplicateRecord(record: QrRecordEntity) {
    viewModelScope.launch {
      runCatching {
        repository.duplicateRecord(record)
        refreshStorageUsage()
      }.onSuccess {
        showToast("Duplicated")
      }.onFailure {
        showToast("Could not duplicate QR", isError = true)
      }
    }
  }

  fun deleteRecord(id: Long) {
    viewModelScope.launch {
      runCatching {
        repository.deleteRecord(id)
        refreshStorageUsage()
      }.onSuccess {
        showToast("Deleted")
      }.onFailure {
        showToast("Could not delete QR", isError = true)
      }
    }
  }

  fun createCollection(name: String) {
    if (name.isBlank()) return
    viewModelScope.launch {
      runCatching { repository.createCollection(name) }
        .onSuccess { showToast("Collection created") }
        .onFailure { showToast("Could not create collection", isError = true) }
    }
  }

  fun renameCollection(id: Long, name: String) {
    if (name.isBlank()) return
    viewModelScope.launch {
      runCatching { repository.renameCollection(id, name) }
        .onSuccess { showToast("Collection renamed") }
        .onFailure { showToast("Could not rename collection", isError = true) }
    }
  }

  fun toggleCollectionFavorite(col: QrCollectionEntity) {
    viewModelScope.launch {
      runCatching { repository.toggleCollectionFavorite(col.id, col.isFavorite) }
        .onFailure { showToast("Could not update collection", isError = true) }
    }
  }

  fun deleteCollection(id: Long) {
    viewModelScope.launch {
      runCatching { repository.deleteCollection(id) }
        .onSuccess { showToast("Collection deleted") }
        .onFailure { showToast("Could not delete collection", isError = true) }
    }
  }

  fun addQrToCollection(collectionId: Long, qrId: Long) {
    viewModelScope.launch {
      runCatching { repository.addQrToCollection(collectionId, qrId) }
        .onSuccess { showToast("Added to collection") }
        .onFailure { showToast("Could not add to collection", isError = true) }
    }
  }

  fun removeQrFromCollection(collectionId: Long, qrId: Long) {
    viewModelScope.launch {
      runCatching { repository.removeQrFromCollection(collectionId, qrId) }
        .onSuccess { showToast("Removed from collection") }
        .onFailure { showToast("Could not remove from collection", isError = true) }
    }
  }

  // --- Export ---

  fun openExportSheet(title: String, payload: String, design: QrDesignConfig) {
    val prefs = preferences.value
    _exportState.value = ExportSheetState(
      isVisible = true,
      title = title,
      payload = payload,
      design = design,
      initialDesign = design,
      format = prefs.defaultExportFormat,
      pngSizePx = prefs.defaultExportResolution,
      transparentBg = design.transparentBackground,
    )
  }

  fun closeExportSheet() {
    _exportState.update { it.copy(isVisible = false, result = null) }
  }

  fun updateExportConfig(transform: (ExportSheetState) -> ExportSheetState) {
    _exportState.update { transform(it).copy(result = null) }
  }

  fun exportSaveToGallery() {
    val state = _exportState.value
    viewModelScope.launch {
      _exportState.update { it.copy(isExporting = true, progress = 0.05f, result = null) }
      val effectiveDesign = state.design.copy(transparentBackground = state.transparentBg)
      val res = QrExporter.savePngToGallery(
        context = getApplication(),
        fileNameBase = state.title,
        payload = state.payload,
        design = effectiveDesign,
        resolutionPx = state.pngSizePx,
        onProgress = { p -> _exportState.update { it.copy(progress = p) } },
      )
      _exportState.update { it.copy(isExporting = false, result = res) }
      if (res.success) showToast("Saved to Gallery") else showToast(res.errorMessage ?: "Export failed", isError = true)
    }
  }

  fun exportToCacheAndRun(onReady: (ExportResult) -> Unit) {
    val state = _exportState.value
    viewModelScope.launch {
      _exportState.update { it.copy(isExporting = true, progress = 0.05f, result = null) }
      val effectiveDesign = state.design.copy(transparentBackground = state.transparentBg)
      val res = QrExporter.exportSingleToCache(
        context = getApplication(),
        fileNameBase = state.title,
        payload = state.payload,
        design = effectiveDesign,
        format = state.format,
        pngResolutionPx = state.pngSizePx,
        pdfWidthPt = state.pdfWidthPt,
        pdfHeightPt = state.pdfHeightPt,
        pdfMarginPt = state.pdfMarginPt,
        pdfCodesPerPage = state.pdfCodesPerPage,
        onProgress = { p -> _exportState.update { it.copy(progress = p) } },
      )
      _exportState.update { it.copy(isExporting = false, result = res) }
      if (res.success) {
        onReady(res)
      } else {
        showToast(res.errorMessage ?: "Export failed", isError = true)
      }
    }
  }

  fun saveFileToSafUri(sourcePath: String, targetUri: Uri) {
    viewModelScope.launch {
      val ok = QrExporter.copyFileToSafUri(getApplication(), sourcePath, targetUri)
      if (ok) showToast("Saved to Files") else showToast("Could not write file", isError = true)
    }
  }

  // --- Batch ---

  fun loadBatchCsv(uri: Uri, fileName: String) {
    viewModelScope.launch {
      val raw = withContext(Dispatchers.IO) {
        BatchQrProcessor.readCsvFromUri(getApplication(), uri)
      }
      if (raw.isNullOrBlank()) {
        showToast("Could not read CSV file", isError = true)
        return@launch
      }
      val table = withContext(Dispatchers.Default) { BatchQrProcessor.parseCsv(raw) }
      if (table.headers.isEmpty()) {
        showToast("CSV appears empty", isError = true)
        return@launch
      }
      val defaultContentCol = 0
      val defaultNameCol = if (table.headers.size > 1) 1 else null
      val items = withContext(Dispatchers.Default) {
        BatchQrProcessor.buildBatchItems(table, defaultContentCol, defaultNameCol)
      }
      _batchState.update {
        it.copy(
          fileName = fileName,
          table = table,
          contentColIndex = defaultContentCol,
          nameColIndex = defaultNameCol,
          items = items,
          lastResult = null,
        )
      }
    }
  }

  fun loadSampleBatchCsv() {
    val sample = """
      url,name
      https://qrstudio.app/menu,Cafe Menu
      https://qrstudio.app/wifi,Guest WiFi
      ,Missing URL Row
      https://qrstudio.app/events,Launch Event
    """.trimIndent()
    val table = BatchQrProcessor.parseCsv(sample)
    val items = BatchQrProcessor.buildBatchItems(table, 0, 1)
    _batchState.update {
      it.copy(
        fileName = "sample_batch.csv",
        table = table,
        contentColIndex = 0,
        nameColIndex = 1,
        items = items,
        lastResult = null,
      )
    }
  }

  fun setBatchColumns(contentCol: Int, nameCol: Int?) {
    val table = _batchState.value.table ?: return
    val items = BatchQrProcessor.buildBatchItems(table, contentCol, nameCol)
    _batchState.update {
      it.copy(contentColIndex = contentCol, nameColIndex = nameCol, items = items)
    }
  }

  fun updateBatchSharedDesign(design: QrDesignConfig) {
    _batchState.update { it.copy(sharedDesign = design) }
  }

  fun updateBatchRowDesign(rowNumber: Int, design: QrDesignConfig?) {
    _batchState.update { state ->
      state.copy(
        items = state.items.map { if (it.rowNumber == rowNumber) it.copy(designOverride = design) else it }
      )
    }
  }

  fun exportBatchZip(onReady: (ExportResult) -> Unit) {
    val st = _batchState.value
    viewModelScope.launch {
      _batchState.update { it.copy(isBusy = true) }
      val res = BatchQrProcessor.exportZipAndManifest(getApplication(), st.items, st.sharedDesign)
      _batchState.update { it.copy(isBusy = false, lastResult = res) }
      if (res.success) onReady(res) else showToast(res.errorMessage ?: "Batch ZIP failed", isError = true)
    }
  }

  fun exportBatchPdf(onReady: (ExportResult) -> Unit) {
    val st = _batchState.value
    viewModelScope.launch {
      _batchState.update { it.copy(isBusy = true) }
      val res = BatchQrProcessor.exportBatchPdf(getApplication(), st.items, st.sharedDesign)
      _batchState.update { it.copy(isBusy = false, lastResult = res) }
      if (res.success) onReady(res) else showToast(res.errorMessage ?: "Batch PDF failed", isError = true)
    }
  }

  fun exportBatchCsv(onReady: (ExportResult) -> Unit) {
    val st = _batchState.value
    viewModelScope.launch {
      _batchState.update { it.copy(isBusy = true) }
      val res = BatchQrProcessor.exportFilenameCsv(getApplication(), st.items)
      _batchState.update { it.copy(isBusy = false, lastResult = res) }
      if (res.success) onReady(res) else showToast(res.errorMessage ?: "CSV export failed", isError = true)
    }
  }

  // --- Storage & Privacy ---

  fun refreshStorageUsage() {
    viewModelScope.launch {
      _storageBytes.value = repository.calculateStorageUsageBytes()
    }
  }

  fun clearExportCache() {
    viewModelScope.launch {
      repository.clearExportCache()
      refreshStorageUsage()
      showToast("Export cache cleared")
    }
  }

  fun clearScannedHistory() {
    viewModelScope.launch {
      repository.clearScannedHistory()
      refreshStorageUsage()
      showToast("Scanned history cleared")
    }
  }

  fun clearCreatedHistory() {
    viewModelScope.launch {
      repository.clearCreatedHistory()
      refreshStorageUsage()
      showToast("Created history cleared")
    }
  }

  fun clearAllLocalData() {
    viewModelScope.launch {
      repository.clearAllLocalData()
      refreshStorageUsage()
      showToast("All local data cleared")
    }
  }

  // --- App Updates ---

  fun openUpdateSheet() {
    _updateSheetState.update { it.copy(isVisible = true) }
    val now = System.currentTimeMillis()
    val last = _updateSheetState.value.lastCheckEpochMs
    if (last == 0L || (now - last) > 60_000L) {
      refreshUpdates()
    }
  }

  fun closeUpdateSheet() {
    _updateSheetState.update { it.copy(isVisible = false) }
  }

  fun selectUpdateTab(tab: UpdateTab) {
    _updateSheetState.update { it.copy(selectedTab = tab) }
  }

  fun toggleExpandRelease(releaseId: String) {
    _updateSheetState.update {
      it.copy(expandedReleaseId = if (it.expandedReleaseId == releaseId) null else releaseId)
    }
  }

  fun refreshUpdates(force: Boolean = false) {
    if (updateJob?.isActive == true && !force) return
    if (force) updateJob?.cancel()
    val repo = UpdateConfig.DEFAULT_REPO
    updateJob = viewModelScope.launch {
      _updateSheetState.update { cur ->
        cur.copy(
          isChecking = true,
          data = cur.data.copy(
            heroState = UpdateHeroState.CHECKING,
            installedVersion = "v${UpdateConfig.CURRENT_VERSION}",
            repoSlug = repo,
            isAuthenticated = false,
            statusMessage = "Checking for updates\u2026",
          ),
        )
      }
      val now = System.currentTimeMillis()
      val result = GitHubUpdateService.fetchUpdateData(
        installedVersion = UpdateConfig.CURRENT_VERSION,
        repo = repo,
        nowEpochMs = now,
      )
      _updateSheetState.update { cur ->
        cur.copy(
          isChecking = false,
          hasCheckedOnce = true,
          lastCheckEpochMs = now,
          updateAvailable = result.heroState == UpdateHeroState.UPDATE_AVAILABLE,
          data = result,
        )
      }
    }
  }

  fun startUpdateDownload(
    downloadUrl: String,
    releaseTag: String,
    sha256Url: String? = null,
  ) {
    if (downloadUrl.isBlank()) return
    downloadJob?.cancel()
    downloadJob = viewModelScope.launch {
      val finalState = ApkUpdateDownloader.downloadAndVerifyApk(
        context = getApplication(),
        downloadUrl = downloadUrl,
        releaseTag = releaseTag,
        sha256Url = sha256Url,
        onProgress = { progressState -> _updateDownloadState.value = progressState },
      )
      _updateDownloadState.value = finalState
      if (finalState is UpdateDownloadState.Failed) {
        showToast(finalState.message, isError = true)
      }
    }
  }

  fun cancelUpdateDownload() {
    downloadJob?.cancel()
    downloadJob = null
    _updateDownloadState.value = UpdateDownloadState.Idle
    showToast("Download cancelled")
  }

  fun resetUpdateDownload() {
    if (downloadJob?.isActive == true) return
    _updateDownloadState.value = UpdateDownloadState.Idle
  }
}
