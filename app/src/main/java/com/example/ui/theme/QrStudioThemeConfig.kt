package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class QrThemeId(val displayName: String, val displayNameKm: String) {
  AZURE("Azure", "អាហ្សួរ"),
  MIDNIGHT("Midnight", "ពាក់កណ្តាលអធ្រាត្រ"),
  EMERALD("Emerald", "មរកត"),
  ROSE("Rose", "ផ្កាកុលាប"),
  VIOLET("Violet", "ស្វាយ"),
  GRAPHITE("Graphite", "ក្រាហ្វីត"),
}

enum class ThemeAppearanceMode(val label: String, val labelKm: String) {
  SYSTEM("System", "តាមប្រព័ន្ធ"),
  LIGHT("Light", "ភ្លឺ"),
  DARK("Dark", "ងងឹត"),
}

data class QrThemePalette(
  val id: QrThemeId,
  val isDark: Boolean,
  val background: Color,
  val card: Color,
  val text: Color,
  val muted: Color,
  val line: Color,
  val accent: Color,
  val island: Color,
  val inactiveTab: Color,
  val danger: Color = Color(0xFFDC2626),
  val warning: Color = Color(0xFFD97706),
  val success: Color = Color(0xFF16A34A),
)

object QrThemes {
  val Azure = QrThemePalette(
    id = QrThemeId.AZURE,
    isDark = false,
    background = Color(0xFFF3F6FC),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF0F172A),
    muted = Color(0xFF64748B),
    line = Color(0xFFE3E8F2),
    accent = Color(0xFF2563EB),
    island = Color(0xFF0B1020),
    inactiveTab = Color(0xFF94A3B8),
  )

  val Midnight = QrThemePalette(
    id = QrThemeId.MIDNIGHT,
    isDark = true,
    background = Color(0xFF0A0F1E),
    card = Color(0xFF121A2F),
    text = Color(0xFFF1F5F9),
    muted = Color(0xFF94A3B8),
    line = Color(0xFF222C47),
    accent = Color(0xFF3B82F6),
    island = Color(0xFF1A2342),
    inactiveTab = Color(0xFF94A3B8),
    danger = Color(0xFFF87171),
    warning = Color(0xFFFBBF24),
    success = Color(0xFF4ADE80),
  )

  val Emerald = QrThemePalette(
    id = QrThemeId.EMERALD,
    isDark = false,
    background = Color(0xFFF0F7F3),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF0B1F17),
    muted = Color(0xFF5B7268),
    line = Color(0xFFDDEBE3),
    accent = Color(0xFF059669),
    island = Color(0xFF0A1F18),
    inactiveTab = Color(0xFF94A3B8),
  )

  val Rose = QrThemePalette(
    id = QrThemeId.ROSE,
    isDark = false,
    background = Color(0xFFFBF3F5),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF2A0E17),
    muted = Color(0xFF7C5E68),
    line = Color(0xFFF1DFE4),
    accent = Color(0xFFE11D48),
    island = Color(0xFF220D16),
    inactiveTab = Color(0xFF94A3B8),
  )

  val Violet = QrThemePalette(
    id = QrThemeId.VIOLET,
    isDark = false,
    background = Color(0xFFF5F3FD),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF16113A),
    muted = Color(0xFF6B6890),
    line = Color(0xFFE4E0F5),
    accent = Color(0xFF7C3AED),
    island = Color(0xFF150F2E),
    inactiveTab = Color(0xFF94A3B8),
  )

  val Graphite = QrThemePalette(
    id = QrThemeId.GRAPHITE,
    isDark = false,
    background = Color(0xFFF4F4F5),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF18181B),
    muted = Color(0xFF71717A),
    line = Color(0xFFE4E4E7),
    accent = Color(0xFF3F3F46),
    island = Color(0xFF0A0A0B),
    inactiveTab = Color(0xFF94A3B8),
  )

  val all: List<QrThemePalette> = listOf(Azure, Midnight, Emerald, Rose, Violet, Graphite)

  fun byId(id: QrThemeId): QrThemePalette = all.firstOrNull { it.id == id } ?: Azure
}
