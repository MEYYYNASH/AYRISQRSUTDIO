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
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import java.util.concurrent.Executors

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

  // Feedback on detection
  val reticleScale = remember { Animatable(1f) }
  LaunchedEffect(scanState.detectionPulseNonce) {
    if (scanState.detectionPulseNonce > 0) {
      if (vibrationEnabled) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
      }
      if (soundEnabled) {
        try {
          val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
          tone.startTone(ToneGenerator.TONE_PROP_ACK, 120)
        } catch (_: Exception) {
        }
      }
      if (!reducedMotion) {
        reticleScale.animateTo(0.88f, tween(120, easing = SpringEasing))
        reticleScale.animateTo(1f, tween(220, easing = SpringEasing))
      }
    }
  }

  // Sweeping scan line animation (2.2s alternating)
  val infiniteTransition = rememberInfiniteTransition(label = "scanLine")
  val scanLineProgress by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2200, easing = EaseOutEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "scanProgress",
  )

  var boundCamera by remember { mutableStateOf<Camera?>(null) }

  LaunchedEffect(boundCamera, scanState.flashlightOn) {
    try {
      boundCamera?.cameraControl?.enableTorch(scanState.flashlightOn)
    } catch (_: Exception) {
    }
  }

  LaunchedEffect(boundCamera, scanState.zoomRatio) {
    try {
      boundCamera?.cameraControl?.setZoomRatio(scanState.zoomRatio)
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
    item {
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
            .size(40.dp)
            .qrCardElevation(CircleShape, 6.dp)
            .qrPressFeedback(onToggleCameraFacing)
            .testTag("scan_switch_camera"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch camera", tint = palette.text, modifier = Modifier.size(20.dp))
          }
        }
      }
      }
    }

    // Camera viewfinder 420dp high, radius 30dp
    item {
      QrStaggeredReveal(index = 1) {
      val flashBorder = if (scanState.flashlightOn) {
        Modifier
          .shadow(18.dp, RoundedCornerShape(30.dp), ambientColor = Color.White, spotColor = Color.White)
          .border(3.dp, Color.White, RoundedCornerShape(30.dp))
      } else {
        Modifier.shadow(16.dp, RoundedCornerShape(30.dp), ambientColor = palette.accent.copy(alpha = 0.25f), spotColor = palette.accent.copy(alpha = 0.25f))
      }

      Box(
        modifier = Modifier
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .height(420.dp)
          .then(flashBorder)
          .clip(RoundedCornerShape(30.dp))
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

              // Reticle 200x200 with 4 white corner brackets (38dp, 4dp stroke, 12dp radius) & scan line
              Box(
                modifier = Modifier
                  .size(200.dp)
                  .scale(reticleScale.value),
              ) {
            val accentColor = palette.accent
            val lineFraction = if (scanState.isPaused || reducedMotion) 0.5f else scanLineProgress
            val lineAlpha = if (scanState.isPaused) 0.35f else 1f

            Canvas(modifier = Modifier.fillMaxSize()) {
              val strokePx = 4.dp.toPx()
              val armPx = 38.dp.toPx()
              val cornerR = 12.dp.toPx()

              // Top-Left bracket
              drawPath(
                Path().apply {
                  moveTo(0f, armPx)
                  lineTo(0f, cornerR)
                  quadraticTo(0f, 0f, cornerR, 0f)
                  lineTo(armPx, 0f)
                },
                color = Color.White,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
              )
              // Top-Right bracket
              drawPath(
                Path().apply {
                  moveTo(size.width - armPx, 0f)
                  lineTo(size.width - cornerR, 0f)
                  quadraticTo(size.width, 0f, size.width, cornerR)
                  lineTo(size.width, armPx)
                },
                color = Color.White,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
              )
              // Bottom-Left bracket
              drawPath(
                Path().apply {
                  moveTo(0f, size.height - armPx)
                  lineTo(0f, size.height - cornerR)
                  quadraticTo(0f, size.height, cornerR, size.height)
                  lineTo(armPx, size.height)
                },
                color = Color.White,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
              )
              // Bottom-Right bracket
              drawPath(
                Path().apply {
                  moveTo(size.width - armPx, size.height)
                  lineTo(size.width - cornerR, size.height)
                  quadraticTo(size.width, size.height, size.width, size.height - cornerR)
                  lineTo(size.width, size.height - armPx)
                },
                color = Color.White,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
              )

              // Gradient scan line with glow
              val yPos = 14.dp.toPx() + (size.height - 28.dp.toPx()) * lineFraction
              drawRect(
                brush = Brush.verticalGradient(
                  listOf(
                    Color.Transparent,
                    accentColor.copy(alpha = 0.35f * lineAlpha),
                    Color.Transparent,
                  ),
                  startY = yPos - 16.dp.toPx(),
                  endY = yPos + 16.dp.toPx(),
                ),
                topLeft = Offset(10.dp.toPx(), yPos - 16.dp.toPx()),
                size = Size(size.width - 20.dp.toPx(), 32.dp.toPx()),
              )
              drawRoundRect(
                brush = Brush.horizontalGradient(
                  listOf(Color.Transparent, accentColor.copy(alpha = lineAlpha), Color.White.copy(alpha = lineAlpha), accentColor.copy(alpha = lineAlpha), Color.Transparent)
                ),
                topLeft = Offset(10.dp.toPx(), yPos),
                size = Size(size.width - 20.dp.toPx(), 3.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
              )
            }
          }

          // Hint badge at bottom of camera frame
          Box(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 18.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.55f))
              .padding(horizontal = 16.dp, vertical = 7.dp),
          ) {
            AnimatedContent(
              targetState = scanState.isPaused,
              transitionSpec = {
                val dur = if (reducedMotion) 0 else 200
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
                  Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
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
    item {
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
  onCameraBound: (Camera) -> Unit,
  onCodesDetected: (List<String>) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val previewView = remember { PreviewView(context) }
  val executor = remember { Executors.newSingleThreadExecutor() }
  val scanner = remember {
    BarcodeScanning.getClient(
      BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()
    )
  }

  DisposableEffect(Unit) {
    onDispose {
      executor.shutdown()
      scanner.close()
    }
  }

  LaunchedEffect(useFrontCamera) {
    val providerFuture = ProcessCameraProvider.getInstance(context)
    providerFuture.addListener({
      try {
        val cameraProvider = providerFuture.get()
        val preview = Preview.Builder().build().also {
          it.surfaceProvider = previewView.surfaceProvider
        }
        val selector = if (useFrontCamera) {
          CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
          CameraSelector.DEFAULT_BACK_CAMERA
        }
        val analysis = ImageAnalysis.Builder()
          .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
          .build()

        analysis.setAnalyzer(executor) { imageProxy ->
          if (isPaused) {
            imageProxy.close()
            return@setAnalyzer
          }
          val mediaImage = imageProxy.image
          if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
              .addOnSuccessListener { barcodes ->
                val raw = barcodes.mapNotNull { it.rawValue }
                if (raw.isNotEmpty()) {
                  onCodesDetected(raw)
                }
              }
              .addOnCompleteListener {
                imageProxy.close()
              }
          } else {
            imageProxy.close()
          }
        }

        cameraProvider.unbindAll()
        val camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
        onCameraBound(camera)
      } catch (_: Exception) {
      }
    }, ContextCompat.getMainExecutor(context))
  }

  AndroidView(
    factory = { previewView },
    modifier = modifier,
  )
}
