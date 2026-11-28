package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
  val reducedMotion = isReducedMotion
  val revealProgress = remember { Animatable(1f) }

  LaunchedEffect(revealNonce, matrix) {
    if (matrix != null && !reducedMotion && revealNonce > 0) {
      revealProgress.snapTo(0f)
      revealProgress.animateTo(1f, animationSpec = tween(durationMillis = 480, easing = EaseOutEasing))
    } else {
      revealProgress.snapTo(1f)
    }
  }

  val customLogoBmp = remember(design.customLogoUri) {
    val uri = design.customLogoUri
    if (uri.isNullOrBlank()) null else QrBitmapRenderer.loadBitmapFromUri(context, uri)
  }
  val bgImgBmp = remember(design.backgroundImageUri) {
    val uri = design.backgroundImageUri
    if (uri.isNullOrBlank()) null else QrBitmapRenderer.loadBitmapFromUri(context, uri)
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
          val path = Path().apply {
            moveTo(pad, pad + arm); lineTo(pad, pad); lineTo(pad + arm, pad)
            moveTo(right - arm, pad); lineTo(right, pad); lineTo(right, pad + arm)
            moveTo(pad, bottom - arm); lineTo(pad, bottom); lineTo(pad + arm, bottom)
            moveTo(right - arm, bottom); lineTo(right, bottom); lineTo(right, bottom - arm)
          }
          drawPath(
            path = path,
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
      if (!design.transparentBackground && bgImgBmp != null) {
        Image(
          bitmap = bgImgBmp.asImageBitmap(),
          contentDescription = null,
          modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
          contentScale = ContentScale.Crop,
          alpha = design.backgroundImageOpacity,
        )
      }
      if (matrix != null) {
        QrMatrixCanvas(
          matrix = matrix,
          design = design,
          revealFraction = revealProgress.value,
          customLogoBitmap = customLogoBmp,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    if (design.frameStyle == QrFrameStyle.SCAN_BADGE) {
      Spacer(Modifier.height(10.dp))
      val badgeLabel = design.captionText.trim().ifBlank { "SCAN ME" }.take(28)
      val onBadgeColor = if (QrReadabilityChecker.contrastRatio(0xFFFFFFFF.toInt(), design.frameColor.toInt()) >= 4.0) {
        Color.White
      } else {
        Color(0xFF0F172A)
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
  customLogoBitmap: Bitmap? = null,
) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val quiet = design.quietZoneModules.coerceAtLeast(4)
      val totalModules = matrix.size + quiet * 2
      val m = size.minDimension / totalModules.toFloat()
      val startX = (size.width - matrix.size * m) / 2f
      val startY = (size.height - matrix.size * m) / 2f
      val qrCoreSize = matrix.size * m

      val fgColor = Color(design.foregroundColor)
      val gradEnd = Color(design.gradientEndColor)
      val brush = if (design.gradientEnabled) {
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
        Brush.linearGradient(listOf(fgColor, fgColor))
      }

      val maxVisibleRow = (matrix.size * revealFraction).toInt().coerceIn(0, matrix.size)

      for (y in 0 until maxVisibleRow) {
        for (x in 0 until matrix.size) {
          if (!matrix.get(x, y) || matrix.isFinderEye(x, y) || matrix.isLogoCleared(x, y, design)) {
            continue
          }
          val left = startX + x * m
          val top = startY + y * m
          drawComposeModule(design.pixelStyle, brush, left, top, m)
        }
      }

      // Draw 3 corner eyes cleanly
      val eyeColor = Color(design.eyeColor ?: design.foregroundColor)
      val eyeBrush = if (design.eyeColor == null && design.gradientEnabled) brush
      else Brush.linearGradient(listOf(eyeColor, eyeColor))
      val bgClear = if (design.transparentBackground) Color.White else Color(design.backgroundColor)
      val effectiveEye = design.effectiveEyeStyle()

      val eyes = listOf(0 to 0, (matrix.size - 7) to 0, 0 to (matrix.size - 7))
      eyes.forEach { (ex, ey) ->
        if (ey < maxVisibleRow || revealFraction >= 0.98f) {
          drawComposeFinderEye(
            eyeStyle = effectiveEye,
            eyeBrush = eyeBrush,
            clearColor = bgClear,
            left = startX + ex * m,
            top = startY + ey * m,
            m = m,
          )
        }
      }
    }

    if (design.logoPreset != QrLogoPreset.NONE && revealFraction > 0.6f) {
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
              Image(
                bitmap = customLogoBitmap.asImageBitmap(),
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

private fun DrawScope.drawComposeModule(
  style: QrPixelStyle,
  brush: Brush,
  left: Float,
  top: Float,
  m: Float,
) {
  when (style) {
    QrPixelStyle.SQUARES -> {
      drawRect(brush = brush, topLeft = Offset(left, top), size = Size(m + 0.4f, m + 0.4f))
    }
    QrPixelStyle.DOTS -> {
      drawCircle(brush = brush, radius = m * 0.43f, center = Offset(left + m / 2f, top + m / 2f))
    }
    QrPixelStyle.ROUNDED -> {
      val pad = m * 0.06f
      drawRoundRect(
        brush = brush,
        topLeft = Offset(left + pad, top + pad),
        size = Size(m - pad * 2, m - pad * 2),
        cornerRadius = CornerRadius(m * 0.32f, m * 0.32f),
      )
    }
    QrPixelStyle.DIAMOND -> {
      val cx = left + m / 2f
      val cy = top + m / 2f
      val r = m * 0.48f
      val path = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + r, cy)
        lineTo(cx, cy + r)
        lineTo(cx - r, cy)
        close()
      }
      drawPath(path = path, brush = brush)
    }
    QrPixelStyle.BARS -> {
      val padX = m * 0.16f
      drawRoundRect(
        brush = brush,
        topLeft = Offset(left + padX, top),
        size = Size(m - padX * 2, m + 0.4f),
        cornerRadius = CornerRadius(m * 0.25f, m * 0.25f),
      )
    }
    QrPixelStyle.PLUS -> {
      val arm = m * 0.34f
      drawRect(brush, Offset(left + (m - arm) / 2f, top + m * 0.08f), Size(arm, m * 0.84f))
      drawRect(brush, Offset(left + m * 0.08f, top + (m - arm) / 2f), Size(m * 0.84f, arm))
    }
  }
}

private fun DrawScope.drawComposeFinderEye(
  eyeStyle: QrEyeStyle,
  eyeBrush: Brush,
  clearColor: Color,
  left: Float,
  top: Float,
  m: Float,
) {
  when (eyeStyle) {
    QrEyeStyle.CIRCLE -> {
      val c = Offset(left + 3.5f * m, top + 3.5f * m)
      drawCircle(eyeBrush, radius = 3.5f * m, center = c)
      drawCircle(clearColor, radius = 2.5f * m, center = c)
      drawCircle(eyeBrush, radius = 1.5f * m, center = c)
    }
    QrEyeStyle.ROUNDED -> {
      drawRoundRect(eyeBrush, Offset(left, top), Size(7 * m, 7 * m), CornerRadius(1.6f * m, 1.6f * m))
      drawRoundRect(clearColor, Offset(left + m, top + m), Size(5 * m, 5 * m), CornerRadius(1.1f * m, 1.1f * m))
      drawRoundRect(eyeBrush, Offset(left + 2 * m, top + 2 * m), Size(3 * m, 3 * m), CornerRadius(0.75f * m, 0.75f * m))
    }
    else -> {
      drawRect(eyeBrush, Offset(left, top), Size(7 * m, 7 * m))
      drawRect(clearColor, Offset(left + m, top + m), Size(5 * m, 5 * m))
      drawRect(eyeBrush, Offset(left + 2 * m, top + 2 * m), Size(3 * m, 3 * m))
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
  val matrixState = remember(payload, design.effectiveErrorCorrectionIsHigh) {
    QrEngine.encode(payload.ifBlank { "https://qrstudio.app" }, design.effectiveErrorCorrectionIsHigh)
  }
  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(12.dp))
      .background(if (design.transparentBackground) Color.White else Color(design.backgroundColor))
      .padding(3.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (matrixState != null) {
      QrMatrixCanvas(
        matrix = matrixState,
        design = design.copy(quietZoneModules = 2, captionText = ""),
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}
