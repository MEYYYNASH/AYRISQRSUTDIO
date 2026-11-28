package com.example.model

data class QrTemplateModel(
  val id: String,
  val name: String,
  val nameKm: String,
  val category: String,
  val design: QrDesignConfig,
  val isBuiltIn: Boolean = true,
) {
  fun displayName(isKhmer: Boolean): String = if (isKhmer) nameKm else name
}

object BuiltInTemplates {
  val all: List<QrTemplateModel> = listOf(
    QrTemplateModel(
      id = "builtin_business",
      name = "Business",
      nameKm = "អាជីវកម្ម",
      category = "Business",
      design = QrDesignConfig(
        foregroundColor = 0xFF1E3A8A,
        backgroundColor = 0xFFEAF0FF,
        pixelStyle = QrPixelStyle.SQUARES,
        logoPreset = QrLogoPreset.NONE,
        captionText = "Scan to visit",
        captionColor = 0xFF1E3A8A,
        frameStyle = QrFrameStyle.ROUNDED,
        frameColor = 0xFF1E3A8A,
      ),
    ),
    QrTemplateModel(
      id = "builtin_cafe",
      name = "Café",
      nameKm = "ហាងកាហ្វេ",
      category = "Café",
      design = QrDesignConfig(
        foregroundColor = 0xFF7C2D12,
        backgroundColor = 0xFFFFF1DB,
        pixelStyle = QrPixelStyle.ROUNDED,
        logoPreset = QrLogoPreset.STAR,
        captionText = "Scan the menu",
        captionColor = 0xFF7C2D12,
        frameStyle = QrFrameStyle.ROUNDED,
        frameColor = 0xFF7C2D12,
      ),
    ),
    QrTemplateModel(
      id = "builtin_wifi",
      name = "Wi-Fi",
      nameKm = "វ៉ាយហ្វាយ",
      category = "Wi-Fi",
      design = QrDesignConfig(
        foregroundColor = 0xFF0F766E,
        backgroundColor = 0xFFDAF5F0,
        pixelStyle = QrPixelStyle.DOTS,
        logoPreset = QrLogoPreset.WIFI,
        captionText = "Join our Wi-Fi",
        captionColor = 0xFF0F766E,
        frameStyle = QrFrameStyle.ROUNDED,
        frameColor = 0xFF0F766E,
      ),
    ),
    QrTemplateModel(
      id = "builtin_social",
      name = "Social",
      nameKm = "សង្គម",
      category = "Social Media",
      design = QrDesignConfig(
        foregroundColor = 0xFFBE185D,
        backgroundColor = 0xFFFDE8F2,
        pixelStyle = QrPixelStyle.BARS,
        logoPreset = QrLogoPreset.LINK,
        captionText = "Follow us",
        captionColor = 0xFFBE185D,
        frameStyle = QrFrameStyle.ROUNDED,
        frameColor = 0xFFBE185D,
      ),
    ),
    QrTemplateModel(
      id = "builtin_creative",
      name = "Creative",
      nameKm = "ច្នៃប្រឌិត",
      category = "Creative",
      design = QrDesignConfig(
        foregroundColor = 0xFF6D28D9,
        backgroundColor = 0xFFEEE8FF,
        pixelStyle = QrPixelStyle.PLUS,
        logoPreset = QrLogoPreset.STAR,
        captionText = "Scan me",
        captionColor = 0xFF6D28D9,
        frameStyle = QrFrameStyle.ROUNDED,
        frameColor = 0xFF6D28D9,
      ),
    ),
  )

  val categories: List<String> = listOf(
    "All", "Business", "Restaurant", "Café", "Social Media", "Wi-Fi", "Personal", "Event", "Product", "Minimal", "Creative", "Custom"
  )
}
