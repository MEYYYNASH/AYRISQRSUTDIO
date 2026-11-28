package com.example.qr

import android.content.Context
import android.graphics.Color
import com.example.model.QrDesignConfig
import com.example.model.QrLogoPreset
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class ReadabilityStatus(val label: String, val labelKm: String) {
  GOOD("Good", "ល្អ"),
  NEEDS_ATTENTION("Needs attention", "គួរពិនិត្យ"),
  POOR_RISK("Poor readability risk", "ហានិភ័យពិបាកស្កេន"),
}

data class ReadabilityReport(
  val status: ReadabilityStatus,
  val contrastRatio: Double,
  val decodeVerified: Boolean,
  val reason: String,
)

object QrReadabilityChecker {
  fun evaluate(
    matrix: QrMatrix?,
    design: QrDesignConfig,
    expectedPayload: String,
    context: Context? = null,
    verifyDecode: Boolean = true,
  ): ReadabilityReport {
    if (matrix == null || expectedPayload.isBlank()) {
      return ReadabilityReport(
        status = ReadabilityStatus.NEEDS_ATTENTION,
        contrastRatio = 1.0,
        decodeVerified = false,
        reason = "Enter valid QR content to check readability.",
      )
    }

    val fgContrast = contrastRatio(design.foregroundColor.toInt(), design.backgroundColor.toInt())
    val gradContrast = if (design.gradientEnabled) {
      contrastRatio(design.gradientEndColor.toInt(), design.backgroundColor.toInt())
    } else fgContrast
    val minContrast = min(fgContrast, gradContrast)

    val logoAreaFraction = if (design.logoPreset != QrLogoPreset.NONE) {
      design.logoScaleFraction * design.logoScaleFraction
    } else 0f

    var decodedOk = false
    if (verifyDecode) {
      val testBitmap = QrBitmapRenderer.renderBitmap(matrix, design.copy(captionText = ""), 512, context)
      val decoded = QrEngine.decodeBitmap(testBitmap)
      decodedOk = decoded == expectedPayload
      testBitmap.recycle()
    }

    val issues = mutableListOf<String>()
    var severe = false

    if (verifyDecode && !decodedOk) {
      severe = true
      issues.add("Test decoder could not read this styled image")
    }
    if (minContrast < 2.4 && !design.transparentBackground) {
      severe = true
      issues.add("Very low contrast between code and background")
    } else if (minContrast < 4.5 && !design.transparentBackground) {
      issues.add("Moderate contrast — darker foreground scans faster")
    }
    if (design.quietZoneModules < 4) {
      severe = true
      issues.add("Quiet zone under 4 modules")
    }
    if (logoAreaFraction > 0.08f) {
      severe = true
      issues.add("Logo covers more than 8% of the QR code")
    }
    if (design.transparentBackground) {
      issues.add("Transparent background relies on the surface behind it")
    }
    if (!design.backgroundImageUri.isNullOrBlank() && design.backgroundImageOpacity > 0.45f) {
      issues.add("Strong background image may reduce contrast")
    }
    if (design.pixelStyle.isThinWarning) {
      issues.add("${design.pixelStyle.label} style is thinner and may scan slower")
    }

    val status = when {
      severe -> ReadabilityStatus.POOR_RISK
      issues.isNotEmpty() -> ReadabilityStatus.NEEDS_ATTENTION
      else -> ReadabilityStatus.GOOD
    }

    val reason = issues.firstOrNull()
      ?: "Strong contrast, quiet zone ≥ 4 modules, and decoder verified."

    return ReadabilityReport(
      status = status,
      contrastRatio = minContrast,
      decodeVerified = decodedOk,
      reason = reason,
    )
  }

  fun contrastRatio(fgArgb: Int, bgArgb: Int): Double {
    val l1 = relativeLuminance(fgArgb)
    val l2 = relativeLuminance(bgArgb)
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
  }

  private fun relativeLuminance(argb: Int): Double {
    fun channel(c: Int): Double {
      val s = c / 255.0
      return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }
    val r = channel((argb shr 16) and 0xFF)
    val g = channel((argb shr 8) and 0xFF)
    val b = channel(argb and 0xFF)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
  }
}
