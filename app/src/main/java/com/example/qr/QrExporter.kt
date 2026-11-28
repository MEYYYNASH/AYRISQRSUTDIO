package com.example.qr

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.CaptionAlignment
import com.example.model.GradientDirection
import com.example.model.QrDesignConfig
import com.example.model.QrEyeStyle
import com.example.model.QrFrameStyle
import com.example.model.QrPixelStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.ceil

enum class ExportFormat(val label: String, val mimeType: String, val extension: String) {
  PNG("PNG", "image/png", "png"),
  SVG("SVG", "image/svg+xml", "svg"),
  PDF("PDF", "application/pdf", "pdf"),
}

enum class PdfPaperSize(val label: String, val widthPt: Int, val heightPt: Int) {
  A4("A4", 595, 842),
  A5("A5", 420, 595),
  CUSTOM("Custom", 595, 595),
}

data class ExportResult(
  val success: Boolean,
  val filePath: String? = null,
  val shareUri: Uri? = null,
  val readabilityReport: ReadabilityReport? = null,
  val errorMessage: String? = null,
)

object QrExporter {
  fun buildSvgString(matrix: QrMatrix, design: QrDesignConfig, sizePx: Int = 1024): String {
    val quiet = design.quietZoneModules.coerceAtLeast(4)
    val totalModules = matrix.size + quiet * 2
    val hasCaption = design.captionText.isNotBlank()
    val captionHeight = if (hasCaption) 120 else 0
    val viewHeight = sizePx + captionHeight
    val framePad = if (design.frameStyle != QrFrameStyle.NONE) (sizePx * 0.03f) else 0f
    val drawableSize = sizePx - framePad * 4f
    val modSize = drawableSize / totalModules.toFloat()
    val qrOrigin = framePad * 2f + quiet * modSize
    val qrCoreSize = matrix.size * modSize

    val fgHex = argbToSvgHex(design.foregroundColor.toInt())
    val bgHex = argbToSvgHex(design.backgroundColor.toInt())
    val gradEndHex = argbToSvgHex(design.gradientEndColor.toInt())
    val eyeHex = argbToSvgHex((design.eyeColor ?: design.foregroundColor).toInt())
    val frameHex = argbToSvgHex(design.frameColor.toInt())
    val captionHex = argbToSvgHex(design.captionColor.toInt())

    val fgFill = if (design.gradientEnabled) "url(#qrGrad)" else fgHex
    val eyeFill = if (design.eyeColor != null) eyeHex else fgFill

    val sb = StringBuilder()
    sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
    sb.appendLine("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $sizePx $viewHeight" width="$sizePx" height="$viewHeight">""")
    sb.appendLine("  <defs>")
    if (design.gradientEnabled) {
      when (design.gradientDirection) {
        GradientDirection.RADIAL -> sb.appendLine(
          """    <radialGradient id="qrGrad" cx="50%" cy="50%" r="60%"><stop offset="0%" stop-color="$fgHex"/><stop offset="100%" stop-color="$gradEndHex"/></radialGradient>"""
        )
        GradientDirection.HORIZONTAL -> sb.appendLine(
          """    <linearGradient id="qrGrad" x1="0%" y1="0%" x2="100%" y2="0%"><stop offset="0%" stop-color="$fgHex"/><stop offset="100%" stop-color="$gradEndHex"/></linearGradient>"""
        )
        GradientDirection.VERTICAL -> sb.appendLine(
          """    <linearGradient id="qrGrad" x1="0%" y1="0%" x2="0%" y2="100%"><stop offset="0%" stop-color="$fgHex"/><stop offset="100%" stop-color="$gradEndHex"/></linearGradient>"""
        )
        GradientDirection.DIAGONAL -> sb.appendLine(
          """    <linearGradient id="qrGrad" x1="0%" y1="0%" x2="100%" y2="100%"><stop offset="0%" stop-color="$fgHex"/><stop offset="100%" stop-color="$gradEndHex"/></linearGradient>"""
        )
      }
    }
    sb.appendLine("  </defs>")

    if (!design.transparentBackground) {
      val rx = if (design.frameStyle == QrFrameStyle.ROUNDED) (sizePx * 0.08f) else 0f
      sb.appendLine("""  <rect x="0" y="0" width="$sizePx" height="$viewHeight" rx="$rx" fill="$bgHex"/>""")
    }

    sb.appendLine("""  <g fill="$fgFill">""")
    for (y in 0 until matrix.size) {
      for (x in 0 until matrix.size) {
        if (!matrix.get(x, y) || matrix.isFinderEye(x, y) || matrix.isLogoCleared(x, y, design)) continue
        val mx = qrOrigin + x * modSize
        val my = qrOrigin + y * modSize
        when (design.pixelStyle) {
          QrPixelStyle.SQUARES -> sb.appendLine("""    <rect x="${fmt(mx)}" y="${fmt(my)}" width="${fmt(modSize + 0.3f)}" height="${fmt(modSize + 0.3f)}"/>""")
          QrPixelStyle.DOTS -> sb.appendLine("""    <circle cx="${fmt(mx + modSize / 2f)}" cy="${fmt(my + modSize / 2f)}" r="${fmt(modSize * 0.43f)}"/>""")
          QrPixelStyle.ROUNDED -> sb.appendLine("""    <rect x="${fmt(mx + modSize * 0.06f)}" y="${fmt(my + modSize * 0.06f)}" width="${fmt(modSize * 0.88f)}" height="${fmt(modSize * 0.88f)}" rx="${fmt(modSize * 0.3f)}"/>""")
          QrPixelStyle.DIAMOND -> {
            val cx = mx + modSize / 2f
            val cy = my + modSize / 2f
            val r = modSize * 0.48f
            sb.appendLine("""    <polygon points="${fmt(cx)},${fmt(cy - r)} ${fmt(cx + r)},${fmt(cy)} ${fmt(cx)},${fmt(cy + r)} ${fmt(cx - r)},${fmt(cy)}"/>""")
          }
          QrPixelStyle.BARS -> sb.appendLine("""    <rect x="${fmt(mx + modSize * 0.16f)}" y="${fmt(my)}" width="${fmt(modSize * 0.68f)}" height="${fmt(modSize + 0.3f)}" rx="${fmt(modSize * 0.25f)}"/>""")
          QrPixelStyle.PLUS -> {
            val arm = modSize * 0.34f
            sb.appendLine("""    <rect x="${fmt(mx + (modSize - arm) / 2f)}" y="${fmt(my + modSize * 0.08f)}" width="${fmt(arm)}" height="${fmt(modSize * 0.84f)}"/>""")
            sb.appendLine("""    <rect x="${fmt(mx + modSize * 0.08f)}" y="${fmt(my + (modSize - arm) / 2f)}" width="${fmt(modSize * 0.84f)}" height="${fmt(arm)}"/>""")
          }
        }
      }
    }
    sb.appendLine("  </g>")

    // Corner eyes
    val eyeClear = if (design.transparentBackground) "#FFFFFF" else bgHex
    val eyeStyle = design.effectiveEyeStyle()
    listOf(0 to 0, (matrix.size - 7) to 0, 0 to (matrix.size - 7)).forEach { (ex, ey) ->
      val lx = qrOrigin + ex * modSize
      val ly = qrOrigin + ey * modSize
      when (eyeStyle) {
        QrEyeStyle.CIRCLE -> {
          val cx = lx + 3.5f * modSize
          val cy = ly + 3.5f * modSize
          sb.appendLine("""  <circle cx="${fmt(cx)}" cy="${fmt(cy)}" r="${fmt(3.5f * modSize)}" fill="$eyeFill"/>""")
          sb.appendLine("""  <circle cx="${fmt(cx)}" cy="${fmt(cy)}" r="${fmt(2.5f * modSize)}" fill="$eyeClear"/>""")
          sb.appendLine("""  <circle cx="${fmt(cx)}" cy="${fmt(cy)}" r="${fmt(1.5f * modSize)}" fill="$eyeFill"/>""")
        }
        QrEyeStyle.ROUNDED -> {
          sb.appendLine("""  <rect x="${fmt(lx)}" y="${fmt(ly)}" width="${fmt(7 * modSize)}" height="${fmt(7 * modSize)}" rx="${fmt(1.6f * modSize)}" fill="$eyeFill"/>""")
          sb.appendLine("""  <rect x="${fmt(lx + modSize)}" y="${fmt(ly + modSize)}" width="${fmt(5 * modSize)}" height="${fmt(5 * modSize)}" rx="${fmt(1.1f * modSize)}" fill="$eyeClear"/>""")
          sb.appendLine("""  <rect x="${fmt(lx + 2 * modSize)}" y="${fmt(ly + 2 * modSize)}" width="${fmt(3 * modSize)}" height="${fmt(3 * modSize)}" rx="${fmt(0.75f * modSize)}" fill="$eyeFill"/>""")
        }
        else -> {
          sb.appendLine("""  <rect x="${fmt(lx)}" y="${fmt(ly)}" width="${fmt(7 * modSize)}" height="${fmt(7 * modSize)}" fill="$eyeFill"/>""")
          sb.appendLine("""  <rect x="${fmt(lx + modSize)}" y="${fmt(ly + modSize)}" width="${fmt(5 * modSize)}" height="${fmt(5 * modSize)}" fill="$eyeClear"/>""")
          sb.appendLine("""  <rect x="${fmt(lx + 2 * modSize)}" y="${fmt(ly + 2 * modSize)}" width="${fmt(3 * modSize)}" height="${fmt(3 * modSize)}" fill="$eyeFill"/>""")
        }
      }
    }

    if (design.frameStyle != QrFrameStyle.NONE) {
      val strokeW = (sizePx * (design.frameThicknessDp / 260f)).coerceAtLeast(3f)
      val rx = if (design.frameStyle == QrFrameStyle.ROUNDED) (sizePx * 0.08f) else 4f
      sb.appendLine(
        """  <rect x="${fmt(strokeW / 2f)}" y="${fmt(strokeW / 2f)}" width="${fmt(sizePx - strokeW)}" height="${fmt(viewHeight - strokeW)}" rx="${fmt(rx)}" fill="none" stroke="$frameHex" stroke-width="${fmt(strokeW)}"/>"""
      )
    }

    if (hasCaption) {
      val anchor = when (design.captionAlignment) {
        CaptionAlignment.START -> "start"
        CaptionAlignment.CENTER -> "middle"
        CaptionAlignment.END -> "end"
      }
      val tx = when (design.captionAlignment) {
        CaptionAlignment.START -> qrOrigin
        CaptionAlignment.CENTER -> sizePx / 2f
        CaptionAlignment.END -> sizePx - qrOrigin
      }
      val escapedText = design.captionText.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
      val fontWeight = if (design.captionBold) "700" else "400"
      sb.appendLine(
        """  <text x="${fmt(tx)}" y="${fmt(sizePx + 66f)}" text-anchor="$anchor" font-family="Inter, sans-serif" font-weight="$fontWeight" font-size="${(sizePx * 0.048f).toInt()}" fill="$captionHex">$escapedText</text>"""
      )
    }
    sb.appendLine("</svg>")
    return sb.toString()
  }

  suspend fun exportSingleToCache(
    context: Context,
    fileNameBase: String,
    payload: String,
    design: QrDesignConfig,
    format: ExportFormat,
    pngResolutionPx: Int,
    pdfWidthPt: Int = 595,
    pdfHeightPt: Int = 842,
    pdfMarginPt: Int = 36,
    pdfCodesPerPage: Int = 1,
    onProgress: (Float) -> Unit = {},
  ): ExportResult = withContext(Dispatchers.IO) {
    val matrix = QrEngine.encode(payload, design.effectiveErrorCorrectionIsHigh)
      ?: return@withContext ExportResult(false, errorMessage = "Unable to encode QR payload.")

    onProgress(0.2f)
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val safeName = fileNameBase.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "qrstudio_qr" }
    val outFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.${format.extension}")

    var report: ReadabilityReport? = null
    try {
      when (format) {
        ExportFormat.PNG -> {
          val bmp = QrBitmapRenderer.renderBitmap(matrix, design, pngResolutionPx, context)
          onProgress(0.6f)
          FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
          }
          report = QrReadabilityChecker.evaluate(matrix, design, payload, context, verifyDecode = true)
          bmp.recycle()
        }
        ExportFormat.SVG -> {
          val svg = buildSvgString(matrix, design, 1024)
          onProgress(0.6f)
          outFile.writeText(svg, Charsets.UTF_8)
          report = QrReadabilityChecker.evaluate(matrix, design, payload, context, verifyDecode = true)
        }
        ExportFormat.PDF -> {
          val bmp = QrBitmapRenderer.renderBitmap(matrix, design, 1024, context)
          onProgress(0.55f)
          writePdfGrid(
            items = List(pdfCodesPerPage.coerceIn(1, 12)) { safeName to bmp },
            pageWidthPt = pdfWidthPt,
            pageHeightPt = pdfHeightPt,
            marginPt = pdfMarginPt,
            codesPerPage = pdfCodesPerPage,
            output = FileOutputStream(outFile),
          )
          report = QrReadabilityChecker.evaluate(matrix, design, payload, context, verifyDecode = true)
          bmp.recycle()
        }
      }
      onProgress(0.9f)
      if (!outFile.exists() || outFile.length() == 0L) {
        return@withContext ExportResult(false, errorMessage = "Export file could not be written.")
      }
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
      onProgress(1f)
      ExportResult(
        success = true,
        filePath = outFile.absolutePath,
        shareUri = uri,
        readabilityReport = report,
      )
    } catch (e: Exception) {
      ExportResult(false, errorMessage = e.localizedMessage ?: "Export failed.")
    }
  }

  suspend fun savePngToGallery(
    context: Context,
    fileNameBase: String,
    payload: String,
    design: QrDesignConfig,
    resolutionPx: Int,
    onProgress: (Float) -> Unit = {},
  ): ExportResult = withContext(Dispatchers.IO) {
    val matrix = QrEngine.encode(payload, design.effectiveErrorCorrectionIsHigh)
      ?: return@withContext ExportResult(false, errorMessage = "Unable to encode QR payload.")

    onProgress(0.25f)
    val bmp = QrBitmapRenderer.renderBitmap(matrix, design, resolutionPx, context)
    val report = QrReadabilityChecker.evaluate(matrix, design, payload, context, verifyDecode = true)
    onProgress(0.6f)

    val safeName = fileNameBase.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "qrstudio_qr" }
    val displayName = "${safeName}_${System.currentTimeMillis()}.png"

    return@withContext try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
          put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
          put(MediaStore.Images.Media.MIME_TYPE, "image/png")
          put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/QRStudio")
          put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
          ?: throw IllegalStateException("MediaStore insert failed")
        resolver.openOutputStream(uri)?.use { out ->
          bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: throw IllegalStateException("Could not open gallery stream")
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        bmp.recycle()
        onProgress(1f)
        ExportResult(true, filePath = "Pictures/QRStudio/$displayName", shareUri = uri, readabilityReport = report)
      } else {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "QRStudio").apply { mkdirs() }
        val file = File(dir, displayName)
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        onProgress(1f)
        ExportResult(true, filePath = file.absolutePath, shareUri = uri, readabilityReport = report)
      }
    } catch (e: Exception) {
      bmp.recycle()
      ExportResult(false, errorMessage = e.localizedMessage ?: "Failed to save to gallery.")
    }
  }

  suspend fun copyFileToSafUri(context: Context, sourcePath: String, targetUri: Uri): Boolean =
    withContext(Dispatchers.IO) {
      try {
        val src = File(sourcePath)
        if (!src.exists()) return@withContext false
        context.contentResolver.openOutputStream(targetUri)?.use { out ->
          src.inputStream().use { input -> input.copyTo(out) }
        } ?: return@withContext false
        true
      } catch (_: Exception) {
        false
      }
    }

  fun writePdfGrid(
    items: List<Pair<String, Bitmap>>,
    pageWidthPt: Int,
    pageHeightPt: Int,
    marginPt: Int,
    codesPerPage: Int,
    output: OutputStream,
  ) {
    val pdf = PdfDocument()
    val cols = when {
      codesPerPage <= 1 -> 1
      codesPerPage <= 4 -> 2
      else -> 3
    }
    val rows = ceil(codesPerPage / cols.toFloat()).toInt().coerceAtLeast(1)
    val usableW = (pageWidthPt - marginPt * 2).coerceAtLeast(100)
    val usableH = (pageHeightPt - marginPt * 2).coerceAtLeast(100)
    val cellW = usableW / cols.toFloat()
    val cellH = usableH / rows.toFloat()
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textSize = 10f
      color = 0xFF0F172A.toInt()
      textAlign = Paint.Align.CENTER
    }

    var pageNum = 1
    var index = 0
    while (index < items.size) {
      val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPt, pageHeightPt, pageNum++).create()
      val page = pdf.startPage(pageInfo)
      val canvas = page.canvas

      for (slot in 0 until codesPerPage) {
        if (index >= items.size) break
        val (title, bmp) = items[index++]
        val r = slot / cols
        val c = slot % cols
        val cellLeft = marginPt + c * cellW
        val cellTop = marginPt + r * cellH
        val maxSide = minOf(cellW - 16f, cellH - 28f).coerceAtLeast(40f)
        val aspect = bmp.height.toFloat() / bmp.width.toFloat()
        val drawW = if (aspect > 1f) maxSide / aspect else maxSide
        val drawH = drawW * aspect
        val left = cellLeft + (cellW - drawW) / 2f
        val top = cellTop + (cellH - drawH - 14f) / 2f
        val dest = android.graphics.RectF(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(bmp, null, dest, null)
        canvas.drawText(title.take(28), cellLeft + cellW / 2f, top + drawH + 12f, labelPaint)
      }

      pdf.finishPage(page)
    }

    output.use { pdf.writeTo(it) }
    pdf.close()
  }

  fun shareUri(context: Context, uri: Uri, mimeType: String, title: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, title))
  }

  private fun argbToSvgHex(argb: Int): String = String.format("#%06X", 0xFFFFFF and argb)
  private fun fmt(v: Float): String = String.format(java.util.Locale.US, "%.2f", v)
}
