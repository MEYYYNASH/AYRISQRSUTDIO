package com.example.qr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.graphics.createBitmap
import com.example.model.CaptionAlignment
import com.example.model.GradientDirection
import com.example.model.QrDesignConfig
import com.example.model.QrEyeStyle
import com.example.model.QrFrameStyle
import com.example.model.QrLogoPreset
import com.example.model.QrPixelStyle
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

object QrBitmapRenderer {
  fun renderBitmap(
    matrix: QrMatrix,
    design: QrDesignConfig,
    widthPx: Int,
    context: Context? = null,
  ): Bitmap {
    val safeWidth = widthPx.coerceIn(128, 4096)
    val isScanBadge = design.frameStyle == QrFrameStyle.SCAN_BADGE
    val hasCaption = design.captionText.isNotBlank() || isScanBadge
    val captionHeightPx = when {
      isScanBadge -> (safeWidth * 0.17f).toInt().coerceAtLeast(32)
      hasCaption -> (safeWidth * 0.14f).toInt().coerceAtLeast(24)
      else -> 0
    }
    val totalHeight = safeWidth + captionHeightPx

    val bitmap = createBitmap(safeWidth, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val frameInset = if (design.frameStyle != QrFrameStyle.NONE) {
      (safeWidth * (design.frameThicknessDp / 260f)).coerceAtLeast(3f)
    } else 0f

    val bgRect = RectF(0f, 0f, safeWidth.toFloat(), totalHeight.toFloat())
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val usesRoundedBg = design.frameStyle == QrFrameStyle.ROUNDED ||
      design.frameStyle == QrFrameStyle.DASHED ||
      design.frameStyle == QrFrameStyle.SCAN_BADGE
    if (!design.transparentBackground) {
      bgPaint.color = design.backgroundColor.toInt()
      if (usesRoundedBg) {
        canvas.drawRoundRect(bgRect, safeWidth * 0.08f, safeWidth * 0.08f, bgPaint)
      } else {
        canvas.drawRect(bgRect, bgPaint)
      }
    }

    // Optional background image
    if (!design.transparentBackground && !design.backgroundImageUri.isNullOrBlank() && context != null) {
      loadBitmapFromUri(context, design.backgroundImageUri)?.let { bgBmp ->
        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
          alpha = (design.backgroundImageOpacity * 255).toInt().coerceIn(10, 200)
        }
        canvas.drawBitmap(bgBmp, null, bgRect, imgPaint)
        bgBmp.recycle()
      }
    }

    val quietModules = design.quietZoneModules.coerceAtLeast(4)
    val extraFrameMargin = if (design.frameStyle == QrFrameStyle.DOUBLE) frameInset * 5.2f else frameInset * 4f
    val qrDrawableSize = (safeWidth - extraFrameMargin).coerceAtLeast(safeWidth * 0.65f)
    val totalModules = matrix.size + quietModules * 2
    val moduleSize = qrDrawableSize / totalModules.toFloat()
    val qrStartX = (safeWidth - matrix.size * moduleSize) / 2f
    val qrStartY = (safeWidth - matrix.size * moduleSize) / 2f
    val qrCoreSize = matrix.size * moduleSize

    val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      if (design.gradientEnabled) {
        shader = createShader(
          design = design,
          left = qrStartX,
          top = qrStartY,
          size = qrCoreSize,
        )
      } else {
        color = design.foregroundColor.toInt()
      }
    }

    // Draw data modules (excluding 3 corner eyes and cleared logo zone)
    for (y in 0 until matrix.size) {
      for (x in 0 until matrix.size) {
        if (!matrix.get(x, y)) continue
        if (matrix.isFinderEye(x, y)) continue
        if (matrix.isLogoCleared(x, y, design)) continue

        val left = qrStartX + x * moduleSize
        val top = qrStartY + y * moduleSize
        drawModule(canvas, fgPaint, design.pixelStyle, left, top, moduleSize)
      }
    }

    // Draw 3 corner eyes with guaranteed crisp readability
    val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      if (design.eyeColor != null) {
        color = design.eyeColor.toInt()
      } else if (design.gradientEnabled) {
        shader = fgPaint.shader
      } else {
        color = design.foregroundColor.toInt()
      }
    }
    val clearEyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = if (design.transparentBackground) 0xFFFFFFFF.toInt() else design.backgroundColor.toInt()
    }
    val effectiveEye = design.effectiveEyeStyle()
    val eyePositions = listOf(
      0 to 0,
      (matrix.size - 7) to 0,
      0 to (matrix.size - 7),
    )
    eyePositions.forEach { (ex, ey) ->
      val left = qrStartX + ex * moduleSize
      val top = qrStartY + ey * moduleSize
      drawFinderEye(canvas, eyePaint, clearEyePaint, effectiveEye, left, top, moduleSize)
    }

    // Draw center logo on clean background
    if (design.logoPreset != QrLogoPreset.NONE) {
      drawCenterLogo(canvas, matrix.size, qrStartX, qrStartY, moduleSize, design, context)
    }

    // Draw frame pattern
    drawFramePattern(
      canvas = canvas,
      design = design,
      safeWidth = safeWidth.toFloat(),
      totalHeight = totalHeight.toFloat(),
      captionHeightPx = captionHeightPx.toFloat(),
      frameInset = frameInset,
    )

    // Draw caption (SCAN_BADGE draws its own high-contrast pill caption inside drawFramePattern)
    if (hasCaption && !isScanBadge) {
      val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = design.captionColor.toInt()
        textSize = (safeWidth * (design.captionSizeSp / 260f)).coerceAtLeast(14f)
        typeface = if (design.captionBold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        textAlign = when (design.captionAlignment) {
          CaptionAlignment.START -> Paint.Align.LEFT
          CaptionAlignment.CENTER -> Paint.Align.CENTER
          CaptionAlignment.END -> Paint.Align.RIGHT
        }
      }
      val tx = when (design.captionAlignment) {
        CaptionAlignment.START -> qrStartX
        CaptionAlignment.CENTER -> safeWidth / 2f
        CaptionAlignment.END -> safeWidth - qrStartX
      }
      val ty = safeWidth + captionHeightPx * 0.56f
      canvas.drawText(design.captionText.take(40), tx, ty, textPaint)
    }

    return bitmap
  }

  private fun drawFramePattern(
    canvas: Canvas,
    design: QrDesignConfig,
    safeWidth: Float,
    totalHeight: Float,
    captionHeightPx: Float,
    frameInset: Float,
  ) {
    if (design.frameStyle == QrFrameStyle.NONE) return
    val insetRect = RectF(
      frameInset / 2f,
      frameInset / 2f,
      safeWidth - frameInset / 2f,
      totalHeight - frameInset / 2f,
    )
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      color = design.frameColor.toInt()
      strokeWidth = frameInset
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
    }

    when (design.frameStyle) {
      QrFrameStyle.NONE -> Unit
      QrFrameStyle.ROUNDED -> {
        val radius = safeWidth * 0.08f
        canvas.drawRoundRect(insetRect, radius, radius, borderPaint)
      }
      QrFrameStyle.BORDER -> {
        canvas.drawRoundRect(insetRect, 4f, 4f, borderPaint)
      }
      QrFrameStyle.DASHED -> {
        val dash = (safeWidth * 0.04f).coerceAtLeast(10f)
        val gap = (safeWidth * 0.024f).coerceAtLeast(6f)
        borderPaint.pathEffect = DashPathEffect(floatArrayOf(dash, gap), 0f)
        canvas.drawRoundRect(insetRect, safeWidth * 0.07f, safeWidth * 0.07f, borderPaint)
      }
      QrFrameStyle.DOUBLE -> {
        val outerStroke = (frameInset * 0.72f).coerceAtLeast(2.5f)
        val innerStroke = (frameInset * 0.48f).coerceAtLeast(1.8f)
        val gap = (frameInset * 1.45f).coerceAtLeast(5f)
        borderPaint.strokeWidth = outerStroke
        val outerRect = RectF(outerStroke / 2f, outerStroke / 2f, safeWidth - outerStroke / 2f, totalHeight - outerStroke / 2f)
        canvas.drawRoundRect(outerRect, safeWidth * 0.045f, safeWidth * 0.045f, borderPaint)
        borderPaint.strokeWidth = innerStroke
        val innerRect = RectF(
          outerStroke + gap,
          outerStroke + gap,
          safeWidth - outerStroke - gap,
          totalHeight - outerStroke - gap,
        )
        canvas.drawRoundRect(innerRect, safeWidth * 0.025f, safeWidth * 0.025f, borderPaint)
      }
      QrFrameStyle.CORNERS -> {
        val arm = safeWidth * 0.16f
        val pad = frameInset * 0.9f
        val left = pad
        val top = pad
        val right = safeWidth - pad
        val bottom = totalHeight - pad
        borderPaint.strokeWidth = (frameInset * 1.15f).coerceAtLeast(4f)
        val path = Path().apply {
          // Top-left
          moveTo(left, top + arm); lineTo(left, top); lineTo(left + arm, top)
          // Top-right
          moveTo(right - arm, top); lineTo(right, top); lineTo(right, top + arm)
          // Bottom-left
          moveTo(left, bottom - arm); lineTo(left, bottom); lineTo(left + arm, bottom)
          // Bottom-right
          moveTo(right - arm, bottom); lineTo(right, bottom); lineTo(right, bottom - arm)
        }
        canvas.drawPath(path, borderPaint)
      }
      QrFrameStyle.SCAN_BADGE -> {
        val radius = safeWidth * 0.08f
        canvas.drawRoundRect(insetRect, radius, radius, borderPaint)
        val badgeMargin = (frameInset * 1.4f).coerceAtLeast(8f)
        val badgeTop = safeWidth - badgeMargin * 0.25f
        val badgeBottom = totalHeight - badgeMargin
        val badgeRect = RectF(badgeMargin, badgeTop, safeWidth - badgeMargin, badgeBottom)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.FILL
          color = design.frameColor.toInt()
        }
        val badgeRadius = (badgeRect.height() * 0.42f).coerceAtLeast(10f)
        canvas.drawRoundRect(badgeRect, badgeRadius, badgeRadius, fillPaint)

        val badgeText = design.captionText.trim().ifBlank { "SCAN ME" }.take(28)
        val onBadgeColor = if (QrReadabilityChecker.contrastRatio(0xFFFFFFFF.toInt(), design.frameColor.toInt()) >= 4.0) {
          0xFFFFFFFF.toInt()
        } else {
          0xFF0F172A.toInt()
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = onBadgeColor
          textSize = (badgeRect.height() * 0.46f).coerceIn(14f, safeWidth * 0.06f)
          typeface = Typeface.DEFAULT_BOLD
          textAlign = Paint.Align.CENTER
          letterSpacing = 0.08f
        }
        val fm = textPaint.fontMetrics
        val baseline = badgeRect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(badgeText, badgeRect.centerX(), baseline, textPaint)
      }
    }
  }

  private fun createShader(
    design: QrDesignConfig,
    left: Float,
    top: Float,
    size: Float,
  ): Shader {
    val start = design.foregroundColor.toInt()
    val end = design.gradientEndColor.toInt()
    return when (design.gradientDirection) {
      GradientDirection.HORIZONTAL -> LinearGradient(left, top, left + size, top, start, end, Shader.TileMode.CLAMP)
      GradientDirection.VERTICAL -> LinearGradient(left, top, left, top + size, start, end, Shader.TileMode.CLAMP)
      GradientDirection.DIAGONAL -> LinearGradient(left, top, left + size, top + size, start, end, Shader.TileMode.CLAMP)
      GradientDirection.RADIAL -> RadialGradient(
        left + size / 2f,
        top + size / 2f,
        (size * 0.72f).coerceAtLeast(1f),
        start,
        end,
        Shader.TileMode.CLAMP
      )
    }
  }

  private fun drawModule(
    canvas: Canvas,
    paint: Paint,
    style: QrPixelStyle,
    left: Float,
    top: Float,
    s: Float,
  ) {
    when (style) {
      QrPixelStyle.SQUARES -> {
        canvas.drawRect(left, top, left + s + 0.3f, top + s + 0.3f, paint)
      }
      QrPixelStyle.DOTS -> {
        canvas.drawCircle(left + s / 2f, top + s / 2f, s * 0.43f, paint)
      }
      QrPixelStyle.ROUNDED -> {
        val pad = s * 0.06f
        canvas.drawRoundRect(
          RectF(left + pad, top + pad, left + s - pad, top + s - pad),
          s * 0.32f,
          s * 0.32f,
          paint
        )
      }
      QrPixelStyle.DIAMOND -> {
        val cx = left + s / 2f
        val cy = top + s / 2f
        val r = s * 0.48f
        val path = Path().apply {
          moveTo(cx, cy - r)
          lineTo(cx + r, cy)
          lineTo(cx, cy + r)
          lineTo(cx - r, cy)
          close()
        }
        canvas.drawPath(path, paint)
      }
      QrPixelStyle.BARS -> {
        val padX = s * 0.16f
        canvas.drawRoundRect(
          RectF(left + padX, top, left + s - padX, top + s + 0.3f),
          s * 0.25f,
          s * 0.25f,
          paint
        )
      }
      QrPixelStyle.PLUS -> {
        val arm = s * 0.34f
        val half = s / 2f
        val cx = left + half
        val cy = top + half
        canvas.drawRect(cx - arm / 2f, top + s * 0.08f, cx + arm / 2f, top + s * 0.92f, paint)
        canvas.drawRect(left + s * 0.08f, cy - arm / 2f, left + s * 0.92f, cy + arm / 2f, paint)
      }
    }
  }

  private fun drawFinderEye(
    canvas: Canvas,
    eyePaint: Paint,
    bgPaint: Paint,
    eyeStyle: QrEyeStyle,
    left: Float,
    top: Float,
    m: Float,
  ) {
    val outer = RectF(left, top, left + 7 * m, top + 7 * m)
    val mid = RectF(left + m, top + m, left + 6 * m, top + 6 * m)
    val inner = RectF(left + 2 * m, top + 2 * m, left + 5 * m, top + 5 * m)

    when (eyeStyle) {
      QrEyeStyle.SQUARE, QrEyeStyle.AUTO -> {
        canvas.drawRect(outer, eyePaint)
        canvas.drawRect(mid, bgPaint)
        canvas.drawRect(inner, eyePaint)
      }
      QrEyeStyle.ROUNDED -> {
        canvas.drawRoundRect(outer, m * 1.6f, m * 1.6f, eyePaint)
        canvas.drawRoundRect(mid, m * 1.1f, m * 1.1f, bgPaint)
        canvas.drawRoundRect(inner, m * 0.75f, m * 0.75f, eyePaint)
      }
      QrEyeStyle.CIRCLE -> {
        val cx = left + 3.5f * m
        val cy = top + 3.5f * m
        canvas.drawCircle(cx, cy, 3.5f * m, eyePaint)
        canvas.drawCircle(cx, cy, 2.5f * m, bgPaint)
        canvas.drawCircle(cx, cy, 1.5f * m, eyePaint)
      }
    }
  }

  private fun drawCenterLogo(
    canvas: Canvas,
    matrixSize: Int,
    qrStartX: Float,
    qrStartY: Float,
    moduleSize: Float,
    design: QrDesignConfig,
    context: Context?,
  ) {
    val clamped = design.logoScaleFraction.coerceIn(0.14f, 0.27f)
    val boxModules = ceil(matrixSize * clamped).toInt().coerceAtLeast(3)
    val startMod = floor((matrixSize - boxModules) / 2.0).toInt()
    val boxLeft = qrStartX + startMod * moduleSize
    val boxTop = qrStartY + startMod * moduleSize
    val boxSize = boxModules * moduleSize
    val boxRect = RectF(boxLeft, boxTop, boxLeft + boxSize, boxTop + boxSize)

    if (design.logoClearZone) {
      val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (design.transparentBackground) 0xFFFFFFFF.toInt() else design.backgroundColor.toInt()
        style = Paint.Style.FILL
      }
      canvas.drawRoundRect(boxRect, boxSize * 0.22f, boxSize * 0.22f, clearPaint)
    }

    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = design.foregroundColor.toInt()
      style = Paint.Style.STROKE
      strokeWidth = (boxSize * 0.11f).coerceAtLeast(2f)
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
    }
    val cx = boxRect.centerX()
    val cy = boxRect.centerY()
    val r = boxSize * 0.34f

    when (design.logoPreset) {
      QrLogoPreset.NONE -> Unit
      QrLogoPreset.STAR -> {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = design.foregroundColor.toInt()
          style = Paint.Style.FILL
        }
        val path = Path()
        val innerR = r * 0.44f
        for (i in 0 until 10) {
          val angle = Math.toRadians((-90 + i * 36).toDouble())
          val rad = if (i % 2 == 0) r else innerR
          val px = cx + (rad * kotlin.math.cos(angle)).toFloat()
          val py = cy + (rad * kotlin.math.sin(angle)).toFloat()
          if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        canvas.drawPath(path, fillPaint)
      }
      QrLogoPreset.WIFI -> {
        for (ring in 1..2) {
          val rad = r * (ring * 0.48f)
          val arcRect = RectF(cx - rad, cy - rad * 0.5f, cx + rad, cy + rad * 1.5f)
          canvas.drawArc(arcRect, 225f, 90f, false, accentPaint)
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = design.foregroundColor.toInt()
          style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy + r * 0.45f, boxSize * 0.08f, dotPaint)
      }
      QrLogoPreset.LINK -> {
        val linkRect1 = RectF(cx - r * 0.85f, cy - r * 0.32f, cx + r * 0.15f, cy + r * 0.32f)
        val linkRect2 = RectF(cx - r * 0.15f, cy - r * 0.32f, cx + r * 0.85f, cy + r * 0.32f)
        canvas.drawRoundRect(linkRect1, r * 0.32f, r * 0.32f, accentPaint)
        canvas.drawRoundRect(linkRect2, r * 0.32f, r * 0.32f, accentPaint)
      }
      QrLogoPreset.CUSTOM -> {
        val customBmp = if (context != null && !design.customLogoUri.isNullOrBlank()) {
          loadBitmapFromUri(context, design.customLogoUri)
        } else null
        if (customBmp != null) {
          val pad = boxSize * 0.12f
          val dest = RectF(boxLeft + pad, boxTop + pad, boxLeft + boxSize - pad, boxTop + boxSize - pad)
          canvas.drawBitmap(customBmp, null, dest, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
          customBmp.recycle()
        } else {
          // Fallback emblem if URI unavailable
          canvas.drawCircle(cx, cy, r * 0.7f, accentPaint)
        }
      }
    }
  }

  fun loadBitmapFromUri(context: Context, uriString: String, maxDimension: Int = 1024): Bitmap? {
    return try {
      val uri = Uri.parse(uriString)
      context.contentResolver.openInputStream(uri)?.use { stream ->
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(stream, null, opts)
        val maxDim = maxOf(opts.outWidth, opts.outHeight)
        var sample = 1
        while (maxDim / sample > maxDimension) sample *= 2
        context.contentResolver.openInputStream(uri)?.use { stream2 ->
          BitmapFactory.decodeStream(stream2, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
      }
    } catch (_: Exception) {
      null
    }
  }
}
