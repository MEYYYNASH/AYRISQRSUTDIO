package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.ParsedQrContent
import com.example.qr.QrEngine
import com.example.ui.ScanUiState
import com.example.ui.components.QrAnimatedCounter
import com.example.ui.components.QrMotion
import com.example.ui.components.QrStaggeredReveal
import com.example.ui.components.qrPressFeedback
import com.example.ui.theme.EaseOutEasing
import com.example.ui.theme.SpringEasing
import com.example.ui.theme.appStrings
import com.example.ui.theme.isReducedMotion
import com.example.ui.theme.qrCardBorder
import com.example.ui.theme.qrCardElevation
import com.example.ui.theme.qrPalette
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

@Composable
fun ScanScreen(
  scanState: ScanUiState,
  scannedCount: Int,
  createdCount: Int,
  vibrationEnabled: Boolean,
  soundEnabled: Boolean,
  galleryRequestNonce: Int,
  onCodesDetected: (List<String>) -> Unit,
  onSelectMultiChoice: (ParsedQrContent) -> Unit,
  onDismissMultiChoice: () -> Unit,
  onGalleryImagePicked: (android.net.Uri) -> Unit,
  onToggleCameraFacing: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val palette = qrPalette
  val strings = appStrings
  val reducedMotion = isReducedMotion
  val view = LocalView.current

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    )
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
  }

  val galleryPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) onGalleryImagePicked(uri)
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  LaunchedEffect(galleryRequestNonce) {
    if (galleryRequestNonce > 0) {
      galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
  }

  // Reusable ToneGenerator released cleanly on dispose (prevents native audio leak)
  val toneGenerator = remember {
    try {
      ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
    } catch (_: Exception) {
      null
    }
  }
  DisposableEffect(toneGenerator) {
    onDispose {
      try {
        toneGenerator?.release()
      } catch (_: Exception) {
      }
    }
  }

  // Feedback on detection
  val reticleScale = remember { Animatable(1f) }
  LaunchedEffect(scanState.detectionPulseNonce) {
    if (scanState.detectionPulseNonce > 0) {
      if (vibrationEnabled) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
      }
      if (soundEnabled) {
        try {
          toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 120)
        } catch (_: Exception) {
        }
      }
      if (!reducedMotion) {
        reticleScale.animateTo(0.9f, tween(90, easing = SpringEasing))
        reticleScale.animateTo(1f, tween(180, easing = SpringEasing))
      }
    }
  }

  var boundCamera by remember { mutableStateOf<Camera?>(null) }

  LaunchedEffect(boundCamera, scanState.flashlightOn) {
    try {
      boundCamera?.cameraControl?.enableTorch(scanState.flashlightOn)
    } catch (_: Exception) {
    }
  }

  LaunchedEffect(boundCamera, scanState.zoomRatio) {
    try {
      val zoomState = boundCamera?.cameraInfo?.zoomState?.value
      val clamped = if (zoomState != null) {
        scanState.zoomRatio.coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
      } else {
        scanState.zoomRatio
      }
      boundCamera?.cameraControl?.setZoomRatio(clamped)
    } catch (_: Exception) {
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.background)
      .statusBarsPadding(),
    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 170.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item(key = "scan_header") {
      QrStaggeredReveal(index = 0) {
        Row(
          modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.tabScan,
            color = palette.text,
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.9).sp,
            modifier = Modifier.weight(1f),
          )
          Surface(
            shape = CircleShape,
            color = palette.card,
            border = qrCardBorder(),
            modifier = Modifier
              .size(48.dp)
              .qrPressFeedback(onToggleCameraFacing)
              .testTag("scan_switch_camera"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                Icons.Rounded.Cameraswitch,
                contentDescription = "Switch camera",
                tint = palette.text,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }

    // Camera viewfinder 420dp high, radius 30dp
    item(key = "scan_viewfinder") {
      QrStaggeredReveal(index = 1) {
        val flashBorder = if (scanState.flashlightOn) {
          Modifier.border(2.5.dp, Color.White, RoundedCornerShape(30.dp))
        } else {
          Modifier.border(1.dp, palette.accent.copy(alpha = 0.25f), RoundedCornerShape(30.dp))
        }

        Box(
          modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .height(420.dp)
            .shadow(10.dp, RoundedCornerShape(30.dp), ambientColor = Color.Black.copy(alpha = 0.2f), spotColor = Color.Black.copy(alpha = 0.2f))
            .clip(RoundedCornerShape(30.dp))
            .then(flashBorder)
            .background(Color(0xFF0B1020)),
          contentAlignment = Alignment.Center,
        ) {
          AnimatedContent(
            targetState = hasCameraPermission,
            transitionSpec = { QrMotion.crossfadeSpec(reducedMotion) },
            label = "scanViewfinderCrossfade",
            modifier = Modifier.fillMaxSize(),
          ) { granted ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              if (granted) {
                CameraScannerPreview(
                  isPaused = scanState.isPaused,
                  useFrontCamera = scanState.isFrontCamera,
                  lifecycleOwner = lifecycleOwner,
                  onCameraBound = { boundCamera = it },
                  onCodesDetected = onCodesDetected,
                  modifier = Modifier.fillMaxSize(),
                )

                // Isolated reticle overlay so the infinite scan animation only invalidates Draw,
                // never recomposing ScanScreen or CameraScannerPreview.
                ScanReticleOverlay(
                  isPaused = scanState.isPaused,
                  reducedMotion = reducedMotion,
                  accentColor = palette.accent,
                  scaleProvider = { reticleScale.value },
                  modifier = Modifier.size(220.dp),
                )

                // Hint badge at bottom of camera frame
                Box(
                  modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                ) {
                  AnimatedContent(
                    targetState = scanState.isPaused,
                    transitionSpec = {
                      val dur = if (reducedMotion) 0 else 160
                      fadeIn(tween(dur)) togetherWith fadeOut(tween(dur / 2))
                    },
                    label = "scanHintText",
                  ) { paused ->
                    Text(
                      text = if (paused) strings.scanningPaused else strings.pointAtQr,
                      color = Color.White,
                      fontSize = 13.sp,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }
              } else {
                Column(
                  modifier = Modifier.padding(24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(64.dp)
                      .clip(RoundedCornerShape(20.dp))
                      .background(palette.accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      Icons.Rounded.QrCodeScanner,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(32.dp),
                    )
                  }
                  Text(
                    text = strings.cameraPermissionNeeded,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.5.sp,
                    textAlign = TextAlign.Center,
                  )
                  Row(
                    modifier = Modifier
                      .clip(CircleShape)
                      .background(palette.accent)
                      .qrPressFeedback { permissionLauncher.launch(Manifest.permission.CAMERA) }
                      .padding(horizontal = 20.dp, vertical = 12.dp)
                      .testTag("grant_camera_permission_btn"),
                  ) {
                    Text(strings.grantCameraPermission, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                  }
                  Row(
                    modifier = Modifier
                      .clip(CircleShape)
                      .background(Color.White.copy(alpha = 0.14f))
                      .qrPressFeedback {
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                      }
                      .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.scanFromGallery, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                  }
                }
              }
            }
          }
        }
      }
    }

    // Stats row beneath (Scanned, Created)
    item(key = "scan_stats") {
      QrStaggeredReveal(index = 2) {
        Row(
          modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          StatCard(
            label = strings.scannedCount,
            count = scannedCount,
            icon = Icons.Rounded.QrCodeScanner,
            modifier = Modifier.weight(1f),
          )
          StatCard(
            label = strings.createdCount,
            count = createdCount,
            icon = Icons.Rounded.QrCode2,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }

  // Multi-QR choice dialog
  if (scanState.multiChoices.isNotEmpty()) {
    AlertDialog(
      onDismissRequest = onDismissMultiChoice,
      containerColor = palette.card,
      title = { Text("Multiple QR codes found", color = palette.text, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          scanState.multiChoices.forEach { choice ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.background)
                .clickable { onSelectMultiChoice(choice) }
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(choice.detectedType.icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(choice.detectedType.labelEn, color = palette.accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Text(choice.title, color = palette.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = onDismissMultiChoice) {
          Text(strings.cancel, color = palette.muted)
        }
      },
    )
  }
}

@Composable
private fun ScanReticleOverlay(
  isPaused: Boolean,
  reducedMotion: Boolean,
  accentColor: Color,
  scaleProvider: () -> Float,
  modifier: Modifier = Modifier,
) {
  val animateLine = !isPaused && !reducedMotion
  val lineProgressState = if (animateLine) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanLine")
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 2000, easing = EaseOutEasing),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "scanProgress",
    )
  } else {
    remember { mutableStateOf(0.5f) }
  }

  val bracketPath = remember { Path() }
  val lineAlpha = if (isPaused) 0.35f else 1f

  Canvas(
    modifier = modifier.graphicsLayer {
      val s = scaleProvider()
      scaleX = s
      scaleY = s
    },
  ) {
    val strokePx = 4.dp.toPx()
    val armPx = 38.dp.toPx()
    val cornerR = 12.dp.toPx()
    val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)

    bracketPath.reset()
    // Top-Left
    bracketPath.moveTo(0f, armPx)
    bracketPath.lineTo(0f, cornerR)
    bracketPath.quadraticTo(0f, 0f, cornerR, 0f)
    bracketPath.lineTo(armPx, 0f)
    // Top-Right
    bracketPath.moveTo(size.width - armPx, 0f)
    bracketPath.lineTo(size.width - cornerR, 0f)
    bracketPath.quadraticTo(size.width, 0f, size.width, cornerR)
    bracketPath.lineTo(size.width, armPx)
    // Bottom-Left
    bracketPath.moveTo(0f, size.height - armPx)
    bracketPath.lineTo(0f, size.height - cornerR)
    bracketPath.quadraticTo(0f, size.height, cornerR, size.height)
    bracketPath.lineTo(armPx, size.height)
    // Bottom-Right
    bracketPath.moveTo(size.width - armPx, size.height)
    bracketPath.lineTo(size.width - cornerR, size.height)
    bracketPath.quadraticTo(size.width, size.height, size.width, size.height - cornerR)
    bracketPath.lineTo(size.width, size.height - armPx)

    drawPath(path = bracketPath, color = Color.White, style = stroke)

    val lineFraction = lineProgressState.value
    val yPos = 14.dp.toPx() + (size.height - 28.dp.toPx()) * lineFraction
    drawRect(
      brush = Brush.verticalGradient(
        listOf(
          Color.Transparent,
          accentColor.copy(alpha = 0.32f * lineAlpha),
          Color.Transparent,
        ),
        startY = yPos - 14.dp.toPx(),
        endY = yPos + 14.dp.toPx(),
      ),
      topLeft = Offset(10.dp.toPx(), yPos - 14.dp.toPx()),
      size = Size(size.width - 20.dp.toPx(), 28.dp.toPx()),
    )
    drawRoundRect(
      brush = Brush.horizontalGradient(
        listOf(
          Color.Transparent,
          accentColor.copy(alpha = lineAlpha),
          Color.White.copy(alpha = lineAlpha),
          accentColor.copy(alpha = lineAlpha),
          Color.Transparent,
        ),
      ),
      topLeft = Offset(10.dp.toPx(), yPos),
      size = Size(size.width - 20.dp.toPx(), 3.dp.toPx()),
      cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
    )
  }
}

@Composable
private fun StatCard(
  label: String,
  count: Int,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  modifier: Modifier = Modifier,
) {
  val palette = qrPalette
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = palette.card,
    border = qrCardBorder(),
    modifier = modifier.qrCardElevation(RoundedCornerShape(18.dp), 6.dp),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(palette.accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
      }
      Spacer(Modifier.width(12.dp))
      Column {
        QrAnimatedCounter(count = count, color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = palette.muted, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
      }
    }
  }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraScannerPreview(
  isPaused: Boolean,
  useFrontCamera: Boolean,
  lifecycleOwner: androidx.lifecycle.LifecycleOwner,
  onCameraBound: (Camera?) -> Unit,
  onCodesDetected: (List<String>) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

  // Always-fresh state refs so the ImageAnalysis.Analyzer never captures stale values.
  val latestPaused by rememberUpdatedState(isPaused)
  val latestOnCodesDetected by rememberUpdatedState(onCodesDetected)
  val latestOnCameraBound by rememberUpdatedState(onCameraBound)

  // TextureView (COMPATIBLE) renders reliably inside clipped & animated Compose containers.
  val previewView = remember(context) {
    PreviewView(context).apply {
      implementationMode = PreviewView.ImplementationMode.COMPATIBLE
      scaleType = PreviewView.ScaleType.FILL_CENTER
    }
  }

  val analysisExecutor = remember {
    ThreadPoolExecutor(
      1,
      1,
      0L,
      TimeUnit.MILLISECONDS,
      LinkedBlockingQueue(),
      ThreadPoolExecutor.DiscardPolicy(),
    )
  }
  val scanner = remember {
    BarcodeScanning.getClient(
      BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()
    )
  }

  var activeCamera by remember { mutableStateOf<Camera?>(null) }
  var boundProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
  var activeAnalysis by remember { mutableStateOf<ImageAnalysis?>(null) }
  var cameraError by remember { mutableStateOf<String?>(null) }
  var retryNonce by remember { mutableIntStateOf(0) }
  var tapFocusPoint by remember { mutableStateOf<Offset?>(null) }
  val focusRingAlpha = remember { Animatable(0f) }

  LaunchedEffect(tapFocusPoint) {
    if (tapFocusPoint != null) {
      focusRingAlpha.snapTo(1f)
      focusRingAlpha.animateTo(0f, tween(durationMillis = 650, easing = EaseOutEasing))
      tapFocusPoint = null
    }
  }

  val isDisposed = remember { AtomicBoolean(false) }

  DisposableEffect(Unit) {
    isDisposed.set(false)
    onDispose {
      isDisposed.set(true)
      try {
        activeAnalysis?.clearAnalyzer()
      } catch (_: Exception) {
      }
      activeAnalysis = null
      try {
        boundProvider?.unbindAll()
      } catch (_: Exception) {
      }
      latestOnCameraBound(null)
      try {
        analysisExecutor.shutdownNow()
      } catch (_: Exception) {
      }
      try {
        scanner.close()
      } catch (_: Exception) {
      }
    }
  }

  LaunchedEffect(useFrontCamera, lifecycleOwner, retryNonce) {
    cameraError = null
    val providerFuture = ProcessCameraProvider.getInstance(context)
    providerFuture.addListener({
      if (isDisposed.get()) return@addListener
      try {
        val cameraProvider = providerFuture.get()
        boundProvider = cameraProvider

        val preview = Preview.Builder().build().also {
          it.surfaceProvider = previewView.surfaceProvider
        }

        val preferredSelector = if (useFrontCamera) {
          CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
          CameraSelector.DEFAULT_BACK_CAMERA
        }
        val selector = when {
          cameraProvider.hasCamera(preferredSelector) -> preferredSelector
          cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
          cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
          else -> {
            cameraError = "No camera found on this device"
            return@addListener
          }
        }

        // Request crisp 720p frames so dense KHQR, vCard, and Khmer UTF-8 QR codes decode reliably.
        val resolutionSelector = ResolutionSelector.Builder()
          .setResolutionStrategy(
            ResolutionStrategy(
              android.util.Size(1280, 720),
              ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
            )
          )
          .build()

        val analysis = ImageAnalysis.Builder()
          .setResolutionSelector(resolutionSelector)
          .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
          .build()

        val frameCounter = AtomicInteger(0)
        val mlKitUnavailable = AtomicBoolean(false)
        var reusableYBuffer = ByteArray(0)

        activeAnalysis = analysis
        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
          if (isDisposed.get() || latestPaused) {
            try {
              imageProxy.close()
            } catch (_: Exception) {
            }
            return@setAnalyzer
          }

          val frameIndex = frameCounter.incrementAndGet()
          val mediaImage = imageProxy.image
          val width = imageProxy.width
          val height = imageProxy.height
          val yPlane = imageProxy.planes.firstOrNull()
          val rowStride = yPlane?.rowStride ?: width

          // Copy Y-plane into a reusable buffer on fallback frames (or when ML Kit failed)
          // so we can run fast on-device ZXing decoding (including inverted QR codes) off the main thread.
          val shouldPrepareFallback = mlKitUnavailable.get() || (frameIndex % 2 == 0)
          var hasYCopy = false
          if (shouldPrepareFallback && yPlane != null && width > 0 && height > 0) {
            try {
              val buffer = yPlane.buffer
              val remaining = buffer.remaining()
              if (remaining > 0) {
                if (reusableYBuffer.size < remaining) {
                  reusableYBuffer = ByteArray(remaining)
                }
                buffer.rewind()
                buffer.get(reusableYBuffer, 0, remaining)
                buffer.rewind()
                hasYCopy = true
              }
            } catch (_: Exception) {
              hasYCopy = false
            }
          }

          fun dispatchDetected(values: List<String>) {
            val clean = values.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (clean.isNotEmpty() && !isDisposed.get() && !latestPaused) {
              try {
                mainExecutor.execute {
                  if (!isDisposed.get() && !latestPaused) {
                    latestOnCodesDetected(clean)
                  }
                }
              } catch (_: Exception) {
              }
            }
          }

          fun runZxingFallback() {
            if (!hasYCopy || isDisposed.get() || latestPaused) return
            try {
              val decoded = QrEngine.decodeYuvFrame(
                yPlane = reusableYBuffer,
                width = width,
                height = height,
                rowStride = rowStride,
                tryInverted = true,
              )
              if (decoded.isNotEmpty()) {
                dispatchDetected(decoded)
              }
            } catch (_: Exception) {
            }
          }

          if (mediaImage == null || mlKitUnavailable.get()) {
            try {
              imageProxy.close()
            } catch (_: Exception) {
            }
            runZxingFallback()
            return@setAnalyzer
          }

          val inputImage = try {
            InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
          } catch (_: Exception) {
            try {
              imageProxy.close()
            } catch (_: Exception) {
            }
            runZxingFallback()
            return@setAnalyzer
          }

          try {
            scanner.process(inputImage)
              .addOnSuccessListener(analysisExecutor) { barcodes ->
                if (isDisposed.get()) return@addOnSuccessListener
                val rawValues = barcodes.mapNotNull { barcode ->
                  barcode.rawValue?.takeIf { it.isNotBlank() }
                    ?: barcode.rawBytes?.toString(Charsets.UTF_8)?.takeIf { it.isNotBlank() }
                }
                if (rawValues.isNotEmpty()) {
                  dispatchDetected(rawValues)
                } else {
                  // ML Kit missed (e.g., inverted light-on-dark QR or low contrast) -> ZXing fallback
                  runZxingFallback()
                }
              }
              .addOnFailureListener(analysisExecutor) {
                if (isDisposed.get()) return@addOnFailureListener
                // Play Services ML Kit module unavailable/offline -> seamlessly switch to on-device ZXing
                mlKitUnavailable.set(true)
                runZxingFallback()
              }
              .addOnCompleteListener {
                try {
                  imageProxy.close()
                } catch (_: Exception) {
                }
              }
          } catch (_: Exception) {
            try {
              imageProxy.close()
            } catch (_: Exception) {
            }
          }
        }

        if (isDisposed.get()) return@addListener
        cameraProvider.unbindAll()
        val camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
        activeCamera = camera
        latestOnCameraBound(camera)

        // Kick off an initial center auto-focus so the QR locks immediately on open
        previewView.post {
          try {
            val center = previewView.meteringPointFactory.createPoint(
              previewView.width / 2f,
              previewView.height / 2f,
            )
            val action = FocusMeteringAction.Builder(center, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
              .setAutoCancelDuration(3, TimeUnit.SECONDS)
              .build()
            camera.cameraControl.startFocusAndMetering(action)
          } catch (_: Exception) {
          }
        }
      } catch (e: Exception) {
        cameraError = e.localizedMessage ?: "Unable to start camera"
      }
    }, mainExecutor)
  }

  Box(modifier = modifier) {
    AndroidView(
      factory = { previewView },
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(activeCamera) {
          detectTapGestures { offset ->
            val cam = activeCamera ?: return@detectTapGestures
            tapFocusPoint = offset
            try {
              val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
              val action = FocusMeteringAction.Builder(
                point,
                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
              )
                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                .build()
              cam.cameraControl.startFocusAndMetering(action)
            } catch (_: Exception) {
            }
          }
        },
    )

    // Tap-to-focus visual ring
    tapFocusPoint?.let { point ->
      Canvas(modifier = Modifier.fillMaxSize()) {
        val alpha = focusRingAlpha.value
        if (alpha > 0.01f) {
          drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = 28.dp.toPx() * (1f + (1f - alpha) * 0.25f),
            center = point,
            style = Stroke(width = 2.dp.toPx()),
          )
        }
      }
    }

    // Camera error recovery overlay
    cameraError?.let { err ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .background(Color(0xE60B1020))
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          text = err,
          color = Color.White,
          fontSize = 14.sp,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Row(
          modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .clickable { retryNonce++ }
            .padding(horizontal = 18.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = "Retry camera", tint = Color.White, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Retry camera", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}
