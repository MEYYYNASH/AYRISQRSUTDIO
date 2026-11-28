package com.example.qr

import android.graphics.Bitmap
import com.example.model.QrDesignConfig
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.multi.qrcode.QRCodeMultiReader
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlin.math.ceil
import kotlin.math.floor

data class QrMatrix(
  val size: Int,
  val modules: BooleanArray,
) {
  fun get(x: Int, y: Int): Boolean {
    if (x !in 0 until size || y !in 0 until size) return false
    return modules[y * size + x]
  }

  fun isFinderEye(x: Int, y: Int): Boolean {
    val topLeft = x in 0..6 && y in 0..6
    val topRight = x in (size - 7) until size && y in 0..6
    val bottomLeft = x in 0..6 && y in (size - 7) until size
    return topLeft || topRight || bottomLeft
  }

  fun isLogoCleared(x: Int, y: Int, design: QrDesignConfig): Boolean {
    if (!design.effectiveErrorCorrectionIsHigh || !design.logoClearZone) return false
    // Max ~27% width -> ~7.3% of total QR matrix area (< 8%)
    val clampedFraction = design.logoScaleFraction.coerceIn(0.14f, 0.27f)
    val boxModules = ceil(size * clampedFraction).toInt().coerceAtLeast(3)
    val start = floor((size - boxModules) / 2.0).toInt()
    val end = start + boxModules - 1
    return x in start..end && y in start..end
  }

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is QrMatrix) return false
    return size == other.size && modules.contentEquals(other.modules)
  }

  override fun hashCode(): Int = 31 * size + modules.contentHashCode()
}

object QrEngine {
  private val decodeHints: Map<DecodeHintType, Any> = mapOf(
    DecodeHintType.CHARACTER_SET to "UTF-8",
    DecodeHintType.TRY_HARDER to true,
    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
  )

  private val fastCameraHints: Map<DecodeHintType, Any> = mapOf(
    DecodeHintType.CHARACTER_SET to "UTF-8",
    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
  )

  fun encode(content: String, highErrorCorrection: Boolean): QrMatrix? {
    if (content.isBlank()) return null
    return try {
      val hints = mapOf(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.ERROR_CORRECTION to if (highErrorCorrection) ErrorCorrectionLevel.H else ErrorCorrectionLevel.M,
        EncodeHintType.MARGIN to 0,
      )
      val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
      val size = bitMatrix.width
      val modules = BooleanArray(size * size) { idx ->
        val x = idx % size
        val y = idx / size
        bitMatrix.get(x, y)
      }
      QrMatrix(size = size, modules = modules)
    } catch (_: Exception) {
      null
    }
  }

  fun decodeBitmap(bitmap: Bitmap): String? {
    return decodeAllFromBitmap(bitmap).firstOrNull()
  }

  fun decodeAllFromBitmap(bitmap: Bitmap): List<String> {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return emptyList()
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    val source = RGBLuminanceSource(width, height, pixels)
    return decodeAllFromLuminanceSource(source, tryInverted = true, tryMulti = true)
  }

  /**
   * Fast on-device Y-plane QR decoder used as a zero-allocation fallback for CameraX ImageAnalysis
   * frames when ML Kit returns empty or is unavailable. Handles both standard dark-on-light
   * and inverted light-on-dark QR codes.
   */
  fun decodeYuvFrame(
    yPlane: ByteArray,
    width: Int,
    height: Int,
    rowStride: Int = width,
    tryInverted: Boolean = true,
  ): List<String> {
    if (width <= 0 || height <= 0 || yPlane.isEmpty()) return emptyList()
    val packed = if (rowStride == width && yPlane.size >= width * height) {
      yPlane
    } else {
      val out = ByteArray(width * height)
      var dstOffset = 0
      var srcOffset = 0
      for (row in 0 until height) {
        if (srcOffset + width > yPlane.size) break
        System.arraycopy(yPlane, srcOffset, out, dstOffset, width)
        srcOffset += rowStride
        dstOffset += width
      }
      out
    }

    val source = PlanarYUVLuminanceSource(
      packed,
      width,
      height,
      0,
      0,
      width,
      height,
      false,
    )
    return decodeAllFromLuminanceSource(source, tryInverted = tryInverted, tryMulti = false)
  }

  internal fun decodeAllFromLuminanceSource(
    source: LuminanceSource,
    tryInverted: Boolean,
    tryMulti: Boolean,
  ): List<String> {
    val hints = if (tryMulti) decodeHints else fastCameraHints

    if (tryMulti) {
      try {
        val multiResults = QRCodeMultiReader().decodeMultiple(BinaryBitmap(HybridBinarizer(source)), hints)
        if (!multiResults.isNullOrEmpty()) {
          return multiResults.mapNotNull { it.text }.filter { it.isNotEmpty() }.distinct()
        }
      } catch (_: Exception) {
      }
    }

    decodeSingleSource(source, hints)?.let { return listOf(it) }

    if (tryInverted && source.isCropSupported) {
      val inverted = source.invert()
      decodeSingleSource(inverted, hints)?.let { return listOf(it) }
    } else if (tryInverted) {
      val inverted = source.invert()
      decodeSingleSource(inverted, hints)?.let { return listOf(it) }
    }

    return emptyList()
  }

  private fun decodeSingleSource(source: LuminanceSource, hints: Map<DecodeHintType, Any>): String? {
    val qrReader = QRCodeReader()
    try {
      val res = qrReader.decode(BinaryBitmap(HybridBinarizer(source)), hints)
      if (!res.text.isNullOrEmpty()) return res.text
    } catch (_: Exception) {
    } finally {
      qrReader.reset()
    }

    try {
      val res = qrReader.decode(BinaryBitmap(GlobalHistogramBinarizer(source)), hints)
      if (!res.text.isNullOrEmpty()) return res.text
    } catch (_: Exception) {
    } finally {
      qrReader.reset()
    }

    return try {
      val res = MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source)), hints)
      res.text?.takeIf { it.isNotEmpty() }
    } catch (_: Exception) {
      null
    }
  }
}
