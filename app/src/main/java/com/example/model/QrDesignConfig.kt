package com.example.model

import androidx.compose.ui.graphics.Color

enum class QrPixelStyle(val label: String, val labelKm: String, val isThinWarning: Boolean = false) {
  SQUARES("Squares", "ការ៉េ"),
  DOTS("Dots", "ចំណុច"),
  ROUNDED("Rounded", "ជ្រុងមូល"),
  DIAMOND("Diamond", "ពេជ្រ", isThinWarning = true),
  BARS("Bars", "របារ", isThinWarning = true),
  PLUS("Plus", "សញ្ញាបូក", isThinWarning = true),
}

enum class QrEyeStyle(val label: String, val labelKm: String) {
  AUTO("Follow shape", "តាមរូបរាង"),
  SQUARE("Square", "ការ៉េ"),
  ROUNDED("Rounded", "ជ្រុងមូល"),
  CIRCLE("Circular", "រង្វង់"),
}

enum class QrLogoPreset(val label: String, val labelKm: String) {
  NONE("None", "គ្មាន"),
  LINK("Link", "តំណ"),
  WIFI("Wi-Fi", "វ៉ាយហ្វាយ"),
  STAR("Star", "ផ្កាយ"),
  CUSTOM("Gallery", "រូបភាព"),
}

enum class QrFrameStyle(val label: String, val labelKm: String) {
  NONE("None", "គ្មាន"),
  ROUNDED("Rounded", "មូល"),
  BORDER("Border", "ស៊ុម"),
  CORNERS("Corners", "ជ្រុង"),
  DASHED("Dashed", "ដាច់ៗ"),
  DOUBLE("Double", "ស៊ុមទ្វេ"),
  SCAN_BADGE("Scan Me", "ស្លាកស្កេន"),
}

data class QrColorPreset(
  val id: String,
  val label: String,
  val foregroundColor: Long,
  val backgroundColor: Long,
  val frameColor: Long,
)

enum class GradientDirection(val label: String) {
  DIAGONAL("Diagonal"),
  HORIZONTAL("Horizontal"),
  VERTICAL("Vertical"),
  RADIAL("Radial"),
}

enum class CaptionAlignment(val label: String) {
  START("Left"),
  CENTER("Center"),
  END("Right"),
}

data class QrDesignConfig(
  val foregroundColor: Long = 0xFF0F172A,
  val backgroundColor: Long = 0xFFFFFFFF,
  val transparentBackground: Boolean = false,
  val gradientEnabled: Boolean = false,
  val gradientEndColor: Long = 0xFF2563EB,
  val gradientDirection: GradientDirection = GradientDirection.DIAGONAL,
  val pixelStyle: QrPixelStyle = QrPixelStyle.SQUARES,
  val eyeStyle: QrEyeStyle = QrEyeStyle.AUTO,
  val eyeColor: Long? = null,
  val logoPreset: QrLogoPreset = QrLogoPreset.NONE,
  val customLogoUri: String? = null,
  val logoScaleFraction: Float = 0.22f, // 0.22^2 = 4.8% area (< 8% limit)
  val logoClearZone: Boolean = true,
  val frameStyle: QrFrameStyle = QrFrameStyle.NONE,
  val frameColor: Long = 0xFF2563EB,
  val frameThicknessDp: Float = 3f,
  val captionText: String = "",
  val captionSizeSp: Float = 15f,
  val captionBold: Boolean = true,
  val captionColor: Long = 0xFF0F172A,
  val captionAlignment: CaptionAlignment = CaptionAlignment.CENTER,
  val quietZoneModules: Int = 4,
  val backgroundImageUri: String? = null,
  val backgroundImageOpacity: Float = 0.22f,
) {
  val effectiveErrorCorrectionIsHigh: Boolean
    get() = logoPreset != QrLogoPreset.NONE

  fun effectiveEyeStyle(): QrEyeStyle = when (eyeStyle) {
    QrEyeStyle.AUTO -> when (pixelStyle) {
      QrPixelStyle.DOTS -> QrEyeStyle.CIRCLE
      QrPixelStyle.ROUNDED, QrPixelStyle.PLUS -> QrEyeStyle.ROUNDED
      QrPixelStyle.SQUARES, QrPixelStyle.DIAMOND, QrPixelStyle.BARS -> QrEyeStyle.SQUARE
    }
    else -> eyeStyle
  }

  fun toJson(): String {
    return SimpleJson.encodeFlatMap(
      linkedMapOf(
        "fg" to foregroundColor,
        "bg" to backgroundColor,
        "transBg" to transparentBackground,
        "grad" to gradientEnabled,
        "gradEnd" to gradientEndColor,
        "gradDir" to gradientDirection.name,
        "pixel" to pixelStyle.name,
        "eye" to eyeStyle.name,
        "eyeColor" to eyeColor,
        "logo" to logoPreset.name,
        "logoUri" to customLogoUri,
        "logoScale" to logoScaleFraction.toDouble(),
        "logoClear" to logoClearZone,
        "frame" to frameStyle.name,
        "frameColor" to frameColor,
        "frameThick" to frameThicknessDp.toDouble(),
        "caption" to captionText,
        "capSize" to captionSizeSp.toDouble(),
        "capBold" to captionBold,
        "capColor" to captionColor,
        "capAlign" to captionAlignment.name,
        "quiet" to quietZoneModules,
        "bgImg" to backgroundImageUri,
        "bgImgOpacity" to backgroundImageOpacity.toDouble(),
      )
    )
  }

  companion object {
    val SwatchColors: List<Color> = listOf(
      Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF3B82F6),
      Color(0xFF0284C7), Color(0xFF0EA5E9), Color(0xFF0F766E), Color(0xFF059669),
      Color(0xFF10B981), Color(0xFF16A34A), Color(0xFF65A30D), Color(0xFFCA8A04),
      Color(0xFFD97706), Color(0xFFEA580C), Color(0xFF7C2D12), Color(0xFFDC2626),
      Color(0xFFE11D48), Color(0xFFBE185D), Color(0xFFDB2777), Color(0xFF9333EA),
      Color(0xFF7C3AED), Color(0xFF6D28D9), Color(0xFF4F46E5), Color(0xFF3F3F46),
      Color(0xFF52525B), Color(0xFF71717A), Color(0xFFFFFFFF), Color(0xFFF3F6FC),
      Color(0xFFEAF0FF), Color(0xFFFFF1DB), Color(0xFFDAF5F0), Color(0xFFFDE8F2),
    )

    val BackgroundSwatchColors: List<Color> = listOf(
      Color(0xFFFFFFFF), Color(0xFFF8FAFC), Color(0xFFF3F6FC), Color(0xFFEAF0FF),
      Color(0xFFDBEAFE), Color(0xFFDAF5F0), Color(0xFFDCFCE7), Color(0xFFFEF9C3),
      Color(0xFFFFF1DB), Color(0xFFFDE8F2), Color(0xFFEEE8FF), Color(0xFFF4F4F5),
      Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF111827), Color(0xFF09090B),
    )

    val ColorPairPresets: List<QrColorPreset> = listOf(
      QrColorPreset("classic", "Classic", 0xFF0F172A, 0xFFFFFFFF, 0xFF0F172A),
      QrColorPreset("studio", "Studio Blue", 0xFF1E3A8A, 0xFFEAF0FF, 0xFF2563EB),
      QrColorPreset("emerald", "Emerald", 0xFF065F46, 0xFFECFDF5, 0xFF059669),
      QrColorPreset("espresso", "Espresso", 0xFF7C2D12, 0xFFFFF7ED, 0xFFC2410C),
      QrColorPreset("berry", "Berry", 0xFF9D174D, 0xFFFDF2F8, 0xFFDB2777),
      QrColorPreset("midnight", "Midnight", 0xFFF8FAFC, 0xFF0F172A, 0xFF38BDF8),
    )

    fun fromJson(json: String?): QrDesignConfig {
      if (json.isNullOrBlank()) return QrDesignConfig()
      return try {
        val m = SimpleJson.decodeFlatMap(json)
        QrDesignConfig(
          foregroundColor = m["fg"]?.toLongOrNull() ?: 0xFF0F172A,
          backgroundColor = m["bg"]?.toLongOrNull() ?: 0xFFFFFFFF,
          transparentBackground = m["transBg"]?.toBooleanStrictOrNull() ?: false,
          gradientEnabled = m["grad"]?.toBooleanStrictOrNull() ?: false,
          gradientEndColor = m["gradEnd"]?.toLongOrNull() ?: 0xFF2563EB,
          gradientDirection = GradientDirection.entries.firstOrNull {
            it.name == m["gradDir"]
          } ?: GradientDirection.DIAGONAL,
          pixelStyle = QrPixelStyle.entries.firstOrNull {
            it.name == m["pixel"]
          } ?: QrPixelStyle.SQUARES,
          eyeStyle = QrEyeStyle.entries.firstOrNull {
            it.name == m["eye"]
          } ?: QrEyeStyle.AUTO,
          eyeColor = m["eyeColor"]?.toLongOrNull(),
          logoPreset = QrLogoPreset.entries.firstOrNull {
            it.name == m["logo"]
          } ?: QrLogoPreset.NONE,
          customLogoUri = m["logoUri"],
          logoScaleFraction = (m["logoScale"]?.toFloatOrNull() ?: 0.22f).coerceIn(0.14f, 0.27f),
          logoClearZone = m["logoClear"]?.toBooleanStrictOrNull() ?: true,
          frameStyle = QrFrameStyle.entries.firstOrNull {
            it.name == m["frame"]
          } ?: QrFrameStyle.NONE,
          frameColor = m["frameColor"]?.toLongOrNull() ?: 0xFF2563EB,
          frameThicknessDp = (m["frameThick"]?.toFloatOrNull() ?: 3.0f).coerceIn(1f, 8f),
          captionText = m["caption"].orEmpty(),
          captionSizeSp = (m["capSize"]?.toFloatOrNull() ?: 15.0f).coerceIn(11f, 22f),
          captionBold = m["capBold"]?.toBooleanStrictOrNull() ?: true,
          captionColor = m["capColor"]?.toLongOrNull() ?: 0xFF0F172A,
          captionAlignment = CaptionAlignment.entries.firstOrNull {
            it.name == m["capAlign"]
          } ?: CaptionAlignment.CENTER,
          quietZoneModules = (m["quiet"]?.toIntOrNull() ?: 4).coerceIn(4, 10),
          backgroundImageUri = m["bgImg"],
          backgroundImageOpacity = (m["bgImgOpacity"]?.toFloatOrNull() ?: 0.22f).coerceIn(0.05f, 0.7f),
        )
      } catch (_: Exception) {
        QrDesignConfig()
      }
    }
  }
}
