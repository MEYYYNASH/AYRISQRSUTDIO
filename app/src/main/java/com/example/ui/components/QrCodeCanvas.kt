package com.example.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CaptionAlignment
import com.example.model.GradientDirection
import com.example.model.QrDesignConfig
import com.example.model.QrEyeStyle
import com.example.model.QrFrameStyle
import com.example.model.QrLogoPreset
import com.example.model.QrPixelStyle
import com.example.qr.QrBitmapRenderer
import com.example.qr.QrEngine
import com.example.qr.QrMatrix
import com.example.qr.QrReadabilityChecker
import com.example.ui.theme.EaseOutEasing
import com.example.ui.theme.isReducedMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Memory-bounded LRU cache of pre-rendered QR thumbnails so Home and History lists
 * scroll smoothly at 60-120fps without main-thread ZXing encoding or 1,000+ Canvas draws per row.
 */
private object QrThumbnailCache {
  private val cache = LruCache<String, ImageBitmap>(64)

  fun get(key: String): ImageBitmap? = synchronized(cache) { cache.get(key) }

  fun put(key: String, bitmap: ImageBitmap) {
    synchronized(cache) { cache.put(key, bitmap) }
  }
}

/**
 * Small LRU cache for rendered QR preview textures so CreateScreen, DesignStudioScreen,
 * and ExportSheet scroll and update using a single GPU texture draw instead of 800+ Canvas calls/frame.
 */
private object QrPreviewBitmapCache {
  private val cache = LruCache<Int, ImageBitmap>(16)

  fun get(key: Int): ImageBitmap? = synchronized(cache) { cache.get(key) }

  fun put(key: Int, bitmap: ImageBitmap) {
    synchronized(cache) { cache.put(key, bitmap) }
  }
}

@Composable
fun QrCodePreviewCard(
  matrix: QrMatrix?,
  design: QrDesignConfig,
  modifier: Modifier = Modifier,
  maxQrWidth: Dp = 220.dp,
  revealNonce: Int = 0,
  showCheckerboardOnTransparent: Boolean = true,
) {
  val context = LocalContext.current
  val coreDesign = remember(
    design.pixelStyle,
    design.eyeStyle,
    design.eyeColor,
    design.foregroundColor,
    design.backgroundColor,
    design.transparentBackground,
    design.gradientEnabled,
    design.gradientEndColor,
    design.gradientDirection,
    design.quietZoneModules,
    design.logoPreset,
    design.customLogoUri,
    design.logoScaleFraction,
    design.logoClearZone,
    design.backgroundImageUri,
    design.backgroundImageOpacity,
  ) {
    design.copy(
      frameStyle = QrFrameStyle.NONE,
      captionText = "",
    )
  }

  val previewKey = remember(matrix, coreDesign) {
    if (matrix == null) 0 else 31 * matrix.hashCode() + coreDesign.hashCode()
  }
  var renderedPreview by remember {
    mutableStateOf(if (previewKey == 0) null else QrPreviewBitmapCache.get(previewKey))
  }
  LaunchedEffect(previewKey) {
    if (matrix == null || previewKey == 0) {
      renderedPreview = null
      return@LaunchedEffect
    }
    val hit = QrPreviewBitmapCache.get(previewKey)
    if (hit != null) {
      renderedPreview = hit
      return@LaunchedEffect
    }
    val bmp = withContext(Dispatchers.Default) {
      try {
        QrBitmapRenderer.renderBitmap(
          matrix = matrix,
          design = coreDesign,
          widthPx = 480,
          context = if (!coreDesign.customLogoUri.isNullOrBlank() || !coreDesign.backgroundImageUri.isNullOrBlank()) context else null,
        ).asImageBitmap()
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        null
      }
    }
    if (bmp != null) {
      QrPreviewBitmapCache.put(previewKey, bmp)
      renderedPreview = bmp
    }
  }

  val frameShape = when (design.frameStyle) {
    QrFrameStyle.ROUNDED, QrFrameStyle.DASHED, QrFrameStyle.SCAN_BADGE -> RoundedCornerShape(22.dp)
    QrFrameStyle.DOUBLE -> RoundedCornerShape(14.dp)
    QrFrameStyle.BORDER, QrFrameStyle.CORNERS -> RoundedCornerShape(8.dp)
    QrFrameStyle.NONE -> RoundedCornerShape(22.dp)
  }

  val containerBg = if (design.transparentBackground) {
    Color.Transparent
  } else {
    Color(design.backgroundColor)
  }

  val frameColor = Color(design.frameColor)
  val frameThickness = design.frameThicknessDp.coerceIn(1f, 8f).dp
  val cornersPath = remember { Path() }
  val frameOverlayMod = if (design.frameStyle != QrFrameStyle.NONE) {
    Modifier.drawWithContent {
      drawContent()
      val strokePx = frameThickness.toPx().coerceAtLeast(2f)
      when (design.frameStyle) {
        QrFrameStyle.NONE -> Unit
        QrFrameStyle.ROUNDED, QrFrameStyle.SCAN_BADGE -> {
          val r = 22.dp.toPx()
          drawRoundRect(
            color = frameColor,
            topLeft = Offset(strokePx / 2f, strokePx / 2f),
            size = Size(size.width - strokePx, size.height - strokePx),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = strokePx),
          )
        }
        QrFrameStyle.BORDER -> {
          val r = 8.dp.toPx()
          drawRoundRect(
            color = frameColor,
            topLeft = Offset(strokePx / 2f, strokePx / 2f),
            size = Size(size.width - strokePx, size.height - strokePx),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = strokePx),
          )
        }
        QrFrameStyle.DASHED -> {
          val r = 20.dp.toPx()
          drawRoundRect(
            color = frameColor,
            topLeft = Offset(strokePx / 2f, strokePx / 2f),
            size = Size(size.width - strokePx, size.height - strokePx),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(
              width = strokePx,
              cap = StrokeCap.Round,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx()), 0f),
            ),
          )
        }
        QrFrameStyle.DOUBLE -> {
          val outerW = (strokePx * 0.72f).coerceAtLeast(1.8f)
          val innerW = (strokePx * 0.48f).coerceAtLeast(1.4f)
          val gap = (strokePx * 1.45f).coerceAtLeast(4.dp.toPx())
          drawRoundRect(
            color = frameColor,
            topLeft = Offset(outerW / 2f, outerW / 2f),
            size = Size(size.width - outerW, size.height - outerW),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
            style = Stroke(width = outerW),
          )
          val inset = outerW + gap
          drawRoundRect(
            color = frameColor,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2f, size.height - inset * 2f),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            style = Stroke(width = innerW),
          )
        }
        QrFrameStyle.CORNERS -> {
          val arm = size.minDimension * 0.17f
          val pad = (strokePx * 0.85f).coerceAtLeast(3.dp.toPx())
          val right = size.width - pad
          val bottom = size.height - pad
          cornersPath.reset()
          cornersPath.moveTo(pad, pad + arm); cornersPath.lineTo(pad, pad); cornersPath.lineTo(pad + arm, pad)
          cornersPath.moveTo(right - arm, pad); cornersPath.lineTo(right, pad); cornersPath.lineTo(right, pad + arm)
          cornersPath.moveTo(pad, bottom - arm); cornersPath.lineTo(pad, bottom); cornersPath.lineTo(pad + arm, bottom)
          cornersPath.moveTo(right - arm, bottom); cornersPath.lineTo(right, bottom); cornersPath.lineTo(right, bottom - arm)
          drawPath(
            path = cornersPath,
            color = frameColor,
            style = Stroke(
              width = (strokePx * 1.15f).coerceAtLeast(2.5f),
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
            ),
          )
        }
      }
    }
  } else {
    Modifier
  }

  val innerPad = if (design.frameStyle == QrFrameStyle.DOUBLE) 18.dp else 14.dp

  Column(
    modifier = modifier
      .clip(frameShape)
      .background(containerBg)
      .then(frameOverlayMod)
      .padding(innerPad),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(maxQrWidth)
        .aspectRatio(1f),
      contentAlignment = Alignment.Center,
    ) {
      if (design.transparentBackground && showCheckerboardOnTransparent) {
        CheckerboardBackdrop(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)))
      }
      val bmp = renderedPreview
      if (bmp != null) {
        Image(
          bitmap = bmp,
          contentDescription = "QR code preview",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
        )
      } else if (matrix != null) {
        QrMatrixCanvas(
          matrix = matrix,
          design = design,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    if (design.frameStyle == QrFrameStyle.SCAN_BADGE) {
      Spacer(Modifier.height(10.dp))
      val badgeLabel = design.captionText.trim().ifBlank { "SCAN ME" }.take(28)
      val onBadgeColor = remember(design.frameColor) {
        if (QrReadabilityChecker.contrastRatio(0xFFFFFFFF.toInt(), design.frameColor.toInt()) >= 4.0) {
          Color.White
        } else {
          Color(0xFF0F172A)
        }
      }
      Box(
        modifier = Modifier
          .width(maxQrWidth)
          .clip(RoundedCornerShape(12.dp))
          .background(frameColor)
          .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = badgeLabel,
          color = onBadgeColor,
          fontSize = 13.5.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 1.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    } else if (design.captionText.isNotBlank()) {
      Spacer(Modifier.height(10.dp))
      val align = when (design.captionAlignment) {
        CaptionAlignment.START -> TextAlign.Start
        CaptionAlignment.CENTER -> TextAlign.Center
        CaptionAlignment.END -> TextAlign.End
      }
      Text(
        text = design.captionText,
        color = Color(design.captionColor),
        fontSize = design.captionSizeSp.sp,
        fontWeight = if (design.captionBold) FontWeight.Bold else FontWeight.Medium,
        textAlign = align,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(maxQrWidth).padding(horizontal = 4.dp),
      )
    }
  }
}

@Composable
fun QrMatrixCanvas(
  matrix: QrMatrix,
  design: QrDesignConfig,
  modifier: Modifier = Modifier,
  revealFraction: Float = 1f,
  revealFractionProvider: (() -> Float)? = null,
  customLogoBitmap: Bitmap? = null,
) {
  val diamondPath = remember { Path() }
  val logoVisible by remember(revealFraction, revealFractionProvider) {
    derivedStateOf { (revealFractionProvider?.invoke() ?: revealFraction) > 0.6f }
  }

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val currentReveal = revealFractionProvider?.invoke() ?: revealFraction
      val quiet = design.quietZoneModules.coerceAtLeast(4)
      val totalModules = matrix.size + quiet * 2
      val m = size.minDimension / totalModules.toFloat()
      val startX = (size.width - matrix.size * m) / 2f
      val startY = (size.height - matrix.size * m) / 2f
      val qrCoreSize = matrix.size * m

      val fgColor = Color(design.foregroundColor)
      val gradEnd = Color(design.gradientEndColor)
      val gradientBrush = if (design.gradientEnabled) {
        when (design.gradientDirection) {
          GradientDirection.HORIZONTAL -> Brush.horizontalGradient(
            listOf(fgColor, gradEnd),
            startX = startX,
            endX = startX + qrCoreSize,
          )
          GradientDirection.VERTICAL -> Brush.verticalGradient(
            listOf(fgColor, gradEnd),
            startY = startY,
            endY = startY + qrCoreSize,
          )
          GradientDirection.DIAGONAL -> Brush.linearGradient(
            listOf(fgColor, gradEnd),
            start = Offset(startX, startY),
            end = Offset(startX + qrCoreSize, startY + qrCoreSize),
          )
          GradientDirection.RADIAL -> Brush.radialGradient(
            listOf(fgColor, gradEnd),
            center = Offset(startX + qrCoreSize / 2f, startY + qrCoreSize / 2f),
            radius = (qrCoreSize * 0.72f).coerceAtLeast(1f),
          )
        }
      } else {
        null
      }

      val maxVisibleRow = (matrix.size * currentReveal).toInt().coerceIn(0, matrix.size)

      for (y in 0 until maxVisibleRow) {
        for (x in 0 until matrix.size) {
          if (!matrix.get(x, y) || matrix.isFinderEye(x, y) || matrix.isLogoCleared(x, y, design)) {
            continue
          }
          val left = startX + x * m
          val top = startY + y * m
          drawComposeModule(design.pixelStyle, fgColor, gradientBrush, left, top, m, diamondPath)
        }
      }

      // Draw 3 corner eyes cleanly
      val eyeColor = Color(design.eyeColor ?: design.foregroundColor)
      val eyeBrush = if (design.eyeColor == null) gradientBrush else null
      val bgClear = if (design.transparentBackground) Color.White else Color(design.backgroundColor)
      val effectiveEye = design.effectiveEyeStyle()

      drawFinderEyeAt(0, 0, maxVisibleRow, currentReveal, effectiveEye, eyeColor, eyeBrush, bgClear, startX, startY, m)
      drawFinderEyeAt(matrix.size - 7, 0, maxVisibleRow, currentReveal, effectiveEye, eyeColor, eyeBrush, bgClear, startX, startY, m)
      drawFinderEyeAt(0, matrix.size - 7, maxVisibleRow, currentReveal, effectiveEye, eyeColor, eyeBrush, bgClear, startX, startY, m)
    }

    if (design.logoPreset != QrLogoPreset.NONE && logoVisible) {
      val quiet = design.quietZoneModules.coerceAtLeast(4)
      val totalModules = matrix.size + quiet * 2
      val boxFraction = (matrix.size * design.logoScaleFraction.coerceIn(0.14f, 0.27f)) / totalModules.toFloat()
      Box(
        modifier = Modifier
          .fillMaxSize(boxFraction)
          .clip(RoundedCornerShape(8.dp))
          .background(
            if (design.logoClearZone) {
              if (design.transparentBackground) Color.White else Color(design.backgroundColor)
            } else Color.Transparent
          )
          .padding(3.dp),
        contentAlignment = Alignment.Center,
      ) {
        when (design.logoPreset) {
          QrLogoPreset.LINK -> Icon(
            imageVector = Icons.Rounded.Link,
            contentDescription = "Center logo",
            tint = Color(design.foregroundColor),
            modifier = Modifier.fillMaxSize(0.75f),
          )
          QrLogoPreset.WIFI -> Icon(
            imageVector = Icons.Rounded.Wifi,
            contentDescription = "Center logo",
            tint = Color(design.foregroundColor),
            modifier = Modifier.fillMaxSize(0.75f),
          )
          QrLogoPreset.STAR -> Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = "Center logo",
            tint = Color(design.foregroundColor),
            modifier = Modifier.fillMaxSize(0.75f),
          )
          QrLogoPreset.CUSTOM -> {
            if (customLogoBitmap != null) {
              val logoImg = remember(customLogoBitmap) { customLogoBitmap.asImageBitmap() }
              Image(
                bitmap = logoImg,
                contentDescription = "Custom logo",
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)),
                contentScale = ContentScale.Crop,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = "Center logo",
                tint = Color(design.foregroundColor),
                modifier = Modifier.fillMaxSize(0.7f),
              )
            }
          }
          QrLogoPreset.NONE -> Unit
        }
      }
    }
  }
}

private fun DrawScope.drawFinderEyeAt(
  ex: Int,
  ey: Int,
  maxVisibleRow: Int,
  currentReveal: Float,
  effectiveEye: QrEyeStyle,
  eyeColor: Color,
  eyeBrush: Brush?,
  bgClear: Color,
  startX: Float,
  startY: Float,
  m: Float,
) {
  if (ey < maxVisibleRow || currentReveal >= 0.98f) {
    drawComposeFinderEye(
      eyeStyle = effectiveEye,
      eyeColor = eyeColor,
      eyeBrush = eyeBrush,
      clearColor = bgClear,
      left = startX + ex * m,
      top = startY + ey * m,
      m = m,
    )
  }
}

private fun DrawScope.drawComposeModule(
  style: QrPixelStyle,
  color: Color,
  brush: Brush?,
  left: Float,
  top: Float,
  m: Float,
  reusablePath: Path,
) {
  when (style) {
    QrPixelStyle.SQUARES -> {
      val tl = Offset(left, top)
      val sz = Size(m + 0.4f, m + 0.4f)
      if (brush != null) drawRect(brush = brush, topLeft = tl, size = sz)
      else drawRect(color = color, topLeft = tl, size = sz)
    }
    QrPixelStyle.DOTS -> {
      val c = Offset(left + m / 2f, top + m / 2f)
      val r = m * 0.43f
      if (brush != null) drawCircle(brush = brush, radius = r, center = c)
      else drawCircle(color = color, radius = r, center = c)
    }
    QrPixelStyle.ROUNDED -> {
      val pad = m * 0.06f
      val tl = Offset(left + pad, top + pad)
      val sz = Size(m - pad * 2, m - pad * 2)
      val cr = CornerRadius(m * 0.32f, m * 0.32f)
      if (brush != null) drawRoundRect(brush = brush, topLeft = tl, size = sz, cornerRadius = cr)
      else drawRoundRect(color = color, topLeft = tl, size = sz, cornerRadius = cr)
    }
    QrPixelStyle.DIAMOND -> {
      val cx = left + m / 2f
      val cy = top + m / 2f
      val r = m * 0.48f
      reusablePath.reset()
      reusablePath.moveTo(cx, cy - r)
      reusablePath.lineTo(cx + r, cy)
      reusablePath.lineTo(cx, cy + r)
      reusablePath.lineTo(cx - r, cy)
      reusablePath.close()
      if (brush != null) drawPath(path = reusablePath, brush = brush)
      else drawPath(path = reusablePath, color = color)
    }
    QrPixelStyle.BARS -> {
      val padX = m * 0.16f
      val tl = Offset(left + padX, top)
      val sz = Size(m - padX * 2, m + 0.4f)
      val cr = CornerRadius(m * 0.25f, m * 0.25f)
      if (brush != null) drawRoundRect(brush = brush, topLeft = tl, size = sz, cornerRadius = cr)
      else drawRoundRect(color = color, topLeft = tl, size = sz, cornerRadius = cr)
    }
    QrPixelStyle.PLUS -> {
      val arm = m * 0.34f
      val tl1 = Offset(left + (m - arm) / 2f, top + m * 0.08f)
      val sz1 = Size(arm, m * 0.84f)
      val tl2 = Offset(left + m * 0.08f, top + (m - arm) / 2f)
      val sz2 = Size(m * 0.84f, arm)
      if (brush != null) {
        drawRect(brush = brush, topLeft = tl1, size = sz1)
        drawRect(brush = brush, topLeft = tl2, size = sz2)
      } else {
        drawRect(color = color, topLeft = tl1, size = sz1)
        drawRect(color = color, topLeft = tl2, size = sz2)
      }
    }
  }
}

private fun DrawScope.drawComposeFinderEye(
  eyeStyle: QrEyeStyle,
  eyeColor: Color,
  eyeBrush: Brush?,
  clearColor: Color,
  left: Float,
  top: Float,
  m: Float,
) {
  when (eyeStyle) {
    QrEyeStyle.CIRCLE -> {
      val c = Offset(left + 3.5f * m, top + 3.5f * m)
      if (eyeBrush != null) {
        drawCircle(eyeBrush, radius = 3.5f * m, center = c)
        drawCircle(clearColor, radius = 2.5f * m, center = c)
        drawCircle(eyeBrush, radius = 1.5f * m, center = c)
      } else {
        drawCircle(eyeColor, radius = 3.5f * m, center = c)
        drawCircle(clearColor, radius = 2.5f * m, center = c)
        drawCircle(eyeColor, radius = 1.5f * m, center = c)
      }
    }
    QrEyeStyle.ROUNDED -> {
      if (eyeBrush != null) {
        drawRoundRect(eyeBrush, Offset(left, top), Size(7 * m, 7 * m), CornerRadius(1.6f * m, 1.6f * m))
        drawRoundRect(clearColor, Offset(left + m, top + m), Size(5 * m, 5 * m), CornerRadius(1.1f * m, 1.1f * m))
        drawRoundRect(eyeBrush, Offset(left + 2 * m, top + 2 * m), Size(3 * m, 3 * m), CornerRadius(0.75f * m, 0.75f * m))
      } else {
        drawRoundRect(eyeColor, Offset(left, top), Size(7 * m, 7 * m), CornerRadius(1.6f * m, 1.6f * m))
        drawRoundRect(clearColor, Offset(left + m, top + m), Size(5 * m, 5 * m), CornerRadius(1.1f * m, 1.1f * m))
        drawRoundRect(eyeColor, Offset(left + 2 * m, top + 2 * m), Size(3 * m, 3 * m), CornerRadius(0.75f * m, 0.75f * m))
      }
    }
    else -> {
      if (eyeBrush != null) {
        drawRect(eyeBrush, Offset(left, top), Size(7 * m, 7 * m))
        drawRect(clearColor, Offset(left + m, top + m), Size(5 * m, 5 * m))
        drawRect(eyeBrush, Offset(left + 2 * m, top + 2 * m), Size(3 * m, 3 * m))
      } else {
        drawRect(eyeColor, Offset(left, top), Size(7 * m, 7 * m))
        drawRect(clearColor, Offset(left + m, top + m), Size(5 * m, 5 * m))
        drawRect(eyeColor, Offset(left + 2 * m, top + 2 * m), Size(3 * m, 3 * m))
      }
    }
  }
}

@Composable
fun CheckerboardBackdrop(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val cell = 10.dp.toPx()
    val cols = (size.width / cell).toInt() + 1
    val rows = (size.height / cell).toInt() + 1
    for (r in 0..rows) {
      for (c in 0..cols) {
        val isDark = (r + c) % 2 == 0
        drawRect(
          color = if (isDark) Color(0xFFE2E8F0) else Color(0xFFF8FAFC),
          topLeft = Offset(c * cell, r * cell),
          size = Size(cell, cell),
        )
      }
    }
  }
}

@Composable
fun QrThumbnail(
  payload: String,
  design: QrDesignConfig,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  val safePayload = payload.ifBlank { "https://qrstudio.app" }
  val cacheKey = remember(
    safePayload,
    design.foregroundColor,
    design.backgroundColor,
    design.transparentBackground,
    design.gradientEnabled,
    design.gradientEndColor,
    design.gradientDirection,
    design.pixelStyle,
    design.eyeStyle,
    design.eyeColor,
    design.logoPreset,
  ) {
    buildString {
      append(safePayload.hashCode()).append(':')
      append(safePayload.length).append(':')
      append(design.foregroundColor).append(':')
      append(design.backgroundColor).append(':')
      append(design.transparentBackground).append(':')
      append(design.gradientEnabled).append(':')
      append(design.gradientEndColor).append(':')
      append(design.gradientDirection.ordinal).append(':')
      append(design.pixelStyle.ordinal).append(':')
      append(design.eyeStyle.ordinal).append(':')
      append(design.eyeColor).append(':')
      append(design.logoPreset.ordinal)
    }
  }

  val cached = remember(cacheKey) { QrThumbnailCache.get(cacheKey) }
  val thumbnailBitmap by produceState<ImageBitmap?>(initialValue = cached, key1 = cacheKey) {
    if (value != null) return@produceState
    val rendered = withContext(Dispatchers.Default) {
      try {
        val matrix = QrEngine.encode(safePayload, design.effectiveErrorCorrectionIsHigh) ?: return@withContext null
        val thumbDesign = design.copy(
          quietZoneModules = 2,
          captionText = "",
          frameStyle = QrFrameStyle.NONE,
          backgroundImageUri = null,
          customLogoUri = null,
        )
        QrBitmapRenderer.renderBitmap(matrix, thumbDesign, widthPx = 144, context = null).asImageBitmap()
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        null
      }
    }
    if (rendered != null) {
      QrThumbnailCache.put(cacheKey, rendered)
      value = rendered
    }
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(12.dp))
      .background(if (design.transparentBackground) Color.White else Color(design.backgroundColor))
      .padding(3.dp),
    contentAlignment = Alignment.Center,
  ) {
    val bmp = thumbnailBitmap
    if (bmp != null) {
      Image(
        bitmap = bmp,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = Icons.Rounded.QrCode2,
        contentDescription = null,
        tint = Color(design.foregroundColor).copy(alpha = 0.28f),
        modifier = Modifier.size(size * 0.55f),
      )
    }
  }
}
